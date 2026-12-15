package com.headunit.launcher

import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min

/** A timed observation from one data provider (traffic delay or a road hazard such as a bump/pothole). */
data class TrafficObs(
    val start: Double, val end: Double,
    val severity: Int, val delaySec: Double,
    val source: String, val observedAtMs: Long,
    val confidence: Double = 1.0,
)

/**
 * One source's whole answer about the traffic on a route: when it was given ([atMs]), the stretches it covers ([covers], metres
 * along the route) and the delays it reports on them ([parts]). A covered stretch with no report is a road it says is clear.
 */
data class TrafficAnswer(val source: String, val atMs: Long, val covers: List<Pair<Double, Double>>, val parts: List<TrafficObs>)

data class TrafficPart(val start: Double, val end: Double, val severity: Int, val delaySec: Double, val source: String)

data class HazardObs(
    val kind: String, val lat: Double, val lon: Double,
    val source: String, val observedAtMs: Long,
    val confidence: Double = 1.0,
    /** Explicitly confirmed by a driver/report after the base data. */
    val confirmed: Boolean = false,
    /** A fresh "gone" report suppresses older positive records in the same cluster. */
    val gone: Boolean = false,
)

data class FusedHazard(
    val kind: String, val lat: Double, val lon: Double,
    val score: Double, val observedAtMs: Long, val sources: List<String>,
)

/**
 * Shared freshness/quality logic for combining TomTom, Mapbox, OpenStreetMap and Horizon driver reports.
 * Fresh data always beats stale data; the selected provider gets a small priority bonus only while it is fresh.
 */
internal object RoadFusion {
    const val TRAFFIC_HALF_LIFE_MS = 180_000.0       // 3 minutes
    const val HAZARD_HALF_LIFE_MS = 180.0 * 86_400_000.0 // long-lived infrastructure (bumps)
    const val POTHOLE_HALF_LIFE_MS = 30.0 * 86_400_000.0 // potholes change faster
    const val TRAFFIC_MIN_FRESH = 0.05
    const val HAZARD_MIN_FRESH = 0.04

    fun freshness(ageMs: Long, halfLifeMs: Double): Double {
        if (ageMs <= 0L) return 1.0
        if (halfLifeMs <= 0.0) return 0.0
        return exp(-ageMs / halfLifeMs * 0.6931471805599453)
    }

    private fun providerBoost(source: String, selected: String): Double {
        if (selected.isBlank() || source != selected) return 1.0
        return 1.18
    }

    fun hazardScore(o: HazardObs, nowMs: Long, selectedSource: String = ""): Double {
        val hl = if (o.kind == "pothole") POTHOLE_HALF_LIFE_MS else HAZARD_HALF_LIFE_MS
        val f = freshness((nowMs - o.observedAtMs).coerceAtLeast(0L), hl)
        val conf = o.confidence.coerceIn(0.05, 2.0) * providerBoost(o.source, selectedSource)
        val confirm = if (o.confirmed) 1.25 else 1.0
        return conf * confirm * f
    }

