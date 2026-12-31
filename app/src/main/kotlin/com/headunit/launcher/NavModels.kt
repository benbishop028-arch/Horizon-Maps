package com.headunit.launcher

/**
 * Navigation-domain models and country-specific driving conventions. Kept separate from NavEngine's
 * location, routing and lifecycle implementation so UI and engine changes do not have to touch
 * the same large source file.
 */
class Fix(val pos: LL, val heading: Double, val speed: Double, val alt: Double, val acc: Double = 0.0)
class RouteWx(val minutes: Int, val code: Int, val temp: Double, val rain: Int)

class TurnInfo(
    val dist: Double, val street: String, val maneuver: String, val thenManeuver: String?, val thenText: String, val lanes: LaneSec? = null,
    /** "2nd exit" for a roundabout, "Exit 12" for a motorway exit. */
    val tag: String = "", val laneAdvice: String? = null, val exit: Int = 0,
    /** Text from the road sign at the junction, when the route data has it. */
    val sign: String = "",
    /** The junction number at a motorway exit ("9"), when the route data has it. */
    val exitNo: String = "",
    /** The junction's name (Rzeszów Wschód) at an exit with no number, when the map has it. */
    val exitName: String = "",
    /** At a roundabout: heading in, the exit you take and the other exits (degrees), for the roundabout diagram. */
    val rbIn: Double = -1.0, val rbOut: Double = -1.0, val rbExits: List<Double> = emptyList(),
    /** How far the turn after this one comes after it (for "then" on the card). */
    val thenGap: Double = 0.0,
    /** Roundabout exit for the following manoeuvre shown in the "then" cue. */
    val thenExit: Int = 0,
    /** Mapbox's picture of this junction, when there is one (Settings > Turn card & lanes > Junction pictures). */
    /** "At the lights" / "At the stop sign" when the turn is at one (Settings > Sound & voice > Landmarks in directions); "" otherwise. */
    val landmark: String = "",
    /** The road the following manoeuvre goes onto (for the short "then" line, with a roundabout's exit number in its icon). */
    val thenStreet: String = "",
    /** The other roads at the junction (degrees from straight on), for the turn arrow's faint roads; null when unknown. */
    val sides: List<Double>? = null,
    /** Road numbers beside the street names (this turn's road, and the one after it); "" when there is none. */
    val ref: String = "", val thenRef: String = "",
    /** The roundabout after this turn ("Then at the roundabout, take the 4th exit"): the way you come in and the way the exit leaves it
     *  (bearings; -1 when unknown), so its small picture points where that exit really goes. */
    val thenRbIn: Double = -1.0, val thenRbOut: Double = -1.0,
    /** How far it is to the end of the lanes shown: the turn, or a junction before it that you go straight on through. */
    val laneDist: Double = dist,
    /** Seconds until this turn, worked out from the route's own times; 0 when unknown. */
    val secs: Int = 0,
)
/** Countries that use miles for road distances and speeds. */
val MILES_COUNTRIES = setOf("GB", "US", "PR", "LR", "MM", "IM", "GG", "JE", "VG", "VI", "AG", "DM", "GD", "KN", "LC", "VC", "BS", "KY", "FK", "SH", "WS", "GU", "AS", "MP")
/** Countries that use Fahrenheit. */
val FAHRENHEIT_COUNTRIES = setOf("US", "PR", "VI", "GU", "AS", "MP", "LR", "BS", "KY", "BZ", "PW", "FM", "MH")

/** Countries that drive on the left (right-hand drive cars), where the screen keeps its normal layout. */
/** Countries where warning drivers about speed cameras isn't allowed (camera alerts switch off there unless you choose otherwise). */
val CAMERA_BANNED = mapOf("FR" to "France", "DE" to "Germany", "CH" to "Switzerland")
val KEEP_LEFT = setOf("GB", "IE", "IM", "GG", "JE", "MT", "CY", "AU", "NZ", "JP", "IN", "ZA", "HK", "MO", "SG", "MY", "TH", "ID", "KE", "TZ", "UG",
    "ZM", "ZW", "BW", "NA", "MZ", "MW", "LS", "SZ", "PK", "BD", "LK", "NP", "BT", "JM", "TT", "BB", "BS", "GY", "SR", "FJ", "PG", "MU", "SC", "BN", "TL", "KY", "BM", "VG", "AG", "DM", "GD", "KN", "LC", "VC", "FK", "SH", "MV", "KI", "SB", "TO", "TV", "WS", "NR",
    "AI", "MS", "TC", "VI", "CK", "NU", "TK", "NF", "CX", "CC")
