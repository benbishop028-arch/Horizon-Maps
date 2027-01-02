package com.headunit.launcher

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.URLEncoder
import kotlin.math.*

data class LL(val lat: Double, val lon: Double)
data class Step(val off: Double, val maneuver: String, val street: String, val msg: String, val roundExit: Int = 0, val exitNo: String = "", val sign: String = "",
    /** Mapbox's picture of this junction (a motorway junction with the lanes marked), when there is one; "" otherwise. */
    /** At a roundabout: the way you're heading as you come onto it, the way you leave it, and the other roads off it (degrees; -1 unknown). */
    val rbIn: Double = -1.0, val rbOut: Double = -1.0, val rbExits: List<Double> = emptyList(),
    /** Mapbox marks traffic lights / a stop sign at this junction ([lights], [stopSign]), and how many lights it marks on the way to it
     *  ([lightsBefore]), for "At the traffic lights, turn right". */
    val lights: Boolean = false, val stopSign: Boolean = false, val lightsBefore: Int = 0,
    /** The other roads at this junction, as turns from the way you arrive (degrees, 0 ahead, 90 right), for the faint roads on the
     *  turn arrow; null when the route data doesn't say. */
    val sides: List<Double>? = null,
    /** The road number (169, E39) when the road has a name too, shown beside the name; never spoken (desko1973, #297). */
    val ref: String = "",
    /** At a roundabout: how far you turn between the road in and the road out (degrees, right above 0); 0 when not known. */
    val rbTurn: Double = 0.0)
/**
 * A place found or saved. [web]: its website when the search gave one (for its logo; not saved with favourites). [onStreet]: the
 * search service gave the point on the street in front of it (an address's entrance), so it needn't be looked for again.
 * [pos] is the routing point; [pinPos] is the original place location, kept when routing moves a point onto a street.
 */
data class Place(val name: String, val sub: String, val pos: LL, val web: String = "", val onStreet: Boolean = false, val pinPos: LL = pos) {
    /** "28 wrengardens" for "28 Wren Gardens, Alder Holt": the house number and street, to tell one address from two. Blank when not an address. */
    // (worked out once per place: search results are compared with each other many times as you type)
    val addressKey: String by lazy {
        // (only a number then a street: "Flat 2" or "Unit 4" could be in a different building next door)
        val first = name.substringBefore(',').trim().lowercase()
        if (!HOUSE_NUMBER_STREET.containsMatchIn(first)) "" else first.filter { it.isLetterOrDigit() }
    }
    /** The same house as [o]: the same number and street, close together (two search services, spelt a little differently). */
    fun sameAddress(o: Place): Boolean { val k = addressKey; return k.isNotEmpty() && k == o.addressKey && Geo.dist(pos, o.pos) < 300.0 }
}
private val HOUSE_NUMBER_STREET = Regex("^\\d+[a-z]?(?:[-/]\\d+[a-z]?)?\\s+\\p{L}")

/** A live incident. [mag]: how much it holds traffic up, 0 unknown, 1 minor, 2 moderate, 3 major (TomTom's magnitude / Mapbox's impact). */
/** [ends]: [pts] are only its two ends, with no line between. [way]: for a single point, which way it is for (degrees), or -1. */
class Incident(val id: String, val cat: String, val text: String, val delaySec: Int, val pts: List<LL>, val mag: Int = 0, val ends: Boolean = false, val way: Int = -1,
    /** When it is over, in seconds (0: not said). */ val until: Long = 0L)
class Lane(val dirs: List<String>, val follow: String?)
class LaneSec(val off: Double, val end: Double, val lanes: List<Lane>)

class Route(
    val pts: List<LL>,
    val cum: DoubleArray,
    val steps: List<Step>,
    val len: Double,
    val time: Double,
    val delay: Double,
    val lanes: List<LaneSec> = emptyList(),
    /** Traffic level per route segment (point i to i+1): 0 clear, 1 slow, 2 heavy. */
    val sev: IntArray = IntArray(0),
) {
    /** Where [sev]'s 0 means "not known", not clear (only with Horizon's own traffic; null: not in use). */
    @Volatile var unknown: BooleanArray? = null
    /** Live delays along the route (from TomTom's traffic data), used to work out the time left. Replaced whenever fresh traffic arrives. */
    @Volatile var delays: List<DelaySeg> = emptyList()
    /** Seconds the whole route takes with no traffic at all. */
    @Volatile var freeFlow: Double = max(0.0, time - delay)
    /** Actual Mapbox duration for each route segment (point i to i+1), including traffic and vehicle speed caps. */
    @Volatile var segmentTimes: DoubleArray = DoubleArray(0)
    /** Stretches of the route in tunnels, as (from, to) metres along it (from Mapbox's junction data; empty when not known). */
    @Volatile var tunnels: List<Pair<Double, Double>> = emptyList()
    /** Posted speed limits along the route from TomTom's road data (empty when the route came without them, e.g. offline). */
    @Volatile var limits: List<LimitSec> = emptyList()
    /** Closed stretches it still goes along, as (from, to) metres: the traffic service's own, and from the closures reported since. */
    @Volatile var closed: List<Pair<Double, Double>> = emptyList()
    @Volatile var closedInc: List<Pair<Double, Double>> = emptyList()
    /** Incidents on the route that came with it (Mapbox routes carry them; TomTom's are looked up separately). */
    @Volatile var incidents: List<Incident> = emptyList()
    /** Planned for a lorry: "full" (every measurement used: TomTom or offline), "partial" (Mapbox: height, width and weight only),
     *  or "" (a car). Shown as a badge on the route choice. */
    @Volatile var lorry: String = ""
    /** Which service planned it ("mapbox", "tomtom"; "" offline). */
    @Volatile var from: String = ""
    /** The routing response explicitly included a numeric traffic delay (zero is valid, absence is not). */
    var reportedTrafficDelay: Boolean = false
    /** Planned from the device's own roads, with no live traffic in it: the trip card says so. (False once fresh traffic is copied on.) */
    @Volatile var noLive: Boolean = false
    /** On the route choice, with live traffic: what it takes now ([nowTime], 0: not known) and how much of that is delay. */
    @Volatile var nowTime = 0.0
    @Volatile var nowDelay = 0.0
    val shownTime: Double get() = if (nowTime > 0) nowTime else time
    val shownDelay: Double get() = if (nowTime > 0) nowDelay else delay
    /** HERE's live traffic on it (Plus), for the time left; null: none. In memory only, and never learnt from. */
    @Volatile var live: RouteLive? = null
    /** One of your own saved routes (Settings › Places & trips › My routes, #321): its name ("" for a normal route), its id, and the
     *  points along it the route goes through. */
    @Volatile var mine: String = ""
    @Volatile var mineId: String = ""
    @Volatile var mineVia: List<LL> = emptyList()
    /** Picked first for having far fewer turns than the quickest (Prefer simpler routes): labelled "Simplest" on the route choice. */
    @Volatile var simpler: Boolean = false
    /** Metres of it on small roads (residential streets, lanes, service roads), from Mapbox's junction data; -1 when not known
     *  (TomTom and offline routes). For Prefer main roads (#402). */
    @Volatile var minorM: Double = -1.0
    /** The route uses toll roads (Mapbox's junction data, TomTom's toll sections); false when it doesn't or isn't known (offline routes). */
    @Volatile var toll: Boolean = false
    /** The countries (two letters) it pays a toll in, when that was asked for (Avoid tolls only in). */
    @Volatile var tollIn: Set<String> = emptySet()
    /** About what its tolls in Italy cost a car, in euros ([ItalyTolls]); null when not known. */
    @Volatile internal var tollCost: ItalyTolls.Cost? = null
    /** The toll-free route offered next to a quicker one that has tolls (Settings › Routes › Offer a route without tolls): labelled "No tolls". */
    @Volatile var noToll: Boolean = false
    /** The most economical route, offered next to the quickest (Settings › Routes › Eco routes): labelled "Eco" on the route choice. */
    @Volatile var eco: Boolean = false
    /** The most economical route turned out to be this one, so there's no separate card for it. */
    @Volatile var ecoSame: Boolean = false
    /** TomTom's eco route is this one ([eco] and [ecoSame] can be taken off again by the battery estimate, [EcoPolicy.worth]). */
    @Volatile internal var ecoRoad: EcoPolicy.Road? = null
    /** Picked first for keeping to main roads (Prefer main roads): labelled "Main roads" on the route choice. */
    @Volatile var mainRoads: Boolean = false
    /** An offline route's own time before the usual-traffic estimate ([JourneyTimes]) was added; 0 for other routes. */
    @Volatile var baseTime: Double = 0.0
    /** The service's own times along it, before [YourPace] and with its traffic in: what your driving is timed against. */
    @Volatile var clock: YourPace.Clock? = null

    /** The same route taking [secs], [late] of them in traffic, with everything else kept. */
    fun withTime(secs: Double, late: Double = 0.0): Route {
        val n = Route(pts, cum, steps, len, secs, late, lanes, sev)
        n.clock = clock
        n.reportedTrafficDelay = reportedTrafficDelay && late == delay
        n.unknown = unknown; n.noLive = noLive; n.delays = delays; n.segmentTimes = segmentTimes.copyOf(); n.tunnels = tunnels; n.limits = limits; n.closed = closed; n.closedInc = closedInc; n.incidents = incidents; n.lorry = lorry; n.from = from; n.simpler = simpler
        n.minorM = minorM; n.mainRoads = mainRoads; n.toll = toll; n.tollIn = tollIn; n.tollCost = tollCost; n.noToll = noToll; n.eco = eco; n.ecoSame = ecoSame; n.ecoRoad = ecoRoad
        n.baseTime = if (baseTime > 0) baseTime else time
        return n
    }
}

/** The posted limit [ms] (m/s) from [off] to [end] metres along a route. */
class LimitSec(val off: Double, val end: Double, val ms: Double)

/** A stretch of route [off]..[end] metres from the start that is slowed by [secs] seconds. */
/** [jam]: how much of [secs] is on roads that are slow just now, so shown in amber or red. The rest is a clear road that is simply slower than thought: it counts in the time, but isn't called traffic. */
class DelaySeg(val off: Double, val end: Double, val secs: Double, val jam: Double = secs)

/**
 * Live traffic on a route: what it adds ([delays]) and the stretches it knows about ([cover], [share] of the route's length). It is how the roads are
 * now, and a jam hours away will have gone by the time you get there: so it counts in full for the next three quarters of an hour, then less and less, and not at
 * all from three hours on, where the usual traffic is the better guess. [pace]: the route's seconds for each metre (0: everything counts in full).
 */
class RouteLive(val delays: Array<DelaySeg>, val cover: Array<DelaySeg>, val share: Double, val pace: Double = 0.0) {
    /** How much what is [metres] ahead counts, 0 to 1. */
    fun trust(metres: Double): Double = if (pace <= 0) 1.0 else ((GONE - metres * pace) / (GONE - FULL)).coerceIn(0.0, 1.0)
    /** The seconds still to lose from [p] metres along; [jam]: only those in slow traffic. */
    fun late(p: Double, jam: Boolean = false): Double { var s = 0.0; for (d in delays) if (d.end > p) { val a = max(p, d.off); s += (if (jam) d.jam else d.secs) * ((d.end - a) / max(1.0, d.end - d.off)) * trust((a + d.end) / 2 - p) }; return s }
    /** The metres it knows about from [p] on, those far ahead counting for less. */
    fun known(p: Double): Double {
        var s = 0.0
        for (d in cover) { var a = max(p, d.off); while (a < d.end) { val b = min(d.end, a + 5000.0); s += (b - a) * trust((a + b) / 2 - p); a = b } }
        return s
    }
    /** The delays in slow traffic as they count from [p] metres along. */
    fun counted(p: Double): Array<DelaySeg> = Array(delays.size) { i -> delays[i].let { DelaySeg(it.off, it.end, it.jam * trust(max(0.0, (it.off + it.end) / 2 - p))) } }
    /**
     * What to add to the time left from [p] on. [time], [len]: the whole route's own; [usual]: how much of an allowance for the usual traffic that has in
     * it (1.15 is 15% more), which comes off where the real traffic is known.
     */
    fun change(p: Double, time: Double, len: Double, usual: Double): Double =
        late(p) - if (usual > 1.0 && len > 0) time * (known(p) / len) * (1.0 - 1.0 / usual) else 0.0
    private companion object { const val FULL = 45 * 60.0; const val GONE = 180 * 60.0 }
}

