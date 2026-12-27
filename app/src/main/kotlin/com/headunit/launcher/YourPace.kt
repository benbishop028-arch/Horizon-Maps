package com.headunit.launcher

import android.content.Context
import kotlin.math.abs
import kotlin.math.max

/**
 * Arrival times at your own pace: how long clear stretches of road really take you against the time the route gave them, learned
 * as you drive and kept on this device (two pairs of totals per kind of route, never where or when). Fast roads and the rest are
 * kept apart, as someone who sits below the limit on a motorway isn't always slower in town, and so are online routes and the
 * device's own, whose times are worked out differently.
 */
object YourPace {
    /** A route's own times along it: [secs] taken by [offs] metres. [net]: from the online service. */
    class Clock(val offs: DoubleArray, val secs: DoubleArray, val net: Boolean) {
        /** What the times are multiplied by to be fair to compare with (the usual traffic on an offline route). */
        @Volatile var scale = 1.0

        fun at(p: Double): Double {
            if (p <= offs[0]) return secs[0] * scale
            for (i in 1 until offs.size) if (p < offs[i]) {
                val span = offs[i] - offs[i - 1]
                return (secs[i - 1] + (secs[i] - secs[i - 1]) * (if (span > 0) (p - offs[i - 1]) / span else 1.0)) * scale
            }
            return secs.last() * scale
        }
    }

    /** [marks]: (metres along, seconds so far) at the turns. Marks that go backwards are left out; the two ends always count. */
    fun clock(marks: List<Pair<Double, Double>>, len: Double, time: Double, net: Boolean): Clock? {
        if (len <= 0.0 || time <= 0.0) return null
        val o = arrayListOf(0.0); val s = arrayListOf(0.0)
        for ((m, t) in marks) if (m > o.last() + 1.0 && m < len - 1.0 && t > s.last() && t < time) { o += m; s += t }
        o += len; s += time
        return Clock(o.toDoubleArray(), s.toDoubleArray(), net)
    }

    /** Above this (72 km/h on average) a stretch counts as a fast road. */
    private const val FAST = 20.0
    /** Nothing changes until this much clear driving on that kind of road has been timed. */
    private const val ENOUGH = 1800.0
    /** The most that's remembered: older driving fades out as new comes in. */
    private const val KEEP = 5 * 3600.0
    private const val FILE = "yourpace"

    /** What's been learned: seconds the routes said and seconds it took, for [online, own] x [fast, other]. */
    class Learned {
        val said = DoubleArray(4); val took = DoubleArray(4)
        private fun at(net: Boolean, fast: Boolean) = (if (net) 0 else 2) + (if (fast) 0 else 1)

        fun add(net: Boolean, saidSecs: Double, tookSecs: Double, metres: Double) {
            val i = at(net, metres / saidSecs >= FAST)
            said[i] += saidSecs; took[i] += tookSecs
            if (said[i] > KEEP) { val k = KEEP / said[i]; said[i] *= k; took[i] *= k }
        }

        fun factor(net: Boolean, fast: Boolean): Double {
            val i = at(net, fast)
            if (said[i] < ENOUGH) return 1.0
            val f = (took[i] / said[i]).coerceIn(0.9, 1.3)
            return if (abs(f - 1.0) < 0.02) 1.0 else f
        }

        /** For a whole route: each stretch at the pace for its kind of road. */
        fun factor(c: Clock): Double {
            var a = 0.0; var b = 0.0
            for (i in 1 until c.offs.size) {
                val t = c.secs[i] - c.secs[i - 1]
                if (t <= 0.0) continue
                a += t; b += t * factor(c.net, (c.offs[i] - c.offs[i - 1]) / t >= FAST)
            }
            return if (a > 0.0) b / a else 1.0
        }

        val empty get() = said.all { it == 0.0 }
        override fun toString() = (said + took).joinToString(",") { Math.round(it).toString() }
        fun read(s: String) {
            val v = s.split(',').mapNotNull { it.toDoubleOrNull() }
            if (v.size == 8 && v.all { it.isFinite() && it >= 0.0 }) for (i in 0..3) { said[i] = v[i]; took[i] = v[i + 4] }
        }
    }