class AlertInfo(val kind: String, val text: String, val ms: Long = 5000,
    /** Another driver's report: its id, for the Still there / Gone buttons on the pop-up ("" for every other pop-up). */
    val voteId: String = "",
    /** A small line under the text ("From Horizon · 12 min ago"), or "". */
    val sub: String = "",
    /** The letters on its sign: "TX" when you cross into Texas, "" for a flag. */
    val code: String = "",
    /** Mapped or personal camera pop-up held until passed (distinguished from shared camera reports). */
    val stay: Boolean = false)

/** A lorry's limit ahead that it's over: [title] "Low bridge", the [sign] text ("4.1m"), how far, and the line under it. */
class LorryWarn(val kind: String, val title: String, val sign: String, val dist: Double, val detail: String)
/** Shown after you arrive: how the trip went. */
class ArrivalInfo(val place: Place?, val name: String, val dist: Double, val secs: Double, val avgMs: Double, val side: String = "", val fuelCost: Double? = null)
/** Another way to the destination, drawn grey on the map while you drive, with how it compares (minutes, negative = quicker). */
/** Another way to go while you drive: how many minutes it saves or costs, and [traffic] -1 less, 0 similar, 1 more than yours, 2 unknown.
 *  [batDiff]: how many percent of the battery more it takes (below 0: less), for an electric car; null when there's no such figure. */
class LiveAlt(val route: Route, val diffMin: Int, val bubble: LL, val divergeOff: Double, val traffic: Int = 2, val divIdx: Int = 0, val batDiff: Int? = null) {
    /** The line to draw: only from where it leaves your road, at full detail (every other point cut corners across houses). */
    fun line(): List<LL> = route.pts.subList(maxOf(0, divIdx), route.pts.size)
}
/** Something in the next couple of miles for the hazard radar: what it is and how far away (m). */
class RadarItem(val kind: String, val dist: Double, val label: String)
/** "Work · 23 min · light traffic": where you are probably going now, with the live time. */
/** [begin]: an appointment from your calendar, when it starts; [leaveBy]: when to set off for it (0: not known). */
class Prediction(val place: Place, val title: String, val mins: Int, val delayMin: Int, val note: String, val begin: Long = 0L, val leaveBy: Long = 0L)
class IncidentAhead(val label: String, val dist: Double, val delaySec: Int, /** Metres of it still to go, once you're in it. */ val left: Double? = null)
class EtaInfo(val arrive: String, val dist: Double, val secs: Double, val delayMin: Int, /** No live traffic in it, so a clear road isn't known to be clear. */ val noLive: Boolean = false, /** There is no connection either, which the trip card says. */ val noSignal: Boolean = false)
/** Whether the connection has been gone for 10 seconds or more, asking at most every 5 seconds. */
class SignalGone {
    private var askedAt = -1L; private var since = -1L
    fun now(at: Long, online: () -> Boolean): Boolean {
        if (askedAt < 0L || at - askedAt >= 5000L) { askedAt = at; if (online()) since = -1L else if (since < 0L) since = at }
        return since >= 0L && at - since >= 10_000L
    }
}
/** A stop on the way: when you get there, how far it is along the route (m) and how long that takes (s). */
class StopEta(val place: Place, val arrive: String, val dist: Double, val secs: Double)

/** Tracks real GPS independently while demo drive temporarily supplies synthetic positions. */
internal class DemoGpsFixState {
    var latest: Fix? = null
        private set
    private var atDemoStart: Fix? = null

    fun update(fix: Fix) {
        latest = fix
    }

    /** Capture a safe fallback before demo positions begin replacing the engine's displayed fix. */
    fun begin(currentFix: Fix?): Fix? {
        atDemoStart = latest ?: currentFix
        return atDemoStart
    }

    /** Prefer a real fix received during the demo; otherwise restore the pre-demo position. */
    fun finish(): Fix? {
        val result = latest ?: atDemoStart
        atDemoStart = null
        return result
    }
}