object Geo {
    fun rad(d: Double) = d * PI / 180.0

    private val abbr = mapOf("Close" to "Cl", "Road" to "Rd", "Street" to "St", "Avenue" to "Ave", "Drive" to "Dr", "Lane" to "Ln", "Crescent" to "Cres",
        "Gardens" to "Gdns", "Court" to "Ct", "Place" to "Pl", "Terrace" to "Ter", "Grove" to "Gr", "Way" to "Way", "Walk" to "Wk", "Square" to "Sq", "Park" to "Pk")

    /** Short form of a road name for the little pill under the locator: "Duddon Close" becomes "Duddon Cl". */
    fun shortRoad(n: String): String {
        val w = n.trim().split(" ")
        if (w.size < 2) return n.trim()
        val last = abbr[w.last()] ?: return n.trim()
        return (w.dropLast(1) + last).joinToString(" ")
    }
    fun deg(r: Double) = r * 180.0 / PI

    fun dist(a: LL, b: LL): Double {
        val r = 6371000.0
        val dLat = rad(b.lat - a.lat)
        val dLon = rad(b.lon - a.lon)
        val x = sin(dLat / 2).pow(2) + cos(rad(a.lat)) * cos(rad(b.lat)) * sin(dLon / 2).pow(2)
        return 2 * r * asin(sqrt(x))
    }

    fun bearing(a: LL, b: LL): Double {
        val y = sin(rad(b.lon - a.lon)) * cos(rad(b.lat))
        val x = cos(rad(a.lat)) * sin(rad(b.lat)) - sin(rad(a.lat)) * cos(rad(b.lat)) * cos(rad(b.lon - a.lon))
        return (deg(atan2(y, x)) + 360.0) % 360.0
    }

    /** The distance to a turn or a camera on the screen: "Now" once you're on top of it (within about 50 ft), not "20 ft". */
    /** Short distances in yards rather than feet, as on UK road signs (Settings > Units, #723). Set from the units setting. */
    @Volatile var yards = false
    /** Up to about a quarter of a mile, in yards: tens below 100, then fifties. Null further off, where miles are used. */
    fun nearYards(m: Double): Int? {
        val yd = m / 0.9144
        return if (yd < 100) max(10, (yd / 10).roundToInt() * 10) else if (yd < 425) (yd / 50).roundToInt() * 50 else null
    }

    fun fmtNear(m: Double, imperial: Boolean): String = if (m < 15.0) L.t("Now") else fmtDist(m, imperial)

    fun fmtDist(m: Double, imperial: Boolean): String {
        if (imperial) {
            if (yards) nearYards(m)?.let { return "$it yd" }
            val ft = m * 3.28084
            if (!yards && ft < 100) return "${max(10, ((ft / 10).roundToInt()) * 10)} ft"
            if (!yards && ft < 528) return "${max(100, ((ft / 50).roundToInt()) * 50)} ft"
            val mi = m / 1609.344
            return if (mi < 10) String.format("%.1f mi", mi) else "${mi.roundToInt()} mi"
        }
        if (m < 1000) {
            val v = if (m < 100) max(10, ((m / 10).roundToInt()) * 10) else ((m / 50).roundToInt()) * 50
            return "$v m"
        }
        val k = m / 1000.0
        return if (k < 10) String.format("%.1f km", k) else "${k.roundToInt()} km"
    }

    fun fmtDur(sec: Double): String {
        val m = max(0, (sec / 60).roundToInt())
        return if (m < 60) "$m min" else "${m / 60} h ${(m % 60).toString().padStart(2, '0')} min"
    }

    fun spoken(m: Double, imperial: Boolean): String {
        if (imperial) {
            // (spoken distances go in fifties)
            if (yards) nearYards(m)?.let { return L.t("{0} yards", max(50, (it / 50.0).roundToInt() * 50)) }
            val ft = m * 3.28084
            return if (!yards && ft < 528) L.t("{0} feet", ((ft / 50).roundToInt()) * 50) else L.t("{0} miles", String.format(L.locale, "%.1f", m / 1609.344))
        }
        return if (m < 1000) L.t("{0} metres", ((m / 50).roundToInt()) * 50) else L.t("{0} kilometres", String.format(L.locale, "%.1f", m / 1000.0))
    }

    fun ordinal(n: Int): String = L.ordShort(n)

    /** Spoken/short wording for a manoeuvre, e.g. "turn left" or "take the 2nd exit at the roundabout". */
    fun maneuverText(m: String, exit: Int = 0): String {
        val u = m.uppercase()
        if (u.startsWith("ROUNDABOUT")) {
            if (u == "ROUNDABOUT_BACK") return if (exit > 0) L.t("take the {0} exit at the roundabout", L.ordSpoken(exit)) else L.t("go all the way round the roundabout")
            return if (exit > 0) L.t("at the roundabout, take the {0} exit", L.ordSpoken(exit)) else L.t("take the roundabout")
        }
        val t = mapOf(
            "ARRIVE" to "arrive", "ARRIVE_LEFT" to "arrive, destination on the left", "ARRIVE_RIGHT" to "arrive, destination on the right",
            "DEPART" to "head out", "MAKE_UTURN" to "make a U-turn", "TRY_MAKE_UTURN" to "make a U-turn when possible",
            "STRAIGHT" to "continue straight", "FOLLOW" to "continue", "TURN_LEFT" to "turn left", "TURN_RIGHT" to "turn right",
            "SHARP_LEFT" to "turn sharp left", "SHARP_RIGHT" to "turn sharp right", "BEAR_LEFT" to "bear left", "BEAR_RIGHT" to "bear right",
            "KEEP_LEFT" to "keep left", "KEEP_RIGHT" to "keep right", "ENTER_MOTORWAY" to "join the motorway", "ENTER_FREEWAY" to "join the main road",
            "ENTER_HIGHWAY" to "join the main road", "TAKE_EXIT" to "take the exit", "MOTORWAY_EXIT_LEFT" to "take the exit on the left",
            "MOTORWAY_EXIT_RIGHT" to "take the exit on the right", "ENTRANCE_RAMP" to "take the slip road", "SWITCH_PARALLEL_ROAD" to "switch to the parallel road",
            "SWITCH_MAIN_ROAD" to "switch to the main road", "TAKE_FERRY" to "take the ferry",
        )
        return t[u]?.let { L.t(it) } ?: u.lowercase().replace('_', ' ')
    }

    /** The turn name for a roundabout you leave [turn] degrees round from the way you came in (right above 0). */
    /**
     * How far past the start of a roundabout at [from] the route has left it and is heading [out] (degrees), with 20 m to spare; 0 when that
     * isn't within 250 m. The way out has to hold for 30 m: going straight over, the far side of the circle heads that way for a moment too.
     */
    fun roundLength(from: Double, len: Double, out: Double, heading: (Double) -> Double): Double {
        fun off(at: Double) = Math.abs(((heading(at) - out) % 360.0 + 540.0) % 360.0 - 180.0)
        var round = false; var s = from
        while (s <= minOf(len, from + 250.0)) {
            val o = off(s)
            if (o > 25.0) round = true
            else if (round && o < 15.0 && off(minOf(len, s + 15.0)) < 15.0 && off(minOf(len, s + 30.0)) < 15.0) return s + 20.0 - from
            s += 5.0
        }
        return 0.0
    }

    fun roundName(turn: Double) = if (turn > 135 || turn < -135) "ROUNDABOUT_BACK" else if (turn > 25) "ROUNDABOUT_RIGHT" else if (turn < -25) "ROUNDABOUT_LEFT" else "ROUNDABOUT_CROSS"

    /** How far a route turns at a roundabout it enters at point [a] of [pts] and leaves at [b]: from the road in to the road out, about 30 m each. */
    fun roundTurn(pts: List<LL>, a: Int, b: Int): Double {
        if (a <= 0 || b <= a || b >= pts.size - 1) return 0.0
        fun away(from: Int, step: Int): LL { var i = from; while (i + step in pts.indices) { i += step; if (dist(pts[from], pts[i]) >= 30.0) break }; return pts[i] }
        fun brg(p: LL, q: LL) = Math.toDegrees(Math.atan2((q.lon - p.lon) * Math.cos(Math.toRadians(p.lat)), q.lat - p.lat))
        return (brg(pts[b], away(b, 1)) - brg(away(a, -1), pts[a]) + 900.0) % 360.0 - 180.0
    }

    private fun laneFits(dir: String, maneuver: String): Boolean {
        val m = maneuver.uppercase()
        return when {
            m.contains("U_TURN") -> dir.endsWith("U_TURN")
            m.contains("LEFT") -> dir.contains("LEFT")
            m.contains("RIGHT") -> dir.contains("RIGHT")
            else -> dir == "STRAIGHT"
        }
    }

    /** "Stay in the left two lanes" and similar, from the lanes that lead where the route goes. Null when every lane works. */
    fun laneAdvice(sec: LaneSec, maneuver: String, move: Boolean = false): String? {
        val n = sec.lanes.size
        if (n < 2) return null
        val anyFollow = sec.lanes.any { it.follow != null }
        val act = sec.lanes.indices.filter { i -> if (anyFollow) sec.lanes[i].follow != null else sec.lanes[i].dirs.any { laneFits(it, maneuver) } }
        if (act.isEmpty() || act.size == n) return null
        // (the lanes to use aren't side by side: "the left three lanes" was said for the 1st, 4th and 5th of five, so the picture says it
        // alone, GitHub #714)
        if (act.last() - act.first() != act.size - 1) return null
        val cnt = act.size
        // "Use the left two lanes", or for the early call on fast roads "move into the left two lanes"
        val v = if (move) "move into" else "Use"
        val side = when {
            act.first() == 0 -> "left"
            act.last() == n - 1 -> "right"
            cnt == 1 -> return L.t("$v lane {0} from the left", act[0] + 1)
            else -> "middle"
        }
        return if (cnt == 1) L.t("$v the $side lane") else L.t("$v the $side {0} lanes", L.count(cnt))
    }

    /** Short caption shown on the turn card for a roundabout or motorway exit, or blank. */
    fun stepTag(s: Step): String = when {
        s.maneuver.uppercase().startsWith("ROUNDABOUT") && s.roundExit > 0 -> L.t("{0} exit", ordinal(s.roundExit))
        s.exitNo.isNotBlank() -> L.t("Exit {0}", s.exitNo)
        isExit(s.maneuver) -> L.t("Exit")
        else -> ""
    }

    fun isExit(maneuver: String): Boolean = maneuver.uppercase().let { it.startsWith("MOTORWAY_EXIT") || it == "TAKE_EXIT" }

    private val roadNumber = Regex("\\b[A-Z]{1,3} ?[0-9]{1,4}\\b")

    /**
     * A motorway exit named as its sign has it. The route data names the road after the slip road, which can be half a kilometre on: the
     * card said "Rondo Jana Głuszaka Dagaramy" at an exit signed Jasło (desko1973, #760). A road with a number, or one that's on the
     * sign, keeps its name; with no sign the name goes, and the card says to take the exit.
     */
    fun exitNamed(s: Step): Step = when {
        !isExit(s.maneuver) || roadNumber.containsMatchIn(s.street) || roadNumber.containsMatchIn(s.ref) -> s
        s.street.isNotBlank() && s.sign.contains(s.street, true) -> s
        else -> s.copy(street = s.sign.trim(), ref = "")
    }

    /** Angle in degrees (negative = left) used to draw the manoeuvre arrow. */
    fun maneuverAngle(m: String): Float {
        val u = m.uppercase()
        val table = mapOf(
            "TURN_LEFT" to -90f, "TURN_RIGHT" to 90f, "SHARP_LEFT" to -140f, "SHARP_RIGHT" to 140f,
            "BEAR_LEFT" to -35f, "BEAR_RIGHT" to 35f, "KEEP_LEFT" to -22f, "KEEP_RIGHT" to 22f,
            "STRAIGHT" to 0f, "DEPART" to 0f, "FOLLOW" to 0f, "ROUNDABOUT_LEFT" to -90f,
            "ROUNDABOUT_RIGHT" to 90f, "ROUNDABOUT_STRAIGHT" to 0f, "ROUNDABOUT_CROSS" to 0f,
            "ROUNDABOUT_BACK" to 180f, "MAKE_UTURN" to 180f,
        )
        table[u]?.let { return it }
        if (u.contains("LEFT")) return -40f
        if (u.contains("RIGHT")) return 40f
        return 0f
    }
}