    /** Times clear stretches as they're driven. A stretch with traffic on it, a long stop, or a break in the GPS isn't counted. */
    class Timer(private val done: (net: Boolean, said: Double, took: Double, metres: Double) -> Unit) {
        private var on: Clock? = null
        private var p0 = 0.0; private var t0 = 0L; private var lastP = 0.0; private var lastT = 0L; private var still = 0L; private var busy = false

        fun stop() { on = null }

        fun tick(c: Clock?, p: Double, now: Long, speed: Double, traffic: Boolean) {
            if (c == null) { on = null; return }
            if (on !== c || now - lastT > 6000L || p < lastP - 30.0 || p - lastP > 400.0) { begin(c, p, now); return }
            if (speed < 1.0) still += now - lastT
            if (traffic) busy = true
            lastP = p; lastT = now
            // (traffic on it, or stood still for long: start afresh from here rather than wait for the end of it)
            if (busy || still > 45_000L) { begin(c, p, now); return }
            val said = c.at(p) - c.at(p0)
            val took = (now - t0) / 1000.0
            if (took > 900.0) { begin(c, p, now); return }
            if (said < 120.0 || p - p0 < 500.0) return
            if (took / said in 0.7..1.6) done(c.net, said, took, p - p0)
            begin(c, p, now)
        }

        private fun begin(c: Clock, p: Double, now: Long) { on = c; p0 = p; t0 = now; lastP = p; lastT = now; still = 0L; busy = false }
    }

    @Volatile private var held: Learned? = null
    @Volatile private var heldTag = ""

    /** (a lorry's times, or ones held to a top speed, are a different thing to compare with: a change of either starts again) */
    private fun tag() = (if (Vehicle.lorry) "lorry" else "car") + Math.round(Vehicle.topMs() * 10)

    @Synchronized private fun learned(ctx: Context): Learned {
        val tag = tag()
        held?.let { if (heldTag == tag) return it }
        val l = Learned()
        try { ctx.getSharedPreferences(FILE, Context.MODE_PRIVATE).getString(tag, null)?.let { l.read(it) } } catch (e: Exception) { }
        held = l; heldTag = tag
        return l
    }

    @Synchronized fun add(ctx: Context, net: Boolean, said: Double, took: Double, metres: Double) {
        val l = learned(ctx)
        l.add(net, said, took, metres)
        ctx.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit().putString(heldTag, l.toString()).apply()
    }

    /** Switched off: what was learned goes too. */
    @Synchronized fun forget(ctx: Context) {
        val sp = ctx.getSharedPreferences(FILE, Context.MODE_PRIVATE)
        if (held?.empty == true && sp.all.isEmpty()) return
        sp.edit().clear().apply()
        held = Learned(); heldTag = tag()
    }

    /** [r] at your own pace. Its hold-ups stay as they are: a queue is the same length for everyone. */
    fun adjust(ctx: Context, r: Route): Route = try { adjust(learned(ctx), r) } catch (e: Exception) { r }

    fun adjust(l: Learned, r: Route): Route {
        val f = l.factor(r.clock ?: return r)
        if (f == 1.0 || r.time <= 0.0) return r
        val late = r.delay.coerceIn(0.0, r.time)
        val base = r.baseTime
        return r.withTime((r.time - late) * f + late, late).also { it.baseTime = base }
    }

    /** When to leave to arrive at [arriveMs], given the service's own answer [leaveMs] for a trip of [metres]. */
    fun leaveBy(ctx: Context, leaveMs: Long, arriveMs: Long, metres: Double): Long {
        val secs = max(0L, arriveMs - leaveMs) / 1000.0
        if (secs <= 0.0) return leaveMs
        val f = try { learned(ctx).factor(true, metres / secs >= FAST) } catch (e: Exception) { 1.0 }
        return leaveMs - (secs * (f - 1.0) * 1000.0).toLong()
    }
}