    /**
     * Clusters hazard observations by kind and distance ([clusterM]), removes clusters killed by a fresher "gone" observation,
     * and returns one representative per cluster chosen by freshness/confidence (not merely by provider order).
     */
    fun fuseHazards(
        obs: List<HazardObs>, nowMs: Long, selectedSource: String = "",
        clusterM: Double = 18.0, minScore: Double = HAZARD_MIN_FRESH,
    ): List<FusedHazard> {
        if (obs.isEmpty()) return emptyList()
        val used = BooleanArray(obs.size)
        val out = ArrayList<FusedHazard>()
        val kLat = 110574.0
        for (i in obs.indices) {
            if (used[i]) continue
            val seed = obs[i]
            val members = ArrayList<HazardObs>()
            val scaleLon = 111320.0 * cos(Math.toRadians(seed.lat)).coerceAtLeast(0.2)
            for (j in i until obs.size) {
                if (used[j]) continue
                val o = obs[j]
                if (o.kind != seed.kind) continue
                val d = hypot((o.lon - seed.lon) * scaleLon, (o.lat - seed.lat) * kLat)
                if (d <= clusterM) { members += o; used[j] = true }
            }
            if (members.isEmpty()) continue
            var latestGone = Long.MIN_VALUE
            var latestPositive = Long.MIN_VALUE
            var best: HazardObs? = null; var bestScore = 0.0
            for (o in members) {
                val score = hazardScore(o, nowMs, selectedSource)
                if (o.gone) {
                    if (o.observedAtMs > latestGone) latestGone = o.observedAtMs
                } else {
                    if (o.observedAtMs > latestPositive) latestPositive = o.observedAtMs
                    if (score > bestScore) { bestScore = score; best = o }
                }
            }
            // a "gone" report newer than the newest positive observation removes the cluster
            if (latestGone != Long.MIN_VALUE && latestGone >= latestPositive) continue
            val rep = best ?: continue
            if (bestScore < minScore) continue
            var wsum = 0.0; var lat = 0.0; var lon = 0.0; val srcs = LinkedHashSet<String>()
            for (o in members) {
                if (o.gone) continue
                val w = max(0.001, hazardScore(o, nowMs, selectedSource))
                wsum += w; lat += o.lat * w; lon += o.lon * w; srcs += o.source
            }
            if (wsum <= 0.0) continue
            out += FusedHazard(rep.kind, lat / wsum, lon / wsum, bestScore, rep.observedAtMs, srcs.toList())
        }
        return out
    }

    /** Answers this close in time count as given together: the chosen service's then wins. */
    const val TRAFFIC_TIE_MS = 30_000L
    /** Answers older than this are left out. */
    const val TRAFFIC_MAX_AGE_MS = 20 * 60_000L

    /**
     * The traffic along a route from every source's latest answer: on each stretch the newest answer that covers it wins, whatever
     * it says (a jam, or a clear road: a jam that has cleared since an older answer is gone). Answers given at about the same time
     * ([tieMs]) go to the chosen service [ownSource]; a stretch only one source covers takes that one's. Older than [maxAgeMs]: left out.
     * Mapbox saying 2 minutes ten minutes ago and TomTom saying 17 minutes now: 17 minutes.
     */
    fun newestTraffic(answers: List<TrafficAnswer>, nowMs: Long, ownSource: String, tieMs: Long = TRAFFIC_TIE_MS, maxAgeMs: Long = TRAFFIC_MAX_AGE_MS): List<TrafficPart> {
        val live = answers.filter { nowMs - it.atMs <= maxAgeMs && it.covers.isNotEmpty() }
        if (live.isEmpty()) return emptyList()
        val cuts = ArrayList<Double>()
        for (a in live) {
            for ((x, y) in a.covers) { cuts += x; cuts += y }
            for (o in a.parts) { cuts += o.start; cuts += o.end }
        }
        cuts.sort()
        val uniq = ArrayList<Double>()
        for (c in cuts) if (uniq.isEmpty() || abs(c - uniq.last()) > 0.5) uniq += c
        // newest first; among those given at about the same time, the chosen service first
        val order = live.sortedWith(compareByDescending<TrafficAnswer> { it.atMs })
        val parts = ArrayList<TrafficPart>()
        for (i in 0 until uniq.size - 1) {
            val a = uniq[i]; val b = uniq[i + 1]
            if (b - a < 0.5) continue
            val mid = (a + b) / 2.0
            val covering = order.filter { ans -> ans.covers.any { mid >= it.first && mid < it.second } }
            if (covering.isEmpty()) continue
            val newest = covering.first().atMs
            val win = covering.firstOrNull { it.source == ownSource && newest - it.atMs <= tieMs } ?: covering.first()
            var delay = 0.0; var sev = 0
            for (o in win.parts) {
                if (o.end <= o.start) continue
                val ov = minOf(b, o.end) - maxOf(a, o.start)
                if (ov > 0.0) delay += o.delaySec * ov / (o.end - o.start)
                if (mid >= o.start && mid < o.end && o.severity > sev) sev = o.severity
            }
            if (delay <= 0.0 && sev <= 0) continue
            val part = TrafficPart(a, b, sev, delay, win.source)
            val last = parts.lastOrNull()
            // (pieces joined back up keep both their delays)
            if (last != null && abs(last.end - part.start) < 1.0 && last.severity == part.severity && last.source == part.source)
                parts[parts.size - 1] = last.copy(end = part.end, delaySec = last.delaySec + part.delaySec)
            else parts += part
        }
        return parts
    }