object TomTomRest {
    private const val API = "https://api.tomtom.com/maps/orbis"
    private const val CLASSIC = "https://api.tomtom.com/routing/1/calculateRoute"
    private const val SEARCH = "https://api.tomtom.com/search/2/search"

    fun styleUrl(key: String, dark: Boolean, traffic: Boolean): String {
        val d = if (dark) "dark" else "light"
        val k = URLEncoder.encode(key, "UTF-8")
        // (the "-driving" map: TomTom's plain street map has no 3D buildings to show)
        return "$API/assets/styles/0.*/style.json?key=$k&apiVersion=1&map=basic_street-$d-driving" +
            (if (traffic) "&trafficFlow=flow_relative-$d" else "")
    }

    /** A failed request, explained in plain words for the common cases (a missing or wrong key, the daily limit). */
    private fun httpError(code: Int, body: String): IOException = IOException(when (code) {
        401, 403 -> "TomTom didn't accept the API key. Check it in Settings > Keys & accounts (a free key from developer.tomtom.com needs the Search and Routing APIs)"
        429 -> "This TomTom key has reached its daily limit. It resets tomorrow"
        else -> "HTTP $code ${body.take(140)}"
    })

    /**
     * Whether TomTom's refusal ([code], [body]) is worth asking again after a moment: a free key allows only a few requests a second and
     * TomTom can answer one too many with the same "403" as a wrong key, so the first search said the key wasn't accepted (#831).
     */
    fun worthAnother(code: Int, body: String, accepted: Boolean): Boolean = when (code) {
        429 -> !body.contains("day", true) && !body.contains("daily", true)
        403 -> accepted || body.contains("qps", true) || body.contains("rate", true) || body.contains("per second", true)
        else -> false
    }
    /** The parts of TomTom ("search", "routing") that have taken this key since the app started: a "403" from one now is not a wrong key. */
    private val taken: MutableSet<String> = java.util.concurrent.ConcurrentHashMap.newKeySet()

    /** Sends the request, once more after a short wait when it was only one too many at once. Never on the main thread. */
    private fun ask(url: String, method: String, body: String?, type: String?, connectMs: Int, readMs: Int): String {
        val key = url.substringAfter("key=", "").substringBefore('&')
        val part = url.substringAfter("://").substringAfter('/').substringBefore('/') + "|" + key
        var r = Http.request(url, method, body, type, connectMs = connectMs, readMs = readMs, what = "TomTom")
        if (!r.ok && worthAnother(r.code, r.body, part in taken)) {
            Thread.sleep(1100)
            r = Http.request(url, method, body, type, connectMs = connectMs, readMs = readMs, what = "TomTom")
        }
        if (r.ok) { taken += part; return r.body }
        // (TomTom's own words for the refusal, for the problem report; never the key)
        if (r.code == 401 || r.code == 403 || r.code == 429) {
            val said = (if (key.isNotEmpty()) r.body.replace(key, "…") else r.body).replace(Regex("<[^>]*>|\\s+"), " ").trim().take(90)
            NetHealth.note(IOException("HTTP ${r.code} $said"), "TomTom")
        }
        throw httpError(r.code, r.body)
    }

    private fun get(url0: String, connectMs: Int = 15000, readMs: Int = 25000): String = ask(url0, "GET", null, null, connectMs, readMs)

    private fun parsePlaces(arr: JSONArray, q: String, out: MutableList<Place>) {
        for (i in 0 until arr.length()) {
            val x = arr.getJSONObject(i)
            val pos = x.optJSONObject("position") ?: continue
            val addr = x.optJSONObject("address")
            val poi = x.optJSONObject("poi")
            val free = addr?.optString("freeformAddress").orEmpty()
            // a house address: "28 Wren Gardens" with the town, postcode and country under it, as the other search services give it
            // (it was "28 Wren Gardens, Alder Holt" with just the country, so the same house could be listed twice, looking different)
            val num = addr?.optString("streetNumber").orEmpty(); val street = addr?.optString("streetName").orEmpty()
            val house = poi == null && num.isNotBlank() && street.isNotBlank()
            val name = poi?.optString("name")?.takeIf { it.isNotBlank() } ?: (if (house) "$num $street" else free.ifBlank { q })
            val sub = when {
                poi != null -> free
                house -> listOf(addr?.optString("municipality").orEmpty(), addr?.optString("postalCode").orEmpty(), addr?.optString("country").orEmpty())
                    .filter { it.isNotBlank() }.distinct().joinToString(", ")
                else -> addr?.optString("country").orEmpty()
            }
            // the address's entrance on its street, when TomTom gives one: the address point itself can be in the middle of the
            // plot, nearer a road behind the house than the one it's on
            val p = PlacePin.fromTomTom(name, sub, LL(pos.getDouble("lat"), pos.getDouble("lon")), x.optJSONArray("entryPoints"), poi?.optString("url").orEmpty())
            if (p.onStreet) ArrivalSide.note(p.pos, p.pinPos)
            if (out.none { it.name == p.name && Geo.dist(it.pos, p.pos) < 60 }) out += p
        }
    }

    /**
     * What's called [q] (a shop, a chain, "coffee") along a route line, with the seconds each detour adds: TomTom's along-route
     * search, for adding a stop. Up to 20, none further off than [maxDetourSec].
     */
    fun alongText(key: String, q: String, line: List<LL>, maxDetourSec: Int = 1200): List<Pair<Place, Int>> {
        if (line.size < 2) return emptyList()
        val k = URLEncoder.encode(key, "UTF-8")
        val enc = URLEncoder.encode(q, "UTF-8").replace("+", "%20")
        val pts = JSONArray()
        for (p in line) pts.put(JSONObject().put("lat", p.lat).put("lon", p.lon))
        val req = JSONObject().put("route", JSONObject().put("points", pts)).toString()
        val body = post("https://api.tomtom.com/search/2/searchAlongRoute/$enc.json?key=$k&maxDetourTime=$maxDetourSec&limit=20&spreadingMode=auto", req, 8000, 15000)
        val arr = JSONObject(body).optJSONArray("results") ?: JSONArray()
        val out = ArrayList<Pair<Place, Int>>()
        for (i in 0 until arr.length()) {
            val x = arr.getJSONObject(i)
            val one = ArrayList<Place>()
            parsePlaces(JSONArray().put(x), q, one)
            one.firstOrNull()?.let { out += it to x.optInt("detourTime", -1) }
        }
        return out
    }

    /** Every branch of a shop or chain named [q] within [radius] metres of [near] (up to 50), for "See all locations". */
    fun chain(key: String, q: String, near: LL, radius: Int): List<Place> {
        val k = URLEncoder.encode(key, "UTF-8")
        val enc = URLEncoder.encode(q, "UTF-8").replace("+", "%20")
        val out = ArrayList<Place>()
        val url = "https://api.tomtom.com/search/2/poiSearch/$enc.json?key=$k&lat=${near.lat}&lon=${near.lon}&radius=$radius&limit=50&language=en-GB"
        parsePlaces(JSONObject(get(url, 8000, 12000)).optJSONArray("results") ?: JSONArray(), q, out)
        return out
    }

    /**
     * Place search. Tries the fuzzy search (businesses, streets, towns, postcodes) restricted to [country] and biased towards [near],
     * then the Orbis geocoder, then OpenStreetMap's Nominatim, so a name that one source does not know is still found.
     * [country] is an ISO code such as GB; blank means anywhere.
     */
    /** Why TomTom's search failed on the last try (both its searches refused), or null when it worked. */
    @Volatile var lastSearchError: String? = null

    /**
     * The language for TomTom's search results: the app's own where TomTom has it, else "NGT" (each place's own local name).
     * It was always British English, so a search in Taiwan came back with English names wherever TomTom had one (nonoclub #433).
     */
    private fun searchLang(): String = when (com.headunit.launcher.L.lang) {
        "en" -> if (com.headunit.launcher.L.us) "en-US" else "en-GB"; "zh", "zhhk" -> "zh-TW"; "zhs" -> "zh-CN"; "esar", "esmx" -> "es-MX"; "bs" -> "hr-HR"; "nb" -> "no-NO"
        "ja", "ur", "kn", "mr", "uk", "vi", "ml", "ta", "te", "ko", "ca", "th", "he", "ar", "eu", "ms", "id", "sr", "bg", "el", "mk", "sq", "gl", "lt", "fil" -> "NGT"
        else -> com.headunit.launcher.L.locale.toLanguageTag()
    }

    /** [typed]: searched while typing, when OpenStreetMap's Nominatim isn't asked (its rules don't allow that). */
    fun geocode(key: String, country: String, q: String, near: LL?, typed: Boolean = false): List<Place> {
        val lang = searchLang()
        val first = geocodeIn(key, country, q, near, lang, typed)
        // (a language TomTom turned down, or nothing found: once more in English, as it always was)
        return if (lang != "en-GB" && first.isEmpty()) geocodeIn(key, country, q, near, "en-GB", typed) else first
    }

    private fun geocodeIn(key: String, country: String, q: String, near: LL?, lang: String, typed: Boolean): List<Place> {
        val k = URLEncoder.encode(key, "UTF-8")
        val enc = URLEncoder.encode(q, "UTF-8").replace("+", "%20")
        val cc = country.trim().uppercase()
        val out = ArrayList<Place>()
        lastSearchError = null
        // 1. classic fuzzy search
        var classicErr: Exception? = null
        try {
            var url = "$SEARCH/$enc.json?key=$k&limit=15&language=$lang&typeahead=true&minFuzzyLevel=1&maxFuzzyLevel=2&idxSet=POI,Addr,Str,Xstr,Geo,PAD"
            if (cc.isNotEmpty()) url += "&countrySet=$cc"
            if (near != null) url += "&lat=${near.lat}&lon=${near.lon}"
            // (a language this search turns down: the same search in English)
            val res = try { JSONObject(get(url)) } catch (e: Exception) { if (lang == "en-GB") throw e; JSONObject(get(url.replace("&language=$lang", "&language=en-GB"))) }
            val got = res.optJSONArray("results") ?: JSONArray()
            parsePlaces(got, q, out)
            // (a shop or place whose nearest match is a long way off: asked again for round here only, and those put first. The list holds
            // 15, and well-known ones further away could fill it, leaving out the one down the road, Jazz30-06 #709)
            if (NearSearch.wanted(near, out, got.optJSONObject(0)?.optString("type") == "POI")) try {
                val by = ArrayList<Place>()
                parsePlaces(JSONObject(get("$url&radius=${NearSearch.RADIUS_M}")).optJSONArray("results") ?: JSONArray(), q, by)
                NearSearch.merge(by, out)
            } catch (e: Exception) { }
        } catch (e: Exception) { classicErr = e }
        // 1b. the same fuzzy search on TomTom's newer Orbis service: some newer keys are only given the Orbis APIs, and with the
        // classic search refused, names and businesses were never found, only addresses and postcodes (Reddit)
        if (classicErr != null || out.size < 3) try {
            var url = "$API/places/search/$enc.json?key=$k&apiVersion=1&limit=15&language=$lang&typeahead=true&idxSet=POI,Addr,Str,Xstr,Geo,PAD"
            if (cc.isNotEmpty()) url += "&countrySet=$cc"
            if (near != null) url += "&lat=${near.lat}&lon=${near.lon}"
            parsePlaces(JSONObject(get(url)).optJSONArray("results") ?: JSONArray(), q, out)
        } catch (e: Exception) {
            // both refused: said once on screen, so it isn't a silent "no matches"
            if (classicErr != null) lastSearchError = classicErr.message ?: e.message
        }
        // 2. Orbis geocoder
        if (out.size < 4) try {
            var url = "$API/places/geocode/$enc.json?key=$k&apiVersion=1&limit=8"
            if (cc.isNotEmpty()) url += "&countrySet=$cc"
            if (near != null) url += "&lat=${near.lat}&lon=${near.lon}"
            parsePlaces(JSONObject(get(url)).optJSONArray("results") ?: JSONArray(), q, out)
        } catch (e: Exception) { }
        // 3. Nominatim
        if (out.size < 8 && !typed) try {
            OsmSearch.nominatimTurn()
            var url = "https://nominatim.openstreetmap.org/search?format=jsonv2&limit=10&q=$enc"
            if (near != null) url += "&viewbox=${near.lon - 0.5},${near.lat + 0.35},${near.lon + 0.5},${near.lat - 0.35}"
            if (cc.isNotEmpty()) url += "&countrycodes=${cc.lowercase()}"
            val arr = JSONArray(get(url))
            for (i in 0 until arr.length()) {
                val x = arr.getJSONObject(i)
                val disp = x.optString("display_name")
                val p = Place(x.optString("name").ifBlank { disp.substringBefore(',') }, disp.substringAfter(", ", ""), LL(x.getDouble("lat"), x.getDouble("lon")))
                if (out.none { Geo.dist(it.pos, p.pos) < 60 }) out += p
            }
        } catch (e: Exception) { }
        return out
    }

    /** True when the last request was accepted with its requested departure time. */
    @Volatile var departApplied = false

    /** Route preferences applied to every classic routing request: avoid=tollRoads|motorways|ferries|unpavedRoads. */
    @Volatile var avoid: List<String> = emptyList()
    /** Extra settings for an electric car's eco route (empty otherwise): tried first, and dropped if TomTom won't take them. */
    @Volatile var evParams: String = ""
    /** Areas the route must keep out of (clean air zones, a road you asked to avoid): south-west and north-east corners. */
    @Volatile var avoidRects: List<Pair<LL, LL>> = emptyList()
    /** True when the last request had to drop the areas to avoid to find a route at all. */
    @Volatile var avoidDropped = false
    /** Also ask for a toll-free route when the best one has tolls, as a further choice (Settings › Routes › Offer a route without tolls). */
    @Volatile var offerNoToll = false
    /** Settings › Routes › Avoid tolls only in: a route that would pay one in these countries (two letters) is planned without toll roads. */
    @Volatile var tollCountries: Set<String> = emptySet()

    private fun post(url0: String, body: String, connectMs: Int, readMs: Int): String =
        ask(url0, "POST", body, "application/json", connectMs, readMs)

    private fun avoidBody(rects: List<Pair<LL, LL>>): String {
        val arr = JSONArray()
        for ((sw, ne) in rects.take(10)) arr.put(JSONObject()
            .put("southWestCorner", JSONObject().put("latitude", sw.lat).put("longitude", sw.lon))
            .put("northEastCorner", JSONObject().put("latitude", ne.lat).put("longitude", ne.lon)))
        return JSONObject().put("avoidAreas", JSONObject().put("rectangles", arr)).toString()
    }

    /** False once TomTom has refused a request for speed limit sections (then routes are asked for without them). */
    @Volatile private var speedSecOk = true
    /** TomTom answers the request for tunnel sections (if it ever refuses them, they're not asked for again, and that refusal isn't taken
     *  for one of the speed limits, which would have stopped those being asked for too). */
    @Volatile private var tunnelSecOk = true
    /** TomTom answers the request for toll sections (which mark a route as having tolls); not asked again once refused. */
    @Volatile private var tollSecOk = true
    /** The same for the road numbers along the route, only asked for in Italy, where they tell what the tolls cost ([ItalyTolls]). */
    @Volatile private var shieldSecOk = true

    /**
     * TomTom's live traffic along a road already chosen (another service's route): TomTom is given the line itself and times
     * that exact road, with its traffic stretches. [pts] runs from where you are to the end; thinned to at most 400 points.
     * Null when TomTom can't follow it.
     */
    fun timeAlong(key: String, pts: List<LL>): Route? {
        if (pts.size < 2) return null
        var len = 0.0
        for (i in 1 until pts.size) len += Geo.dist(pts[i - 1], pts[i])
        val gap = max(40.0, len / 400.0)
        val keep = ArrayList<LL>()
        keep += pts.first()
        var run = 0.0
        for (i in 1 until pts.size - 1) { run += Geo.dist(pts[i - 1], pts[i]); if (run >= gap) { keep += pts[i]; run = 0.0 } }
        keep += pts.last()
        val k = URLEncoder.encode(key, "UTF-8")
        val a = keep.first(); val b = keep.last()
        val u = "$CLASSIC/${a.lat},${a.lon}:${b.lat},${b.lon}/json?key=$k&traffic=true&routeRepresentation=polyline&sectionType=traffic${Vehicle.tomtom()}"
        val arr = JSONArray()
        for (p in keep) arr.put(JSONObject().put("latitude", p.lat).put("longitude", p.lon))
        val body = try { post(u, JSONObject().put("supportingPoints", arr).toString(), 10000, 15000) } catch (e: IOException) { return null }
        val r = JSONObject(body).optJSONArray("routes")?.optJSONObject(0) ?: return null
        val out = parse(r)
        // it has to be the same road: about the same length as the line it was given
        if (out.len <= 0 || kotlin.math.abs(out.len - len) > max(300.0, len * 0.1)) return null
        return out
    }

    /** The most economical route: not asked for, asked for next to the others, or the only one wanted (staying on it when rerouting). */
    enum class Eco { NO, ALSO, ONLY }

    /** What one route request found out: whether the departure time was taken, and whether the areas to avoid had to be left out. */
    class Outcome { @Volatile var departApplied = false; @Volatile var avoidDropped = false }

    /**
     * [rects]: the areas to keep out of, [avoidRects] unless given (the boxes round clean air zones a route still enters, with those).
     * [outcome]: given, what the request found out goes there and not into [departApplied] and [avoidDropped], which the trip being
     * planned reads (the extra request for clean air zones, whose routes may not be used).
     */
    fun routes(key: String, from: LL, to: LL, alternatives: Boolean, departAtMs: Long = 0L, via: List<LL> = emptyList(), headingDeg: Double = -1.0, quick: Boolean = false,
               eco: Eco = Eco.NO, rects: List<Pair<LL, LL>> = avoidRects, outcome: Outcome? = null): List<Route> {
        fun dropped(v: Boolean) { if (outcome != null) outcome.avoidDropped = v else avoidDropped = v }
        fun applied(v: Boolean) { if (outcome != null) outcome.departApplied = v else departApplied = v }
        dropped(false)
        applied(false)
        // (the toll-free route is timed for the same moment as the others, and offered only when it was: from each request's own
        // answer, not departApplied, which another route request running at the same time can change)
        fun askEco(body: String?): Pair<Route?, Boolean> {
            val (got, dep) = routesWith(key, from, to, false, departAtMs, via, headingDeg, quick, body, eco = true)
            return withNoToll(got, false) { routesWith(key, from, to, false, departAtMs, via, headingDeg, quick, body, noToll = true, eco = true).first }.firstOrNull() to dep
        }
        fun ask(body: String?): List<Route> {
            if (eco == Eco.ONLY) try {
                val (r, dep) = askEco(body)
                if (r != null) { applied(dep); r.eco = true; return listOf(r) }
            } catch (e: IOException) { if (e.message?.startsWith("HTTP") != true) throw e }   // (refused: the quickest instead; no signal or a bad key: that can't help)
            // (at the same time as the others: planning waits for it 3 s at most once those are in)
            val extra = if (eco == Eco.ALSO) java.util.concurrent.FutureTask { askEco(body) }.also { Thread(it, "eco-route").start() } else null
            val (got, dep) = routesWith(key, from, to, alternatives, departAtMs, via, headingDeg, quick, body)
            applied(dep)
            val out = withNoToll(got, !quick) {
                val (free, freeDep) = routesWith(key, from, to, false, if (dep) departAtMs else 0L, via, headingDeg, quick, body, noToll = true)
                if (freeDep == dep) free else emptyList()
            }
            // (any failure, or an answer for another moment: the routes stay as they are)
            val (r, rDep) = try { extra?.get(3, java.util.concurrent.TimeUnit.SECONDS) } catch (e: Exception) { null } finally { extra?.cancel(true) } ?: return out
            return if (r == null || rDep != dep) out else EcoPolicy.merge(out, r)
        }
        if (rects.isEmpty()) return ask(null)
        return try { ask(avoidBody(rects)) }
        catch (e: IOException) {
            val m = e.message ?: ""
            // no way round the areas (or the request was refused): route normally and say so
            if (m == "no signal" || m.startsWith("too many") || m.startsWith("TomTom didn't accept") || m.startsWith("This TomTom key")) throw e
            val r = ask(null)
            dropped(true)
            r
        }
    }

    /**
     * The best route has tolls: a toll-free one is asked for too and offered second (Settings › Routes › Offer a route without
     * tolls). Not when rerouting ([offer] false). Its answer is checked for tolls too, as TomTom's avoid is
     * only a preference, and has to be timed the same way (both for the departure time, or both for now). Any failure of the extra
     * request leaves the routes as they were.
     */
    private fun withNoToll(got: List<Route>, offer: Boolean, ask: () -> List<Route>): List<Route> {
        val top = got.firstOrNull() ?: return got
        // (a toll in a country picked to avoid them in: the toll-free route in its place, on a reroute too)
        val cc = tollCountries
        if (top.tollIn.any { it in cc }) {
            val free = try { ask().firstOrNull() } catch (e: Exception) { null }
            return if (free != null && free.tollIn.none { it in cc }) listOf(free) else got
        }
        if (!offer || !offerNoToll || !top.toll) return got
        val free = try { ask().firstOrNull() } catch (e: Exception) { null } ?: return got
        if (!TollPolicy.worthOffering(top.len, top.time, free.len, free.time, free.toll)) return got
        free.noToll = true
        return (listOf(top, free) + got.drop(1)).take(3)
    }