    /**
     * Returns the fused traffic stretch with the selected provider preferred while fresh, other providers filling gaps.
     * Stale observations decay out; severity is conservative (max of fresh sources); delay is freshness-weighted.
     * Delays are shared out by length: each report's delay is spread evenly over its stretch, and a piece of road gets the
     * weighted delay per metre times its length. (Giving each piece a report's whole delay counted the same jam once per piece:
     * one 300 s jam reported by two services with slightly different ends came out as 600 s.)
     */
    fun fuseTraffic(
        obs: List<TrafficObs>, nowMs: Long, selectedSource: String = "",
        halfLifeMs: Double = TRAFFIC_HALF_LIFE_MS,
    ): List<TrafficPart> {
        if (obs.isEmpty()) return emptyList()
        val weight = DoubleArray(obs.size)
        val visible = ArrayList<TrafficObs>(obs.size)
        for (o in obs) {
            if (o.end <= o.start || o.delaySec < 3.0 && o.severity <= 0) continue
            val f = freshness((nowMs - o.observedAtMs).coerceAtLeast(0L), halfLifeMs)
            val w = o.confidence.coerceIn(0.05, 2.0) * providerBoost(o.source, selectedSource) * f
            if (w < TRAFFIC_MIN_FRESH) continue
            visible += o
            weight[visible.size - 1] = w
        }
        if (visible.isEmpty()) return emptyList()
        val cuts = ArrayList<Double>()
        for (o in visible) { cuts += o.start; cuts += o.end }
        cuts.sort()
        val uniq = ArrayList<Double>()
        for (c in cuts) if (uniq.isEmpty() || abs(c - uniq.last()) > 0.5) uniq += c
        val parts = ArrayList<TrafficPart>()
        for (i in 0 until uniq.size - 1) {
            val a = uniq[i]; val b = uniq[i + 1]
            if (b - a < 0.5) continue
            val mid = (a + b) / 2.0
            var sw = 0.0; var perM = 0.0; var sev = 0; var bestW = 0.0; var bestSrc = ""
            for (k in visible.indices) {
                val o = visible[k]
                if (mid < o.start || mid >= o.end) continue
                val w = weight[k]
                sw += w; perM += o.delaySec / (o.end - o.start) * w
                if (o.severity > sev) sev = o.severity
                if (w > bestW) { bestW = w; bestSrc = o.source }
            }
            if (sw <= 0.0) continue
            val density = perM / sw
            val part = TrafficPart(a, b, sev, density * (b - a), bestSrc)
            val last = parts.lastOrNull()
            val lastDensity = if (last != null && last.end > last.start) last.delaySec / (last.end - last.start) else -1.0
            // (pieces joined back up keep both their delays)
            if (last != null && abs(last.end - part.start) < 1.0 && last.severity == part.severity && last.source == part.source &&
                abs(lastDensity - density) <= 0.1 * maxOf(lastDensity, density))
                parts[parts.size - 1] = last.copy(end = part.end, delaySec = last.delaySec + part.delaySec)
            else parts += part
        }
        return parts
    }
}