    private fun routesWith(key: String, from: LL, to: LL, alternatives: Boolean, departAtMs: Long, via: List<LL>, headingDeg: Double, quick: Boolean, avoidJson: String?,
                           noToll: Boolean = false, eco: Boolean = false): Pair<List<Route>, Boolean> {
        val k = URLEncoder.encode(key, "UTF-8")
        val loc = (listOf(from) + via + listOf(to)).joinToString(":") { "${it.lat},${it.lon}" }
        val n = if (alternatives) 2 else 0
        val base = "$API/routing/calculateRoute/$loc/json?key=$k&apiVersion=2&maxAlternatives=$n"
        val iso = if (departAtMs > 0) java.net.URLEncoder.encode(java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ssXXX", java.util.Locale.US).format(java.util.Date(departAtMs)), "UTF-8") else ""
        val dep = if (iso.isNotEmpty()) "&departAt=$iso" else ""
        // (TomTom's routing has no Japanese: an unknown language would fail the route, so British English is asked for there)
        // (and Traditional Chinese guidance is Taiwan's, whatever the phone's region)
        val lang = "&language=" + URLEncoder.encode(when (L.lang) { "ja", "ur", "kn", "mr", "uk", "vi", "ml", "ta", "te", "mk", "sq", "gl", "lt", "fil" -> "en-GB"; "bs" -> "hr-HR"; "nb" -> "no-NO"; "esar", "esmx" -> "es-MX"; "zh" -> "zh-TW"; "zhhk" -> "zh-HK"; "zhs" -> "zh-CN"; else -> L.locale.toLanguageTag() }, "UTF-8")
        // The classic routing API is tried first: it returns turn-by-turn instructions, roundabout exits and lane data.
        // The newer Orbis routing API does not return any guidance, so it is only a fallback for the line itself.
        // ([noToll]: the toll-free route asked for alongside one with tolls)
        val avoids = if (noToll && "tollRoads" !in avoid) avoid + "tollRoads" else avoid
        val prefs = avoids.joinToString("") { "&avoid=$it" } + (if (eco) "&routeType=eco" else "")
        // the direction you are travelling stops the route sending you the wrong way down the road you are on (used when rerouting)
        val hd = if (headingDeg >= 0) "&vehicleHeading=${headingDeg.toInt() % 360}" else ""
        val plain = "$CLASSIC/$loc/json?key=$k&maxAlternatives=$n&traffic=true&routeRepresentation=polyline&instructionsType=text$prefs$hd${Vehicle.tomtom()}"
        // (the line's points to the centimetre: rounded to about a metre, as they come otherwise, it zigzagged a little on straight streets,
        // CroniX-Business #782. The last try goes without, in case a server ever refuses that)
        val classic = "$plain&coordinatePrecision=full"
        val attempts = ArrayList<String>()
        if (quick) {
            // rerouting: only two quick tries, so a weak signal does not leave you waiting through ten slow requests
            attempts += "$classic$lang&sectionType=traffic&sectionType=lanes&sectionType=tunnel"
            attempts += "$classic$lang&sectionType=traffic&sectionType=lanes"
            attempts += plain
        } else {
        if (dep.isNotEmpty()) {
            attempts += "$classic$dep$lang&sectionType=traffic&sectionType=lanes&sectionType=tunnel"
            attempts += "$classic$dep$lang&sectionType=traffic&sectionType=lanes"
            attempts += "$classic$dep&sectionType=traffic&sectionType=lanes"
            attempts += "$classic$dep"
        }
        attempts += "$classic$lang&sectionType=traffic&sectionType=lanes&sectionType=tunnel"
        attempts += "$classic$lang&sectionType=traffic&sectionType=lanes"
        attempts += "$classic&sectionType=traffic&sectionType=lanes"
        attempts += "$classic&sectionType=traffic"
        attempts += plain
        // the Orbis fallback cannot take areas to avoid, so it is only used for ordinary requests
        // (nor a lorry's size: a lorry gets no route rather than a car's one under a low bridge)
        // (nor for the toll-free route: it can't be told to keep off toll roads, so its route could have them)
        if (avoidJson == null && !Vehicle.lorry && !noToll) {
            if (dep.isNotEmpty()) attempts += "$base$dep&sectionType=traffic"
            attempts += "$base&traffic=live&sectionType=traffic"
            attempts += base
        }
        }
        // ask for the posted speed limits along the route too (exact for the road you are actually on); if this server ever
        // refuses that, it is remembered and not asked again
        if (speedSecOk) {
            val withLimits = ArrayList<String>()
            for (u in attempts) { if (u.contains("sectionType=lanes")) withLimits += "$u&sectionType=speedLimit"; withLimits += u }
            attempts.clear(); attempts.addAll(withLimits)
        }
        if (!tunnelSecOk) attempts.removeAll { it.contains("sectionType=tunnel") }
        // the toll sections (usage-based tolls and vignettes), so a route with tolls is known and a toll-free one can be offered:
        // only when that's on (or a car's tolls in Italy can be worked out) and not rerouting, each request with lanes tried first
        // with them. Refused, and then taken without them, they're not asked again (a refusal can also mean no route at all, which
        // says nothing about them). The road numbers go on top of those and are given up first, so a server that refuses only
        // them still tells where the tolls are
        val italy = !quick && !Vehicle.lorry && (listOf(from, to) + via).any { ItalyTolls.inItaly(it) }
        val shields = italy && shieldSecOk
        val tollQ = "&sectionType=toll&sectionType=tollVignette" + (if (tollCountries.isEmpty() && !italy) "" else "&sectionType=country")
        val shieldQ = "&sectionType=roadShields"
        if (tollSecOk && ((offerNoToll && !quick) || italy || tollCountries.isNotEmpty())) {
            val withTolls = ArrayList<String>()
            for (u in attempts) {
                if (u.contains("sectionType=lanes")) { if (shields) withTolls += u + tollQ + shieldQ; withTolls += u + tollQ }
                withTolls += u
            }
            attempts.clear(); attempts.addAll(withTolls)
        }
        // (the toll-free route: only requests that bring the toll sections, so its answer is known to have none, and two tries at
        // most, as it's asked for after the routes are already found)
        if (noToll) {
            val withTolls = attempts.filter { it.endsWith(if (shields) tollQ + shieldQ else tollQ) }.take(2)
            if (withTolls.isEmpty()) return emptyList<Route>() to false
            attempts.clear(); attempts.addAll(withTolls)
        }
        // (the eco route is an extra too: three tries at most, with the electric car's figures, without them, and with only the sections it can't
        // do without. A refusal here says nothing about the sections, as it can be those figures that weren't liked)
        if (eco) {
            val full = attempts.first(); val bare = "$classic$dep$lang&sectionType=traffic&sectionType=lanes" + (if (full.contains(tollQ)) tollQ else "")
            attempts.clear(); attempts += listOf(full.replace("&sectionType=traffic", "$evParams&sectionType=traffic"), full, bare).distinct()
        }
        // (the toll-free route, asked for after the routes are already found, waits less)
        val connectMs = if (quick || noToll || eco) 8000 else 15000
        val readMs = if (quick) 12000 else if (noToll || eco) 15000 else 25000
        var body: String? = null
        var last: IOException? = null
        var refused: String? = null
        var tollRefused = false
        var shieldRefused = false
        var applied = false
        for ((idx, u) in attempts.withIndex()) {
            if (eco && Thread.currentThread().isInterrupted) break   // (nobody waits for the eco route any more: no more of the daily limit for it)
            try {
                body = if (avoidJson != null && u.startsWith(CLASSIC)) post(u, avoidJson, connectMs, readMs)
                else get(u, connectMs, readMs)
                tollRefused = refused == u + tollQ
                shieldRefused = refused == u + shieldQ
                applied = departAtMs > 0 && u.contains("departAt="); break
            }
            catch (e: IOException) {
                last = e
                val m = e.message ?: ""
                refused = if (m.startsWith("HTTP 400")) u else null
                if ((noToll || eco) && !m.startsWith("HTTP 400")) break
                if (eco) continue
                // (a request with the toll sections refused: the same one without them comes next and tells whether it was them;
                // the same for the road numbers)
                if (u.endsWith(tollQ) || u.endsWith(shieldQ)) { if (!m.startsWith("HTTP") || m.startsWith("HTTP 401") || m.startsWith("HTTP 403") || m.startsWith("HTTP 429")) break; continue }
                if (m.startsWith("HTTP 400") && u.contains("sectionType=tunnel")) tunnelSecOk = false
                else if (m.startsWith("HTTP 400") && u.contains("sectionType=speedLimit")) speedSecOk = false
                // no signal, a bad key or too many requests: trying the other request variants cannot help (and only uses up the quota)
                if (!m.startsWith("HTTP") || m.startsWith("HTTP 401") || m.startsWith("HTTP 403") || m.startsWith("HTTP 429")) break
            }
        }
        if (body == null) {
            val m = last?.message ?: ""
            if (!eco || quick) NetHealth.note(last, "TomTom route")   // (next to the others, they say it themselves)
            // a refused key or a used-up daily limit comes back already explained ("TomTom didn't accept the API key…"): that isn't
            // "no signal". Turning it into one stopped the switch to Mapbox and left the route waiting for a signal that was there
            // all along, starting only when TomTom happened to answer, or never (GitHub #269, #281, #291)
            val explained = m.startsWith("TomTom didn't accept") || m.startsWith("This TomTom key")
            throw IOException(if (explained) m else if (!m.startsWith("HTTP")) "no signal" else if (m.startsWith("HTTP 429")) "too many requests, try again in a moment" else m.ifBlank { "Routing failed" })
        }
        val arr = JSONObject(body).optJSONArray("routes") ?: JSONArray()
        val got = (0 until arr.length()).map { parse(arr.getJSONObject(it), italy) }
        // (refused with the toll sections, or the road numbers, and then a route without them: this server won't give them)
        if (!eco && got.isNotEmpty()) { if (shieldRefused) shieldSecOk = false; if (tollRefused) tollSecOk = false }
        return got to applied
    }

    /** What to ask TomTom's search for each kind of place. */
    private fun poiQuery(kind: String) = when (kind) {
        "fuel" -> "petrol station"; "charging" -> "electric vehicle station"; "parking" -> "parking"
        "food" -> "restaurant"; "coffee" -> "cafe"; "groceries" -> "supermarket"; "toilets" -> "toilet"; "services" -> "rest area"; else -> PlaceWords.of(kind)?.tomtom ?: kind
    }

    private fun poiResult(x: JSONObject, kind: String, from: LL): Nearby? {
        val pos = x.optJSONObject("position") ?: return null
        val p = LL(pos.getDouble("lat"), pos.getDouble("lon"))
        val poi = x.optJSONObject("poi")
        val addr = x.optJSONObject("address")
        val name = poi?.optString("name")?.takeIf { it.isNotBlank() } ?: PlaceWords.title(kind) ?: Overpass.kindLabel(kind)
        if (kind == "parking" && !PublicParking.nameOk(name)) return null
        val extra = ArrayList<String>()
        poi?.optJSONArray("brands")?.optJSONObject(0)?.optString("name")?.takeIf { it.isNotBlank() && !name.contains(it, true) }?.let { extra += it }
        poi?.optJSONArray("categories")?.optString(0)?.takeIf { it.isNotBlank() && kind in setOf("food", "coffee") }?.let { extra += it.replaceFirstChar { c -> c.uppercase() } }
        val street = addr?.optString("streetName").orEmpty().ifBlank { addr?.optString("municipality").orEmpty() }
        val d = if (x.has("dist")) x.optDouble("dist", 0.0) else Geo.dist(from, p)
        // chargers: the fastest power and the plug types ("350 kW · CCS, Type 2"), and the id for live availability
        var chargeId = ""
        if (kind == "charging") {
            chargeId = x.optJSONObject("dataSources")?.optJSONObject("chargingAvailability")?.optString("id").orEmpty()
            val cons = x.optJSONObject("chargingPark")?.optJSONArray("connectors")
            if (cons != null && cons.length() > 0) {
                var kw = 0.0
                val types = LinkedHashSet<String>()
                for (i in 0 until cons.length()) {
                    val cn = cons.optJSONObject(i) ?: continue
                    kw = max(kw, cn.optDouble("ratedPowerKW", 0.0))
                    plugName(cn.optString("connectorType"))?.let { types += it }
                }
                // Preserve the provider/brand collected above for the EV provider filter.
                if (kw > 0) extra += "${Math.round(kw)} kW"
                if (types.isNotEmpty()) extra += types.take(3).joinToString(", ")
            }
        }
        return Nearby(Place(name, street, p), d, extra.joinToString(" · "), chargeId = chargeId)
    }

    private fun plugName(t: String): String? = when {
        t.contains("Combo", true) || t.contains("CCS", true) -> "CCS"
        t.contains("Chademo", true) -> "CHAdeMO"
        t.contains("Type2", true) || t.contains("Type 2", true) -> "Type 2"
        t.contains("Tesla", true) -> "Tesla"
        t.contains("Type1", true) -> "Type 1"
        t.isBlank() -> null
        else -> null
    }

    /**
     * Live availability at a charger (TomTom's EV charging availability, with your key): how many connectors are free and how many
     * there are, or null when the operator doesn't share it (or the lookup failed).
     */
    fun chargingFree(key: String, id: String): Pair<Int, Int>? = try {
        val k = URLEncoder.encode(key, "UTF-8")
        val body = get("https://api.tomtom.com/search/2/chargingAvailability.json?key=$k&chargingAvailability=" + URLEncoder.encode(id, "UTF-8"), 6000, 8000)
        val cons = JSONObject(body).optJSONArray("connectors")
        var free = 0; var total = 0
        if (cons != null) for (i in 0 until cons.length()) {
            val c = cons.optJSONObject(i) ?: continue
            total += c.optInt("total", 0)
            free += c.optJSONObject("availability")?.optJSONObject("current")?.optInt("available", 0) ?: 0
        }
        if (total > 0) free.coerceAtMost(total) to total else null
    } catch (e: Exception) { null }

    /** Places of a kind around [c] from TomTom's search (fast, and works wherever there is signal). */
    fun poiNearby(key: String, kind: String, c: LL, radius: Int): List<Nearby> {
        val k = URLEncoder.encode(key, "UTF-8")
        val q = URLEncoder.encode(poiQuery(kind), "UTF-8").replace("+", "%20")
        val body = get("https://api.tomtom.com/search/2/categorySearch/$q.json?key=$k&lat=${c.lat}&lon=${c.lon}&radius=$radius&limit=25&language=en-GB", 8000, 12000)
        val arr = JSONObject(body).optJSONArray("results") ?: JSONArray()
        return (0 until arr.length()).mapNotNull { poiResult(arr.getJSONObject(it), kind, c) }
    }

    /** Places of a kind along a route line, with how many seconds each detour adds (TomTom's along-route search). */
    fun poiAlong(key: String, kind: String, line: List<LL>, maxDetourSec: Int = 900): List<Pair<Nearby, Int>> {
        if (line.size < 2) return emptyList()
        val k = URLEncoder.encode(key, "UTF-8")
        val q = URLEncoder.encode(poiQuery(kind), "UTF-8").replace("+", "%20")
        val pts = JSONArray()
        for (p in line) pts.put(JSONObject().put("lat", p.lat).put("lon", p.lon))
        val req = JSONObject().put("route", JSONObject().put("points", pts)).toString()
        val body = post("https://api.tomtom.com/search/2/searchAlongRoute/$q.json?key=$k&maxDetourTime=$maxDetourSec&limit=20&spreadingMode=auto", req, 8000, 15000)
        val arr = JSONObject(body).optJSONArray("results") ?: JSONArray()
        return (0 until arr.length()).mapNotNull { i ->
            val x = arr.getJSONObject(i)
            poiResult(x, kind, line.first())?.let { it to x.optInt("detourTime", -1) }
        }
    }

    /** When to leave to arrive at [arriveAtMs] (TomTom's predicted traffic for that time), or null if it can't say. */
    fun departureFor(key: String, from: LL, to: LL, via: List<LL>, arriveAtMs: Long): Long? {
        val k = URLEncoder.encode(key, "UTF-8")
        val loc = (listOf(from) + via + listOf(to)).joinToString(":") { "${it.lat},${it.lon}" }
        val iso = URLEncoder.encode(java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ssXXX", java.util.Locale.US).format(java.util.Date(arriveAtMs)), "UTF-8")
        val prefs = avoid.joinToString("") { "&avoid=$it" }
        val body = get("$CLASSIC/$loc/json?key=$k&arriveAt=$iso&traffic=true&routeRepresentation=none$prefs", 10000, 20000)
        val sum = JSONObject(body).optJSONArray("routes")?.optJSONObject(0)?.optJSONObject("summary") ?: return null
        val dep = sum.optString("departureTime")
        if (dep.isNotBlank()) try { return java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ssXXX", java.util.Locale.US).parse(dep)?.time } catch (e: Exception) { }
        val secs = sum.optDouble("travelTimeInSeconds", -1.0)
        return if (secs > 0) arriveAtMs - (secs * 1000).toLong() else null
    }

    /**
     * Why the last traffic incident request was turned down (for the problem report), and how many in a row were. A third in a
     * row pauses them for half an hour: on TomTom's dashboard a third of these requests failed, and each retry used up the key's
     * allowance for nothing. The first good answer starts them again.
     */
    @Volatile var lastIncidentError: String? = null
    @Volatile private var incidentFails = 0
    @Volatile private var incidentsPausedUntil = 0L
    /** TomTom refused the app's language for the incident words once: it goes without one from then on. */
    @Volatile private var incidentLangRefused = false

    fun incidents(key: String, minLon: Double, minLat: Double, maxLon: Double, maxLat: Double): List<Incident> {
        if (System.currentTimeMillis() < incidentsPausedUntil) throw IOException("Traffic incidents paused after repeated refusals: " + (lastIncidentError ?: ""))
        val out = try { incidentsOnce(key, minLon, minLat, maxLon, maxLat, incidentLangRefused) }
        catch (e: IOException) {
            val m = e.message.orEmpty()
            // a refusal that names the language is asked once more without it
            val langIssue = m.startsWith("HTTP 4") && (m.contains("language", true) || m.contains("locale", true)) && !incidentLangRefused
            if (langIssue) {
                incidentLangRefused = true
                try { incidentsOnce(key, minLon, minLat, maxLon, maxLat, true).also { lastIncidentError = null; incidentFails = 0 } }
                catch (e2: IOException) { noteIncidentFailure(e2); throw e2 }
            } else { noteIncidentFailure(e); throw e }
        }
        lastIncidentError = null; incidentFails = 0
        return out
    }

    private fun noteIncidentFailure(e: IOException) {
        val m = e.message.orEmpty()
        // (only TomTom turning the request down counts: a lost signal is not a refusal)
        if (!m.startsWith("HTTP 4")) return
        lastIncidentError = m
        if (++incidentFails >= 3) incidentsPausedUntil = System.currentTimeMillis() + 30 * 60_000L
    }

    private fun incidentsOnce(key: String, minLon: Double, minLat: Double, maxLon: Double, maxLat: Double, noLang: Boolean): List<Incident> {
        // the incident's words ("Police directing traffic") in the app's language where TomTom has it, English otherwise (desko1973,
        // #240: they came in English in Polish). Only languages TomTom's traffic service lists, as an unknown one could fail the request
        val ttLang = when (com.headunit.launcher.L.lang) {
            "ar" -> "ar"; "cs" -> "cs-CZ"; "da" -> "da-DK"; "de" -> "de-DE"; "el" -> "el-GR"; "es", "esar", "esmx" -> "es-ES"; "fi" -> "fi-FI"
            "fr" -> "fr-FR"; "he" -> "he-IL"; "hu" -> "hu-HU"; "id" -> "id-ID"; "it" -> "it-IT"; "nb" -> "nb-NO"; "nl" -> "nl-NL"; "pl" -> "pl-PL"
            "pt" -> "pt-PT"; "ptbr" -> "pt-BR"; "ro" -> "ro-RO"; "ru" -> "ru-RU"; "sk" -> "sk-SK"; "sv" -> "sv-SE"; "tr" -> "tr-TR"; else -> "en-GB"
        }
        val url0 = "$API/traffic/incidents/details?apiVersion=2&timeValidity=present" + (if (noLang) "" else "&language=$ttLang") + "&bbox=$minLon,$minLat,$maxLon,$maxLat"
        // (TomTom turns down the whole request for a field it doesn't know: the delay is "delayInSeconds", and asking for "delay"
        // failed almost every incident check with a 400, bijindas #225)
        val body = Http.text(url0, connectMs = 15000, readMs = 25000, what = "TomTom incidents",
            headers = mapOf(
                "TomTom-Api-Key" to key,
                "Attributes" to "incidents(geometry(type,coordinates),properties(id,iconCategory,magnitudeOfDelay,delayInSeconds,from,to,roadNumbers,events(description)))",
                "TomTom-Api-Version" to "2"),
            errors = { code, b -> IOException("HTTP $code ${b.take(120)}") })
        val arr = JSONObject(body).optJSONArray("incidents") ?: JSONArray()
        val out = ArrayList<Incident>()
        for (i in 0 until arr.length()) {
            try {
                val o = arr.optJSONObject(i) ?: continue
                val pr = o.getJSONObject("properties")
                val g = o.getJSONObject("geometry")
                val co = g.getJSONArray("coordinates")
                val pts = ArrayList<LL>()
                if (g.optString("type") == "Point") pts += LL(co.getDouble(1), co.getDouble(0))
                else for (n in 0 until co.length()) { val q = co.getJSONArray(n); pts += LL(q.getDouble(1), q.getDouble(0)) }
                if (pts.isEmpty()) continue
                val ev = pr.optJSONArray("events")?.optJSONObject(0)?.optString("description").orEmpty()
                // TomTom gives the kind as a number (and the delay as "delay"): both were read wrongly before, so its jams had no
                // delay and no colour, and its closures and roadworks were never recognised
                val cat = when (pr.optInt("iconCategory", -1)) {
                    1 -> "accident"; 6 -> "jam"; 7 -> "laneClosed"; 8 -> "roadClosed"; 9 -> "roadWorks"
                    2, 3, 4, 5, 10, 11, 14 -> "danger"
                    else -> pr.optString("iconCategory").let { if (it.isNotEmpty() && !it[0].isDigit()) it else "other" }
                }
                // (a closure whose description says it's only a lane)
                out += Incident(pr.optString("id"), if (cat == "roadClosed" && ev.contains("lane", true)) "laneClosed" else cat, ev, pr.optInt("delay", pr.optInt("delayInSeconds", 0)), pts, pr.optInt("magnitudeOfDelay", 0).coerceIn(0, 3))
            } catch (e: Exception) { /* skip bad entry */ }
        }
        return out
    }

    /** The address at [p] in the country's own order: the house and street, then the town. Null when there's none within 200 m. */
    fun addressAt(key: String, p: LL): Pair<String, String>? {
        val body = get("https://api.tomtom.com/search/2/reverseGeocode/${p.lat},${p.lon}.json?key=${URLEncoder.encode(key, "UTF-8")}&radius=200", 6000, 8000)
        val a = JSONObject(body).optJSONArray("addresses")?.optJSONObject(0)?.optJSONObject("address") ?: return null
        return splitAddress(a.optString("freeformAddress"))
    }

    /** "22 Station Road, Romsey" as its first part and the rest; null when blank. */
    internal fun splitAddress(s: String): Pair<String, String>? = s.trim().takeIf { it.isNotEmpty() }?.let { it.substringBefore(',').trim() to it.substringAfter(',', "").trim() }

    /** Posted speed limit at [p] (m/s) from TomTom's own road data, or null when it has none there. [heading] picks the right carriageway. */
    /** A limit from TomTom's reverse geocoder, with the road it belongs to (to check it's the road you're on). */
    class RoadLimit(val ms: Double, val street: String, val refs: List<String>)

    fun speedLimit(key: String, p: LL, heading: Double): RoadLimit? {
        val k = URLEncoder.encode(key, "UTF-8")
        val hd = if (heading >= 0) "&heading=${heading.toInt() % 360}" else ""
        // a tight radius: a wide one happily returns the limit of a side road or a parallel slip road
        val body = get("https://api.tomtom.com/search/2/reverseGeocode/${p.lat},${p.lon}.json?key=$k&returnSpeedLimit=true&radius=25$hd", 6000, 8000)
        val addr = JSONObject(body).optJSONArray("addresses")?.optJSONObject(0)?.optJSONObject("address") ?: return null
        val v = addr.optString("speedLimit").trim().uppercase()
        val m = Regex("^([0-9]+(?:\\.[0-9]+)?)\\s*(KPH|MPH)$").find(v) ?: return null
        val n = m.groupValues[1].toDouble()
        if (n <= 0.0) return null
        val ra = addr.optJSONArray("routeNumbers")
        val refs = if (ra == null) emptyList() else (0 until ra.length()).map { ra.optString(it) }.filter { it.isNotBlank() }
        return RoadLimit(if (m.groupValues[2] == "MPH") n * 0.44704 else n / 3.6, addr.optString("streetName").ifBlank { addr.optString("street") }, refs)
    }

    private fun snake(m: String) = m.replace(Regex("([a-z0-9])([A-Z])"), "$1_$2").uppercase()

    private fun ll(o: JSONObject) = LL(
        if (o.has("latitude")) o.getDouble("latitude") else o.getDouble("lat"),
        if (o.has("longitude")) o.getDouble("longitude") else if (o.has("lon")) o.getDouble("lon") else o.getDouble("lng"),
    )

    private fun parse(r: JSONObject, italy: Boolean = false): Route {
        val pts = ArrayList<LL>()
        val legs = r.optJSONArray("legs") ?: JSONArray()
        for (i in 0 until legs.length()) {
            val p = legs.getJSONObject(i).optJSONArray("points") ?: continue
            for (n in 0 until p.length()) pts += ll(p.getJSONObject(n))
        }
        val cum = DoubleArray(pts.size)
        for (i in 1 until pts.size) cum[i] = cum[i - 1] + Geo.dist(pts[i - 1], pts[i])
        val insArr = r.optJSONObject("guidance")?.optJSONArray("instructions") ?: r.optJSONArray("instructions") ?: JSONArray()
        // (TomTom's own metres don't quite match ours: see [RouteMetres])
        val said = r.optJSONObject("summary")?.optDouble("lengthInMeters", 0.0) ?: 0.0
        fun own(i: JSONObject) = RouteMetres.own(if (i.has("routeOffsetInMeters")) i.getDouble("routeOffsetInMeters") else i.optDouble("offsetInMeters", 0.0), i.optInt("pointIndex", -1), cum, said)
        // (where each step came from an exit instruction inside a roundabout rather than the roundabout's own: see below)
        val fromExit = HashSet<Int>()
        val steps0 = (0 until insArr.length()).map {
            val i = insArr.getJSONObject(it)
            val street = i.optString("street").ifBlank {
                i.optJSONObject("nextRoadInformation")?.optJSONObject("streetName")?.optString("text").orEmpty()
            }.ifBlank { i.optJSONArray("roadNumbers")?.optString(0).orEmpty() }
            var man = snake(i.optString("maneuver", "STRAIGHT"))
            // TomTom's "take the exit" has no side of its own: the card drew it straight on (TheHairforce, #617). The side comes from the angle
            if (man == "TAKE_EXIT") {
                val ang = i.optDouble("turnAngleInDecimalDegrees", 0.0)
                man = if (ang < -3.0 || (ang <= 3.0 && i.optString("drivingSide").equals("LEFT", true))) "MOTORWAY_EXIT_LEFT" else "MOTORWAY_EXIT_RIGHT"
            }
            val rx = i.optInt("roundaboutExitNumber", 0)
            if (i.optString("junctionType").equals("ROUNDABOUT", true) && !man.startsWith("ROUNDABOUT") && !man.startsWith("ARRIVE")) {
                if (rx == 0) fromExit += it
                // These are all drawn as a roundabout (never a plain turn arrow): the angle just says which way the exit points
                val ang = i.optDouble("turnAngleInDecimalDegrees", 0.0)
                man = Geo.roundName(ang)
            }
            Step(
                own(i),
                man, street,
                i.optString("message").ifBlank { i.optString("instructionMessage") },
                rx, i.optString("exitNumber"), i.optString("signpostText"),
                // the road number (E39, 169) beside the name, as on Mapbox's routes (desko1973, #371)
                ref = i.optJSONArray("roadNumbers")?.optString(0).orEmpty().trim().let { n -> if (street.isNotBlank() && !n.equals(street, true) && n.length <= 8) n else "" },
                rbTurn = if (man.startsWith("ROUNDABOUT")) i.optDouble("turnAngleInDecimalDegrees", 0.0) else 0.0,
            )
        }
        // A roundabout can come as two instructions, one entering it (with the exit number) and one for leaving it, a few metres on, which
        // was said and shown as a second roundabout: "at the roundabout, take the second exit", then again after 50 m. The leaving one,
        // with no exit number of its own and close behind a roundabout step, is folded into it, as Mapbox's are.
        val steps = ArrayList<Step>()
        for ((n, s) in steps0.withIndex()) {
            val prev = steps.lastOrNull()
            if (n in fromExit && prev != null && prev.maneuver.startsWith("ROUNDABOUT") && s.off - prev.off < 200.0) continue
            steps += s
        }
        val laneSecs = ArrayList<LaneSec>()
        val sev = IntArray(max(0, pts.size - 1))
        val delays = ArrayList<DelaySeg>()
        val shut = ArrayList<Pair<Double, Double>>()
        try {
            val secs = r.optJSONArray("sections") ?: JSONArray()
            for (n in 0 until secs.length()) {
                val sec = secs.getJSONObject(n)
                if (!sec.optString("sectionType").equals("TRAFFIC", true)) continue
                val a = sec.optInt("startPointIndex", 0).coerceIn(0, sev.size)
                val b = sec.optInt("endPointIndex", a).coerceIn(0, sev.size)
                val mag = sec.optInt("magnitudeOfDelay", 0)
                val cat = sec.optString("simpleCategory")
                // judge each stretch by how much slower than free-flowing it really is, so roadworks and tiny slowdowns are not painted as jams
                val segLen = cum[b] - cum[a]
                val delay = sec.optDouble("delayInSeconds", 0.0)
                val crawl = sec.optDouble("effectiveSpeedInKmh", -1.0)
                val perKm = if (segLen > 50) delay / (segLen / 1000.0) else 0.0
                // how many times longer the stretch takes than it would with no traffic
                val slow = if (crawl > 1.0 && segLen > 50) { val t = segLen / (crawl / 3.6); if (t - delay > 1.0) t / (t - delay) else 3.0 } else 1.0
                val closed = cat.equals("ROAD_CLOSURE", true)
                if (closed && b > a) shut += cum[a] to cum[b]
                val level = when {
                    closed || mag == 3 || (delay >= 45.0 && (slow >= 2.2 || perKm >= 100.0)) || (crawl in 0.0..12.0 && segLen > 150 && delay >= 40.0) -> 2
                    (delay >= 20.0 && (slow >= 1.35 || perKm >= 40.0)) || (mag == 2 && delay >= 20.0) -> 1
                    else -> 0
                }
                if (delay >= 5.0 && b > a) delays += DelaySeg(cum[a], cum[b], delay)
                if (level > 0) for (i in a until b) sev[i] = max(sev[i], level)
            }
        } catch (e: Exception) { /* traffic colouring is optional */ }
        try {
            val secs = r.optJSONArray("sections") ?: JSONArray()
            for (n in 0 until secs.length()) {
                val sec = secs.getJSONObject(n)
                if (!sec.optString("sectionType").equals("LANES", true)) continue
                val a = sec.optInt("startPointIndex", 0).coerceIn(0, max(0, pts.size - 1))
                val b = sec.optInt("endPointIndex", a).coerceIn(0, max(0, pts.size - 1))
                val la = sec.optJSONArray("lanes") ?: continue
                val lanes = (0 until la.length()).map { li ->
                    val lo = la.getJSONObject(li)
                    val da = lo.optJSONArray("directions") ?: JSONArray()
                    Lane((0 until da.length()).map { snake(da.optString(it)) }, lo.optString("follow").takeIf { it.isNotBlank() }?.let { snake(it) })
                }
                if (lanes.isNotEmpty() && pts.isNotEmpty()) laneSecs += LaneSec(cum[a], cum[b], lanes)
            }
        } catch (e: Exception) { /* lane data is optional */ }
        val limits = ArrayList<LimitSec>()
        try {
            val secs = r.optJSONArray("sections") ?: JSONArray()
            for (n in 0 until secs.length()) {
                val sec = secs.getJSONObject(n)
                val t = sec.optString("sectionType").replace("_", "")
                if (!t.equals("SPEEDLIMIT", true)) continue
                val kmh = sec.optDouble("maxSpeedLimitInKmh", sec.optDouble("speedLimitInKmh", -1.0))
                if (kmh.isNaN() || kmh <= 0.0 || kmh > 200.0 || pts.isEmpty()) continue
                val a = sec.optInt("startPointIndex", 0).coerceIn(0, pts.size - 1)
                val b = sec.optInt("endPointIndex", a).coerceIn(0, pts.size - 1)
                if (b > a) limits += LimitSec(cum[a], cum[b], kmh / 3.6)
            }
            limits.sortBy { it.off }
        } catch (e: Exception) { /* speed limits are optional */ }
        // the tunnels (TomTom's own sections), so the arrow carries on through one to its far end when the GPS goes (desko1973, #480)
        val tunnelSecs = ArrayList<Pair<Double, Double>>()
        try {
            val secs = r.optJSONArray("sections") ?: JSONArray()
            for (n in 0 until secs.length()) {
                val sec = secs.getJSONObject(n)
                if (!sec.optString("sectionType").equals("TUNNEL", true) || pts.isEmpty()) continue
                val a = sec.optInt("startPointIndex", 0).coerceIn(0, pts.size - 1)
                val b = sec.optInt("endPointIndex", a).coerceIn(0, pts.size - 1)
                if (b > a && cum[b] - cum[a] >= 60.0) tunnelSecs += cum[a] to cum[b]
            }
            tunnelSecs.sortBy { it.first }
        } catch (e: Exception) { /* tunnels are optional */ }
        val s = r.optJSONObject("summary")
        // toll roads on the way (TomTom's toll and vignette sections, when they were asked for): for Offer a route without tolls
        val toll = try {
            val secs = r.optJSONArray("sections") ?: JSONArray()
            (0 until secs.length()).any { TollPolicy.isTollSection(secs.optJSONObject(it)?.optString("sectionType").orEmpty()) }
        } catch (e: Exception) { false }
        val tollIn = if (!toll || tollCountries.isEmpty()) emptySet() else try {
            val secs = r.optJSONArray("sections") ?: JSONArray()
            TollPolicy.countries((0 until secs.length()).mapNotNull { secs.optJSONObject(it) }.map {
                TollPolicy.Sec(it.optString("sectionType"), it.optInt("startPointIndex", -1), it.optInt("endPointIndex", -1), it.optString("countryCode")) })
        } catch (e: Exception) { emptySet() }
        val tollCost = if (!toll || !italy) null else try { italyTolls(r, pts, cum, insArr, ::own) } catch (e: Exception) { null }
        val len = cum.lastOrNull()?.takeIf { it > 0 } ?: said
        val clock = YourPace.clock((0 until insArr.length()).mapNotNull {
            val i = insArr.optJSONObject(it) ?: return@mapNotNull null
            if (i.has("routeOffsetInMeters") && i.has("travelTimeInSeconds")) own(i) to i.optDouble("travelTimeInSeconds") else null
        }, len, s?.optDouble("travelTimeInSeconds", 0.0) ?: 0.0, true)
        return Route(pts, cum, steps, len, s?.optDouble("travelTimeInSeconds", 0.0) ?: 0.0, s?.optDouble("trafficDelayInSeconds", 0.0) ?: 0.0, laneSecs, sev).also { it.clock = clock; it.reportedTrafficDelay = s?.optDouble("trafficDelayInSeconds", Double.NaN)?.let { d -> d.isFinite() && d >= 0.0 } == true; it.tunnels = tunnelSecs; it.delays = delays; it.closed = shut; it.limits = limits; it.toll = toll; it.tollIn = tollIn; it.tollCost = tollCost }
    }

    /** What the tolls cost a car, from the route's toll, country and road number sections; the road numbers in its directions when it has none of those. */
    private fun italyTolls(r: JSONObject, pts: List<LL>, cum: DoubleArray, insArr: JSONArray, metres: (JSONObject) -> Double): ItalyTolls.Cost? {
        val tolls = ArrayList<ItalyTolls.Span>(); val lands = ArrayList<ItalyTolls.Span>(); val signs = ArrayList<ItalyTolls.Span>()
        val secs = r.optJSONArray("sections") ?: return null
        for (n in 0 until secs.length()) {
            val sec = secs.optJSONObject(n) ?: continue
            val a = sec.optInt("startPointIndex", 0); val b = sec.optInt("endPointIndex", a)
            val type = sec.optString("sectionType")
            when {
                TollPolicy.isTollSection(type) -> tolls += ItalyTolls.Span(a, b)
                type.equals("COUNTRY", true) -> lands += ItalyTolls.Span(a, b, sec.optString("countryCode").uppercase())
                type.replace("_", "").equals("ROADSHIELDS", true) -> {
                    val refs = sec.optJSONArray("roadShieldReferences") ?: continue
                    val road = (0 until refs.length()).mapNotNull { refs.optJSONObject(it) }
                        .firstNotNullOfOrNull { ItalyTolls.roadOf(it.optString("shieldContent")) ?: ItalyTolls.roadOf(it.optString("reference")) }
                    if (road != null) signs += ItalyTolls.Span(a, b, road)
                }
            }
        }
        // (a route near Italy that never enters it, in Slovenia or Switzerland: the rates aren't read or looked for)
        if (lands.none { ItalyTolls.isItaly(it.name) }) return null
        val rates = ItalyTollRates.get() ?: return null
        if (signs.isEmpty()) {
            val turns = (0 until insArr.length()).mapNotNull { insArr.optJSONObject(it) }
            val at = turns.map { t -> cum.binarySearch(metres(t)).let { if (it < 0) -it - 1 else it }.coerceAtMost(pts.lastIndex) }
            for ((n, t) in turns.withIndex()) {
                val nums = t.optJSONArray("roadNumbers") ?: continue
                val road = (0 until nums.length()).firstNotNullOfOrNull { ItalyTolls.roadOf(nums.optString(it)) } ?: continue
                signs += ItalyTolls.Span(at[n], at.getOrElse(n + 1) { pts.lastIndex }, road)
            }
        }
        return ItalyTolls.cost(rates, pts, cum, tolls, lands, signs)
    }
}

object Weather {
    data class Now(val tempC: Double, val code: Int)

    /** The current weather where you are, one copy for the phone and Android Auto (see NavEngine.weather). */
    var shared by androidx.compose.runtime.mutableStateOf<Now?>(null)
    /** When it was last asked for, and with which Met Office key ("" = Open-Meteo). */
    @Volatile var sharedAt = 0L
    @Volatile var sharedKey = ""

    /** Current weather: the Met Office when a key is set (Settings > Keys), Open-Meteo otherwise or if that fails. */
    fun fetch(p: LL, metOfficeKey: String = ""): Now? {
        if (metOfficeKey.isNotBlank()) try {
            val m = MetOffice.now(p, metOfficeKey)
            return Now(m.tempC, m.wmo)
        } catch (e: Exception) { /* logged and shown in Settings; Open-Meteo below */ }
        return if (ours) met(p)?.let { Now(it.temp, it.code) } else openMeteo(p)
    }

    /**
     * The Google Play version gets its weather from our own server, which asks MET Norway (Open-Meteo's free service isn't for paid apps).
     * Only roughly where you are is sent (to about 10 km).
     */
    val ours = BuildConfig.STORE == "play" && BuildConfig.REPORT_SERVER.isNotBlank()
    val source = if (ours) "MET Norway" else "Open-Meteo"
    /** RainViewer's free radar isn't for paid apps either: it goes from the Google Play version once Plus is on sale. */
    val radar = BuildConfig.STORE != "play" || BuildConfig.KEY_SERVER.isBlank()

    private fun met(p: LL): Forecast? = try {
        val at = String.format(java.util.Locale.US, "lat=%.1f&lon=%.1f", p.lat, p.lon)
        metForecast(Http.text(BuildConfig.REPORT_SERVER.trimEnd('/') + "/weather?" + at, connectMs = 10000, readMs = 15000, what = "weather"))
    } catch (e: Exception) { null }

    internal fun metForecast(text: String): Forecast {
        val j = JSONObject(text); val now = j.getJSONArray("now"); val h = j.getJSONArray("hours")
        val show = java.text.SimpleDateFormat("HH:mm", java.util.Locale.US)
        val hours = (0 until h.length()).map { i -> h.getJSONArray(i).let { Hour(show.format(java.util.Date(it.getLong(0) * 1000L)), it.getDouble(1), it.getInt(2), it.getInt(3)) } }
        if (hours.isEmpty()) throw IOException("no hours")
        return Forecast(now.getDouble(0), now.getDouble(0), now.getInt(1), 0.0, "", "", hours, emptyList())
    }

    private fun openMeteo(p: LL): Now? = try {
        // the weather code alone often said "cloudy" while it was raining (it's the hour's summary): the rain and snow actually
        // falling now, and in this quarter hour, are asked for too, and rain or snow is shown whenever any is coming down
        val url = "https://api.open-meteo.com/v1/forecast?latitude=${p.lat}&longitude=${p.lon}" +
            "&current=temperature_2m,weather_code,precipitation,rain,showers,snowfall&minutely_15=precipitation,snowfall&forecast_minutely_15=2&past_minutely_15=1"
        val root = JSONObject(Http.text(url, connectMs = 10000, readMs = 10000, what = "open-meteo"))
        val cur = root.getJSONObject("current")
        val code = cur.getInt("weather_code")
        var wet = cur.optDouble("precipitation", 0.0).takeIf { !it.isNaN() } ?: 0.0
        var snow = cur.optDouble("snowfall", 0.0).takeIf { !it.isNaN() } ?: 0.0
        try {
            // the quarter hours just gone and now (mm in 15 minutes): the most of them
            val m = root.optJSONObject("minutely_15")
            val pr = m?.optJSONArray("precipitation"); val sn = m?.optJSONArray("snowfall")
            if (pr != null) for (i in 0 until minOf(2, pr.length())) { val v = pr.optDouble(i, 0.0); if (!v.isNaN()) wet = maxOf(wet, v * 4.0) }
            if (sn != null) for (i in 0 until minOf(2, sn.length())) { val v = sn.optDouble(i, 0.0); if (!v.isNaN()) snow = maxOf(snow, v) }
        } catch (e: Exception) { }
        val falling = code in 51..67 || code in 71..77 || code in 80..86 || code in 95..99
        // (the amounts only count when the sky isn't clear: outside Europe and North America the quarter-hour figures are worked
        // out from hourly forecasts, and a trace of forecast drizzle (0.1 mm) put rain on the map on a clear, sunny day in New
        // Zealand, pc4096. Clear or mostly clear (codes 0 to 2) is taken as dry, and it takes a little more than a trace)
        val clearSky = code <= 2
        val shown = when {
            falling -> code
            clearSky -> code
            snow > 0.1 -> if (snow > 0.5) 73 else 71
            wet >= 0.3 -> if (wet >= 2.5) 63 else if (wet >= 0.8) 61 else 51
            else -> code
        }
        Now(cur.getDouble("temperature_2m"), shown)
    } catch (e: Exception) { null }

    /** [rain]: the chance of rain in %, or -1 when it isn't given. */
    class Hour(val label: String, val temp: Double, val code: Int, val rain: Int)
    class Day(val label: String, val code: Int, val max: Double, val min: Double)
    class Forecast(
        val temp: Double, val feels: Double, val code: Int, val windKmh: Double,
        val sunrise: String, val sunset: String, val hours: List<Hour>, val days: List<Day>,
    )

    fun forecast(p: LL): Forecast? = if (ours) met(p) else openMeteoForecast(p)

    private fun openMeteoForecast(p: LL): Forecast? = try {
        val url = "https://api.open-meteo.com/v1/forecast?latitude=${p.lat}&longitude=${p.lon}" +
            "&current=temperature_2m,apparent_temperature,weather_code,wind_speed_10m" +
            "&hourly=temperature_2m,weather_code,precipitation_probability" +
            "&daily=weather_code,temperature_2m_max,temperature_2m_min,sunrise,sunset&forecast_days=6&timezone=auto"
        val j = JSONObject(Http.text(url, connectMs = 10000, readMs = 15000, what = "open-meteo"))
        val cur = j.getJSONObject("current")
        val nowHour = cur.getString("time").substring(0, 13)
        val h = j.getJSONObject("hourly")
        val times = h.getJSONArray("time"); val temps = h.getJSONArray("temperature_2m")
        val codes = h.getJSONArray("weather_code"); val pops = h.getJSONArray("precipitation_probability")
        val hours = ArrayList<Hour>()
        for (i in 0 until times.length()) {
            val t = times.getString(i)
            if (t.substring(0, 13) < nowHour) continue
            hours += Hour(t.substring(11, 16), temps.getDouble(i), codes.getInt(i), pops.optInt(i, 0))
            if (hours.size >= 12) break
        }
        val d = j.getJSONObject("daily")
        val dt = d.getJSONArray("time"); val dc = d.getJSONArray("weather_code")
        val mx = d.getJSONArray("temperature_2m_max"); val mn = d.getJSONArray("temperature_2m_min")
        val parse = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US)
        val show = java.text.SimpleDateFormat("EEE", java.util.Locale.getDefault())
        val days = (0 until dt.length()).map { i ->
            val label = if (i == 0) "Today" else show.format(parse.parse(dt.getString(i))!!)
            Day(label, dc.getInt(i), mx.getDouble(i), mn.getDouble(i))
        }
        Forecast(
            cur.getDouble("temperature_2m"), cur.getDouble("apparent_temperature"), cur.getInt("weather_code"), cur.getDouble("wind_speed_10m"),
            d.getJSONArray("sunrise").getString(0).substring(11, 16), d.getJSONArray("sunset").getString(0).substring(11, 16), hours, days,
        )
    } catch (e: Exception) { null }

    fun text(code: Int) = when (code) {
        0 -> "Clear"; 1, 2 -> "Partly cloudy"; 3 -> "Overcast"; 45, 48 -> "Fog"
        in 51..57 -> "Drizzle"; in 61..67 -> "Rain"; in 71..77 -> "Snow"; in 80..82 -> "Showers"
        in 85..86 -> "Snow showers"; in 95..99 -> "Thunderstorm"; else -> "—"
    }
}

/**
 * Place search with no TomTom key or Mapbox token: OpenStreetMap's own search services (Photon, which finds places as you type,
 * then Nominatim). Free, no key; used together with the downloaded place names and your saved places.
 */
object OsmSearch {
    // (both services ask apps to say who they are: Http sends the app's name)
    private fun get(url: String): String = Http.text(url, connectMs = 10000, readMs = 15000, what = "OpenStreetMap search")

    /** Either service turned us away (too many requests, or blocked): both are left alone for a while. */
    @Volatile private var restUntil = 0L
    @Volatile private var lastNominatim = 0L

    /**
     * Both are free services run on donations, with fair-use rules: Nominatim allows at most one search a second and none as you
     * type, so it's only asked on a full search ([typed] false) and never more than once a second; and a refusal from either
     * rests both for 10 minutes (the app's own downloaded lists still answer meanwhile).
     */
    fun geocode(country: String, q: String, near: LL?, typed: Boolean = false): List<Place> {
        if (System.currentTimeMillis() < restUntil) throw IOException("busy")
        val enc = URLEncoder.encode(q, "UTF-8").replace("+", "%20")
        val cc = country.trim().uppercase()
        val out = ArrayList<Place>()
        var anyOk = false
        try {
            val lang = java.util.Locale.getDefault().language.takeIf { it in setOf("en", "de", "fr", "it") } ?: "en"
            var url = "https://photon.komoot.io/api/?q=$enc&limit=15&lang=$lang"
            if (near != null) url += String.format(java.util.Locale.US, "&lat=%.5f&lon=%.5f", near.lat, near.lon)
            val arr = JSONObject(get(url)).optJSONArray("features") ?: JSONArray()
            anyOk = true
            fun add(arr: JSONArray, out: MutableList<Place>) { for (i in 0 until arr.length()) {
                val f = arr.optJSONObject(i) ?: continue
                val pr = f.optJSONObject("properties") ?: continue
                if (cc.isNotEmpty() && !pr.optString("countrycode").equals(cc, true)) continue
                val co = f.optJSONObject("geometry")?.optJSONArray("coordinates") ?: continue
                val street = listOf(pr.optString("housenumber"), pr.optString("street")).filter { it.isNotBlank() }.joinToString(" ")
                val name = pr.optString("name").ifBlank { street }.ifBlank { pr.optString("city") }
                if (name.isBlank()) continue
                val sub = listOf(if (name != street) street else "", pr.optString("city").takeIf { it != name } ?: "", if (ukRoad(pr.optString("osm_key"), pr.optString("countrycode"))) "" else pr.optString("postcode"),
                    pr.optString("county").takeIf { pr.optString("city").isBlank() } ?: "").filter { it.isNotBlank() }.joinToString(", ")
                val p = Place(name, sub, LL(co.getDouble(1), co.getDouble(0)))
                if (out.none { it.name == p.name && Geo.dist(it.pos, p.pos) < 60 }) out += p
            } }
            add(arr, out)
            // (the nearest one is a long way off: asked again for round here only, see TomTom's search. Not for a town or country)
            val key = arr.optJSONObject(0)?.optJSONObject("properties")?.optString("osm_key").orEmpty()
            if (NearSearch.wanted(near, out, key.isNotEmpty() && key != "place" && key != "boundary")) try {
                val by = ArrayList<Place>()
                add(JSONObject(get(url + "&bbox=" + NearSearch.box(near!!))).optJSONArray("features") ?: JSONArray(), by)
                NearSearch.merge(by, out)
            } catch (e: Exception) { }
        } catch (e: Exception) { refused(e) }
        if (out.size < 5 && !typed) try {
            nominatimTurn()
            var url = "https://nominatim.openstreetmap.org/search?format=jsonv2&limit=10&q=$enc"
            if (near != null) url += "&viewbox=${near.lon - 0.5},${near.lat + 0.35},${near.lon + 0.5},${near.lat - 0.35}"
            if (cc.isNotEmpty()) url += "&countrycodes=${cc.lowercase()}"
            val arr = JSONArray(get(url))
            anyOk = true
            for (i in 0 until arr.length()) {
                val x = arr.getJSONObject(i)
                val disp = x.optString("display_name")
                val under = disp.substringAfter(", ", "").let { if (x.optString("category") == "highway") withoutUkPostcode(it) else it }
                val p = Place(x.optString("name").ifBlank { disp.substringBefore(',') }, under, LL(x.getDouble("lat"), x.getDouble("lon")))
                if (out.none { Geo.dist(it.pos, p.pos) < 60 }) out += p
            }
        } catch (e: Exception) { refused(e) }
        // neither could be reached: say so (the caller shows the saved and downloaded places instead)
        if (!anyOk) throw IOException("no signal")
        return out
    }

    // a road in the UK can have several postcodes, and the one the search services give for a whole road is only the nearest to its
    // middle: often the next road's. A house keeps its own
    internal fun ukRoad(key: String, country: String) = key == "highway" && country.equals("gb", true)
    private val UK_POSTCODE = Regex(", [A-Z]{1,2}[0-9][A-Z0-9]? [0-9][A-Z]{2}(?=, United Kingdom$|$)")
    internal fun withoutUkPostcode(s: String) = s.replace(UK_POSTCODE, "")

    /** Waits for its turn: Nominatim allows one request a second. Background threads only. */
    fun nominatimTurn() = synchronized(this) {
        val wait = lastNominatim + 1100L - System.currentTimeMillis()
        if (wait > 0) Thread.sleep(wait)
        lastNominatim = System.currentTimeMillis()
    }

    private fun refused(e: Exception) {
        val m = e.message ?: return
        if (m.startsWith("HTTP 429") || m.startsWith("HTTP 403") || m.startsWith("HTTP 509")) restUntil = System.currentTimeMillis() + 10 * 60_000L
    }
}
