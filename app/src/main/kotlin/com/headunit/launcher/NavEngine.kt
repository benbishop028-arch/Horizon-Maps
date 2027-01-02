package com.headunit.launcher

import android.annotation.SuppressLint
import android.content.Context
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Looper
import android.speech.tts.TextToSpeech
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min

class NavEngine(private val ctx: Context, val prefs: Prefs, val map: MapBinding) : LocationListener {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    /** Place searches run here, apart from everything else, so one stuck on a slow server can just be left behind. */
    private val searchScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    // ---- observable state ----
    var fix by mutableStateOf<Fix?>(null)
    var routes by mutableStateOf<List<Route>>(emptyList())
    var routeFrac by mutableStateOf(0f)
    // #287: carry the completed share of the trip forward when the remaining route is recalculated.
    /** How much of the trip was already behind you when the current route was planned (a reroute starts a new route at the car). */
    var routeFracBase = 0f
        private set
    var active by mutableIntStateOf(0)
    var dest by mutableStateOf<Place?>(null)
    var turn by mutableStateOf<TurnInfo?>(null)
    var eta by mutableStateOf<EtaInfo?>(null)
    /** When you get to each stop on the way (the ones still ahead), worked out with the time left. */
    var stopEtas by mutableStateOf<List<StopEta>>(emptyList())
    /** A place picked while a route is being driven: asked about first (Add as a stop / Go here instead). */
    var choose by mutableStateOf<Place?>(null)
    var following by mutableStateOf(true)
    // (remembered: it used to start in 3D every time, even if you'd left it in 2D)
    var tilt3d by mutableStateOf(prefs.b(PreferenceKeys.VIEW_3D, true))
    var simMode by mutableIntStateOf(0)
    var message by mutableStateOf<String?>(null)
    /** A button on the short message (e.g. Undo straight after a report), or null. */
    var msgAction by mutableStateOf<Pair<String, () -> Unit>?>(null)
    /** One of your reports, tapped on the map: a small card offers to remove it. */
    var reportCard by mutableStateOf<ReportInfo?>(null)
    var busy by mutableStateOf(false)
    var previewing by mutableStateOf(false)
    var northUp by mutableStateOf(false)
    /** The way the map is turned (0 = north at the top), for the compass button. */
    var compassDeg by mutableStateOf(0.0)
    var results by mutableStateOf<List<Place>>(emptyList())
    var alternatives by mutableStateOf(false)
    /** The current weather: shared by the phone's engine and Android Auto's (each has its own NavEngine), so a refresh in either
     *  (or the Settings Test button) shows on both screens, and they don't each ask the weather service every 10 minutes. */
    var weather: Weather.Now?
        get() = Weather.shared
        set(v) { Weather.shared = v }
    var zoomOffset by mutableDoubleStateOf(0.0)
    /** Your own normal zoom when not on a route (Settings > Map look), in levels from the standard one. */
    val defaultZoom: Double get() = (prefs.s(PreferenceKeys.DEFAULT_ZOOM, "-1").toDoubleOrNull() ?: -1.0).coerceIn(-2.0, 2.0)
    /** The flat traffic view after being stopped a while is showing. */
    var stoppedOverview by mutableStateOf(false)
    /** The route is going through a tunnel right now (from its own data): for Settings › Screen › Dim the screen in tunnels. */
    var inTunnel by mutableStateOf(false)
        private set
    /** The stop (its start time) the overview was last asked for, so it's asked once for each stop. */
    private var stopKickFor = 0L
    /** Circling the car while stopped (Settings › Light & 3D › Circle the car when stopped, #376). */
    @Volatile private var orbiting = false
    /** Degrees a second the camera circles at (+ clockwise), read when it starts. */
    private var orbitRate = 6.0
    private var lastDrivingAt = 0L
    /** When [lastDrivingAt] was last written to the phone's settings, so it's kept if the app is closed (at most once a minute). */
    private var drivingSavedAt = 0L
    /**
     * Driven in the last 30 minutes and stopped now: when "Park here" is worth offering (it showed all the time before). The time
     * is kept in the settings too: a phone's cleaner closing the app just after you park (Xiaomi's OneKeyClean, #485) took the
     * button away with it.
     */
    fun justParked(): Boolean {
        if ((fix?.speed ?: 0.0) >= 2.0) return false
        if (lastDrivingAt > 0L && android.os.SystemClock.elapsedRealtime() - lastDrivingAt < 30 * 60_000L) return true
        val saved = prefs.s(PreferenceKeys.LAST_DRIVING, "").toLongOrNull() ?: return false
        return System.currentTimeMillis() - saved in 0L until 30 * 60_000L
    }
    private var overviewDismissed = false

    /** Tapped the "Traffic round you" note: back to the normal view until you've moved off and stopped again. */
    fun dismissStoppedOverview() {
        overviewDismissed = true
        if (stoppedOverview) { stoppedOverview = false; fix?.let { try { onPosition(it, true) } catch (e: Exception) { } } }
    }
    private var stoppedSince = 0L
    /** A place sent from your phone, waiting to be started (head unit). */
    var phoneDest by mutableStateOf<Place?>(null)
    /** The stops and road picked on the phone for [phoneDest] (empty when only the place was sent). */
    var phoneStops: List<Place> = emptyList()
    var phoneVia = ""
    /** Additional auto-zoom adjustment for Android Auto's usable viewport. Negative values zoom out
     * on compact or narrow displays, where the same camera zoom shows too little road ahead. */
    @Volatile private var carViewportZoomOffset = 0.0
    /** How much further out the map is in the picture-in-picture window (0 at full size; MainActivity sets it, #301). */
    @Volatile var pipZoomShift = 0.0
    /** The camera's top padding (as a share of the height) in the picture-in-picture window, or -1 when it isn't showing (#301). */
    @Volatile var pipPad = -1.0

    /** Recalculate the camera's automatic zoom for the actual Android Auto display, not just its pixel count.
     * Inputs are surface pixels and the display's DPI. The short edge controls the base adjustment and
     * aspect ratio adds a smaller correction for unusually narrow/tall or very wide screens. */
    /** The car screen's cards are drawn a size smaller to leave the map room ([ScreenFit.needsRoom]), for the problem report. */
    @Volatile var carTight = false
    /** The car screen's size, the dpi it reports, its layout and Overall size, for the problem report ("" before a car screen). */
    fun carScreenLine(): String {
        val (w, h, dpi) = carScreen
        if (w <= 0) return ""
        val user = prefs.i(PreferenceKeys.CARSCALE, 100).coerceIn(40, 300)
        // (the automatic size that makes 100% Android Auto's own size, #681; built without format(): "%" then " (" reads as a flag)
        val auto = ScreenFit.carAutoScale(w, h, dpi)
        val drawn = CarScalePolicy.requestedPercent(user, auto)
        return ScreenFit.carNote(w, h, dpi, drawn / 100f) + ", Overall size " + user + "% (automatic size x" + String.format(java.util.Locale.US, "%.2f", auto) +
            ", drawn at " + drawn + "%)" + (if (carTight) ", cards a size smaller to leave the map room" else "")
    }
    /** The car screen as it was last reported, for the problem report. */
    @Volatile private var carScreen = Triple(0, 0, 0)
    /** The car screen as it was last seen (width and height in pixels, dpi; zeros before one has been seen), for the settings' card preview. */
    val carScreenSize: Triple<Int, Int, Int> get() = carScreen
    fun setCarViewport(widthPx: Int, heightPx: Int, dpi: Int) {
        if (!isCar || widthPx <= 0 || heightPx <= 0 || dpi <= 0) return
        carScreen = Triple(widthPx, heightPx, dpi)
        // (for the phone, which asks once whether the text on a car screen with an odd dpi is the right size)
        try {
            val key = "${widthPx}x${heightPx}@$dpi"
            if (prefs.s(PreferenceKeys.CAR_SCREEN_KEY, "") != key) {
                prefs.put(PreferenceKeys.CAR_SCREEN_KEY, key)
                prefs.put(PreferenceKeys.CAR_DPI_DOUBT, ScreenFit.dpiDoubt(widthPx, heightPx, dpi))
            }
        } catch (e: Throwable) { }
        // Keep viewport sizing as a pure policy so its boundaries can be unit-tested without a map SDK.
        carViewportZoomOffset = NavigationPolicy.carViewportZoomOffset(widthPx, heightPx, dpi)
    }

    // saved places, departure planner, road info
    val places = PlaceStore(prefs)
    val trips = TripStore(prefs)
    var pendingSave by mutableStateOf<String?>(null)
    var departMin by mutableIntStateOf(0)
    var departAtMs by mutableLongStateOf(0L)
    var speedLimit by mutableStateOf<Double?>(null)     // m/s
    /** The next speed limit on the route ahead (m/s) and how far to it (m), when it changes within about half a mile. */
    var nextLimit by mutableStateOf<Pair<Double, Double>?>(null)
    /** The changes that come less than half a mile after [nextLimit], and after each other (at most two), the same way (#719). */
    var laterLimits by mutableStateOf<List<Pair<Double, Double>>>(emptyList())
    /** How far along the route the last of those is: shown once, they stay until they're passed. */
    private var laterUpTo = -1.0
    private var laterRoute: Route? = null
    var limitEstimated by mutableStateOf(false)
    private var limitOkAt = 0L
    private var limitOkPos: LL? = null
    /** Which way you were going then (degrees; below 0: not known). */
    private var limitOkHead = -1.0
    private var limitFails = 0
    var cameraDist by mutableStateOf<Int?>(null)
    /** Metres to the level crossing being warned about, or null (#817). */
    var railDist by mutableStateOf<Int?>(null)
    /** The camera ahead checks traffic lights rather than speed (GitHub #529). */
    var cameraRed by mutableStateOf(false)
    var incidentAhead by mutableStateOf<IncidentAhead?>(null)
    private var incAt = 0L
    private var incHereStamp = -1
    private var incMatches: List<OnRoute> = emptyList()
    /** The same as they're warned about, pieces of one jam put together. */
    private var holdUps: List<HoldUp> = emptyList()
    private var routeCams: List<Pair<LL, Double>> = emptyList()
    private var camsRoute: Route? = null
    private var camsAt = 0L
    private var hazardSig = 0
    private var hzProgress = 0.0
    private var policeSig = 0
    private val policeAlerted = HashSet<Long>()
    /** The warnings each has had: 1 the first, 2 the one close to it as well. */
    private val incAlerted = HashMap<String, Int>()
    private val nearbyState = mutableStateOf<List<Nearby>>(emptyList())
    /** The places found by a round button (Fuel, Food...): also shown on the map as numbered pins (see [drawNearby]). */
    var nearby: List<Nearby>
        get() = nearbyState.value
        set(v) { nearbyState.value = v; drawNearby(nearbyFitWanted) }
    /** The row picked in the list (and its pin, drawn bigger), or -1. */
    var nearbySel by mutableStateOf(-1)
    /** The map was zoomed out to the places (no route): a first tap on a row picks it, a second goes. */
    var nearbyFitted by mutableStateOf(false)
    private var nearbyFitWanted = false
    private var nearbyWasFollowing = false
    private var nearbyPins = false
    var nearbyKind by mutableStateOf<String?>(null)
    var nearbyBusy by mutableStateOf(false)

    // trip computer (real GPS only)
    var tripDist by mutableDoubleStateOf(0.0)
    var tripMax by mutableDoubleStateOf(0.0)
    var tripMoving by mutableDoubleStateOf(0.0)
    var tripStart by mutableStateOf(System.currentTimeMillis())
    /** Where the trip being driven started (for "Route back" on the arrival card). */
    var tripFrom: LL? = null
    /** A short, quiet piece of advice for the conditions ("Heavy rain · take it steady"), or null. */
    var advice by mutableStateOf<String?>(null)
    /** What it is about ("fog", "rain", "storm", "ice", "snow"), for its picture. */
    var adviceKind by mutableStateOf("rain")
    private var adviceAt = 0L

    /** Flying over the chosen route in 3D (Fly over route): the start countdown waits while it plays. */
    var flyingOver by mutableStateOf(false)

    /** A 3D flight along the whole of the chosen route, then back to the overview. Touching the map stops it. */
    fun flyOver() {
        val r = routes.getOrNull(active) ?: return
        if (!previewing) return
        flyingOver = true
        val allPts = routes.take(3).flatMap { x -> x.pts.filterIndexed { i, _ -> i % 8 == 0 } + x.pts.last() }
        map.flyRoute(r.pts, r.cum, r.len, 62.0, full = true) { flyingOver = false; if (previewing) fitMap(allPts) }
    }

    /** Stops the fly-over and goes back to the route overview. */
    fun stopFlyOver() { if (flyingOver) map.endFly() }

    /** Fits the route choices on screen again (after the route panel changes shape). */
    fun refitPreview() {
        if (!previewing || flyingOver) return
        if (tripMode != "drive") { modeRoute?.let { r -> fitMap(r.pts.filterIndexed { n, _ -> n % 4 == 0 } + r.pts.last()) }; return }
        val allPts = routes.take(3).flatMap { x -> x.pts.filterIndexed { i, _ -> i % 8 == 0 } + x.pts.last() }
        if (allPts.size >= 2) fitMap(allPts)
    }

    /** The way back to where this trip started (home when it started near home). */
    fun routeBack() {
        val from = tripFrom ?: return
        val home = places.slot("home")
        val name = if (home != null && Geo.dist(home.pos, from) < 250.0) home.name.ifBlank { "Home" } else "Where you started"
        dismissArrival()
        startRoute(Place(name, "", if (home != null && Geo.dist(home.pos, from) < 250.0) home.pos else from))
    }

    // extras
    val habits = HabitStore(prefs)
    var overLimit by mutableStateOf(false)
    /** Over the limit by more than the margin in Settings › Alerts › Flash the sign: the limit sign flashes (desko1973 #323). */
    var flashOver by mutableStateOf(false)
    var via by mutableStateOf<List<Place>>(emptyList())
    var stopMode by mutableStateOf(false)
    var destRain by mutableStateOf<String?>(null)
    var routeWx by mutableStateOf<List<RouteWx>>(emptyList())
    var arriveFlash by mutableStateOf(false)
    var arrival by mutableStateOf<ArrivalInfo?>(null)
    /** A quicker route than the one being followed, found while driving. */
    class FasterRoute(val route: Route, val savedMin: Int, /** As [LiveAlt.batDiff]. */ val batDiff: Int? = null)
    var faster by mutableStateOf<FasterRoute?>(null)
    var liveAlts by mutableStateOf<List<LiveAlt>>(emptyList())
    var radar by mutableStateOf<List<RadarItem>>(emptyList())
    /** At town speeds the hazard radar covers a shorter stretch, or the crossings pile up on it (#718). */
    var radarNear by mutableStateOf(true)
    private var radarSig = 0
    private var bendsFor: Route? = null
    private var bends: List<Pair<Double, Int>> = emptyList()
    var prediction by mutableStateOf<Prediction?>(null)
    private var predictionAt = 0L
    var arrivalParking by mutableStateOf<Nearby?>(null)
    /** Roads driven on this trip, counted into the familiar-roads list when the trip ends. */
    private val tripRoads = HashSet<String>()
    private val roadFam: HashMap<String, Int> by lazy {
        val m = HashMap<String, Int>()
        try { val o = org.json.JSONObject(prefs.s(PreferenceKeys.ROADFAM, "{}")); for (k in o.keys()) m[k] = o.optInt(k) } catch (e: Exception) { }
        m
    }
    private var lastFasterCheck = 0L
    /** Destination of a trip that was still running when the app last closed. */
    var resume by mutableStateOf<Place?>(null)
    private var navStartMs = 0L
    /** When the last real GPS fix arrived (ms, wall clock; not a remembered position or the demo). */
    private var liveFixAt = 0L
    private var navStartDist = 0.0
    var brakeFlash by mutableStateOf(false)
    /** True for a few seconds after the speed limit changes, so the sign can pulse. */
    var limitPulse by mutableStateOf(false)
    /** The alert banner currently on screen (camera, speed limit, incident, rain, break). */
    var alert by mutableStateOf<AlertInfo?>(null)
    private var alertToken = 0

    // ---- route extras: average speed checks, services, bumps, schools, zones, the route bar ----
    /** The average speed check you are in (or about to enter), or null. */
    var avgInfo by mutableStateOf<AvgInfo?>(null)
    /** The next motorway services ahead on the route (up to two). */
    var servicesAhead by mutableStateOf<List<ServiceAhead>>(emptyList())
    /** Markers for the route bar, and how far along the route you are (updated about once a second). */
    var barEvents by mutableStateOf<List<BarEvent>>(emptyList())
    var barProgress by mutableDoubleStateOf(0.0)
    /** Clean air / low emission zones the chosen route goes into (shown on the route options). */
    var routeZones by mutableStateOf<List<String>>(emptyList())
    /** True while the GPS has dropped out (a tunnel) and the position is being estimated along the route. */
    var deadReckoning by mutableStateOf(false)
    /** The GPS was good and has now been gone for a while (a car park, a garage), so the arrow stands still or is a rough guess. */
    var gpsLost by mutableStateOf(false)
        private set
    /** Carrying on without a fix past two minutes, and not in a tunnel the route knows about (a fast road): the map isn't dimmed for it. */
    var deadReckoningLong by mutableStateOf(false)
    /** Text shared from another app, to be put in the search box. */
    var externalQuery by mutableStateOf<String?>(null)
    /** Goes up each time another app hands over a destination (closes the settings screen). */
    var externalTick by mutableIntStateOf(0)
    /** Another app asked for the search box, with nothing to search for yet. */
    var searchWanted by mutableIntStateOf(0)
    /** Your trip (the stops editor) is open. What was changed there and not applied goes when it closes. */
    private var stopsShown by mutableStateOf(false)
    var stopsEditor: Boolean
        get() = stopsShown
        set(v) { if (v != stopsShown) { undoTrip(); sketches = 0 }; stopsShown = v }
    /** The trip as changed in Your trip, until Apply route (null: as the route is). */
    var draft by mutableStateOf<TripDraft?>(null)
        private set
    /** Something to say under the list: that the order is the best already, say. */
    var draftNote by mutableStateOf("")
        private set
    /** [draft] worked out: when you'd be at each stop and at the end. [saved]: seconds quicker than the route in use, null when they can't be compared. */
    class TripSketch(val stops: List<StopEta>, val secs: Double, val len: Double, val arrive: String, val saved: Double?)
    var sketch by mutableStateOf<TripSketch?>(null)
        private set
    /** 0: nothing going on, 1: the new times are being worked out, 2: the best order is. */
    var sketching by mutableIntStateOf(0)
        private set
    private var sketchJob: Job? = null
    private var sketches = 0
    /** What the draft was before Best order changed it, while that's being checked. */
    private var beforeBest: TripDraft? = null
    /** How the fuel list is sorted: "near" or "cheap". */
    var nearbySort by mutableStateOf("near")
    /** Name of the road you are on (route or map data), for the free-driving card. */
    var roadNow by mutableStateOf("")
    /** Roads you asked to avoid on this trip (as boxes). */
    private val sessionAvoid = ArrayList<Pair<LL, LL>>()

    /** A trip planned with "arrive by" or "Schedule route": where, when to be there, and when to leave (kept until it starts or is cancelled). */
    class PlannedTrip(val dest: Place, /** 0: only a time to leave. */ val arriveBy: Long, val leaveBy: Long,
                      /** The stops and the road picked, and the name of the place it was planned from ("": where you are). */
                      val stops: List<Place> = emptyList(), val road: String = "", val from: String = "",
                      /** Which one it is, for its reminder and its card. */
                      val id: Long = leaveBy) {
        /** Planned with "Schedule route": only a time to leave. */
        val scheduled: Boolean get() = arriveBy <= 0L
        /** When it's too late to be any use, and goes. */
        val until: Long get() = if (scheduled) leaveBy + PlannedReminder.KEEP_MS else arriveBy
    }
    /** Every planned trip, the next one to leave first. */
    var plannedTrips by mutableStateOf<List<PlannedTrip>>(emptyList())
        private set
    /** The scheduled trips whose time to leave has come: the question on the phone's screen, one at a time. */
    var plannedDue by mutableStateOf<List<Long>>(emptyList())
    /** Its notification has just been tapped, and its route opens as soon as there is a position: no second reminder meanwhile. */
    var plannedOpening = false
    private var plannedJob: Job? = null
    /** A good place to fill up on a long trip (cheapest around the middle of the route, or the quickest detour). */
    var fuelSuggestion by mutableStateOf<Nearby?>(null)
    private var wrongCount = 0
    private var wrongAt = 0L

    private class Placed(
        val route: Route, val services: List<PoiOnRoute>, val serviceFuel: Map<RoutePoi, String>, val hz: List<PoiOnRoute>,
        val avg: List<AvgOnRoute>, val stops: List<Double>, val zones: List<Pair<String, Double>>,
    )
    private var rawServices: List<RoutePoi> = emptyList()
    private var servicesFor: Place? = null
    private var servicesBusy = false
    private var servicesRetryAt = 0L
    private var rawHz: List<RoutePoi> = emptyList()
    private var rawAvg: List<AvgDef> = emptyList()
    private var hzWinEnd = -1.0
    private var hzWinRoute: Route? = null
    private var hzBusy = false
    private var hzRetryAt = 0L
    private var hzLastAt = 0L
    // average speed checks: looked up on their own (see RouteExtras.avgZones), with a shorter wait before trying again
    private var avgWinEnd = -1.0
    private var avgWinRoute: Route? = null
    private var avgBusy = false
    private var avgRetryAt = 0L
    private var avgLastAt = 0L
    private var avgCacheFor: Route? = null
    private var avgListTo = 0.0
    private var placed: Placed? = null
    private var placing = false
    private var placedSig = 0
    private var zonesVersion = 0
    private var avgIn: AvgOnRoute? = null
    /** The check being driven through (by its id, and the route it was entered on): a new set of objects made when the route's extras are placed again isn't a new check (#486). */
    private var avgInId = 0L
    private var avgInRoute: Route? = null
    /** How far along the route you were at the last look inside the check (to carry the average across a reroute). */
    private var avgLastProg = 0.0
    private var avgEnterAt = 0L
    private var avgEnterProg = 0.0
    private var avgOverWarned = false
    private val avgAlerted = HashSet<Long>()
    private val hzAlerted = HashSet<String>()
    /** The route's speed bumps in runs ([BumpWarn]), worked out once for each time the route's warnings are placed. */
    private var bumpRuns: List<BumpWarn.Run> = emptyList()
    private var bumpRunsFor: Any? = null
    /** Which sign or bump ahead has its distance beside it on the map; made again with [bumpRuns]. */
    private var nextSign: NextSign? = null
    /** Which speed bumps the map is showing (see the hazard checks), so the list is only sent when it changes. */
    /** The turn the one after it is up for, so it doesn't come and go. */
    private var thenUpFor: Step? = null
    private var bumpsShownSig = 0
    private var signsShownSig = -1
    private var crossShownSig = 0
    private var insCache: List<Step>? = null
    private var insFor: Route? = null
    private var insForSteps: List<Step>? = null
    private var insMine = false
    private var roadFastAt = 0L
    private var roadFastFor = Double.NaN
    private var roadFastNow = false
    private val CROSSING_NAMES = setOf("zebra", "marked", "uncontrolled")
    private val zoneAlerted = HashSet<String>()
    private var barSig = 0
    private var servicesSig = 0
    /** Moving at speed on a route: the map UI simplifies itself. */
    val driving: Boolean get() = route != null && (fix?.speed ?: 0.0) > 8.0
    private var lastSpd = 0.0
    private var lastSpdAt = 0L
    private var limitCandidate = -1
    private var candidateHits = 0
    private var announcedLimit = -1
    private var prevAnnouncedLimit = -1
    private var announcedLimitAt = 0L
    private var lastSpoken = ""
    private var lastSpokenAt = 0L
    private var lastBeep = 0L
    /** The over-the-limit chime can sound (it has once since you went over), and the limit it was for. */
    private var beepArmed = true
    private val slowDown = SlowDown()
    private var topArmed = true
    private var beepLim: Double? = null
    private var breakNext = 7200L
    private var tripPts = ArrayList<LL>()
    /** How far apart (m) the points of the trip's road are kept. */
    private var tripGap = 25.0

    val route: Route? get() = routes.getOrNull(active)
    val imperial: Boolean get() {
        val u = prefs.s(PreferenceKeys.DISTANCE_UNIT, if (defaultUnits() == "imperial") "mi" else "km")
        val yd = u == "yd"
        if (Geo.yards != yd) Geo.yards = yd
        return yd || u == "mi"
    }
    /** 0 = all sound, 1 = alerts only, 2 = off. Falls back to the old on/off voice setting. */
    val soundMode: Int get() = prefs.i(PreferenceKeys.SOUND_MODE, if (prefs.b(PreferenceKeys.VOICE, true)) 0 else 2).coerceIn(0, 3)
    val voiceOn: Boolean get() = soundMode != 2
    fun cycleSound() {
        // (all, chimes for turns, alerts only, off; 3 is chimes, added after the others, #839)
        val n = when (soundMode) { 0 -> 3; 3 -> 1; 1 -> 2; else -> 0 }
        prefs.put(PreferenceKeys.SOUND_MODE, n)
        toast(listOf(L.t("Sound: all"), L.t("Sound: alerts only"), L.t("Sound: off"), L.t("Chimes for turns"))[n], 1800)
    }

    // ---- buttons on a remote or keyboard (JoCarBin, #828) ----
    /** Goes up when the report panel is asked for from outside the map screen. */
    var reportWanted by mutableIntStateOf(0)
    private var soundBefore = 0
    fun remoteAction(a: String) {
        when (a) {
            "zoomin" -> zoom(0.5)
            "zoomout" -> zoom(-0.5)
            "centre" -> recenter(true)
            "report" -> reportWanted++
            "mute" -> if (soundMode == 2) { prefs.put(PreferenceKeys.SOUND_MODE, soundBefore); toast(listOf(L.t("Sound: all"), L.t("Sound: alerts only"), "", L.t("Chimes for turns"))[soundBefore], 1800) }
                else { soundBefore = soundMode; prefs.put(PreferenceKeys.SOUND_MODE, 2); toast(L.t("Sound: off"), 1800) }
            "repeat" -> sayAgain()
            "home" -> places.slot("home").let { h -> if (h == null) toast(L.t("Home isn't set yet"), 3000) else startRoute(h) }
        }
    }

    /** The next turn as it stands now ("In 200 metres, turn left onto Mill Lane"), said because you asked: chimes or alerts only don't silence it. */
    private fun sayAgain() {
        val t = turn ?: return
        if (!driving() || stopPause != null) return
        val shown = Geo.maneuverText(t.maneuver, t.exit)
        val text = L.voiced {
            val word = Geo.maneuverText(t.maneuver, t.exit)
            val arriving = t.maneuver.uppercase().startsWith("ARRIVE")
            val road = if (arriving || t.street.isBlank() || t.street == shown || !prefs.b(PreferenceKeys.VOICE_ROADS, true)) "" else L.t(" onto {0}", t.street)
            if (arriving) L.t("In {0}, you will arrive", Geo.spoken(t.dist, imperial)) else if (t.dist > 60) L.t("In {0}, {1}", Geo.spoken(t.dist, imperial), word + road) else word + road
        }
        lastSpoken = ""
        speak(text, alert = true)
    }

    /** Miles in the UK and US (and the few others that use them), kilometres everywhere else; before the country is known, miles. */
    private fun defaultUnits(): String {
        val cc = detectedCountry.uppercase()
        return if (cc.isBlank() || cc in MILES_COUNTRIES) "imperial" else "metric"
    }

    // your own TomTom key in the GitHub edition; the Google Play one has none (OpenStreetMap, and routes from our own or downloaded roads)
    val apiKey: String get() = prefs.tomTomKey()
    val hasKey: Boolean get() = apiKey.isNotEmpty() && !apiKey.startsWith("YOUR_")

    /**
     * Horizon Maps with Plus: the map, routes and traffic come through the app's own shared keys (not your own), so it asks for
     * them less often: traffic every 6 minutes rather than 3, faster routes every 8 rather than 2, one route service at a time
     * rather than both, and the incidents round you and the "where are you heading" card less often. Routes still change for
     * traffic, just checked less often; the plain app with your own keys is unchanged.
     */
    private val frugal: Boolean get() = Plus.offered

    /** Who plans routes and does the place search and live traffic: "tomtom", or "" for none (then the offline pack and OpenStreetMap). */
    val provider: String get() = if (hasKey) "tomtom" else ""

    /** Some online service can plan routes and search. */
    val hasOnline: Boolean get() = provider.isNotEmpty()
    /** A route was asked for with no TomTom key and nothing downloaded: the app offers the box for the key. (Screen state.) */
    var askTomTomKey by mutableStateOf(false)

    /** A route was asked for with nothing to plan it: the box for the key (a message on the car screen, and on Play, where the country is downloaded). */
    private fun cantPlan() {
        when {
            Plus.active -> toast(L.t("Route failed: {0}", L.t("download your area in Settings › Offline maps first")), 7000)
            Plus.offered -> toast(L.t("Route failed: {0}", L.t("download your country in Settings › Offline maps first (the free version plans routes from it), or get Horizon Plus")), 7000)
            BuildConfig.STORE == "play" -> toast(L.t("Route failed: {0}", L.t("download your area in Settings › Offline maps first")), 7000)
            isCar -> toast(L.t("To plan routes, add an API key in Settings, or download the offline pack"), 7000)
            else -> askTomTomKey = true
        }
    }

    /** The clean air zones near this trip when Avoid zones is on (not the ones it starts or ends in), set by [syncRoutePrefs]. */
    @Volatile private var zonesToAvoid: List<Zones.Zone> = emptyList()

    /**
     * Avoid zones: TomTom's own list doesn't have every zone the map has. When the best route still goes into one, it's asked for
     * again with a box round each zone it enters, and the new routes are kept if the best one enters fewer. If that request fails,
     * can't find a way round, or loses the departure time, the first routes stand. The extra request keeps what it found out to
     * itself ([TomTomRest.Outcome]), so it never changes what the trip reads about the first one, or about a newer trip's.
     */
    private fun keepOutOfZones(rs: List<Route>, ask: (List<Pair<LL, LL>>, TomTomRest.Outcome) -> List<Route>): List<Route> {
        val zones = zonesToAvoid
        val top = rs.firstOrNull() ?: return rs
        if (zones.isEmpty()) return rs
        // (TomTom couldn't keep out of the roads you asked to avoid or the closures: no more boxes will help)
        if (TomTomRest.avoidDropped) return rs
        val base = TomTomRest.avoidRects
        val hit = Zones.touched(top, zones).size
        if (hit == 0) return rs
        val boxes = Zones.boxesFor(top, zones, base.size)
        if (boxes.isEmpty()) return rs
        val departed = TomTomRest.departApplied
        val said = TomTomRest.Outcome()
        // (no signal, a refusal: the first routes are still good)
        val again = try { ask(base + boxes, said) } catch (e: Exception) { return rs }
        // (the boxes had to be left out, or a route for now came back in place of one timed for the departure you asked for)
        if (said.avoidDropped || said.departApplied != departed) return rs
        val best = again.firstOrNull() ?: return rs
        return if (Zones.touched(best, zones).size < hit) again else rs
    }

    /** Routes from TomTom. */
    private fun routesFrom(from: LL, to: LL, alternatives: Boolean, departAtMs: Long, via: List<LL>, headingDeg: Double, quick: Boolean,
                           eco: TomTomRest.Eco = TomTomRest.Eco.NO): List<Route> =
        TomTomRest.routes(apiKey, from, to, alternatives, departAtMs, via, headingDeg, quick, eco).let { rs ->
            keepOutOfZones(rs) { rects, said -> TomTomRest.routes(apiKey, from, to, alternatives, departAtMs, via, headingDeg, quick, eco, rects, said) }
        }.let { rs ->
            val zones = zonesToAvoid
            if (zones.isEmpty()) rs else EcoPolicy.outOfZones(rs) { Zones.touched(it, zones).size }
        }.also { rs ->
            for (r in rs) r.from = "tomtom"
            if (Vehicle.lorry) for (r in rs) r.lorry = "full"
        }

    /** Online routes, the simpler of two much alike first ([simple]: a new route, not a reroute or a check while driving). */
    private fun netRoutes(from: LL, to: LL, alternatives: Boolean, departAtMs: Long = 0L, via: List<LL> = emptyList(), headingDeg: Double = -1.0, quick: Boolean = false,
                          simple: Boolean = false, eco: TomTomRest.Eco = TomTomRest.Eco.NO): List<Route> {
        val all = routesFrom(from, to, alternatives, departAtMs, via, headingDeg, quick, eco).let { got -> if (paceOn()) got.map { YourPace.adjust(ctx, it) } else got }
        // (Settings > Traffic from > Horizon: the routes get our own colours instead of TomTom's)
        if (HorizonTraffic.on(prefs)) for (r in all) try { HorizonTraffic.colour(r) } catch (e: Exception) { }
        // (the eco route is an extra, left out of the choices below; startRoute puts it first)
        val (last, rs) = all.partition { it.eco }
        if (!simple || rs.size < 2) return all
        var out = if (prefs.b(PreferenceKeys.PREFER_SIMPLE, true)) simplerFirst(rs)
            // (with both of these off the quickest always goes first: the order they came in isn't always by time, #656)
            else if (!prefs.b(PreferenceKeys.PREFER_MAIN_ROADS, false)) MainRoadPolicy.quickestFirst(rs) { it.time } else rs
        out = mainRoadsFirst(out)
        return out + last
    }

    /** Settings > Routes > Prefer main roads: of the routes offered, one that keeps off small roads goes first (#402). */
    private fun mainRoadsFirst(rs: List<Route>): List<Route> {
        if (rs.size < 2 || !prefs.b(PreferenceKeys.PREFER_MAIN_ROADS, false)) return rs
        val i = MainRoadPolicy.pick(rs.map { it.time }, rs.map { it.minorM })
        if (i <= 0) return rs
        val pick = rs[i]; rs.forEach { it.simpler = false }; pick.mainRoads = true
        return listOf(pick) + rs.filter { it !== pick }
    }

    /** The turns a driver actually makes on [r]: every step but "carry on", the start and the end. */
    private fun turnCount(r: Route): Int = RouteGuidancePolicy.guidanceSteps(r.steps, r.mine.isNotBlank()).count { s ->
        val m = s.maneuver.uppercase()
        !(m == "STRAIGHT" || m == "FOLLOW" || m.startsWith("DEPART") || m.startsWith("ARRIVE"))
    }

    /**
     * The simpler of routes that take about the same time goes first: when another route is no more than a minute and a half
     * slower (3% on long trips) and has clearly fewer turns, it's the one chosen. A route with far fewer turns keeps to the main
     * roads instead of cutting through back streets to save a few seconds (the "interesting" routes people mentioned). The
     * quicker one stays on the list to pick.
     */
    private fun simplerFirst(rs: List<Route>): List<Route> {
        val top = rs.first()
        val slack = max(90.0, top.time * 0.03)
        val t0 = turnCount(top)
        val pick = rs.drop(1).filter { r ->
            val t = turnCount(r)
            r.time <= top.time + slack && t0 - t >= 3 && t <= t0 * 0.8
        }.minWithOrNull(compareBy<Route> { turnCount(it) }.thenBy { it.time }) ?: return rs
        pick.simpler = true
        return listOf(pick) + rs.filter { it !== pick }
    }

    /** The departure time was used for the last route (it isn't with every service or route). */
    private val departApplied: Boolean get() = TomTomRest.departApplied

    /** Place search: TomTom's with a key (fuzzy, finds house numbers near you as you type), otherwise OpenStreetMap's. */
    /** Counts searches: each new one makes the one before it stale, so it stops instead of finishing lookups nobody will see. */
    @Volatile private var searchGen = 0L

    private fun netGeocode(country: String, q: String, near: LL?, typed: Boolean = false, gen: Long = -1L): List<Place> {
        // (gen -1: a search that isn't replaced by typing, a voice command or a route to a named place, so it's never stale)
        val stale = { gen >= 0 && gen != searchGen }
        if (hasKey && refusedKey != apiKey) {
            val tt = try { TomTomRest.geocode(apiKey, country, q, near, typed) } catch (e: Exception) { if (e is kotlinx.coroutines.CancellationException) throw e; null }
            // TomTom refused the search (a key without the Search API, the daily limit): said once a session, as the results
            // otherwise just look thin
            TomTomRest.lastSearchError?.let { err -> if (!ttSearchWarned) { ttSearchWarned = true; scope.launch { toast(L.t("TomTom search didn't work: {0}", err.take(160)), 8000) } } }
            if (stale()) return emptyList()
            return tt ?: OsmSearch.geocode(country, q, near)
        }
        // no key: OpenStreetMap's free search
        return OsmSearch.geocode(country, q, near, typed)
    }

    private var ttSearchWarned = false

    /** Places of a kind nearby from whichever service is set up. */
    /** OpenStreetMap's places of [kind] near [c]: from the search files where they cover it, else its public server. */
    private fun osmNearby(kind: String, c: LL, radius: Int): List<Nearby> {
        val l = NearFiles.around(ctx, kind, c, radius)
        // (gyms, pharmacies...: the files may only have the few kilometres round you, so with hardly any there the server is asked further out)
        if (l != null && (l.size >= 3 || PlaceWords.of(kind) == null)) return l
        return try { Overpass.nearby(kind, c, radius).ifEmpty { l.orEmpty() } } catch (e: Exception) { if (l.isNullOrEmpty()) throw e else l }
    }
    private fun osmAlong(kind: String, line: List<LL>, radius: Int): List<Nearby> = NearFiles.along(ctx, kind, line, radius) ?: Overpass.nearbyAlong(kind, line, radius)

    private fun netPoiNearby(kind: String, c: LL, radius: Int): List<Nearby> =
        TomTomRest.poiNearby(apiKey, kind, c, radius)

    // ---- internals ----
    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private val said = HashSet<String>()
    private var lastIdx = 0
    private var offCount = 0
    /** How far along the route you last were for certain, and when: a jump far beyond it is a different road, not progress. */
    private var trustProg = -1.0
    private var trustAt = 0L
    private var lastReroute = 0L
    private var lastDraw = 0L
    /** Goes up when the route's traffic colours change, so the bar along the trip is coloured again as well as the line. */
    var sevTick by mutableIntStateOf(0)
        private set
    private var drawnWhole = false
    private var lastDrawProg = 0.0
    private var simJob: Job? = null
    private var simDist = 0.0
    // Route-matching state before the demo moves the simulated vehicle along the route.
    private var demoStartRoute: Route? = null
    private var demoStartLastIdx = 0
    private var demoStartTrustProg = -1.0
    private var demoStartTrustAt = 0L
    private var demoStartInitialSnapPending = false
    private var demoStartGoodHead: Double? = null
    /** Genuine device/vehicle GPS, kept separate from positions generated by demo drive. */
    private val demoGpsFix = DemoGpsFixState()
    private var lastRaw: LL? = null
    private var lastGpsTime = 0L
    private var msgToken = 0
    private var lm: LocationManager? = null
    private var limitAt = 0L
    private var limitPos: LL? = null
    private var camAt = 0L
    private var camPos: LL? = null
    private var cameras: List<LL> = emptyList()
    private val camAlerted = HashSet<LL>()
    /** Cameras already given the second, close-up beep (just before you pass them, GitHub #268). */
    private val camNearBeeped = HashSet<LL>()
    private var drove = false
    private var stillSince = 0L
    private val moving = OnTheMove()
    /** On a drive, traffic lights and queues included, until the car has been parked for a few minutes (for the search on the car screen, #843). */
    var onDrive by mutableStateOf(false)
        private set
    private var posSavedAt = 0L
    private var tripOn = false
    private var tripT0 = 0L
    private var tripDistance = 0.0
    private var tripMoveSec = 0L
    private var tripTop = 0.0
    private var tripLast: LL? = null
    private var tripDest = ""

    init {
        // (once: the map data, key and settings a version from before the MapLibre map left on the device are deleted)
        try { OldMapCleanup.run(ctx, prefs) } catch (e: Throwable) { }
        NetHealth.appCtx = ctx.applicationContext
        BgLog.appCtx = ctx.applicationContext
        ItalyTollRates.appCtx = ctx.applicationContext
        EuFuel.filesDir = ctx.filesDir
        Elevation.dir = java.io.File(ctx.cacheDir, "dem")
        CarTrains.filesDir = ctx.filesDir   // (the car-train lines, for Avoid car trains)   // (Italy's fuel price list is kept on the device)
        // the language for directions (Settings > Sound & voice > Language): before the voice starts, so it starts in it
        try { L.set(prefs.s(PreferenceKeys.APP_LANG, "auto")) } catch (e: Exception) { }
        try { L.setVoice(prefs.s(PreferenceKeys.VOICE_LANG, "")) } catch (e: Exception) { }
        // (and the map's place names in it too)
        applyMapLanguage()
        // offline mode (Settings > Offline maps): set before anything goes online
        Net.offline = prefs.b(PreferenceKeys.OFFLINE_MODE, false)
        // 12 or 24-hour clock times: the device's own setting unless Settings picks one
        try { Clock.init(ctx, prefs) } catch (e: Exception) { }
        // Horizon Plus (Play edition, once the key server is set up; nothing otherwise): what Play says this person has,
        // and the key server's tokens
        try { KeyServer.start(ctx, prefs); PlusBilling.start(ctx, prefs) } catch (e: Throwable) { }
        // an older pack on the unit goes into its own area folder (it's the area that was chosen then)
        try { migratePack() } catch (e: Exception) { }
        // speed limits and the wrong-way warning read the roads from a downloaded area when one covers you (no network needed)
        // (these outlive this engine: with its own context in them, the last car screen's engine and map stayed in memory after unplugging)
        val app = ctx.applicationContext
        Overpass.localWays = { p -> OfflineLimits.waysNear(app, p) }
        // with nothing downloaded: the same roads, a small square at a time
        Overpass.fileWays = { p, hd -> LimitFiles.waysNear(app, p, hd) }
        // the phone and car screens share the trip (joined a moment after start, once this engine is fully set up)
        scope.launch { delay(1500); RouteSync.register(this@NavEngine) }
        // a place sent from your phone (Settings > Places & trips): looked for shortly after starting, then every minute
        scope.launch {
            delay(6000)
            while (true) {
                try {
                    val code = prefs.s(PreferenceKeys.LINK_CODE, "")
                    if (!isCar && code.isNotBlank() && prefs.s(PreferenceKeys.LINK_ROLE, "") == "car" && appVisible && route == null && phoneDest == null && online()) {
                        val last = prefs.s(PreferenceKeys.LINK_LAST, "")
                        val got = withContext(Dispatchers.IO) { try { CarLink.latest(code, last) } catch (e: Exception) { null } }
                        if (got != null && got.id != last) { prefs.put(PreferenceKeys.LINK_LAST, got.id); if (route == null) { phoneStops = got.stops; phoneVia = got.via; phoneDest = got.place } }
                    }
                } catch (e: Exception) { }
                delay(60_000)
            }
        }
        // Android Auto: a trip saved on the phone for it
        scope.launch { delay(3000); while (isCar) { delay(2000); try { offerSaved() } catch (e: Exception) { } } }
        // the performance meter (Settings > Smoothness), once a second while it's on
        scope.launch {
            while (true) {
                delay(1000)
                PerfStats.on = prefs.b(PreferenceKeys.PERFORMANCE_METER, false)
                if (PerfStats.on) perfSample() else if (perfLine.isNotEmpty()) perfLine = ""
                // (the traffic view when stopped shouldn't depend on the GPS still sending positions while you're stationary)
                // (once for each stop: where the overview wasn't allowed (near a turn or the end, after the map was moved) this repeated
                // every second for as long as you stood still, re-drawing the whole route each time, stingone #463)
                if (stoppedSince > 0L && stopKickFor != stoppedSince && !stoppedOverview && following && android.os.SystemClock.elapsedRealtime() - stoppedSince > 30_500L &&
                    prefs.b(PreferenceKeys.STOPPED_OVERVIEW, true)) { stopKickFor = stoppedSince; fix?.let { try { onPosition(it, true) } catch (e: Exception) { } } }
                // (the circling camera, likewise: to start it, and to keep it going, as the camera stops after 4 s without a new target)
                else if (stoppedSince > 0L && following && prefs.b(PreferenceKeys.ORBIT, false) &&
                    (orbiting || android.os.SystemClock.elapsedRealtime() - stoppedSince > orbitAfterMs() + 500L)) fix?.let { try { onPosition(it, true) } catch (e: Exception) { } }
            }
        }
        // look for a newer app and newer map data straight after starting (the checks are a few small requests)
        scope.launch {
            if (Updater.enabled) try { withContext(Dispatchers.IO) { Updater.cleanUp(ctx) } } catch (e: Exception) { }
            delay(3_000)
            // (the phone's app does the update checks; the car screen's engine doesn't repeat them)
            if (!isCar) onOpened()
            // (a head unit can leave the app open for days: look again now and then while it's on the screen. checkForUpdate decides how often)
            if (!isCar && Updater.enabled) while (true) { delay(5 * 60_000L); if (appVisible && online()) checkForUpdate() }
        }
        try {
            val o = org.json.JSONObject(prefs.s(PreferenceKeys.RESUME, "{}"))
            val age = System.currentTimeMillis() - o.optLong("b", o.optLong("t"))
            if (o.has("la") && age < 4 * 60_000L) {
                // the app was navigating a moment ago (Android restarted it, e.g. when the screen switched between day and night):
                // carry straight on, stops included, without asking
                val d = PlacePin.read(o)
                val vs = o.optJSONArray("v")
                val stops = if (vs == null) emptyList() else (0 until vs.length()).mapNotNull { i -> try { val q = vs.getJSONObject(i); PlacePin.read(q) } catch (e: Exception) { null } }
                scope.launch {
                    var n = 0
                    while (fix == null && n < 40) { delay(500); n++ }
                    if (route != null) return@launch
                    // (started again right by the destination, the head unit switched off and on there: you'd arrived)
                    if (stops.isEmpty() && fix?.let { Geo.dist(it.pos, d.pos) < 400.0 } == true) { prefs.put(PreferenceKeys.RESUME, "{}"); return@launch }
                    via = stops
                    loadEcoBefore()
                    toast(L.t("Carrying on to {0}", d.name), 3500)
                    keepLastNext = true
                    startRoute(d, 0, keepVia = true, startNow = true)
                }
            } else if (o.has("la") && (age < 15 * 60_000L || (o.optBoolean("pause") && age < 3 * 3600_000L))) {
                // stopped navigating 4 to 15 minutes ago, or a trip paused by a stop on the way (up to 3 hours ago, pc4096): offer to
                // carry on ("Resume trip" on the phone; on Android Auto a card that carries on by itself after a few seconds).
                // Not when you're already at the destination
                val d = PlacePin.read(o)
                resume = d
                scope.launch {
                    var n = 0
                    while (fix == null && n < 40) { delay(500); n++ }
                    if (fix?.let { Geo.dist(it.pos, d.pos) < 400.0 } == true && resume === d) { resume = null; prefs.put(PreferenceKeys.RESUME, "{}") }
                }
            }
        } catch (e: Exception) { }
        tts = TextToSpeech(ctx) { status ->
            if (status != TextToSpeech.SUCCESS) {
                // no working text-to-speech on this unit: the beeps still sound, but nothing can be said (this used to fail silently)
                scope.launch { toast(L.t("No voice for directions: install or turn on a text-to-speech engine (Settings > Sound & voice > Voice and language)"), 9000) }
            }
            if (status == TextToSpeech.SUCCESS) {
                ttsReady = true
                val r = setVoiceLanguage()
                if (r == TextToSpeech.LANG_MISSING_DATA || r == TextToSpeech.LANG_NOT_SUPPORTED) {
                    val r2 = tts?.setLanguage(Locale.UK)
                    if (r2 == TextToSpeech.LANG_MISSING_DATA || r2 == TextToSpeech.LANG_NOT_SUPPORTED)
                        scope.launch { toast(L.t("The text-to-speech voice has no language installed, so directions can't be spoken. Add one in Settings > Sound & voice > Voice and language"), 9000) }
                }
                voiceChan = prefs.s(PreferenceKeys.VOICE_CHANNEL, "nav")
                tts?.setAudioAttributes(speechAttrs)
                tts?.setOnUtteranceProgressListener(object : android.speech.tts.UtteranceProgressListener() {
                    override fun onStart(id: String?) {}
                    // (a direction spoken in parts, a street name in another language's voice: the music comes back after the last part)
                    // (with more still queued, the check in [duck] hands the music back once all of it is said)
                    override fun onDone(id: String?) {
                        if (id?.startsWith("file") == true) { voiceFileReady(id, true); return }
                        if (id?.startsWith("part") != true && tts?.isSpeaking != true && !viaBusy) unduck()
                    }
                    @Deprecated("Deprecated in Java") override fun onError(id: String?) {
                        if (id?.startsWith("file") == true) { voiceFileReady(id, false); return }
                        if (id?.startsWith("part") != true) unduck()
                    }
                })
            }
        }
        // holding on a place you've just tapped on the map goes there by its name (a shop, a station...), anywhere else to a dropped pin
        // (while you're driving a route, holding adds the place as a stop on the way instead of replacing where you're going)
        map.onLongPress = { p ->
            val t = tappedPoi
            val place = if (t != null && Geo.dist(t.second, p) < 60.0 && android.os.SystemClock.uptimeMillis() - tappedAt < 120_000L) { tappedPoi = null; Place(t.first, "", t.second) }
                else Place("Dropped pin", "", p)
            // What's here: a card with the road, its limit and the area first, with Go / Add as a stop (Settings > On the map)
            if (prefs.b(PreferenceKeys.WHATS_HERE, true)) showHere(place)
            else if (route != null && !previewing && dest != null) addStop(place) else startRoute(place)
        }
        map.onBearing = { b -> if (abs(angDiff(compassDeg, b)) >= 1.5) compassDeg = b }
        map.onAlprTap = { who -> toast(L.t("Number-plate camera") + (if (who.isNotBlank()) " · $who" else ""), 3500) }
        map.onMineTap = { i -> if (!isCar) { signCard = null; myCard = i } }
        map.onReportTap = { p -> showReport(p) }
        // (only with HERE's traffic, which says when they end, and not on the car's screen)
        map.onSignTap = { p, shut -> (!isCar && HereTraffic.on(prefs)).also { if (it) showSign(p, shut) } }
        // a shop or business tapped on the map: its preview card (it used to only say to hold on it)
        map.onPoiTap = { name, p, kind ->
            // (one of the app's own fuel / charger / car park icons can sit on the map's own label for the same place, and both
            // report the tap: the card opens once)
            val tapNow = android.os.SystemClock.uptimeMillis()
            // (the app's icon says what kind of place it is, so it still opens the card if the map's own label got there first)
            val again = tappedPoi?.let { (_, q) -> tapNow - tappedAt < 800L && Geo.dist(q, p) < 80.0 } == true && (kind.isEmpty() || tappedKind.isNotEmpty())
            if (!again) {
            tappedPoi = name to p; tappedAt = tapNow; tappedKind = kind
            if (prefs.b(PreferenceKeys.WHATS_HERE, true)) showHere(Place(name, "", p), kind)
            else toast(L.t(if (route != null) "{0}: hold on it to add it as a stop" else "{0}: hold on it to go there", name), 3000)
            }
        }
        map.onTouched = { mapTouches++ }
        // (with "all locations" open the map stays where it's moved, and "Search this area" shows)
        map.onUserGesture = {
            mapTouches++
            // (moved by hand: a place card settling no longer moves the map back)
            focusUntil = 0L
            gestureAt = android.os.SystemClock.elapsedRealtime()
            if (following && keepsZoom()) keepBaseZoom = map.zoomNow().takeUnless { it.isNaN() }
            if (chain != null) chainMoved = true else { if (following) { following = false }; altFitting = false; scheduleRecentre(12_000) }
            // moving the map with no route: the panel under the search bar tucks away so the map can be seen (TouristCreepy1884)
            if (route == null && !previewing && chain == null) homeTucked = true
        }
        // Map cards switch immediately; the side routes list keeps its two-tap confirmation.
        map.onAltTap = { i -> switchToAlt(i) }
        map.onChainTap = { i -> chainTapped(i) }
        // the parked-car spot is no longer used (the app lives in the car): drop any old one
        if (prefs.s(PreferenceKeys.PLACE_PARKED, "").isNotBlank()) places.clearParked()
        map.onError = { msg -> onMapError(msg) }
        // with no signal Mapbox's map keeps showing what it has stored; only when it starts missing pieces does the pack's map take over
        map.onOwnModelFailed = { why ->
            scope.launch { toast(L.t("The map couldn't load your 3D model, so the car shows instead. Try exporting it again as a plain .glb (no Draco or KTX2 compression)") + (if (why.isNotBlank()) " ($why)" else ""), 10_000) }
        }
        map.onTileMissing = {
            val now = android.os.SystemClock.uptimeMillis()
            if (!mapGaps && !online()) {
                if (now - gapFirstAt > 20_000L) { gapFirstAt = now; gapCount = 0 }
                if (++gapCount >= 3) { mapGaps = true; scope.launch { applyStyle(lastDark) } }
            }
        }
        map.onStyleLoaded = {
            styleRetry = 0
            mapWatchJob?.cancel()
            // A style replacement can reset the camera pitch. Restore the driver's saved 2D / 3D choice, but only while the map
            // is following you: the route overview, route choice, the flat stopped view and a chain list keep their own flat view.
            if (following && !previewing && !stoppedOverview && chain == null) map.setTilt(if (tilt3d) 55.0 else 0.0)
        }
        try {
            plannedTrips = PlannedReminder.readAll(prefs.s(PreferenceKeys.PLANNED, "")).filter { it.until > System.currentTimeMillis() }
            // (a phone that has been restarted has forgotten its reminder)
            PlannedReminder.arm(ctx, prefs, plannedTrips)
        } catch (e: Exception) { }
        if (plannedTrips.isNotEmpty()) watchPlanned()
        // the world's speed cameras: read straight away, downloaded once and refreshed every two weeks (tried again while there's no signal)
        scope.launch {
            withContext(Dispatchers.IO) { SpeedCams.load(ctx) }
            delay(5_000)
            while (true) {
                val got = SpeedCams.version
                if (online()) withContext(Dispatchers.IO) { try { SpeedCams.fetch(ctx) } catch (e: Exception) { } }
                if (SpeedCams.version != got) { camAt = 0L; camPos = null }
                if (!SpeedCams.needsRefresh(ctx)) break
                delay(600_000)
            }
        }
        // and its average speed checks, the same way
        scope.launch {
            withContext(Dispatchers.IO) { AvgList.load(ctx) }
            delay(7_000)
            while (true) {
                val had = AvgList.ready
                if (online()) withContext(Dispatchers.IO) { try { AvgList.fetch(ctx) } catch (e: Exception) { } }
                if (AvgList.ready && !had) avgCacheFor = null
                if (!AvgList.needsRefresh(ctx)) break
                delay(600_000)
            }
        }
        // clean air zones are downloaded once and refreshed monthly
        scope.launch {
            delay(15_000)
            try { if (Zones.needsRefresh(ctx) && online()) { withContext(Dispatchers.IO) { Zones.fetch(ctx) }; zonesVersion++ } else withContext(Dispatchers.IO) { Zones.all(ctx) } } catch (e: Exception) { }
        }
    }

    /** Which sound channel the voice uses: "nav" (navigation, the normal one) or "media" (Settings > Sound > Voice channel). Some
     *  head units have the navigation channel turned right down or not wired to the speakers, so the beeps (on the media channel)
     *  sounded but the spoken directions never did. */
    private var voiceChan = "nav"
    /** The Android sound channel for [voiceChan]. Some head units' own "Broadcast" or prompt volume is one of the last three, so the
     *  voice can be kept apart from the music on units that play the navigation channel as media (monxDIFIED, #307). */
    private val voiceUsage: Int get() = when (voiceChan) {
        "media" -> android.media.AudioAttributes.USAGE_MEDIA
        "notif" -> android.media.AudioAttributes.USAGE_NOTIFICATION
        "alarm" -> android.media.AudioAttributes.USAGE_ALARM
        "ring" -> android.media.AudioAttributes.USAGE_NOTIFICATION_RINGTONE
        else -> android.media.AudioAttributes.USAGE_ASSISTANCE_NAVIGATION_GUIDANCE
    }
    private val speechAttrs: android.media.AudioAttributes get() = android.media.AudioAttributes.Builder()
        .setUsage(voiceUsage)
        .setContentType(android.media.AudioAttributes.CONTENT_TYPE_SPEECH).build()
    private val audioMgr = ctx.getSystemService(Context.AUDIO_SERVICE) as android.media.AudioManager
    private var focusReq: android.media.AudioFocusRequest? = null

    /** Lowers the music while a spoken instruction plays, so it can be heard. */
    /**
     * The music is lowered (or paused, on head units that pause instead) while the voice speaks, and given back afterwards.
     * One request at a time: a second direction while the first was still being said used to ask again, and the first request
     * was never handed back, so on some head units the music or radio stopped for good after a direction (adernev). A direction
     * cut off by the next one reports nothing, so a check every second hands it back once the voice has been quiet for two
     * seconds, whatever the speech engine reports.
     */
    private fun duck() {
        synchronized(this) {
            if (focusReq == null) try {
                focusReq = takeFocus("voice")
            } catch (e: Exception) { }
        }
        val t = ++duckToken
        scope.launch {
            delay(1500)
            var quiet = 0
            repeat(60) {
                if (t != duckToken || focusReq == null) return@launch
                if (tts?.isSpeaking != true && !viaBusy) { if (++quiet >= 2) { unduck(); return@launch } } else quiet = 0
                delay(1000)
            }
            if (t == duckToken) unduck()
        }
    }
    @Volatile private var duckToken = 0

    private fun unduck() {
        synchronized(this) {
            if (focusReq != null) giveFocus("voice")
            focusReq = null
        }
    }

    /*
     * One hold on the music for the voice and the beeps together (#224, ajg0001: on a Ford through Android Auto the music stayed
     * quiet after a speed limit alert). The beep and the spoken alert each used to ask Android to lower the music, at the same time,
     * and each gave it back on its own; Android counts them as one request from the app, but some cars (through Android Auto) count
     * two, and the second "give back" never came, so the car kept the music down. Now the first one to start asks, the last one to
     * finish gives it back, once, and anything held for over 90 seconds is given back whatever happens.
     */
    private val focusLock = Any()
    private var focusHolds = 0
    private var focusHeld: android.media.AudioFocusRequest? = null
    private var focusSince = 0L
    private val focusOne = android.media.AudioFocusRequest.Builder(android.media.AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
        .setAudioAttributes(android.media.AudioAttributes.Builder().setUsage(android.media.AudioAttributes.USAGE_ASSISTANCE_NAVIGATION_GUIDANCE)
            .setContentType(android.media.AudioAttributes.CONTENT_TYPE_SPEECH).build())
        .setOnAudioFocusChangeListener { }.build()

    /** Lowers the music (if this is the first thing to want it lowered). Returns a token for [giveFocus]'s bookkeeping. */
    private fun takeFocus(why: String): android.media.AudioFocusRequest {
        synchronized(focusLock) {
            val now = System.currentTimeMillis()
            // held far too long (a "give back" was lost): start again from nothing
            if (focusHolds > 0 && now - focusSince > 90_000) { forceGiveBack("held over 90 s"); }
            if (focusHolds++ == 0) {
                // (Android lets the music app decide how far it drops, so it can't be lowered further from here: "pause" asks it to stop
                // for the voice and carry on after, GitHub #338. Only for the voice, not the beeps)
                val pause = why == "voice" && prefs.b(PreferenceKeys.VOICE_PAUSES_MUSIC, false)
                val req = if (pause) android.media.AudioFocusRequest.Builder(android.media.AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)
                    .setAudioAttributes(if (voiceChan != "nav") speechAttrs else focusOne.audioAttributes).setOnAudioFocusChangeListener { }.build()
                else if (voiceChan != "nav") android.media.AudioFocusRequest.Builder(android.media.AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
                    .setAudioAttributes(speechAttrs).setOnAudioFocusChangeListener { }.build() else focusOne
                focusHeld = req; focusSince = now
                val r = try { audioMgr.requestAudioFocus(req) } catch (e: Exception) { -1 }
                SoundLog.note(ctx, "music lowered for the $why" + if (r != android.media.AudioManager.AUDIOFOCUS_REQUEST_GRANTED) " (Android said $r)" else "")
            }
            return focusHeld ?: focusOne
        }
    }

    /** Gives the music back once nothing else still wants it lowered. */
    private fun giveFocus(why: String) {
        synchronized(focusLock) {
            if (focusHolds <= 0) return
            if (--focusHolds == 0) {
                val req = focusHeld; focusHeld = null
                try { req?.let { audioMgr.abandonAudioFocusRequest(it) } } catch (e: Exception) { }
                SoundLog.note(ctx, "music given back after the $why (${(System.currentTimeMillis() - focusSince) / 100 / 10.0} s)")
            }
        }
    }

    private fun forceGiveBack(why: String) {
        synchronized(focusLock) {
            val req = focusHeld; focusHeld = null; focusHolds = 0
            try { req?.let { audioMgr.abandonAudioFocusRequest(it) } } catch (e: Exception) { }
            SoundLog.note(ctx, "music given back: $why")
        }
    }

    /** Puts an alert on screen as a prominent banner. */
    /**
     * Shows a pop-up, one at a time. Only speed cameras, sharp bends and traffic jams pop up unless Settings › Alerts › Other
     * warnings as pop-ups is on (speed bumps and stop signs do too: they only chime, and a chime alone doesn't say what for; the rest are still said or chimed as set): with everything popping up there was too much to take
     * in (by email). One that comes while another is showing waits its turn, and is dropped if it has waited too long to still be
     * true. A camera takes over from the one showing (that one comes back after it: a bend's only if you're not through it yet).
     */
    fun raiseAlert(kind: String, text: String, ms: Long = 5000, force: Boolean = false, voteId: String = "", sub: String = "", code: String = "", stay: Boolean = false) {
        // ([force]: other drivers' reports always pop up, so their Still there / Gone buttons can be reached)
        if (!force && !popupAllowed(kind)) return
        // (on foot or on a bike the driving warnings, cameras and speed limits, aren't for you)
        if (walk != null && !isCar) return
        // (the waiting list is only touched on the main thread)
        if (android.os.Looper.myLooper() != android.os.Looper.getMainLooper()) { scope.launch { raiseAlert(kind, text, ms, force, voteId, sub, code, stay) }; return }
        val a = AlertInfo(kind, text, ms, voteId, sub, code, stay)
        val cur = alert
        when {
            cur == null || cur.kind == kind -> showAlert(a)
            // (a camera can't wait: it takes the place of the one showing, which comes back after it)
            // (nor does anything wait behind a level crossing held until you're over it)
            kind == "camera" || kind == "mycam" || (cur.stay && cur.kind == "rail") -> { alertQueue.removeAll { it.first.kind == cur.kind }; alertQueue.addFirst(cur to System.currentTimeMillis()); showAlert(a) }
            else -> { alertQueue.removeAll { it.first.kind == kind }; alertQueue.addLast(a to System.currentTimeMillis()) }
        }
    }
    private fun popupAllowed(kind: String): Boolean =
        kind == "camera" || kind == "mycam" || kind == "bump" || kind == "stop" || kind.startsWith("bend") || kind == "jam" || kind == "rail" || kind == "limit" || kind == "wrongway" || kind == "border" || prefs.b(PreferenceKeys.ALL_POPUPS, false)
    /** Pop-ups waiting for the one on screen to go, with when they came. */
    private val alertQueue = ArrayDeque<Pair<AlertInfo, Long>>()
    private fun showAlert(a: AlertInfo) {
        alert = a
        val t = ++alertToken
        scope.launch { delay(if (a.stay) 5 * 60_000L else a.ms); if (t == alertToken) { alert = null; nextAlert() } }
    }
    /** Takes the pop-up on screen away (a bend you're through), and shows the next one waiting, if any. */
    private fun clearAlert(prefix: String) {
        if (android.os.Looper.myLooper() != android.os.Looper.getMainLooper()) { scope.launch { clearAlert(prefix) }; return }
        alertQueue.removeAll { it.first.kind.startsWith(prefix) }
        if (alert?.kind?.startsWith(prefix) == true) { alertToken++; alert = null; nextAlert() }
    }
    /** Clears only a camera alert held until passed (never shared mobile-camera reports, which also use kind "camera"). */
    private fun clearHeldAlert(kind: String) {
        if (android.os.Looper.myLooper() != android.os.Looper.getMainLooper()) { scope.launch { clearHeldAlert(kind) }; return }
        alertQueue.removeAll { it.first.kind == kind && it.first.stay }
        if (alert?.let { it.kind == kind && it.stay } == true) { alertToken++; alert = null; nextAlert() }
    }
    private fun nextAlert() {
        scope.launch {
            // (a short gap, so it's clear a new one has come)
            delay(500)
            if (alert != null) return@launch
            val now = System.currentTimeMillis()
            while (alertQueue.isNotEmpty()) {
                val (a, at) = alertQueue.removeFirst()
                // (a bend's "take it at" stays true until you're through it; held camera alerts stay valid while still ahead)
                val stillValid = when {
                    a.kind.startsWith("bend") -> true
                    a.stay && a.kind == "camera" -> cameraDist != null
                    a.stay && a.kind == "mycam" -> myDist != null
                    a.stay && a.kind == "rail" -> railDist != null
                    else -> now - at < (if (a.kind == "bump" || a.kind == "stop") 3_000L else 12_000L)
                }
                if (stillValid) { showAlert(a); return@launch }
            }
        }
    }

    /** Plays a sample alert (chime, banner and voice) so the sound can be checked. */
    fun testAlert() {
        chime(android.media.ToneGenerator.TONE_PROP_PROMPT)
        raiseAlert("camera", L.t("Speed camera ahead"))
        speak(L.voiced { L.t("Speed camera ahead") }, true)
    }

    fun shutdown() {
        // (first: the glide runs on the screen's own refresh, not in the scope cancelled below, so it has to be told, #734)
        closed = true
        RouteSync.unregister(this); CarBluetooth.stop(this)
        stopLocation(); simJob?.cancel(); tts?.shutdown(); try { clearVia() } catch (e: Exception) { }
        // everything this engine had running (its timers and lookups) stops with it: the car screen makes a new
        // engine each time the phone is plugged in, and the old one must not keep going in the background
        try { scope.coroutineContext[Job]?.cancel() } catch (e: Exception) { }
        try { searchScope.coroutineContext[Job]?.cancel() } catch (e: Exception) { }
        try { toneGen?.release() } catch (e: Exception) { }; toneGen = null
        // (Android holds on to it, and with it this whole engine and its map, for as long as the app runs)
        netCallback?.let { try { (ctx.getSystemService(Context.CONNECTIVITY_SERVICE) as android.net.ConnectivityManager).unregisterNetworkCallback(it) } catch (e: Exception) { } }; netCallback = null
    }

    fun toast(msg: String, ms: Long = 4000) {
        message = L.branded(msg)
        msgAction = null
        val token = ++msgToken
        scope.launch { delay(ms); if (token == msgToken) { message = null; msgAction = null } }
    }

    /** A short message with one button ([label]); tapping it runs [act] and closes the message. */
    fun toastAction(msg: String, label: String, ms: Long, act: () -> Unit) {
        toast(msg, ms)
        val token = msgToken
        msgAction = label to {
            if (token == msgToken) { message = null; msgAction = null; msgToken++ }
            try { act() } catch (e: Exception) { }
        }
    }

    // ---- style ----
    fun styleUrl(dark: Boolean): String {
        val traffic = prefs.b(PreferenceKeys.TRAFFIC, true)
        return if (hasKey && prefs.mapSource() == "tomtom" && refusedKey != apiKey && ttMapRefusedKey != apiKey) TomTomRest.styleUrl(apiKey, dark, traffic)
        else OsmStyle.json(dark)
    }


    /**
     * ISO country the place search is limited to; blank means anywhere. Until you choose in Settings ("auto"), it's the country
     * you're in, worked out from your GPS position, so people outside the UK can find their own addresses straight away.
     */
    /**
     * Left-hand drive (driver on the left, as in the US and most of Europe): the screen is mirrored, with the cards on the right
     * and the round buttons on the left. Until it's chosen in Settings, it follows the country you're in.
     */
    val mirrored: Boolean get() = when (prefs.s(PreferenceKeys.DRIVE, "")) {
        "lhd" -> true
        "rhd" -> false
        else -> detectedCountry.isNotBlank() && detectedCountry.uppercase() !in KEEP_LEFT
    }

    /** Roundabout traffic follows the country's road rules, not the driver's steering-wheel or card position setting. */
    val roundaboutClockwise: Boolean get() = if (detectedCountry.isNotBlank()) detectedCountry.uppercase() in KEEP_LEFT else !mirrored

    /** The screen layout's side: the turn card and cards on the right (buttons on the left) when true. Follows the steering wheel
     *  side unless Settings > Screen and sizes > Card positions puts the turn card on a side of its own. */
    val layoutMirrored: Boolean get() = if (isCar) carMirrored else when (prefs.s(PreferenceKeys.CARDS_SIDE, "auto")) { "left" -> false; "right" -> true; else -> mirrored }
    /** The same for the Android Auto screen, which has its own choice (Settings › Android Auto › Card positions). */
    val carMirrored: Boolean get() = when (prefs.s(PreferenceKeys.CAR_CARDS_SIDE, "left")) { "left" -> false; "right" -> true; else -> driverOnRight(prefs.s(PreferenceKeys.DRIVE, ""), detectedCountry) }
    /** The car screen with its cards on the right, but the search bar in the free corner on the left (Android Auto's row is in the way). */
    @Volatile var carBarLeft = false

    /** The speed limit sign to draw: the white "SPEED LIMIT" board in the US, "MAXIMUM" in Canada, the red roundel elsewhere. */
    /** UK road numbers as little signs on the turn card (karthikeyansr): in the UK, the Isle of Man and the Channel Islands. */
    val ukRoadBadges: Boolean get() = detectedCountry.uppercase() in setOf("GB", "UK", "IM", "JE", "GG")

    val limitSignStyle: String get() = when (detectedCountry.uppercase()) { "US", "PR", "GU", "VI", "AS", "MP" -> "us"; "CA" -> "ca"; else -> "round" }

    fun countryCode(): String { val v = prefs.s(PreferenceKeys.COUNTRY, "auto"); return if (v == "auto") detectedCountry else v }

    /** The country you're in (from the GPS), remembered between drives; blank until it's known. */
    var detectedCountry by mutableStateOf(prefs.s(PreferenceKeys.COUNTRYDETECTED, "").also { Overpass.knownCountry = it.uppercase() })
        private set
    private var countryTryAt = 0L
    /** The first successful lookup establishes where this session started; it isn't announced as a border crossing. */
    private var countryInitialised = false

    private fun detectCountry(lat: Double, lon: Double, speedMps: Double) {
        val now = android.os.SystemClock.elapsedRealtime()
        // Recheck periodically while GPS is moving: the old one-shot lookup never noticed a border crossed later in the drive.
        if (countryTryAt != 0L && now - countryTryAt < 120_000L) return
        // once known, only looked up again after driving 15 km from where it was last found: a lookup every 2 minutes cost a
        // Mapbox request each time on head units with no geocoder of their own, about 30 an hour, for a country that rarely changes
        countryCheckedAt?.let { if (countryInitialised && Geo.dist(it, LL(lat, lon)) < 15_000.0) return }
        countryTryAt = now
        scope.launch {
            val cc = withContext(Dispatchers.IO) {
                val g = try {
                    @Suppress("DEPRECATION")
                    android.location.Geocoder(ctx, Locale.UK).getFromLocation(lat, lon, 1)?.firstOrNull()?.countryCode
                } catch (e: Exception) { null }
                // no geocoder on this unit (or no signal): a rough outline of Great Britain and Northern Ireland
                g ?: (if (lat in 49.85..60.9 && lon in -8.2..1.8 && !(lon < -5.45 && lat < 54.05) && !(lat < 51.0 && lon > 1.0)) "GB" else null)
                    // (head units mostly have no geocoder: without this the country stayed unknown outside Britain and roundabouts were
                    // drawn the British way round in the Netherlands, GitHub #285)
                    // (then OpenStreetMap, given only roughly where you are: once, and again after a long drive)
                    ?: (if (online()) try { PackRegions.countryAt(lat, lon) } catch (e: Exception) { null } else null)
            }
            if (cc == null) { countryTryAt = now - 90_000L; return@launch }
            val up = cc.uppercase()
            val previous = detectedCountry.uppercase()
            Overpass.knownCountry = up
            if (up != previous) {
                detectedCountry = up
                prefs.put(PreferenceKeys.COUNTRYDETECTED, up)
                // Don't announce the country already occupied when the app starts, or GPS drift while parked.
                // (nor when the welcome message is telling you: see checkBorder)
                if (countryInitialised && previous.isNotBlank() && speedMps >= 2.0 && border.isBlank()) {
                    BorderDrivingInfo.forCountry(up)?.let { BorderCrossingNotifier.show(ctx, it) }
                }
            }
            countryInitialised = true
            countryCheckedAt = LL(lat, lon)
        }
    }
    /** The state, region or country you're in ([Borders.Area.code]), "" until it's known or with the message switched off. */
    @Volatile private var border = ""
    private var borderAt: LL? = null
    private var borderBusy = false
    private val crossings = Borders.Crossings()

    /** "Welcome to Texas": looked up in the boundary files every 150 m or so of driving, off the main thread. */
    private fun checkBorder(at: LL, speed: Double) {
        if (!prefs.b(PreferenceKeys.WELCOME, true)) { border = ""; borderAt = null; crossings.reset(); return }
        // (standing still, on foot or in a demo there's no border to cross)
        if (borderBusy || walk != null || simMode != 0 || borderAt != null && speed < 3.0) return
        borderAt?.let { if (Geo.dist(it, at) < 150.0) return }
        borderBusy = true
        scope.launch {
            try {
                val a = withContext(Dispatchers.IO) { Borders.at(ctx, at) } ?: return@launch
                borderAt = at
                val from = border
                val into = crossings.next(a, System.currentTimeMillis())
                border = crossings.now
                if (into == null) return@launch
                val abroad = !into.sameCountry(from)
                val name = if (abroad) Borders.country(into.country, L.locale) else into.name(L.lang)
                if (name.isBlank()) return@launch
                val info = if (abroad) BorderDrivingInfo.forCountry(into.country) else null
                // (the rest of the app's country follows at the next position, not up to 15 km on)
                if (abroad) { countryCheckedAt = null; countryTryAt = 0L; if (info != null && !appVisible && !isCar) BorderCrossingNotifier.show(ctx, info) }
                val sub = info?.let { listOf(it.shortLimits(), it.shortEmergency().let { n -> if (n.isEmpty()) "" else L.t("Emergency {0}", n) }).filter { s -> s.isNotEmpty() }.joinToString(" · ") }.orEmpty()
                val text = L.t("Welcome to {0}", if (L.lang == "en") Borders.the(name) else name)
                raiseAlert("border", text, 8000, sub = sub, code = if (abroad) into.country else into.letters)
                if (route != null && !previewing) speak(L.voiced {
                    val n = if (abroad) Borders.country(into.country, L.locale) else into.name(L.lang)
                    L.t("Welcome to {0}", if (L.lang == "en") Borders.the(n) else n)
                }, true)
            } catch (e: kotlinx.coroutines.CancellationException) { throw e } catch (e: Exception) { } finally { borderBusy = false }
        }
    }

    /** Where the country was last found (see detectCountry). */
    @Volatile private var countryCheckedAt: LL? = null

    private var styleJob: kotlinx.coroutines.Job? = null

    private var lastDark = true

    // ---- offline pack download (runs here so it carries on when you leave the settings page) ----
    var packBusy by mutableStateOf(false)
    var packStatus by mutableStateOf("")
    var packRev by mutableStateOf(0)

    /** The area being downloaded (shown on its row in Settings), or null. */
    var packDownloading by mutableStateOf<String?>(null)

    fun downloadPack(url: String, id: String, extrasUrl: String = url, onDone: () -> Unit = {}) {
        if (packBusy || url.isBlank()) return
        packBusy = true; packStatus = L.t("Starting…"); packDownloading = id
        // a notification with the progress, and Android keeps the app going while it's in the background (GitHub #599)
        PackDownloadService.start(ctx, packStatus)
        scope.launch {
            try {
                withContext(Dispatchers.IO) { OfflineRouter.download(ctx, url, id, extrasUrl) { packStatus = it; PackDownloadService.update(ctx, it) } }
                onDone()
                packStatus = L.t("Pack ready")
                toast(L.t("Offline pack ready"), 3000)
            } catch (e: Throwable) {
                packStatus = L.t("Download failed. Tap Download again to carry on.")
                prefs.put(DATA_WAIT, (System.currentTimeMillis() + 12 * 3_600_000L).toString())
            } finally {
                packBusy = false; packDownloading = null; packRev++; restyle()
                PackDownloadService.stop(ctx)
                // (updating by itself: on to the next area, while that's still allowed; otherwise they're offered as before)
                val next = autoPending.firstOrNull()
                if (next != null) { autoPending = autoPending.drop(1); if (autoDataNow()) updateData(next) else { dataUpdates = dataUpdates + next + autoPending; autoPending = emptyList() } }
            }
        }
    }

    /** Removes one downloaded area. */
    fun deletePack(id: String) {
        if (packBusy && packDownloading == id) return
        scope.launch {
            withContext(Dispatchers.IO) { OfflineRouter.deleteArea(ctx, id) }
            packStatus = ""; packRev++; restyle()
        }
    }

    // ---- several areas: the one you're in is used automatically ----
    private var areaCheckAt = 0L
    private var areaPending: String? = null

    /**
     * About once a minute: if another downloaded area fits where you are better (the smallest one that covers you), switch to it
     * once it's been the better fit on two checks in a row (so a border, where boxes overlap, doesn't flip it back and forth).
     */
    private fun checkArea(p: LL) {
        val now = System.currentTimeMillis()
        if (now - areaCheckAt < 60_000L || packBusy) return
        areaCheckAt = now
        scope.launch {
            val (cur, best) = withContext(Dispatchers.IO) {
                val ids = OfflineRouter.installedIds(ctx)
                if (ids.size < 2) return@withContext null to null
                OfflineRouter.activeId(ctx) to OfflineRouter.areaFor(ctx, p)
            }
            if (best == null || best == cur) { areaPending = null; return@launch }
            if (areaPending != best) { areaPending = best; areaCheckAt = now - 45_000L; return@launch }   // look again in ~15 s
            areaPending = null
            withContext(Dispatchers.IO) { OfflineRouter.setActive(ctx, best) }
            packRev++
            if (useOfflineMap()) restyle()
        }
    }
    fun restyle() = applyStyle(lastDark)

    /** True when the map should be drawn from the downloaded pack: always, or (in auto) when there is no signal. */
    private var styleRetry = 0

    /** The map style failed to load (usually a signal blip): try again a few times, then fall back to the downloaded map if there is one. */
    /** A key TomTom's map server turned away (it may still work for search and routes): the OpenStreetMap map is used instead. */
    @Volatile private var refusedKey: String? = null
    /** A TomTom key whose map wouldn't load (it may still plan routes and search): the OpenStreetMap map shows instead until the app restarts. */
    @Volatile private var ttMapRefusedKey: String? = null

    /**
     * The map never appearing with no error at all (reported now and then): 25 s after asking for it,
     * the app asks the map's server itself, from this device, and says what's actually in the way (a blocked server, the clock),
     * once a run. The answer goes in the feedback report too.
     */
    private var mapWatchJob: kotlinx.coroutines.Job? = null
    private var mapChecked = false
    private var mapCheckNote = ""
    private fun watchMapLoad() {
        if (mapChecked) return
        mapWatchJob?.cancel()
        mapWatchJob = scope.launch {
            delay(25_000L)
            if (map.styleShown || Net.offline || mapChecked) return@launch
            mapChecked = true
            val (code, why) = try { withContext(Dispatchers.IO) { MapServerCheck.run() } } catch (e: Exception) { "failed" to "" }
            mapCheckNote = "Map check (OpenFreeMap): " + code
            if (!map.styleShown && why.isNotEmpty()) toast(L.t(why), 12_000)
        }
    }

    /** The last error the map gave (for the feedback report). */
    @Volatile private var lastMapError = ""

    private fun onMapError(msg: String) {
        // (kept for the feedback report without any key in it, and with the web address shortened so the reason itself fits)
        lastMapError = scrubKeys(msg).replace(Regex("https?://([^/\\s']+)[^\\s']*"), "$1/…").take(200)
        val m = msg.lowercase()
        // TomTom's map wouldn't load with this key, though the key may still plan routes (zedje85: TomTom's map for routes was
        // set, and the refusal was taken for another problem, so no map showed at all). The OpenStreetMap map shows instead for
        // now, with a note saying why; TomTom's map is tried again next time the app starts. A signal problem is retried as usual.
        val mNoUrl = m.replace(Regex("https?://\\S+"), "")
        val sigProblem = mNoUrl.contains("resolve") || mNoUrl.contains("timeout") || mNoUrl.contains("timed out") || mNoUrl.contains("unreachable") || mNoUrl.contains("network")
        if (m.contains("api.tomtom.com") && !sigProblem && !Net.offline) {
            if (ttMapRefusedKey != apiKey) { ttMapRefusedKey = apiKey; scope.launch { applyStyle(lastDark) } }
            return
        }
        // a secure connection refused: almost always the head unit's clock being wrong
        if (m.contains("certificate") || m.contains("ssl") || m.contains("handshake") || m.contains("chain validation")) {
            NetHealth.tlsFailAt = System.currentTimeMillis()
            toast(L.t("The map couldn't make a secure connection. Check the head unit's date and time are right."), 9000)
            return
        }
        // offline mode: the map isn't meant to reach the network, so there's nothing to report or retry
        if (Net.offline) return
        val network = m.contains("resolve") || m.contains("host") || m.contains("timeout") || m.contains("timed out") || m.contains("connect") || m.contains("network") || m.contains("unreachable")
        if (!network) { toast(L.t("Map: {0}", msg), 5000); return }
        styleRetry++
        if (styleRetry == 1) toast(L.t("No signal for the map: trying again…") + NetHealth.clockHint(), if (NetHealth.clockHint().isEmpty()) 3000 else 8000)
        // still no signal: the downloaded pack's own map meanwhile
        if (styleRetry == 2 && OfflineMap.installed(ctx) && OfflineMap.hasFonts(ctx) && prefs.s(PreferenceKeys.OFF_MAP, "auto") != "never") {
            try { map.setStyleUrl(OfflineServer.styleJson(ctx, lastDark)) } catch (e: Exception) { }
        }
        if (styleRetry > 8) return
        val wait = listOf(2_000L, 4_000L, 8_000L, 15_000L, 30_000L, 30_000L, 60_000L, 60_000L)[(styleRetry - 1).coerceIn(0, 7)]
        scope.launch { delay(wait); applyStyle(lastDark) }
    }

    /** The last place tapped on the map (name and spot), and when. */
    private var tappedPoi: Pair<String, LL>? = null
    private var tappedAt = 0L
    private var tappedKind = ""

    /** With no signal, the map has started missing pieces (an area it hasn't stored): the pack's map is used until signal returns. */
    @Volatile private var mapGaps = false
    private var gapFirstAt = 0L
    private var gapCount = 0

    fun useOfflineMap(): Boolean {
        if (!OfflineMap.installed(ctx) || !OfflineMap.hasFonts(ctx)) return false
        if (Net.offline) return true
        return when (prefs.s(PreferenceKeys.OFF_MAP, "auto")) {
            "always" -> true
            "never" -> false
            // no signal: the map carries on with what it has stored (areas seen recently); the pack's own map only takes over once it
            // starts missing pieces
            else -> !online() && mapGaps
        }
    }

    /**
     * Whether the MapLibre map draws the downloaded pack's map at [at] (the map's middle): with no signal, in Offline mode, or with
     * "Downloaded" chosen in Which map to draw, and only where the area in use covers it (elsewhere it carries on with the areas it
     * has stored). Reads files: call on a work thread.
     */
    fun mapLibrePack(at: LL?): Boolean {
        if (!OfflineMap.installed(ctx) || !OfflineMap.hasFonts(ctx)) return false
        val use = when {
            Net.offline -> true
            else -> when (prefs.s(PreferenceKeys.OFF_MAP, "auto")) { "always" -> true; "never" -> false; else -> !online() }
        }
        if (!use) return false
        val p = at ?: return true
        val b = OfflineRouter.activeId(ctx)?.let { OfflineRouter.bounds(ctx, it) } ?: return true
        return p.lat >= b[0] && p.lat <= b[2] && p.lon >= b[1] && p.lon <= b[3]
    }

    private var netWatching = false
    private var netCallback: android.net.ConnectivityManager.NetworkCallback? = null
    /** Switches between the online and downloaded map by itself when the connection comes or goes. */
    fun watchNetwork() {
        if (netWatching) return
        netWatching = true
        try {
            val cm = ctx.getSystemService(Context.CONNECTIVITY_SERVICE) as android.net.ConnectivityManager
            val c = object : android.net.ConnectivityManager.NetworkCallback() {
                override fun onAvailable(network: android.net.Network) { mapGaps = false; scope.launch { delay(2000); applyStyle(lastDark); checkForUpdate(); checkDataUpdates(); completeShortRoute() } }
                override fun onLost(network: android.net.Network) { scope.launch { delay(800); applyStyle(lastDark) } }
            }
            cm.registerDefaultNetworkCallback(c); netCallback = c
        } catch (e: Exception) { }
    }

    private var lightJob: kotlinx.coroutines.Job? = null

    /**
     * Standard's light for now: dawn and dusk around sunrise and sunset, otherwise day or night (the app's own day / night choice).
     * "Day" or "Night" picked in Settings is kept as it is.
     */
    /**
     * The map's light is dim (dusk, dawn or night). Around sunset the light follows the sun while the car may still say it's day,
     * and Android Auto's cards stayed white on a dark map; they go by this as well.
     */
    var mapLooksDark by mutableStateOf(false)
        private set

    private fun setLight(preset: String) {
        map.setLightPreset(preset)
        // (dawn is the dark dawn now: the cards go dark with it, to match a head unit still in its dark mode)
        val dim = preset != "day"
        if (dim != mapLooksDark) mapLooksDark = dim
    }

    /** The night look was picked (Always night) while the sun is up: the stars, street lamps and headlight beam stay off (#225). */
    var daylightOutside by mutableStateOf(false)
        private set

    private fun updateDaylightOutside(dark: Boolean) {
        // on the car screen, also when the car itself (or the phone) says night while the sun is up: many cars and Android Auto's own
        // "always dark" setting keep the screen dark all day, and the lamps, beam and stars came on at midday there (bijindas, #225)
        val forced = if (isCar) prefs.s(PreferenceKeys.CARTHEME, "car").let { it == "night" || it == "dusk" || (dark && (it == "car" || it == "phone")) }
            else prefs.s(PreferenceKeys.THEME, "auto").let { it == "night" || it == "dusk" || it == "dawn" }
        val pos = fix?.pos ?: prefs.s(PreferenceKeys.LASTLAT, "").toDoubleOrNull()?.let { la -> prefs.s(PreferenceKeys.LASTLON, "").toDoubleOrNull()?.let { lo -> LL(la, lo) } }
        val v = forced && pos != null && Sun.isDay(pos.lat, pos.lon, System.currentTimeMillis())
        if (v != daylightOutside) daylightOutside = v
        map.daylightOutside = v
    }

    /** The map's light for now ([lightPreset0]), with night shown as dusk when "Night looks like dusk" is on (Settings). */
    private fun lightPreset(dark: Boolean): String = lightPreset0(dark).let { if (it == "night" && prefs.b(PreferenceKeys.NIGHT_AS_DUSK, false)) "dusk" else it }

    private fun lightPreset0(dark: Boolean): String {
        try { updateDaylightOutside(dark) } catch (e: Throwable) { }
        // the car screen goes by its own choice (Always day / Always night on the car), not the phone's: with the phone set to Night,
        // picking Always day on the car still left the car's map dark, and the other way round
        if (isCar) when (prefs.s(PreferenceKeys.CARTHEME, "car")) { "day" -> return "day"; "night" -> return "night"; "dusk" -> return "dusk" }
        val theme = prefs.s(PreferenceKeys.THEME, "auto")
        if (!isCar && theme == "day") return "day"
        if (!isCar && theme == "night") return "night"
        // (Dusk: the evening light all the time, #559)
        if (!isCar && theme == "dusk") return "dusk"
        if (!isCar && theme == "dawn") return "dawn"
        if (theme == "times") return if (dark) "night" else "day"
        // (Phone's dark mode: the map simply matches the phone's own light / dark setting. On a phone, Auto now follows the sun
        // below, with its dawn and dusk light: lukaszsakul, #181)
        if (!isCar && theme == "phone") return if (dark) "night" else "day"
        // Headlights (and the car screen following the car): only the lights decide, so a tunnel at midday goes properly dark and
        // coming out goes straight back to day. The sun's dawn and dusk light is left out, as it would tint the map whatever the
        // lights say. (Until the head unit has been seen switching with the lights, sun times stand in, so dark already follows them.)
        if (theme == "lights" || (isCar && prefs.s(PreferenceKeys.CARTHEME, "car").let { it == "car" || it == "phone" })) return if (dark) "night" else "day"
        val pos = fix?.pos ?: prefs.s(PreferenceKeys.LASTLAT, "").toDoubleOrNull()?.let { la -> prefs.s(PreferenceKeys.LASTLON, "").toDoubleOrNull()?.let { lo -> LL(la, lo) } }
        val ph = pos?.let { Sun.phase(it.lat, it.lon, System.currentTimeMillis()) } ?: ""
        return when {
            ph == "dawn" || ph == "dusk" -> ph
            dark -> "night"
            else -> "day"
        }
    }

    /**
     * The map: OpenStreetMap's, in the app's own colours, or with no signal the downloaded pack's own.
     */
    fun applyStyle(dark: Boolean) {
        lastDark = dark
        map.nightStyle = dark
        if (map.onRestyle == null) map.onRestyle = { restyle() }
        watchNetwork()
        styleJob?.cancel()
        // (live traffic is Plus's: none on the free OpenStreetMap version)
        map.setTraffic(prefs.b(PreferenceKeys.TRAFFIC, true) && !Plus.free)
        setLight(lightPreset(dark))
        // the light follows the sun (dawn, day, dusk, night) without waiting for the day / night switch
        if (lightJob == null) lightJob = scope.launch { while (true) { delay(60_000L); try {
            setLight(lightPreset(lastDark))
            // the map's own dusk and night colours, as the light changes
            run { val o = osmLook; if (o != null && o != osmLookNow(lastDark)) applyStyle(lastDark) }
        } catch (e: Throwable) { } } }
        osmLook = null
        watchMapLoad()
        map.keepBaseLook = false
        map.recolourBase = false
        // no signal (or "Downloaded" chosen): the pack's own map, served from the phone. Satellite is online photos, so it
        // wins while there's a connection (with "Downloaded" chosen, switching satellite on used to do nothing at all)
        if (useOfflineMap() && !(map.isSatellite && online())) {
            if (map.isSatellite) toast(L.t("Satellite view needs a connection: showing the downloaded map until it's back"), 5000)
            // (the downloaded map is served from the unit itself, at a local address: the map engine has to be let load it, even in
            // Offline mode, where it was kept off the network altogether and so loaded none of it, Johnm76 #208: a blank map with
            // only the street names and lights on it. Nothing goes online: every piece of this map comes from the unit)
            try { map.setStyleUrl(OfflineServer.styleJson(ctx, dark)); return } catch (e: Exception) { android.util.Log.w("NavEngine", "offline map", e) }
        }
        OfflineServer.stop()
        // the OpenStreetMap map's night colours at dusk and dawn as well (the screen goes dark then), lighter at dusk
        val look = osmLookNow(dark)
        val d = look != "day"
        map.nightStyle = d
        osmLook = look
        map.setStyleUrl(OsmStyle.json(d, look == "dusk"))
    }

    /** The OpenStreetMap map's look being shown ("day", "dusk" or "night"), so the evening light can change it; null on other maps. */
    private var osmLook: String? = null
    private fun osmLookNow(dark: Boolean): String {
        if (!dark && !mapLooksDark && map.lightShown.value != "dawn") return "day"
        val p = lightPreset(dark)
        return if (p == "dusk") "dusk" else "night"
    }

    // ---- location ----
    @SuppressLint("MissingPermission")
    fun startLocation() {
        if (lm != null) return
        val m = ctx.getSystemService(Context.LOCATION_SERVICE) as LocationManager
        lm = m
        try {
            if (m.allProviders.contains(LocationManager.GPS_PROVIDER))
                m.requestLocationUpdates(LocationManager.GPS_PROVIDER, 1000L, 0f, this, Looper.getMainLooper())
            if (m.allProviders.contains(LocationManager.NETWORK_PROVIDER))
                m.requestLocationUpdates(LocationManager.NETWORK_PROVIDER, 3000L, 0f, this, Looper.getMainLooper())
            // the newer of the two last positions the phone remembers (the GPS one can be from the last drive, hours ago and
            // somewhere else: it always won, even over a network position from a minute ago)
            listOfNotNull(m.getLastKnownLocation(LocationManager.GPS_PROVIDER), m.getLastKnownLocation(LocationManager.NETWORK_PROVIDER))
                .maxByOrNull { it.elapsedRealtimeNanos }?.let { handleLocation(it, true) }
            if (!isCar) askWhereNow(m)
        } catch (e: SecurityException) {
            lm = null
            toast(L.t("Location permission is needed for navigation"))
        } catch (e: Exception) {
            lm = null
            android.util.Log.w("NavEngine", "startLocation failed", e)
        }
    }

    /**
     * Asks the phone once for where it is right now, beside the usual updates: indoors or just after opening, the GPS can take a minute or
     * more, and until then the map stayed where you last had the app open. Android's own mix of GPS, Wi-Fi and mobile answers in a second or two.
     */
    @SuppressLint("MissingPermission")
    private fun askWhereNow(m: LocationManager) {
        val from = listOf("fused", LocationManager.NETWORK_PROVIDER).firstOrNull { p -> try { m.allProviders.contains(p) && m.isProviderEnabled(p) } catch (e: Exception) { false } } ?: return
        try {
            androidx.core.location.LocationManagerCompat.getCurrentLocation(m, from, null as android.os.CancellationSignal?, androidx.core.content.ContextCompat.getMainExecutor(ctx)) { l: Location? ->
                // (an old one, or one that comes after the GPS has been switched off again, isn't used)
                if (l != null && lm != null && android.os.SystemClock.elapsedRealtimeNanos() - l.elapsedRealtimeNanos < 60_000_000_000L) onLocationChanged(l)
            }
        } catch (e: Exception) { android.util.Log.w("NavEngine", "current location failed", e) }
    }

    private var awayAt = 0L
    private var awayFrom: LL? = null
    /** Left for another app, or the screen went off. */
    fun wentAway() { awayAt = android.os.SystemClock.elapsedRealtime(); awayFrom = fix?.pos }
    /** Back on screen: after more than half a minute with no trip running, the location is started afresh rather than trusted to carry on. */
    fun cameBack() {
        if (awayAt == 0L) { startLocation(); return }
        val gone = android.os.SystemClock.elapsedRealtime() - awayAt
        awayAt = 0L
        if (gone < 30_000L) awayFrom = null
        else if (route == null && walk == null && simMode == 0) { stopLocation(); lastGpsTime = 0L; stillAnchor = null }
        startLocation()
    }

    fun stopLocation() {
        try { lm?.removeUpdates(this) } catch (_: Exception) {}
        stopFallback()
        gpsHandler.removeCallbacks(gpsCheck); gpsLost = false
        lm = null
    }

    // ---- the GPS gone (a multi-storey car park, a garage) ----
    /** When the GPS last gave a usable position (0: not yet since the app opened), and the speed then (m/s). */
    private var goodGpsAt = 0L
    private var goodGpsSpeed = 0.0
    private val gpsHandler = android.os.Handler(Looper.getMainLooper())
    /** Runs only when nothing usable has come in for 8 seconds (30 after a Wi-Fi position, which come less often): each good position puts it back. */
    private val gpsCheck = Runnable {
        if (lm == null || goodGpsAt == 0L) return@Runnable
        startFallback()
        gpsLost = simMode == 0
    }
    /** Android's own mix of GPS, Wi-Fi, phone masts and motion sensors, asked for only while the GPS is gone (it would cost battery all the time). */
    private var fallback: LocationListener? = null
    @SuppressLint("MissingPermission")
    private fun startFallback() {
        val m = lm ?: return
        if (fallback != null) return
        try {
            if (!m.allProviders.contains("fused") || !m.isProviderEnabled("fused")) return
            // (all of the listener's methods written out: Android 10 and older have no built-in versions and would crash)
            val l = object : LocationListener {
                override fun onLocationChanged(l: Location) {
                    // (an old position handed over again says nothing about where you are now)
                    if (android.os.SystemClock.elapsedRealtimeNanos() - l.elapsedRealtimeNanos < 5_000_000_000L) this@NavEngine.onLocationChanged(l)
                }
                override fun onProviderDisabled(provider: String) {}
                override fun onProviderEnabled(provider: String) {}
                @Deprecated("Needed on Android 10 and older")
                override fun onStatusChanged(provider: String?, status: Int, extras: android.os.Bundle?) {}
            }
            fallback = l
            m.requestLocationUpdates("fused", 2000L, 0f, l, Looper.getMainLooper())
        } catch (e: Exception) { fallback = null; android.util.Log.w("NavEngine", "fallback location failed", e) }
    }
    private fun stopFallback() {
        fallback?.let { l -> try { (lm ?: ctx.getSystemService(Context.LOCATION_SERVICE) as LocationManager).removeUpdates(l) } catch (_: Exception) { } }
        fallback = null
    }
    /** A usable position came in ([gps]: from the GPS itself). */
    private fun gpsGood(gps: Boolean, speed: Double) {
        if (gps) { goodGpsAt = System.currentTimeMillis(); goodGpsSpeed = speed; if (fallback != null) stopFallback() }
        if (goodGpsAt == 0L) return
        if (gpsLost) gpsLost = false
        gpsHandler.removeCallbacks(gpsCheck); gpsHandler.postDelayed(gpsCheck, if (gps) 8000L else 30_000L)
    }

    /** Location supplied by the Android Auto host's vehicle GPS (Car App API 3). */
    @Volatile private var carLocationAt = 0L
    /** The usual time between the car's positions (smoothed, ms; 0 until two have come). */
    @Volatile private var carGapMs = 0L
    /** When the phone's own GPS last gave a position. */
    @Volatile private var phoneGpsAt = 0L
    /**
     * The car sends its position less than about once every 3.5 seconds. Some cars send one only every 5 seconds or so, and each
     * one held the phone's once-a-second GPS back for 5 seconds, so the arrow jumped along every 5 seconds on Android Auto
     * (nazfalas, #483). Then the phone's GPS is used while it's coming in, and the car's only when the phone's stops.
     */
    private fun carFeedSlow() = carGapMs > 3500L
    /** The car's last position, to check the phone's against (the two must agree before the phone's is used instead). */
    @Volatile private var lastCarPos: LL? = null
    fun onCarLocation(location: Location) {
        if (!isCar) return
        // Settings › Android Auto › Use the car's GPS: off, only the phone's GPS is used (some cars give a slow feed or a wrong
        // direction, the 3D car turning sideways, AlixzanderDB)
        if (!prefs.b(PreferenceKeys.CAR_GPS, true)) return
        val now = System.currentTimeMillis()
        // (a long gap, such as a tunnel, counts as 10 s, so the average comes back down soon after)
        if (carLocationAt > 0L) { val g = (now - carLocationAt).coerceIn(0L, 10_000L); carGapMs = if (carGapMs == 0L) g else (carGapMs * 3 + g) / 4 }
        carLocationAt = now
        lastCarPos = LL(location.latitude, location.longitude)
        // (for the problem report, read on the phone: how often the car sends its position and whether a speed comes with it)
        CarDiag.gps = "car GPS on, a position every ${"%.1f".format(java.util.Locale.US, carGapMs / 1000.0)} s, " +
            (if (location.hasSpeed()) "with speed" else "no speed") + ", car speed sensor " + (if (carSpeedMs != null) "yes" else "no")
        // (a slow car feed with the phone's GPS standing in: the car's positions wait, #483. Each one is still kept as the last car
        // position for working out the speed, so the first one used after the phone's GPS stops pairs with the one just before it)
        if (carFeedSlow() && now - phoneGpsAt < 3000L) { carSpeedFix.note(location.latitude, location.longitude, location.elapsedRealtimeNanos, android.os.SystemClock.elapsedRealtime()); return }
        val copy = Location(location).apply { provider = LocationManager.GPS_PROVIDER }
        // The car's GPS often sends no speed. On a route the arrow is moved along the route at the fix's speed and only eased
        // towards each new fix at a capped rate, so with no speed it crawled along well behind the car until it was 60 m back and
        // jumped (with no route it follows the fixes directly, so it looked right there). Missing speed is worked out from the
        // previous car fix instead
        val tNow = android.os.SystemClock.elapsedRealtime()
        if (!copy.hasSpeed()) carSpeedFix.speedTo(location.latitude, location.longitude, location.elapsedRealtimeNanos, tNow)?.let { copy.speed = it.toFloat() }
        carSpeedFix.note(location.latitude, location.longitude, location.elapsedRealtimeNanos, tNow)
        handleLocation(copy, false)
    }
    /** The last car position, for working out a speed when the car sends none. */
    private val carSpeedFix = FixSpeed()

    /** Speed from the car (Car App API 3, m/s, the dashboard's figure): shown in the problem report only. The arrow moves at the
     *  position's own speed (or one worked out in onCarLocation): with this figure first it fell behind the car whenever the
     *  sensor's last value was old or 0. */
    @Volatile private var carSpeedMs: Double? = null
    /** The last position came with a speed (some head-unit GPS chips send none, so a 0 there doesn't mean standing still). */
    @Volatile private var speedKnown = true
    fun onCarSpeed(mps: Double?) { carSpeedMs = mps }

    override fun onLocationChanged(l: Location) {
        // Keep phone GPS registered as a fallback, but don't let it overwrite a newer car-hardware fix (unless the car's are slow:
        // then the phone's GPS positions are used, never its rough network ones)
        val now = System.currentTimeMillis()
        // (noted even while the car's own GPS is used: it's what a false one is told by)
        if (l.provider == LocationManager.NETWORK_PROVIDER) gpsGuard.network(LL(l.latitude, l.longitude), if (l.hasAccuracy()) l.accuracy.toDouble() else 0.0, android.os.SystemClock.elapsedRealtime())
        // the phone's GPS stands in for a slow car feed only when it's a good fix that agrees with where the car says it is (a phone on
        // a hot dashboard, or one with a rough fix, used to pull the arrow off the road, Dotancom #489)
        val phoneGps = l.provider == LocationManager.GPS_PROVIDER && l.hasAccuracy() && l.accuracy <= 25f &&
            (lastCarPos?.let { Geo.dist(it, LL(l.latitude, l.longitude)) < 60.0 } ?: true)
        val usePhone = phoneGps && carFeedSlow()
        if (usePhone) phoneGpsAt = now
        // a phone GPS position with no speed gets one worked out from the phone's previous GPS position, as the car's do in
        // onCarLocation (a 0 there would hold the arrow back along the route). Only GPS positions: network ones jump about
        var use = l
        if (l.provider == LocationManager.GPS_PROVIDER) {
            val tNow = android.os.SystemClock.elapsedRealtime()
            if (!l.hasSpeed()) phoneSpeedFix.speedTo(l.latitude, l.longitude, l.elapsedRealtimeNanos, tNow)?.let { v -> use = Location(l).apply { speed = v.toFloat() } }
            phoneSpeedFix.note(l.latitude, l.longitude, l.elapsedRealtimeNanos, tNow)
        }
        if (isCar && now - carLocationAt < 5000L && !usePhone) return
        handleLocation(use, false)
    }
    /** The phone's last GPS position, for working out a speed when it comes with none. */
    private val phoneSpeedFix = FixSpeed()
    // Android 10 and older have no built-in versions of these: without them the app crashed as soon as GPS was switched off or on
    override fun onProviderDisabled(provider: String) {}
    override fun onProviderEnabled(provider: String) {}
    @Deprecated("Needed on Android 10 and older")
    @Suppress("DEPRECATION")
    override fun onStatusChanged(provider: String?, status: Int, extras: android.os.Bundle?) {}

    private var startSavedAt = 0L
    /** The GPS is giving positions that can't be true, and how often that began since the app opened (for the problem report). */
    private var gpsDoubted = false
    var gpsDoubts = 0
        private set

    private val gpsGuard = GpsGuard()
    /** False for a GPS position that can't be true ([GpsGuard]). Another app standing in for the GPS on purpose is let through. */
    private fun believed(l: Location): Boolean {
        val now = android.os.SystemClock.elapsedRealtime(); val at = LL(l.latitude, l.longitude)
        if (l.provider == LocationManager.NETWORK_PROVIDER) return true
        @Suppress("DEPRECATION") if (l.isFromMockProvider) return true
        return gpsGuard.ok(at, now)
    }

    private fun handleLocation(l: Location, first: Boolean) {
        if (!first && !believed(l)) {
            if (!gpsDoubted) { gpsDoubted = true; gpsDoubts++; android.util.Log.w("NavEngine", "GPS position not believed") }
            // (the false one got in before the network's came: go by that at once)
            val near = gpsGuard.network(android.os.SystemClock.elapsedRealtime())
            if (near != null && (fix == null || Geo.dist(fix!!.pos, near) > 20_000.0)) { goodGpsAt = 0L; lastGpsTime = 0L }
            return
        }
        if (gpsDoubted && !first && l.provider != LocationManager.NETWORK_PROVIDER) gpsDoubted = false
        if (!isCar) try { BgLog.fix(route != null && !previewing) } catch (e: Throwable) { }
        try { handleLocationInner(l, first) } catch (e: Exception) { android.util.Log.w("NavEngine", "location handling failed", e) }
        if (walk != null && !isCar) try { walkTick(LL(l.latitude, l.longitude)) } catch (e: Exception) { }
    }

    private fun handleLocationInner(l: Location, first: Boolean) {
        // a spot chosen with "Start from here" stands in for you until you're really on the move
        // (while a demo of it plays too, or the demo would end where you really are)
        if (startFrom != null) {
            if (simMode == 0 && l.hasSpeed() && l.speed > 4f) { startFrom = null; realFix = null }
            else { realFix = Fix(LL(l.latitude, l.longitude), realFix?.heading ?: 0.0, 0.0, 0.0, l.accuracy.toDouble()); return }
        }
        run {
            val t = System.currentTimeMillis()
            // where you are exactly (and which way you're facing), for the map to open right there next time
            if (t - startSavedAt > 15_000 && (!l.hasAccuracy() || l.accuracy < 60f)) {
                startSavedAt = t
                prefs.put(PreferenceKeys.STARTPOS, "%.5f,%.5f,%.0f".format(Locale.US, l.latitude, l.longitude, if (l.hasBearing()) l.bearing.toDouble() else -1.0))
            }
            if (t - posSavedAt > 600_000) {
                posSavedAt = t
                prefs.put(PreferenceKeys.LASTLAT, Math.round(l.latitude * 10) / 10.0)
                prefs.put(PreferenceKeys.LASTLON, Math.round(l.longitude * 10) / 10.0)
            }
        }
        detectCountry(l.latitude, l.longitude, if (l.hasSpeed()) l.speed.toDouble() else 0.0)
        checkBorder(LL(l.latitude, l.longitude), if (l.hasSpeed()) l.speed.toDouble() else 0.0)
        val now = System.currentTimeMillis()
        // (a remembered position more than 2 minutes old, shown while the GPS starts up, isn't taken for a live GPS fix: it used to
        // be, and the phone's network positions were then turned away for 10 s, or 2 minutes on a route, so standing still at the
        // start the arrow stayed where the phone last was until you drove off and the GPS caught up, neilch0111 #300)
        val stale = first && (android.os.SystemClock.elapsedRealtimeNanos() - l.elapsedRealtimeNanos) > 120_000_000_000L
        val isGps = l.provider == LocationManager.GPS_PROVIDER
        val accNow = if (l.hasAccuracy()) l.accuracy.toDouble() else 0.0
        // (once the GPS has been good, a very rough position doesn't move the arrow: a car park's walls threw it streets away)
        if (!first && goodGpsAt > 0L && simMode == 0 && NavigationPolicy.tooRough(accNow, isGps, goodGpsSpeed, now - goodGpsAt,
                fix?.let { Geo.dist(it.pos, LL(l.latitude, l.longitude)) } ?: Double.MAX_VALUE)) return
        if (l.provider == LocationManager.GPS_PROVIDER && !stale) lastGpsTime = now
        else if (l.provider != LocationManager.GPS_PROVIDER && now - lastGpsTime < 10000) return
        // with the GPS gone (a tunnel) a rough mobile-network position would throw the route off: keep estimating along the route instead
        else if (route != null && !previewing && glideOnRoute &&
            NavigationPolicy.shouldRejectNetworkPositionOnRoute(if (l.hasAccuracy()) l.accuracy.toDouble() else null, now - lastGpsTime)) return
        if (!first && NavigationPolicy.clearsNoGps(accNow, isGps)) gpsGood(isGps, if (l.hasSpeed()) l.speed.toDouble() else 0.0)
        val cur = LL(l.latitude, l.longitude)
        var h = demoGpsFix.latest?.heading ?: fix?.heading ?: 0.0
        if (l.hasBearing() && l.hasSpeed() && l.speed > 1.0f) h = l.bearing.toDouble()
        else lastRaw?.let { if (Geo.dist(it, cur) > 6) h = Geo.bearing(it, cur) }
        val prev = lastRaw
        if (prev == null || Geo.dist(prev, cur) > 6) lastRaw = cur
        // (a remembered position from a while ago: the speed you were doing then would send the arrow gliding on from it)
        val speed = if (l.hasSpeed() && !stale) l.speed.toDouble() else 0.0
        speedKnown = l.hasSpeed()
        // on a walk or a ride, going slowly or standing: the GPS can't tell which way you face, the phone's compass can. It turns
        // the arrow and the map only; the GPS's own direction is still the one you're moving in
        // also with no route on a phone, once you've not driven for 10 minutes: in a car the compass is thrown off by the metal round
        // it, and the map would swing about at every long queue (the same 10 minutes the stopped-in-traffic view uses)
        val sinceDriving = android.os.SystemClock.elapsedRealtime() - lastDrivingAt
        val freeSlow = route == null && !previewing && onPhone() && (faceAsked || lastDrivingAt == 0L || sinceDriving > 10 * 60_000L)
        // (asked for with the compass button: until you drive off again, or start a route)
        if (faceAsked && (route != null || speed > 4.0)) faceAsked = false
        faceWanted = !isCar && speed < 1.8 && (walk != null || freeSlow)
        if (faceWanted) compass.place(cur, if (l.hasAltitude()) l.altitude else 0.0)
        syncCompass()
        val realFix = Fix(cur, h, speed, if (l.hasAltitude()) l.altitude else 0.0, if (l.hasAccuracy()) l.accuracy.toDouble() else 0.0)
        demoGpsFix.update(realFix)
        // how long ago this position was measured (a chip hands it over a moment late, a car's feed later still), so the arrow is drawn
        // where you are now, not where you were then. A clock that makes no sense (over 5 s) is left out
        val lateMs = (android.os.SystemClock.elapsedRealtimeNanos() - l.elapsedRealtimeNanos) / 1_000_000L
        fixLate = if (lateMs in 0L..5000L) min(lateMs / 1000.0, 1.5) else 0.0
        // (the map's weak-GPS ring: not while the demo drive is showing a made-up position)
        map.pulseAllowed = simMode == 0; map.gpsFix(if (l.hasAccuracy()) l.accuracy else 0f)
        // (when the last real fix came in, so arrival is never decided on an old position: #419)
        if (!stale) liveFixAt = now
        // Keep collecting genuine GPS while the demo owns the displayed position. Do not feed it
        // through onPosition(), which would compete with the simulated vehicle.
        if (simMode != 0) return
        if (prev != null && speed > 0.8) {
            val d = Geo.dist(prev, cur)
            if (d in 3.0..200.0) { tripDist += d; tripMoving += 1.0 }
        }
        if (speed > tripMax) tripMax = speed
        try { evLearnTick(l, cur, speed, now) } catch (e: Exception) { }
        val firstFix = fix == null
        onPosition(realFix, firstFix || first)
        // opened again somewhere else, with the map left where you'd moved it to: it comes to where you are now
        if (!stale) awayFrom?.let { a ->
            awayFrom = null
            if (Geo.dist(a, cur) > 200.0 && !following && route == null && !previewing && hereState == null && chain == null) recenter()
        }
        if (firstFix) {
            map.cameraTo(cur, null, if (tilt3d) 55.0 else 0.0, 15.5, 0, 0.0)
            // the small search files round here, once the map has settled, so the first search is quick (no key only)
            scope.launch(Dispatchers.IO) {
                delay(20_000)
                try { if (piecesFor(cur) && online()) SearchPieces.fetchFor(ctx, "", cur, countryCode(), nearIsDownloaded(cur)) { true } } catch (e: Exception) { }
                // then the roads round here, only on a connection that isn't paid for by the megabyte
                delay(20_000)
                try { if (roadsFor(listOf(cur)) && online() && RoadPieces.unmetered(ctx)) RoadPieces.prepare(ctx, cur) { RoadPieces.unmetered(ctx) && !hasKey } } catch (e: Exception) { }
            }
        }
        // current weather is only used for the rain effect on the map, so it is only fetched when that is switched on
        // (every 10 minutes: showers come and go quicker than the 20 it used to be)
        // (a different key, or none any more: fetched again now, not in up to 10 minutes)
        val wxKey = prefs.s(PreferenceKeys.METOFFICE_KEY, "").trim()
        if (prefs.b(PreferenceKeys.RAIN_EFFECTS, DeviceClass.strong()) && (now - Weather.sharedAt > 10 * 60 * 1000L || wxKey != Weather.sharedKey)) {
            refreshWeather(cur)
        }
    }

    /** Fetches the current weather at [p] (Met Office with a key, else Open-Meteo). Also the Settings "Test" button. */
    fun refreshWeather(p: LL? = fix?.pos) {
        val at = p ?: return
        val key = prefs.s(PreferenceKeys.METOFFICE_KEY, "").trim()
        Weather.sharedAt = System.currentTimeMillis(); Weather.sharedKey = key
        scope.launch { weather = withContext(Dispatchers.IO) { Weather.fetch(at, key) } ?: weather }
    }

    // ---- extras: journey times, rain at destination, stops, arriving home ----
    private fun loadRain(to: Place, routeSecs: Double) {
        destRain = null
        scope.launch {
            // (an address from HERE: only roughly where it is)
            val at = if (HereSearch.from(to)) LL(Math.round(to.pos.lat * 100) / 100.0, Math.round(to.pos.lon * 100) / 100.0) else to.pos
            val f = withContext(Dispatchers.IO) { Weather.forecast(at) } ?: return@launch
            val idx = Math.round(routeSecs / 3600.0).toInt().coerceIn(0, f.hours.size - 1)
            val h = f.hours.getOrNull(idx) ?: return@launch
            val wet = h.code in 51..67 || h.code in 80..82 || h.code in 95..99
            val snow = h.code in 71..77 || h.code in 85..86
            if (h.rain >= 50 || wet || snow) destRain = (if (snow) "Snow" else "Rain") + " likely at arrival" + (if (h.rain >= 0) " (${h.rain}%)" else "")
        }
    }

    /** Forecast at points along the route, timed for when you will be there. */
    private fun loadRouteWeather(r: Route) {
        routeWx = emptyList()
        if (!prefs.b(PreferenceKeys.ROUTEWX, true) || r.cum.isEmpty()) return
        val total = r.cum.last()
        if (total < 10_000) return
        val fracs = if (total < 40_000) listOf(0.5, 1.0) else listOf(0.25, 0.5, 0.75, 1.0)
        scope.launch {
            val out = ArrayList<RouteWx>()
            for (fr in fracs) {
                val secs = r.time * fr
                val pos = pointAt(r, total * fr).first
                val f = withContext(Dispatchers.IO) { Weather.forecast(pos) } ?: continue
                val h = f.hours.getOrNull(Math.round(secs / 3600.0).toInt().coerceIn(0, f.hours.size - 1)) ?: continue
                out += RouteWx(Math.round(secs / 60.0).toInt(), h.code, h.temp, h.rain)
            }
            routeWx = out
        }
    }

    /** A sample beep, at the chime volume just set (Settings). */
    fun testChime() { if (soundMode != 2) guidanceBeep(false) }
    fun testSpeedAlert(kind: String) { if (soundMode != 2) guidanceBeep(true, kind, speedAlertVol) }
    private val speedAlertVol: Int get() = prefs.i(PreferenceKeys.SPEED_ALERT_VOL, chimeVol)
    private val chimeVol: Int get() = prefs.i(PreferenceKeys.CHIME_VOL, 70)
    /** A short line said as the voice is turned up, so the new level can be heard. */
    fun testVoice() { if (soundMode != 2) speak(L.voiced { L.t("You have arrived") }, true) }

    // one tone generator, kept and reused: making a new one for every beep leaked audio resources and caused hiccups over time
    private var toneGen: android.media.ToneGenerator? = null
    private fun chime(tone: Int = android.media.ToneGenerator.TONE_PROP_ACK) {
        if (soundMode == 2 || quiet() || carHiddenQuiet()) return
        // on Android Auto the phone's media sound only reaches the car's speakers while Android Auto is the car's sound source
        // (with the radio or the car's own music on, the speeding beep was never heard): there it goes out on the navigation
        // channel instead, like the spoken directions, which plays over whatever is on
        // The head unit too now (Reddit): its chimes went out on the music channel at full strength, so the head unit's volume knob
        // only reached them while music was the thing playing, and they were too short to catch. They now go on the same channel as
        // the spoken directions (Settings > Sound & voice > Voice channel), so turning the voice down turns them down too, and at
        // the strength set by "Chime volume"
        guidanceBeep(tone == android.media.ToneGenerator.TONE_PROP_BEEP2)
    }

    /** The over-the-limit and top-speed alert, in the sound chosen in Settings › Alerts › Speed alert sound (ILDEMONICO, #335). */
    private fun speedChime() {
        if (soundMode == 2 || quiet() || carHiddenQuiet()) return
        guidanceBeep(true, prefs.s(PreferenceKeys.SPEED_ALERT_SOUND, "double"), speedAlertVol)
    }

    // the speed alert's other sounds: a rising three-note siren, or a low double buzz, clearly unlike the camera and hazard beeps
    private fun alertPcm(kind: String): ShortArray {
        val rate = 22050
        val notes = if (kind == "siren") listOf(700.0 to 120, 1000.0 to 120, 1400.0 to 160) else listOf(330.0 to 200, 330.0 to 200)
        val gap = rate * 50 / 1000
        val total = notes.sumOf { rate * it.second / 1000 } + gap * (notes.size - 1)
        val out = ShortArray(total)
        var at = 0
        for ((i, nt) in notes.withIndex()) {
            val len = rate * nt.second / 1000
            for (j in 0 until len) {
                val env = minOf(1.0, minOf(j, len - j).toDouble() / (rate * 0.008))
                val x = Math.sin(2.0 * Math.PI * nt.first * j / rate)
                // (the buzz is a squared-off wave so it sounds harsher)
                val w = if (kind == "siren") x else Math.signum(x) * 0.8 + x * 0.2
                out[at + j] = (w * env * 0.55 * Short.MAX_VALUE).toInt().toShort()
            }
            at += len + (if (i < notes.size - 1) gap else 0)
        }
        return out
    }
    private val alertSiren by lazy { alertPcm("siren") }
    private val alertBuzz by lazy { alertPcm("buzz") }

    // the beep's sound, made once: a short 1 kHz tone (twice for a warning), faded in and out so it doesn't click
    private fun beepPcm(double: Boolean): ShortArray {
        val rate = 22050
        val one = rate * 140 / 1000; val gap = rate * 70 / 1000
        val n = if (double) one * 2 + gap else one * 2
        val fade = rate * 0.008
        return ShortArray(n) { i ->
            val j = if (double && i >= one + gap) i - one - gap else i
            val len = if (double) one else n
            if (double && i in one until one + gap) 0.toShort() else {
                val env = minOf(1.0, minOf(j, len - j).toDouble() / fade)
                (Math.sin(2.0 * Math.PI * 1000.0 * i / rate) * env * 0.55 * Short.MAX_VALUE).toInt().toShort()
            }
        }
    }
    private val beepSingle by lazy { beepPcm(false) }
    private val beepDouble by lazy { beepPcm(true) }
    @Volatile private var beepBusy = false

    /** A beep on the voice's channel (navigation, or media if chosen), with the music lowered for it. */
    private fun guidanceBeep(double: Boolean, kind: String = "double", vol: Int = chimeVol) {
        if (beepBusy) return
        if (walk != null && !isCar) return
        beepBusy = true
        scope.launch(Dispatchers.Default) {
            var tr: android.media.AudioTrack? = null
            var fr: android.media.AudioFocusRequest? = null
            try {
                val pcm = when { kind == "siren" -> alertSiren; kind == "buzz" -> alertBuzz; double -> beepDouble; else -> beepSingle }
                val attrs = android.media.AudioAttributes.Builder()
                    .setUsage(voiceUsage)
                    .setContentType(android.media.AudioAttributes.CONTENT_TYPE_SONIFICATION).build()
                if (prefs.b(PreferenceKeys.ALERT_DUCK, true)) fr = takeFocus("beep")
                val t = android.media.AudioTrack.Builder().setAudioAttributes(attrs)
                    .setAudioFormat(android.media.AudioFormat.Builder().setEncoding(android.media.AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(22050).setChannelMask(android.media.AudioFormat.CHANNEL_OUT_MONO).build())
                    .setTransferMode(android.media.AudioTrack.MODE_STATIC).setBufferSizeInBytes(pcm.size * 2).build()
                tr = t
                phoneSpeaker()?.let { d -> try { t.setPreferredDevice(d) } catch (e: Exception) { } }
                t.write(pcm, 0, pcm.size)
                // Settings > Sound & voice > Chime volume: compared with the spoken directions on the same channel
                try { t.setVolume(vol.coerceIn(5, 100) / 100f) } catch (e: Exception) { }
                t.play()
                delay(pcm.size * 1000L / 22050 + 250)
            } catch (e: Exception) {
            } finally {
                try { tr?.stop() } catch (e: Exception) { }
                try { tr?.release() } catch (e: Exception) { }
                if (fr != null) giveFocus("beep")
                beepBusy = false
            }
        }
    }

    private fun checkLimitChange(newMs: Double, estimated: Boolean) {
        if (!prefs.b(PreferenceKeys.LIMITCHANGE, true) || estimated) return
        val k = if (imperial) 2.23694 else 3.6
        val n = (Math.round(newMs * k / 5.0) * 5).toInt()
        if (announcedLimit < 0) { announcedLimit = n; return }
        if (n == announcedLimit) { candidateHits = 0; limitCandidate = -1; return }
        if (n == limitCandidate) candidateHits++ else { limitCandidate = n; candidateHits = 1 }
        if (candidateHits >= 2 && (fix?.speed ?: 0.0) > 3.0) {
            val now = System.currentTimeMillis()
            // back to the limit just left within 40 s (50 to 30 to 50 in a short stretch): the sign changes, but it isn't announced again
            val flicker = n == prevAnnouncedLimit && now - announcedLimitAt < 40_000
            // (a higher limit isn't said unless Also when it goes up is on: the sign changes and pulses. A lower one is what matters)
            val up = n > announcedLimit && !prefs.b(PreferenceKeys.LIMIT_UP_TOO, false)
            prevAnnouncedLimit = announcedLimit; announcedLimitAt = now
            announcedLimit = n; candidateHits = 0; limitCandidate = -1
            // "Warnings only" (sound mode 1) is for warnings, so a plain limit change isn't spoken or chimed in it
            if (flicker || up || soundMode != 0) { limitPulse = true; scope.launch { delay(3500); limitPulse = false }; return }
            // Settings > Alerts > When the limit changes: chime and voice, the voice alone, or the chime alone
            // (Settings › Alerts › Speed limit sounds off: no beep or voice for it, the other alerts as they are; Pop-up when the limit
            // changes off: no banner, the sign by the speedometer still pulses)
            // (not piled on top of other prompts: with a direction just said or about to be, or another warning on screen, the new
            // limit is shown on the sign by the speedometer, which pulses, but not chimed, said or popped up over the other one.
            // Everything at once was too much to take in, by email)
            val busy = now - lastSpokenAt < 5000L || (turn?.dist ?: Double.MAX_VALUE) < 150.0 || alert.let { it != null && it.kind != "limit" }
            val how = if (busy) "none" else if (prefs.b(PreferenceKeys.LIMIT_SOUNDS, true)) prefs.s(PreferenceKeys.LIMITCHANGE_HOW, "voice") else "none"
            if (!busy && prefs.b(PreferenceKeys.LIMIT_POPUP, false)) raiseAlert("limit", L.t("Speed limit {0}", n))
            if (how == "both" || how == "chime") chime()
            if (how == "both" || how == "voice") {
                // after the chime has finished, so the two don't talk over each other (on some units the voice was lost under it)
                if (how == "voice") speak(L.voiced { L.t("Speed limit {0}", n) }, true)
                else scope.launch { delay(450); speak(L.voiced { L.t("Speed limit {0}", n) }, true) }
            }
            limitPulse = true
            scope.launch { delay(3500); limitPulse = false }
        }
    }

    // ---- what the trip has really cost (Settings › Places and trips › Live fuel cost, ZarulOfficial #316) ----
    /** Switched on, and the economy and price set (Settings › Fuel), so there's something to work it out from. */
    fun liveFuelOn(): Boolean = prefs.b(PreferenceKeys.LIVE_FUEL, false) && fuelCostOf(1000.0) != null
    /** The fuel (or charging) for [metres] of driving, from the economy and pump price in Settings, or null if they're not set. */
    fun fuelCostOf(metres: Double): Double? {
        val ev = prefs.s(PreferenceKeys.FUEL_TYPE, "E10") == "EV"
        val mpg = prefs.s(if (ev) "evmpk" else "fuelmpg", "").toDoubleOrNull()?.takeIf { it > 0 } ?: return null
        val ppl = com.headunit.launcher.ui.pricePence(prefs.s(if (ev) "evppk" else "fuelppl", ""), ev, prefs) ?: return null
        return if (ev) metres / 1609.344 / mpg * ppl / 100.0 else metres / 1609.344 / mpg * 4.54609 * ppl / 100.0
    }
    /** How far you've really driven since this route started (by GPS, not the route's length). */
    val drivenThisRoute: Double get() = if (navStartMs > 0) max(0.0, tripDist - navStartDist) else 0.0

    /** A route is being driven (not just looked at): a place picked now can be a stop on the way, or where to go instead. */
    fun driving(): Boolean = route != null && !previewing && dest != null

    /** A place picked from a search or a list: while driving it's asked about first, otherwise the route to it starts. */
    fun goOrAsk(p: Place, ask: Boolean = true) {
        // (a GPX track from the search is driven, not offered as a stop: its start would be a strange place to stop)
        if (ask && driving() && !p.web.startsWith("gpx:")) choose = p else startRoute(p)
    }
    fun chooseStop() { val p = choose ?: return; choose = null; addStop(p) }
    fun chooseGo() { val p = choose ?: return; choose = null; startRoute(p) }

    /** "Add a stop at …" by voice, with only a name or address to go on: the best match is added (or gone to, with no route). */
    fun addStopByQuery(q: String) {
        scope.launch {
            val p = try { findPlaces(q).firstOrNull() } catch (e: kotlinx.coroutines.CancellationException) { throw e } catch (e: Exception) { null }
            if (p == null) toast(L.t("Couldn't find {0}", q), 4000)
            else if (driving()) addStop(p, next = true) else startRoute(p)
        }
    }

    /** [next]: the stop comes before the ones already there (asked for by voice: "add a stop at …" is where to go next). */
    fun addStop(p: Place, next: Boolean = false) {
        val d = dest ?: return
        via = if (next) listOf(p) + via else via + p
        // (following a track: the stops in the order the track passes them, #845)
        if (trackVia.isNotEmpty()) { val line = trackLine(); val at = trackAt(line); via = via.sortedBy { GpxStore.along(line, it.pos, at) } }
        stopMode = false
        clearNearby()
        toast(L.t("Stop added: {0}", p.name), 2500)
        startRoute(d, departMin, true, startNow = route != null && !previewing)
    }

    /** Route settings (avoid motorways, tolls...) changed: work the route out again with them, if there is one. */
    fun rerouteForSettings() {
        val d = dest ?: return
        startRoute(d, departMin, true, startNow = route != null && !previewing)
    }

    // ---- Your trip: changing the stops without touching the route until it's applied (mronion212, #855) ----
    private fun tripNow(): TripDraft? = dest?.let { TripDraft(startFrom, via, it) }
    /** The trip as it's shown in the list. */
    val trip: TripDraft? get() = draft ?: tripNow()

    fun editTrip(d: TripDraft) {
        beforeBest = null; draftNote = ""
        draft = d.takeIf { it != tripNow() }
        sketchTrip()
    }

    fun undoTrip() { sketchJob?.cancel(); draft = null; draftNote = ""; sketch = null; sketching = 0; beforeBest = null }

    /** A stop reached while the list is open comes off it too. */
    fun tripMoved(was: List<Place>) { val d = draft ?: return; val n = d.passed(was, via); if (n != d) editTrip(n) }

    /** The changes become the route: only now is anything driven differently. */
    fun applyTrip() {
        val d = draft ?: return
        val going = driving()
        val was = tripNow()
        stopsEditor = false
        if (!going) {
            holdMode()
            if (d.start != was?.start) {
                if (d.start == null) clearStartFrom() else {
                    if (startFrom == null) realFix = fix
                    startFrom = d.start
                    onPosition(Fix(d.start.pos, fix?.heading ?: 0.0, 0.0, 0.0), true)
                }
            }
        }
        if (d.dest !== was?.dest) stopTrackDrive()
        via = d.stops
        startRoute(d.dest, departMin, keepVia = true, startNow = going)
    }

    /**
     * Works the changed trip out a moment after the last change. On the device where the roads are here; with your own TomTom key it's one
     * request for each change, and no more than [SKETCH_MOST] while the list is open.
     */
    private fun sketchTrip() {
        sketchJob?.cancel(); sketch = null
        val d = draft ?: run { sketching = 0; return }
        val r0 = route; val p0 = curProgress
        sketching = 1
        sketchJob = scope.launch {
            delay(700)
            val s = withContext(Dispatchers.IO) { try { sketchOf(d, r0, p0) } catch (e: Exception) { null } }
            if (draft !== d) return@launch
            sketching = 0
            val before = beforeBest; beforeBest = null
            // (the best order went by the roads alone: with the traffic there is, the order you had may be as quick after all)
            if (before != null && s?.saved != null && s.saved < 30.0) { editTrip(before); draftNote = L.t("This is already the best order found"); return@launch }
            sketch = s
        }
    }

    private fun sketchOf(d: TripDraft, now: Route?, progress: Double): TripSketch? {
        val from = d.start?.pos ?: (if (startFrom != null) realFix else fix)?.pos ?: return null
        val stops = d.stops.map { it.pos }; val to = d.dest.pos
        val all = listOf(from) + stops + to
        val r = (if (roadsFor(all)) { if (!sketchRoads(all, d)) return null; withUsualTimes(OfflineRouter.pieceRoutes(ctx, from, to, stops, -1.0), to) }
            else if (hasOnline && online()) { if (++sketches > SKETCH_MOST) return null; netRoutes(from, to, false, 0L, stops) }
            else if (OfflineRouter.installed(ctx) && OfflineRouter.areaFor(ctx, *all.toTypedArray()) != null) offlineRoutes(from, to, stops)
            else return null).firstOrNull() ?: return null
        if (r.pts.size < 2 || Geo.dist(r.pts.last(), to) > 1000.0) return null
        if (HereTraffic.on(prefs) && HereTraffic.fresh) r.live = HereTraffic.put(r).live
        val secs = remainFrom(r, 0.0)
        val t0 = maxOf(System.currentTimeMillis(), departAtMs)
        val offs = offsAlong(r, d.stops, 0.0, null)
        val etas = d.stops.mapIndexed { i, p -> val s = (secs - remainFrom(r, offs[i])).coerceAtLeast(0.0); StopEta(p, Clock.hm(t0 + (s * 1000).toLong()), offs[i], s) }
        // (only two answers of the same kind can be compared, for a trip between the same two places)
        val same = now != null && now.from == r.from && now.mine.isBlank() && trackVia.isEmpty() && d.start == startFrom && d.dest == dest
        return TripSketch(etas, secs, r.len, Clock.hm(t0 + (secs * 1000).toLong()), if (same) remainFrom(now!!, if (previewing) 0.0 else progress) - secs else null)
    }

    /** The roads a changed trip needs, quietly: never a big download on mobile data just to show some times. */
    private fun sketchRoads(all: List<LL>, d: TripDraft): Boolean {
        val need = RoadPieces.need(ctx, all, net = online()) ?: return false
        if (need.missing.isEmpty()) return true
        if (!online() || need.bytes > RoadPieces.ASK_OVER && !RoadPieces.unmetered(ctx)) return false
        RoadPieces.fetch(ctx, need, { draft === d || trip == d })
        return true
    }

    /** Best order: the stops in the order with the least driving, the start and the destination staying as they are. */
    fun bestOrder() {
        val d = trip ?: return
        if (d.stops.size < 2 || sketching == 2) return
        sketchJob?.cancel(); draftNote = ""; sketching = 2
        val from = d.start?.pos ?: (if (startFrom != null) realFix else fix)?.pos ?: run { sketching = 0; return }
        val all = listOf(from) + d.stops.map { it.pos } + d.dest.pos
        sketchJob = scope.launch {
            val t = withContext(Dispatchers.IO) { try {
                if (OfflineRouter.areaFor(ctx, *all.toTypedArray()) == null && RoadPieces.offered(all) && !sketchRoads(all, d)) null else OfflineRouter.times(ctx, all)
            } catch (e: Exception) { null } }
            if (trip != d) return@launch
            sketching = 0
            val now = t?.let { m -> (1 until m.size).sumOf { m[it - 1][it] } }
            val order = t?.let { StopOrder.best(it) }
            if (order != null) { val asDriven = draft == null; editTrip(d.ordered(order)); if (asDriven) beforeBest = d }
            else {
                if (draft != null && sketch == null) sketchTrip()
                draftNote = if (now == null || !now.isFinite()) L.t("Best order needs the roads for this area on your device") else L.t("This is already the best order found")
            }
        }
    }

    /** Replaces the stops on the way (in order) and works the route out again. */
    fun setStops(stops: List<Place>) {
        val d = dest ?: return
        via = stops
        startRoute(d, departMin, true, startNow = route != null && !previewing)
    }

    /** Which clean air / low emission zones the chosen route goes into, for the route options. */
    /** The route being chosen keeps off motorways because of the setting, on a trip long enough for that to matter: the route screen says so. */
    val avoidingMotorways: Boolean get() = (prefs.b(PreferenceKeys.AVOID_MOTORWAY, false) || prefs.b(PreferenceKeys.AVOID_MOTORWAY_SHORT, false)) &&
        Vehicle.avoidMotorways && (route?.len ?: 0.0) >= 5000.0

    /** "Use motorways" on that note: the setting goes to Never, and the route is worked out again. */
    fun useMotorways() {
        prefs.put(PreferenceKeys.AVOID_MOTORWAY, false); prefs.put(PreferenceKeys.AVOID_MOTORWAY_SHORT, false)
        dest?.let { startRoute(it, departMin, true) }
    }

    private fun updateRouteZones() {
        val r = route ?: run { routeZones = emptyList(); return }
        scope.launch {
            val names = withContext(Dispatchers.Default) { try { Zones.entries(r, Zones.all(ctx)).map { it.first.name }.distinct() } catch (e: Exception) { emptyList() } }
            if (route === r) routeZones = names
        }
    }

    // ---- feedback ----
    /** Everything useful for a bug report, with your own words first: the app and unit, the main settings, the areas and the last crash. */
    fun feedbackReport(note: String): String = scrubKeys(feedbackReport0(note))

    /**
     * Takes any key or token out of text that's going to be shared (a feedback report goes on a public GitHub page): the TomTom
     * key wherever it appears, and anything given as key=, access_token=, token= or apiKey= in a web
     * address (zedje85's report showed his whole TomTom key, in the address of a map that failed to load).
     */
    private fun scrubKeys(text: String): String {
        var t = text
        apiKey.let { k -> if (k.length >= 8) t = t.replace(k, "•••") }
        return t.replace(Regex("(?i)\\b(key|access_token|token|apikey|api_key|subscription-key)=[^&\\s'\")]+"), "$1=•••")
    }

    private fun feedbackReport0(note: String): String {
        val dm = ctx.resources.displayMetrics
        val crash = try { java.io.File(ctx.filesDir, "lastcrash.txt").takeIf { it.exists() }?.readText()?.take(2500) } catch (e: Exception) { null }
        return buildString {
            if (note.isNotBlank()) { appendLine(note.trim()); appendLine() }
            appendLine("---")
            appendLine("Horizon Nav ${BuildConfig.VERSION_NAME} (${BuildConfig.FLAVOR})")
            appendLine("Unit: ${android.os.Build.MANUFACTURER} ${android.os.Build.MODEL}, Android ${android.os.Build.VERSION.RELEASE} (API ${android.os.Build.VERSION.SDK_INT}), screen ${dm.widthPixels}x${dm.heightPixels}")
            appendLine("Country: ${detectedCountry.ifBlank { "unknown" }} · map: ${prefs.mapSource()} · API key: ${if (hasKey) "yes" else "no"} · routes from: ${provider.ifBlank { "offline" }} · online: ${if (online()) "yes" else "no"}")
            appendLine("Offline area: ${installedPackId() ?: "none"}")
            // (the route on screen: who really planned it, as a refused key or a slow answer falls back to the downloaded area, and the traffic it has)
            route?.let { r -> appendLine("This route: from ${r.from.ifBlank { "the device's own roads (no live traffic)" }} · ${Math.round(r.time / 60)} min, traffic ${Math.round(r.delay)} s, ${r.delays.size} slow stretches, ${r.sev.count { it > 0 }} of ${r.sev.size} pieces coloured · traffic on the map: ${if (prefs.b(PreferenceKeys.TRAFFIC, true)) "on" else "off"}") }
            if (OfflineRouter.lastError.isNotEmpty()) appendLine("Offline route failed: ${OfflineRouter.lastError}")
            appendLine(SharedReportSync.status() + " · showing: ${if (sharedShowOn()) "yes" else "no"} · sharing: ${prefs.s(PreferenceKeys.SHARED_SEND, "not asked")}")
            TomTomRest.lastIncidentError?.let { appendLine("Traffic incidents turned down by TomTom: $it") }
            appendLine("Map view: " + (if (map.isSatellite) "satellite" else "standard") + " · map on screen: " + (if (map.styleShown) map.shownMap else "not yet (${map.shownMap})") +
                (if (lastMapError.isNotBlank()) " · last map error: $lastMapError" else "") + (if (MapNet.spared > 0) " · map pieces from the device: ${MapNet.spared}" else "") + (if (map.lastTileError.isNotBlank()) " · last missing piece: ${map.lastTileError}" else ""))
            appendLine("Arrow: " + map.arrowNote)
            appendLine("Frame rate: ${prefs.s(PreferenceKeys.MAP_FPS, "auto")} · map sharpness: ${prefs.mapSharpness()}% · map detail: ${prefs.mapDetail()} · steering wheel: ${if (mirrored) "left (traffic on the right)" else "right (traffic on the left)"}")
            if (perfLine.isNotBlank()) appendLine("Performance: $perfLine")
            // (Android runs a debuggable build far slower, so its speeds say little about the real app's)
            if (ctx.applicationInfo.flags and android.content.pm.ApplicationInfo.FLAG_DEBUGGABLE != 0) appendLine("Debug build: runs much slower than a normal one")
            appendLine(PerfStats.report())
            try { appendLine(com.headunit.launcher.ui.NightWatch.line() + " · theme " + prefs.s(PreferenceKeys.THEME, "auto")) } catch (e: Exception) { }
            if (heatLevel >= 0) appendLine("Heat: ${listOf("cool", "light", "moderate", "severe", "critical", "emergency", "shutdown").getOrElse(heatLevel) { "$heatLevel" }}" + " · cool running: " + prefs.s(PreferenceKeys.CAR_COOL, "off") + (if (coolOn) " (on now)" else ""))
            try { append(SessionWatch.report(ctx)) } catch (e: Exception) { }
            if (laneDiag.isNotBlank()) appendLine(laneDiag)
            if (laneNote.isNotBlank()) appendLine(laneNote)
            if (rbNote.isNotBlank()) appendLine(rbNote)
            if (prefs.mapSource() == "tomtom" && map.tomTomLayers.isNotBlank()) appendLine(map.tomTomLayers)
            if (MapLibreEngine.lastStatus.isNotBlank()) appendLine("MapLibre: ${MapLibreEngine.lastStatus}")
            if (LaneLines.note.isNotBlank()) appendLine(LaneLines.note + (if (LaneLines.drawn >= 0) "; ${LaneLines.drawn} drawn in view" else ""))
            if (HorizonTraffic.on(prefs)) appendLine(HorizonTraffic.report())
            if (HereTraffic.offered) { appendLine(HereTraffic.report()); appendLine(HereSearch.report()) }
            appendLine("3D scenery: ${map.sceneryInfo()}")
            // (the report is made on the phone: the car screen's own figures, from the last time Android Auto was on)
            if (CarDiag.screen.isNotBlank() || CarDiag.shift.isNotBlank()) appendLine("Android Auto screen: ${CarDiag.screen}${if (CarDiag.stable.isNotBlank()) ", stable " + CarDiag.stable else ""} · ${CarDiag.shift}")
            if (CarDiag.cluster.isNotBlank()) appendLine("Driver's display: ${CarDiag.cluster}")
            if (CarDiag.gps.isNotBlank()) appendLine("Android Auto position: ${CarDiag.gps}")
            if (mapCheckNote.isNotBlank()) appendLine(mapCheckNote)
            // what Android Auto checks before listing the app (Play as installer, the system installer as initiating)
            appendLine("Install record: ${Updater.installRecord(ctx)}")
            if (gpsDoubts > 0) appendLine("GPS positions that couldn't be true (jammed or false GPS): $gpsDoubts time${if (gpsDoubts == 1) "" else "s"}" + if (gpsDoubted) ", now" else "")
            if (lastPlanTiming.isNotBlank()) appendLine("Last route planned in: $lastPlanTiming")
            try { (if (isCar) this@NavEngine else com.headunit.launcher.car.ClusterLink.engine)?.carScreenLine()?.takeIf { it.isNotBlank() }?.let { appendLine("Car screen: $it") } } catch (e: Throwable) { }
            if (limitInfo.isNotBlank()) appendLine("Speed limit last shown: $limitInfo")
            LimitCount.text(ctx).takeIf { it.isNotBlank() }?.let { appendLine("Roads driven with no speed limit in the ${if (hasKey) "maps" else "free maps"}: $it") }
            try { RouteEnds.text(ctx).takeIf { it.isNotBlank() }?.let { appendLine(); appendLine("Last routes ended:"); append(it) } } catch (e: Throwable) { }
            try { com.headunit.launcher.car.CarCardLog.text(ctx).takeIf { it.isNotBlank() }?.let { appendLine(); appendLine("Car search card closed:"); append(it) } } catch (e: Throwable) { }
            try { com.headunit.launcher.car.CarLinkLog.text(ctx).takeIf { it.isNotBlank() }?.let { appendLine(); appendLine("Android Auto connection:"); append(it) } } catch (e: Throwable) { }
            try { GuideLog.text(ctx).takeIf { it.isNotBlank() }?.let { appendLine(); appendLine("Guidance on the route:"); append(it) } } catch (e: Throwable) { }
            try { SoundLog.text(ctx).takeIf { it.isNotBlank() }?.let { appendLine(); appendLine("Music lowered and given back:"); append(it) } } catch (e: Throwable) { }
            try { NetHealth.text(ctx).takeIf { it.isNotBlank() }?.let { appendLine(); appendLine("Connection problems:"); append(it) } } catch (e: Throwable) { }
            try { BgLog.text().takeIf { it.isNotBlank() }?.let { appendLine(); appendLine("In the background today:"); append(it) } } catch (e: Throwable) { }
            try { SessionWatch.exitHistory(ctx).takeIf { it.isNotBlank() }?.let { appendLine(); appendLine("How the app last ended (Android's record):"); append(it) } } catch (e: Throwable) { }
            if (crash != null) { appendLine(); appendLine("Last crash:"); appendLine(crash) }
            val freeze = try { FreezeWatch.file(ctx).takeIf { it.exists() }?.readText()?.take(2500) } catch (e: Exception) { null }
            if (freeze != null) { appendLine(); appendLine("Last freeze:"); appendLine(freeze) }
        }
    }

    // ---- parking near the destination ----
    /** A few car parks close to where you're going, offered about a mile before you arrive. */
    var parkingNear by mutableStateOf<List<Nearby>>(emptyList())
    private var parkingFor: Route? = null
    // (a look that found nothing, because the map service didn't answer, is tried again, up to 3 times about 40 seconds apart: it used to
    // be tried once per route, so one failed look meant no car parks for the rest of the trip, Dotancom #324)
    private var parkingTries = 0
    private var parkingTriesRoute: Route? = null
    private var parkingTryAt = 0L

    private fun checkParking(r: Route, rem: Double) {
        if (parkingFor === r || rem > 1700.0 || rem < 150.0 || r.len < 3000.0 || previewing || !prefs.b(PreferenceKeys.PARKPROMPT, true)) return
        if (parkingTriesRoute !== r) { parkingTriesRoute = r; parkingTries = 0 }
        if (System.currentTimeMillis() - parkingTryAt < 40_000L) return
        val d = dest ?: return
        parkingFor = r
        parkingTries++; parkingTryAt = System.currentTimeMillis()
        // going to a car park already: nothing to offer
        val nm = d.name.lowercase()
        if (nm.contains("parking") || nm.contains("car park") || nm.contains("multi-storey") || nm.contains("multistorey")) return
        scope.launch {
            val list = withContext(Dispatchers.IO) {
                // OpenStreetMap first: it has the prices, opening hours and spaces where they're mapped; TomTom or Mapbox if it finds none
                val osm = try { NearFiles.around(ctx, "parking", d.pos, 700) ?: if (online()) Overpass.nearby("parking", d.pos, 700) else emptyList() } catch (e: Exception) { emptyList() }
                // (car parks with no name in OpenStreetMap showed as just "Car park", three times over, Dotancom #490: when some have no
                // name, TomTom's or Mapbox's list is asked too and its named ones are used first)
                val bare = L.t("Car park")
                fun unnamed(n: Nearby) = n.place.name.isBlank() || n.place.name == "Car park" || n.place.name == bare
                val net = if (hasOnline && (osm.isEmpty() || osm.any { unnamed(it) })) try { if (online()) netPoiNearby("parking", d.pos, 700) else null } catch (e: Exception) { null } else null
                val all = (osm + (net ?: emptyList())).map { it.copy(dist = Geo.dist(d.pos, it.place.pos)) }.filter { it.dist < 800.0 }.sortedBy { it.dist }
                val out = ArrayList<Nearby>()
                // (one car park mapped by both: the named one, not both)
                for (n in all.filter { !unnamed(it) } + all.filter { unnamed(it) }) if (out.none { o -> Geo.dist(o.place.pos, n.place.pos) < 40.0 }) out += n
                out.sortedWith(compareBy<Nearby>({ unnamed(it) }, { it.dist })).take(3)
            }
            if (route === r && dest === d) {
                parkingNear = list
                // nothing found: let the next check have another go (after the pause above), a few times at most
                if (list.isEmpty() && parkingTries < 3 && parkingFor === r) parkingFor = null
            }
        }
    }

    /** Drives to a car park from the list instead (you walk the last bit). */
    fun parkAt(n: Nearby, startNow: Boolean = true) {
        val d = dest
        parkingNear = emptyList()
        keepLastNext = true
        val park = Place(n.place.name, if (d != null) L.t("Parking near {0}", d.name) else L.t("Car park"), n.place.pos)
        startRoute(park, startNow = startNow)
        parkingFor = route
        // once you've parked there, the arrival card offers the walk on to where you were really going
        walkOn = d; walkOnPark = park.pos
    }

    /** Where you were really going when you chose a car park on the way (null: no walk to offer), and that car park's spot. */
    var walkOn by mutableStateOf<Place?>(null)
    var walkOnPark: LL? = null

    // ---- walk mode: on foot from a car park to where you were going, or back to your car (phone only) ----

    /** The walk you're on: where to ([car]: back to your car), and its route, with how far along the line each point is (m). */
    class Walk(val name: String, val to: LL, val car: Boolean, val route: WalkRoute, val bike: Boolean = false) {
        val cum: DoubleArray = DoubleArray(route.pts.size).also { c -> for (i in 1 until route.pts.size) c[i] = c[i - 1] + Geo.dist(route.pts[i - 1], route.pts[i]) }
        val len: Double get() = if (cum.isEmpty()) 0.0 else cum[cum.size - 1]
    }
    /** What the walking screen shows: the next turn (which way, the service's own words for it, how far) and how far is left (m). */
    class WalkNow(val turn: String, val text: String, val toTurn: Double, val left: Double,
        /** The turn after that one and how far past it (blank turn: none, the next is the end), and the seconds left at your own pace. */
        val thenTurn: String = "", val thenDist: Double = 0.0, val secs: Double = 0.0)
    /** Reached on foot (or by bike): where, whether it was your car, and the minutes it took. */
    class WalkDone(val name: String, val car: Boolean, val mins: Int, val bike: Boolean = false)

    var walk by mutableStateOf<Walk?>(null)
        private set
    var walkNow by mutableStateOf<WalkNow?>(null)
        private set
    var walkDone by mutableStateOf<WalkDone?>(null)
    private var walkIdx = 0
    private var walkOffSince = 0L
    private var walkPlanAt = 0L
    private var walkStartMs = 0L
    private var walkZoom = 0.0
    /** The zoom a walk starts with (your usual one and the walk's closer step); Re-centre goes back to it, not to your usual zoom. */
    private fun walkBaseZoom(): Double = (try { savedFreeZoom() } catch (e: Exception) { 0.0 }) + walkZoom
    /** Zoomed in or out with the buttons since the view was last at its normal zoom (on a walk, its own walk zoom is the normal one). */
    /** "Keep my zoom while driving" (#623): on a car route, re-centring puts the car back in the middle but leaves the zoom alone. */
    private fun keepsZoom(): Boolean = route != null && walk == null && prefs.b(PreferenceKeys.KEEP_ZOOM, false)
    /** The map's zoom when you first moved it by hand, so a pinch can be turned into a zoom that stays (see [recenter]). */
    private var keepBaseZoom: Double? = null
    fun zoomedAway(): Boolean = !keepsZoom() && abs(zoomOffset - (if (walk != null) walkBaseZoom() else 0.0)) > 0.01
    private val WALK_TURNS = setOf("left", "right", "slight left", "slight right", "sharp left", "sharp right", "uturn")
    /** How far you have walked on this walk (m), for your own pace; [walkLastProg] is where on the current line you were last. */
    private var walkDist = 0.0
    private var walkLastProg = -1.0
    /** The height of the walk's bottom card in pixels (the card sets it, so the Re-centre button can sit above it). */
    var walkBarPx by mutableIntStateOf(0)

    /**
     * Walks to [pos] in the app: a walking route from Mapbox or TomTom, shown as a line with the next turn and the distance left, ending
     * by itself when you get there. With no key for a walking route, or no GPS yet, or if none can be found, walking directions open in
     * another maps app instead (never Horizon Nav itself, which would start a drive).
     */
    /**
     * A walking route is being looked for (the Walk button was tapped): the route choice holds its Start countdown meanwhile and
     * says so. [fromChoice]: asked from the route choice, which stays as it is if no walking route is found.
     */
    var walkFinding by mutableStateOf(false)
        private set

    fun walkTo(pos: LL, name: String, car: Boolean = false, fromChoice: Boolean = false, bike: Boolean = false) {
        if (walkFinding) return
        val here = fix?.pos
        // (no position yet: walking directions open in another maps app. With no key the walk comes from OpenStreetMap's free service)
        if (here == null) { if (bike) toast(L.t("No cycling route found"), 3500) else walkElsewhere(pos, name); return }
        if (Geo.dist(here, pos) < 25.0) { walkDone = WalkDone(name, car, 0, bike); return }
        walkPlan(here, pos, name, car, bike, first = true, fromChoice = fromChoice)
    }

    /** The easy pace a walk (4.7 km/h) or a ride (15 km/h) is timed at until your own pace is known, in m/s. */
    fun modeSpeed(bike: Boolean): Double = if (bike) 4.2 else 1.3

    /** About how long walking (or cycling) to [to] takes, for the Walk and Cycle buttons before a route is planned: the straight line and a third more for corners, at an easy pace. Null with no position, or when it is too far (over 15 km on foot, 50 km by bike). */
    fun walkEstimateSecs(to: LL, bike: Boolean = false): Double? {
        val here = fix?.pos ?: return null
        val d = Geo.dist(here, to)
        return if (d > (if (bike) 50_000.0 else 15_000.0)) null else d * 1.3 / (if (bike) 4.0 else 1.35)
    }

    /** A walking (or cycling) route: the downloaded area (Plus, or with no key), then TomTom, then OpenStreetMap's free service. Null if none of them finds one. (Not on the main thread.) */
    private fun findWalkRoute(from: LL, to: LL, bike: Boolean): WalkRoute? {
        val tt = hasKey; val key = apiKey
        var out: WalkRoute? = null
        // the downloaded area first on Plus (no paid call) and when there is no key (instead of OpenStreetMap's shared demo server)
        if (Plus.offered || !tt) out = try { OfflineRouter.walk(ctx, from, to, bike) } catch (e: Throwable) { null }
        if (out == null && tt) out = try { WalkRoutes.tomtom(key, from, to, bike) } catch (e: Exception) { null }
        // (an address from HERE isn't sent to other services, see HereSearch)
        if (out == null && !HereSearch.gave(to)) out = try { WalkRoutes.osm(from, to, bike) } catch (e: Exception) { null }
        return out?.takeIf { it.pts.size >= 2 }
    }

    private fun walkElsewhere(pos: LL, name: String) {
        if (HereSearch.gave(pos)) { toast(L.t("No walking route found"), 3500); return }
        if (!WalkHandoff.open(ctx, pos, name)) toast(L.t("No walking maps app on this phone"), 3500)
    }

    private fun walkPlan(from: LL, to: LL, name: String, car: Boolean, bike: Boolean, first: Boolean, fromChoice: Boolean = false) {
        walkPlanAt = android.os.SystemClock.elapsedRealtime()
        if (first) { walkFinding = true; toast(L.t(if (bike) "Finding a cycling route…" else "Finding a walking route…"), 2500) }
        scope.launch {
            val r = try { withContext(Dispatchers.IO) { findWalkRoute(from, to, bike) } } finally { if (first) walkFinding = false }
            if (r == null) {
                // (from the route choice: it stays up, so the drive can still be started; otherwise another maps app is offered for a
                // walk. A ride has nowhere else to go, so it just says so)
                if (first) { if (bike) toast(L.t("No cycling route found"), 3500) else if (fromChoice) toast(L.t("No walking route found"), 3500) else walkElsewhere(to, name) }
                return@launch
            }
            // (a new route asked for on the way: only if the walk is still on)
            if (!first && walk == null) return@launch
            walkBegin(r, to, name, car, bike, first)
        }
    }

    /** The walk (or ride) on [r] begins, or carries on along a new route ([first] false: one found after leaving the line). */
    private fun walkBegin(r: WalkRoute, to: LL, name: String, car: Boolean, bike: Boolean, first: Boolean) {
        if (first) {
            if (route != null) endRoute()
            walkStartMs = System.currentTimeMillis(); walkDone = null; walkDist = 0.0; walkLastProg = -1.0
            // (a ride covers more ground, so it is not zoomed in as closely as a walk)
            if (walkZoom == 0.0) { walkZoom = if (bike) 1.0 else 1.5; zoomOffset = (try { savedFreeZoom() } catch (e: Exception) { 0.0 }) + walkZoom }
        }
        walk = Walk(name, to, car, r, bike); walkIdx = 0; walkOffSince = 0L
        // (a new route measures its turns afresh, so each is said again when it comes)
        walkSaid.clear()
        map.setTrack(r.pts, walk = true, bike = bike)
        syncCompass()
        walkLastProg = -1.0
        following = true
        fix?.pos?.let { walkTick(it) }
    }

    /** The turns already said on this walk or ride (by where they are along the route, m; -1: "you will arrive"). */
    private val walkSaid = HashSet<Int>()

    /** What the voice says for a turn on a walk or ride ("turn left", "bear right"...). */
    private fun walkPhrase(turn: String): String = L.t(when (turn) {
        "left" -> "turn left"; "right" -> "turn right"; "sharp left" -> "turn sharp left"; "sharp right" -> "turn sharp right"
        "slight left" -> "bear left"; "slight right" -> "bear right"; "uturn" -> "make a U-turn"; else -> "continue straight"
    })

    /** Spoken directions on a walk or ride: on unless switched off in Settings › Sound & voice (and only in the voice sound mode). */
    private fun walkVoiceOn(): Boolean = prefs.b(PreferenceKeys.WALK_VOICE, true)

    // ---- Drive, Walk or Cycle on the route choice (phone only) ----

    /** How this trip is chosen to be made on the route choice: "drive", "walk" or "cycle". */
    var tripMode by mutableStateOf("drive")
        private set
    /** The walking or cycling route shown on the route choice (null: driving, or still being found). */
    var modeRoute by mutableStateOf<WalkRoute?>(null)
        private set
    /** A walking or cycling route is being found for the route choice. */
    var modeFinding by mutableStateOf(false)
        private set
    /** Counts each choice, so an answer that comes back after another choice was made is left alone. */
    private var modeGen = 0

    /**
     * Drive, Walk or Cycle tapped on the route choice. Walking or cycling: its route is found and shown on its own in blue
     * in place of the driving routes, and nothing starts until Start is tapped. If none is found it goes back to driving.
     */
    fun pickMode(m: String) {
        if (isCar || !previewing || m == tripMode) return
        val d = dest ?: return
        val gen = ++modeGen
        map.stopFly()
        tripMode = m; modeRoute = null
        if (m == "drive") { modeFinding = false; showDriveAgain(); return }
        hideDriveLines()
        map.setTrack(emptyList())
        val here = fix?.pos
        val bike = m == "cycle"
        if (here == null) { toast(L.t(if (bike) "No cycling route found" else "No walking route found"), 3500); tripMode = "drive"; showDriveAgain(); return }
        modeFinding = true
        scope.launch {
            val r = try { withContext(Dispatchers.IO) { findWalkRoute(here, d.pos, bike) } } finally { if (gen == modeGen) modeFinding = false }
            // (another choice made meanwhile, or the route choice closed: this answer is no longer wanted)
            if (gen != modeGen || !previewing || tripMode != m || dest?.let { Geo.dist(it.pos, d.pos) < 1.0 } != true) return@launch
            if (r == null) {
                toast(L.t(if (bike) "No cycling route found" else "No walking route found"), 3500)
                tripMode = "drive"; showDriveAgain()
                return@launch
            }
            modeRoute = r
            map.setTrack(r.pts, walk = true, bike = bike)
            fitMap(r.pts.filterIndexed { n, _ -> n % 4 == 0 } + r.pts.last())
        }
    }

    /** Start walking or Start cycling: the route choice closes and the walk (or ride) begins on the route already found. */
    fun startMode() {
        val r = modeRoute ?: return
        val d = dest ?: return
        val bike = tripMode == "cycle"
        val name = d.name; val to = d.pos
        endRoute()
        walkBegin(r, to, name, false, bike, first = true)
    }

    /** Back to driving on the route choice (or it closing): the walking or cycling line goes and the driving routes come back. */
    private fun resetTripMode() {
        if (tripMode == "drive" && modeRoute == null && !modeFinding) return
        modeGen++
        tripMode = "drive"; modeRoute = null; modeFinding = false
        map.setTrack(shownTrack?.pts ?: emptyList())
    }

    private fun showDriveAgain() {
        map.setTrack(shownTrack?.pts ?: emptyList())
        drawRoutes()
        refitPreview()
    }

    /** The driving routes taken off the map while a walk or ride is chosen (their traffic, tunnels and bends too). */
    /** The names of the streets the route follows (from its turns), so the map can leave them off: they sat on top of the route line. */
    private fun routeNamesOf(r: Route): Set<String> =
        r.steps.asSequence().map { it.street.trim() }.filter { it.isNotEmpty() }.take(300).toSet()

    private fun hideDriveLines() {
        jamSig = 0; map.showJams(emptyList())
        map.setRoute(emptyList(), emptyList())
        map.setRouteNames(emptySet())
        map.setTunnels(emptyList()); map.setClosed(emptyList())
        sharpFor = null; sharpBends = emptyList(); map.setBends(emptyList())
    }

    /** Stops the walk (the End button, a new destination, or getting there). */
    fun endWalk() {
        if (walk == null && walkZoom == 0.0) return
        walk = null; walkNow = null
        syncCompass()
        // (back to your usual zoom with no route, as when a route ends)
        if (walkZoom != 0.0) zoomOffset = try { savedFreeZoom() } catch (e: Exception) { 0.0 }
        walkZoom = 0.0
        map.setTrack(shownTrack?.pts ?: emptyList())
    }

    /** Each new position while walking: how far along the line you are, the next turn, getting there, and a new route if you leave it. */
    private fun walkTick(p: LL) {
        val w = walk ?: return
        val pts = w.route.pts
        if (pts.size < 2) return
        val kx = cos(Math.toRadians(p.lat)) * 111320.0; val ky = 110540.0
        var best = Double.MAX_VALUE; var bi = walkIdx; var bt = 0.0
        // (round where you were last: a walk back the same way never jumps to the far side of the line. Only the next 150 m of
        // the line (400 m on a bike) are looked at: a walk back to the car often loops round and ends close to where it starts,
        // and matching its last stretch said you'd arrived a minute after setting off; Penfold64, #683. Leaving the line for
        // a short cut gets a new route, below)
        val reach = w.cum[walkIdx.coerceIn(0, w.cum.size - 1)] + if (w.bike) 400.0 else 150.0
        for (i in maxOf(0, walkIdx - 3)..minOf(pts.size - 2, walkIdx + 60)) {
            if (i > walkIdx && w.cum[i] > reach) break
            val a = pts[i]; val b = pts[i + 1]
            val dx = (b.lon - a.lon) * kx; val dy = (b.lat - a.lat) * ky
            val px = (p.lon - a.lon) * kx; val py = (p.lat - a.lat) * ky
            val l2 = dx * dx + dy * dy
            val t = if (l2 > 0.01) ((px * dx + py * dy) / l2).coerceIn(0.0, 1.0) else 0.0
            val d = hypot(px - dx * t, py - dy * t)
            if (d < best) { best = d; bi = i; bt = t }
        }
        walkIdx = bi
        val prog = w.cum[bi] + (w.cum[bi + 1] - w.cum[bi]) * bt
        val left = (w.len - prog).coerceAtLeast(0.0)
        // (the end of the line counts only when you are really near it too, not just matched to it)
        if (Geo.dist(p, w.to) < 25.0 || (left < 12.0 && Geo.dist(p, pts[pts.size - 1]) < 30.0)) {
            val mins = ((System.currentTimeMillis() - walkStartMs) / 60_000L).toInt().coerceAtLeast(1)
            val done = WalkDone(w.name, w.car, mins, w.bike)
            endWalk()
            walkDone = done
            chime(android.media.ToneGenerator.TONE_PROP_PROMPT)
            if (walkVoiceOn()) turnSay(L.voiced { L.t("You have arrived") })
            return
        }
        // off the line for 8 seconds: a new walking route from here (at most every 30 seconds)
        val now = android.os.SystemClock.elapsedRealtime()
        if (best > 45.0) {
            if (walkOffSince == 0L) walkOffSince = now
            else if (now - walkOffSince > 8_000L && now - walkPlanAt > 30_000L) walkPlan(p, w.to, w.name, w.car, w.bike, first = false)
        } else walkOffSince = 0L
        // your own pace once you have walked a little (at least 2 minutes and 120 m), kept between a slow stroll and a brisk walk;
        // before that an easy 4.7 km/h (on a bike: 15 km/h, then your own pace between 7 and 32 km/h)
        if (walkLastProg >= 0.0 && prog > walkLastProg && prog - walkLastProg < 60.0) walkDist += prog - walkLastProg
        walkLastProg = prog
        val walkedSecs = (System.currentTimeMillis() - walkStartMs) / 1000.0
        val pace = if (walkedSecs >= 120.0 && walkDist >= 120.0) (walkDist / walkedSecs).coerceIn(if (w.bike) 2.0 else 0.7, if (w.bike) 9.0 else 2.2) else modeSpeed(w.bike)
        val steps = w.route.steps.filter { it.off > prog + 2.0 && it.turn != "depart" }
        val next = steps.firstOrNull()
        // the turn after it, when it comes soon after (within 150 m, or 300 m on a bike), so the card can say "then ..."
        // (only a real left, right, slight, sharp or U-turn: "straight" and "continue" steps would say "Then ↑")
        val after = steps.drop(1).firstOrNull { it.turn in WALK_TURNS }?.takeIf { next != null && it.off - next.off < (if (w.bike) 300.0 else 150.0) }
        // spoken: each turn once as you come up to it (about 25 m ahead on foot, 60 m on a bike), and the end
        if (walkVoiceOn()) {
            val near = if (w.bike) 60.0 else 25.0
            val to = (next?.off ?: w.len) - prog
            if (next != null && next.turn in WALK_TURNS && to <= near && walkSaid.add(Math.round(next.off).toInt()))
                turnSay(L.voiced { L.t("In {0}, {1}", Geo.spoken(to, imperial), walkPhrase(next.turn)) })
            // on a bike, a first word about 200 m ahead too: 60 m is only a few seconds at cycling speed (not when the turn is
            // already close, as just after the turn before it; kept apart from the near ones by a big number)
            else if (w.bike && next != null && next.turn in WALK_TURNS && to <= 200.0 && to > near + 50.0 && walkSaid.add(10_000_000 + Math.round(next.off).toInt()))
                turnSay(L.voiced { L.t("In {0}, {1}", Geo.spoken(to, imperial), walkPhrase(next.turn)) })
            else if ((next == null || next.turn == "arrive") && left <= near + 15.0 && walkSaid.add(-1))
                speak(L.voiced { L.t("In {0}, you will arrive", Geo.spoken(left, imperial)) })
        }
        walkNow = WalkNow(next?.turn ?: "arrive", next?.text.orEmpty(), ((next?.off ?: w.len) - prog).coerceAtLeast(0.0), left,
            after?.turn.orEmpty(), if (after != null && next != null) after.off - next.off else 0.0, left / pace)
    }

    /** The next services' card tapped: they become a stop on the way, in their place among the stops already there. */
    fun addServiceStop(s: ServiceAhead) {
        val d = dest ?: return
        if (s.pos.lat == 0.0 && s.pos.lon == 0.0) return
        if (via.any { Geo.dist(it.pos, s.pos) < 300.0 }) { toast(L.t("Already have {0}", s.name), 2500); return }
        val r = route
        val at = if (r == null) 0 else via.count { v -> (RouteExtras.project(r, v.pos, 300.0)?.first ?: Double.MAX_VALUE) < s.off }
        via = via.toMutableList().apply { add(at.coerceIn(0, size), Place(s.name, "Services", s.pos)) }
        stopMode = false
        clearNearby()
        toast(L.t("Stop added: {0}", s.name), 2500)
        startRoute(d, departMin, true, startNow = route != null && !previewing)
    }

    // ---- the list of turns (tap the turn card) ----
    var itineraryOpen by mutableStateOf(false)

    class ItinRow(val index: Int, val maneuver: String, val text: String, val tag: String, val dist: Double, val arrive: String, val off: Double, val road: String, val exit: Int,
        /** At a roundabout: how far round your way out is (0 ahead, 90 right; NaN when unknown), and the other roads at the turn. */
        val exitAngle: Float = Float.NaN, val sides: List<Double>? = null)

    /** Every turn still ahead on the route, nearest first, with how far away it is and roughly when you'll get there. */
    fun itinerary(): List<ItinRow> {
        val r = route ?: return emptyList()
        val prog = curProgress
        val left = max(1.0, r.len - prog)
        val secs = eta?.secs ?: (r.time * left / max(1.0, r.len))
        val fmt = Clock.format()
        val now = System.currentTimeMillis()
        val out = ArrayList<ItinRow>()
        val steps = RouteGuidancePolicy.guidanceSteps(r.steps, r.mine.isNotBlank() || drivingMine.isNotBlank())
        steps.forEachIndexed { i, s0 ->
            if (s0.off <= prog + 4) return@forEachIndexed
            val s = withShape(r, Geo.exitNamed(s0))
            val arriving = s.maneuver.uppercase().startsWith("ARRIVE")
            val road = s.street.ifBlank { s.sign }
            val text = if (arriving) L.t("Arrive at {0}", dest?.name ?: L.t("your destination"))
                       else Geo.maneuverText(s.maneuver, s.roundExit).replaceFirstChar { it.uppercase() } + (if (road.isNotBlank()) L.t(" onto {0}", road) else "")
            val d = s.off - prog
            out += ItinRow(i, s.maneuver, text, Geo.stepTag(s), d, fmt.format(Date(now + (secs * d / left * 1000).toLong())), s.off, if (arriving) "" else road, s.roundExit,
                com.headunit.launcher.ui.roundaboutTurn(s.rbIn, s.rbOut),
                if (s.maneuver.startsWith("ROUNDABOUT", true)) com.headunit.launcher.ui.roundaboutArms(s.rbIn, s.rbOut, s.rbExits) else s.sides)
        }
        return out
    }

    /** Shows one junction from the list on the map (the camera goes back to the car when the list closes). */
    fun previewTurn(row: ItinRow) {
        val r = route ?: return
        following = false
        val pts = (-3..3).map { k -> pointAt(r, (row.off + k * 50.0).coerceIn(0.0, r.len)).first }
        fitMap(pts)
    }

    fun closeItinerary() {
        itineraryOpen = false
        if (!following && route != null && !previewing) recenter()
    }

    /** Plans the route again without the road a turn in the list leads onto (the first 3 km of it). */
    fun avoidTurnRoad(row: ItinRow) {
        val r = route ?: return
        val next = r.steps.getOrNull(row.index + 1)?.off ?: r.len
        val p0 = row.off + 40.0
        val p1 = min(next - 40.0, p0 + 3000.0)
        if (p1 <= p0) { toast(L.t("That stretch is too short to avoid"), 2500); return }
        itineraryOpen = false
        avoidStretch(r, p0, p1)
    }

    /** Works the route out again without the road you are on now (the stretch up to the next turn). */
    fun avoidRoadAhead() {
        val r = route ?: return
        if (previewing || dest == null) return
        if (fix == null) { toast(L.t("No GPS fix yet")); return }
        val p0 = curProgress + 60.0
        val toTurn = turn?.dist ?: 1500.0
        val p1 = p0 + toTurn.coerceIn(300.0, 3000.0)
        avoidStretch(r, p0, p1)
    }

    /** Keeps the next route out of the part of [r] between [p0] and [p1] metres along it, and plans again. */
    private fun avoidStretch(r: Route, p0: Double, p1: Double) {
        val d = dest ?: return
        var minLat = 90.0; var maxLat = -90.0; var minLon = 180.0; var maxLon = -180.0
        // the ends of the stretch as well as the route's own points (a long straight road can have none in between)
        val inside = r.pts.indices.filter { r.cum[it] in p0..p1 }.map { r.pts[it] } + pointAt(r, p0).first + pointAt(r, p1).first
        for (q in inside) {
            minLat = min(minLat, q.lat); maxLat = max(maxLat, q.lat); minLon = min(minLon, q.lon); maxLon = max(maxLon, q.lon)
        }
        if (minLat > maxLat) { toast(L.t("Nothing to avoid ahead"), 2500); return }
        val pad = 0.0004
        sessionAvoid += LL(minLat - pad, minLon - pad) to LL(maxLat + pad, maxLon + pad)
        toast(L.t("Looking for a way round…"), 2500)
        startRoute(d, 0, true, startNow = true)
    }

    fun resetTrip() { tripDist = 0.0; tripMax = 0.0; tripMoving = 0.0; tripStart = System.currentTimeMillis() }

    // ---- search + routing ----
    /** True when the device has a network that claims internet access (it can still be too weak to use). */
    fun online(): Boolean {
        // offline mode: as if there were never a signal (nothing tries the network, so nothing waits on it)
        if (Net.offline) return false
        return try {
            val cm = ctx.getSystemService(Context.CONNECTIVITY_SERVICE) as android.net.ConnectivityManager
            val n = cm.activeNetwork
            if (n == null) false else cm.getNetworkCapabilities(n)?.hasCapability(android.net.NetworkCapabilities.NET_CAPABILITY_INTERNET) == true
        } catch (e: Exception) { true }
    }

    private val signal = SignalGone()
    /** No connection for a while now (a moment without one, going from Wi-Fi to mobile data, isn't worth saying). Looked at every 5 seconds. */
    private fun signalGone() = signal.now(android.os.SystemClock.elapsedRealtime()) { online() }

    /** True on Wi-Fi or another network that isn't metered (safe for the big offline download). */
    fun onWifi(): Boolean = try {
        val cm = ctx.getSystemService(Context.CONNECTIVITY_SERVICE) as android.net.ConnectivityManager
        val caps = cm.activeNetwork?.let { cm.getNetworkCapabilities(it) }
        caps != null && (caps.hasTransport(android.net.NetworkCapabilities.TRANSPORT_WIFI) || caps.hasTransport(android.net.NetworkCapabilities.TRANSPORT_ETHERNET) ||
            caps.hasCapability(android.net.NetworkCapabilities.NET_CAPABILITY_NOT_METERED))
    } catch (e: Exception) { false }

    /** How many days old the downloaded offline pack is, or null when there isn't one. */
    fun packAgeDays(): Int? {
        if (!OfflineRouter.installed(ctx)) return null
        val t = java.io.File(OfflineRouter.dir(ctx), "tiles.tar").lastModified()
        if (t <= 0L) return null
        return ((System.currentTimeMillis() - t) / 86_400_000L).toInt()
    }

    /** The offline pack is old enough to be worth updating (about 4 months), and the reminder wasn't put off in the last 30 days. */
    fun packNeedsUpdate(): Boolean {
        val age = packAgeDays() ?: return false
        if (age < 120 || packBusy) return false
        val snoozed = prefs.s(PreferenceKeys.PACKNAG, "0").toLongOrNull() ?: 0L
        return System.currentTimeMillis() - snoozed > 30L * 86_400_000L
    }

    fun snoozePackUpdate() { prefs.put(PreferenceKeys.PACKNAG, System.currentTimeMillis().toString()) }

    // ---- app updates (the shareable build only) ----
    /** A newer version of the app that's been published, shown as a card on the map until you update or say later. */
    var appUpdate by mutableStateOf<Updater.Update?>(null)
    var updateBusy by mutableStateOf(false)
    var updateStatus by mutableStateOf("")

    /** Guards the check before its coroutine is launched, preventing overlapping lifecycle/network callbacks. */
    @Volatile private var updateCheckInFlight = false

    /** When the last automatic app / map-data checks ran (opening the app, or the connection coming back). */
    private var lastAutoUpdateCheck = 0L
    private var lastUpdateWorked = true
    private var lastAutoDataCheck = 0L
    /** Automatic checks run at most this often: the head unit opens and resumes the app, and drops and regains its
     *  connection, many times a drive, and each check is network work (GitHub also limits how often it can be asked). */
    private val autoCheckGapMs = 30 * 60_000L

    /** Check when the app is opened or resumed (at most every half hour). Network work runs on IO. */
    fun onOpened() {
        if (!online()) return
        checkForUpdate()
        checkDataUpdates()
    }

    @Synchronized
    fun checkForUpdate(manual: Boolean = false) {
        if (!Updater.enabled || updateBusy || updateCheckInFlight) return
        val now = System.currentTimeMillis()
        if (!manual) {
            // "Look for updates by itself" switched off in Settings: only the Check button looks
            if (!prefs.b(PreferenceKeys.UPDCHECK, true)) return
            // (the phone or head unit looks; the car screen, the same app, doesn't look twice)
            if (isCar) return
            val up = android.os.SystemClock.elapsedRealtime()
            if (lastAutoUpdateCheck > 0L && !UpdaterPolicy.due(up - lastAutoUpdateCheck, lastUpdateWorked)) return
            lastAutoUpdateCheck = up
        }
        updateCheckInFlight = true
        if (manual) updateStatus = L.t("Checking…")
        scope.launch {
            val u = try { withContext(Dispatchers.IO) { Updater.check() }.also { lastUpdateWorked = true } } catch (e: Exception) { lastUpdateWorked = false; if (manual) updateStatus = L.t("Couldn't check: no connection") + (if (Net.offline) " (" + L.t("Offline mode") + ")" else ""); return@launch } finally { updateCheckInFlight = false }
            prefs.put(PreferenceKeys.UPDATE_LAST_CHECK, now.toString())
            if (u == null) { if (manual) updateStatus = L.t("You have the latest version"); return@launch }
            if (manual) updateStatus = L.t("Version {0} is available", u.version)
            // "later" keeps the card away for 12 hours, unless you check by hand or a newer one comes out
            val snoozed = UpdaterPolicy.putOff(prefs.s(PreferenceKeys.UPDSNOOZE, "0"), System.currentTimeMillis(), u.build)
            if (manual || !snoozed) appUpdate = u
        }
    }

    fun snoozeAppUpdate() { prefs.put(PreferenceKeys.UPDSNOOZE, UpdaterPolicy.later(System.currentTimeMillis(), appUpdate?.build ?: 0)); appUpdate = null }

    // ---- newer map data for the downloaded areas ----
    /** Downloaded areas with newer data published (a rebuilt pack, or new speed limit / camera files). */
    var dataUpdates by mutableStateOf<List<String>>(emptyList())

    /**
     * Settings › Offline maps › Update automatically (ricres77 #428): newer data is downloaded by itself, without asking, on Wi-Fi
     * (the default) or on mobile data too, and never while you're driving or on a route. Otherwise it's offered, as before.
     */
    private fun autoDataNow(): Boolean {
        val mode = prefs.s(PreferenceKeys.DATA_AUTO, "wifi")
        if (mode == "off" || route != null || (fix?.speed ?: 0.0) > 3.0) return false
        // (a phone's hotspot is Wi-Fi too, but it's mobile data that's paid for: there it's offered instead. After a download that failed,
        // it waits half a day, or a big map that stops half-way would be started again every half hour)
        if (System.currentTimeMillis() < (prefs.s(DATA_WAIT, "0").toLongOrNull() ?: 0L)) return false
        return mode == "always" || (onWifi() && RoadPieces.unmetered(ctx))
    }

    /** Room to update [id] by itself: the new roads arrive (in parts, then joined) before the old ones go. */
    private fun roomToUpdate(id: String): Boolean = try {
        val d = OfflineRouter.packDir(ctx, id)
        d.usableSpace > 2 * maxOf(java.io.File(d, "tiles.tar").length(), java.io.File(d, "map.pmtiles").length()) * 11 / 10 + 500_000_000L
    } catch (e: Exception) { false }

    fun checkDataUpdates() {
        // (the phone or head unit does this; the car screen, the same app, doesn't do it twice)
        if (packBusy || isCar) return
        val nowMs = System.currentTimeMillis()
        if (nowMs - lastAutoDataCheck < autoCheckGapMs) return
        lastAutoDataCheck = nowMs
        val auto = autoDataNow()
        val snoozed = (prefs.s(PreferenceKeys.DATASNOOZE, "0").toLongOrNull() ?: 0L) > System.currentTimeMillis()
        if (snoozed && !auto) return
        scope.launch {
            val (found, room) = withContext(Dispatchers.IO) {
                val l = OfflineRouter.installedIds(ctx).filter { PackRegions.newerOnline(PackRegions.byId(it), OfflineRouter.packDir(ctx, it)) == true }
                l to l.all { roomToUpdate(it) }
            }
            // updated by itself: the first now, the others one after another as each finishes (as Update does)
            if (found.isNotEmpty() && room && autoDataNow() && !packBusy) { autoPending = found.drop(1); dataUpdates = emptyList(); updateData(found.first()) }
            else if (!snoozed) dataUpdates = found
            // UK pump prices (with your Fuel Finder details): only what's changed since last time, so a small download. On the same
            // Wi-Fi / mobile data setting as the rest, but while driving too, as prices are what you want on the way (ricres77, #428)
            val dataMode = prefs.s(PreferenceKeys.DATA_AUTO, "wifi")
            if (FuelFinder.configured(prefs) && dataMode != "off" && (dataMode == "always" || onWifi()))
                try { withContext(Dispatchers.IO) { FuelFinder.refresh(ctx, prefs) } } catch (e: Exception) { }
            // the town and village names too, once they're a month old
            if (autoDataNow() && OfflinePlaces.installed(ctx) && OfflinePlaces.ageMs(ctx) > 30L * 86_400_000L) {
                val cc = chosenPack().country.ifBlank { detectedCountry }.ifBlank { "GB" }
                try { withContext(Dispatchers.IO) { OfflinePlaces.download(ctx, cc) } } catch (e: Exception) { }
            }
        }
    }
    /** Areas still to update by themselves after the one downloading now. */
    private var autoPending: List<String> = emptyList()
    private val DATA_WAIT = "dataautowait"

    /** Updates the first area with newer data (the others follow, one at a time, as each finishes). */
    fun updateData(id: String) {
        dataUpdates = dataUpdates - id
        downloadRegion(PackRegions.byId(id))
    }

    fun snoozeDataUpdates() { prefs.put(PreferenceKeys.DATASNOOZE, (System.currentTimeMillis() + 3 * 24 * 3600_000L).toString()); dataUpdates = emptyList() }

    /** Downloads the new version and opens Android's installer (asking first for permission to install, if it's needed). */
    fun installAppUpdate() {
        val u = appUpdate ?: return
        if (updateBusy) return
        if (!Updater.canInstall(ctx)) {
            toast(L.t("Allow Horizon Nav to install updates, then tap Update again"), 6000)
            try { Updater.openInstallSetting(ctx) } catch (e: Exception) { }
            return
        }
        updateBusy = true; updateStatus = "Starting the download…"
        // installed with AAEnabler: the update is saved to Downloads for AAEnabler to install, so it stays in Android Auto
        val forAaTool = Updater.installedViaAaTool(ctx) && android.os.Build.VERSION.SDK_INT >= 29
        scope.launch {
            try {
                withContext(Dispatchers.IO) { Updater.downloadAndInstall(ctx, u, toDownloads = forAaTool) { updateStatus = it } }
                updateStatus = if (forAaTool) "Saved to Downloads as HorizonNav-${u.version}.apk. Install it with AAEnabler to keep it in Android Auto"
                    else "Follow the installer to finish"
            } catch (e: Exception) {
                // Never bypass checksum verification by opening the APK URL after a failed download.
                // Browser fallback is reserved for devices that genuinely lack DownloadManager.
                val message = e.message.orEmpty()
                if (message.contains("No download service", ignoreCase = true)) {
                    updateStatus = "Download service unavailable; opening the download in your browser…"
                    try { Updater.openInBrowser(ctx, u) }
                    catch (_: Exception) { updateStatus = "Couldn't open the download. Please try again." }
                } else {
                    updateStatus = when {
                        message.contains("checksum", ignoreCase = true) -> "Verification failed. The downloaded file was removed; please try again."
                        message.contains("timed out", ignoreCase = true) -> "Download timed out. Please try again."
                        message.contains("cancelled", ignoreCase = true) -> "Download cancelled. Please try again."
                        message.isNotBlank() -> message.take(140)
                        else -> "Update failed. Please try again."
                    }
                }
            } finally { updateBusy = false }
        }
    }

    /** Updates the offline pack that's on the unit (or the one chosen in Settings). */
    fun updatePack() = downloadRegion(PackRegions.byId(installedPackId() ?: prefs.s(PreferenceKeys.PACK_REGION, "ew")))

    /** The area in use (the one you're in, when several are downloaded), or null when there's none. */
    fun installedPackId(): String? = OfflineRouter.activeId(ctx)

    /** Every downloaded area. */
    fun installedPacks(): List<String> = OfflineRouter.installedIds(ctx)

    /** Moves a pack from before several areas could be kept into its own area folder (once). */
    private fun migratePack() {
        if (!OfflineRouter.installedIn(OfflineRouter.legacyDir(ctx))) return
        val id = prefs.s(PreferenceKeys.PACKINSTALLED, "").ifBlank { prefs.s(PreferenceKeys.PACK_REGION, "ew").takeIf { it == "gb" } ?: "ew" }
        OfflineRouter.migrateLegacy(ctx, id)
    }

    /** The area chosen for the next download: what you picked, else the one in use, else a guess from the country you're in. */
    fun chosenPack(): PackRegion {
        val picked = prefs.s(PreferenceKeys.PACK_REGION, "")
        if (picked.isNotBlank()) return PackRegions.byId(picked)
        installedPackId()?.let { return PackRegions.byId(it) }
        return PackRegions.suggestFor(detectedCountry) ?: PackRegions.byId("ew")
    }

    /** Switches to a downloaded area by hand (it switches back by itself if you're somewhere another area covers better). */
    fun useArea(id: String) {
        OfflineRouter.setActive(ctx, id); areaPending = null; areaCheckAt = System.currentTimeMillis()
        packRev++
        if (useOfflineMap()) restyle()
    }

    /**
     * Downloads the pack for [r] alongside any others already here (or updates it). It checks the pack has been built first, and that
     * there's room for it.
     */
    fun downloadRegion(r: PackRegion) {
        if (packBusy) return
        packBusy = true; packStatus = L.t("Checking the {0} pack…", r.name)
        scope.launch {
            val ok = withContext(Dispatchers.IO) { PackRegions.available(r) }
            when (ok) {
                false -> { packBusy = false; packStatus = L.t("The {0} pack isn't available yet. It appears here once it has been built.", r.name); return@launch }
                null -> { packBusy = false; packStatus = L.t("Couldn't reach the download. Check the connection and try again."); return@launch }
                true -> {}
            }
            packBusy = false
            downloadPack(r.url, r.id, r.extrasUrl) {
                // a new area becomes the one in use straight away (it switches to whichever covers you within a minute or so)
                OfflineRouter.setActive(ctx, r.id)
            }
        }
    }

    /** Places that can be found without signal: saved, favourite and previously used ones, then the downloaded UK towns and villages. */
    private suspend fun offlineMatches(q: String, near: LL?): List<Place> = withContext(Dispatchers.IO) {
        // a search replaced by a newer one (you typed another letter) stops reading the pack's lists at once
        val job = coroutineContext[kotlinx.coroutines.Job]
        val alive = { job?.isActive != false }
        try {
            // your GPX tracks whose name matches (GitHub #162), as places at their start, marked so a tap shows the track
            val qt = q.trim()
            val gpx = if (qt.length < 2) emptyList() else GpxStore.tracksNow(ctx).filter { it.start != null && it.name.contains(qt, ignoreCase = true) }.take(5).map { t ->
                Place(t.name, L.t("GPX track") + " · " + Geo.fmtDist(t.len, imperial), t.start!!, "gpx:" + t.id)
            }
            val own = places.searchLocal(q, near)
            // the downloaded areas' search files (towns, streets, house numbers, postcodes, places), where an area has them;
            // areas without them use their older search lists below, as before
            val withFiles = OfflineSearchDb.areasWithFiles(ctx)
            val act = OfflineRouter.activeId(ctx)
            val oldLists = OfflineRouter.installedIds(ctx).filter { it !in withFiles }
            // ("12 SO17 1BJ": the postcode is looked up, and the house in it where the files have it)
            val hp = OfflinePostcodes.houseAndPostcode(q); val sq = plainPostcode(q)
            val whole = if (withFiles.isEmpty()) emptyList() else OfflineSearchDb.search(ctx, sq, near, alive)
            // with no key, the small search files fetched as they're needed too, when the downloaded areas had little
            val small = if (whole.size < 8 && piecesFor(near)) SearchPieces.search(ctx, sq, near!!, countryCode(), nearIsDownloaded(near), hp?.let { it.first.lowercase() to sq }, alive) else emptyList()
            // (those round you first: a road of that name in a downloaded area far away used to come before yours)
            val round = small.filter { s -> whole.none { it.name.equals(s.name, true) && Geo.dist(it.pos, s.pos) < 150 } }
            val files = houseFirst(hp?.first, if (near != null && nearIsDownloaded(near)) whole + round else round + whole).filter { t -> own.none { Geo.dist(it.pos, t.pos) < 150 } }
            // (a postcode the area in use hasn't got may be in another downloaded area: a London postcode with Hampshire in use)
            val addr0 = (if (act != null && act in withFiles) emptyList() else OfflineRouter.searchAddresses(ctx, q, near, alive)).let { a ->
                if (a.isNotEmpty() || OfflinePostcodes.parse(q) == null && OfflinePostcodes.houseAndPostcode(q) == null && !OfflinePostcodes.looksLikeAny(q)) a else {
                    oldLists.filter { it != act }.asSequence()
                        .map { id -> if (alive()) OfflineRouter.searchAddresses(ctx, q, near, alive, OfflineRouter.packDir(ctx, id)) else emptyList() }
                        .firstOrNull { it.isNotEmpty() }.orEmpty()
                }
            }
            val addr = addr0.filter { t -> own.none { Geo.dist(it.pos, t.pos) < 30 } && files.none { Geo.dist(it.pos, t.pos) < 30 } }
            val pack = (if (q.trim().length >= 3) {
                // the area in use first; the other downloaded areas too when it has little (a place over the border, say)
                val first = if (act != null && act in withFiles) emptyList() else OfflineRouter.searchPlaces(ctx, q, near, alive)
                if (first.size >= 8) first else {
                    first + oldLists.filter { it != act }.flatMap { id ->
                        if (alive()) OfflineRouter.searchPlaces(ctx, q, near, alive, OfflineRouter.packDir(ctx, id)) else emptyList()
                    }
                }
            } else emptyList()).filter { t -> own.none { Geo.dist(it.pos, t.pos) < 150 } && files.none { Geo.dist(it.pos, t.pos) < 150 && it.name.equals(t.name, true) } }
            val towns = OfflinePlaces.search(ctx, q, near).filter { t -> own.none { Geo.dist(it.pos, t.pos) < 400 } && (pack + files).none { Geo.dist(it.pos, t.pos) < 1500 && it.name.equals(t.name, true) } }
            // a postcode district on its own ("M25") is also how roads are named: it goes third, as online, so the motorway
            // still comes first
            val districtOnly = addr.isNotEmpty() && addr.all { it.sub == OfflinePostcodes.districtSub() }
            val all = if (districtOnly && pack.size >= 2) gpx + own + files + pack.take(2) + addr + pack.drop(2) + towns
                else gpx + own + files + addr + pack + towns
            // (the downloaded area answers first with a connection too: "offline" there looked like the search wasn't working)
            val mark = L.t(" · offline")
            if (online()) all.map { if (mark in it.sub) it.copy(sub = it.sub.replace(mark, "")) else it } else all
        } catch (e: Throwable) { emptyList() }
    }

    private var searchJob: kotlinx.coroutines.Job? = null

    /** Puts exact and "starts with" name matches first (nearest first), then the rest with online results ahead of offline ones. */
    private fun rankResults(q: String, near: LL?, net: List<Place>, extra: List<Place>): List<Place> {
        val full = q.trim().lowercase()
        val all = ArrayList<Pair<Place, Int>>()
        net.forEachIndexed { i, p -> all += p to i }
        // (a GPX track is always kept, even where a search result sits near its start)
        extra.forEachIndexed { i, p -> if (p.web.startsWith("gpx:") || all.none { it.first.name.equals(p.name, true) && Geo.dist(it.first.pos, p.pos) < 300 || Geo.dist(it.first.pos, p.pos) < 40 || it.first.sameAddress(p) }) all += p to (1000 + i) }
        fun strong(p: Place) = p.name.lowercase().let { it == full || it.startsWith(full) }
        fun d(p: Place) = if (near != null) Geo.dist(near, p.pos) else 0.0
        var top = all.filter { strong(it.first) }.sortedBy { d(it.first) }
        // the search files' own results are already in order: the city of Leeds before a nearer "Leeds Close"
        if (net.isEmpty()) top = all.filter { it.first.name.trim().lowercase() == full } + top.filter { it.first.name.trim().lowercase() != full }
        // the others in the search service's order, but a far-away one gives way to a few nearer ones: a city 700 km off used to
        // come before the street or shop down the road (TheDMAl #327). Gently, so a place asked for by its town still comes first
        fun farBy(p: Place): Int { val km = d(p) / 1000.0; return when { near == null || km < 30 -> 0; km < 150 -> 3; km < 500 -> 6; else -> 10 } }
        val rest = all.filter { !strong(it.first) }.sortedBy { if (it.second < 1000) it.second + farBy(it.first) else it.second }
        return (top + rest).map { it.first }.take(15)
    }

    /**
     * No key (the free version of Horizon Maps, or Horizon Nav without keys): searching uses OpenStreetMap's free public
     * services, which ask apps not to search as you type. So the downloaded country pack and saved places answer first; as you
     * type, the online search is only asked when they have fewer than 3 matches, and on a full search (the search key, voice, the
     * car) when they have fewer than 5.
     */
    private val osmOnly: Boolean get() = !hasKey

    /** Whether searches round [near] can use the small search files ([SearchPieces]). */
    private fun piecesFor(near: LL?): Boolean = osmOnly && SearchPieces.offered(near)

    /** A downloaded area with search files covers this place, so its pieces aren't needed. */
    private fun nearIsDownloaded(near: LL): Boolean = OfflineSearchDb.KINDS.any { OfflineRouter.areaWith(ctx, "search-$it.sqlite", near) != null }

    /**
     * [offlineMatches], then again with the small search files this search needs, if any had to be fetched. What's found first is shown
     * meanwhile ([show]). Waits at most 5 seconds; the fetch itself carries on, so the next letter typed has it.
     */
    private suspend fun matchesFetching(q: String, near: LL?, show: (List<Place>) -> Unit = {}): List<Place> {
        val sq = plainPostcode(q)
        val first = offlineMatches(q, near)
        if (near == null || q.trim().length < 3 || !piecesFor(near)) return first
        if (first.isNotEmpty()) show(first)
        val job = kotlinx.coroutines.currentCoroutineContext()[kotlinx.coroutines.Job]
        val get = scope.async(Dispatchers.IO) { SearchPieces.fetchFor(ctx, sq, near, countryCode(), nearIsDownloaded(near)) { job?.isActive != false } }
        val l = if (kotlinx.coroutines.withTimeoutOrNull(5000L) { get.await() } == true) offlineMatches(q, near) else first
        // nothing of that name round here: the squares a bit further out are fetched too (a road 5 km away used to be missed)
        if (q.trim().length < 4 || nearIsDownloaded(near) || NearSearch.hasNear(sq, near, l)) return l
        if (l.isNotEmpty()) show(l)
        val more = scope.async(Dispatchers.IO) { SearchPieces.fetchFor(ctx, q, near, countryCode(), false, wide = true) { job?.isActive != false } }
        return if (kotlinx.coroutines.withTimeoutOrNull(5000L) { more.await() } == true) offlineMatches(q, near) else l
    }

    /**
     * The lists on the device are enough: with only far-away places of that name, the online search is asked too. (One word as well, now: it
     * was taken for a town, rightly far away, but "Action" with only branches 40 km off is a shop to look for nearer, #873.)
     */
    private fun nearEnough(q: String, near: LL?, local: List<Place>) = NearSearch.hasNear(plainPostcode(q), near, local)

    /** The postcode of "12 SO17 1BJ", or [q] as it is. */
    private fun plainPostcode(q: String): String = OfflinePostcodes.houseAndPostcode(q)?.let { OfflinePostcodes.display(it.second) } ?: q

    /** A house number typed with a postcode: the house itself first, then the postcode, which says that it's the middle. ([num] null: nothing changes.) */
    private fun houseFirst(num: String?, l: List<Place>): List<Place> {
        if (num == null) return l
        val (house, rest) = l.partition { SearchQuery.words(it.name).firstOrNull().equals(num, true) }
        return house + rest.map { p -> if (OfflinePostcodes.parse(p.name)?.kind == OfflinePostcodes.Kind.FULL) p.copy(sub = L.t("Postcode") + " · " + L.t("middle of the postcode (about 15 homes)")) else p }
    }

    /** With Plus, the house HERE knows when nothing else has it ([HereSearch]), in front of [l]. */
    private suspend fun withHere(q: String, near: LL?, l: List<Place>, typed: Boolean): List<Place> {
        val want = HereSearch.wanted(q, near, l); if (!typed) HereSearch.pressed(want)
        if (!want) return l
        if (typed) {
            // (as you type, once you've stopped for a moment: the next letter stops this)
            if (!HereSearch.on()) return l
            HereSearch.already(q, near)?.let { got -> return got + l.filter { o -> got.none { it.sameAddress(o) } } }
            delay(800)
            if (!HereSearch.mayType(q)) return l
        }
        val got = withContext(Dispatchers.IO) { HereDevice.check(ctx, prefs); if (HereSearch.on()) HereSearch.find(q, near, countryCode()) else emptyList() }
        for (g in got) HereSearch.standIn(q, g, l)?.let { HereSearch.pair(g, it) }
        return if (got.isEmpty()) l else got + l.filter { o -> got.none { it.sameAddress(o) } }
    }

    /**
     * Whether these places can be saved or sent. For an address from HERE the app's own place for it is ([HereSearch.keep]); when the maps
     * don't have its street there is none, which is said on screen.
     */
    fun keepable(p: Place?, more: List<Place> = emptyList()): Boolean {
        if ((p == null || HereSearch.keep(p) != null) && HereSearch.keep(more) != null) return true
        toast(L.t("Addresses from HERE can't be saved or sent"), 3500)
        return false
    }

    /** The words the list of places on the map was asked for with ("gym near me"), while it's open: they stay in the search box. */
    var nearbyFor by mutableStateOf("")
        private set

    /** The kind of place [q] is a word for, for the row over the results ("gym"): see [PlaceWords]. */
    fun typedKind(q: String): String? = if (pendingSave != null) null else PlaceWords.kindOf(q)

    /**
     * Search pressed (or said) with a kind of place rather than a name ("gym", "Walmart near me"): the numbered list and its pins on the map
     * instead of a plain search. False when it's a name or an address, or what one of your own places is called: then it's searched for.
     */
    fun openTyped(q: String, row: Boolean = false): Boolean {
        val kind = typedFor(q, row) ?: return false
        loadNearby(kind, false)
        // (no position yet: searched for as before)
        if (nearbyKind != kind) return false
        searchGen++; searchJob?.cancel(); results = emptyList()
        nearbyFor = q
        return true
    }

    /** What [openTyped] would list for [q], or null. ([row]: the row for it was tapped, so a place of yours by that name doesn't matter) */
    fun typedFor(q: String, row: Boolean = false): String? {
        if (pendingSave != null || !row && tripIn(q) != null) return null
        if (!row && (places.customs().map { it.label } + places.favourites().map { it.name }).any { it.equals(q.trim(), true) }) return null
        return PlaceWords.kindOf(q) ?: PlaceWords.withoutNear(q)?.takeIf { it.length >= 3 }?.let { PlaceWords.WORD + it }
    }

    /** Places called [w] near [c], or along the route ahead ([line]), for "Walmart near me": TomTom's with a key, else what the search finds. */
    private suspend fun namedNearby(w: String, c: LL, origin: LL, rt: Route?, progress: Double): List<Nearby> {
        val tt = if (!hasKey || !online()) emptyList() else try {
            if (rt != null) TomTomRest.alongText(apiKey, w, RouteExtras.line(rt, progress, progress + 80_000.0, 600.0, 140), 900).mapNotNull { (p, secs) ->
                val pr = RouteExtras.project(rt, p.pos, 3000.0, progress) ?: return@mapNotNull null
                if (pr.first < progress - 100) null else Nearby(p, pr.first - progress, "", detourMin = if (secs >= 0) Math.round(secs / 60.0).toInt() else -1, ahead = true)
            } else TomTomRest.chain(apiKey, w, c, CHAIN_RADIUS).map { Nearby(it, Geo.dist(origin, it.pos), "") }
        } catch (e: Exception) { emptyList() }
        return tt.ifEmpty { findPlaces(w).filter { Geo.dist(c, it.pos) <= CHAIN_RADIUS }.map { Nearby(it, Geo.dist(origin, it.pos), "") } }
    }

    /** [people] first, then what else was found (without the same person again from your recent places). */
    private fun withPeople(people: List<Place>, rest: List<Place>): List<Place> =
        if (people.isEmpty()) rest else people + rest.filter { x -> people.none { it.name.equals(x.name, true) && Geo.dist(it.pos, x.pos) < 60 } }

    /** No contact by that name either, once they've all been looked at. */
    private suspend fun nobody(job: Job?, people: () -> List<Place>): Boolean { kotlinx.coroutines.withTimeoutOrNull(5000L) { job?.join() }; return people().isEmpty() }

    /** The contacts called [q] whose address can be found, given to [show] as each one is. */
    private suspend fun contactPlaces(q: String, near: LL?, show: (List<Place>) -> Unit) {
        val hits = withContext(Dispatchers.IO) { ContactPlaces.match(ContactPlaces.all(ctx), q) }
        val out = ArrayList<Place>()
        // (addresses already found are there at once; a new one is asked for from three letters on, once typing has paused)
        for (e in hits) withContext(Dispatchers.IO) { AddressSpots.get(ctx, e.address) }?.let { out += ContactPlaces.place(e, it) }
        if (out.isNotEmpty()) show(out.toList())
        if (out.size == hits.size || q.trim().length < 3) return
        for (e in hits) if (out.none { it.name == e.name && it.sub.endsWith(e.address) }) {
            val spot = addressSpot(e.address, near) ?: continue
            out += ContactPlaces.place(e, spot)
            show(hits.mapNotNull { h -> out.firstOrNull { it.name == h.name && it.sub.endsWith(h.address) } })
        }
    }

    /** Where [address] is (from a contact or your calendar): looked up once, then kept on the device. Null when it can't be found for sure. */
    suspend fun addressSpot(address: String, near: LL? = fix?.pos): Place? = withContext(Dispatchers.IO) {
        AddressSpots.get(ctx, address)?.let { return@withContext it }
        if (!AddressSpots.known(address)) return@withContext null
        val net = online()
        var failed = false
        // (as it's written; then without its first part, which is often the name of the building or the surgery)
        for (a in listOf(address, address.substringAfter(',', "").trim()).filter { it.length >= 4 }) {
            // (no key: what's on the device first, as the free search asks to be used sparingly)
            suspend fun own() = offlineMatches(a, near).filter { !it.web.startsWith("gpx:") && !ContactPlaces.isContact(it) }.map { it.copy(sub = it.sub.replace(L.t(" · offline"), "")) }.firstOrNull { AddressSpots.fits(a, it) }
            val p = (if (osmOnly || !net) own() else null)
                ?: (if (!net) null else try { netGeocode("", a, near).firstOrNull { AddressSpots.fits(a, it) } } catch (e: kotlinx.coroutines.CancellationException) { throw e } catch (e: Exception) { failed = true; null })
            if (p != null) { AddressSpots.put(ctx, address, p); return@withContext p }
        }
        if (net && !failed) AddressSpots.notFound(address)
        null
    }

    /** What search was last pressed for, and when: the as-you-type search of the same words, which waits for a pause, doesn't then take its place. */
    private var pressedFor = ""
    private var pressedAt = 0L

    /** A trip found from the search bar ("home to supermarket", #897): [results] are then the places to go, from [start] (null: where you are). */
    private class TripFound(val start: Place?, val list: List<Place>)
    private var tripFound by mutableStateOf<TripFound?>(null)
    /** Where the results on show start from, or null when that's where you are. */
    fun tripStart(): Place? = tripFound?.takeIf { it.list == results }?.start
    // (the start looked up last: it stays the same while the rest is typed)
    private var tripStartFor: Pair<String, Place>? = null

    /** One of your own places called [s]: Home, Work, or by its name. */
    private fun myPlace(s: String): Place? {
        TripWords.slot(s)?.let { if (it != "here") return places.slot(it) }
        val k = PlaceWords.plain(s)
        places.customs().firstOrNull { PlaceWords.plain(it.label) == k }?.let { return it.place.copy(name = it.label) }
        return places.favourites().firstOrNull { PlaceWords.plain(it.name) == k }
    }

    /** The trip [text] asks for, or null for an ordinary search. Not on a route (its search adds stops) or while picking a place to save. */
    private fun tripIn(text: String): TripWords.Trip? {
        if (pendingSave != null || isCar || route != null && !previewing) return null
        // (a place of yours that's really called that, or a word for a kind of place: "somewhere to eat")
        if (PlaceWords.kindOf(text) != null || myPlace(text) != null) return null
        return TripWords.parse(text) { TripWords.slot(it) != null || myPlace(it) != null }.firstOrNull()
    }

    /** Said rather than typed: a trip for certain (it says "from", or starts at a place of yours), so not a command like "go home". */
    fun tripSaid(text: String): Boolean = tripIn(text)?.let { it.from || TripWords.slot(it.start) != null || myPlace(it.start) != null } == true

    /** Places of [kind] round [c], nearest first. */
    private suspend fun kindNear(kind: String, c: LL): List<Place> = withContext(Dispatchers.IO) {
        val radius = maxOf(PlaceWords.of(kind)?.radius ?: 0, if (kind == "services") 30_000 else 8000)
        val fuel = prefs.s(PreferenceKeys.FUEL_TYPE, "E10")
        val special = if (kind == "fuel" && fuel == "LPG") "fuel_lpg" else if (kind == "fuel" && fuel == "E85") "fuel_e85" else null
        val l = (if (special == null && hasOnline && online()) try { netPoiNearby(kind, c, radius) } catch (e: Exception) { emptyList() } else emptyList())
            .ifEmpty { try { osmNearby(special ?: kind, c, radius) } catch (e: Exception) { emptyList() } }
        (if (kind == "fuel") { val want = fuelWanted(); val mine = l.filter { FuelBrands.hit(want, it.place.name, it.place.sub, it.extra) }; if (want.isNotEmpty() && fuelOnly() && mine.isNotEmpty()) mine else l } else l)
            .map { it.place }.sortedBy { Geo.dist(c, it.pos) }.take(12)
    }

    /** Shows where [t] could end. False when it isn't a trip after all, so the words are searched for as they are. */
    private suspend fun findTrip(t: TripWords.Trip, text: String, typed: Boolean): Boolean {
        val slot = TripWords.slot(t.start); val own = if (slot == "here") null else myPlace(t.start)
        val sure = slot != null || own != null
        // (typing with the free search, which asks to be used sparingly: looked for once Search is pressed)
        if (!sure && typed && osmOnly) return false
        val unset = listOf(slot, TripWords.slot(t.end)).firstOrNull { (it == "home" || it == "work") && places.slot(it) == null }
        if (unset != null) {
            if (!typed) toast(L.t(if (unset == "home") "Home isn't set yet" else "Work isn't set yet"), 3500)
            if (!typed) results = emptyList()
            return !typed
        }
        if (t.end.length < 2) return false
        val here = fix?.pos
        var start: Place? = own
        if (!sure) {
            val k = PlaceWords.plain(t.start)
            start = tripStartFor?.takeIf { it.first == k }?.second ?: findPlaces(t.start).firstOrNull { !it.web.startsWith("gpx:") }?.also { tripStartFor = k to it } ?: return false
        }
        // (already there: an ordinary route from where you are, which can be driven straight away)
        if (start != null && startFrom == null && here != null && Geo.dist(here, start.pos) < 150.0) start = null
        val c = start?.pos ?: here ?: map.center()
        val mine = if (TripWords.slot(t.end) == "here") null else myPlace(t.end)
        val kind = PlaceWords.kindOf(t.end)
        var l = if (mine != null) listOf(mine) else if (kind != null && c != null) kindNear(kind, c) else emptyList()
        if (l.isEmpty()) l = findPlaces(PlaceWords.withoutNear(t.end) ?: t.end, c).filter { !it.web.startsWith("gpx:") }
        if (l.isEmpty()) return false
        // ("Road to Nowhere": a place that's really called that comes before a trip from somewhere called Road)
        if (!sure && !t.from) { val k = PlaceWords.plain(text); if (findPlaces(text).any { PlaceWords.plain(it.name).startsWith(k) }) return false }
        val list = l.toList()
        tripFound = TripFound(start, list); results = list
        return true
    }

    /** A place picked from a trip's results: the route page from [from] to [p], or from where you are. */
    fun goTrip(from: Place?, p: Place) {
        searchGen++; searchJob?.cancel(); results = emptyList()
        if (from == null) { startRoute(p); return }
        if (startFrom == null) realFix = fix
        startFrom = from
        onPosition(Fix(from.pos, fix?.heading ?: 0.0, 0.0, 0.0), true)
        planNew(p)
    }

    /** [trips]: "home to supermarket" may be a whole trip (the main search bar's, #897). */
    fun search(text: String, typed: Boolean = false, trips: Boolean = false) {
        val q = PlaceWords.withoutNear(text) ?: text
        if (!typed) { pressedFor = text; pressedAt = android.os.SystemClock.elapsedRealtime() }
        else if (text == pressedFor && android.os.SystemClock.elapsedRealtime() - pressedAt < 5_000L && (searchJob?.isActive == true || results.isNotEmpty())) return
        val gen = ++searchGen
        // (stopped before anything else: with the box just cleared, a search still running put its results back up)
        searchJob?.cancel()
        if (q.length < 2) { results = emptyList(); return }
        val near = fix?.pos ?: map.center()
        val trip = if (trips) tripIn(text) else null
        searchJob = scope.launch {
            if (trip != null && findTrip(trip, text, typed)) return@launch
            tripFound = null
            // the people of that name in your contacts (Settings › Contacts and calendar), above whatever else is found
            var people = emptyList<Place>(); var rest = emptyList<Place>()
            fun show(l: List<Place>) { rest = l; results = withPeople(people, l) }
            val peopleJob = if (pendingSave == null && ContactPlaces.on(ctx, prefs)) launch {
                contactPlaces(q, near) { people = it; results = withPeople(it, rest) }
            } else null
            // with signal it always searches online (TomTom, Mapbox, or OpenStreetMap with neither); with none, the downloaded names
            if (!online()) {
                val local = offlineMatches(q, near)
                show(local)
                if (local.isEmpty() && nobody(peopleJob) { people }) toast(L.t(if (OfflinePlaces.installed(ctx) || OfflineRouter.hasPlaces(ctx) || OfflineRouter.hasAddresses(ctx) || OfflineSearchDb.hasFiles(OfflineRouter.dir(ctx))) "No signal, and nothing saved or downloaded matches" else "No signal. Download the offline pack or place names in Settings > Offline maps to search with no signal"), 4500)
                if (NetHealth.clockLooksWrong()) toast(L.t("The head unit's date and time look wrong. Set them right in its settings: until then, maps, search and routes can't connect even with signal."), 8000)
                else toast(L.t("No signal: showing saved places and offline towns"), 3000)
                return@launch
            }
            if (osmOnly) {
                val local = matchesFetching(q, near) { show(rankResults(q, near, emptyList(), it)) }
                if (local.size >= (if (typed) 3 else 5) && (typed || nearEnough(q, near, local))) {
                    val l = postcodeFirst(postcodeJob(q), rankResults(q, near, emptyList(), local), q); show(l)
                    val all = withHere(q, near, l, typed)
                    // (not when a place was picked, or the search closed, while it was asking)
                    if (all !== l && results.isNotEmpty()) { show(all); prefetchStreets(all) }
                    return@launch
                }
                if (local.isNotEmpty()) show(rankResults(q, near, emptyList(), local))
                val pcJob = postcodeJob(q)
                val net = widenSearch(try { withContext(Dispatchers.IO) { netGeocode(countryCode(), q, near, typed, gen) } } catch (e: kotlinx.coroutines.CancellationException) { throw e } catch (e: Exception) { null }, q, near, typed, gen)
                val own = postcodeFirst(pcJob, rankResults(q, near, net ?: emptyList(), local), q)
                show(own)
                val merged = withHere(q, near, own, typed)
                if (merged !== own && (own.isEmpty() || results.isNotEmpty())) show(merged)
                prefetchStreets(merged)
                if (merged.isEmpty() && !typed && nobody(peopleJob) { people }) toast(if (net == null) L.t("Search failed: weak or no signal") else L.t("No matches. Try adding a town or postcode."), 3500)
                return@launch
            }
            // the online search and the saved / downloaded places run at the same time, and their results are merged
            val localJob = async { offlineMatches(q, near) }
            val pcJob = postcodeJob(q)
            val first = try { withContext(Dispatchers.IO) { netGeocode(countryCode(), q, near, typed, gen) } } catch (e: kotlinx.coroutines.CancellationException) { throw e } catch (e: Exception) { null }
            // (the first answer is shown at once when the search is about to be asked again everywhere: that second round used to
            // hold the whole list back, on a voice search in Taiwan it took over five seconds, #584)
            if (first != null && first.isNotEmpty() && widenWanted(first, q, typed)) show(rankResults(q, near, first, emptyList()))
            val net = widenSearch(first, q, near, typed, gen)
            // the online results are shown straight away if the downloaded lists are still being searched; those are merged in after
            var local = kotlinx.coroutines.withTimeoutOrNull(500L) { localJob.await() }
            if (local == null) {
                val first = rankResults(q, near, net ?: emptyList(), emptyList())
                if (first.isNotEmpty()) show(first)
                local = localJob.await()
            }
            val merged = postcodeFirst(pcJob, rankResults(q, near, net ?: emptyList(), local), q)
            show(merged)
            prefetchStreets(merged)
            if (merged.isEmpty() && nobody(peopleJob) { people }) toast(if (net == null) L.t("Search failed: weak or no signal") else L.t("No matches. Try adding a town or postcode."), 3500)
            else if (net == null && merged.isNotEmpty()) toast(L.t("Weak signal: showing saved places and offline towns"), 3500)
        }
    }

    /**
     * Search is limited to the country you're in (Settings › Search country). When that finds nothing (or only a couple of places
     * once you've finished typing), it's asked again everywhere, so a city abroad is found without changing the setting
     * (hvdwolf, #469). While you're still typing, only when nothing at all came back, so typing doesn't double the requests.
     */
    private fun widenWanted(net: List<Place>?, q: String, typed: Boolean): Boolean =
        net != null && countryCode().isNotBlank() && (net.isEmpty() && q.trim().length >= 4 || (!typed && net.size < 3))

    private suspend fun widenSearch(net: List<Place>?, q: String, near: LL?, typed: Boolean, gen: Long): List<Place>? {
        if (!widenWanted(net, q, typed)) return net
        if (net == null) return net
        val more = try { withContext(Dispatchers.IO) { netGeocode("", q, near, typed, gen) } }
            catch (e: kotlinx.coroutines.CancellationException) { throw e } catch (e: Exception) { return net }
        return net + more.filter { m -> net.none { n -> n.name.equals(m.name, true) && Geo.dist(n.pos, m.pos) < 80.0 } }
    }

    /** A search that looks like a UK postcode also looks the postcode itself up (at the same time as the other searches). */
    private fun kotlinx.coroutines.CoroutineScope.postcodeJob(typed: String): kotlinx.coroutines.Deferred<List<Place>>? {
        val q = plainPostcode(typed)
        val cc = countryCode()
        if (!(cc.isBlank() || cc.equals("gb", true)) || !UkPostcodes.looksLikeOne(q)) return null
        return async<List<Place>>(Dispatchers.IO) {
            try { UkPostcodes.find(q) } catch (e: Exception) { emptyList<Place>() }
        }
    }

    /** The postcode results at the top (waiting at most 4 s for them), with the same postcode not listed twice. */
    private suspend fun postcodeFirst(job: kotlinx.coroutines.Deferred<List<Place>>?, rest: List<Place>, q: String): List<Place> {
        val pcs = job?.let { kotlinx.coroutines.withTimeoutOrNull(4000L) { it.await() } }.orEmpty()
        if (pcs.isEmpty()) return rest
        fun key(s: String) = s.replace(" ", "").uppercase()
        val names = pcs.map { key(it.name) }.toSet()
        val others = rest.filter { key(it.name) !in names }
        // a district on its own ("M25", "B1") is also how roads are named: it goes third, so a search for the M25 still
        // shows the motorway first
        if (pcs.all { !it.name.trim().contains(' ') } && others.size >= 2) return others.take(2) + pcs + others.drop(2)
        return houseFirst(OfflinePostcodes.houseAndPostcode(q)?.first, pcs + others)
    }

    /** Search used by the stops editor: the same sources as the search box, returned instead of shown. */
    suspend fun findPlaces(q: String, round: LL? = null): List<Place> {
        val near = round ?: fix?.pos ?: map.center()
        if (!online()) return offlineMatches(q, near)
        // (free search: the downloaded lists first, as in the main search)
        if (osmOnly) {
            val local = matchesFetching(q, near)
            if (local.size >= 5 && nearEnough(q, near, local)) return rankResults(q, near, emptyList(), local)
            val net = try { withContext(Dispatchers.IO) { netGeocode(countryCode(), q, near) } } catch (e: kotlinx.coroutines.CancellationException) { throw e } catch (e: Exception) { null }
            return rankResults(q, near, net ?: emptyList(), local)
        }
        // both at once, as in the main search
        return kotlinx.coroutines.coroutineScope {
            val localJob = async { offlineMatches(q, near) }
            val pcJob = postcodeJob(q)
            val net = try { withContext(Dispatchers.IO) { netGeocode(countryCode(), q, near) } } catch (e: kotlinx.coroutines.CancellationException) { throw e } catch (e: Exception) { null }
            postcodeFirst(pcJob, rankResults(q, near, net ?: emptyList(), localJob.await()), q)
        }
    }

    // a destination chosen with no signal is kept and routed as soon as the connection comes back
    var waitingFor by mutableStateOf<Place?>(null)
    private var waitJob: kotlinx.coroutines.Job? = null

    private fun waitForSignal(to: Place, departInMin: Int, keepVia: Boolean, stay: Boolean?) {
        waitingFor = to
        waitJob?.cancel()
        waitJob = scope.launch {
            var tries = 0
            while (waitingFor === to && tries < 150) {
                delay(8000); tries++
                if (online() && !busy && roadAsk == null) { startRoute(to, departInMin, keepVia, stay = stay); delay(6000) }
            }
            if (waitingFor === to) waitingFor = null
        }
    }

    fun cancelWaiting() { waitingFor = null; waitJob?.cancel() }

    // ---- "See all locations": every branch of a shop or chain near you, on the map and in a list ----
    /** One branch: [secs]/[road] from the matrix service (or -1 when it couldn't be timed), [detour] extra seconds on the route. */
    data class ChainSpot(val place: Place, val dist: Double, val secs: Double, val road: Double, val detour: Double,
                    /** Adding a stop: how far along the route ahead it is, and how far off the route (metres; -1 not known). */
                    val ahead: Double = -1.0, val off: Double = -1.0,
                    /** Petrol stations: the price of your fuel there (pence or cents a litre, in [unit]), or null when not known. */
                    val price: Double? = null, val unit: String = "p",
                    val chargerExtra: String = "", val chargerId: String = "", val chargerFree: String = "")
    /** The list on show: [name] as searched, [domain] for its logo, [radius] metres looked within. */
    data class ChainView(val name: String, val domain: String?, val spots: List<ChainSpot>, val radius: Int, val centre: LL,
                    /** Picking a stop to add along the route (the list is about the detour, and the only button is Add as a stop). */
                    val forStop: Boolean = false,
                    /** Petrol stations: those of your fuel brands come before the others; [more]: the others, left out until Show all (#880). */
                    val first: Set<Place> = emptySet(), val more: List<ChainSpot> = emptyList())
    var chain by mutableStateOf<ChainView?>(null)
    var chainSel by mutableStateOf<ChainSpot?>(null)
    /** "quick", "near" or "route" (On my route, only while driving somewhere). */
    var chainSort by mutableStateOf("quick")
    var chainBusy by mutableStateOf(false)
    /** The map was moved away from where the branches were looked for: "Search this area" shows. */
    var chainMoved by mutableStateOf(false)
    private var chainJob: kotlinx.coroutines.Job? = null
    /** What was searched, for "Search this area". */
    var chainQuery = ""
    private val CHAIN_RADIUS = 16_000

    /** The name a result has in common with what was searched: "Lidl" for "lidl", "Sainsbury's" for "sainsburys". */
    private fun chainHit(p: Place, q: String): Boolean {
        val n = Logos.norm(p.name); val k = Logos.norm(q)
        if (k.length < 2) return false
        return n == k || n.startsWith("$k ") || n.replace(" ", "").startsWith(k.replace(" ", ""))
    }

    /** How many of the current search results are branches of the same thing near you (2 or more shows "See all locations"). */
    fun chainCount(q: String): Int {
        val near = fix?.pos ?: map.center() ?: return 0
        return results.count { !ContactPlaces.isContact(it) && chainHit(it, q) && Geo.dist(near, it.pos) <= CHAIN_RADIUS }
    }

    /** "See all locations" for [q]: looks every branch up near you (or round the map's middle for "Search this area"). */
    fun openChain(q: String, aroundMap: Boolean = false) {
        val here = fix?.pos
        val centre = (if (aroundMap) map.center() else here ?: map.center()) ?: return
        chainQuery = q
        chainJob?.cancel()
        chainBusy = true
        chainJob = scope.launch {
            val found = withContext(Dispatchers.IO) {
                val all = ArrayList<Place>()
                if (hasKey && online()) try { all += TomTomRest.chain(apiKey, q, centre, CHAIN_RADIUS) } catch (e: Exception) { }
                // what the search already found counts too (and is all there is without a signal)
                all += results
                val out = ArrayList<Place>()
                for (p in all) if (chainHit(p, q) && Geo.dist(centre, p.pos) <= CHAIN_RADIUS && out.none { Geo.dist(it.pos, p.pos) < 80 }) out += p
                out.sortedBy { Geo.dist(centre, it.pos) }.take(25)
            }
            if (found.isEmpty()) { chainBusy = false; toast(L.t("No other branches found nearby"), 3000); return@launch }
            val from = here ?: centre
            val r = route
            val spots = found.map { p ->
                ChainSpot(p, Geo.dist(from, p.pos), -1.0, -1.0, if (r != null && !previewing) chainDetour(r, p.pos) else -1.0)
            }
            val domain = found.asSequence().mapNotNull { Logos.domainFor(it) }.firstOrNull()
            // logos (once each) off the main thread, then the map is drawn with them
            withContext(Dispatchers.IO) { found.mapNotNull { Logos.domainFor(it) }.distinct().take(6).forEach { Logos.load(ctx, it) } }
            val view = ChainView(found.first().name.let { n -> if (Logos.norm(n) == Logos.norm(q) || n.length > q.length + 14) q.replaceFirstChar { it.uppercase() } else n }, domain, spots, CHAIN_RADIUS, centre)
            chainSort = if (spots.any { it.secs >= 0 }) "quick" else "near"
            chain = view
            chainSel = chainSorted().firstOrNull()
            chainMoved = false
            chainBusy = false
            following = false
            drawChain()
        }
    }

    /**
     * Adding a stop: everything matching [q] along the rest of the route, laid out like "See all locations": pins on the whole
     * route with the time each adds, and a list by least detour, soonest along the way, or nearest to you. From TomTom's
     * along-route search (with the real detour times), or without a TomTom key the usual search round points along the route.
     */
    fun openStopSearch(q: String, title: String? = null, category: Boolean = false) {
        val r = route ?: return
        if (dest == null || q.isBlank()) return
        val chargers = category && q == "EV charging station"
        val evDetourMin = if (chargers) prefs.i(PreferenceKeys.EV_DETOUR_MIN, 0) else 0
        chainQuery = q
        chainJob?.cancel()
        chainBusy = true
        val prog = curProgress
        chainJob = scope.launch {
            // the rest of the route, thinned to at most ~150 points
            val ahead = ArrayList<LL>()
            val i0 = r.cum.indexOfFirst { it >= prog }.coerceAtLeast(0)
            val step = maxOf(1, (r.pts.size - i0) / 150)
            var i = i0
            while (i < r.pts.size) { ahead += r.pts[i]; i += step }
            if (ahead.lastOrNull() != r.pts.last()) ahead += r.pts.last()
            val chargerData = java.util.concurrent.ConcurrentHashMap<String, Nearby>()
            val warm = if (chargers) warmLiveChargers(3.0) { ahead } else null
            fun chargerKey(p: Place) = String.format(Locale.US, "%.5f,%.5f", p.pos.lat, p.pos.lon)
            val found: List<Pair<Place, Int>> = withContext(Dispatchers.IO) {
                val all = ArrayList<Pair<Place, Int>>()
                if (hasKey && online()) {
                    // TomTom returns at most 20 places per request. Split long routes so its result cap
                    // cannot hide chargers (or a selected provider) farther along the journey.
                    val chunks = ArrayList<List<LL>>()
                    var chunk = ArrayList<LL>()
                    var metres = 0.0
                    for (p in ahead) {
                        val prev = chunk.lastOrNull()
                        if (prev != null) metres += Geo.dist(prev, p)
                        chunk += p
                        if (metres >= 30_000.0 && chunk.size >= 2) {
                            chunks += chunk
                            chunk = arrayListOf(p)
                            metres = 0.0
                        }
                    }
                    if (chunk.size >= 2) chunks += chunk
                    // three stretches at a time rather than one after another: a 300 km route waited for 10 searches in a row
                    val maxDetourS = if (evDetourMin > 0) evDetourMin * 60 else 1200
                    for (batch in chunks.chunked(3)) {
                        kotlinx.coroutines.coroutineScope {
                            batch.map { part -> async {
                                try {
                                    if (chargers) TomTomRest.poiAlong(apiKey, "charging", part, maxDetourS).map { (n, seconds) -> chargerData[chargerKey(n.place)] = n; n.place to seconds }
                                    else TomTomRest.alongText(apiKey, q, part, maxDetourS)
                                } catch (e: Exception) { emptyList() }
                            } }.forEach { all += it.await() }
                        }
                    }
                }
                if (all.isEmpty()) {
                    if (!hasKey) stopsWithoutKey(q, category, r, prog, ahead).forEach { all += it to -1 }
                    if (all.isEmpty()) try { findPlaces(q).forEach { all += it to -1 } } catch (e: kotlinx.coroutines.CancellationException) { throw e } catch (e: Exception) { }
                }
                val out = ArrayList<Pair<Place, Int>>()
                for ((p, t) in all) if (out.none { Geo.dist(it.first.pos, p.pos) < 80 }) out += p to t
                if (chargers) withLiveSites(out.map { (p, _) -> chargerData[chargerKey(p)] ?: Nearby(p, 0.0, "") }, warm, false, { ahead.size > 1 && NearFiles.off(ahead, it) <= 2500.0 }) { it }
                    ?.drop(out.size)?.forEach { n -> chargerData[chargerKey(n.place)] = n; out += n.place to -1 }
                out
            }
            val from = fix?.pos ?: ahead.first()
            val fuelList = category && q == "petrol station"
            var fuelFirst: Set<Place> = emptySet(); var fuelRest: List<ChainSpot> = emptyList()
            // (not on the main thread: there can be hundreds, each measured against the whole route)
            val spotsAll = withContext(Dispatchers.Default) { found.mapNotNull { (p, t) ->
                // where it is against the route: the nearest point of the route still ahead
                var best = Double.MAX_VALUE; var at = -1
                var j = i0
                val st = maxOf(1, (r.pts.size - i0) / 600)
                while (j < r.pts.size) { val d = Geo.dist(r.pts[j], p.pos); if (d < best) { best = d; at = j }; j += st }
                if (at < 0 || best > (if (chargers && evDetourMin > 0) evDetourMin * 60.0 * 13.0 / 2.6 else 6000.0)) return@mapNotNull null
                val detour = if (t >= 0) t.toDouble() else best * 2.6 / 13.0
                val charger = if (chargers) chargerData[chargerKey(p)] else null
                ChainSpot(p, Geo.dist(from, p.pos), -1.0, -1.0, detour, ahead = (r.cum[at] - prog).coerceAtLeast(0.0), off = best,
                    chargerExtra = charger?.extra.orEmpty(), chargerId = charger?.chargeId.orEmpty())
            } }
            // (only the branches of that name, once there are two. Counted among those by the route: two far away used to hide the one on it, #873)
            val own = if (category) emptyList() else spotsAll.filter { chainHit(it.place, q) }
            val spots0 = if (own.size >= 2) own else spotsAll
            // chargers: only the providers and speeds chosen in Settings, and none further off than the Charger detour (#343)
            val evKw = prefs.i(PreferenceKeys.EV_MIN_KW, 0); val evNames = chargerNames()
            val spots1 = if (chargers) spots0.filter { s -> chargerPlaceOk(s.place, evKw, evNames, s.chargerExtra) && (evDetourMin <= 0 || s.detour < 0 || s.detour <= evDetourMin * 60.0) } else spots0
            // petrol stations: each one's price for your fuel, from the price service the app already uses (and any priced station
            // the search missed); everything else as it was
            val spots = if (fuelList) {
                val priced = try { withContext(Dispatchers.Default) { priceFuelSpots(r, prog, from, spots0) } } catch (e: Exception) { spots0 }
                val want = fuelWanted()
                if (want.isEmpty()) priced.sortedBy { it.detour }.take(40) else {
                    val (mine, rest) = priced.sortedBy { it.detour }.partition { FuelBrands.hit(want, it.place.name, it.place.sub) }
                    fuelFirst = mine.mapTo(HashSet()) { it.place }
                    if (!fuelOnly()) (mine + rest).take(40)
                    else if (mine.isEmpty()) { if (rest.isNotEmpty()) toast(L.t("None of your fuel brands here, so all are shown"), 4000); rest.take(40) }
                    else { if (rest.isNotEmpty()) fuelRest = rest.take(40); mine.take(40) }
                }
            } else spots1.sortedBy { it.detour }.take(25)
            if (spots.isEmpty()) { chainBusy = false; toast(L.t("Nothing found along the route ahead"), 3000); return@launch }
            withContext(Dispatchers.IO) { spots.mapNotNull { Logos.domainFor(it.place) }.distinct().take(6).forEach { Logos.load(ctx, it) } }
            val domain = spots.asSequence().mapNotNull { Logos.domainFor(it.place) }.firstOrNull()
            val n = spots.first().place.name
            val view = ChainView(title ?: if (Logos.norm(n).startsWith(Logos.norm(q)) && n.length <= q.length + 14) n else q.replaceFirstChar { it.uppercase() },
                domain, spots, 0, from, forStop = true, first = fuelFirst, more = fuelRest)
            chain = view
            chainSort = "route"
            chainSel = chainSorted().firstOrNull()
            chainMoved = false
            chainBusy = false
            following = false
            drawChain()
            if (chargers && online()) {
                scope.launch {
                    val live = liveChargers(spots.map { Triple(it.place, it.chargerExtra, it.chargerId) })
                    if (live.isEmpty() || chain !== view) return@launch
                    val updated = view.spots.mapIndexed { i, s -> if (i !in live) s else s.copy(chargerFree = LiveChargers.text(live[i])) }
                    chain = view.copy(spots = updated)
                    chainSel = chainSel?.let { selected -> updated.firstOrNull { it.place.pos == selected.place.pos } } ?: updated.firstOrNull()
                    drawChain(fit = false)
                }
            }
        }
    }

    /**
     * The places for [openStopSearch] with no TomTom key: a kind of place from the downloaded or online OpenStreetMap lists along the whole
     * route, a name from the lists on the device round points along it, and from the free online search round three of them.
     */
    private suspend fun stopsWithoutKey(q: String, category: Boolean, r: Route, prog: Double, ahead: List<LL>): List<Place> {
        val out = java.util.concurrent.ConcurrentLinkedQueue<Place>()
        val kind = if (category) StopFinder.kind(q) else null
        // (whatever was found when the time is up is shown)
        kotlinx.coroutines.withTimeoutOrNull(15_000L) {
            if (kind != null) {
                val line = RouteExtras.line(r, prog, minOf(r.len, prog + 200_000.0), 1500.0, 60)
                val got = scope.async(Dispatchers.IO) { try { osmAlong(kind, line, 1500) } catch (e: Exception) { emptyList() } }
                got.await().forEach { out += it.place }
            } else {
                for (at in StopFinder.points(ahead, 6, 15_000.0)) offlineMatches(q, at).filterTo(out) { !it.web.startsWith("gpx:") }
                if (online()) for (at in StopFinder.points(ahead, 3, 25_000.0)) {
                    val got = scope.async(Dispatchers.IO) { try { OsmSearch.geocode("", q, at, typed = true) } catch (e: Exception) { emptyList() } }
                    out += got.await()
                }
            }
        }
        return out.toList()
    }

    /**
     * Prices for the petrol stations along the route (Add a stop › Fuel): the UK's Fuel Finder when it's set up, otherwise the
     * country's own price service where the app has one. Only stored prices are waited on for long: a slow download is given
     * 6 seconds, then the last saved prices are used (the download carries on for next time).
     */
    private suspend fun priceFuelSpots(r: Route, prog: Double, from: LL, spots: List<ChainSpot>): List<ChainSpot> {
        val fuel = prefs.s(PreferenceKeys.FUEL_TYPE, "E10")
        if (fuel == "EV") return spots
        class Pr(val place: Place, val price: Double, val along: Double, val off: Double)
        val found = ArrayList<Pr>()
        var unit = "p"
        val end = minOf(r.len, prog + 300_000.0)
        if (FuelFinder.configured(prefs) && fuel != "E85" && fuel != "LPG") {
            val job = searchScope.async { try { FuelFinder.refresh(ctx, prefs) } catch (e: Exception) { } }
            kotlinx.coroutines.withTimeoutOrNull(6000L) { job.await() }
            val st = FuelFinder.stations(ctx)
            if (st.isNotEmpty()) {
                var bMinLat = 90.0; var bMaxLat = -90.0; var bMinLon = 180.0; var bMaxLon = -180.0
                for (i in r.pts.indices) {
                    if (r.cum[i] < prog - 200 || r.cum[i] > end) continue
                    val q = r.pts[i]
                    bMinLat = min(bMinLat, q.lat); bMaxLat = max(bMaxLat, q.lat); bMinLon = min(bMinLon, q.lon); bMaxLon = max(bMaxLon, q.lon)
                }
                for (s0 in st) {
                    if (s0.pos.lat < bMinLat - 0.015 || s0.pos.lat > bMaxLat + 0.015 || s0.pos.lon < bMinLon - 0.025 || s0.pos.lon > bMaxLon + 0.025) continue
                    val price = FuelFinder.priceOf(ctx, s0.id, fuel) ?: continue
                    val pr = RouteExtras.project(r, s0.pos, 1500.0, prog) ?: continue
                    if (pr.first < prog - 100 || pr.first > end) continue
                    found += Pr(Place(s0.name, listOf(s0.brand, s0.postcode).filter { it.isNotBlank() && it != s0.name }.joinToString(" · "), s0.pos), price.pence, pr.first, pr.second)
                }
            }
        }
        val cc = detectedCountry.uppercase()
        if (found.isEmpty() && cc != "GB" && EuFuel.supported(cc, prefs) && EuFuel.hasFuel(cc, fuel) && online()) {
            unit = EuFuel.unit(cc)
            val eu = withContext(Dispatchers.IO) {
                try { EuFuel.along(cc, prefs, RouteExtras.line(r, prog, prog + 60_000.0, 1500.0, 45), fuel) } catch (e: Exception) { emptyList() }
            }
            for (s0 in eu) {
                val pr = RouteExtras.project(r, s0.pos, 1500.0, prog) ?: continue
                if (pr.first < prog - 100) continue
                found += Pr(Place(s0.name, s0.sub, s0.pos), s0.cents, pr.first, pr.second)
            }
        }
        if (found.isEmpty()) return spots
        val used = HashSet<Pr>()
        // the stations the search found, with the price of the one in the same spot (within 150 m)
        val out = spots.map { s ->
            val m = found.filter { it !in used && Geo.dist(it.place.pos, s.place.pos) < 150.0 }.minByOrNull { Geo.dist(it.place.pos, s.place.pos) }
            if (m == null) s else {
                used += m
                ChainSpot(s.place, s.dist, s.secs, s.road, s.detour, s.ahead, s.off, m.price, unit)
            }
        }.toMutableList()
        // and the priced ones it missed
        for (m in found) if (m !in used && out.none { Geo.dist(it.place.pos, m.place.pos) < 150.0 })
            out += ChainSpot(m.place, Geo.dist(from, m.place.pos), -1.0, -1.0, m.off * 2.6 / 13.0, (m.along - prog).coerceAtLeast(0.0), m.off, m.price, unit)
        return out
    }

    /** Roughly how much time a branch adds to the route being driven: there and back from the nearest point of the route. */
    private fun chainDetour(r: Route, p: LL): Double {
        var best = Double.MAX_VALUE
        val step = maxOf(1, r.pts.size / 400)
        var i = 0
        while (i < r.pts.size) { best = min(best, Geo.dist(r.pts[i], p)); i += step }
        return best * 2.6 / 13.0
    }

    /** The branches in the order picked: Quickest, Nearest or On my route. */
    fun chainSorted(): List<ChainSpot> {
        val c = chain ?: return emptyList()
        val l = chainPlain(c)
        return if (c.first.isEmpty()) l else l.partition { it.place in c.first }.let { it.first + it.second }
    }
    /** Show all, in the stops along the route: the other fuel brands too, for this one search. */
    fun chainShowAll() {
        val v = chain ?: return
        if (v.more.isEmpty()) return
        chain = v.copy(spots = v.spots + v.more, more = emptyList()); chainSel = chainSorted().firstOrNull(); drawChain()
    }
    private fun chainPlain(c: ChainView): List<ChainSpot> {
        return when (chainSort) {
            "route" -> c.spots.sortedBy { if (it.detour >= 0) it.detour else Double.MAX_VALUE }
            "soon" -> c.spots.sortedBy { if (it.ahead >= 0) it.ahead else Double.MAX_VALUE }
            // (no price last; the same price: the smaller detour first)
            "cheap" -> c.spots.sortedWith(compareBy<ChainSpot>({ it.price ?: Double.MAX_VALUE }, { if (it.detour >= 0) it.detour else Double.MAX_VALUE }))
            "quick" -> c.spots.sortedBy { if (it.secs >= 0) it.secs else it.dist / 9.0 }
            else -> c.spots.sortedBy { it.dist }
        }
    }

    fun sortChainBy(s: String) { chainSort = s; chainSel = chainSorted().firstOrNull(); drawChain(fit = false) }

    fun selectChain(s: ChainSpot) { chainSel = s; drawChain(fit = false) }

    /** A pin on the map tapped: that branch. */
    fun chainTapped(i: Int) {
        // (the round buttons' places use the same pins: the pin's number is its place in the list)
        if (chain == null && nearbyPins) { map.chainLabel(i)?.toIntOrNull()?.let { nearbyTapped(it) }; return }
        chain?.spots?.getOrNull(i)?.let { selectChain(it) }
    }

    fun chainGo(s: ChainSpot) { closeChain(); startRoute(s.place) }

    fun chainAddStop(s: ChainSpot) {
        // (from Your trip: it joins the list there, and the route changes with Apply route)
        val t = if (stopsEditor) trip else null
        if (t != null) { closeChain(back = driving()); editTrip(t.with(s.place)); return }
        closeChain(); if (route != null && dest != null) addStop(s.place) else startRoute(s.place)
    }

    /** Closes "all locations"; [back] puts the map back to following you (the ✕), as it was before. */
    fun closeChain(back: Boolean = false) {
        chainJob?.cancel()
        chain = null; chainSel = null; chainBusy = false; chainMoved = false
        try { map.clearChain() } catch (e: Exception) { }
        if (back) try { recenter() } catch (e: Exception) { }
    }

    /** Puts the branches on the map (the selected one bigger, with a dotted line to it), and fits them all in. */
    fun drawChain(fit: Boolean = true) {
        val c = chain ?: return
        val sorted = chainSorted()
        val nearest = c.spots.minByOrNull { if (it.secs >= 0) it.secs else it.dist / 9.0 }
        val pins = c.spots.map { s ->
            val label = if (c.forStop) L.t("+{0} min", Math.max(1, Math.round(s.detour / 60.0).toInt()))
                else if (s.secs >= 0) L.t("{0} min", Math.max(1, Math.round(s.secs / 60.0).toInt())) else Geo.fmtDist(s.dist, imperial)
            MapBinding.ChainPin(s.place.pos, label + if (s === nearest && s === chainSel) L.t(" · nearest") else "", Logos.cached(Logos.domainFor(s.place)), s === chainSel)
        }
        // adding a stop: the dashed line runs from the nearest point of the route to the one picked, and the whole route is shown
        val r = route
        val lineFrom = if (c.forStop && r != null) chainSel?.let { s -> r.pts.minByOrNull { Geo.dist(it, s.place.pos) } } else fix?.pos
        try { map.showChain(pins, lineFrom) } catch (e: Exception) { }
        val routePts = if (c.forStop && r != null) { val st = maxOf(1, r.pts.size / 60); r.pts.filterIndexed { i, _ -> i % st == 0 } + r.pts.last() } else emptyList()
        if (fit) try { map.fitChain(c.spots.map { it.place.pos } + listOfNotNull(fix?.pos) + routePts, layoutMirrored) } catch (e: Exception) { }
        if (sorted.isEmpty()) return
    }

    fun pickPlace(p: Place) {
        // a GPX track found by the search (GitHub #162): shown on the map with its card
        if (p.web.startsWith("gpx:")) { results = emptyList(); showTrack(p.web.removePrefix("gpx:")); return }
        val slot = pendingSave
        if (slot != null) {
            if (!keepable(p)) return
            places.setSlot(slot, p)
            pendingSave = null
            results = emptyList()
            toast(L.t("{0} saved: {1}", if (slot == "home") L.t("Home") else L.t("Work"), p.name), 3500)
        } else startRoute(p)
    }

    fun setDeparture(minutes: Int) {
        val d = dest ?: return
        startRoute(d, minutes, true)
    }

    /** Pushes the route preferences from Settings into the routing client. */
    /** The destination the short-trip motorway choice was made for, and the trip's straight-line length then (#413). */
    private var mwFor: LL? = null
    private var mwTripM: Double? = null

    /** How long stopped before the camera starts circling the car (Settings, 15 s to 1 min). */
    private fun orbitAfterMs(): Long = (prefs.s(PreferenceKeys.ORBIT_AFTER, "30").toLongOrNull() ?: 30L).coerceIn(10L, 120L) * 1000L

    /** Settings › Junction zoom: -1 further, 0 usual, 1 closer, 2 closest (#415). */
    private fun junctionZoomLevel(): Int = (prefs.s(PreferenceKeys.JUNCTION_ZOOM, "0").toIntOrNull() ?: 0).coerceIn(-1, 2)

    private fun syncRoutePrefs(from: LL? = null, to: LL? = null, newTrip: Boolean = false) {
        // Avoid motorways on short trips: judged once, from where the trip started (a reroute plans from where you are, and a long
        // trip would otherwise start avoiding them near the end)
        if (to != null && (newTrip || mwFor?.let { Geo.dist(it, to) > 50.0 } != false)) { mwFor = to; mwTripM = from?.let { Geo.dist(it, to) } }
        val avoidMw = NavigationPolicy.avoidMotorways(prefs.b(PreferenceKeys.AVOID_MOTORWAY, false), prefs.b(PreferenceKeys.AVOID_MOTORWAY_SHORT, false),
            prefs.i(PreferenceKeys.AVOID_MOTORWAY_UNDER, 32187), mwTripM)
        // areas to keep out of: roads you asked to avoid on this trip, and clean air zones when that is switched on
        // (a zone you start or finish in cannot be avoided, so it is left out)
        val rects = ArrayList<Pair<LL, LL>>(sessionAvoid)
        val rings = ArrayList<List<LL>>()
        for ((sw, ne) in sessionAvoid) rings += listOf(sw, LL(sw.lat, ne.lon), ne, LL(ne.lat, sw.lon), sw)
        // Avoid only full-road closures matched to this route, never every closure in the surrounding 7 km.
        // Use short segment rectangles instead of one large bounding box, which can accidentally block parallel roads.
        val closedPts = ArrayList<LL>()
        // Each closure is covered end to end: split along its length into short pieces (80 m, or longer when the closure is long, so
        // that no more than 8 boxes are used in all). Small boxes only covered the first 640 m before, so the router could still use
        // the rest of a long closure.
        val closures = closedRoads().filter { it.isNotEmpty() }
        val boxBudget = minOf(8, 10 - rects.size).coerceAtLeast(0)
        if (closures.isNotEmpty() && boxBudget > 0) {
            val perClosure = (boxBudget / closures.size).coerceAtLeast(1)
            var used = 0
            for (pts in closures) {
                if (used >= boxBudget) break
                var len = 0.0
                for (i in 0 until pts.lastIndex) len += Geo.dist(pts[i], pts[i + 1])
                val pieceLen = maxOf(80.0, len / minOf(perClosure, boxBudget - used))
                // walk the closure, cutting a piece every pieceLen metres
                val pieces = ArrayList<List<LL>>()
                var cur = arrayListOf(pts[0]); var acc = 0.0
                for (i in 0 until pts.lastIndex) {
                    var a0 = pts[i]; val b0 = pts[i + 1]
                    var seg = Geo.dist(a0, b0)
                    while (acc + seg >= pieceLen && seg > 0.0) {
                        val t = (pieceLen - acc) / seg
                        val cut = LL(a0.lat + (b0.lat - a0.lat) * t, a0.lon + (b0.lon - a0.lon) * t)
                        cur += cut; pieces += cur
                        cur = arrayListOf(cut); seg -= (pieceLen - acc); acc = 0.0; a0 = cut
                    }
                    acc += seg; cur += b0
                }
                if (cur.size >= 2 || pieces.isEmpty()) pieces += cur
                for (piece in pieces) {
                    if (used >= boxBudget) break
                    var minLat = 90.0; var maxLat = -90.0; var minLon = 180.0; var maxLon = -180.0
                    for (q in piece) { minLat = min(minLat, q.lat); maxLat = max(maxLat, q.lat); minLon = min(minLon, q.lon); maxLon = max(maxLon, q.lon) }
                    val mid = LL((minLat + maxLat) / 2.0, (minLon + maxLon) / 2.0)
                    // (a closure at the start or the destination itself is left out, or there'd be no route at all)
                    if ((from != null && Geo.dist(mid, from) < 150.0) || (to != null && Geo.dist(mid, to) < 150.0)) continue
                    val latPad = 10.0 / 110540.0
                    val lonPad = 10.0 / (111320.0 * kotlin.math.cos(Math.toRadians(mid.lat)).coerceAtLeast(0.2))
                    val sw = LL(minLat - latPad, minLon - lonPad); val ne = LL(maxLat + latPad, maxLon + lonPad)
                    rects += sw to ne
                    rings += listOf(sw, LL(sw.lat, ne.lon), ne, LL(ne.lat, sw.lon), sw)
                    closedPts += mid
                    used++
                }
            }
        }
        OfflineRouter.curbSide = prefs.b(PreferenceKeys.ARRIVE_SIDE, true)
        // Clean air zones: TomTom is told to keep out of them itself (avoid=lowEmissionZones), and a box goes round only the zones its
        // route still enters by the map's own list, in a second request ([keepOutOfZones]). A box round every zone near the trip went
        // over TomTom's ten on long trips, so most were never avoided. The offline router still takes them all, as it has no limit
        val zonesOn = prefs.b(PreferenceKeys.AVOIDZONES, false)
        val zones = ArrayList<Zones.Zone>()
        if (zonesOn) {
            for (z in Zones.near(Zones.all(ctx), listOfNotNull(from, to) + via.map { it.pos })) {
                if ((from != null && Zones.inside(z, from)) || (to != null && Zones.inside(z, to))) continue
                if (z.maxLat - z.minLat > 1.2 || z.maxLon - z.minLon > 1.8) continue
                zones += z
                rings.addAll(z.rings)
            }
        }
        zonesToAvoid = zones
        TomTomRest.avoidRects = rects.take(10)
        // a lorry: every route source plans for its size and weight (Vehicle)
        Vehicle.load(prefs)
        Vehicle.avoidMotorways = avoidMw
        OfflineRouter.exclude = rings
        TomTomRest.avoid = listOfNotNull(
            if (prefs.b(PreferenceKeys.AVOID_TOLL, false)) "tollRoads" else null,
            if (avoidMw) "motorways" else null,
            if (prefs.b(PreferenceKeys.AVOID_FERRY, false)) "ferries" else null,
            if (prefs.b(PreferenceKeys.AVOID_TRAIN, false)) "carTrains" else null,
            if (prefs.b(PreferenceKeys.AVOID_UNPAVED, true)) "unpavedRoads" else null,
            if (zonesOn) "lowEmissionZones" else null,
        )
        Vehicle.avoid = TomTomRest.avoid
        // electric: TomTom's eco route for an electric car uses the least battery, from how much the car uses at different speeds
        // (not for a lorry: its own weight is sent already)
        TomTomRest.evParams = if (isEv && !Vehicle.lorry) {
            val batt = evBatteryKwh()
            val now = batt * evNowPct().coerceIn(5, 100) / 100.0
            EvModel.tomTom(EvModel.params(prefs.s(PreferenceKeys.EV_SAMPLES, ""), evKwhPerKm(), evBatteryKwh()), Weather.shared?.tempC, now, batt)
        } else ""
        // tolls avoided only in chosen countries (when "Avoid toll roads" itself is off)
        TomTomRest.offerNoToll = prefs.b(PreferenceKeys.OFFER_NO_TOLL, true) && !prefs.b(PreferenceKeys.AVOID_TOLL, false)
        TomTomRest.tollCountries = if (prefs.b(PreferenceKeys.AVOID_TOLL, false)) emptySet()
            else prefs.s(PreferenceKeys.AVOID_TOLL_COUNTRIES, "").split(',').map { it.trim().uppercase() }.filter { it.length == 2 }.toSet()
    }

    /**
     * The "Your places" and "Your tracks" shortcuts (GitHub #164): your saved places (with their group) or your GPX tracks, in the
     * same list as a nearby search, nearest first. A track is marked so a tap shows it (or drives it, on the car screen).
     */
    /**
     * [kind] "places" or "tracks" (the top: folders first, then what's in no folder), or "places:Folder" / "tracks:Folder" (one
     * folder's contents). Nearest first. A folder is a row whose place's web is "folder:" + its name (GitHub bijindas).
     */
    private fun listMine(kind: String) {
        val here = fix?.pos ?: map.center()
        val tracks = kind.startsWith("tracks")
        val folder = kind.substringAfter(':', "").takeIf { kind.contains(':') }
        nearbyGen++; nearbyKind = kind; nearbyBusy = true; nearby = emptyList()
        scope.launch {
            val list = withContext(Dispatchers.IO) {
                try {
                    // (each thing with its folder, "" for none)
                    val all: List<Pair<Nearby, String>> = if (tracks) GpxStore.tracksNow(ctx).mapNotNull { t ->
                        val s = t.start ?: return@mapNotNull null
                        Nearby(Place(t.name, L.t("GPX track"), s, "gpx:" + t.id), here?.let { Geo.dist(it, s) } ?: 0.0, Geo.fmtDist(t.len, imperial)) to t.group
                    } else {
                        val mine = places.customs()
                        val favs = places.favourites().filter { f -> mine.none { Geo.dist(it.place.pos, f.pos) < 60 } }
                        mine.map { cp -> Nearby(cp.place.copy(name = cp.label), here?.let { Geo.dist(it, cp.place.pos) } ?: 0.0, "") to cp.group } +
                            favs.map { f -> Nearby(f, here?.let { Geo.dist(it, f.pos) } ?: 0.0, "") to "" }
                    }
                    // nearest first; A–Z when there's no position yet, and the folders always A–Z (GitHub #261)
                    val collator = java.text.Collator.getInstance(L.locale)
                    val order: Comparator<Nearby> = if (here != null) compareBy<Nearby> { it.dist } else Comparator<Nearby> { a, b -> collator.compare(a.place.name, b.place.name) }
                    if (folder != null) all.filter { it.second == folder }.map { it.first }.sortedWith(order)
                    else {
                        val folders = all.map { it.second }.filter { it.isNotBlank() }.distinct().map { g ->
                            val n = all.count { it.second == g }
                            Nearby(Place(g, "", here ?: LL(0.0, 0.0), "folder:$g"), -1.0,
                                if (tracks) (if (n == 1) L.t("1 track") else L.t("{0} tracks", n)) else (if (n == 1) L.t("1 place") else L.t("{0} places", n)))
                        }
                        folders.sortedWith { a, b -> collator.compare(a.place.name, b.place.name) } + all.filter { it.second.isBlank() }.map { it.first }.sortedWith(order)
                    }
                } catch (e: Exception) { emptyList() }
            }
            if (nearbyKind != kind) return@launch
            nearbyBusy = false
            if (list.isEmpty()) {
                nearbyKind = null
                toast(L.t(if (tracks) "No tracks yet." else "No saved places yet."), 3500)
            } else nearby = list
        }
    }

    // ---- GPX tracks (GitHub #153) ----
    /** The track shown on the map (Settings › Places & trips › GPX tracks › Show), with its card. */
    var shownTrack by mutableStateOf<GpxTrack?>(null)
    /** The track being driven. */
    var drivingTrack by mutableStateOf<GpxTrack?>(null)
    /** Points along the track the route goes through (silently), and how many of them you've been past. */
    private var trackVia: List<LL> = emptyList()
    private var trackPassed = 0
    /** The points among them that only keep a route close to the track ([hugTrack]): the offline planner, which takes 20 at most, goes without. */
    private var trackExtra: Set<LL> = emptySet()
    private fun offlineVia(v: List<LL>) = if (trackExtra.isEmpty()) v else v.filter { it !in trackExtra }

    /**
     * More points to go through where a route through [vias] would leave the track (#845: a point every few kilometres left room for short
     * cuts between them). Asks for the route up to three times, for a few seconds at most, and keeps what brought it closer without
     * sending you round in circles for a stretch the online map has no road for. Background threads only.
     */
    private fun hugTrack(line: List<LL>, from: LL, vias: List<LL>): List<LL> {
        val until = android.os.SystemClock.elapsedRealtime() + 6_000L
        var best = vias
        try {
            fun ask(v: List<LL>) = routesFrom(from, line.last(), false, 0L, v, -1.0, true).firstOrNull()
            var r = ask(best) ?: return vias
            for (go in 1..3) {
                val off = GpxStore.strays(line, r.pts)
                if (off.isEmpty() || android.os.SystemClock.elapsedRealtime() > until) break
                val more = GpxStore.withMore(line, best, off)
                if (more.size > 100 || more.size == best.size) break
                val next = ask(more) ?: break
                val left = GpxStore.strays(line, next.pts).size
                if (left >= off.size || next.len > r.len + off.size * 3_000.0) break
                best = more; r = next
            }
        } catch (e: kotlinx.coroutines.CancellationException) { throw e } catch (e: Exception) { }
        return best
    }
    /** Off the track, with "If you leave the track" on "Show the way back" (#885): the turn card's place shows this. Null: on the track. */
    var offTrack by mutableStateOf<OffTrack?>(null)
        private set
    // (been on the track since setting off, where along it, and how many positions in a row were off it)
    private var trackJoined = false
    private var trackIdx = 0
    private var trackOff = 0

    private fun trackBackOver() {
        trackJoined = false; trackIdx = 0; trackOff = 0
        if (offTrack != null) { offTrack = null; map.wayBack(null, null) }
    }

    /**
     * Driving a track with "Show the way back" on: true while you're away from it, when no new route is to be looked for. On the way to its
     * start, and once you're back on it, the route is looked after as always (it goes on along the track from there).
     */
    private fun keepsToTrack(p: Fix, onRoute: Boolean, reliable: Boolean, newFix: Boolean): Boolean {
        val line = drivingTrack?.pts
        if (line == null || prefs.s(PreferenceKeys.GPX_LEFT, "route") != "back") { trackBackOver(); return false }
        if (!newFix || !reliable) return offTrack != null
        val n = TrackKeeper.nearest(line, p.pos, trackIdx) ?: return false
        val near = n.dist < TrackKeeper.BACK + p.acc.coerceIn(0.0, 20.0)
        if (near || onRoute) {
            if (near) { trackJoined = true; trackIdx = n.index }
            trackOff = 0
            if (offTrack != null) {
                // (what you cut off is behind you now, so the route goes on from here)
                trackPassed = maxOf(trackPassed, TrackKeeper.passed(line, trackVia, n.index))
                offTrack = null; map.wayBack(null, null)
            }
            return false
        }
        if (!trackJoined) return false
        if (offTrack == null && (n.dist < TrackKeeper.OFF + p.acc.coerceIn(0.0, 20.0) || ++trackOff < 2)) return true
        val first = offTrack == null
        // (standing still the heading means nothing: the side stays as it was)
        val left = if (p.speed < 1.0 && !first) offTrack!!.left else TrackKeeper.onLeft(p.pos, p.heading, n.point)
        offTrack = OffTrack(n.dist, left, n.point)
        map.wayBack(p.pos, n.point)
        if (first) speak(L.voiced { L.t("Off the track") + ". " + L.t("{0} to the nearest point", Geo.spoken(n.dist, imperial)) + ". " + L.t(if (left) "On the left" else "On the right") }, true)
        return true
    }

    /** Your stops and the track's points still ahead, in the order you come to them: what every route request goes through. */
    fun routeVia(): List<LL> {
        val stops = via.map { it.pos }
        if (trackVia.isEmpty()) return stops
        if (stops.isEmpty()) return trackVia.drop(trackPassed.coerceAtMost(trackVia.size))
        val line = trackLine()
        return GpxStore.withStops(line, stops, trackVia.drop(trackPassed.coerceAtMost(trackVia.size)), fix?.pos, trackAt(line))
    }
    /** The line being followed: the whole track, or the points of one of your own routes. */
    private fun trackLine(): List<LL> = drivingTrack?.pts?.takeIf { it.size >= 2 } ?: trackVia
    private fun trackAt(line: List<LL>): Int = trackVia.getOrNull(trackPassed - 1)?.let { GpxStore.along(line, it) } ?: 0

    fun showTrack(id: String) {
        scope.launch {
            val t = withContext(Dispatchers.IO) { GpxStore.read(ctx, id) }
            if (t == null || t.pts.size < 2) { toast(L.t("Couldn't read that track"), 3500); return@launch }
            shownTrack = t
            map.setTrack(t.pts); trackPins(t)
            following = false
            fitMap(t.pts, panel = false)
        }
    }

    /** The stops saved in a GPX file, as numbered pins (#710). */
    private fun trackPins(t: GpxTrack?) = map.setTrackPins(t?.stops?.map { it.pos to it.name } ?: emptyList())

    /** To a stop of the track on the map, by the usual roads (#924). */
    fun goToTrackStop(s: GpxStop) { closeTrack(); startRoute(Place(s.name, "", s.pos)) }
    fun closeTrack() {
        shownTrack = null
        map.setTrack(drivingTrack?.pts ?: emptyList(), faint = drivingTrack != null); trackPins(drivingTrack)
        if (route == null) recenter()
    }

    /**
     * Drives a GPX track: a route to its end that goes through points along it, with the usual spoken turns. Started on the
     * track (within 300 m of it) it carries on from there; away from it, it goes to the track's start first. With [join], a point on
     * the track (one of its stops), it goes there and follows the rest (JoCarBin #924).
     */
    fun driveTrack(id: String, join: LL? = null) {
        scope.launch {
            val t = withContext(Dispatchers.IO) { GpxStore.read(ctx, id) } ?: shownTrack?.takeIf { it.id == id }
            if (t == null || t.pts.size < 2) { toast(L.t("Couldn't read that track"), 3500); return@launch }
            val here = fix?.pos ?: map.center()
            var pts = GpxStore.viaPoints(t.pts)
            var line = t.pts
            if (join != null) {
                val at = t.pts.indices.minByOrNull { Geo.dist(t.pts[it], join) } ?: 0
                line = t.pts.drop(at)
                val rest = pts.filter { v -> t.pts.indexOf(v) > at + 3 }
                pts = if (line.size < 3) emptyList() else if (here != null && Geo.dist(line.first(), here) < 300.0) rest else listOf(line.first()) + rest
            } else if (here != null) {
                var bi = 0; var bd = Double.MAX_VALUE
                for ((i, q) in t.pts.withIndex()) { val d = Geo.dist(q, here); if (d < bd) { bd = d; bi = i } }
                if (bd < 300.0) line = t.pts.drop(bi)
                pts = if (bd < 300.0) pts.filter { v -> t.pts.indexOf(v) > bi + 3 }
                else if (Geo.dist(t.pts.first(), here) > 300.0) listOf(t.pts.first()) + pts else pts
            }
            var extra = emptySet<LL>()
            if (here != null && hasOnline && online() && line.size > 2) {
                busy = true
                val plan = planGen
                syncRoutePrefs(here, t.pts.last())
                val base = pts
                val hug = withContext(Dispatchers.IO) { hugTrack(line, here, base) }
                // (another trip was picked in the meantime)
                if (plan != planGen) return@launch
                busy = false
                extra = hug.toHashSet().apply { removeAll(base.toHashSet()) }; pts = hug
            }
            via = emptyList()
            trackBackOver()
            trackVia = pts; trackPassed = 0; trackExtra = extra
            drivingTrack = t; shownTrack = null
            map.setTrack(t.pts, faint = true); trackPins(t)
            startRoute(Place(t.name, L.t("End of the track"), t.pts.last()), fromTrack = true)
        }
    }

    // ---- your own routes (Settings › Places & trips › My routes, igalshe-ai #321) ----
    /** Routes along your saved routes that fit a trip from [from] to [to] (at most two), each marked with its name. Off the main thread. */
    private fun myRoutesFor(from: LL, to: LL, departMs: Long): List<Route> {
        val out = ArrayList<Route>()
        for (m in try { MyRoutes.matching(ctx, from, to) } catch (e: Exception) { emptyList() }) {
            try {
                val full = MyRoutes.read(ctx, m.id) ?: continue
                val vp = MyRoutes.viaPoints(full.pts)
                val r = netRoutes(from, to, false, departMs, vp).firstOrNull() ?: continue
                r.mine = m.name; r.mineId = m.id; r.mineVia = vp
                out += r
            } catch (e: kotlinx.coroutines.CancellationException) { throw e } catch (e: Exception) { }
        }
        return out
    }

    /** Your saved route being driven now ("" for none): rerouting keeps to it, and the arrival card doesn't offer to save it again. */
    private var drivingMine = ""
    /** Where you went on this route (about every 20 m), for "Save as my route" when you arrive. */
    private var drivenPts = ArrayList<LL>()
    private var drivenStartMin = 0
    private var drivenFromName = ""

    /** The drive just finished, ready to save as one of your routes from the arrival card (null: nothing to save). */
    class FinishedDrive(val toName: String, val pts: List<LL>, val minute: Int, val suggested: String)
    var finishedDrive by mutableStateOf<FinishedDrive?>(null)
        private set

    /** Arrived at a saved address that is only kept roughly ([HereSearch.keep]): the arrival card offers to keep the spot you stopped at instead. */
    class ExactSpot(val name: String, val kept: Place, val at: LL)
    var exactSpot by mutableStateOf<ExactSpot?>(null)
        private set
    /** The exact spot was saved, for the arrival card to say so. */
    var exactSaved by mutableStateOf(false)
        private set
    private fun spotFor(d: Place?): ExactSpot? {
        exactSaved = false
        val f = fix ?: return null
        // (really there, by the GPS: not a demo drive, and not parked streets away)
        if (d == null || simMode != 0 || startFrom != null || Geo.dist(f.pos, d.pos) > 150.0) return null
        // (it may have been set off to under the name Home or one of your own)
        val k = HereSearch.keep(d) ?: return null
        val saved = listOfNotNull(places.slot("home"), places.slot("work")) + places.customs().map { it.place } + places.favourites()
        val own = if (HereSearch.kept(k) != null) k else saved.firstOrNull { it.pos == k.pos && HereSearch.kept(it) != null && (it.name == k.name || it.name == k.sub) } ?: return null
        return ExactSpot(places.approxName(own) ?: return null, own, f.pos)
    }
    /** "Save this exact spot?" on the arrival card: where you have stopped, from the GPS. */
    fun saveExactSpot() {
        val s = exactSpot ?: return
        if (exactSaved) return
        // (parked a few metres further on since the card came up)
        val at = fix?.takeIf { it.speed < 1.5 && Geo.dist(it.pos, s.at) < 100.0 }?.pos ?: s.at
        places.setExact(s.kept, at)
        exactSaved = true
    }

    private fun noteDriven(p: LL) {
        if (navStartMs <= 0L || previewing || route == null || simMode != 0) return
        val last = drivenPts.lastOrNull()
        if ((last == null || Geo.dist(last, p) >= 20.0) && drivenPts.size < 8000) drivenPts.add(p)
    }

    private fun startDriven() {
        drivenPts = ArrayList(); fix?.pos?.let { drivenPts.add(it) }
        val cal = java.util.Calendar.getInstance()
        drivenStartMin = cal.get(java.util.Calendar.HOUR_OF_DAY) * 60 + cal.get(java.util.Calendar.MINUTE)
        val here = fix?.pos
        val home = places.slot("home"); val work = places.slot("work")
        drivenFromName = when {
            here != null && home != null && Geo.dist(here, home.pos) < 300.0 -> L.t("Home")
            here != null && work != null && Geo.dist(here, work.pos) < 300.0 -> L.t("Work")
            else -> onRoad
        }
        drivingMine = route?.mine ?: ""
        // your route: the reroutes go through what's left of it, as when driving a GPX track (and no "faster route" prompts)
        val r = route
        if (r != null && r.mine.isNotBlank() && drivingTrack == null) { trackVia = r.mineVia; trackPassed = 0; trackExtra = emptySet() }
        else if (drivingTrack == null) { trackVia = emptyList(); trackPassed = 0; trackExtra = emptySet() }
    }

    /** Arrived: the drive is kept for the arrival card's "Save as my route" (not a demo drive, nor one of your routes already). */
    private fun finishDriven(toName: String) {
        val pts = drivenPts
        var len = 0.0
        for (i in 1 until pts.size) len += Geo.dist(pts[i - 1], pts[i])
        finishedDrive = if (simMode == 0 && drivingMine.isBlank() && len > 500.0) {
            val base = if (drivenFromName.isNotBlank() && drivenFromName != toName) "$drivenFromName → $toName" else toName
            // a second route for the same trip gets the time of day, so the two can be told apart
            val same = try { pts.firstOrNull()?.let { a -> MyRoutes.matching(ctx, a, pts.last(), 5) }.orEmpty() } catch (e: Exception) { emptyList() }
            val part = when (drivenStartMin / 60) { in 5..10 -> L.t("morning"); in 11..16 -> L.t("afternoon"); in 17..21 -> L.t("evening"); else -> L.t("night") }
            FinishedDrive(toName, ArrayList(pts), drivenStartMin, if (same.isNotEmpty()) "$base ($part)" else base)
        } else null
        drivingMine = ""
    }

    /** Saves the drive just finished as one of your routes, called [name]. */
    fun saveMyRoute(name: String) {
        val d = finishedDrive ?: return
        finishedDrive = null
        scope.launch {
            val r = withContext(Dispatchers.IO) { try { MyRoutes.save(ctx, name, d.toName, d.pts, d.minute) } catch (e: Exception) { null } }
            toast(if (r != null) L.t("Saved to My routes: offered next time you go there") else L.t("Couldn't save that route"), 4000)
        }
    }

    /** The name suggested for saving a trip from the Trip log as one of your routes: "Home → Work", or just where it went. */
    suspend fun tripRouteName(t: Trip): String {
        val home = places.slot("home"); val work = places.slot("work")
        val homeW = L.t("Home"); val workW = L.t("Work")
        return withContext(Dispatchers.IO) {
            val from = TripRoutes.read(ctx, t.start).firstOrNull()
            val fromName = when {
                from != null && home != null && Geo.dist(from, home.pos) < 300.0 -> homeW
                from != null && work != null && Geo.dist(from, work.pos) < 300.0 -> workW
                else -> ""
            }
            if (fromName.isNotBlank() && fromName != t.to) "$fromName → ${t.to}" else t.to.ifBlank { "My route" }
        }
    }

    /** Saves a trip from the Trip log as one of your routes, called [name] ([done] when it has been, to refresh the list). */
    fun saveTripRoute(t: Trip, name: String, done: () -> Unit) {
        scope.launch {
            val r = withContext(Dispatchers.IO) {
                try {
                    val cal = java.util.Calendar.getInstance().apply { timeInMillis = t.start }
                    MyRoutes.save(ctx, name, t.to, TripRoutes.read(ctx, t.start), cal.get(java.util.Calendar.HOUR_OF_DAY) * 60 + cal.get(java.util.Calendar.MINUTE))
                        ?.also { TripRoutes.markSaved(ctx, t.start) }
                } catch (e: Exception) { null }
            }
            toast(if (r != null) L.t("Saved to My routes: offered next time you go there") else L.t("Couldn't save that route"), 4000)
            done()
        }
    }

    /** Shows one of your saved routes on the map (Settings › My routes › Show). */
    fun showMyRoute(id: String) {
        scope.launch {
            val r = withContext(Dispatchers.IO) { MyRoutes.read(ctx, id) } ?: return@launch
            if (r.pts.size < 2) return@launch
            shownTrack = GpxTrack("mine-" + r.id, r.name, r.len, r.at, r.pts, "", r.pts.first())
            map.setTrack(r.pts)
            following = false
            fitMap(r.pts, panel = false)
        }
    }

    private fun stopTrackDrive() {
        trackBackOver()
        if (drivingTrack == null && trackVia.isEmpty()) return
        drivingTrack = null; trackVia = emptyList(); trackPassed = 0; trackExtra = emptySet()
        map.setTrack(shownTrack?.pts ?: emptyList()); trackPins(shownTrack)
    }

    /** The street [p] is on, from its address ("28 Acacia Avenue"), or null when it isn't an address. */
    private fun streetName(p: Place): String? = (if (ContactPlaces.isContact(p)) p.web.removePrefix(ContactPlaces.MARK) else p.name).let { Overpass.streetOf(it) ?: Overpass.streetOf(it.substringBefore(',')) }

    /** The house HERE has for a kept address ([HereSearch.keep]), also when it goes by the name Home or one of your own; null for any other place. */
    private fun hereAgain(to: Place): Place? {
        if (!HereSearch.on() || HereSearch.from(to)) return null
        streetHere[to]?.let { return it }
        val a = HereSearch.kept(to) ?: (listOfNotNull(places.slot("home"), places.slot("work")) + places.customs().map { it.place } + places.favourites())
            .firstOrNull { it.pos == to.pos && (it.name == to.name || it.name == to.sub) }?.let { HereSearch.kept(it) }
            ?: places.customs().firstOrNull { it.place.pos == to.pos && it.label == to.name }?.let { HereSearch.kept(it.place) } ?: return null
        return HereSearch.again(to, a, countryCode())?.also { if (streetHere.size > 50) streetHere.clear(); streetHere[to] = it }
    }
    private val streetHere = java.util.concurrent.ConcurrentHashMap<Place, Place>()
    /** [p] with its route ending at [at]. A kept address going to the house HERE gave becomes that one, with its credit, so it isn't kept either. */
    private fun endingAt(p: Place, at: LL): Place = if (at == p.pos) p else streetHere[p]?.takeIf { it.pos == at }?.let { h ->
        p.copy(sub = listOf(p.sub.split(", ").filter { it != L.t("Approximate") }.joinToString(", "), HereSearch.CREDIT).filter { it.isNotBlank() }.joinToString(" · "), pos = at, web = h.web, onStreet = true, pinPos = h.pinPos).also { HereSearch.pair(it, p) }
    } ?: p.copy(pos = at).also { ArrivalSide.note(at, ArrivalSide.houseAt(p.pos)) }

    /** Where a route to [to] should end: for a house address, the nearest point on the street it's on (see [StreetEnds]). */
    private fun streetTarget(to: Place): LL {
        if (to.web.startsWith("gpx:")) return to.pos
        hereAgain(to)?.let { return it.pos }
        val street = streetName(to) ?: return to.pos
        val key = streetKey(to)
        streetFound[key]?.let { return it }
        val map = StreetEnds.around(ctx, to.pos)
        val own = map?.let { StreetEnds.on(to.pos, street, it.named) }
        val out = when {
            // (an entrance TomTom gave is kept when it is on the right street: it knows which side of the house the door is)
            own != null -> if (to.onStreet && own.metres < 25.0) to.pos else own.at
            to.onStreet -> to.pos
            // not in the map's tiles under that name: OpenStreetMap is asked, as before
            hasOnline && (try { online() } catch (e: Exception) { false }) -> Overpass.nearestOnStreet(to.pos, street, 400) ?: return to.pos
            map == null -> return to.pos
            else -> to.pos
        }
        if (streetFound.size > 200) streetFound.clear()
        streetFound[key] = out
        return out
    }

    /**
     * Where a trip from [from] should start: at a place whose address is known (home, work, your places, somewhere you've just been), on
     * the street it's on, not the road behind it. Only while standing or creeping off a drive; otherwise the road you're on is the one.
     */
    private fun streetStart(from: LL): LL {
        val f = fix ?: return from
        if (f.speed > 4.0 || Geo.dist(f.pos, from) > 30.0) return from
        val at = (listOfNotNull(places.slot("home"), places.slot("work")) + places.customs().map { it.place } + places.recents()).filter { Geo.dist(it.pos, from) < 80.0 && streetName(it) != null }
            .minByOrNull { Geo.dist(it.pos, from) } ?: return from
        val map = StreetEnds.around(ctx, from) ?: return from
        return StreetEnds.start(from, streetName(at) ?: return from, map.named, map.roads) ?: from
    }
    /** Street points already looked up (by address), so picking one again, or one looked up while the results showed, is instant. */
    private val streetFound = java.util.concurrent.ConcurrentHashMap<String, LL>()
    private fun streetKey(p: Place) = p.name.lowercase() + "@" + Math.round(p.pos.lat * 1e4) + "," + Math.round(p.pos.lon * 1e4)
    private var streetPrefetch: kotlinx.coroutines.Job? = null
    /**
     * While search results are on screen: the street of the first two house addresses is looked up already (once typing has
     * stopped for a moment), so the route to the one you pick doesn't wait for it.
     */
    private fun prefetchStreets(list: List<Place>) {
        streetPrefetch?.cancel()
        val todo = list.filter { (it.addressKey.isNotEmpty() || ContactPlaces.isContact(it) && streetName(it) != null) && !it.web.startsWith("gpx:") && HereSearch.kept(it) == null && !streetFound.containsKey(streetKey(it)) }.take(2)
        if (todo.isEmpty()) return
        streetPrefetch = scope.launch(Dispatchers.IO) {
            delay(700)
            for (p in todo) { if (coroutineContext[Job]?.isActive == false) break; try { streetTarget(p) } catch (e: Exception) { } }
        }
    }
    /** How long the last route took to plan, for the problem report: "street 0.0 s, routes 1.8 s". */
    @Volatile private var lastPlanTiming = ""

    /**
     * The route choice for a destination a voice assistant sent ("Hey Google, navigate to …"): it waits for a tap on Start instead of
     * counting down, so the other routes can be looked at (hands-free there's no time to tap before the countdown ended and the first
     * route started by itself). Set by [voiceAsked] for the next route planned, cleared when navigation begins or the route ends.
     */
    var voiceHold by mutableStateOf(false)
        private set
    /** Android Auto: the route choice showing is the trip saved on the phone ([SavedTrip]); it waits for a tap, like [voiceHold]. */
    var savedOffer by mutableStateOf(false)
        private set
    private var savedOffered = 0L
    private var savedTries = 0
    private var savedTryAt = 0L

    /** The phone's "Save for Android Auto" (40percentgit, #607): the planned trip is kept for the car screen, and nothing runs meanwhile. */
    fun saveForCar() {
        val d = dest ?: return
        if (!keepable(d, via)) return
        SavedTrip.save(prefs, HereSearch.keep(d) ?: return, HereSearch.keep(via) ?: return, route?.let { com.headunit.launcher.ui.viaOf(it) }.orEmpty())
        endRoute()
        clearStartFrom()
        toast(L.t("Saved for Android Auto") + ": " + d.name, 3500)
    }

    /** The offer has been answered (or another place chosen): it isn't shown again until Android Auto next connects. */
    private fun savedDone() {
        if (savedOffer && previewing) savedOffered = SavedTrip.get(prefs)?.at ?: 0L
        savedOffer = false; savedTries = 0
    }

    /** The phone's card for the saved trip, tapped: its route choice again. */
    fun openSaved() {
        val t = SavedTrip.get(prefs) ?: return
        via = t.stops
        startRoute(t.dest, keepVia = true, preferVia = t.road)
    }

    /** Android Auto: shows the trip saved on the phone once the car screen knows where it is, once each time it connects. */
    private fun offerSaved() {
        if (!isCar || fix == null || route != null || busy || arrival != null) return
        val t = SavedTrip.get(prefs) ?: return
        val now = android.os.SystemClock.elapsedRealtime()
        // (no signal in the garage: a couple more goes)
        if (t.at == savedOffered || now < savedTryAt) return
        if (++savedTries > 4) { savedOffered = t.at; return }
        savedTryAt = now + 30_000L
        via = t.stops
        startRoute(t.dest, keepVia = true, preferVia = t.road, saved = t.at)
    }
    /** How many changed trips are worked out online while Your trip is open. */
    private val SKETCH_MOST = 25
    private var voiceAskedAt = 0L
    /** A voice assistant has just sent a destination: the route planned for it next is held for a tap. */
    fun voiceAsked() { voiceAskedAt = android.os.SystemClock.elapsedRealtime() }

    /** Counts the routes planned: a slower, older plan (or reroute) that comes back after a newer one is dropped. */
    @Volatile private var planGen = 0L

    /** [stay]: a try again after no signal, which stays on the eco route or off it as the first try would have ([EcoPolicy.stay]).
     *  [join]: following the other screen onto its trip ([RouteSync]), not started by the driver here. */
    fun startRoute(to: Place, departInMin: Int = 0, keepVia: Boolean = false, startNow: Boolean = false, preferVia: String = "", fromTrack: Boolean = false, saved: Long = 0L,
                   stay: Boolean? = null, join: Boolean = false) {
        lastKept = keepLastNext; keepLastNext = false; lastSame = startNow && route != null && !previewing
        if (saved > 0L) { voiceHold = true; savedOffer = true } else if (!keepVia) savedDone()
        // (a re-plan of the same trip keeps what it was; a new destination is held only when it came from an assistant a moment ago)
        if (!keepVia) { voiceHold = voiceAskedAt > 0L && android.os.SystemClock.elapsedRealtime() - voiceAskedAt < 60_000L && !startNow && !prefs.b(PreferenceKeys.VOICE_AUTO_START, false); voiceAskedAt = 0L }
        // (a drive somewhere ends any walk you're on, and a new destination starts on Drive: a re-plan of the same trip keeps
        // Walk or Cycle, so it never switches back to driving and starts the countdown by itself)
        endWalk(); walkDone = null; if (!keepVia) { resetTripMode(); planOnly = false }
        // a GPX track picked from the search (on the car screen, say): drive it rather than to its start
        if (to.web.startsWith("gpx:")) { driveTrack(to.web.removePrefix("gpx:")); return }
        // Changing stops during a live trip keeps its completed share; a genuinely new destination starts at zero.
        val progressBase = if (startNow && route != null && !previewing) routeFrac else 0f
        // (and stays on the eco route when that's the one being driven, now or before a restart, or when Eco was only just switched on; and off it when another one was picked)
        // (the trip on the "Resume trip" card)
        if (to === resume) loadEcoBefore()
        val stayEco = stay ?: EcoPolicy.stay(startNow && !previewing && route != null, ecoTrip, ecoOn, ecoPlanned, ecoBefore)
        ecoBefore = null; ecoPlanned = ecoOn
        // (a new destination ends driving a GPX track; re-planning the same trip keeps it)
        if (!fromTrack && !keepVia) stopTrackDrive()
        syncRoutePrefs(fix?.pos ?: map.center(), to.pos, newTrip = !keepVia)
        resume = null
        if (!keepVia) via = emptyList()
        // (whatever an earlier trip was asking or fetching ends with it)
        roadAsk?.answer?.complete(false); roadGet?.stop = true
        if (!hasOnline && !OfflineRouter.installed(ctx) && !roadsFor(listOfNotNull(fix?.pos ?: map.center(), to.pos))) { cantPlan(); return }
        val here = fix?.pos ?: map.center() ?: return
        if (fix == null) toast(L.t("No GPS fix yet: routing from the map centre. Use the demo drive to simulate."), 5000)
        busy = true
        // (a second destination picked while the first is still being planned: only the newest is shown, whichever answer comes last)
        val plan = ++planGen
        scope.launch {
            try {
                val departMs = if (departInMin > 0) System.currentTimeMillis() + departInMin * 60_000L else 0L
                var usedOffline = false
                // a house address: the route ends on the street the house is on, not whichever road is nearest the middle of its plot
                // (3 s at most: the lookup could take 10 s or more when the map server was slow, and the route waited for it. If
                // it's slow, the route goes to the address as found and the lookup finishes by itself in the background)
                val t0 = android.os.SystemClock.elapsedRealtime()
                val look = scope.async(Dispatchers.IO) { try { streetTarget(to) } catch (e: Exception) { to.pos } }
                val lookFrom = scope.async(Dispatchers.IO) { try { streetStart(here) } catch (e: Exception) { here } }
                val stops0 = via
                val lookVia = scope.async(Dispatchers.IO) { stops0.map { v -> val at = try { streetTarget(v) } catch (e: Exception) { v.pos }; endingAt(v, at) } }
                // (usually already looked up while the search results showed, or on the device; 2.5 s at most for all of it otherwise)
                val until = t0 + 2500L
                suspend fun <T> soon(d: kotlinx.coroutines.Deferred<T>): T? = if (d.isCompleted) d.await() else
                    kotlinx.coroutines.withTimeoutOrNull((until - android.os.SystemClock.elapsedRealtime()).coerceAtLeast(1L)) { d.await() }
                val target = soon(look) ?: to.pos
                val from = soon(lookFrom) ?: here
                soon(lookVia)?.let { if (it != stops0 && plan == planGen && via === stops0) via = it }
                val t1 = android.os.SystemClock.elapsedRealtime()
                var rs = withContext(Dispatchers.IO) {
                    // no key and not in a downloaded area: the roads this trip needs, from the app's own storage
                    roadRoutes(from, target, routeVia(), -1.0, to.name, !startNow) { plan == planGen }?.let { usedOffline = true; return@withContext it }
                    val haveOffline = OfflineRouter.installed(ctx)
                    // the free version on Play plans routes from the downloaded country pack (no route service): say what's needed
                    if (Plus.free && !haveOffline) throw IllegalStateException(L.t("download your country in Settings › Offline maps first (the free version plans routes from it), or get Horizon Plus"))
                    // (Plus, where there are no road files yet, and Google Play before Plus is on sale)
                    if (BuildConfig.STORE == "play" && !hasOnline && !haveOffline) throw IllegalStateException(L.t("download your area in Settings › Offline maps first"))
                    // no TomTom key and nothing downloaded: say how to get routes (with the box to paste the key)
                    if (!hasOnline && !haveOffline && !Plus.offered) { askTomTomKey = true; throw IllegalStateException(L.t("Online routes need your API key")) }
                    if (haveOffline && (!hasOnline || !online())) { usedOffline = true; offlineRoutes(from, target, routeVia(), others = !startNow) }
                    else try { netRoutes(from, target, true, departMs, routeVia(), simple = true, eco = ecoAlso()) }
                    catch (e: Exception) {
                        if (haveOffline && NavigationFallbackPolicy.shouldUseOffline(e)) { usedOffline = true; offlineRoutes(from, target, routeVia(), others = !startNow) } else throw e
                    }
                }
                if (plan != planGen) return@launch
                if (rs.isEmpty()) throw IllegalStateException("No route found")
                val t2 = android.os.SystemClock.elapsedRealtime()
                lastPlanTiming = String.format(java.util.Locale.US, "street %.1f s, routes %.1f s%s", (t1 - t0) / 1000.0, (t2 - t1) / 1000.0, (if (to.onStreet) " (entrance given)" else "") + (if (target != to.pos) ", end moved ${Geo.dist(target, to.pos).toInt()} m to its street" else "") + (if (from != here) ", start moved ${Geo.dist(from, here).toInt()} m to its street" else ""))
                // one of your own saved routes fits this trip (#321): planned through points along it, and put first
                val myMode = prefs.s(PreferenceKeys.MY_ROUTES, "offer")
                val mineRs = if (usedOffline || keepVia || fromTrack || via.isNotEmpty() || myMode == "off") emptyList()
                    else withContext(Dispatchers.IO) { myRoutesFor(from, target, departMs) }
                if (plan != planGen) return@launch
                val rsAll = mineRs + if (mineRs.size >= 2) rs.take(1) else rs
                // (electric: an eco route that saves no battery by our own estimate isn't offered)
                evUseStart(rsAll, plan)
                if (plan != planGen) return@launch
                ecoChoice = rsAll
                rs = EcoPolicy.first(EcoPolicy.three(if (isEv) EcoPolicy.worth(rsAll, evUse, evBatteryKwh()) else rsAll), evUse, evBatteryKwh())
                shortRoute = usedOffline && OfflineRouter.endsShort; shortTries = 0; shortStopAt = 0L
                if (shortRoute) toast(L.t("Your downloaded map ends before {0}: the route goes to the edge of it for now, and the rest is planned as soon as there's signal", to.name), 8000)
                // (with no key and a connection every route is planned on the device, so there's nothing to warn about: only with no signal, or
                // when the online routes should have answered and didn't)
                else if (usedOffline && !Plus.free && (hasOnline || !online())) toast(L.t("Offline route: no traffic or live data"), 4000)
                if (rs[0].steps.isEmpty()) toast(L.t("This key returned no turn instructions. Check it has TomTom Routing API access"), 6000)
                if (departInMin > 0 && !usedOffline && !departApplied) toast(L.t("Departure time not supported here: showing live traffic"), 4000)
                departMin = departInMin
                departAtMs = if (!usedOffline && departApplied) departMs else 0L
                if (to.name != "Dropped pin" && to.name != L.t("Dropped pin") && to.name != L.t("Your location")) places.addRecent(to)
                if (!keepVia) HereSearch.keep(to)?.let { habits.record(it) }
                loadRain(to, rs[0].time)
                loadRouteWeather(rs[0])
                fuelSuggestion = null
                clearLiveAlts()
                if (prefs.b(PreferenceKeys.SMARTFUEL, true)) suggestFuel(rs[0])
                clearNearby()
                results = emptyList()
                stopSim()
                if (TomTomRest.avoidDropped && !usedOffline) toast(L.t("Couldn't find a way round the areas you're avoiding, so the route goes through them"), 5000)
                // (with the street's point, so a reroute on the way ends there too)
                dest = endingAt(to, target); routes = rs; ecoTrip = stayEco
                // Save the full set of stops as soon as route planning succeeds: drivers may preview it repeatedly before setting off.
                rememberMultiStopJourney()
                clearRouteLimitIfNeeded()
                // a saved (or sent) route: the choice that goes the same way as before, when one does
                val before = if (preferVia.isBlank()) -1 else rs.indexOfFirst { com.headunit.launcher.ui.viaOf(it) == preferVia }
                active = if (stayEco != null) EcoPolicy.pick(rs, stayEco) else before.coerceAtLeast(0)
                routePicked = stayEco != null || before >= 0
                prediction = null; predictionAt = 0L
                updateRouteZones()
                said.clear(); offCount = 0; lastIdx = 0; trustProg = -1.0
                turn = null; eta = null; routeFracBase = progressBase.coerceIn(0f, 1f); routeFrac = routeFracBase
                map.setDest(to.pinPos)
                drawRoutes()
                following = false
                previewing = true
                // (with the pins, which can be a little way off the road)
                val allPts = rs.take(3).flatMap { r -> r.pts.filterIndexed { i, _ -> i % 8 == 0 } + r.pts.last() } + to.pinPos + via.map { it.pinPos }
                delay(350)
                if (plan != planGen) return@launch
                // a short fly-through along the new route first (not when stops change mid-drive)
                // (on long routes the fly-through has to load map tiles all along the way, which made the start of a trip stutter;
                // those go straight to the overview. It starts on for a fast phone only: a head unit stuttered through all of it)
                if (!startNow && prefs.b(PreferenceKeys.CINEMATIC, DeviceClass.quick()) && rs[0].len < 40_000.0) {
                    val r0 = rs[active.coerceIn(0, rs.size - 1)]
                    map.flyRoute(r0.pts, r0.cum, r0.len, 50.0) { if (previewing && routes === rs) fitMap(allPts) }
                } else fitMap(allPts)
                waitingFor = null; waitJob?.cancel()
                // changing stops while already driving carries straight on, without the route options in between
                // (and Settings › My routes › Start on it: straight onto your own route)
                if (startNow || (mineRs.isNotEmpty() && myMode == "start" && startFrom == null && !planOnly)) beginNavigation(join)
            } catch (e: Exception) {
                if (plan != planGen) return@launch
                if (e is RoadPieces.Stopped) { cancelWaiting(); return@launch }
                val m = e.message ?: ""
                if (m.contains("signal")) {
                    // the phone says it's connected, but the route services couldn't be reached (a weak signal out in the country,
                    // or the services being slow): "No signal" read as wrong there (GitHub #269). The real reason goes in the
                    // problem report (Connection problems)
                    toast(if (online()) L.t("Weak signal: the route service couldn't be reached. Trying again by itself…") + NetHealth.clockHint()
                        else L.t("No signal: this route will start by itself as soon as there is a connection"), 6000)
                    if (waitingFor !== to) waitForSignal(to, departInMin, keepVia, stayEco)
                } else if (m.contains("Valhalla")) {
                    // (the offline engine's own words mean nothing to anyone: they go in the problem report)
                    OfflineRouter.lastError = m.take(200)
                    toast(L.t("Route failed: {0}", L.t("No offline route")), 6000)
                } else toast(L.t("Route failed: {0}", m), 6000)
            } finally { if (plan == planGen) busy = false }
        }
    }

    fun selectRoute(i: Int, byDriver: Boolean = true) {
        if (i !in routes.indices) return
        if (byDriver) routePicked = true
        map.stopFly()
        active = i; lastIdx = 0
        updateRouteZones()
        drawRoutes()
        val r = routes[i]
        fitMap(r.pts.filterIndexed { n, _ -> n % 6 == 0 } + r.pts.last())
        // (the fuel stop is one along the chosen route, not the first one's)
        if (previewing && prefs.b(PreferenceKeys.SMARTFUEL, true)) { fuelSuggestion = null; suggestFuel(r) }
    }

    /** A name for the map strip of the current route: "Southampton → Bristol" style, from where you are to the destination. */
    fun offlineRouteName(): String {
        val to = dest?.name?.takeIf { it.isNotBlank() } ?: "destination"
        val from = onRoad.takeIf { it.isNotBlank() } ?: "here"
        return "$from → $to"
    }

    /**
     * Routes from the downloaded pack, with arrival times that allow for the usual traffic at this hour, or for how long the same
     * trip really took you before ([JourneyTimes]): there's no live traffic for them, and the roads' own speeds alone ran early.
     */
    private fun offlineRoutes(from: LL, to: LL, via: List<LL>, hd: Double = -1.0, others: Boolean = false): List<Route> {
        // (Settings > Traffic from > Horizon: these have no traffic of their own, so ours goes straight on)
        return withUsualTimes(OfflineRouter.routes(ctx, from, to, offlineVia(via), hd, others), to).also { rs -> if (HorizonTraffic.on(prefs)) for (r in rs) try { HorizonTraffic.colour(r) } catch (e: Exception) { } }
    }

    /** Whether a trip through [stops] can be planned from the small road files: no key, and no downloaded area has all of it. */
    private fun roadsFor(stops: List<LL>): Boolean = !hasOnline && RoadPieces.offered(stops) &&
        !(OfflineRouter.installed(ctx) && OfflineRouter.installedIds(ctx).isEmpty()) && OfflineRouter.areaFor(ctx, *stops.toTypedArray()) == null

    /** Whether trips from here use the small road files (for the switch in Settings). */
    fun roadsHere(): Boolean = !hasOnline && RoadPieces.offered(listOfNotNull(fix?.pos ?: map.center()))

    /** Asking before a big download on mobile data. (Screen state.) */
    class RoadAsk(val name: String, val mb: Long) { val answer = kotlinx.coroutines.CompletableDeferred<Boolean>() }
    var roadAsk by mutableStateOf<RoadAsk?>(null)
    /** A big download of roads going on, for the trip to [name]. (Screen state.) */
    class RoadGet(val name: String, val total: Long) {
        @Volatile var stop = false
        var done by mutableLongStateOf(0L)
        var secs by mutableIntStateOf(-1)
        var hidden by mutableStateOf(false)
    }
    var roadGet by mutableStateOf<RoadGet?>(null)

    /**
     * Routes from the small road files ([RoadPieces]), fetching what this trip still needs; null when they don't cover it (or don't
     * apply), so the usual ways are tried. A big download on mobile data asks first, or on the car's screen says where to allow it.
     */
    private suspend fun roadRoutes(from: LL, to: LL, via: List<LL>, hd: Double, name: String, others: Boolean, alive: () -> Boolean): List<Route>? {
        val stops = listOf(from) + offlineVia(via) + to
        if (!roadsFor(stops)) return null
        return try { roadRoutesNow(stops, hd, name, others, alive) } catch (e: IllegalStateException) { if (startDownloaded(from)) null else throw e }
            catch (e: RoadPieces.Stopped) { if (alive() && startDownloaded(from)) null else throw e }
    }

    /** A downloaded area has the start of the trip: it can still give a route as far as its edge. */
    private fun startDownloaded(from: LL) = OfflineRouter.installed(ctx) && OfflineRouter.areaFor(ctx, from) != null

    private suspend fun roadRoutesNow(stops: List<LL>, hd: Double, name: String, others: Boolean, alive: () -> Boolean): List<Route>? {
        val from = stops.first(); val to = stops.last(); val via = stops.subList(1, stops.size - 1)
        var why: Exception? = null
        for (wide in listOf(false, true)) {
            var need = try { RoadPieces.need(ctx, stops, wide) } catch (e: java.io.IOException) { throw IllegalStateException("no signal", e) } ?: return null
            // (the wider look is a second try: not worth a big download on mobile data, as there may just be no road near the place)
            if (wide && (need.missing.isEmpty() || need.bytes > RoadPieces.ASK_OVER && !RoadPieces.unmetered(ctx))) break
            try { fetchRoads(need, name, alive) } catch (e: RoadPieces.Renewed) {
                need = RoadPieces.need(ctx, stops, wide) ?: return null
                fetchRoads(need, name, alive)
            }
            try { return withUsualTimes(OfflineRouter.pieceRoutes(ctx, from, to, via, hd, others), to) } catch (e: Exception) { why = e }
        }
        throw why ?: IllegalStateException(L.t("No offline route"))
    }

    private suspend fun fetchRoads(need: RoadPieces.Need, name: String, alive: () -> Boolean) {
        if (need.missing.isNotEmpty() && !online()) throw IllegalStateException("no signal")
        val big = need.bytes > RoadPieces.ASK_OVER
        val mb = Math.round(need.bytes / 1e6)
        if (big && !RoadPieces.unmetered(ctx) && !prefs.b(PreferenceKeys.ROADS_MOBILE, false)) {
            if (isCar) throw IllegalStateException(L.t("This trip needs a {0} MB download. Start it on your phone, or turn on “{1}” in Settings › {2}", mb, L.t("Always download on mobile data"), L.t("Offline maps")))
            val a = RoadAsk(name, mb)
            roadAsk = a; busy = false
            try { if (!a.answer.await()) throw RoadPieces.Stopped() } finally { if (roadAsk === a) roadAsk = null }
            if (!alive()) throw RoadPieces.Stopped()
            busy = true
        }
        val g = RoadGet(name, need.bytes)
        if (big && !isCar) roadGet = g
        val t0 = android.os.SystemClock.elapsedRealtime()
        try {
            RoadPieces.fetch(ctx, need, { alive() && !g.stop }) { d ->
                g.done = d
                val ms = android.os.SystemClock.elapsedRealtime() - t0
                if (ms > 1500 && d > 0) g.secs = ((need.bytes - d) * ms / d / 1000).toInt()
            }
        } catch (e: RoadPieces.Full) { throw IllegalStateException(L.t("There isn't enough free space for the roads"), e) }
        catch (e: RoadPieces.Stopped) { throw e } catch (e: RoadPieces.Renewed) { throw e }
        catch (e: java.io.IOException) { throw IllegalStateException("no signal", e) }
        finally { if (roadGet === g) roadGet = null }
    }

    /** A new route on the way: what's on the device if it has the roads here, else the few it needs. Never asks while you drive. */
    private fun roadReroute(from: LL, to: LL, via: List<LL>, hd: Double): List<Route>? {
        val stops = listOf(from) + via + to
        if (!roadsFor(stops)) return null
        fun plan() = withUsualTimes(OfflineRouter.pieceRoutes(ctx, from, to, via, hd), to)
        val here = RoadPieces.need(ctx, listOf(from), net = false) ?: return null
        if (here.missing.isEmpty()) try { return plan() } catch (e: Exception) { }
        val need = try { RoadPieces.need(ctx, stops) } catch (e: Exception) { null } ?: return null
        if (need.missing.isNotEmpty() && online() && (need.bytes <= RoadPieces.ASK_OVER || RoadPieces.unmetered(ctx) || prefs.b(PreferenceKeys.ROADS_MOBILE, false)))
            try { RoadPieces.fetch(ctx, need, { true }) } catch (e: Exception) { }
        return try { plan() } catch (e: Exception) { if (startDownloaded(from)) null else throw e }
    }

    /** Settings > Routes & vehicle > Learn my usual pace. Off: anything learned is forgotten. */
    private fun paceOn(): Boolean {
        val on = prefs.b(PreferenceKeys.LEARN_PACE, true)
        if (!on) try { YourPace.forget(ctx) } catch (e: Exception) { }
        return on
    }

    private val paceTimer = YourPace.Timer { net, said, took, m -> try { YourPace.add(ctx, net, said, took, m) } catch (e: Exception) { } }

    /** Once a second or so on a real drive: times the stretch you're on ([YourPace]). Only one of phone and car does it. */
    private fun paceTick(r: Route, progress: Double) {
        val f = fix
        if (f == null || simMode != 0 || previewing || busy || offCount > 0 || System.currentTimeMillis() - liveFixAt > 5000L ||
            (!isCar && RouteSync.carConnected()) || !prefs.b(PreferenceKeys.LEARN_PACE, true)) { paceTimer.stop(); return }
        // (never from HERE's traffic, which may not be used to learn anything)
        val jam = !HereTraffic.on(prefs) && (if (r.sev.isEmpty()) 0 else r.sev.getOrElse(idxAt(r, progress)) { 0 }) > 0 || r.delays.any { progress >= it.off && progress <= it.end }
        paceTimer.tick(r.clock, progress, android.os.SystemClock.elapsedRealtime(), f.speed, jam)
    }

    private fun withUsualTimes(rs: List<Route>, to: LL): List<Route> {
        val at = if (departAtMs > System.currentTimeMillis()) departAtMs else System.currentTimeMillis()
        val own = HorizonTraffic.on(prefs)
        return rs.map { r -> (try { JourneyTimes.adjust(ctx, r, to, at, paceOn()) } catch (e: Exception) { r }).also { it.noLive = !own } }
    }

    /** The route's own time when this trip set off (offline routes), so the real time can be learnt on arrival; 0: not learnt. */
    private var tripBase = 0.0

    fun beginNavigation(join: Boolean = false) {
        if (!previewing) return
        // (asked to drive while Walk or Cycle was chosen, by voice say: driving it is)
        if (tripMode != "drive") { resetTripMode(); drawRoutes() }
        voiceHold = false; savedOffer = false; planOnly = false
        // (trying out a route planned from somewhere else: nothing about it is a real trip)
        val trying = demoPlan
        if (!trying) dest?.let { d -> SavedTrip.get(prefs)?.let { if (Geo.dist(it.dest.pos, d.pos) < 60.0) SavedTrip.clear(prefs) } }
        map.stopFly()
        previewing = false
        if (!trying && !demoNext && simMode == 0 && drivingTrack == null && !lastKept) rememberLastRoute()
        // where this trip started, for "Route back" when you arrive
        tripFrom = fix?.pos
        tripBase = route?.baseTime ?: 0.0
        ecoTrip = EcoPolicy.trip(route, routes, ecoTrip)
        // the other screen (phone or car) follows onto the same trip
        if (!trying) dest?.let { d -> try { RouteSync.started(this, d, via, ecoTrip, join) } catch (e: Exception) { } }
        said.clear(); lastIdx = 0; initialRouteSnapPending = true; zoomOffset = 0.0
        navStartMs = System.currentTimeMillis(); navStartDist = tripDist
        try { startDriven() } catch (e: Exception) { }
        lastFasterCheck = System.currentTimeMillis(); faster = null; lastTrafficAt = 0L
        if (!trying) dest?.let { HereSearch.keep(it) }.let { d -> if (d == null) prefs.put(PreferenceKeys.RESUME, "{}") else prefs.put(PreferenceKeys.RESUME, PlacePin.write(d).put("t", System.currentTimeMillis()).toString()) }
        lastBeat = 0L   // (its stops and kind of route are noted at the next position, not 20 s after the last trip's)
        following = true
        routeWx.firstOrNull { it.code in 51..67 || it.code in 80..82 || it.code in 95..99 || it.code in 71..77 || it.code in 85..86 || it.rain >= 70 }?.let {
            val snow = it.code in 71..77 || it.code in 85..86
            raiseAlert("rain", L.t(if (snow) "Snow expected in about {0} min on your route" else "Rain expected in about {0} min on your route", it.minutes), 6000)
            speak(L.voiced { L.t(if (snow) "Snow expected in about {0} minutes on your route" else "Rain expected in about {0} minutes on your route", it.minutes) }, true)
        }
        val f = fix
        if (f != null) onPosition(f, true)
        else { updateGuidance(0.0); if (!demoNext) toast(L.t("No GPS fix yet. Use the play button for a demo drive."), 5000) }
        cardsForStartAlts()
        // chosen as a demo on the route choice: off it goes
        if (demoNext) { demoNext = false; route?.let { r -> simMode = 1; startSim(r) } }
    }

    // ---- delay labels on the queues ("+8 min") ----
    private var jamSig = 0

    /**
     * The queues of a minute or more still ahead on the route (and, while choosing, on the other routes too, dimmed), each labelled
     * with the time it adds at the point where it starts. From the route's live delays (TomTom's or Mapbox's traffic).
     */
    private fun pushJams(progress: Double = curProgress) {
        // (walking or cycling chosen on the route choice: the driving traffic stays off the map)
        if (tripMode != "drive") return
        val r = route
        if (r == null || simMode != 0 && !previewing) { if (jamSig != 0) { jamSig = 0; map.showJams(emptyList()) }; return }
        val out = ArrayList<MapBinding.JamPin>()
        fun add(rt: Route, from: Double, dim: Boolean) {
            for (dseg in rt.delays) {
                if (dseg.secs < 60.0 || dseg.off < from) continue
                // red when most of the queue is heavy traffic, amber when it's slow
                val i0 = idxAt(rt, dseg.off); val i1 = idxAt(rt, dseg.end)
                var heavy = 0; var all = 0
                for (i in i0 until minOf(i1 + 1, rt.sev.size)) { all++; if (rt.sev[i] >= 2) heavy++ }
                val (p, _) = pointAt(rt, dseg.off)
                out += MapBinding.JamPin(p, Math.round(dseg.secs / 60.0).toInt().coerceAtLeast(1), all > 0 && heavy * 2 >= all, dim)
            }
        }
        add(r, if (previewing) 0.0 else progress, false)
        if (previewing) routes.forEachIndexed { i, rt -> if (i != active) add(rt, 0.0, true) }
        var sig = out.size + 1
        for (p in out) sig = sig * 31 + (p.pos.lat * 1e4).toInt() * 7 + (p.pos.lon * 1e4).toInt() + p.mins * 3 + (if (p.heavy) 1 else 0) + (if (p.dim) 2 else 0)
        if (sig == jamSig) return
        jamSig = sig
        map.showJams(out)
    }

    /** The closed stretches the route still goes along, striped red and white like a barrier (fm4547379-create, #728). */
    private fun showClosed(r: Route) { if (route === r && tripMode == "drive") map.setClosed((r.closed + r.closedInc).map { (a, b) -> slice(r, a, b) }) }

    private fun drawRoutes() {
        val r = route ?: return
        // (walking or cycling chosen on the route choice: its own line shows, not the driving ones)
        if (tripMode != "drive") { hideDriveLines(); return }
        try { pushJams() } catch (e: Exception) { }
        setDrawn(r, routes.filterIndexed { i, _ -> i != active }.map { it.pts })
        map.setRouteNames(routeNamesOf(r))
        map.setStopFlags(via.map { it.pinPos }); map.setStopPins(via.map { it.pinPos to it.name })
        map.setTunnels(r.tunnels.map { (a, b) -> slice(r, a, b) }); showClosed(r)
        drawBends(r)
        roadLineTick(r, if (previewing) 0.0 else curProgress)
    }

    // ---- sharp bends: a yellow stretch with black chevrons on the route through each, and a warning card before it ----
    private var sharpFor: Route? = null
    private var sharpBends: List<Bends.Bend> = emptyList()
    private val sharpWarned = HashSet<Int>()

    /** The posted limit (m/s) at [off] metres along [r], when the route came with limits. */
    private fun limitAt(r: Route, off: Double): Double? = r.limits.firstOrNull { off >= it.off && off < it.end }?.ms

    /** Whether a bend is worth a warning: its comfortable speed is well under the limit there (or under 50 mph when that's not known). */
    private fun bendMatters(r: Route, b: Bends.Bend, lim: Double?): Boolean {
        val l = lim ?: limitAt(r, b.start)
        return if (l != null && l > 0) b.mps <= l - 4.4 else b.mps < 22.0
    }

    private fun drawBends(r: Route) {
        if (sharpFor === r) return
        sharpFor = r; sharpBends = emptyList(); sharpWarned.clear(); map.setBends(emptyList())
        if (!prefs.b(PreferenceKeys.BEND_WARN, true)) return
        scope.launch {
            val found = withContext(Dispatchers.Default) { Bends.find(r) }
            if (sharpFor !== r) return@launch
            sharpBends = found
            map.setBends(found.filter { bendMatters(r, it, null) }.map { slice(r, it.start, it.end) })
        }
    }

    /** Once a second while navigating: the warning for the next sharp bend, about 9 seconds before it (at least 150 m). */
    /** Where along the route the bend with the warning showing ends (-1: none). */
    private var bendAlertEnd = -1.0

    private fun bendTick(r: Route, prog: Double) {
        if (bendAlertEnd >= 0.0 && (prog > bendAlertEnd + 10.0 || sharpFor !== r)) {
            bendAlertEnd = -1.0
            clearAlert("bend")
        }
        if (sharpFor !== r || sharpBends.isEmpty() || !prefs.b(PreferenceKeys.BEND_WARN, true)) return
        val spd = fix?.speed ?: 0.0
        val look = max(150.0, spd * 9.0)
        for ((i, b) in sharpBends.withIndex()) {
            if (b.apex < prog || i in sharpWarned) continue
            if (b.start - prog > look) break
            if (!bendMatters(r, b, speedLimit)) { sharpWarned += i; continue }
            // already at a speed that suits it: nothing to say (looked at again next second, in case you speed up)
            if (simMode == 0 && spd < b.mps + 1.5) continue
            sharpWarned += i
            val sp = if (imperial) "${(Math.round(b.mps * 2.23694 / 5.0) * 5).coerceAtLeast(10)} mph" else "${(Math.round(b.mps * 3.6 / 10.0) * 10).coerceAtLeast(20)} km/h"
            chime(android.media.ToneGenerator.TONE_PROP_PROMPT)
            // stays up until you're through the bend (taken away below once you pass its end), not for a fixed 7 seconds: at lower
            // speeds it went out before the bend started (desko1973, #309). 40 s at most, in case you stop on the way
            raiseAlert(if (b.right) "bend" else "bend-l", L.t("Take it at {0}", sp), 40_000L)
            bendAlertEnd = b.end
            break
        }
    }

    fun cycleRoute() {
        if (routes.size < 2) { toast(L.t("No alternative routes. Switch on 'Alternatives' first.")); return }
        active = (active + 1) % routes.size
        said.clear(); lastIdx = 0
        drawRoutes()
        fix?.let { onPosition(it, true) } ?: updateGuidance(0.0)
    }

    fun toggleAlternatives() {
        alternatives = !alternatives
        toast(L.t(if (alternatives) "Alternative routes on" else "Alternative routes off"), 2500)
        val d = dest
        if (d != null) startRoute(d, 0, true)
    }

    private var rerouting = false

    /**
     * The route on screen stops short of the destination (planned with no signal, and the destination is outside the downloaded
     * maps): the rest is planned as soon as there's signal, and it doesn't say "you have arrived" at the end of what it has.
     */
    @Volatile private var shortRoute = false
    private var shortRetryAt = 0L
    /** Times the rest was planned and it still ended short, so it asks less and less often. */
    private var shortTries = 0
    private var shortStopAt = 0L

    /** With a route that stops short: once there's signal (checked every 30 seconds at most), plan the whole route again. */
    private fun completeShortRoute() {
        if (!shortRoute || route == null || previewing || rerouting) return
        val now = System.currentTimeMillis()
        if (now - shortRetryAt < OfflineRouteCoveragePolicy.retryMs(shortTries) || !hasOnline || !online()) return
        shortRetryAt = now; shortTries++
        reroute()
    }

    /** How far from [from] the first of [rs] begins, in metres (null: no route). */
    private fun startGap(from: LL, rs: List<Route>): Double? = rs.firstOrNull()?.pts?.firstOrNull()?.let { Geo.dist(from, it) }

    /**
     * A new route from [from] for rerouting. Returns the routes, and whether they came from the downloaded map.
     */
    private suspend fun fetchReroute(from0: LL, to: LL, viaPts: List<LL>, hd0: Double): Pair<List<Route>, Boolean> = withContext(Dispatchers.IO) {
        // (still on the drive: the new route starts on the house's own street too)
        val from = try { streetStart(from0) } catch (e: Exception) { from0 }
        val hd = if (from == from0) hd0 else -1.0
        // (Prefer main roads: a reroute asks for the other ways too and keeps to main roads like a new route does; asking for the
        // quickest alone sent you back through the side streets as soon as you missed a turn, #402)
        val alts = prefs.b(PreferenceKeys.PREFER_MAIN_ROADS, false) && viaPts.isEmpty()
        roadReroute(from, to, viaPts, hd)?.let { return@withContext it to true }
        val haveOffline = OfflineRouter.installed(ctx)
        if (haveOffline && (!hasOnline || !online())) return@withContext offlineRoutes(from, to, viaPts, hd) to true
        try {
            val online = mainRoadsFirst(netRoutes(from, to, alts, 0L, viaPts, hd, true, eco = ecoOnly(ecoTrip == true))).take(1)
            // (on a road the online routes don't know, each new route began on some other road they do know, hundreds of metres from
            // the car, and it re-planned over and over: the downloaded map's route is used while it has the road you're on)
            val off = startGap(from, online)
            if (haveOffline && NavigationPolicy.startsElsewhere(off, fix?.speed ?: 0.0)) {
                val own = try { offlineRoutes(from, to, viaPts, hd) } catch (e: Exception) { emptyList() }
                if (NavigationPolicy.knowsTheRoad(off, startGap(from, own))) return@withContext own to true
            }
            online to false
        } catch (e: Exception) {
            if (haveOffline && NavigationFallbackPolicy.shouldUseOffline(e)) offlineRoutes(from, to, viaPts, hd) to true else throw e
        }
    }

    // A reroute asked for as soon as you start to leave the route, before it's certain you have: when it is, the new route is
    // usually already here, so it shows at once. Forgotten if you stay on the route.
    private var preReroute: kotlinx.coroutines.Deferred<Pair<List<Route>, Boolean>>? = null
    private var preRerouteAt = 0L
    private var preRerouteFrom: LL? = null
    private fun startPreReroute() {
        val d = dest ?: return
        val f = fix ?: return
        val now = System.currentTimeMillis()
        // (one asked for in the last few seconds from about here is still good; an older one, or one from further back, would
        // give a route that starts behind you, so a new one is asked for)
        val pf = preRerouteFrom
        if (rerouting || simMode != 0 || (preReroute != null && now - preRerouteAt < 6_000L && pf != null && Geo.dist(pf, f.pos) < 60.0)) return
        preReroute?.cancel()
        preRerouteAt = now; preRerouteFrom = f.pos
        val hd = if (f.speed > 2.0) f.heading else -1.0
        val viaPts = routeVia()
        preReroute = scope.async { try { fetchReroute(f.pos, d.pos, viaPts, hd) } catch (e: Exception) { if (e is kotlinx.coroutines.CancellationException) throw e; emptyList<Route>() to false } }
    }

    /** [silent]: no "Rerouting…" message (the re-plan from beside a destination on a quiet street, which should just tidy the end). */
    private fun reroute(silent: Boolean = false) {
        val d = dest ?: return
        if (rerouting || fix == null) return
        if (System.currentTimeMillis() - lastReroute < 4000) return
        lastReroute = System.currentTimeMillis()
        rerouting = true
        val plan = planGen
        // (the trip ended, or was planned again, while the new route was being fetched: it must not bring the old trip back)
        fun over() = plan != planGen || dest?.pos != d.pos
        syncRoutePrefs(fix?.pos, d.pos); faster = null
        // the new route's alternatives are looked for half a minute after it's found, not the usual couple of minutes
        lastFasterCheck = System.currentTimeMillis() - 90_000L
        if (!silent) toast(L.t("Rerouting…"), 2500)
        // the one asked for a moment ago, as you started to leave the route, if it's recent and from near here
        val pre = preReroute?.takeIf { System.currentTimeMillis() - preRerouteAt < 10_000L && preRerouteFrom?.let { p -> fix?.let { Geo.dist(p, it.pos) < 120.0 } } == true }
        if (pre == null) preReroute?.cancel()
        preReroute = null
        scope.launch {
            var err: String? = null
            try {
                for (attempt in 1..3) {
                    if (over()) return@launch
                    val f = fix ?: break
                    try {
                        val hd = if (f.speed > 2.0) f.heading else -1.0
                        // the early one (if still coming) and a fresh one from here race: whichever brings a route first is used, so a
                        // slow early request no longer holds the new route up for seconds (GitHub, karthikeyansr-lgtm)
                        val (rs, offlineNow) = if (attempt == 1 && pre != null) {
                            val done = if (pre.isCompleted && !pre.isCancelled) (try { pre.await() } catch (e: Throwable) { null }) else null
                            if (done != null && done.first.isNotEmpty()) done
                            else kotlinx.coroutines.coroutineScope {
                                val fresh = async { try { fetchReroute(f.pos, d.pos, routeVia(), hd) } catch (e: Exception) { if (e is kotlinx.coroutines.CancellationException) throw e; emptyList<Route>() to false } }
                                val ch = kotlinx.coroutines.channels.Channel<Pair<List<Route>, Boolean>>(2)
                                // (each always sends, even if its request was cancelled or failed, so the wait below always ends)
                                val a = launch { ch.send(try { pre.await() } catch (e: Throwable) { emptyList<Route>() to false }) }
                                val b = launch { ch.send(try { fresh.await() } catch (e: Throwable) { emptyList<Route>() to false }) }
                                var res: Pair<List<Route>, Boolean> = emptyList<Route>() to false
                                for (i in 0 until 2) { val x = ch.receive(); if (x.first.isNotEmpty()) { res = x; break } }
                                a.cancel(); b.cancel(); fresh.cancel()
                                res
                            }
                        } else fetchReroute(f.pos, d.pos, routeVia(), hd)
                        if (over()) return@launch
                        if (rs.isNotEmpty()) shortRoute = offlineNow && OfflineRouter.endsShort
                        if (rs.isNotEmpty()) {
                            // #287: the new route starts at the car, so its local progress must be added to the trip already completed.
                            routeFracBase = routeFrac.coerceIn(0f, 1f); routeFrac = routeFracBase
                            routes = rs; active = 0; said.clear(); offCount = 0; lastIdx = 0; trustProg = -1.0; clearLiveAlts(); drawRoutes(); cardsForStartAlts(); err = null; break
                        }
                        err = "no route found"
                    } catch (e: Exception) { err = e.message ?: "unknown error" }
                    if (attempt < 3) delay(2500)
                }
            } finally { rerouting = false; lastReroute = System.currentTimeMillis() }
            // it keeps trying on its own while you are still off the route, so this is only a heads-up
            if (err != null && !over()) toast(if (err.contains("signal")) L.t("Rerouting: weak signal, still trying…") + NetHealth.clockHint() else L.t("Reroute failed ({0}), trying again…", err), 3500)
        }
    }

    /**
     * Driving, and within 400 m of the destination with less than 800 m of the route left: switching the car off here means you've
     * arrived, even parked too far from the door for the arrival to have been noticed (pc4096: back in the car ten minutes later,
     * it was still navigating to the supermarket).
     */
    fun closeToEnd(): Boolean {
        val r = route ?: return false
        if (previewing || simMode != 0) return false
        val f = fix ?: return false
        val d = dest?.pos ?: r.pts.last()
        return Geo.dist(f.pos, d) < 400.0 && r.len - curProgress < 800.0
    }

    fun endRoute() {
        voiceHold = false; planOnly = false; savedDone()
        resetTripMode()
        // (what ended a trip under way, for the problem report: a route that ends by itself, as on carlb051's Home button, #226)
        if (route != null && !previewing) try { RouteEnds.note(ctx, if (isCar) "car" else "phone", dest?.let { d ->
            // (which kind of place only: the report never carries places)
            when { places.slot("home")?.let { Geo.dist(it.pos, d.pos) < 60.0 } == true -> "home"; places.slot("work")?.let { Geo.dist(it.pos, d.pos) < 60.0 } == true -> "work"; else -> "other" } }.orEmpty(), arrivedWhy); arrivedWhy = "" } catch (e: Throwable) { }
        stopTrackDrive(); stopOver()
        shortRoute = false; shortTries = 0; shortStopAt = 0L
        demoNext = false
        // (only a trip under way: cancelling a route choice leaves the other screen's trip alone)
        if (route != null && !previewing && simMode == 0) try { TripShare.stop(prefs, closeToEnd()) } catch (e: Exception) { }
        if (route != null && !previewing && !demoPlan) try { RouteSync.ended(this) } catch (e: Exception) { }
        itineraryOpen = false
        cancelWaiting()
        map.stopFly()
        faster = null; resume = null; prefs.put(PreferenceKeys.RESUME, "{}")
        incMatches = emptyList(); holdUps = emptyList(); incidentAhead = null; incAt = 0L; incAlerted.clear()
        routeCams = emptyList(); camsRoute = null; camsAt = 0L; camsCount = -1; hazardSig = 0; policeSig = 0
        // (what is round about stays on the map: it used to go with the route, until it was next looked up)
        map.setHazards(emptyList()); try { pushHazards(0.0) } catch (e: Exception) { }
        clearRouteLimitIfNeeded(); routeFracBase = 0f
        via = emptyList(); stopMode = false; destRain = null; routeWx = emptyList(); stopEtas = emptyList(); choose = null
        evUseJob?.cancel(); evUse = emptyMap(); ecoChoice = emptyList(); ecoTrip = null
        routes = emptyList(); active = 0; dest = null; turn = null; eta = null; lastIdx = 0; previewing = false; routeFrac = 0f; onRoad = ""
        try { refreshRoad() } catch (e: Exception) { }
        departMin = 0; departAtMs = 0L
        fuelSuggestion = null; parkingNear = emptyList(); parkingFor = null
        turnArrowKey = -1; map.setTurnArrow(emptyList())
        clearLiveAlts(); liveSaid.clear(); radar = emptyList(); radarSig = 0; bendsFor = null; bends = emptyList()
        flushRoads()
        sessionAvoid.clear(); closuresAvoided.clear(); altListOpen = false; nextLimit = null; map.clearSpeedChanges(); osmLim = emptyList(); osmLimRoute = null; osmLimFrom = -1.0; osmLimTo = -1.0; routeZones = emptyList(); avgInfo = null; avgIn = null; avgInId = 0L; avgInRoute = null; servicesAhead = emptyList(); barEvents = emptyList()
        rawServices = emptyList(); servicesFor = null; rawHz = emptyList(); rawAvg = emptyList(); hzWinRoute = null; hzWinEnd = -1.0; avgWinRoute = null; avgWinEnd = -1.0; avgCacheFor = null
        placed = null; placedSig = 0; avgAlerted.clear(); hzAlerted.clear(); zoneAlerted.clear(); stopsEditor = false
        railDist = null; clearHeldAlert("rail")
        jamSig = 0; map.showJams(emptyList())
        sharpFor = null; sharpBends = emptyList(); map.setBends(emptyList())
        map.setRoute(emptyList(), emptyList()); map.setRouteNames(emptySet()); map.setDest(null); map.setTurnPulse(false); laneKey = null; map.setLanes(emptyList()); map.setLaneSign(null, emptyList()); laneSignFor = -1.0; map.setRouteShift(emptyList()); laneLatAt = null; laneShiftEnd = 0.0; clearGreen()
        map.highlightDestination(null)
        stopSim()
        tts?.stop(); try { clearVia() } catch (e: Exception) { }
        glideRoute = null; glideOnRoute = false
        // back to the zoom you use when not on a route
        zoomOffset = try { savedFreeZoom() } catch (e: Exception) { 0.0 }
        // (the route ending just after you've set off on foot, as it does a few seconds after arriving: the walk keeps its line and zoom)
        walk?.let { w -> zoomOffset += walkZoom; map.setTrack(w.route.pts, walk = true, bike = w.bike) }
        refreshRoad()
        map.setTilt(if (tilt3d) 55.0 else 0.0)
    }

    // ---- camera controls ----
    /**
     * Back to following the car. With no route, the zoom you last set with + and - comes back (it's remembered between drives,
     * separately for the phone / head unit and Android Auto); pressing re-centre again while already following you puts the zoom
     * back to automatic. On a route the zoom is always automatic.
     */
    /**
     * The panel under the search bar (your places, the shortcuts, the cards and recent places) folded away while you look round the
     * map: it stays away until you tap the search bar or its arrow, or re-centre.
     */
    var homeTucked by mutableStateOf(false)
    /** The upright home sheet is pulled up (its recent places showing): the map buttons and the speed sign step out of its way. */
    var homeSheetOpen by mutableStateOf(false)

    fun recenter(byUser: Boolean = false) {
        if (pinPick != null) return
        homeTucked = false
        // re-centring yourself while stopped means you want your usual view: the flat "traffic round you" view (after 30 s stopped)
        // came straight back as the zoom was reset, so re-centre always gave a top-down map (bluelions25, #312). It comes back
        // the next time you stop after driving off
        if (byUser && stoppedSince > 0L) overviewDismissed = true
        val wasFollowing = following
        following = true
        val resetZoom = route != null || (byUser && wasFollowing)
        val keep = keepsZoom()
        val base = keepBaseZoom; keepBaseZoom = null
        if (keep && base != null) {
            // a pinch moved the map's own zoom: make it part of the zoom that stays
            val d = map.zoomNow() - base
            if (!d.isNaN() && abs(d) < 8.0) zoomOffset = (zoomOffset + d).coerceIn(MIN_ZOOM_OFFSET, 3.0)
        }
        zoomOffset = if (walk != null) walkBaseZoom() else if (keep) zoomOffset else if (resetZoom) 0.0 else savedFreeZoom()
        if (route == null && resetZoom && walk == null) rememberFreeZoom()
        val f = fix
        if (f != null) onPosition(f, true) else toast(L.t("No GPS fix yet"))
    }

    private var recentreToken = 0

    /** While navigating, snaps the map back to the car after you stop moving it for [ms]. */
    private fun scheduleRecentre(ms: Long) {
        if (route == null || previewing || pinPick != null) return
        val t = ++recentreToken
        scope.launch { delay(ms); if (t == recentreToken && !following && route != null && !previewing && chain == null && hereState == null) recenter() }
    }

    /** Shows the rest of the route on screen, then goes back to following the car after a few seconds. */
    fun overview() {
        val r = route ?: return
        val pts = listOfNotNull(fix?.pos) + r.pts.drop(lastIdx.coerceIn(0, max(0, r.pts.size - 2))).filterIndexed { n, _ -> n % 6 == 0 } + r.pts.last() + listOfNotNull(dest?.pinPos)
        following = false
        // on Android Auto there's no preview panel at the bottom: fitting as if there were left the route in the top third of
        // the screen, zoomed out further than needed, with place names too small to read
        fitMap(pts)
        scheduleRecentre(10_000)
    }

    /**
     * The compass button off a route: the first tap turns the map the way you're facing (by the phone's compass, or in a car the way
     * your arrow points) and brings it back to you, the next puts north at the top. After a route ended the map used to keep facing
     * wherever the route left it, and the button only switched north up on and off, so it couldn't be brought round.
     */
    fun compassTap() {
        // looking somewhere else on the map: only turn it north up. It used to jump back to you, with its own zoom and tilt (#861)
        if (!following) { if (!northUp) toggleNorthUp() else { compassDeg = 0.0; map.resetNorth() }; return }
        // (standing still on a phone the map may only happen to point the way you last drove: that isn't following the way you face yet)
        val facingYou = following && (faceAsked || (fix?.speed ?: 0.0) > 2.0 || faceHead != null ||
            (isCar || !onPhone()) && abs(angDiff(compassDeg, gHead)) < 15.0)
        if (route != null || facingYou && !northUp) { toggleNorthUp(); return }
        if (northUp) toggleNorthUp()
        if (following && faceAsked) return
        faceYou(); recenter(true)
    }

    /** The map turns the way you face while you stand still too, not only once you drive off; until north up or a new route. */
    private var faceAsked = false
    private fun faceYou() {
        faceAsked = true
        // (the phone's compass comes on now, not with the next GPS position)
        if (!isCar && onPhone() && (fix?.speed ?: 0.0) < 1.8) { faceWanted = true; fix?.let { compass.place(it.pos, it.alt) }; syncCompass() }
    }

    fun toggleNorthUp() {
        northUp = !northUp
        if (northUp || route != null) faceAsked = false else faceYou()
        // remembered for next time, on the phone / head unit and Android Auto separately (GitHub #27)
        try { prefs.put(if (isCar) PreferenceKeys.NORTH_UP_CAR else PreferenceKeys.NORTH_UP, northUp) } catch (e: Exception) { }
        if (northUp) { compassDeg = 0.0; map.resetNorth() } else fix?.let { onPosition(it, true) }
    }

    fun toggleTilt() {
        tilt3d = !tilt3d
        prefs.put(PreferenceKeys.VIEW_3D, tilt3d)
        map.setTilt(if (tilt3d) 55.0 else 0.0)
        if (following) fix?.let { onPosition(it, true) }
    }

    fun zoom(delta: Double) {
        if (following && fix != null) { 
            // (+ never counts on past the closest the map goes, or the next presses of - would seem to do nothing)
            val most = (map.zoomLimit(tTilt) - (tZoom - zoomOffset)).coerceIn(0.0, 3.0)
            zoomOffset = (zoomOffset + delta).coerceIn(MIN_ZOOM_OFFSET, most); rememberFreeZoom(); fix?.let { onPosition(it, true) } }
        else map.zoomBy(delta)
    }

    // ---- the zoom you set with + and - when not on a route, remembered for next time (phone / head unit and Android Auto apart) ----
    private val freeZoomKey: String get() = if (isCar) PreferenceKeys.FREE_ZOOM_CAR else PreferenceKeys.FREE_ZOOM
    private var freeZoomRestored = false

    private fun savedFreeZoom(): Double = (prefs.s(freeZoomKey, "0").toDoubleOrNull() ?: 0.0).coerceIn(MIN_ZOOM_OFFSET, 3.0)
    /** How far out − can take the map from its normal view: six steps (about a county), for a traffic overview (GitHub #33). */
    private val MIN_ZOOM_OFFSET = -6.0

    /** Keeps the current + / - zoom for next time; only off a route (a route's zoom is automatic and starts afresh). */
    private fun rememberFreeZoom() {
        if (route != null) return
        try { prefs.put(freeZoomKey, String.format(Locale.US, "%.2f", zoomOffset)) } catch (e: Exception) { }
    }


    // ---- speed limit, speed cameras (real GPS + OpenStreetMap) ----
    @Volatile private var limitBusy = false
    @Volatile private var ttAt = 0L
    @Volatile private var ttPos: LL? = null
    @Volatile private var ttWay = -1L
    @Volatile private var ttLim: TomTomRest.RoadLimit? = null
    private var routeLimitAt = 0L
    private var routeLimitShown = false
    /** Drop only a value supplied by the previous route; live road lookups must remain intact. */
    private fun clearRouteLimitIfNeeded() {
        if (!routeLimitShown) return
        speedLimit = null; limitEstimated = false; routeLimitShown = false
        routeLimitAt = 0L; limitOkAt = 0L; limitOkPos = null
    }
    private var pendLimit = -2.0
    private var pendHits = 0

    /** True while the posted limits that came with the route are being shown (they're exact, so nothing else overrides them). */
    /** Settings › Screen & sizes › Speed display › Show speed limits (on unless switched off, #445). */
    private fun limitsOn(): Boolean = prefs.b(PreferenceKeys.SHOW_LIMITS, true)

    /** With speed limits switched off: nothing of them is left showing (the sign, the next-limit sign, the one on the map). */
    private fun hideLimits() {
        if (speedLimit != null || limitEstimated) { speedLimit = null; limitEstimated = false }
        if (nextLimit != null) nextLimit = null
        if (limitSignOnMap) { limitSignOnMap = false; map.clearSpeedChanges() }
        routeLimitShown = false
    }
    private var limitSignOnMap = true

    private fun routeLimitLive() = route != null && !previewing && System.currentTimeMillis() - routeLimitAt < 4000L

    /**
     * The limit of the road at [p]: with a TomTom key (built in or your own), TomTom's road data supplies it; OpenStreetMap supplies
     * the road name, and the limit when TomTom has none or can't be reached.
     */
    private fun lookUpLimit(p: LL, hd: Double, routeHere: Boolean): Overpass.Limit? {
        // the country you're in (from where you are), not the head unit's language setting, which is often US English anywhere
        val osm = Overpass.speedLimit(p, hd, if (Overpass.countryAt(p) == "GB") "GB" else detectedCountry.ifBlank { Overpass.countryAt(p) })
        // where the limit shown comes from, for the problem report (#447)
        limSrc = if (Overpass.lastLocal) "the downloaded area" else if (Overpass.lastFile) "the speed limit files" else "OpenStreetMap"
        // Plus (the developer pays for every call): no paid lookup per stretch of road while the downloaded area or OpenStreetMap
        // already has a limit; TomTom is asked only where it has none
        if (routeHere || !online() || (Plus.offered && osm != null)) return osm
        if (!hasKey) return osm
        val tNow = System.currentTimeMillis()
        val way = osm?.wayId ?: 0L
        val stale = tNow - ttAt > 15_000L || (ttPos?.let { Geo.dist(it, p) > 200.0 } ?: true)
        // a new stretch of road (OpenStreetMap splits roads where the limit changes) or an old answer: ask TomTom again,
        // but never more than once every 2.5 seconds, which keeps well inside the free allowance
        if ((way != ttWay || stale) && tNow - ttAt > 2500L) {
            ttAt = tNow; ttPos = p; ttWay = way
            ttLim = try { TomTomRest.speedLimit(apiKey, p, hd) } catch (e: Exception) { null }
        }
        // TomTom's limit whenever it has one (it's the more complete and up-to-date source); OpenStreetMap is the backup
        val tt = (if (osm == null || ttWay == way) ttLim else null) ?: return osm
        limSrc = "TomTom"
        return Overpass.Limit(tt.ms, false, osm?.road ?: "", osm?.wayId ?: 0L, osm?.names ?: emptyList(), true)
    }
    @Volatile private var limSrc = ""
    /** What the speed limit sign last showed and where it came from, for the problem report (no road names or places). */
    private var limitInfo = ""
    private fun noteLimit(ms: Double, src: String, estimated: Boolean) {
        limitInfo = "%d %s from %s%s".format(Math.round(ms * (if (imperial) 2.23694 else 3.6)), if (imperial) "mph" else "km/h", src, if (estimated) " (estimated from the road type)" else "")
    }

    /**
     * Shows a looked-up limit. A guess from the road type is only shown when "Show estimated limits" is on (a blank sign is better
     * than a confidently wrong one). A change only shows straight away when the road was matched closely; otherwise it has to be
     * seen twice, so passing a side road at a junction doesn't flash its limit.
     */
    private fun showLimit(r: Overpass.Limit, at: LL) {
        if (!limitsOn()) return
        val showEst = prefs.b(PreferenceKeys.LIMITEST, false)
        val v = if (r.ms <= 0.0 || (r.estimated && !showEst)) -1.0 else r.ms
        val cur = speedLimit ?: -1.0
        if (abs(v - cur) > 0.3 || (v > 0 && r.estimated != limitEstimated)) {
            if (!r.sure && speedLimit != null) {
                if (abs(v - pendLimit) < 0.3) pendHits++ else { pendLimit = v; pendHits = 1 }
                if (pendHits < 2) return
            }
            pendHits = 0; pendLimit = -2.0
            if (v <= 0.0) { speedLimit = null; limitEstimated = false; limitInfo = "none shown (" + limSrc + " has no limit for this road)" }
            else { speedLimit = v; limitEstimated = r.estimated; noteLimit(v, limSrc, r.estimated) }
        }
        // A successful live road lookup takes ownership from the route sections, so later route gaps won't erase it.
        routeLimitShown = false
        if (v > 0.0) checkLimitChange(v, r.estimated)
        limitOkAt = System.currentTimeMillis(); limitOkPos = at; limitOkHead = fix?.heading ?: -1.0
    }

    /** While navigating a TomTom route: the posted limit for exactly where you are on it, updated with every GPS fix. */
    private fun applyRouteLimit(r: Route, prog: Double, p: Fix) {
        if (!limitsOn()) return
        val secs = r.limits
        // a few metres ahead, to make up for the GPS being about a second behind. On the car screen more: the car's position comes
        // every second or two and the picture is a moment late reaching the screen, so the new limit showed well after the sign (timblr1989, #494)
        val lead = if (isCar) 1.5 + min(carGapMs / 2000.0, 1.5) - 0.4 else 0.4
        val at = prog + min(max(p.speed, 0.0) * lead, if (isCar) 45.0 else 20.0)
        // where the route came without limits (the downloaded area's routes and, often, TomTom's), the posted limits on the road
        // ahead are read in the background from the downloaded area or OpenStreetMap, so the sign on the map still shows where
        // the limit changes. With none of either, nothing below finds a section and only the limit by the speedometer shows
        val osm = osmAheadFor(r, at, secs)
        var lo = 0; var hi = secs.size - 1; var hit: LimitSec? = null
        while (lo <= hi) {
            val m = (lo + hi) ushr 1
            val sc = secs[m]
            if (at < sc.off) hi = m - 1 else if (at >= sc.end) lo = m + 1 else { hit = sc; break }
        }
        // the next change ahead, within about half a mile (shown small above the limit sign, and as a sign on the map where it
        // changes). Worked out even where the route has no limit for the stretch you're on (often the case with Mapbox's data):
        // then it's measured against the limit showing from the road data. It used to stop there, so the sign on the map hardly
        // ever appeared (GitHub #257)
        val curMs = hit?.ms ?: speedLimit
        // about 15 seconds ahead at the speed you're doing (at least 250 m, at most 800 m): it came up to 45 s early in town
        // (desko1973 #319). A little more once showing, so it doesn't come and go as you slow down
        // (those already shown together stay up: passing the first one mustn't hide the others until they're near enough again)
        val ahead = max((max(p.speed, 0.0) * 15.0).coerceIn(250.0, 800.0) * (if (nextLimit != null) 1.3 else 1.0),
            if (laterRoute === r && nextLimit != null) min(laterUpTo - at + 20.0, RouteLimitsAhead.TOGETHER * 3) else 0.0)
        var nx: Pair<Double, Double>? = null
        for (sc in secs) {
            if (sc.off <= at || sc.off - at > ahead) continue
            // (a stretch with no known limit is 0: it isn't a limit, and showed as "0 in 700 m")
            if (sc.ms < 2.0) continue
            if (curMs == null || kotlin.math.abs(sc.ms - curMs) > 0.5) { nx = sc.ms to (sc.off - at); break }
        }
        // a change the downloaded area or OpenStreetMap knows of, in a stretch the route has no limits for, if it comes sooner
        if (osm.isNotEmpty()) {
            val o = RouteLimitsAhead.nextChange(osm, at, ahead, curMs) { RouteLimitsAhead.inside(secs, it) }
            if (o != null && (nx == null || o.second < nx.second)) nx = o
        }
        if (hit == null && !hasKey) {
            // the route has none here, but the road's own limits have been read ahead: the new one shows right at the sign, without
            // waiting for the next look-up (with a key, TomTom's limit for the road is looked up instead, as it knows more)
            val o = osm.firstOrNull { at >= it.off && at < it.end }
            if (o != null) {
                showNextLimit(r, at, nx, secs, osm)
                routeLimitAt = System.currentTimeMillis()
                // (not marked as the route's own: where these stop, the limit stays up until the look-up says what comes next)
                routeLimitShown = false
                pendHits = 0; pendLimit = -2.0
                if (abs((speedLimit ?: -1.0) - o.ms) > 0.3 || limitEstimated) { speedLimit = o.ms; limitEstimated = false; noteLimit(o.ms, "the road ahead, read earlier", false) }
                checkLimitChange(o.ms, false)
                limitOkAt = routeLimitAt; limitOkPos = p.pos; limitOkHead = p.heading
                return
            }
        }
        if (hit == null) {
            // #283: a gap in the route's speed-limit sections must not leave the last section's limit showing as if it still applied.
            clearRouteLimitIfNeeded()
            showNextLimit(r, at, nx, secs, osm)
            return
        }
        showNextLimit(r, at, nx, secs, osm)
        routeLimitAt = System.currentTimeMillis(); routeLimitShown = true
        pendHits = 0; pendLimit = -2.0
        if (speedLimit != hit.ms || limitEstimated) { speedLimit = hit.ms; limitEstimated = false; noteLimit(hit.ms, "the route (" + r.from.ifBlank { "offline" } + ")", false) }
        checkLimitChange(hit.ms, false)
        limitOkAt = routeLimitAt; limitOkPos = p.pos; limitOkHead = p.heading
    }

    /** The posted limits along the current route (metres along it) from the downloaded area or OpenStreetMap, for the stretches the route has none for. */
    private var osmLim: List<LimitSec> = emptyList()
    private var osmLimRoute: Route? = null
    /** The stretch of the route ([osmLimFrom] to [osmLimTo] metres along it) whose limits have been read. */
    private var osmLimFrom = -1.0
    private var osmLimTo = -1.0
    private var osmLimBusy = false
    private var osmLimFailAt = 0L
    // (metres read at a time: 3 km meant asking OpenStreetMap's free, shared server about every minute on a motorway)
    private val OSM_LIM_AHEAD = 9000.0

    /**
     * The posted limits known for [r] ahead (empty when none, when the route's own limits cover the road ahead, or when Settings ›
     * Alerts › Upcoming speed limits is off), and starts reading the next few kilometres when the known ones are about to run out.
     */
    private fun osmAheadFor(r: Route, at: Double, secs: List<LimitSec>): List<LimitSec> {
        if (osmLimRoute !== r) { osmLim = emptyList(); osmLimRoute = r; osmLimFrom = -1.0; osmLimTo = -1.0; osmLimFailAt = 0L }
        if (!prefs.b(PreferenceKeys.NEXT_LIMIT, true)) return emptyList()
        val win = min(1500.0, r.len - at)
        if (win <= 50.0) return osmLim
        // the route's own limits cover the road ahead: nothing to fill in
        if (RouteLimitsAhead.covered(secs, at, at + win) >= win - 40.0) return osmLim
        val now = System.currentTimeMillis()
        // (read again when the known stretch is about to run out, or when you're back behind it: a demo drive that skipped ahead
        // and then returned you to where you really are)
        val behind = osmLimFrom >= 0.0 && at < osmLimFrom
        if (!osmLimBusy && (behind || (osmLimTo < at + 1200.0 && osmLimTo < r.len)) && now - osmLimFailAt > 30_000L) {
            osmLimBusy = true
            val from = max(0.0, at - 30.0); val to = min(r.len, at + OSM_LIM_AHEAD)
            scope.launch {
                val got = try {
                    withContext(Dispatchers.IO) {
                        val start = RouteLimitsAhead.pointAt(r, from) ?: return@withContext null
                        val country = Overpass.countryAt(start)
                        // a downloaded area with speed limits: its roads, straight from the file. Where the stretch runs out of the
                        // downloaded area (or there is none), one small online request covers it; with no signal, only the part
                        // the downloaded area covers counts as read, so the rest is tried again later
                        val down = Overpass.localWays; val files = Overpass.fileWays
                        val local: ((LL) -> List<Overpass.Way>?)? = if (down == null && files == null) null else { pt ->
                            val d = down?.invoke(pt)
                            if (d.isNullOrEmpty()) (if (online()) files?.invoke(pt, -1.0) else null) ?: d else d
                        }
                        val seen = HashMap<Long, Overpass.Way>()
                        var localTo = from - 1.0
                        var gap = local == null
                        if (local != null) {
                            var o = from
                            while (o <= to) {
                                val near = RouteLimitsAhead.pointAt(r, o)?.let { pt -> local(pt) }
                                if (near == null) gap = true else { near.forEach { w -> seen.putIfAbsent(w.id, w) }; if (!gap) localTo = o }
                                o += 200.0
                            }
                        }
                        var readTo = to
                        if (gap) {
                            // (a failed online request still leaves the downloaded part's changes to show)
                            val online = if (online()) try { Overpass.waysAlong(RouteLimitsAhead.lineBetween(r, from, to)) } catch (e: Exception) { null } else null
                            if (online != null) online.forEach { w -> seen.putIfAbsent(w.id, w) }
                            else if (localTo > from) readTo = localTo
                            else return@withContext null
                        }
                        RouteLimitsAhead.sections(r, from, readTo, seen.values.toList(), country) to readTo
                    }
                } catch (e: Exception) { null }
                osmLimBusy = false
                if (osmLimRoute !== r) return@launch
                if (got == null) { osmLimFailAt = System.currentTimeMillis(); return@launch }
                val (secsGot, readTo) = got
                // keep what's still ahead (all of it is dropped when you're back behind it), then the new stretch
                osmLim = (if (osmLimFrom >= 0.0 && from < osmLimFrom) emptyList() else osmLim.filter { it.end > from - 500.0 && it.off < from }.map { if (it.end > from) LimitSec(it.off, from, it.ms) else it }) + secsGot
                // (what's kept starts at most 500 m before this read: being back behind that reads it again)
                osmLimFrom = if (osmLimFrom < 0.0 || from < osmLimFrom) from else max(osmLimFrom, from - 500.0)
                osmLimTo = readTo
            }
        }
        return osmLim
    }

    /** Shows (or clears) the next speed limit change [nx] (m/s to metres ahead of [at]), and any close behind it, by the limit sign and on the map. */
    private fun showNextLimit(r: Route, at: Double, nx: Pair<Double, Double>?, secs: List<LimitSec>, osm: List<LimitSec>) {
        val shown = nextLimit
        if (nx == null || !prefs.b(PreferenceKeys.NEXT_LIMIT, true)) {
            // (Settings › Alerts › Upcoming speed limits switches the sign on the map off along with the one by the speedometer)
            if (nx == null) { if (shown != null) nextLimit = null } else if (shown == null || abs(shown.first - nx.first) > 0.1 || abs(shown.second - nx.second) > 15.0) nextLimit = nx
            if (laterLimits.isNotEmpty()) laterLimits = emptyList()
            laterUpTo = -1.0
            map.clearSpeedChanges()
            return
        }
        val later = RouteLimitsAhead.following(secs, osm, at, nx)
        laterRoute = r; laterUpTo = if (later.isNotEmpty()) at + later.last().second else if (laterUpTo > at) laterUpTo else -1.0
        val was = laterLimits
        if (shown == null || abs(shown.first - nx.first) > 0.1 || abs(shown.second - nx.second) > 15.0 ||
            was.size != later.size || later.indices.any { abs(was[it].first - later[it].first) > 0.1 }) { nextLimit = nx; laterLimits = later }
        val k = if (imperial) 2.23694 else 3.6
        fun sign(n: Pair<Double, Double>): MapBinding.LimitAt? {
            val off = (at + n.second).coerceIn(0.0, r.len)
            return MapBinding.LimitAt(routePointAt(r, off) ?: return null, Math.round(n.first * k).toString(), routePointAt(r, (off - RouteLimitsAhead.LIGHT_GAP).coerceAtLeast(0.0)))
        }
        map.setSpeedChanges(listOfNotNull(sign(nx)) + later.mapNotNull { sign(it) }, limitSignStyle)
    }

    /** Finds the exact map coordinate at a distance along the route. */
    private fun routePointAt(r: Route, off: Double): LL? {
        if (r.pts.size < 2 || r.cum.size != r.pts.size) return r.pts.firstOrNull()
        var lo = 0; var hi = r.cum.lastIndex
        while (lo < hi) {
            val mid = (lo + hi) ushr 1
            if (r.cum[mid] < off) lo = mid + 1 else hi = mid
        }
        val i = (lo - 1).coerceIn(0, r.pts.lastIndex - 1)
        val span = r.cum[i + 1] - r.cum[i]
        val t = if (span > 0.0) ((off - r.cum[i]) / span).coerceIn(0.0, 1.0) else 0.0
        val a = r.pts[i]; val b = r.pts[i + 1]
        return LL(a.lat + (b.lat - a.lat) * t, a.lon + (b.lon - a.lon) * t)
    }

    private fun updateRoadInfo(p: Fix) {
        val now = System.currentTimeMillis()
        if (simMode == 0) {
            val dt = (now - lastSpdAt) / 1000.0
            if (lastSpdAt > 0 && dt in 0.3..2.5 && lastSpd > 8.0 && (lastSpd - p.speed) / dt > 3.2 && !brakeFlash) {
                brakeFlash = true
                scope.launch { delay(1400); brakeFlash = false }
            }
            lastSpd = p.speed; lastSpdAt = now
        }
        run {
            val lim = speedLimit
            val v = p.speed / demoTimes
            val tolUnits = prefs.s(PreferenceKeys.TRAFFIC_WARNING, "5").toIntOrNull() ?: 5
            val tol = tolUnits * (if (imperial) 0.44704 else 0.27778)
            val over = prefs.b(PreferenceKeys.SPEEDWARN, true) && lim != null && !limitEstimated && v > lim + tol && v > 4.0
            overLimit = over
            run {
                // (towns: limits up to 60 km/h, or 40 mph; the margin is in your units, or a share of the limit)
                val town = lim != null && lim <= (if (imperial) 40.5 * 0.44704 else 60.5 / 3.6)
                val m = prefs.s(if (town) PreferenceKeys.FLASH_TOWN else PreferenceKeys.FLASH_OUT, if (town) "10" else "15").toIntOrNull() ?: 10
                val margin = if (lim == null) 0.0 else if (prefs.b(PreferenceKeys.FLASH_PCT, false)) lim * m / 100.0 else m * (if (imperial) 0.44704 else 0.27778)
                val fl = prefs.b(PreferenceKeys.FLASH_OVER, true) && lim != null && !limitEstimated && v > 4.0 &&
                    (if (flashOver) v > lim + margin - 0.5 else v > lim + margin)
                if (fl != flashOver) flashOver = fl
            }
            val slowMore = if (prefs.b(PreferenceKeys.SAY_SLOW_DOWN, false)) prefs.s(PreferenceKeys.SLOW_DOWN_MORE, "0").toIntOrNull() ?: 0 else 0
            // one chime on going over, like other navigation apps, not one every 9 s for as long as you're over (TheDMAl #327).
            // It's ready again once you're back at the limit, or the limit changes
            if (lim == null || v <= lim || lim != beepLim) { beepArmed = true; beepLim = lim }
            if (over && beepArmed && soundMode != 2 && prefs.b(PreferenceKeys.LIMIT_SOUNDS, true) && now - lastBeep > 9000) {
                lastBeep = now; beepArmed = false
                speedChime()
                // Settings › Alerts › Say "Slow down": the words after the beep, for those who find a beep alone easy to ignore (#345)
                if (prefs.b(PreferenceKeys.SAY_SLOW_DOWN, false) && slowMore == 0) scope.launch { delay(450); speak(L.voiced { L.t("Slow down") }, true) }
            }
            // (or only once you're further over than that)
            if (slowDown.due(v, lim.takeIf { over }, tol, slowMore * (if (imperial) 0.44704 else 0.27778)) && soundMode != 2 && prefs.b(PreferenceKeys.LIMIT_SOUNDS, true)) {
                val wait = if (now - lastBeep < 700) 450L else 0L
                scope.launch { delay(wait); speak(L.voiced { L.t("Slow down") }, true) }
            }
            // a top speed of your own (Settings › Alerts › Top speed): a beep and "Slow down" once as you reach it, again after you've
            // dropped 5 below it, whatever the limit says
            val top = (prefs.s(PreferenceKeys.ALERT_TOP_SPEED, "0").toIntOrNull() ?: 0) * (if (imperial) 0.44704 else 0.27778)
            if (top > 0) {
                if (v < top - (if (imperial) 2.2 else 1.4)) topArmed = true
                else if (v >= top && topArmed && soundMode != 2 && now - lastBeep > 4000) {
                    topArmed = false; lastBeep = now
                    speedChime()
                    if (prefs.b(PreferenceKeys.SAY_TOP_SPEED, true)) scope.launch { delay(450); speak(L.voiced { L.t("Slow down") }, true) }
                    raiseAlert("limit", L.t("Top speed {0} reached", prefs.s(PreferenceKeys.ALERT_TOP_SPEED, "0")))
                }
            }
        }
        try { refreshRoad() } catch (e: Exception) { }
        val lp = limitPos
        val moving = p.speed > 0.5
        // a quick local check every few seconds (the roads around you are downloaded a few hundred metres at a time, so most
        // checks need no network): the sign changes within a few seconds of passing the real one
        if (shadow()) return
        // speed limits switched off: none shown, none looked up
        if (!limitsOn()) hideLimits() else limitSignOnMap = true
        // (the roads are already here: looked at every second, so the sign changes as you pass the real one)
        val quick = Overpass.lastLocal || Overpass.lastFile
        if (limitsOn() && !limitBusy && now - limitAt > (if (!moving) 12000L else if (quick) 1000L else 3000L) && (lp == null || Geo.dist(lp, p.pos) > (if (quick) 10 else 25)) && (moving || lp == null)) {
            limitAt = now; limitPos = p.pos; limitBusy = true
            // where the car really is: on the route line while navigating, or snapped to the road the map shows
            // (and a little ahead, as the GPS is about a second behind)
            val look = ((if (glideOnRoute) gPos else mPos)?.takeIf { Geo.dist(it, p.pos) < 40.0 } ?: p.pos)
                .let { if (quick && p.speed > 6.0) Furniture.offset(it, p.heading, min(p.speed * 0.6, 15.0)) else it }
            val routeHere = routeLimitLive()
            scope.launch {
                try {
                    val hd = if (p.speed > 2.0) p.heading else -1.0
                    val drive = p.speed > 2.0 && simMode == 0
                    val r = withContext(Dispatchers.IO) { lookUpLimit(look, hd, routeHere)?.also { if (drive) LimitCount.note(ctx, look, it) } }
                    if (r != null) {
                        if (r.wayId != 0L || r.road.isNotBlank()) noteRoad(r.road, hd); limitFails = 0
                        if (!routeLimitLive()) showLimit(r, p.pos)
                    } else if (Overpass.lastError == null) {
                        // looked fine, but you're not on a mapped road (a car park, a new estate): no road name or limit rather than the
                        // last road's
                        noteRoad("", hd)
                        if (!routeLimitLive()) showLimit(Overpass.Limit(-1.0, true), p.pos)
                    } else {
                        // keep showing the last known limit through a failed lookup; only drop it once it is clearly out of date (see [RouteLimitsAhead.tooOld])
                        val okPos = limitOkPos
                        if (!routeLimitLive() && (RouteLimitsAhead.tooOld(System.currentTimeMillis() - limitOkAt, okPos?.let { Geo.dist(it, p.pos) } ?: 0.0, limitOkHead, hd))) { speedLimit = null; limitEstimated = false }
                        // the lookup itself failed: try again soon instead of waiting until the car has moved (and let an old road name
                        // drop once it's out of date)
                        refreshRoad()
                        limitFails++
                        limitPos = null
                        limitAt = System.currentTimeMillis() + minOf(limitFails * 8000L, 60_000L)
                    }
                } finally { limitBusy = false }
            }
        }
        try { checkPolice(p) } catch (e: Exception) { }
        try { sharedTick(p) } catch (e: Exception) { }
        if (simMode == 0 && !previewing) try { TripShare.tick(scope, prefs, tripShareNow(), isCar) { toast(L.t("Trip sharing has stopped"), 3000) } } catch (e: Exception) { }
        try { checkWrongWay(p) } catch (e: Exception) { }
        try { checkAlpr(p) } catch (e: Exception) { }
        try { checkLorry() } catch (e: Exception) { }
        noteCameraBan()
        try { cruiseAverages(p, now) } catch (e: Exception) { }
        try { checkCameras(p, now) } finally { try { checkMine(p) } catch (e: Exception) { } }
    }

    private val cruiseAvg = CruiseAvg()
    private var cruiseZones: List<AvgDef> = emptyList()
    private var cruiseZonesAt: LL? = null
    /** Average speed checks with no route: said as you come up to one, as you drive in and when your average is too high (#946). */
    private fun cruiseAverages(p: Fix, now: Long) {
        if (route != null || walk != null || previewing || !prefs.b(PreferenceKeys.AVGZONES, true)) { if (cruiseZonesAt != null) { cruiseAvg.reset(); cruiseZones = emptyList(); cruiseZonesAt = null }; return }
        val had = cruiseZonesAt
        if (AvgList.ready && (had == null || Geo.dist(had, p.pos) > 2000.0)) {
            cruiseZonesAt = p.pos
            scope.launch { val l = withContext(Dispatchers.Default) { AvgList.near(listOf(p.pos)) }.orEmpty(); if (route == null) cruiseZones = l }
        }
        if (cruiseZones.isEmpty() && !cruiseAvg.inside) return
        when (val e = cruiseAvg.tick(cruiseZones, p.pos, p.heading, p.speed, now, max(500.0, p.speed * 18.0), speedLimit)) {
            null -> return
            is CruiseAvg.Event.Ahead -> {
                chime(android.media.ToneGenerator.TONE_PROP_PROMPT)
                raiseAlert("avg", L.t("Average speed check ahead, {0} long", Geo.fmtDist(e.lengthM, imperial)), 6000)
                speak(L.voiced { L.t("Average speed check ahead") }, true)
            }
            is CruiseAvg.Event.Entered -> {
                chime(android.media.ToneGenerator.TONE_PROP_PROMPT)
                raiseAlert("avg", L.t("Average speed check for {0}", Geo.fmtDist(e.lengthM, imperial)), 6000)
                speak(L.voiced { L.t("Average speed check for {0}", Geo.spoken(e.lengthM, imperial)) }, true)
            }
            CruiseAvg.Event.Over -> { chime(android.media.ToneGenerator.TONE_PROP_BEEP2); speak(L.voiced { L.t("Your average speed is over the limit") }, true) }
            CruiseAvg.Event.Ended -> toast(L.t("End of average speed check"), 2500)
        }
    }

    /** The app's own speed cameras: fetched round you, drawn, and warned about as you come up to one. */
    private fun checkCameras(p: Fix, now: Long) {
        if (!camerasOn()) { cameraDist = null; clearHeldAlert("camera"); if (cameras.isNotEmpty() || !camsShown.isNullOrEmpty()) { cameras = emptyList(); camsShown = null; map.setCameras(emptyList()) }; camPos = null; return }
        val cp = camPos
        if (now - camAt > 120000 && (cp == null || Geo.dist(cp, p.pos) > 2500)) {
            camAt = now; camPos = p.pos
            // the cameras within 6 km: warned about as you approach, and drawn on the map (route or not)
            scope.launch {
                val found = withContext(Dispatchers.IO) { SpeedCams.near(p.pos, 6000.0) ?: localCameras(p.pos, 6000.0) ?: Overpass.cameras(p.pos, 6000) }
                // a failed lookup (weak signal, busy server) keeps the ones already shown and tries again in about half a minute
                if (found == null) { camAt = System.currentTimeMillis() - 90_000L; camPos = null }
                else { aroundCams = found; mergeCams() }
            }
        }
        // the cameras on the map follow the route coming and going, and the ones you've passed drop off
        if (now - camsMergedAt > 4000L) { camsMergedAt = now; mergeCams() }
        var best: LL? = null
        var bestD = 1e9
        var bestOff = -1.0
        // warned in good time: at least 500 m (or 1 km, in Settings), or about 18 seconds ahead at speed
        val warnAt = CamWarn.at(prefs.s(PreferenceKeys.CAM_WARN, "normal"), p.speed)
        // the next camera a little further on, whose roads are looked up now so its warning isn't late (one at a time)
        var soon: LL? = null
        var soonD = warnAt + CamWarn.AHEAD
        val rc = routeCams
        if (navigatingNow()) {
            // #286: while navigating, only announce cameras matched to this route; an empty match is not permission to
            // fall back to nearby cameras, which may belong to a parallel or opposite road.
            if (onRouteNow && rc.isNotEmpty()) {
            // on a route: the cameras along it, by distance along the road (works round bends, where "straight ahead" doesn't)
            // the cameras that start or end an average speed check (or stand along one) are announced as the check, not as a plain
            // camera: both used the same banner, so "Speed camera" came up first and hid "Average speed check" (GitHub #107)
            val zones = if (prefs.b(PreferenceKeys.AVGZONES, true)) placed?.takeIf { it.route === route }?.avg.orEmpty() else emptyList()
            for ((c, off) in rc) {
                val ahead = off - max(curProg, if (glideOnRoute && glideRoute === route) gProg else 0.0)
                if (ahead > warnAt && ahead < soonD && !CamRoads.knows(c)) { soon = c; soonD = ahead }
                if (ahead < -15.0 || ahead > warnAt || ahead >= bestD) continue
                if (!camFacesUs(c, p.heading, ahead, p.speed, warnAt)) continue
                if (zones.any { off >= it.start - 150.0 && off <= it.end + 150.0 }) continue
                best = c; bestD = max(0.0, ahead); bestOff = off
            }
            }
        } else if (p.speed > 3.0) {
            for (c in cameras) {
                val d = Geo.dist(p.pos, c)
                if (d < soonD && cruiseZones.isNotEmpty() && cruiseAvg.starts(cruiseZones, c, p.heading)) continue
                val early = d > warnAt && d < soonD && !CamRoads.knows(c)
                if (!early && (d > warnAt || d >= bestD)) continue
                val diff = abs(((Geo.bearing(p.pos, c) - p.heading + 540.0) % 360.0) - 180.0)
                if (early) { if (diff < 30.0) { soon = c; soonD = d }; continue }
                // ahead of you and close to the line you're driving along (how far to the side, not an angle: 35 degrees is 280 m
                // to the side at 500 m, so cameras on other roads set off alerts). A little more room close in, where the camera
                // is often beside the road
                val side = d * kotlin.math.sin(Math.toRadians(diff))
                if (diff < 80.0 && side < (if (d < 150.0) 40.0 else 30.0) && camFacesUs(c, p.heading, d, p.speed, warnAt)) { best = c; bestD = d }
            }
        } else if (cameraDist != null) return
        soon?.let { CamRoads.by(ctx, it) }
        // (with no route: less what you've driven since the position was measured)
        if (best != null && bestOff < 0.0) bestD = max(0.0, bestD - p.speed * (fixLate + 0.5))
        camOnRoute = bestOff
        cameraDist = if (best != null) bestD.toInt() else null
        if (best == null) clearHeldAlert("camera")
        val red = best != null && Overpass.isRedLight(best)
        if (cameraRed != red) cameraRed = red
        if (best != null) {
            if (camAlerted.size > 100) camAlerted.clear()
            // (Settings › Alerts › Cameras: chime, voice, both or neither, and the pop-up on or off, #436)
            val how = prefs.s(PreferenceKeys.CAM_HOW, "both")
            val camChime = how == "both" || how == "chime"
            if (camAlerted.add(best)) {
                if (camChime) chime(android.media.ToneGenerator.TONE_PROP_PROMPT)
                val ahead = L.t(if (red) "Red-light camera ahead" else "Speed camera ahead")
                if (prefs.b(PreferenceKeys.CAM_POPUP, true)) raiseAlert("camera", ahead, stay = prefs.b(PreferenceKeys.CAM_POPUP_STAY, false))
                if (how == "both" || how == "voice") speak(L.voiced { L.t(if (red) "Red-light camera ahead" else "Speed camera ahead") }, true)
                // first seen already close (just joined the road): the spoken warning is enough, no beep straight after it
                if (bestD <= max(80.0, p.speed * 4.0)) camNearBeeped.add(best) }
            // a second short beep just before the camera (about 4 seconds out, at least 80 m), so the first warning about 500 m
            // ahead isn't the only one (GitHub #268). Only for cameras already announced, and only once each
            else if (bestD <= max(80.0, p.speed * 4.0)) {
                if (camNearBeeped.size > 100) camNearBeeped.clear()
                if (camNearBeeped.add(best) && camChime) chime(android.media.ToneGenerator.TONE_PROP_BEEP2)
            }
        }
    }

    private fun trackParking(p: Fix) {
        if (simMode != 0) return
        val now = System.currentTimeMillis()
        // ---- trip recording ----
        if (tripOn) {
            val last = tripLast
            if (last != null) {
                val d = Geo.dist(last, p.pos)
                if (d in 2.0..250.0) tripDistance += d
            }
            tripLast = p.pos
            if (p.speed > 1.0) tripMoveSec += 1
            if (p.speed / demoTimes > tripTop) tripTop = p.speed / demoTimes
            val lp = tripPts.lastOrNull()
            if (lp == null || Geo.dist(lp, p.pos) > tripGap) {
                tripPts.add(p.pos)
                // a very long trip: every other point goes and they're kept twice as far apart, so the whole road still fits
                if (tripPts.size >= 4000) { tripPts = ArrayList(tripPts.filterIndexed { i, _ -> i % 2 == 0 }); tripGap *= 2.0 }
            }
            if (tripMoveSec >= breakNext && prefs.b(PreferenceKeys.BREAKREMIND, true)) {
                val hrs = breakNext / 3600
                breakNext += 7200
                raiseAlert("break", L.t("You have been driving for {0} hours. Time for a break?", hrs), 8000)
                speak(L.voiced { L.t("You have been driving for {0} hours. Consider taking a break.", hrs) }, true)
                if (route == null) loadNearby("fuel", false)
            }
        } else if (p.speed > 3.0) {
            tripOn = true; tripT0 = now; tripDistance = 0.0; tripMoveSec = 0; tripTop = p.speed; tripLast = p.pos
            breakNext = 7200L; tripPts = arrayListOf(p.pos); tripGap = 25.0
        }
        // ---- end of trip (stopped for two minutes) ----
        if (startFrom == null) moving.tick(p.speed, android.os.SystemClock.elapsedRealtime()).let { if (it != onDrive) onDrive = it }
        if (p.speed > 4.0) { drove = true; stillSince = 0L }
        else if (p.speed < 0.8 && drove) {
            if (stillSince == 0L) stillSince = now
            else if (now - stillSince > 120_000) {
                if (tripOn && tripDistance > 300) {
                    trips.add(Trip(tripT0, stillSince, tripDistance, tripMoveSec, tripTop, tripDest))
                    // the road of this trip is kept for "Save as my route" in the Trip log (the last 8 trips)
                    val road = ArrayList(tripPts).apply { tripLast?.let { add(it) } }; val startedAt = tripT0
                    scope.launch(Dispatchers.IO) { try { TripRoutes.write(ctx, startedAt, road) } catch (e: Exception) { } }
                }
                // on a phone (not a head unit, which stays in the car): remember where the car is, for "Your car" once you've walked
                // off (it used to be only when Android Auto disconnected)
                if (tripOn && tripDistance > 300 && onPhone()) try {
                    val old = prefs.s(PreferenceKeys.PARKED_SPOT, "").split(',').getOrNull(2)?.toLongOrNull() ?: 0L
                    if (now - old > 10 * 60_000L) prefs.put(PreferenceKeys.PARKED_SPOT, String.format(java.util.Locale.US, "%.6f,%.6f,%d", p.pos.lat, p.pos.lon, now))
                } catch (e: Exception) { }
                tripOn = false
                drove = false; stillSince = 0L
            }
        }
        if (dest != null) tripDest = dest?.let { HereSearch.keep(it) }?.name.orEmpty()
    }

    /** A phone rather than a head unit: it has a phone line and a phone-sized screen (and isn't drawing the car screen). */
    fun onPhone(): Boolean = !isCar && try {
        ctx.packageManager.hasSystemFeature(android.content.pm.PackageManager.FEATURE_TELEPHONY) && ctx.resources.configuration.smallestScreenWidthDp < 600
    } catch (e: Exception) { false }

    /** Finds [q] and starts routing there (used for calendar appointments). */
    fun routeToText(q: String, then: () -> Unit) {
        if (!online()) { toast(L.t("No signal to search for that"), 4000); return }
        scope.launch {
            try {
                val p = withContext(Dispatchers.IO) { netGeocode(countryCode(), q, fix?.pos ?: map.center()) }.firstOrNull()
                if (p == null) toast(L.t("Could not find \"{0}\"", q), 3500) else { then(); startRoute(p) }
            } catch (e: Exception) { toast(L.t("Search failed: {0}", e.message), 4000) }
        }
    }

    /** Finds a place by text and returns it with the driving time in minutes from here. */
    suspend fun travelTo(q: String): Pair<Place, Int>? = withContext(Dispatchers.IO) {
        try {
            val from = fix?.pos ?: return@withContext null
            val pl = netGeocode(countryCode(), q, from).firstOrNull() ?: return@withContext null
            val r = netRoutes(from, pl.pos, false).firstOrNull() ?: return@withContext null
            Pair(pl, Math.round(r.time / 60.0).toInt())
        } catch (e: Exception) { null }
    }

    // ---- nearby fuel / charging / parking ----
    /** [back]: closed with its ✕, so the map goes back to following you if it was before the places were shown. */
    fun clearNearby(back: Boolean = false) {
        val refollow = back && nearbyFitted && nearbyWasFollowing && route == null
        nearbyFitWanted = false; nearbyFitted = false; nearbySel = -1
        nearbyGen++; nearby = emptyList(); nearbyKind = null; nearbyBusy = false; stopMode = false; nearbyFor = ""; fuelAll = emptyList()
        if (refollow) try { recenter() } catch (e: Exception) { }
    }

    /** The pin number of the [i]th place in the list (1 to 10), or 0 for none: only the first ten, and not your folders or tracks. */
    fun nearbyPinNo(i: Int): Int {
        val k = nearbyKind ?: return 0
        if (isCar || i >= 10 || k.startsWith("places") || k.startsWith("tracks")) return 0
        val w = nearby.getOrNull(i)?.place?.web ?: return 0
        return if (w.startsWith("folder:") || w.startsWith("gpx:")) 0 else i + 1
    }

    /**
     * Puts the first ten places found on the map as numbered pins (the picked one bigger, with a dotted line from you), the
     * same pins as "See all locations". With [fit] and no route, the map zooms out once to show you and all of them beside the
     * list; on a route it keeps following you, so it doesn't jump away while you drive.
     */
    private fun drawNearby(fit: Boolean) {
        if (isCar || chain != null || chainBusy) return
        val list = nearby
        val pins = ArrayList<MapBinding.ChainPin>()
        val pts = ArrayList<LL>()
        for (i in list.indices) {
            val no = nearbyPinNo(i)
            if (no == 0) continue
            val pl = list[i].place
            pins += MapBinding.ChainPin(pl.pos, no.toString(), null, i == nearbySel, numbered = true)
            pts += pl.pos
        }
        if (pins.isEmpty()) {
            if (nearbyPins) { nearbyPins = false; try { map.clearChain() } catch (e: Exception) { } }
            return
        }
        nearbyPins = true
        try { map.showChain(pins, if (nearbySel >= 0) fix?.pos else null) } catch (e: Exception) { }
        if (fit && route == null) {
            nearbyFitWanted = false
            if (!nearbyFitted) nearbyWasFollowing = following
            following = false
            nearbyFitted = true
            try { map.fitChain(pts + listOfNotNull(fix?.pos), layoutMirrored) } catch (e: Exception) { }
        }
    }

    /** A row picked in the list: its pin is picked on the map too. */
    fun selectNearby(i: Int) { nearbySel = i; drawNearby(false) }

    /** A numbered pin tapped: picks its row; tapped again, it goes there (or adds it as a stop), as a second tap on the row does. */
    fun nearbyTapped(no: Int) {
        val i = (0 until nearby.size).firstOrNull { nearbyPinNo(it) == no } ?: return
        if (nearbySel != i) { selectNearby(i); return }
        val p = nearby[i].place
        if (stopMode || route != null) addStop(p) else startRoute(p)
    }

    private fun distToRoute(r: Route, p: LL): Double {
        var best = 1e9
        var i = lastIdx.coerceIn(0, max(0, r.pts.size - 1))
        while (i < r.pts.size) { best = min(best, Geo.dist(r.pts[i], p)); i += 3 }
        return best
    }

    /**
     * Finds fuel, chargers, parking, food, coffee, toilets or services. With a route, it looks along the road ahead
     * (sorted by how far ahead, with roughly how long the detour adds); otherwise around you.
     * Fuel uses live Fuel Finder prices when you have added your Fuel Finder details in Settings.
     */
    /**
     * One tap from the stops box: finds [kind] along the route ahead and adds the best one as a stop straight away (fuel: the
     * cheapest once a little detour time is counted; everything else: the shortest detour), so nothing needs typing while driving.
     */
    fun addBestStop(kind: String) { loadNearby(kind, false, pickBest = true) }

    fun loadNearby(kind: String, nearDest: Boolean, pickBest: Boolean = false) {
        if (kind == "places" || kind == "tracks" || kind.startsWith("places:") || kind.startsWith("tracks:")) { listMine(kind); return }
        val centre = (if (nearDest) dest?.pos else null) ?: fix?.pos ?: map.center() ?: run { toast(L.t("No position yet")); return }
        val origin = fix?.pos ?: centre
        val rt = route
        val alongRoute = rt != null && !nearDest && kind != "parking"
        val progress = if (rt != null && !previewing) curProgress else 0.0
        // chargers: how far off the route to look (Settings › Your electric car › Charger detour, #343): minutes of detour, 0 = as before
        val evDetour = if (kind == "charging" && alongRoute) prefs.i(PreferenceKeys.EV_DETOUR_MIN, 0) else 0
        val evOffM = if (evDetour > 0) (evDetour - 1) * 330.0 else 0.0
        // (services are miles apart: a 6 km circle found none, or only an apartment block, #446)
        val radius = if (nearDest) 900 else if (kind == "parking") 2000 else if (kind == "toilets" || kind == "coffee") 3000 else if (kind == "groceries") 5000 else if (kind == "services") 30_000 else PlaceWords.of(kind)?.radius ?: 6000
        val fuelType = prefs.s(PreferenceKeys.FUEL_TYPE, "E10")
        // (Fuel Finder has no E85 prices, and its station list would show every station rather than ones selling it)
        val fuelLive = kind == "fuel" && FuelFinder.configured(prefs) && fuelType != "E85" && fuelType != "LPG"
        nearbyKind = kind; nearbyBusy = true; nearbySel = -1; nearbyFitWanted = false; nearby = emptyList(); nearbyFor = ""; fuelAll = emptyList()
        // (closed, or another kind asked for, before the answer came: it is dropped)
        val asked = ++nearbyGen
        // (the map zooms out to the places once they're found: not while picking the best stop on its own)
        nearbyFitWanted = !pickBest && !isCar
        val road by lazy { if (alongRoute && rt != null) RouteExtras.line(rt, progress, progress + 80_000.0, 1000.0, 90) else emptyList() }
        val warm = if (kind == "charging") (if (road.size > 1) road.let { l -> warmLiveChargers(3.0) { l } } else warmLiveChargers(radius / 1000.0) { listOf(centre) }) else null
        scope.launch {
            try {
                // the search runs on its own, and the 30 s limit just stops waiting for it: a blocked network read used to hold the
                // limit up too (the timeout can't end a read that's waiting on a server), so a busy server left it spinning for minutes
                val mwOnly = kind == "services" && servicesMotorwayOnly
                val work = searchScope.async {
                    if (kind.startsWith(PlaceWords.WORD)) return@async namedNearby(kind.removePrefix(PlaceWords.WORD), centre, origin, rt.takeIf { alongRoute }, progress)
                    // motorway services only, along the route: the ones already found for it (the services card's), at once
                    if (mwOnly && alongRoute && rt != null) {
                        val pl = placed?.takeIf { it.route === rt }
                        val mine = pl?.services.orEmpty().filter { it.poi.kind == "services" && it.off > progress - 100.0 && it.side < 1200.0 }
                            .sortedBy { it.off }.map { Nearby(Place(it.poi.name, "", it.poi.pos), it.off - progress, "", detourMin = detour(it.side), ahead = true) }
                        if (mine.isNotEmpty()) return@async mine
                    }
                    // motorway services only: straight from OpenStreetMap's service areas (not the shops and flats the other services
                    // searches bring back), along the route ahead or round you (#446)
                    if (mwOnly) {
                        if (alongRoute && rt != null) {
                            val line = RouteExtras.line(rt, progress, progress + 120_000.0, 1500.0, 60)
                            val raw = osmAlong("services_mw", line, 1200)
                            return@async raw.mapNotNull { n ->
                                val pr = RouteExtras.project(rt, n.place.pos, 1500.0, progress) ?: return@mapNotNull null
                                if (pr.first < progress - 100) null else n.copy(dist = pr.first - progress, detourMin = detour(pr.second), ahead = true)
                            }
                        }
                        return@async osmNearby("services_mw", centre, radius).map { it.copy(dist = Geo.dist(origin, it.place.pos)) }
                    }
                    if (fuelLive) {
                        try { FuelFinder.refresh(ctx, prefs) } catch (e: Exception) { /* use what is stored */ }
                        val st = FuelFinder.stations(ctx)
                        if (st.isNotEmpty()) {
                            val out = ArrayList<Nearby>()
                            // only stations inside the box around the next 120 km of route are checked against the route itself
                            var bMinLat = 90.0; var bMaxLat = -90.0; var bMinLon = 180.0; var bMaxLon = -180.0
                            if (alongRoute && rt != null) for (i in rt.pts.indices) {
                                if (rt.cum[i] < progress - 200 || rt.cum[i] > progress + 120_000) continue
                                val q = rt.pts[i]
                                bMinLat = min(bMinLat, q.lat); bMaxLat = max(bMaxLat, q.lat); bMinLon = min(bMinLon, q.lon); bMaxLon = max(bMaxLon, q.lon)
                            }
                            for (s0 in st) {
                                if (alongRoute && rt != null) {
                                    if (s0.pos.lat < bMinLat - 0.015 || s0.pos.lat > bMaxLat + 0.015 || s0.pos.lon < bMinLon - 0.025 || s0.pos.lon > bMaxLon + 0.025) continue
                                    val pr = RouteExtras.project(rt, s0.pos, 1500.0, progress) ?: continue
                                    if (pr.first < progress - 100 || pr.first - progress > 120_000) continue
                                    val price = FuelFinder.priceOf(ctx, s0.id, fuelType)
                                    out += Nearby(Place(s0.name, listOf(s0.brand, s0.postcode).filter { it.isNotBlank() && it != s0.name }.joinToString(" · "), s0.pos),
                                        pr.first - progress, priceExtra(price, s0.motorway), price?.pence, detour(pr.second), true)
                                } else {
                                    val dd = Geo.dist(centre, s0.pos)
                                    if (dd > radius) continue
                                    val price = FuelFinder.priceOf(ctx, s0.id, fuelType)
                                    out += Nearby(Place(s0.name, listOf(s0.brand, s0.postcode).filter { it.isNotBlank() && it != s0.name }.joinToString(" · "), s0.pos),
                                        Geo.dist(origin, s0.pos), priceExtra(price, s0.motorway), price?.pence)
                                }
                            }
                            if (out.isNotEmpty()) return@async out
                        }
                    }
                    // outside the UK: live prices from the country's own price service (France, Austria, Germany with a key)
                    val cc = detectedCountry.uppercase()
                    if (kind == "fuel" && cc != "GB" && EuFuel.supported(cc, prefs) && EuFuel.hasFuel(cc, fuelType) && online()) {
                        val eu = if (alongRoute && rt != null) EuFuel.along(cc, prefs, RouteExtras.line(rt, progress, progress + 60_000.0, 1500.0, 45), fuelType)
                            else EuFuel.near(cc, prefs, centre, radius / 1000 + 1, fuelType)
                        val out = ArrayList<Nearby>()
                        for (s0 in eu) {
                            if (alongRoute && rt != null) {
                                val pr = RouteExtras.project(rt, s0.pos, 1500.0, progress) ?: continue
                                if (pr.first < progress - 100) continue
                                out += Nearby(Place(s0.name, s0.sub, s0.pos), pr.first - progress, "", s0.cents, detour(pr.second), true, unit = EuFuel.unit(cc))
                            } else if (Geo.dist(centre, s0.pos) <= radius) out += Nearby(Place(s0.name, s0.sub, s0.pos), Geo.dist(origin, s0.pos), "", s0.cents, unit = EuFuel.unit(cc))
                        }
                        if (out.isNotEmpty()) return@async out
                    }
                    // lorry parks and services that take lorries: OpenStreetMap only (TomTom's and Mapbox's place searches don't tell them apart)
                    if (kind == "lorrypark") {
                        return@async if (alongRoute && rt != null) {
                            osmAlong("lorrypark", RouteExtras.line(rt, progress, progress + 120_000.0, 1500.0, 60), 1500).mapNotNull { n ->
                                val pr = RouteExtras.project(rt, n.place.pos, 2000.0, progress) ?: return@mapNotNull null
                                if (pr.first < progress - 100) null else n.copy(dist = pr.first - progress, detourMin = detour(pr.second), ahead = true)
                            }
                        } else osmNearby("lorrypark", centre, 25_000).map { it.copy(dist = Geo.dist(origin, it.place.pos)) }
                    }
                    // bioethanol: only stations mapped as selling E85 (TomTom's search can't tell which do)
                    val e85 = kind == "fuel" && (fuelType == "E85" || fuelType == "LPG")
                    // (LPG the same way: stations mapped as selling it, where no price service covers the country: TheDMAI)
                    val osmKind = if (fuelType == "LPG") "fuel_lpg" else "fuel_e85"
                    if (e85) {
                        return@async if (alongRoute && rt != null) {
                            osmAlong(osmKind, RouteExtras.line(rt, progress, progress + 60_000.0, 1500.0, 45), 1500).mapNotNull { n ->
                                val pr = RouteExtras.project(rt, n.place.pos, 2000.0, progress) ?: return@mapNotNull null
                                if (pr.first < progress - 100) null else n.copy(dist = pr.first - progress, detourMin = detour(pr.second), ahead = true)
                            }
                        } else osmNearby(osmKind, centre, 15_000).map { it.copy(dist = Geo.dist(origin, it.place.pos)) }
                    }
                    // TomTom's place search first (quick, and it knows the detour time along a route); OpenStreetMap if that fails
                    if (hasOnline && online()) {
                        val tt = try {
                            if (alongRoute && rt != null && provider == "tomtom") {
                                val line = RouteExtras.line(rt, progress, progress + 80_000.0, 600.0, 140)
                                TomTomRest.poiAlong(apiKey, kind, line, if (evDetour > 0) evDetour * 60 else 900).mapNotNull { (n, secs) ->
                                    val pr = RouteExtras.project(rt, n.place.pos, 3000.0, progress) ?: return@mapNotNull null
                                    if (pr.first < progress - 100) null
                                    else n.copy(dist = pr.first - progress, detourMin = if (secs >= 0) Math.round(secs / 60.0).toInt() else detour(pr.second), ahead = true)
                                }
                            } else if (alongRoute && rt != null) null   // (OpenStreetMap does it below)
                            else netPoiNearby(kind, centre, radius).map { it.copy(dist = Geo.dist(origin, it.place.pos)) }
                        } catch (e: Exception) { null }
                        if (!tt.isNullOrEmpty()) return@async tt
                    }
                    if (alongRoute && rt != null) {
                        val line = RouteExtras.line(rt, progress, progress + 60_000.0, 1500.0, 45)
                        val raw = osmAlong(kind, line, if (evOffM > 900.0) evOffM.toInt() else if (kind == "services") 400 else 900)
                        raw.mapNotNull { n ->
                            val pr = RouteExtras.project(rt, n.place.pos, maxOf(1200.0, evOffM), progress) ?: return@mapNotNull null
                            if (pr.first < progress - 100) null else n.copy(dist = pr.first - progress, detourMin = detour(pr.second), ahead = true)
                        }
                    } else osmNearby(kind, centre, radius).map { it.copy(dist = Geo.dist(origin, it.place.pos)) }
                }
                val found = kotlinx.coroutines.withTimeoutOrNull(30_000L) { work.await() }
                if (asked != nearbyGen) { work.cancel(); return@launch }
                val list = if (kind == "charging") withLiveSites(found, warm, !(alongRoute && rt != null), { p -> if (alongRoute && rt != null) road.size > 1 && NearFiles.off(road, p) <= maxOf(2000.0, evOffM) else Geo.dist(centre, p) <= radius }) { n ->
                        // (picking the best stop on its own: only a quick charger will do)
                        if (pickBest && (kwRe.find(n.extra)?.groupValues?.get(1)?.toDoubleOrNull() ?: 0.0) < 43.0) null else
                        if (alongRoute && rt != null) RouteExtras.project(rt, n.place.pos, maxOf(2500.0, evOffM + 500.0), progress)?.takeIf { it.first >= progress - 100 }
                            ?.let { n.copy(dist = it.first - progress, detourMin = detour(it.second), ahead = true) }
                        else n.copy(dist = Geo.dist(origin, n.place.pos))
                    }?.let { l -> withContext(Dispatchers.Default) { filterChargers(l) } }
                    else if (mwOnly) found?.filter { !notServices.containsMatchIn(it.place.name) && !notServices.containsMatchIn(it.extra) }
                    else found
                if (list == null) { work.cancel(); toast(L.t("Search took too long. Check the signal and try again."), 4000); clearNearby(); return@launch }
                if (pickBest) {
                    val open = list.filter { it.ahead || route == null }
                    val want = if (kind == "fuel") fuelWanted() else emptyList()
                    val ahead = if (want.isEmpty()) open else open.filter { FuelBrands.hit(want, it.place.name, it.place.sub, it.extra) }.ifEmpty { open }
                    val best = if (ahead.any { it.price != null }) ahead.filter { it.price != null && it.detourMin in 0..10 }.minByOrNull { (it.price ?: 999.0) + it.detourMin }
                        else ahead.filter { it.detourMin >= 0 }.minByOrNull { it.detourMin * 1000.0 + it.dist / 100.0 } ?: ahead.minByOrNull { it.dist }
                    nearbyBusy = false
                    if (best == null) { toast(L.t("Nothing found along the route ahead"), 3000); clearNearby() }
                    else { clearNearby(); addStop(best.place) }
                    return@launch
                }
                // ("Eiffel Tower near me": nothing of that name about, so it's looked for anywhere)
                if (list.isEmpty() && !isCar && kind.startsWith(PlaceWords.WORD)) {
                    val name = kind.removePrefix(PlaceWords.WORD)
                    clearNearby(); externalQuery = name; search(name)
                    return@launch
                }
                nearby = sortNearby(if (kind == "fuel") myFuel(list) else list).take(15)
                if (kind == "charging") fillChargerAvailability()
                if (nearby.isEmpty()) toast(L.t(if (alongRoute) "Nothing found along the route ahead" else "Nothing found nearby"), 3000)
            } catch (e: Exception) { if (asked == nearbyGen) toast(searchFailText(e), 4500) }
            finally { if (asked == nearbyGen || nearbyKind == null) nearbyBusy = false }
        }
    }
    @Volatile private var nearbyGen = 0L

    /** The zoom you've set with + and - becomes your normal zoom when not on a route (Settings > Map look to change or reset). */
    fun saveZoomAsDefault() {
        val v = (defaultZoom + zoomOffset).coerceIn(-2.0, 2.0)
        prefs.put(PreferenceKeys.DEFAULT_ZOOM, String.format(java.util.Locale.US, "%.2f", v))
        zoomOffset = 0.0
        rememberFreeZoom()
        fix?.let { onPosition(it, true) }
        toast(L.t("This is now your default zoom. Change or reset it in Settings > Map style").replace(L.t("Map style"), L.t("Zoom & tilt")), 4500)
    }

    /** Phone: sends [p] to the paired head unit, which offers to start it (next time it's on, within 12 hours). */
    fun sendToCar(p: Place) {
        if (!keepable(p, if (route != null) via else emptyList())) return
        val code = prefs.s(PreferenceKeys.LINK_CODE, "")
        if (code.isBlank()) { toast(L.t("Pair with your car first: Settings > Places & trips"), 4000); return }
        scope.launch {
            try {
                // the planned trip goes along when it's to this place: the stops and the road picked
                val trip = route != null && dest?.let { Geo.dist(it.pos, p.pos) < 30.0 } == true
                val stops = if (trip) HereSearch.keep(via) ?: emptyList() else emptyList()
                val road = if (trip) route?.let { com.headunit.launcher.ui.viaOf(it) }.orEmpty() else ""
                withContext(Dispatchers.IO) { CarLink.send(code, HereSearch.keep(p) ?: return@withContext, stops, road) }
                toast(L.t("Sent to your car: {0}", p.name), 3500)
                if (previewing) endRoute()
            } catch (e: Exception) { toast(L.t("Couldn't send it: ") + (e.message ?: "no signal"), 4500) }
        }
    }

    // ---- recent multi-stop journeys: keep the destination and every stop so the same trip can be planned again ----
    class JourneyHistory(val id: Long, val dest: Place, val stops: List<Place>)

    fun journeyHistory(): List<JourneyHistory> = try {
        val a = org.json.JSONArray(prefs.s("journey_history", "[]"))
        (0 until a.length()).mapNotNull { i ->
            try {
                val o = a.getJSONObject(i)
                val v = o.optJSONArray("v") ?: org.json.JSONArray()
                JourneyHistory(o.optLong("id"), placeOf(o.getJSONObject("d")),
                    (0 until v.length()).map { placeOf(v.getJSONObject(it)) })
            } catch (e: Exception) { null }
        }.sortedByDescending { it.id }.take(8)
    } catch (e: Exception) { emptyList() }

    private fun rememberMultiStopJourney() {
        val d = dest?.let { HereSearch.keep(it) } ?: return
        val stops = HereSearch.keep(via) ?: return
        if (stops.isEmpty()) return
        val old = journeyHistory().filterNot { h ->
            Geo.dist(h.dest.pos, d.pos) < 30.0 && h.stops.size == stops.size &&
                h.stops.zip(stops).all { Geo.dist(it.first.pos, it.second.pos) < 30.0 }
        }
        val now = System.currentTimeMillis()
        val a = org.json.JSONArray()
        (listOf(JourneyHistory(now, d, stops)) + old).take(8).forEach { h ->
            a.put(org.json.JSONObject().put("id", h.id).put("d", placeJson(h.dest))
                .put("v", org.json.JSONArray().apply { h.stops.forEach { put(placeJson(it)) } }))
        }
        // Keep this separate from saved routes and single-place recents: it records a journey actually started.
        prefs.put("journey_history", a.toString())
    }

    fun startJourneyHistory(journey: JourneyHistory) {
        via = journey.stops.toList()
        startRoute(journey.dest, keepVia = true)
    }

    fun removeJourneyHistory(journey: JourneyHistory) {
        val a = org.json.JSONArray()
        journeyHistory().filterNot { it.id == journey.id }.forEach { h ->
            a.put(org.json.JSONObject().put("id", h.id).put("d", placeJson(h.dest))
                .put("v", org.json.JSONArray().apply { h.stops.forEach { put(placeJson(it)) } }))
        }
        prefs.put("journey_history", a.toString())
    }

    // ---- saved routes: a destination with its stops and the road picked, to plan again later (with that day's traffic) ----
    class SavedRoute(val name: String, val dest: Place, val stops: List<Place>, val via: String)

    private fun placeJson(p: Place) = PlacePin.write(p)
    private fun placeOf(q: org.json.JSONObject) = PlacePin.read(q)

    fun savedRoutes(): List<SavedRoute> = try {
        val a = org.json.JSONArray(prefs.s(PreferenceKeys.PLACES_ROUTES, "[]"))
        (0 until a.length()).mapNotNull { i ->
            try {
                val o = a.getJSONObject(i)
                val vs = o.optJSONArray("v")
                SavedRoute(o.optString("name"), placeOf(o.getJSONObject("d")),
                    if (vs == null) emptyList() else (0 until vs.length()).map { placeOf(vs.getJSONObject(it)) }, o.optString("r"))
            } catch (e: Exception) { null }
        }
    } catch (e: Exception) { emptyList() }

    private fun writeRoutes(list: List<SavedRoute>) {
        val a = org.json.JSONArray()
        list.forEach { r ->
            a.put(org.json.JSONObject().put("name", r.name).put("d", placeJson(r.dest)).put("r", r.via)
                .put("v", org.json.JSONArray().apply { r.stops.forEach { put(placeJson(it)) } }))
        }
        prefs.put(PreferenceKeys.PLACES_ROUTES, a.toString())
    }

    private fun sameRoute(a: SavedRoute, d: Place, stops: List<Place>, road: String) =
        Geo.dist(a.dest.pos, d.pos) < 30.0 && HereSearch.kept(a.dest) == HereSearch.kept(d) && a.via == road && a.stops.size == stops.size && a.stops.zip(stops).all { Geo.dist(it.first.pos, it.second.pos) < 30.0 }

    /** The route being planned now is already among the saved routes. */
    fun routeIsSaved(): Boolean {
        val d = dest?.let { HereSearch.keep(it) } ?: return false
        val stops = HereSearch.keep(via) ?: return false
        val road = route?.let { com.headunit.launcher.ui.viaOf(it) }.orEmpty()
        return savedRoutes().any { sameRoute(it, d, stops, road) }
    }

    /** Saves the route being planned (destination, stops and the road picked), or takes it off again if it's saved already. */
    fun toggleSaveRoute() {
        if (!keepable(dest, via)) return
        val d = HereSearch.keep(dest ?: return) ?: return
        val stops = HereSearch.keep(via) ?: return
        val road = route?.let { com.headunit.launcher.ui.viaOf(it) }.orEmpty()
        val cur = savedRoutes()
        if (cur.any { sameRoute(it, d, stops, road) }) {
            writeRoutes(cur.filterNot { sameRoute(it, d, stops, road) })
            toast(L.t("Removed from saved routes"), 2000)
            return
        }
        val name = if (road.isNotBlank()) L.t("{0} via {1}", d.name, road) else d.name
        writeRoutes(listOf(SavedRoute(name, d, stops, road)) + cur.take(19))
        toast(L.t("Route saved: {0}", name), 2500)
    }

    // ---- a favourite's new address (Inaccurate21, #867) ----
    /** The favourite whose new spot is being picked on the map: the settings step aside and the map stays where it's moved. */
    var pinPick by mutableStateOf<Place?>(null)
        private set
    private var pinFollowed = false

    fun startPin(f: Place) {
        pinFollowed = following
        pinPick = f; following = false
        // (once the map is drawing again, with nothing kept clear at its edges, so its middle is the middle of the screen)
        scope.launch { delay(120); if (pinPick === f) map.cameraTo(f.pos, 0.0, 0.0, 17.0, 350, 0.0) }
    }

    /** Back to the settings; with [at] the favourite moves there, [address] being what was found for it ("" for none). */
    fun endPin(at: LL? = null, address: String = "") {
        val f = pinPick ?: return
        pinPick = null
        if (at != null) moveFavourite(f, Place("", address, at))
        // (anything on the map tapped meanwhile doesn't open afterwards)
        reportCard = null; signCard = null; myCard = null
        if (previewing) refitPreview() else if (pinFollowed || route != null) recenter()
    }

    fun moveFavourite(f: Place, to: Place): Boolean {
        if (!keepable(to)) return false
        val ok = places.moveFavourite(f, to)
        toast(L.t(if (ok) "Address changed" else "Another favourite is already there"), 3000)
        return ok
    }

    /** The address at [p], as its street and town: from TomTom with your key, else just the road's name from OpenStreetMap. Null when not known. */
    suspend fun addressAt(p: LL): Pair<String, String>? = withContext(Dispatchers.IO) {
        val tt = if (hasKey && refusedKey != apiKey && online()) try { TomTomRest.addressAt(apiKey, p) } catch (e: Exception) { null } else null
        tt ?: try { Overpass.speedLimit(p)?.road?.takeIf { it.isNotBlank() }?.let { it to "" } } catch (e: Exception) { null }
    }

    // ---- the last route you set off on, offered under the search bar for 2 days (Inaccurate21, #867) ----
    // ---- parked at a stop: directions wait until you drive off (mronion212, #877) ----
    var stopPause by mutableStateOf<StopPause?>(null)
        private set
    private val stopWatch = StopWatcher()
    /** Where the trip the stop belongs to ends: another destination has nothing to do with it. */
    private var stopTrip: LL? = null

    private fun stopTick(p: Fix) {
        val d = dest
        if (route == null || previewing || simMode != 0 || d == null || stopTrip?.let { Geo.dist(it, d.pos) > 1.0 } == true) { if (stopTrip != null) stopOver(); return }
        if (!stopWatch.step(p.pos, p.speed, android.os.SystemClock.elapsedRealtime())) return
        val s = lastPassed.lastOrNull()
        if (stopWatch.paused && s != null) {
            stopPause = StopPause(lastPassed.size, lastPassed.size + via.size + 1, s.name, (via.firstOrNull() ?: d).name, stopFuel)
            map.faintRoute(true)
        } else stopOver()
    }
    private var stopFuel: List<Pair<String, String>> = emptyList()
    private var stopFuelJob: Job? = null
    /** The stop [s] has been reached: if it's a fuel station with known prices, they show while you're there (ZarulOfficial, #928). */
    private fun askStopFuel(s: Place) {
        stopFuel = emptyList(); stopFuelJob?.cancel()
        if (isEv) return
        stopFuelJob = scope.launch {
            val l = withContext(Dispatchers.IO) { try { fuelPricesAt(s) } catch (e: Exception) { emptyList() } }
            if (l.isEmpty() || lastPassed.lastOrNull() != s || stopTrip == null) return@launch
            stopFuel = l; stopWatch.fuel = true
            stopPause?.let { stopPause = StopPause(it.n, it.of, it.name, it.next, l) }
        }
    }
    /** Up to three prices at the fuel station [s], yours among them; empty when it isn't one or they aren't known. Network work: off the main thread. */
    private fun fuelPricesAt(s: Place): List<Pair<String, String>> {
        val p = s.pos; val cc = detectedCountry.uppercase(); val own = prefs.s(PreferenceKeys.FUEL_TYPE, "E10")
        // (Malaysia's are the same everywhere, so whether it is a fuel station has to be looked up)
        if (cc == "MY") return if (!online() || HereSearch.from(s) || PlaceInfo.lookup(p, s.name)?.kind != "fuel") emptyList() else EuFuel.malaysia()?.let { MyFuel.at(it, p) } ?: emptyList()
        val kinds = (if (own == "LPG" || own == "E85") listOf(own) else emptyList()) + listOf("E10", "E5", "B7")
        val found = ArrayList<Pair<String, String>>()
        val uk = if (FuelFinder.configured(prefs)) FuelFinder.stations(ctx).filter { Geo.dist(it.pos, p) < 120.0 }.minByOrNull { Geo.dist(it.pos, p) } else null
        for (k in kinds) {
            val t = if (uk != null) FuelFinder.priceOf(ctx, uk.id, k)?.let { fmtFuelPrice(it.pence, "p") }
                else if (cc == "GB" || !EuFuel.supported(cc, prefs) || !EuFuel.hasFuel(cc, k) || !online()) null
                else EuFuel.near(cc, prefs, p, 1, k).filter { Geo.dist(it.pos, p) < 150.0 }.minByOrNull { Geo.dist(it.pos, p) }?.let { fmtFuelPrice(it.cents, EuFuel.unit(cc)) }
            // (where there's only one petrol, Super has the same price: once is enough)
            if (t != null && !(k == "E5" && own != "E5" && found.any { it.second == t })) found += FuelFinder.fuelName(k) to t
        }
        return found.take(3)
    }
    /** Carry on, by the card's button or by driving off. */
    fun carryOn() = stopOver()
    private fun stopOver() {
        stopWatch.clear(); stopTrip = null; stopFuel = emptyList(); stopFuelJob?.cancel()
        if (stopPause != null) { stopPause = null; map.faintRoute(false) }
    }

    /** The next route is the same trip carried on, or only its car park: the last route stays as it was. */
    private var keepLastNext = false
    private var lastKept = false
    /** The route being planned changes the trip under way, so the stops already reached still belong to it. */
    private var lastSame = false
    private var lastPassed: List<Place> = emptyList()

    private fun rememberLastRoute() {
        if (!lastSame) lastPassed = emptyList()
        val d = dest?.let { HereSearch.keep(it) }; val stops = HereSearch.keep(lastPassed + via)
        prefs.put(PreferenceKeys.LAST_ROUTE, if (d == null || stops == null) ""
            else SavedTrip.write(d, stops, route?.let { com.headunit.launcher.ui.viaOf(it) }.orEmpty(), System.currentTimeMillis()))
    }

    internal fun startLastRoute(t: SavedTrip) { via = t.stops; startRoute(t.dest, keepVia = true, preferVia = t.road) }
    fun forgetLastRoute() = prefs.put(PreferenceKeys.LAST_ROUTE, "")

    /** Plans a saved route again: the same stops, and the choice that goes the same way (with today's traffic). */
    fun startSavedRoute(r: SavedRoute) {
        via = r.stops
        startRoute(r.dest, keepVia = true, preferVia = r.via)
    }

    fun deleteSavedRoute(r: SavedRoute) {
        writeRoutes(savedRoutes().filterNot { sameRoute(it, r.dest, r.stops, r.via) })
    }

    /** Head unit: the place sent from the phone has been started or turned down. */
    fun takePhoneDest(go: Boolean) {
        val p = phoneDest ?: return
        phoneDest = null
        if (go) { via = phoneStops; startRoute(p, keepVia = true, preferVia = phoneVia) }
    }

    /** A search failure in plain words (it used to show the servers' own errors, like "HTTP 429" or "HTTP 502"). */
    private fun searchFailText(e: Exception): String {
        NetHealth.note(e)
        val m = (e.message ?: "").lowercase()
        return when {
            m.contains("no signal") || m.contains("unable to resolve") || m.contains("failed to connect") -> "No signal, so the search couldn't run. Try again in a moment." + NetHealth.clockHint()
            m.contains("certificate") || m.contains("ssl") || m.contains("handshake") || m.contains("chain validation") ->
                "Couldn't make a secure connection. Check the head unit's date and time are right, then try again."
            m.contains("429") || m.contains("502") || m.contains("503") || m.contains("504") || m.contains("busy") || m.contains("timeout") || m.contains("timed out") ->
                "The free map servers are busy right now. Try again in a minute."
            else -> "Search failed. Try again in a moment."
        }
    }

    private fun priceExtra(p: FuelFinder.Price?, motorway: Boolean): String =
        listOfNotNull(p?.let { FuelFinder.ageText(it.updated).let { a -> if (a.isNotBlank()) "updated $a" else null } }, if (motorway) "Motorway services" else null).joinToString(" · ")

    /** Rough extra minutes to call somewhere [off] metres from the route: there and back at town speed, plus a minute. */
    private fun detour(off: Double): Int = Math.round((2.0 * off / 11.0 + 60.0) / 60.0).toInt()

    /** The charger filter from Settings, as one line for the list ("50 kW+ · Ionity, Tesla"), or empty when none is set (Seali7Aut, #343). */
    fun chargerFilterText(): String {
        val kw = prefs.i(PreferenceKeys.EV_MIN_KW, 0)
        val names = prefs.s(PreferenceKeys.EV_PROVIDERS, "").split(',').map { it.trim() }.filter { it.isNotEmpty() }
        return listOfNotNull(if (kw > 0) "$kw kW+" else null, if (names.isNotEmpty()) names.joinToString(", ") else null).joinToString(" · ")
    }

    /** Drops chargers known to be slower than the wanted speed, or from other providers. A charger whose speed isn't known stays. */
    /** The Settings charger filter (providers, speed) for a place in the along-the-route list; unknown speeds stay in. */
    private fun chargerPlaceOk(p: Place, minKw: Int = prefs.i(PreferenceKeys.EV_MIN_KW, 0), names: List<String> = chargerNames(), extra: String = ""): Boolean {
        val text = (p.name + " " + p.sub + " " + extra).lowercase()
        val kw = if (minKw > 0) kwRe.find(text)?.groupValues?.get(1)?.toDoubleOrNull() else null
        return (minKw <= 0 || kw == null || kw >= minKw) && (names.isEmpty() || names.any { it in text })
    }
    private val kwRe = Regex("(\\d+(?:\\.\\d+)?)\\s*kW", RegexOption.IGNORE_CASE)
    private fun chargerNames() = prefs.s(PreferenceKeys.EV_PROVIDERS, "").split(',').map { it.trim().lowercase() }.filter { it.isNotEmpty() }

    /** The Chargers button: on a route, the overview of chargers along it (pins on the whole route, with the detour each adds); otherwise the nearby list. */
    fun showChargers() {
        if (route != null && dest != null && !previewing) openStopSearch("EV charging station", title = L.t("Charger"), category = true)
        else loadNearby("charging", false)
    }

    private fun filterChargers(l: List<Nearby>): List<Nearby> {
        val minKw = prefs.i(PreferenceKeys.EV_MIN_KW, 0)
        val names = prefs.s(PreferenceKeys.EV_PROVIDERS, "").split(',').map { it.trim().lowercase() }.filter { it.isNotEmpty() }
        val maxDetour = prefs.i(PreferenceKeys.EV_DETOUR_MIN, 0)
        if (minKw <= 0 && names.isEmpty() && maxDetour <= 0) return l
        return l.filter { n ->
            val kw = kwRe.find(n.extra)?.groupValues?.get(1)?.toDoubleOrNull()
            val fastEnough = minKw <= 0 || kw == null || kw >= minKw
            val text = (n.place.name + " " + n.place.sub + " " + n.extra).lowercase()
            val closeEnough = maxDetour <= 0 || !n.ahead || n.detourMin < 0 || n.detourMin <= maxDetour
            fastEnough && closeEnough && (names.isEmpty() || names.any { it in text })
        }
    }

    // ---- the fuel brands you prefer (Settings › Fuel & charging, #880) ----
    private fun fuelNames(): List<String> = if (isEv) emptyList() else FuelBrands.names(prefs.s(PreferenceKeys.FUEL_BRANDS, ""))
    private fun fuelOnly() = prefs.s(PreferenceKeys.FUEL_BRANDS_MODE, "first") == "only"
    private fun fuelWanted(): List<String> = FuelBrands.wanted(fuelNames(), detectedCountry)
    /** What a petrol station on the map must have in its name, with Only these chosen; empty: all are drawn (#880). Accents both ways: the map keeps them. */
    fun fuelOnMap(brands: String, only: Boolean): List<String> = if (!only || isEv) emptyList() else FuelBrands.names(brands).let { n -> (FuelBrands.wanted(n, detectedCountry) + n.map { it.lowercase() }).distinct() }
    /** "Shell, Esso" while the fuel list or the stops along the route show only those; blank otherwise. */
    fun fuelBrandText(): String = fuelNames().joinToString(", ")
    /** Every station found, while the list shows only your brands: what Show all brings back for this one search. */
    var fuelAll by mutableStateOf<List<Nearby>>(emptyList())
        private set
    fun showAllFuel() { val l = fuelAll; if (l.isEmpty()) return; fuelAll = emptyList(); nearbySel = -1; nearby = sortNearby(l).take(15) }

    /** [l] with only your brands, when that's what you chose. None of them about: all of them, and a word to say so, rather than no fuel at all. */
    private fun myFuel(l: List<Nearby>): List<Nearby> {
        val want = fuelWanted()
        if (want.isEmpty() || !fuelOnly() || l.isEmpty()) return l
        val mine = l.filter { FuelBrands.hit(want, it.place.name, it.place.sub, it.extra) }
        if (mine.isEmpty()) toast(L.t("None of your fuel brands here, so all are shown"), 4000) else if (mine.size < l.size) fuelAll = l
        return mine.ifEmpty { l }
    }

    /** Names of the stations found since the app opened, for the list of brands in the settings. */
    val fuelSeen: MutableSet<String> = java.util.Collections.synchronizedSet(LinkedHashSet())
    private fun sortNearby(l: List<Nearby>): List<Nearby> {
        val s = sortPlain(l)
        if (nearbyKind == "fuel" && fuelSeen.size < 300) for (n in l) fuelSeen += n.place.name
        val want = if (nearbyKind == "fuel") fuelWanted() else emptyList()
        // (your brands first, each part in its own order)
        return if (want.isEmpty()) s else s.partition { FuelBrands.hit(want, it.place.name, it.place.sub, it.extra) }.let { it.first + it.second }
    }
    private fun sortPlain(l: List<Nearby>): List<Nearby> = when {
        nearbySort == "cheap" && l.any { it.price != null } -> l.sortedWith(compareBy<Nearby> { it.price ?: 9999.0 }.thenBy { it.dist })
        // on a route: the least time added first (those without a detour time last), then the soonest
        nearbySort == "detour" && l.any { it.detourMin >= 0 } -> l.sortedWith(compareBy<Nearby> { if (it.detourMin >= 0) it.detourMin else Int.MAX_VALUE }.thenBy { it.dist })
        else -> l.sortedBy { it.dist }
    }

    /** The most chargers asked about live availability at once: each one is a TomTom request on the user's own key. */
    private val MAX_LIVE_CHARGERS = 15
    private val MOST_LIVE_SITES = 250

    /**
     * How many are free at each charger (its place, its details and its TomTom id): from the networks' own data first, then TomTom's for
     * the rest, with no more than three of its requests in flight at once. Null for one TomTom has no live answer for.
     */
    private suspend fun liveChargers(list: List<Triple<Place, String, String>>): Map<Int, Pair<Int, Int>?> = withContext(Dispatchers.IO) {
        val out = HashMap<Int, Pair<Int, Int>?>(LiveChargers.at(list.map { (p, extra, _) -> p.pos to p.name + " " + extra }))
        if (hasKey) {
            val rest = list.indices.filter { it !in out && list[it].third.isNotBlank() }.groupBy { list[it].third }
            for (batch in rest.keys.take(MAX_LIVE_CHARGERS).chunked(3))
                batch.map { id -> async { id to TomTomRest.chargingFree(apiKey, id) } }.forEach { d -> val (id, v) = d.await(); rest[id]?.forEach { out[it] = v } }
        }
        out
    }

    /** Starts fetching what the networks say within [km] of [points], to be ready when the map's chargers are. */
    private fun warmLiveChargers(km: Double, points: () -> List<LL>) =
        if (online() && points().any { LiveChargers.wanted(it) }) scope.launch(Dispatchers.IO) { LiveChargers.fetch(points(), km) } else null

    /**
     * [found] with the networks' sites the map doesn't know ([inside] says which are wanted, [put] adds how far). They aren't waited for long.
     * Some countries have thousands in reach: the nearest are kept when you want them [round] you, the quickest when they're along a route.
     */
    private suspend fun withLiveSites(found: List<Nearby>?, warm: kotlinx.coroutines.Job?, round: Boolean, inside: (LL) -> Boolean, put: (Nearby) -> Nearby?): List<Nearby>? {
        if (warm == null) return found
        kotlinx.coroutines.withTimeoutOrNull(4_000L) { warm.join() }
        val more = withContext(Dispatchers.IO) { LiveChargers.missing(found.orEmpty().map { it.place.pos to it.place.name + " " + it.extra }, inside).let { l ->
            if (round) filterChargers(l.mapNotNull(put)).sortedBy { it.dist }.take(MOST_LIVE_SITES)
            else (if (l.size <= MOST_LIVE_SITES) l else l.sortedByDescending { n -> kwRe.find(n.extra)?.groupValues?.get(1)?.toDoubleOrNull() ?: 0.0 }.take(MOST_LIVE_SITES)).mapNotNull(put)
        } }
        return if (more.isEmpty()) found else found.orEmpty() + more
    }

    private fun fillChargerAvailability() {
        val list = nearby; val asked = nearbyGen
        if (!online() || list.isEmpty()) return
        scope.launch {
            val got = liveChargers(list.map { Triple(it.place, it.extra, it.chargeId) })
            if (nearbyKind != "charging" || nearbyGen != asked) return@launch
            val by = list.indices.filter { it in got }.associate { list[it].place.pos to LiveChargers.text(got[it]) }
            if (by.isNotEmpty()) nearby = nearby.map { n -> by[n.place.pos]?.let { n.copy(free = it) } ?: n }
            // while the list stays open, the networks' own figures are kept up to date (they are already in the app's hands: no key is used)
            var ours = withContext(Dispatchers.IO) { LiveChargers.at(list.map { it.place.pos to it.place.name + " " + it.extra }) }.keys.map { list[it].place.pos }.toSet()
            while (ours.isNotEmpty()) {
                delay(120_000L)
                if (nearbyKind != "charging" || nearbyGen != asked) return@launch
                val now = withContext(Dispatchers.IO) { LiveChargers.at(list.map { it.place.pos to it.place.name + " " + it.extra }) }.entries.associate { list[it.key].place.pos to it.value }
                if (nearbyKind != "charging" || nearbyGen != asked) return@launch
                nearby = nearby.map { n -> val p = n.place.pos; if (p in now) n.copy(free = LiveChargers.text(now[p])) else if (p in ours) n.copy(free = "") else n }
                ours = ours + now.keys
            }
        }
    }

    fun changeNearbySort(mode: String) { nearbySort = mode; nearbySel = -1; nearby = sortNearby(nearby) }

    /** The services list: motorway services only (rest and picnic areas left out), remembered for next time (d3stiny999, #437). */
    var servicesMotorwayOnly by mutableStateOf(prefs.b(PreferenceKeys.SERVICES_MW_ONLY, false))
        private set
    fun setServicesFilter(motorwayOnly: Boolean) {
        if (motorwayOnly == servicesMotorwayOnly) return
        servicesMotorwayOnly = motorwayOnly
        prefs.put(PreferenceKeys.SERVICES_MW_ONLY, motorwayOnly)
        if (nearbyKind == "services") loadNearby("services", false)
    }
    /** Not a rest stop, picnic or play area, lay-by or car park (by its name, for search services that don't say which it is). */
    private val notServices = Regex("apartment|flats|residen|picnic|play|rest ?area|rest stop|lay-?by|toilet|viewpoint|car ?park|parking|rastplatz|parkplatz|aire de repos|aire de pique|area di sosta|área de descanso|rustplaats|parkeerplaats", RegexOption.IGNORE_CASE)

    /** A destination shared from another app: routes straight to coordinates, or puts text in the search box. */
    fun openShared(t: SharedTarget) {
        externalTick++
        val p = t.pos
        if (p != null) {
            val pl = Place(t.name, "Shared from another app", p)
            // "add a stop at …" while driving: the next stop, keeping where you're going
            if (t.addStop && driving()) { addStop(pl, next = true); return }
            startRoute(pl)
            try { RouteSync.offerToCar(this, pl) } catch (e: Exception) { }
        }
        else if (t.query == "") searchWanted++
        else if (!t.query.isNullOrBlank()) { if (t.addStop && driving()) addStopByQuery(t.query) else externalQuery = t.query }
    }

    // ---- guidance ----
    private var initialRouteSnapPending = false

    private fun snap(r: Route, p: LL): RouteSnap {
        // A remembered heading is not evidence of the vehicle's direction while stationary.
        // Using it here can favour a later, nearby return leg at the instant navigation starts.
        val movingFix = fix?.takeIf { it.speed > 2.5 }
        val heading = movingFix?.heading
        val result = RouteMatcher.snap(
            r, p, lastIdx, heading,
            maxProgressMeters = if (initialRouteSnapPending) 300.0 else null,
        )
        lastIdx = result.segmentIndex
        // Keep the start-only window until GPS is actually close to the opening section.
        if (initialRouteSnapPending && movingFix != null &&
            NavigationPolicy.shouldReleaseInitialRouteSnap(movingFix.speed, result.dist)) {
            initialRouteSnapPending = false
        }
        return result
    }

    private var lastPosAt = 0L
    /** How the guidance last followed the route, for [GuideLog]. */
    private var guideState = ""
    private var posDt = 1000L
    private var lastMeasured: Fix? = null

    // ---- glide: the arrow and camera are moved every frame by dead reckoning, and only gently corrected by each GPS fix ----
    private var gPos: LL? = null
    private var gHead = 0.0
    private var gSpeed = 0.0
    private var gProg = 0.0
    private var glideRoute: Route? = null
    private var glideOnRoute = false
    private var mAt = 0L
    private var mProg = 0.0
    private var mSpeed = 0.0
    private var mPos: LL? = null
    private var mHead = 0.0
    // camera targets (set once per fix) and the eased values actually shown
    private var tBMode = 2
    private var tTilt = 0.0
    private var tZoom = 16.0
    private var tPad = 0.0
    private var tLeft = 0.0
    /** The last sideways shift the cards called for on a wide screen (kept for "Keep the arrow to the side"). */
    private var sideShiftSeen: Double? = null
    private var camTargetAt = 0L
    private var camReady = false
    private var camCatchUp = false
    private var glCamPos: LL = LL(0.0, 0.0)
    private var camB = 0.0
    private var camT = 0.0
    private var camZ = 16.0
    private var camPad = 0.0
    private var camLeft = 0.0

    private fun angDiff(a: Double, b: Double): Double = ((a - b + 540.0) % 360.0 + 360.0) % 360.0 - 180.0
    private fun easeAngle(cur: Double, tgt: Double, dt: Double, tau: Double): Double =
        ((cur + angDiff(tgt, cur) * (1.0 - Math.exp(-dt / tau))) % 360.0 + 360.0) % 360.0

    private var glideRunning = false
    /** This engine has been shut down (Android Auto unplugged): its glide ends, and isn't started again. */
    @Volatile private var closed = false
    /** The app is on screen (set by the activity): in the background the per-frame work drops right down. */
    @Volatile var appVisible = true
        set(v) { field = v; if (!isCar) BgLog.foreground = v; syncCompass() }
    /** The settings are over the map, which is resting: the arrow and camera aren't sent to it (the first frame back catches up). */
    @Volatile var mapCovered = false
    /** Android Auto: another app fills the car's screen, so there's no map to move. Guidance, the voice and the trip carry on. */
    @Volatile var carMapGone = false
    /** Somebody can see the map. (Not [appVisible] alone: on the car's engine that also decides when a parked trip ends by itself.) */
    // (nor on the phone while Android Auto has the map and the phone only says so: it worked out every frame of a map nobody saw, #752)
    private val seen: Boolean get() = appVisible && !carMapGone && (isCar || showingMap)
    private var gLastNs = 0L
    private var gGuideAt = 0L
    private var gFullAt = 0L

    /** Runs the glide once per screen refresh (vsync), so the arrow and camera advance in step with what is actually drawn. */
    private fun ensureGlide() {
        if (closed || glideRunning) return
        glideRunning = true
        gLastNs = 0L
        val ch = android.view.Choreographer.getInstance()
        ch.postFrameCallback(object : android.view.Choreographer.FrameCallback {
            private var lastFrame = 0L
            override fun doFrame(frameTimeNanos: Long) {
                // another app in front and no route to follow: nothing to move, so the loop stops instead of waking the phone at
                // every screen refresh while you use other apps (battery). The next GPS fix starts it again
                if (closed || (!appVisible && !isCar && route == null && simMode == 0)) { glideRunning = false; return }
                val before = PerfStats.ticks
                val t0 = System.nanoTime()
                try { glideTick(frameTimeNanos) } catch (e: Exception) { android.util.Log.w("NavEngine", "glide failed", e) }
                if (PerfStats.on) {
                    if (lastFrame != 0L) PerfStats.gapMsMax = maxOf(PerfStats.gapMsMax, (frameTimeNanos - lastFrame) / 1_000_000L)
                    if (PerfStats.ticks != before) { val d = System.nanoTime() - t0; PerfStats.tickNsSum += d; PerfStats.tickNsMax = maxOf(PerfStats.tickNsMax, d) }
                }
                lastFrame = frameTimeNanos
                // (behind another app: ten times a second is plenty, instead of at every screen refresh, stingone #463)
                if (seen) ch.postFrameCallback(this)
                // (the driver's display takes its position from here, so a little quicker while that is on)
                else ch.postFrameCallbackDelayed(this, if (isCar && com.headunit.launcher.car.ClusterLink.showing) 50L else 100L)
            }
        })
    }

    // ---- automatic frame rate ----
    /** Camera updates a second in the automatic mode: starts at 30 and steps down when the head unit can't draw that many. */
    private var autoFps = 30
    private val topFps get() = if (DeviceClass.quick() && !isCar) 60 else 30
    private var auto60Not = 0L   // (60 was too many: not tried again until then)
    private var paceAtNs = 0L
    private var paceRenders = 0
    private var paceTicks = 0
    private var paceLow = 0
    private var paceHigh = 0

    /**
     * Every 2 seconds while the camera is following you on the move: if the map drew noticeably fewer frames than the camera
     * moves asked for, the head unit is falling behind and drops frames unevenly (that's the jerky lag). A lower, steady rate
     * looks smoother than a higher one with gaps, so it steps down to 25 and then 20, and back up when there's room again.
     */
    private fun autoPace(frameNs: Long) {
        if (frameNs - paceAtNs < 2_000_000_000L) return
        val renders = PerfStats.renders - paceRenders
        val ticks = PerfStats.moves - paceTicks
        paceAtNs = frameNs; paceRenders = PerfStats.renders; paceTicks = PerfStats.moves
        if (prefs.s(PreferenceKeys.MAP_FPS, "auto") != "auto") return
        val moving = following && !previewing && camReady && gSpeed > 2.0
        if (!moving || ticks < autoFps) { paceLow = 0; return }
        val ratio = renders.toDouble() / ticks
        if (ratio < 0.8) {
            paceHigh = 0
            if (++paceLow >= 2 && autoFps > 20) {
                if (autoFps > 30) auto60Not = frameNs + 300_000_000_000L
                autoFps = if (autoFps > 30) 30 else if (autoFps > 25) 25 else 20; paceLow = 0
            }
        } else if (ratio > 0.97) {
            paceLow = 0
            if (++paceHigh >= (if (autoFps == 30 && auto60Not == 0L) 1 else 10) && autoFps < topFps && (autoFps < 30 || frameNs > auto60Not)) { autoFps = if (autoFps < 25) 25 else if (autoFps < 30) 30 else 60; paceHigh = 0 }
        }
    }

    /** One line for the performance meter, refreshed every second while it's turned on. */
    var perfLine by mutableStateOf("")
    private var perfRenders = 0; private var perfTicks = 0; private var perfNs = 0L

    private fun perfSample() {
        val r = PerfStats.renders - perfRenders; val t = PerfStats.ticks - perfTicks
        val ns = PerfStats.tickNsSum - perfNs
        perfRenders = PerfStats.renders; perfTicks = PerfStats.ticks; perfNs = PerfStats.tickNsSum
        val p = prefs.s(PreferenceKeys.MAP_FPS, "auto")
        val cam = if (p == "auto") "$autoFps auto" else p
        perfLine = "Map $r fps · camera $t/s ($cam) · app " + String.format(Locale.UK, "%.1f", if (t > 0) ns / t / 1e6 else 0.0) +
            " ms · longest pause ${PerfStats.gapMsMax} ms · lights ${try { map.signalShort() } catch (e: Throwable) { "?" }}"
        PerfStats.gapMsMax = 0
    }

    private var fpsReadNs = 0L
    private var heatAt = 0L
    private var heatCapNow = 60
    /** How warm the device says it is (0 cool to 6 shutting down; -1 not known), for the feedback report. */
    @Volatile var heatLevel = -1
        private set

    /** The most frames a second the device should draw now: 30 when it's warm or in battery saver, 20 when it's hot. Read every 10 s. */
    private fun heatCap(): Int {
        val now = android.os.SystemClock.elapsedRealtime()
        if (now - heatAt < 10_000L && heatAt != 0L) return heatCapNow
        heatAt = now
        heatCapNow = try {
            val pm = ctx.getSystemService(Context.POWER_SERVICE) as android.os.PowerManager
            val t = if (android.os.Build.VERSION.SDK_INT >= 29) pm.currentThermalStatus else -1
            heatLevel = t
            if (t >= 2) DeviceClass.noteHeat(ctx, t)
            when {
                t >= android.os.PowerManager.THERMAL_STATUS_SEVERE -> 20
                t >= android.os.PowerManager.THERMAL_STATUS_MODERATE || pm.isPowerSaveMode -> 30
                else -> 60
            }
        } catch (e: Throwable) { 60 }
        return heatCapNow
    }
    // ---- Android Auto's cool running (Settings › Android Auto › Cool running, TheDMAl #327) ----
    // Full 3D on the car screen while the phone also makes Android Auto's video gets a phone hot. Cool running draws 30 frames a
    // second, a lower 3D view (40 degrees at most) with the lighter detail, and no street lamps or falling rain or snow. "Automatic" turns it on when the phone
    // says it's getting warm (moderate, or worse) and off again once it's cool; "Always" keeps it on.
    /** Cool running is on now. */
    @Volatile var coolOn = false
        private set
    private fun updateCool() {
        val mode = prefs.s(PreferenceKeys.CAR_COOL, "off")
        val h = heatLevel
        val want = when (mode) {
            "always" -> true
            "auto" -> if (coolOn) h > android.os.PowerManager.THERMAL_STATUS_NONE else h >= android.os.PowerManager.THERMAL_STATUS_MODERATE
            else -> false
        }
        if (want == coolOn) return
        coolOn = want
        scope.launch {
            try {
                map.setMapDetail(if (want) (if (prefs.mapDetail() == "lightest") "lightest" else "lite") else prefs.mapDetail())
                map.lampsEnabled(!want && prefs.b(PreferenceKeys.LAMPS, DeviceClass.strong()))
                map.setNoEffects(want)
            } catch (e: Exception) { }
        }
    }

    private var vsyncLastNs = 0L
    private var vsyncNs = 16_666_667.0
    private var frameCount = 0L
    private var glideFps = 30

    /** With no route: the road ahead of the last position (see [RoadAhead]), and where the arrow should be on it now. */
    private var mAhead: RoadAhead.Path? = null
    private val aheadAt = DoubleArray(3)

    private fun glideTick(frameNs: Long) {
        // never do more work than the map can actually draw: on a slow head unit this frees the CPU for rendering
        if (frameNs - fpsReadNs > 1_000_000_000L) {
            fpsReadNs = frameNs
            val p = prefs.s(PreferenceKeys.MAP_FPS, "auto")
            val want = if (p == "auto") autoFps else (p.toIntOrNull() ?: 30).coerceIn(15, 60)
            // a hot phone or battery saver: fewer frames, whatever is chosen (60 a second on a phone running Android Auto drained
            // the battery and made it hot, and a hot phone slows itself down, which made the arrow lag)
            glideFps = minOf(want, heatCap(), if (coolOn) 30 else 60)
            if (isCar) updateCool()
        }
        // with another app in front (guidance carrying on in the background) a few updates a second is plenty: nobody sees the map
        val fps = if (seen) glideFps else 5
        // update on a steady beat of whole screen frames (every frame at 60, every 2nd at 30, ...), so the map draws at perfectly even
        // intervals; skipping by elapsed time drifted against the screen's own timing and gave an uneven, slightly jumpy motion
        if (seen && frameNs - vsyncLastNs in 1..100_000_000L) vsyncNs = vsyncNs * 0.9 + (frameNs - vsyncLastNs) * 0.1
        vsyncLastNs = frameNs
        val every = Math.round(1e9 / fps / vsyncNs).toInt().coerceIn(1, 4)
        if (++frameCount % (if (seen) every else 1) != 0L) return
        PerfStats.ticks++
        // the flowing light only while you're driving the route (in the overview it kept the map redrawing while tiles loaded)
        // (standing still, the flowing light and the blinking pause too: they kept the map drawing at every red light, stingone #463)
        val standing = gSpeed < 0.3 && mSpeed < 0.5
        map.setStill(standing)
        if (following && !previewing && seen && !standing) map.flowFrame()
        autoPace(frameNs)
        val now = android.os.SystemClock.elapsedRealtime()
        val dt = if (gLastNs == 0L) 0.016 else ((frameNs - gLastNs) / 1e9).coerceIn(0.002, 0.1)
        gLastNs = frameNs
        val f = fix ?: return
        // in a tunnel (no fix for a while) the arrow keeps going along the route at the last speed for up to two minutes,
        // instead of stopping and then jumping when the signal comes back
        val drOk = glideOnRoute && glideRoute != null && mSpeed > 3.0 && !previewing && simMode == 0
        val rawAge = (now - mAt) / 1000.0
        // How long it carries on without a fix. In a tunnel the route knows about (the last fix was in it, or just before it): for the
        // time the rest of the tunnel takes at your speed (kept to the tunnel's speed limit) and a minute over, and the arrow stops at the
        // tunnel's far end rather than running past it. Two minutes ended long tunnels with the arrow stopped and turning on the spot while
        // the car drove on, with a roundabout right after one (desko1973, #480). Not known to be a tunnel: two minutes, or five on a fast road.
        // (only once the fixes have stopped for 3 s: with fixes coming in, the arrow moves exactly as before)
        val tunHere = glideRoute?.tunnels?.firstOrNull { mProg >= it.first - 80.0 && mProg <= it.second }
        val tunLimit = speedLimit
        val spdEst = if (tunHere != null && rawAge > 3.0 && tunLimit != null && tunLimit > 3.0) minOf(mSpeed, tunLimit * 1.1) else mSpeed
        val drMax = when {
            tunHere != null -> (((tunHere.second - mProg) / maxOf(spdEst, 3.0)) + 60.0).coerceIn(120.0, 1200.0)
            mSpeed > 12.0 -> 300.0
            else -> 120.0
        }
        val tunCap = if (tunHere != null && rawAge > 3.0) tunHere.second + 40.0 else Double.MAX_VALUE
        val age = rawAge.coerceIn(0.0, if (drOk) drMax else 2.5)
        val dr = drOk && rawAge > 3.0 && rawAge < drMax
        if (dr != deadReckoning) deadReckoning = dr
        val drLong = dr && tunHere == null && rawAge > 120.0
        if (drLong != deadReckoningLong) deadReckoningLong = drLong
        if (dr) camTargetAt = now
        // slowing down is followed faster than speeding up: the slow ease kept the arrow rolling on after you'd braked, so stopping at
        // a junction left it out in the middle of the road you were turning into (GitHub #167)
        gSpeed += (spdEst - gSpeed) * (1.0 - Math.exp(-dt / (if (spdEst < gSpeed) 0.45 else 0.8)))
        if (mSpeed < 0.2 && gSpeed < 0.15) gSpeed = 0.0
        val r = glideRoute
        var lookB = gHead
        if (glideOnRoute && r != null) {
            // distance along the route: run on at the current speed, nudge towards where the latest fix says we are, and never go backwards
            val target = minOf(mProg + gSpeed * (age + mLate), tunCap)
            var np = minOf(gProg + gSpeed * dt, maxOf(tunCap, gProg))
            val err = target - np
            np = if (abs(err) > 60.0) target else np + (err * (1.0 - Math.exp(-dt / 1.5))).coerceIn(-(0.3 * gSpeed + 0.4) * dt, (0.3 * gSpeed + 0.4) * dt)
            // stopped or crawling with the arrow ahead of where the GPS puts you (it ran on past the stop line): it eases back to
            // you, at most 4 m a second. While driving it still never goes backwards (GitHub #167)
            val back = target - gProg
            if (gSpeed < 2.0 && back < -2.0 && back >= -60.0) np = gProg + (back * (1.0 - Math.exp(-dt / 0.8))).coerceAtLeast(-4.0 * dt)
            else if (np < gProg && abs(err) <= 60.0) np = gProg
            gProg = min(np, r.len)
            val cur = eased(r, gProg, dt)
            // the way the road runs here, from a little behind to a little ahead, eased: from just 12 m ahead, every small kink in the
            // route's line turned the arrow or car a few degrees and back, so it wobbled on straight roads (karthikeyansr-lgtm #424)
            val behind = drawAt(r, max(0.0, gProg - 6.0)).first
            val ahead = drawAt(r, gProg + 18.0).first
            if (Geo.dist(behind, ahead) > 2.0) gHead = easeAngle(gHead, Geo.bearing(behind, ahead), dt, 0.3)
            gPos = cur
            // the camera looks further ahead (and further still through a roundabout) so it follows the road, not every wiggle of the wheel
            val round = turn?.let { it.maneuver.uppercase().contains("ROUNDABOUT") && it.dist < 90.0 } == true
            val la = drawAt(r, gProg + (if (round) 60.0 else 30.0)).first
            lookB = if (Geo.dist(cur, la) > 3.0) Geo.bearing(cur, la) else gHead
        } else {
            val gp = gPos ?: f.pos
            val mp = mPos ?: f.pos
            // (along the road you're on where it's known, or straight on the way you were last heading)
            val road = mAhead
            if (road != null) road.at(gSpeed * (age + mLate), aheadAt)
            val way = if (road != null) aheadAt[2] else mHead
            val rad = Math.toRadians(way)
            val kLon = 111320.0 * cos(Geo.rad(gp.lat))
            val predLat = if (road != null) aheadAt[0] else (mp.lat) + cos(rad) * gSpeed * (age + mLate) / 110574.0
            val predLon = if (road != null) aheadAt[1] else (mp.lon) + Math.sin(rad) * gSpeed * (age + mLate) / kLon
            var nLat = gp.lat + cos(rad) * gSpeed * dt / 110574.0
            var nLon = gp.lon + Math.sin(rad) * gSpeed * dt / kLon
            val eN = (predLat - nLat) * 110574.0; val eE = (predLon - nLon) * kLon
            if (hypot(eN, eE) > 80.0) { nLat = predLat; nLon = predLon }
            else { val k = 1.0 - Math.exp(-dt / 0.9); nLat += (predLat - nLat) * k; nLon += (predLon - nLon) * k }
            gPos = LL(nLat, nLon)
            // (on a walk or ride, slow or standing: the way you face by the compass; the arrow didn't turn below about 5 km/h)
            val fh = faceHead
            if (fh != null) gHead = easeAngle(gHead, fh, dt, 0.15)
            else if (mSpeed > 1.5) gHead = easeAngle(gHead, way, dt, 0.35)
            lookB = gHead
        }
        val gp = gPos ?: return
        // (with the app behind another one nobody sees the map: it isn't asked to draw, which kept the GPU busy for nothing in the
        // background, stingone #463. The first frame back in front catches up)
        if (seen && !mapCovered) map.setMe(gp, gHead, 0)
        if (glideOnRoute && r != null && !previewing) {
            if (seen && now - gDoneAt >= (if (following) 350L else 1500L)) { gDoneAt = now; updateDone(r, gProg) }
        } else if (doneShown) { map.setDone(emptyList()); doneShown = false }

        // guidance (distance to the next turn, lane info, spoken prompts) follows the glided position, a few times a second
        // (only while the glide is on the route being followed: its distance means nothing on another one)
        if (glideOnRoute && glideRoute === route && !previewing && now - gGuideAt >= 250L) {
            gGuideAt = now
            val rr = glideRoute
            val tun = rr != null && rr.tunnels.any { gProg >= it.first && gProg <= it.second }
            if (tun != inTunnel) inTunnel = tun
            val full = now - gFullAt >= 1000L; if (full) gFullAt = now; updateGuidance(gProg, !full)
        } else if (inTunnel && !(glideOnRoute && !previewing)) inTunnel = false

        // camera
        val fresh = now - camTargetAt < 4000
        if (!following || previewing || !fresh) { camReady = false; return }
        if (!camReady) {
            val c = map.cameraNow()
            if (c != null) { glCamPos = LL(c[0], c[1]); camB = c[2]; camT = c[3]; camZ = c[4]; camPad = c[5]; camLeft = c[6] }
            else { glCamPos = gp; camB = lookB; camT = tTilt; camZ = tZoom; camPad = tPad; camLeft = tLeft }
            camCatchUp = true; camReady = true; lastCamSet = null
        }
        if (camCatchUp) {
            // gliding in from the overview to the car: a little gentler, so the move (and the map loading in) feels smooth
            val k = 1.0 - Math.exp(-dt / 0.4)
            glCamPos = LL(glCamPos.lat + (gp.lat - glCamPos.lat) * k, glCamPos.lon + (gp.lon - glCamPos.lon) * k)
            if (Geo.dist(glCamPos, gp) < 1.5) camCatchUp = false
        } else glCamPos = gp
        fun ease(c: Double, t: Double, tau: Double) = c + (t - c) * (1.0 - Math.exp(-dt / tau))
        // slower, softer easing: zoom, tilt and framing glide into place instead of nudging
        camZ = ease(camZ, tZoom, 0.9)
        camT = ease(camT, tTilt, 0.8)
        camPad = ease(camPad, tPad, 0.8)
        camLeft = ease(camLeft, tLeft, 0.9)
        // circling the car while stopped (#376): the view turns steadily round it; once you move off, the usual easing below brings
        // it back round to the way you're going
        if (tBMode == 3) camB = ((camB + orbitRate * dt) % 360.0 + 360.0) % 360.0 else {
        val tb = when (tBMode) { 0 -> 0.0; 1 -> lookB; else -> camB }
        var d = angDiff(tb, camB)
        // a small dead-band and a gentle turn rate: slight wheel movements and small roundabouts no longer swing the map around
        // a soft dead-band (instead of a hard 5 degree one that held, then suddenly caught up): tiny wobbles are ignored, and the turn
        // fades in smoothly as the difference grows
        if (tBMode == 1) { val f = (abs(d) / 9.0).coerceIn(0.0, 1.0); d *= f * f * (3 - 2 * f) }
        // (turning on the spot on a walk, by the compass, the map keeps up with you: at the driving rate a half turn took 6 seconds)
        val byCompass = tBMode == 1 && faceHead != null
        val step = d * (1.0 - Math.exp(-dt / (if (byCompass) 0.3 else 1.05)))
        // (the demo drive at 2x or more takes corners twice as fast, so the view may turn twice as fast too: at the normal rate it
        // fell behind on every bend and showed fields off to the side of the route, GitHub #271)
        val maxStep = (if (camCatchUp || byCompass) 140.0 else 32.0 * max(1, simMode)) * dt
        camB = ((camB + step.coerceIn(-maxStep, maxStep)) % 360.0 + 360.0) % 360.0
        }
        if (!seen || mapCovered) { lastCamSet = null; return }
        // nothing has moved (parked, or waiting at lights): don't ask the map to draw the same picture again,
        // which lets it sit idle instead of redrawing every frame (a big saving in heat and battery)
        val lc = lastCamSet
        if (lc != null && abs(lc[0] - glCamPos.lat) < 2e-8 && abs(lc[1] - glCamPos.lon) < 2e-8 && abs(angDiff(lc[2], camB)) < 0.03 &&
            abs(lc[3] - camT) < 0.03 && abs(lc[4] - camZ) < 0.002 && abs(lc[5] - camPad) < 0.0005 && abs(lc[6] - camLeft) < 0.0005) return
        // (zoomed far out, a thirtieth of a second's driving moves the map a fraction of a pixel: it waits until there is a step you could
        // see, instead of drawing the same picture 30 times a second)
        if (lc != null && !camCatchUp && glideStep(lc[0], lc[1], glCamPos.lat, glCamPos.lon, camZ, angDiff(lc[2], camB), camT - lc[3], camZ - lc[4], camPad - lc[5], camLeft - lc[6], map.halfPx()) < 0.4) return
        lastCamSet = doubleArrayOf(glCamPos.lat, glCamPos.lon, camB, camT, camZ, camPad, camLeft)
        map.cameraSet(glCamPos, camB, camT, camZ, camPad, camLeft)
    }
    private var lastCamSet: DoubleArray? = null
    /** How late the last position was when it arrived (seconds), and that with the screen's own delay, for the arrow to make up. */
    private var fixLate = 0.0
    private var mLate = 0.0

    private var movingNow = false
    /** In portrait: the share of the screen height covered by the trip card at the bottom (the locator is kept above it). */
    var bottomCover = 0.0
    /** Extra bottom coverage from a temporary alert popup, so the locator rises above it while visible. */
    var popupCover = 0.0
    /**
     * A wide screen with no route: the share of the screen height taken by your saved places along the bottom, with room for the road
     * name under your arrow. Your arrow is kept above it, so the road name never ends up behind the places (0 when they aren't shown).
     */
    var idleBottomCover = 0.0
    /** A wide screen with no route: the recent places under the search bar are folded away and nothing else is open there (set by the screen). */
    @Volatile var recentsFolded = false
    private var coverBeforePopup = 0.0
    private var leftBeforePopup = 0.0
    /** Portrait layout is known before the first trip-card measurement completes. */
    var portraitLayout = false

    // Standing still (parked, at lights): the first position while stopped, kept until you've clearly moved off. GPS (and the
    // car's own GPS over Android Auto) wanders a few metres and reports small made-up speeds while stopped; following that
    // made the map shake and turn on the spot.
    private var stillAnchor: LL? = null
    private var isStill = false

    /** True while [p] is still within GPS wander of where you stopped. Movement is taken as real once you're clearly away. */
    private fun stillCheck(p: Fix): Boolean {
        if (simMode != 0) { stillAnchor = null; return false }
        val a = stillAnchor
        if (a == null) {
            if (p.speed < 1.0) { stillAnchor = p.pos; stillFast = 0; return true }
            return false
        }
        // moving off is noticed quickly (stop-start town traffic): about 6 mph at once, a walking pace on two fixes in a row, or
        // 6 to 12 m from where you stopped (the fix's own uncertainty). It used to wait for 9 mph or up to 20 m, and the arrow lagged
        // behind in queues
        stillFast = if (p.speed > 1.2) stillFast + 1 else 0
        val radius = (if (p.acc > 0.0) p.acc else 8.0).coerceIn(6.0, 12.0)
        if (p.speed > 2.7 || stillFast >= 2 || Geo.dist(a, p.pos) > radius) { stillAnchor = null; stillFast = 0; return false }
        return true
    }
    private var stillFast = 0
    /** On a route, the headlight has come on (you've moved off): it then stays on until the route ends. */
    private var beamHeld = false
    /** The last direction of travel the GPS gave while really moving. */
    private var goodHead: Double? = null
    /** The phone's compass, on during a walk or a ride; [faceHead]: the way you face by it, when you're slow enough to need it. */
    private val compass by lazy { Compass(ctx) }
    @Volatile private var faceWanted = false
    private val faceHead: Double? get() = if (faceWanted) compass.facing() else null
    /** The compass runs only while it's wanted with the app in sight (it only turns the arrow and the map, so it rests in a pocket). */
    private fun syncCompass() { if (!isCar && faceWanted && appVisible) compass.start() else compass.stop() }

    // ---- zebra crossings with no route (#427): looked up round you in towns, again after about 500 m ----
    private var freeCrossAt: LL? = null
    private var freeCrossTime = 0L
    @Volatile private var freeCrossBusy = false
    private var freeCrossShown = false
    private fun freeCrossings(p: Fix) {
        val zebraOn = prefs.b(PreferenceKeys.ZEBRAS, true)
        if (route != null) { freeCrossAt = null; freeCrossShown = false; return }   // (the route's own lookup draws them then)
        if (!zebraOn) { if (freeCrossShown) { map.setCrossings(emptyList()); freeCrossShown = false }; freeCrossAt = null; return }
        // only where they matter and only once: moving at town speeds (under about 40 mph), on the screen that's showing, not the
        // phone while the car screen does the lookups, and with a connection
        if (simMode != 0 || p.speed > 18.0 || freeCrossBusy || Net.offline) return
        val last = freeCrossAt
        val now = System.currentTimeMillis()
        if (last != null && Geo.dist(last, p.pos) < 500.0) return
        if (now - freeCrossTime < 45_000L) return
        // (the dearer checks last, only once a lookup is due)
        if ((!isCar && RouteSync.carConnected()) || (!isCar && !appVisible) || !online()) return
        freeCrossBusy = true; freeCrossTime = now
        val at = p.pos
        scope.launch {
            try {
                val list = withContext(Dispatchers.IO) { RouteExtras.crossingsNear(at) }
                if (route == null && prefs.b(PreferenceKeys.ZEBRAS, true)) { map.setCrossings(list.take(300)); freeCrossShown = true; freeCrossAt = at }
            } catch (e: Exception) { } finally { freeCrossBusy = false }
        }
    }

    // ---- the road under you for "Match road signs" (#431): motorway or not, switching only after ~6 s of the new road ----
    /** On a motorway (for the turn card's sign colours); null until known. */
    var onMotorway by mutableStateOf<Boolean?>(null)
    private var mwSeenAt = 0L
    private var mwRun = 0
    private var mwRunValue = false
    private fun updateMotorway(p: Fix) {
        val now = android.os.SystemClock.elapsedRealtime()
        if (now - mwSeenAt < 2000L) return
        mwSeenAt = now
        if (prefs.turnCardColour() != "signs") return
        val cls = try { map.roadAt(p.pos, p.heading)?.cls } catch (e: Throwable) { null } ?: return
        // (a slip road changes nothing: you're still joining or leaving)
        if (cls.endsWith("_link")) return
        val mw = cls.startsWith("motorway")
        if (mw == mwRunValue) mwRun++ else { mwRunValue = mw; mwRun = 1 }
        if ((mwRun >= 3 || onMotorway == null) && onMotorway != mw) onMotorway = mw
    }

    private fun onPosition(p: Fix, force: Boolean) {
        fix = p
        if (p !== lastMeasured) try { updateMotorway(p) } catch (e: Exception) { }
        if (p !== lastMeasured) try { freeCrossings(p) } catch (e: Exception) { }
        val newFix = p !== lastMeasured
        if (newFix) try { noteDriven(p.pos) } catch (e: Exception) { }
        if (newFix) isStill = try { stillCheck(p) } catch (e: Exception) { false }
        // a route left running with the app put away and the car standing still for half an hour (parked, the journey long over):
        // it's ended, which also stops the GPS and the notification, so nothing runs on in the background for hours (pc4096)
        if (newFix) {
            val nowI = android.os.SystemClock.elapsedRealtime()
            // (after Android Auto was unplugged with the car parked, walking pace counts too, and 10 minutes is enough: the trip
            // the phone took over kept GPS and guidance running in your pocket as you walked off, never "still", draining the
            // battery. Nothing ends while a car is connected)
            val walkedOff = !isCar && RouteSync.carLeftParkedAt > 0L && p.speed < 3.0
            if (route == null || previewing || appVisible || !(isStill || p.speed < 1.0 || walkedOff) || simMode != 0 || (!isCar && RouteSync.carConnected())) idleSince = 0L
            else if (idleSince == 0L) idleSince = nowI
            else if (nowI - idleSince > (if (walkedOff) 10 else 30) * 60_000L) {
                idleSince = 0L
                // (ended because you stopped for a while, at a shop say, not because you'd finished: kept, so back in the car the
                // trip is offered again, pc4096)
                scope.launch { try { val keep = prefs.s(PreferenceKeys.RESUME, "{}"); endRoute(); keepPaused(keep) } catch (e: Exception) { } }
            }
        }
        // on Android Auto: the map moved by hand and then the car drives off (over about 10 mph, 5 seconds after the last touch):
        // back to following the car, so it doesn't drive off the screen and need a tap on Re-centre while driving (GitHub #273).
        // With a route it also goes back by itself 12 seconds after the last touch, as before
        if (newFix && isCar && !following && gestureAt > 0L && p.speed > 4.5 && simMode == 0 && !previewing && chain == null && hereState == null &&
            android.os.SystemClock.elapsedRealtime() - gestureAt > 5_000L) { gestureAt = 0L; try { recenter() } catch (e: Exception) { } }
        // the GPS's direction is only worth anything when moving: slowing for a red light it swings about, and the arrow turned
        // into the car park or plaza beside the road. Below walking pace the last good direction is kept
        if (newFix && p.speed > 2.5) goodHead = p.heading
        val headNow = if (p.speed > 2.5) p.heading else goodHead ?: p.heading
        // the speed used for the camera and the arrow: none while standing still
        val sp = if (isStill) 0.0 else p.speed
        // start/stop moving with a little hysteresis (the full map rests its shop labels while you drive)
        if (!movingNow && sp > 4.0) { movingNow = true; map.setMoving(true) }
        else if (movingNow && sp < 1.5) { movingNow = false; map.setMoving(false) }
        // the headlight beam ahead of the arrow (night only, the map decides that): on a route it comes on once you first move off,
        // then stays on to the end, stopped at lights too; with no route, only while you're moving. Longer at speed
        val onRoute = route != null && !previewing
        if (!onRoute) beamHeld = false else if (movingNow) beamHeld = true
        map.setBeam((movingNow || beamHeld) && prefs.b(PreferenceKeys.BEAM, true), sp)
        val tNow = android.os.SystemClock.elapsedRealtime()
        if (newFix) {
            lastMeasured = p
            posDt = if (lastPosAt == 0L) 1000L else (tNow - lastPosAt).coerceIn(500L, 2500L)
            lastPosAt = tNow
            try { updateRoadInfo(p); trackParking(p) } catch (e: Exception) { android.util.Log.w("NavEngine", "road info failed", e) }
            try { checkArea(p.pos) } catch (e: Exception) { }
            try { areaIncidents(p.pos) } catch (e: Exception) { }
            try { choiceTraffic() } catch (e: Exception) { }
            try { stopTick(p) } catch (e: Exception) { }
            if (shortRoute) try { completeShortRoute() } catch (e: Exception) { }
        }
        // the first position of this session: the zoom you left the map at last time comes back (not on a route)
        if (!freeZoomRestored) {
            freeZoomRestored = true
            if (route == null) zoomOffset = try { savedFreeZoom() } catch (e: Exception) { 0.0 }
            // and north up, if you left it that way
            try { if (prefs.b(if (isCar) PreferenceKeys.NORTH_UP_CAR else PreferenceKeys.NORTH_UP, false)) northUp = true } catch (e: Exception) { }
        }
        val r = route
        val s = if (!previewing && r != null && r.pts.size >= 2) snap(r, p.pos) else null
        // how far from the route counts as having left it: tighter than before, but widened when the GPS is less certain
        // Ignore very poor fixes for off-route decisions: they can drift across parallel roads and trigger false reroutes.
        // Still use the fix for display/glide fallback, but require a credible position before declaring a route departure.
        val gpsReliableForReroute = NavigationPolicy.gpsReliableForReroute(p.acc)
        val offLim = NavigationPolicy.offRouteLimit(p.acc)
        // Do not carry a partial off-route count through a bad GPS fix: otherwise one noisy fix can
        // combine with an older departure and cause a reroute when accuracy briefly improves.
        if (newFix && !gpsReliableForReroute) offCount = 0
        // having gone a different way, the closest bit of the route can be much further along it (a road that runs near the end of
        // the route, say). That isn't progress: it must not jump you there (it once said "you have arrived" with 5 minutes to go)
        val nowT = android.os.SystemClock.elapsedRealtime()
        val jump = s != null && trustProg >= 0.0 && NavigationPolicy.isProgressJump(
            candidateProgressMeters = s.progress,
            trustedProgressMeters = trustProg,
            speedMps = p.speed,
            elapsedSeconds = (nowT - trustAt) / 1000.0
        )
        // driving straight past the turn: you're a little way off the route and heading a different way from the road it takes
        // just ahead. The arrow let go of the route only once you were 40 m+ away (until then it carried on round the turn you
        // hadn't taken), and the reroute waited for three fixes past 30 m: now this lets go at once and reroutes in about 2 s
        // (beyond the GPS's own error, and a sharper angle than just before a turn, when the road ahead already bends away: a
        // turn 10 m ahead reads about 45 degrees, one you've gone past about 90)
        val headingOff = r != null && s != null && !isStill && p.speed > 4.0 && s.dist > max(15.0, p.acc) && gpsReliableForReroute && simMode == 0 && run {
            val a = pointAt(r, s.progress).first
            val b = pointAt(r, s.progress + 20.0).first
            Geo.dist(a, b) > 5.0 && abs(angDiff(Geo.bearing(a, b), p.heading)) > 65.0
        }
        // driving the route the wrong way (turned round, or set off the other way): you're right on the line, so none of the
        // distance checks fire, and the arrow, which never goes backwards along the route, sat still facing the other way with
        // the map frozen until something else caught it (GitHub #168). Heading against the route's own direction at a real speed
        // lets go of the route at once and reroutes in about 2 s (not again within 12 s of a reroute, while the new one settles)
        val wrongWay = r != null && s != null && !isStill && !jump && !headingOff && p.speed > 4.0 && gpsReliableForReroute && simMode == 0 && run {
            val a = pointAt(r, s.progress - 10.0).first
            val b = pointAt(r, s.progress + 10.0).first
            Geo.dist(a, b) > 5.0 && abs(angDiff(Geo.bearing(a, b), p.heading)) > 120.0
        }
        val onR = r != null && s != null && !jump && !headingOff && !wrongWay && s.dist < (if (glideOnRoute) offLim + 12.0 else 45.0)
        if (onR && s != null && newFix && s.dist <= offLim) { trustProg = s.progress; trustAt = nowT }
        if (newFix) {
            mAt = tNow; mSpeed = sp
            // (and about a quarter of a second for the GPS's own smoothing and the picture reaching the screen)
            mLate = if (simMode == 0 && sp > 1.0) fixLate + 0.25 else 0.0
            if (onR && r != null && s != null) {
                // (a new route while you stand still starts from its own distance: it used to keep the old route's until you moved off)
                val fresh = glideRoute !== r || gPos == null
                if (fresh) { glideRoute = r; gProg = s.progress; gPos = s.point; gHead = p.heading }
                // standing still: the arrow stays where it stopped instead of creeping along with the GPS wander
                if (!isStill || fresh) mProg = s.progress
                glideOnRoute = true; mAhead = null
            } else {
                glideRoute = null; glideOnRoute = false
                // standing still: the arrow (and the map round it) stays where you stopped, facing the same way
                val held = if (isStill) mPos else null
                // kept on the road down to a crawl too (it used to let go below about 4 mph, so the arrow drifted off the road as
                // you slowed for lights), matched along the last good direction
                val snapped = if (held == null && p.speed > 0.5 && prefs.b(PreferenceKeys.SNAPROAD, true)) (Overpass.snapToRoad(p.pos, headNow) ?: map.snapToRoad(p.pos, headNow)) else null
                mPos = held ?: snapped ?: p.pos
                if (!isStill) mHead = headNow
                // the road from here on, for the arrow to follow round its bends until the next position comes
                if (held == null) mAhead = if (snapped == null || sp < 1.0) null else try {
                    val m = (sp * 4.0 + 20.0).coerceAtMost(200.0)
                    Overpass.roadAhead(snapped, headNow, m) ?: map.roadAhead(snapped, headNow, m)
                } catch (e: Exception) { null }
                val gp = gPos
                if (gp == null || Geo.dist(gp, p.pos) > 150.0) { gPos = p.pos; gHead = headNow }
            }
        }
        ensureGlide()
        // camera target for this fix; the glide loop eases the shown camera towards it every frame
        if (!previewing && following) {
            val hdg = if (onR && r != null && s != null) gHead else faceHead ?: headNow
            followCamera(Fix(gPos ?: p.pos, hdg, sp, p.alt, p.acc), onR)
        }
        if (previewing) return
        if (r == null || r.pts.size < 2 || s == null) return
        // driving a GPX track: the track's points you've been past are dropped, so a reroute carries on along the track from here
        // rather than send you back to one behind you
        if (newFix && trackPassed < trackVia.size) {
            for (i in trackPassed until min(trackVia.size, trackPassed + 3)) if (Geo.dist(trackVia[i], p.pos) < 150.0) trackPassed = i + 1
        }
        // (off a GPX track, with the way back shown instead: no new route, #885)
        if (keepsToTrack(p, onR, gpsReliableForReroute, newFix)) offCount = 0
        // (parked at a stop: no new routes from its car park, #877)
        else if (stopPause != null) offCount = 0
        // (not while standing still off the road, in a driveway or a car park: the new route starts on the road, you're still off it,
        // and it re-planned about every 5 s for as long as you stood there, stingone #463)
        else if (gpsReliableForReroute && (s.dist > offLim || jump) && (jump || p.speed >= 1.0 || !speedKnown)) {
            if (newFix) {
                // well off the route counts double, so a wrong turn is noticed in about two seconds instead of four or more
                offCount += NavigationPolicy.offRouteStrikeCount(jump, s.dist, offLim)
                if (offCount >= 3) reroute() else startPreReroute()
            }
        } else if (wrongWay && newFix) {
            if (System.currentTimeMillis() - lastReroute > 12_000L) { offCount += 2; if (offCount >= 3) reroute() else startPreReroute() }
        } else if (headingOff && newFix) {
            // past the turn and going another way: two strikes a fix, so two fixes in a row reroute
            offCount += 2
            if (offCount >= 3) reroute() else startPreReroute()
        } else if (gpsReliableForReroute && newFix) {
            // Still close to the route, but a vehicle moving away from its direction can indicate a wrong turn.
            val seg = Geo.bearing(r.pts[s.segmentIndex], r.pts[min(s.segmentIndex + 1, r.pts.size - 1)])
            if (NavigationPolicy.shouldCountHeadingAwayStrike(s.dist, p.speed, angDiff(seg, p.heading))) {
                if (++offCount >= 3) reroute()
            } else offCount = 0
        } else if (newFix) offCount = 0
        val now = System.currentTimeMillis()
        // while the map follows you, only a window of the route is drawn (cheap to redraw); once you move or zoom the map yourself,
        // the whole rest of the route is drawn, so zooming out shows all of it (it used to stop a few miles ahead)
        val wantWhole = !following
        if (force || lastDraw == 0L || wantWhole != drawnWhole || abs(s.progress - lastDrawProg) > 500.0 || now - lastDraw > 30_000L) {
            lastDraw = now; lastDrawProg = s.progress; drawnWhole = wantWhole
            // a little behind the car (hidden under the grey trail) to well ahead: further at motorway speed, where the view reaches further
            val ahead = if (wantWhole) r.len else if (p.speed > 25.0) 25_000.0 else 12_000.0
            val i0 = idxAt(r, s.progress - 900.0)
            val i1 = min(r.pts.size - 1, idxAt(r, s.progress + ahead) + 1)
            if (i1 > i0) drawMain(r, i0, i1)
        }
        roadLineTick(r, s.progress)
        // off the route, the distance along it stays where you left it (until the new route comes) instead of following the nearest bit
        val guideProg = if (onR) gProg else if (!jump && s.dist <= offLim) s.progress else if (trustProg >= 0.0) trustProg else s.progress
        onRouteNow = onR
        // for the problem report: a line each time the guidance changes how it follows the route (#604)
        if (newFix) {
            val state = when { onR -> "on the route"; jump -> "jump ahead ignored"; wrongWay -> "wrong way"; headingOff -> "heading off the route"; else -> "off the route" }
            if (state != guideState) {
                guideState = state
                try {
                    GuideLog.note(ctx, String.format(java.util.Locale.UK, "%s · %s · guidance at %.2f of %.2f km (closest point %.2f km) · GPS %.0f m from the route (limit %.0f) · GPS accuracy %.0f m%s · %.0f km/h · next: %s",
                        state, if (isCar) "car" else "phone", guideProg / 1000.0, r.len / 1000.0, s.progress / 1000.0, s.dist, offLim, p.acc,
                        if (gpsReliableForReroute) "" else " (too rough to reroute)", p.speed * 3.6, turn?.let { "${it.maneuver} in ${Math.round(it.dist)} m" } ?: "-"))
                } catch (e: Exception) { }
            }
        }
        if (onR) curProg = guideProg
        if (onR && newFix) try { applyRouteLimit(r, guideProg, p) } catch (e: Exception) { }
        else if (!onR && nextLimit != null) { nextLimit = null; map.clearSpeedChanges() }
        updateGuidance(guideProg, onR && android.os.SystemClock.elapsedRealtime() - gFullAt < 1500L)
        syncPulse()
    }

    /** Makes the route line pulse on the map when a turn is close. */
    private var nearTurn = false
    private var pulseUntil = 0L

    private fun syncPulse() {
        val near = !previewing && route != null && (turn?.dist ?: 1e9) < 150.0
        val now = System.currentTimeMillis()
        if (!near) nearTurn = false
        else if (!nearTurn) { nearTurn = true; pulseUntil = now + 5000 }
        map.setTurnPulse(prefs.b(PreferenceKeys.AMBREACT, true) && prefs.b(PreferenceKeys.AMBMAP, true) && near && now < pulseUntil)
    }

    /** Zoom that adapts: closer when a turn is near or the destination is close, wider on fast roads with a long way to go. */
    private var smoothZ = 0.0
    private var smoothZAt = 0L
    // Start each app session with a slightly wider overview. Once real movement is detected,
    // hand control back to the existing speed-based zoom curve for the rest of the session.
    private var hasDetectedMovement = false

    private fun speedZoom(sp: Double): Double = NavigationPolicy.speedZoom(sp)

    /** How far into the junction close-up the camera is (0 none, 1 fully in). */
    private var closeF = 0.0

    /** The roundabout you're coming up to or on: its route, where along it the roundabout starts and where you're off it again (metres). */
    private var ringRoute: Route? = null
    private var ringFrom = -1.0
    private var ringTo = -1.0

    /**
     * On a roundabout, until you've left it. The card goes on to the next turn as soon as you're on it, and the view zoomed out and tilted
     * up again halfway round, just when you're looking for the exit (#832).
     */
    private fun onRing(navigating: Boolean): Boolean {
        val r = route
        if (!navigating || r == null) { ringRoute = null; return false }
        val t = turn
        if (t != null && t.dist < 60.0 && t.maneuver.startsWith("ROUNDABOUT", true)) {
            val at = curProg + t.dist
            // (worked out once a roundabout)
            if (ringRoute !== r || abs(at - ringFrom) > 25.0) {
                val st = r.steps.firstOrNull { abs(it.off - at) < 25.0 && it.maneuver.startsWith("ROUNDABOUT", true) }
                val from = st?.off ?: at
                val len = if (st != null && st.rbOut >= 0.0) try { Geo.roundLength(from, r.len, st.rbOut) { pointAt(r, it).second } } catch (e: Exception) { 0.0 } else 0.0
                ringRoute = r; ringFrom = from; ringTo = from + max(50.0, len)
            }
        }
        return ringRoute === r && curProg in ringFrom..ringTo
    }

    private fun autoZoom(sp: Double, navigating: Boolean): Double {
        if (sp > 1.5) hasDetectedMovement = true
        val now = android.os.SystemClock.uptimeMillis()
        // Auto zoom off (Settings › Map style, GitHub #154): one steady zoom, the one auto zoom uses at about 30 mph, which + and −
        // and your default zoom still move. (Eased to, so switching it off doesn't jump.)
        if (!prefs.b(PreferenceKeys.AUTO_ZOOM, true)) {
            val fixed = (if (navigating) navZoom(13.4) - 0.45 else speedZoom(13.4) - 0.15 - 0.4).coerceIn(if (navigating) 13.5 else 14.6, 18.7)
            val dt0 = if (smoothZAt == 0L) 1.0 else ((now - smoothZAt) / 1000.0).coerceIn(0.05, 2.0)
            smoothZAt = now
            smoothZ = NavigationPolicy.smoothZoom(smoothZ, fixed, maxStep = 0.6 * dt0)
            return smoothZ
        }
        speedLog.addLast(now to sp)
        while (speedLog.isNotEmpty() && now - speedLog.first().first > 8000L) speedLog.removeFirst()
        var z = if (navigating) navZoom(sp) else speedZoom(sp)
        if (navigating) {
            // coming up to traffic lights: in close if you're slowing down (you may be stopping), only a little if you're carrying on
            val dl = nextLightDist()
            if (dl != null && dl < 180.0) {
                val near = ((180.0 - dl) / 180.0).coerceIn(0.0, 1.0)
                val peak = speedLog.maxOfOrNull { it.second } ?: sp
                val slowing = sp < 3.0 || sp < peak * 0.72
                z += (if (slowing) 0.25 else 0.08) * near
            }
            val t = turn
            if (t != null) {
                // Ease closer on approach to a real manoeuvre, then hold a useful junction view.
                val near = ((650.0 - t.dist) / 650.0).coerceIn(0.0, 1.0)
                // (Junction zoom › Further: only a little closer for an ordinary turn, so the roads round it stay in view, José Antonio Arriaga)
                z += (if (junctionZoomLevel() < 0) 0.12 else 0.38) * near
                if (sp > 18) z -= 0.3 * ((t.dist - 2500.0) / 2500.0).coerceIn(0.0, 1.0)

                // Painted lane arrows can be visible well before the turn card is in its final
                // close-up. Zoom in progressively for that whole lane-guidance section so the
                // road-level arrows are readable, especially on motorways and dual carriageways.
                if (laneKey != null && !laneThru && prefs.b(PreferenceKeys.LANEMAP, true)) {
                    val laneRange = if (laneFast) 1300.0 else 450.0
                    val laneNear = ((laneRange - t.dist) / laneRange).coerceIn(0.0, 1.0)
                    z += (if (laneFast) 0.95 else 0.65) * laneNear
                }
            }
            // (kept as close as coming up to it, whatever the next turn's distance)
            if (onRing(true)) { z = max(z, navZoom(sp) + if (junctionZoomLevel() < 0) 0.12 else 0.38); if (smoothZ > 0.0) z = max(z, smoothZ + 0.45) }
            val e = eta
            if (e != null && e.dist < 300) z = max(z, 16.4)
        }
        // Free drive: let speed determine the overview. At walking/parking speeds stay close;
        // on faster roads pull back progressively. Do not apply a fixed extra zoom-out here:
        // it made the map much too distant when stopped and flattened the speed curve.
        if (!navigating) z -= 0.15 * (sp / 3.0).coerceIn(0.0, 1.0) +
            0.25 * ((sp - 3.0) / 17.0).coerceIn(0.0, 1.0) +
            0.35 * ((sp - 20.0) / 20.0).coerceIn(0.0, 1.0)
        // lane view: with lane strips showing, close in on the approach so the lanes are big enough to read at a glance
        // Leave headroom for the lane-guidance floor applied by followCamera().
        var top = 19.0
        val lt = turn
        // Settings › Turn card & lanes › Junction zoom: Closer and Closest come in half a zoom step and a whole one more, for the
        // lanes on a small screen (mini-mie #415)
        // (Further, -1: half a step less, for a wider view round junctions)
        val jz = 0.5 * junctionZoomLevel()
        if (navigating && laneKey != null && !laneThru && lt != null && lt.dist < (if (laneFast) 1300.0 else 450.0) && prefs.b(PreferenceKeys.LANE_VIEW, true)) {
            val laneNear = ((if (laneFast) 1300.0 else 450.0) - lt.dist) / (if (laneFast) 1300.0 else 450.0)
            z = max(z, 16.9 + jz + 0.9 * laneNear.coerceIn(0.0, 1.0))
            top = 18.2 + jz
        }
        if (navigating && closeF > 0.0) { z = max(z, 17.5 + jz + 0.35 * closeF); top = max(top, 18.2 + jz) }
        // Settings > Map > Close road view: held close behind you so the lane markings show the whole way, easing out a little from
        // about 50 km/h to 110 km/h so you still see ahead at motorway speed (karthikeyansr-lgtm #573)
        if (navigating && prefs.b(PreferenceKeys.CLOSE_VIEW, false)) {
            val fast = ((sp - 14.0) / 16.0).coerceIn(0.0, 1.0)
            z = max(z, 17.9 + jz - 0.9 * fast); top = max(top, 18.2 + jz)
        }
        // (the first-open overview zoom-out is applied once, in followCamera; applying it here too doubled it)
        val target = (z - (if (navigating) 0.45 else 0.15))
            .coerceIn(if (navigating) 13.5 else 14.6, top - 0.3)
        // Dampen automatic zoom changes to prevent the camera pulsing in and out around junctions. The limit is per
        // second rather than per GPS fix: at one fix a second a fixed 0.1 step took 10+ seconds to zoom in for a turn.
        val dt = if (smoothZAt == 0L) 1.0 else ((now - smoothZAt) / 1000.0).coerceIn(0.05, 2.0)
        smoothZAt = now
        smoothZ = NavigationPolicy.smoothZoom(smoothZ, target, maxStep = 0.6 * dt)
        return smoothZ
    }

    private var followedFix: Fix? = null
    private var followedNav = false
    /** The card along the bottom opened or folded: your arrow moves clear of it now, not at the next GPS fix. */
    fun coverChanged() { val p = followedFix ?: return; if (following && !previewing) followCamera(p, followedNav) }

    private fun followCamera(p: Fix, navigating: Boolean) {
        followedFix = p; followedNav = navigating
        val sp = p.speed
        val im = prefs.s(PreferenceKeys.MAP_THEME, "immersive") == "immersive"
        // Immersive shows more of the road ahead: the car sits lower on a steeper view
        // The padding pushes the locator down the window (centre sits at (1 + pad) / 2 of the height), in 2D and 3D, on and off a route
        // (on a walk too: your arrow sits low, so more of the line ahead shows)
        val moving = navigating || sp > 2.0 || walk != null
        // the locator sits low on the screen so you see more of what's ahead (centre at (1 + pad) / 2 of the height)
        val flatPad = if (moving) 0.44 else 0.36
        var pad = if (tilt3d) (if (moving) 0.6 else 0.5) else flatPad
        var tilt = if (tilt3d) (if (im) 64.0 else 60.0) else 0.0
        // a lower view shows far fewer distant tiles and labels, which is a large saving on a slow GPU
        val lite = !DeviceClass.strong() || prefs.mapDetail() != "full"
        // the full map stays a touch lower than it used to (fewer distant tiles to draw), the light map lower still
        tilt = minOf(tilt, if (lite) 52.0 else 54.0)
        // your own tilt (Settings > Map look > 3D view): for a wide screen, a tall one and Android Auto separately
        if (tilt3d) {
            val key = if (isCar) PreferenceKeys.TILT_CAR else if (map.isTall()) PreferenceKeys.TILT_TALL else PreferenceKeys.TILT_WIDE
            val mine = prefs.i(key, 0)
            if (mine in 30..80) tilt = mine.toDouble()
        }
        // on a walk the view is flatter (up to 30 degrees), so the streets and the line ahead are easier to read at walking pace
        if (walk != null && !settingsPreview) tilt = minOf(tilt, 30.0)
        // tilt with speed: a little flatter when slow (easier to read streets), lower and further-looking at speed
        // (with the lighter map it only ever flattens, so it never draws more than before)
        if (tilt3d && prefs.b(PreferenceKeys.SPEEDTILT, true)) {
            val f = (sp / 31.0).coerceIn(0.0, 1.0)          // 0 when stopped, 1 at about 70 mph
            tilt += -9.0 * (1.0 - f)
        }
        // coming up to a junction or roundabout the view eases down to a flat 2D map so the turn is easy to read, then tilts back up once you are away from it
        if (navigating && tilt3d && prefs.b(PreferenceKeys.TURN2D, true)) {
            val t = turn
            // only for a real turn or roundabout, only in the last stretch before it, and not at speed
            if (t != null && sp < 22.0 && t.maneuver.uppercase().let { it.contains("ROUNDABOUT") || it.contains("TURN") || it.startsWith("SHARP") }) {
                val reach = (sp * 5.0).coerceIn(80.0, 130.0)
                val f = ((t.dist - 25.0) / (reach - 25.0)).coerceIn(0.0, 1.0)     // 0 at the turn, 1 when it is still a way off
                tilt *= f
                pad = pad * f + flatPad * (1.0 - f)
            } else if (sp < 22.0 && onRing(true)) { tilt = 0.0; pad = flatPad }
        }
        // junction close-up: at slip roads, motorway exits, forks and lane splits the view moves closer and a little flatter for the last
        // 200 m or so. Never at ordinary turns and roundabouts (those flatten to 2D above), and it never tilts the view lower than
        // usual: it used to swing up to 66 degrees (more than the map's normal limit), which filled the screen with horizon just as
        // the 2D view should have shown the junction.
        closeF = 0.0
        if (navigating && tilt3d && prefs.b(PreferenceKeys.JUNCTION_VIEW, true)) {
            val t = turn
            val m = t?.maneuver?.uppercase() ?: ""
            val ordinaryTurn = m.contains("ROUNDABOUT") || m.contains("ROTARY") || m.contains("TURN") || m.startsWith("SHARP") || m.contains("UTURN")
            val complex = t != null && !ordinaryTurn && (m.startsWith("KEEP") || m.contains("EXIT") || m.contains("RAMP") || m.contains("FORK") || (laneKey != null && !laneThru) || t.exitNo.isNotBlank())
            if (t != null && complex && t.dist in 5.0..220.0) {
                closeF = ((220.0 - t.dist) / 140.0).coerceIn(0.0, 1.0)
                if (tilt > 44.0) tilt += (44.0 - tilt) * closeF
            }
        }
        // portrait: keep the locator clear of the trip card (its centre sits at (1 + pad) / 2 of the height)
        // (while a pop-up shows, the cards under it never count as smaller than just before it came: a traffic jam or incident pop-up
        // hides the incident line above the trip card, which shrank the covered part, so your arrow dropped towards the pop-up
        // instead of rising clear of it)
        if (popupCover <= 0.0) coverBeforePopup = bottomCover
        val combinedCover = ((if (popupCover > 0.0) max(bottomCover, coverBeforePopup) else bottomCover) + popupCover).coerceIn(0.0, 0.85)
        // (an upright screen with the search card's recent places open, which reach half way up: above the middle, or the card's top edge
        // covered your arrow)
        pad = ScreenFit.arrowPad(pad, combinedCover, if (!isCar && portraitLayout) -0.4 else 0.0)
        // (not on a route, on a wide screen: your arrow and the road name under it kept above your saved places along the bottom)
        if (!navigating && !isCar && idleBottomCover > 0.0) pad = minOf(pad, 2.0 * (1.0 - idleBottomCover.coerceAtMost(0.5) - 0.09) - 1.0).coerceAtLeast(0.0)
        // (on a walk or ride, slow or standing, the map turns with the compass as well: it stood still while only the arrow turned)
        tBMode = if (northUp) 0 else if (navigating || sp > 2.0 || faceHead != null || faceAsked) 1 else 2
        // stopped for 30 s (lights, a queue): a flat top-down view of the traffic round you, back to normal as soon as you move.
        // Not when you've moved the map yourself, nor in the last 400 m of a route
        run {
            val nowMs = android.os.SystemClock.elapsedRealtime()
            if (sp < 0.8) { if (stoppedSince == 0L) stoppedSince = nowMs } else if (sp > 2.5) { stoppedSince = 0L; overviewDismissed = false }
            if (sp > 4.0) {
                lastDrivingAt = nowMs
                if (nowMs - drivingSavedAt > 60_000L) { drivingSavedAt = nowMs; prefs.put(PreferenceKeys.LAST_DRIVING, System.currentTimeMillis().toString()) }
            }
            // (nor waiting at a turn: the close-up of the junction matters more then)
            val nearEnd = navigating && ((eta?.dist ?: Double.MAX_VALUE) < 400.0 || (turn?.dist ?: Double.MAX_VALUE) < 200.0)
            // only stopped in traffic: you were driving within the last 10 minutes (not the phone lying still at home, which brought
            // it up while sharing a place from another app), and not after you've tapped it away
            val stoppedInTraffic = stoppedSince > 0L && lastDrivingAt > 0L && nowMs - lastDrivingAt < 10 * 60_000L && !overviewDismissed &&
                !nearEnd && arrival == null && walk == null && abs(zoomOffset) < 0.01
            // the circling camera (#376) takes the traffic overview's place when it's switched on
            val orbitOn = prefs.b(PreferenceKeys.ORBIT, false)
            val ov = !orbitOn && prefs.b(PreferenceKeys.STOPPED_OVERVIEW, true) && stoppedInTraffic && nowMs - stoppedSince > 30_000L
            if (ov != stoppedOverview) stoppedOverview = ov
            if (ov) { tilt = 0.0; pad = 0.0 }
            // (not in Settings' small preview, nor in the picture-in-picture window)
            val orb = orbitOn && stoppedInTraffic && nowMs - stoppedSince > orbitAfterMs() && !settingsPreview && pipPad < 0.0
            if (orb && !orbiting) orbitRate = (if (prefs.s(PreferenceKeys.ORBIT_SPEED, "slow") == "medium") 12.0 else 6.0) * (if (prefs.s(PreferenceKeys.ORBIT_DIR, "cw") == "ccw") -1.0 else 1.0)
            orbiting = orb
            // your car in the middle of the screen while the map turns round it
            if (orb) { pad = 0.0; tBMode = 3 }
        }
        // the small live preview in Settings: the full screen's steep tilt and low arrow showed little but sky in a short, wide box,
        // so there the view is gentler, with your arrow in the middle
        if (settingsPreview) { tilt = minOf(tilt, 40.0); pad = 0.0 }
        // (cool running on the car screen: a lower view, which draws far less, #327. It used to go flat, and as it only switches
        // off once the phone is fully cool, a warm phone kept the car map 2D with the tilt setting doing nothing, nonoclub #414)
        if (isCar && coolOn && !settingsPreview) tilt = minOf(tilt, 40.0)
        // (the picture-in-picture window: your arrow low down, so more of the road ahead shows, but clear of the time strip along
        // the bottom; it sat in the middle. Also while stopped, when the traffic view centres it on the full screen, #301)
        if (pipPad >= 0.0) pad = pipPad
        tTilt = tilt; tPad = pad
        // (Settings › Distance behind the car)
        val auto = autoZoom(sp, navigating).let { if (navigating && walk == null) NavigationPolicy.routeDistance(it, prefs.s(PreferenceKeys.ROUTE_ZOOM, "0").toIntOrNull() ?: 0, turn?.dist) else it }
        val requestedZoom = auto + zoomOffset + (if (isCar) carViewportZoomOffset else 0.0) + (if (!navigating) defaultZoom else 0.0)
        // Road-level lane ribbons are only useful when their lane boundaries and the route are
        // distinguishable. Keep a firm camera zoom floor for the entire time they are drawn;
        // user/viewport zoom offsets must not silently pull the map back until the ribbons look
        // detached from the road. Tighten the view as the manoeuvre gets closer.
        val laneTurnDistance = if (navigating) turn?.dist else null
        val laneZoomFloor = if (navigating && laneKey != null && !laneThru && prefs.b(PreferenceKeys.LANE_VIEW, true)) {
            when {
                laneTurnDistance != null && laneTurnDistance < 100.0 -> 18.25
                laneTurnDistance != null && laneTurnDistance < 300.0 -> 18.05
                else -> 17.8
            }
        } else Double.NEGATIVE_INFINITY
        // Apply the first-open overview adjustment after the lane zoom floor so that the
        // floor cannot cancel the requested two-step zoom-out while stationary. Once
        // movement is detected, this offset is zero and the existing zoom policy is unchanged.
        val initialOverviewOffset = if (hasDetectedMovement) 0.0 else 0.8
        tZoom = max(requestedZoom, laneZoomFloor) - initialOverviewOffset
        // (the traffic view pulls back about two zoom levels)
        if (stoppedOverview) tZoom = (tZoom - 1.8).coerceAtLeast(12.5)
        // (the Settings preview as far out as the 3D buildings still show, about zoom 15.5 (they fade out below 15), so as much of
        // the map as possible fits its small box with the buildings still in it)
        if (settingsPreview) tZoom = 15.5
        // (the small picture-in-picture window: further out, so about as much of the road shows as on the full screen, #301)
        tZoom -= pipZoomShift
        // landscape: your arrow moves sideways just enough to clear whatever card is beside it at its height (the search panel
        // and saved places, the turn card, the trip card), and back to the middle when they fold away, e.g. once you're driving.
        // Portrait: the cards span the width, so it stays centred. Mirrored for left-hand drive.
        // Not navigating (on the phone / head unit screen): the arrow sits in the middle of the clear map between the search panel and
        // the buttons, whatever height they reach to, so it's always in the middle of what's left of the map.
        // (Android Auto too: there the outlines are measured within the part of the screen its own buttons leave clear)
        idleSoft = false
        // (the Horizon theme: always the middle of the map between the cards and the buttons, on a route or not)
        val between = AppLook.dock && !portraitLayout && (isCar || bottomCover <= 0.0) && !previewing && pipPad < 0.0
        // (only the search bar up: it's along the top, not beside your arrow)
        // (an upright part of a split screen: the cards are above and below, not beside it, so the middle, #875)
        // (with the search bar on the other side from the cards, it's the only one to keep clear of)
        val onRight = layoutMirrored && !(isCar && carBarLeft); val beside = if (isCar && carBarLeft) listOf(panels[0]) else panels.asList()
        tLeft = if (between && isCar && map.freeUpright()) 0.0
                // (Settings › Android Auto › Keep the arrow in the middle, #896)
                else if (between && isCar && prefs.b(PreferenceKeys.CAR_ARROW_MIDDLE, false)) ScreenFit.carMiddleShift(beside, onRight, map.freeAcross())
                else if (between && isCar && !navigating && recentsFolded && panels[0][3] - panels[0][1] < 0.35f) ScreenFit.carFoldedShift(layoutMirrored, map.freeAcross())
                else if (between && isCar) ScreenFit.carArrowShift(beside, onRight)
                else if (between) ScreenFit.arrowShift(panels.asList(), layoutMirrored,
                    // (Keep the arrow to the side: it stays put when they fold)
                    folded = recentsFolded && !navigating && !prefs.b(PreferenceKeys.ARROW_SIDE, false))
                else if (!navigating && !previewing) idleShift(portraitLayout || bottomCover > 0.0, (1.0 + pad) / 2.0)
                else if (bottomCover <= 0.0) arrowShift((1.0 + pad) / 2.0) else 0.0
        // "Keep the arrow to the side" (GitHub): on a wide screen the arrow stays where the cards put it when they fold away, rather
        // than gliding back to the middle (the side the cards were last on; at first the usual side for this screen)
        if (!between && bottomCover <= 0.0 && !stoppedOverview && !portraitLayout) {
            if (abs(tLeft) > 0.06 && !idleSoft) sideShiftSeen = tLeft
            else if (prefs.b(PreferenceKeys.ARROW_SIDE, false))
                // No remembered side yet: start centred instead of guessing a 30% offset before
                // the screen panels have been measured.
                tLeft = sideShiftSeen ?: 0.0
        }
        // (while a pop-up shows, the arrow keeps its sideways place: rising clear of the pop-up brought it level with the cards on the
        // other side, which pushed it sideways, straight towards the pop-up, on a portrait head unit)
        if (popupCover > 0.0 && navigating) tLeft = leftBeforePopup else leftBeforePopup = tLeft
        if (settingsPreview || orbiting) tLeft = 0.0
        map.cardsMirrored = layoutMirrored
        if (isCar) CarDiag.shift = String.format(Locale.US, "cards %s · arrow shift %.2f", panels.joinToString(" ") { q -> q.joinToString(",") { String.format(Locale.US, "%.2f", it) } }, tLeft)
        camTargetAt = android.os.SystemClock.elapsedRealtime()
    }

    /**
     * Fits [pts] on the map. On Android Auto: into the part beside the cards, using the whole height. It used to leave the bottom
     * 60% empty as if the phone's route panel were there, so on a small car screen the route was a thin strip at the top
     * (neilch0111, #441).
     */
    private fun fitMap(pts: List<LL>, panel: Boolean = true) {
        keepBaseZoom = null
        // the phone's route choice has its own panel (the map leaves room for it); otherwise, around the cards actually showing
        if (!isCar && (previewing || !panel)) { map.fit(pts, panel); return }
        fitAroundCards(pts)
    }

    /**
     * Fits [pts] into the map left clear by the cards on screen (the turn card, the trip card, the map buttons), using all of it:
     * the overview while driving was fitted as if the route choice's panel covered the bottom 60%, so the route ended up small
     * and under the turn card. A card across most of the width takes a band off the top or bottom; a narrower one, a strip off
     * its side.
     */
    private fun fitAroundCards(pts: List<LL>) {
        var l = 0.0; var t = 0.0; var r = 0.0; var b = 0.0
        for (p in panels) {
            val w = (p[2] - p[0]).toDouble(); val h = (p[3] - p[1]).toDouble()
            if (w < 0.02 || h < 0.02) continue
            // (on the car screen only the route choice of a tall screen lies across the bottom)
            if (if (isCar) previewing && w >= 0.65 else w >= 0.5) {
                if ((p[1] + p[3]) / 2.0 < 0.5) t = max(t, p[3].toDouble()) else b = max(b, 1.0 - p[1])
            } else if (if (isCar) !layoutMirrored || (carBarLeft && p === panels[0]) else (p[0] + p[2]) / 2.0 < 0.5) l = max(l, p[2].toDouble()) else r = max(r, 1.0 - p[0])
        }
        // (a little room round the edges, and never less than a third of the map either way)
        fun side(v: Double) = (v + 0.03).coerceIn(0.05, 0.6)
        var fl = side(l); var fr = side(r); var ft = side(t); var fb = side(b)
        if (fl + fr > 0.67) { val k = 0.67 / (fl + fr); fl *= k; fr *= k }
        if (ft + fb > 0.67) { val k = 0.67 / (ft + fb); ft *= k; fb *= k }
        map.fitFrac(pts, fl, ft, fr, fb)
    }

    // outlines of the cards on screen, as parts of its width and height (left, top, right, bottom), reported by the screen
    // (0: the search panel / turn card, 1: the trip card, 2: the map buttons down the other side)
    private val panels = Array(3) { FloatArray(4) }


    /** Counts touches on the map (a finger down or up, a drag, a pinch): the zoom buttons come back on a route when it changes. */
    var mapTouches by mutableStateOf(0)

    /** Panel [i]'s outline as parts of the screen (left, top, right, bottom), all 0 when not known. */
    fun panelAt(i: Int): FloatArray = if (i in panels.indices) panels[i].copyOf() else FloatArray(4)
    /** The car screen's card [i] (0 the turn card, 1 along the bottom) as parts of the whole screen, for keeping the other routes' labels off it. */
    fun setCover(i: Int, l: Float, t: Float, r: Float, b: Float) { val p = map.covers[i]; p[0] = l; p[1] = t; p[2] = r; p[3] = b }
    fun setPanel(i: Int, l: Float, t: Float, r: Float, b: Float) {
        if (i !in panels.indices) return
        val p = panels[i]; p[0] = l; p[1] = t; p[2] = r; p[3] = b
    }

    /**
     * How far to move the arrow sideways (as the camera's side padding) for an arrow at [y] (a part of the screen height):
     * when a card reaches across that height, the arrow moves to the middle of the clear part of the map, a little nearer the
     * card than the exact middle so it doesn't end up far over. Nothing beside it: dead centre.
     */
    private fun arrowShift(y: Double): Double {
        // Use a slightly taller collision band so the locator clears cards in compact Android Auto
        // surfaces too (full-screen, music split, and app-launcher split layouts report different bounds).
        val band = 0.14
        // Which side the cards are on is read from where they actually are, not from the driving side
        var coverL = 0.0; var coverR = 0.0
        for (p in panels) {
            if (p[2] - p[0] < 0.02 || p[3] - p[1] < 0.02) continue
            if (p[1] < y + band && p[3] > y - band) {
                // Android Auto: the app knows which side its cards are on. Working the side out from where they seemed to be could go
                // wrong when the car reported its screen oddly (Uconnect), and then the arrow was pushed left, under the cards
                if (isCar) { if (layoutMirrored) coverR = max(coverR, (1.0 - p[0]).coerceIn(0.0, 1.0)) else coverL = max(coverL, p[2].toDouble().coerceIn(0.0, 1.0)) }
                else if (p[0] + p[2] < 1.0) coverL = max(coverL, p[2].toDouble()) else coverR = max(coverR, 1.0 - p[0])
            }
        }
        val cover = max(coverL, coverR)
        if (cover < 0.05) return 0.0
        // Move farther away from the info/turn card; panel bounds are measured from the actual
        // Compose surface, so this adapts as Android Auto changes between full and split layouts.
        val shift = (cover * 0.78).coerceAtMost(0.42)
        return if (coverR > coverL) -shift else shift
    }

    /**
     * Not navigating: how far to move the arrow sideways so it's centred between the search panel on one side and the map buttons
     * on the other (as a part of the screen width; positive moves it right). Portrait: the search panel is above the arrow, so only the
     * buttons count. Kept small, so it's a gentle nudge off centre rather than a jump.
     */
    /** The last [idleShift] was the small nudge for the search bar alone (not remembered as the side the cards are on). */
    private var idleSoft = false

    private fun idleShift(portrait: Boolean, arrowY: Double = 0.5): Double {
        // Portrait keeps the locator horizontally centred; the vertical control rail must not
        // push it sideways during the first layout pass.
        if (portrait) return 0.0
        var left = 0.0; var right = 1.0
        var softL = 0.0; var softR = 1.0
        idleSoft = false
        for ((i, p) in panels.withIndex()) {
            if (p[2] - p[0] < 0.02 || p[3] - p[1] < 0.02) continue
            if (i == 1) continue                                   // the trip card isn't up when you're not navigating
            if (i == 0 && (portrait || p[2] - p[0] > 0.6f)) continue // full-width in portrait: it's above the arrow, not beside it
            // the map buttons, a thin column against the edge, don't push it: with the column of search and places ending above the
            // arrow (a phone held sideways, where it's kept short), the buttons alone pushed it over towards the search, the wrong way
            if (i == 2 && p[2] - p[0] < 0.12f) continue
            // only along the top (the search bar on its own, with Home / Work and the rest folded away): it's above the arrow, not
            // beside it, so the arrow stays in the middle, as in Waze (GitHub #79: it stayed off to the side)
            // That's judged against where the arrow actually is (low on the screen when tilted): a folded-away recents panel, the
            // search bar alone, reached a little past a fixed 30% on a short car screen and still pushed the arrow well over, more
            // than the full panel did. Anything that ends clearly above the arrow now leaves it in the middle
            if (p[3] < 0.3f || p[3] < arrowY - 0.12) {
                // (still a small nudge away from it below, as the search bar takes that side of the top of the screen)
                if (i == 0) { if (p[0] + p[2] < 1.0) softL = max(softL, p[2].toDouble()) else softR = minOf(softR, p[0].toDouble()) }
                continue
            }
            if (p[0] + p[2] < 1.0) left = max(left, p[2].toDouble()) else right = minOf(right, p[0].toDouble())
        }
        if (right - left < 0.2) return 0.0
        // with the recents panel folded away (only the search bar along the top), the arrow sits a third as far off the middle as it
        // does with the panel down, rather than dead centre: the search bar makes the middle of the map look off to one side
        if (left == 0.0 && right == 1.0 && (softL > 0.0 || softR < 1.0) && softR - softL >= 0.2) {
            idleSoft = true
            return (2.0 * ((softL + softR) / 2.0 - 0.5) / 3.0).coerceIn(-0.14, 0.14)
        }
        // the arrow's spot moves by half the side padding, so twice the distance from the middle
        return (2.0 * ((left + right) / 2.0 - 0.5)).coerceIn(-0.42, 0.42)
    }

    /** "Police directing traffic" in the app's language where it's known (desko1973, #297); null for the others (they say "Police"). */
    private fun policeDirecting(): String? = when (L.lang) {
        "pl" -> "Ruch sterowany przez policję"; "de" -> "Verkehrsregelung durch die Polizei"; "fr" -> "Circulation réglée par la police"
        "es" -> "Tráfico dirigido por la policía"; "it" -> "Traffico regolato dalla polizia"; "nl" -> "Verkeersregeling door de politie"
        "pt", "ptbr" -> "Trânsito controlado pela polícia"; else -> null
    }

    /** "Police" in the incident text, in any of the languages TomTom writes it in (it answers in the app's language). */
    private val policeWord = Regex("(?iu)\\bpoli[csztj]|\\bpolíc|\\bpoliisi|rendőr|полиц|поліц|αστυνομ|警察|경찰|شرطة|משטר|cảnh sát|ตำรวจ|போலீஸ|पोलीस|ಪೊಲೀಸ|పోలీస|പോലീസ|پولیس")
    private fun isPolice(i: Incident): Boolean = policeWord.containsMatchIn(i.text)

    private fun incidentLabel(i: Incident): String = when (i.cat) {
        "roadWorks" -> "Roadworks"; "roadClosed" -> "Road closed"; "accident" -> "Accident"; "breakdown" -> "Broken-down vehicle"
        "jam" -> "Traffic jam"; "laneClosed" -> "Lane closed"; "danger" -> "Hazard"; "mayBeShut" -> "Road may be closed"
        // Mapbox only writes its incidents in English ("Police directing traffic"): in another language a known kind is named in
        // that language and anything else is called an incident, rather than showing English (desko1973, #240)
        else -> if (i.id.startsWith("mb-") && L.lang != "en" && i.text.isNotBlank())
                (if (i.text.contains("police", true)) policeDirecting() ?: "Police" else "Incident")
            // (TomTom also sends this one in English now and then, whatever language it's asked for, desko1973 #332)
            else if (L.lang != "en" && i.text.contains("police directing", true)) policeDirecting() ?: L.t("Police")
            else i.text.ifBlank { "Incident" }
    }

    /** Speed cameras within [radius] m from a downloaded area that covers [p] (null when none does, so they're looked up online). */
    private fun localCameras(p: LL, radius: Double): List<LL>? {
        val area = OfflineRouter.areaWith(ctx, "cameras.tsv", p) ?: return null
        val dLat = radius / 111320.0; val dLon = radius / (111320.0 * cos(Math.toRadians(p.lat)).coerceAtLeast(0.2))
        return OfflineRouter.lamps(ctx, p.lat - dLat, p.lon - dLon, p.lat + dLat, p.lon + dLon, "cameras.tsv", OfflineRouter.packDir(ctx, area), 600)
            .map { a -> LL(a[0], a[1]).also { c -> if (a.size > 2) Overpass.camDir[Overpass.camKey(c)] = a[2] } }.filter { Geo.dist(it, p) <= radius }
    }

    /** Camera alerts are on: switched on in Settings, and not in a country that bans them (unless you've chosen to keep them there). */
    // ------------------------------------------------------------------ your own cameras and speed-check zones (MyCams)

    /** Shown and warned about: the switch in Settings, and not in a country that bans camera warnings (unless that's switched off). */
    fun myCamsOn(): Boolean = prefs.b(PreferenceKeys.MY_CAMS, true) && !(detectedCountry in CAMERA_BANNED && prefs.b(PreferenceKeys.CAMBANOBEY, true))

    /** How far to the next of your own (or, in a zone, how much of it is left), and whether it's a zone. */
    var myDist by mutableStateOf<Int?>(null)
    var myIsZone by mutableStateOf(false)
    /** The next camera of any kind for the lines and badges: how far, and what it's called. */
    val camNext: Int? get() = cameraDist ?: myDist
    /** For launchers that read the navigation notification (#857). */
    fun notifRoute(): NavService.Route? {
        val e = eta ?: return null
        return NavService.Route(walk?.name ?: dest?.name.orEmpty(), e.dist, e.secs, if (walk == null) camNext ?: -1 else -1)
    }

    fun camName(): String = L.t(if (cameraDist != null) (if (cameraRed) "Red-light camera" else "Speed camera") else if (myIsZone) "Your speed-check zone" else "Your speed camera")
    val camPopup: Boolean get() = alert?.kind.let { it == "camera" || it == "mycam" }

    /** The card for one of yours (being added or changed), and the zone started but not ended yet. */
    var myCard by mutableStateOf<MyCams.Item?>(null)
    var zoneStart by mutableStateOf<LL?>(null)
    private val zoneTrail = ArrayList<LL>()
    private var zoneDriven = false

    private var mineShown = -1
    private var mineSpans: List<MyCams.Span> = emptyList()
    private var mineRoute: Route? = null
    private var mineSpansVer = -1
    /** When each was last announced: once per pass, not again for 5 minutes. */
    private val mineSaid = HashMap<Long, Long>()

    /** Draws your own ones again when they've changed or are switched on or off. */
    fun syncMine() {
        MyCams.load(prefs)
        val v = if (myCamsOn()) MyCams.version else -2
        if (v == mineShown) return
        mineShown = v; map.setMine(if (v == -2) emptyList() else MyCams.list)
    }

    private fun checkMine(p: Fix) {
        syncMine()
        // (the road driven while marking a zone out: a point every 25 m, ended by itself after 30 km)
        val zs = zoneStart
        if (zs != null && zoneDriven && p.acc < 60.0) {
            val last = zoneTrail.lastOrNull()
            if (last == null || Geo.dist(last, p.pos) >= 25.0) zoneTrail += p.pos
            if (zoneTrail.size >= 1200) endZone(null)
        }
        if (mineShown < 0 || MyCams.list.isEmpty()) { if (myDist != null) { myDist = null; clearHeldAlert("mycam") }; return }
        val reach = CamWarn.at(prefs.s(PreferenceKeys.CAM_WARN, "normal"), p.speed)
        val r = route
        val a: MyCams.Ahead?
        if (navigatingNow() && r != null && onRouteNow) {
            if (mineRoute !== r || mineSpansVer != MyCams.version) {
                mineRoute = r; mineSpansVer = MyCams.version; mineSpans = emptyList()
                val l = MyCams.list
                scope.launch { val s = withContext(Dispatchers.Default) { MyCams.along(l, r.pts, r.cum) }; if (mineRoute === r) mineSpans = s }
            }
            a = MyCams.next(mineSpans, max(curProg, if (glideOnRoute && glideRoute === r) gProg else 0.0), reach)
        } else a = if (p.speed > 3.0) MyCams.ahead(MyCams.list, p.pos, p.heading, reach) else if (myDist != null) return else null
        // (one of the app's own cameras at the same place says it already)
        val cam = cameraDist
        if (a == null || (cam != null && !a.item.zone && abs(cam - a.dist) < 120.0)) { if (myDist != null) { myDist = null; clearHeldAlert("mycam") }; return }
        if (myIsZone != a.item.zone) myIsZone = a.item.zone
        myDist = a.dist.toInt()
        if (p.speed < 2.0) return
        val nowMs = System.currentTimeMillis()
        val said = mineSaid[a.item.id]
        // (still in sight: not a new pass, however slow the traffic)
        mineSaid[a.item.id] = nowMs
        if (said != null && nowMs - said < 5 * 60_000L) return
        val how = prefs.s(PreferenceKeys.CAM_HOW, "both")
        if (how == "both" || how == "chime") chime(android.media.ToneGenerator.TONE_PROP_PROMPT)
        val zone = a.item.zone
        val lim = if (a.item.kmh > 0) mySpeed(a.item.kmh) else ""
        if (prefs.b(PreferenceKeys.CAM_POPUP, true)) raiseAlert("mycam", L.t(if (zone) "Your speed-check zone" else "Your speed camera"), 7000, sub = listOf(lim, a.item.road).filter { it.isNotBlank() }.joinToString(" · "), stay = prefs.b(PreferenceKeys.CAM_POPUP_STAY, false))
        if (how == "both" || how == "voice") speak(L.voiced { if (a.inside) L.t("Your speed-check zone") else L.t(if (zone) "Your speed-check zone ahead" else "Your speed camera ahead") }, true)
    }

    /** "30 mph" or "50 km/h" for a limit kept in km/h. */
    fun mySpeed(kmh: Double): String = if (imperial) "${Math.round(kmh / 1.609344)} mph" else "${Math.round(kmh)} km/h"

    private fun newMine(zone: Boolean, pts: List<LL>, dir: Double, side: Int) = MyCams.Item(System.currentTimeMillis(), zone, pts, dir, side,
        (speedLimit ?: 0.0).coerceAtLeast(0.0) * 3.6, roadNow.take(80))

    fun saveMine(i: MyCams.Item) { MyCams.put(prefs, i); myCard = null; syncMine() }
    fun removeMine(i: MyCams.Item) { MyCams.remove(prefs, i.id); myCard = null; syncMine() }
    /** On the move: kept straight away, with Undo. Stopped: its card first, to choose the side and limit. */
    private fun keepMine(i: MyCams.Item) {
        if ((fix?.speed ?: 0.0) < 1.5 && !isCar) { myCard = i; return }
        saveMine(i)
        toastAction(L.t("Saved"), L.t("Undo"), 6000) { removeMine(i) }
        // (just added where you are: not warned about on the spot)
        mineSaid[i.id] = System.currentTimeMillis()
    }

    /** Report › Speed camera: one where you are now, watching the side you're on. */
    fun addMyCamera() {
        val f = fix ?: return toast(L.t("Waiting for GPS"), 2500)
        val dir = if (f.speed > 2.0) f.heading else -1.0
        keepMine(newMine(false, listOf(f.pos), dir, if (dir < 0) MyCams.BOTH else MyCams.MINE))
    }

    /** A camera at a spot tapped on the map: its card, with the road's direction there. */
    fun addMyCameraAt(p: LL) {
        val dir = map.roadDir(p) ?: -1.0
        val h = here; here = null
        myCard = newMine(false, listOf(p), dir, MyCams.BOTH).copy(kmh = (h?.limitMs ?: 0.0) * 3.6, road = h?.road.orEmpty().take(80))
    }

    /** Report › Speed-check zone: starts it where you are, or ends it there. [at]: a spot tapped on the map instead. */
    fun markZone(at: LL? = null) {
        if (zoneStart != null) { endZone(at); return }
        val p = at ?: fix?.pos ?: return toast(L.t("Waiting for GPS"), 2500)
        zoneTrail.clear(); zoneTrail += p; zoneDriven = at == null; zoneStart = p
        toast(L.t("Zone started. Choose End zone here where it ends"), 5000)
    }

    private fun endZone(at: LL?) {
        val start = zoneStart ?: return
        val end = at ?: fix?.pos ?: return
        zoneStart = null
        val driven = zoneDriven && at == null
        val pts = if (driven) MyCams.thin(if (Geo.dist(zoneTrail.last(), end) > 5.0) zoneTrail + end else zoneTrail.toList()) else listOf(start, end)
        zoneTrail.clear()
        val h = here; if (at != null) here = null
        // (ended where it started: taken as a change of mind)
        if (pts.size < 2 || Geo.dist(start, end) < 30.0 && !driven) return
        val i = newMine(true, pts, -1.0, if (driven) MyCams.MINE else MyCams.BOTH).let { if (at != null) it.copy(kmh = (h?.limitMs ?: 0.0) * 3.6, road = h?.road.orEmpty().take(80)) else it }
        if (driven) { keepMine(i); return }
        myCard = i
        // two spots on the map: the road between them, so the zone follows its bends (a straight line when no route is found)
        if (Geo.dist(start, end) > 30_000.0) return
        scope.launch {
            val road = withContext(Dispatchers.IO) {
                try { (if (hasKey && online()) routesFrom(start, end, false, 0L, emptyList(), -1.0, true) else OfflineRouter.routes(ctx, start, end)).firstOrNull()?.pts } catch (e: Throwable) { null }
            } ?: return@launch
            var d = 0.0; for (k in 0 until road.size - 1) d += Geo.dist(road[k], road[k + 1])
            // (a long way round means the two spots are on different roads, or the wrong side of a dual carriageway)
            if (road.size < 2 || d > Geo.dist(start, end) * 1.8 + 150.0) return@launch
            val t = MyCams.thin(road)
            if (myCard?.id == i.id) myCard = myCard?.copy(pts = t)
            else MyCams.list.firstOrNull { it.id == i.id }?.let { MyCams.put(prefs, it.copy(pts = t)); syncMine() }
        }
    }

    fun camerasOn(): Boolean = prefs.b(PreferenceKeys.CAMERA_WARNINGS, true) && !(detectedCountry in CAMERA_BANNED && prefs.b(PreferenceKeys.CAMBANOBEY, true))

    /**
     * Says that camera warnings have been switched off, the first time you're in a country that bans them, and never again for
     * that country (it came back every time the app opened, GitHub #120). It names the switch that keeps them on there, as the
     * main Speed cameras switch being on doesn't (it was taken for a fault).
     */
    private fun noteCameraBan() {
        val cc = detectedCountry
        val name = CAMERA_BANNED[cc] ?: return
        if (!prefs.b(PreferenceKeys.CAMERA_WARNINGS, true) || !prefs.b(PreferenceKeys.CAMBANOBEY, true)) return
        val seen = prefs.s(PreferenceKeys.CAMBAN_SEEN, "").split(',').filter { it.isNotBlank() }
        if (cc in seen) return
        prefs.put(PreferenceKeys.CAMBAN_SEEN, (seen + cc).joinToString(","))
        toast(L.t("Speed camera alerts are off in {0}, where they aren't allowed. You can change this in Settings > Alerts.", name) +
            " (" + L.t("Off where they're banned") + ")", 9000)
    }

    /**
     * Whether camera [c], [d] metres ahead, checks traffic going your way ([heading]). Which carriageway it stands by decides ([CamRoads]);
     * on an ordinary road, which way it is mapped as pointing. While the roads by it are still being looked up it waits a moment ([CamWarn.wait]).
     */
    private fun camFacesUs(c: LL, heading: Double, d: Double, speed: Double, warnAt: Double): Boolean {
        val roads = CamRoads.by(ctx, c)
        if (roads == null && CamWarn.wait(d, warnAt, speed)) return false
        when (roads?.let { CamRoads.side(it, heading) }) { CamRoads.Side.YOURS -> return true; CamRoads.Side.OTHERS -> return false; else -> { } }
        return Overpass.camDir[Overpass.camKey(c)]?.let { SpeedCams.checks(it, heading, detectedCountry) } ?: true
    }

    /** The cameras from the search around you (route or not). */
    private var aroundCams: List<LL> = emptyList()

    /** The cameras shown and warned about: the ones around you plus the ones found along the route, within 10 km. */
    private fun mergeCams() {
        val here = fix?.pos
        val seen = HashSet<Long>()
        val out = ArrayList<LL>()
        for (c in aroundCams + knownCams) {
            if (here != null && Geo.dist(here, c) > 10_000.0) continue
            if (seen.add(Math.round(c.lat * 1e5) * 1000003L + Math.round(c.lon * 1e5))) out += c
        }
        cameras = out
        // the cameras along a route are matched as soon as it's planned (the route choice and demo drives too), not only once
        // you're driving it: a camera far along the route used to show only when you got within 10 km of it
        route?.let { r -> if (camsRoute !== r || camsCount != camsSig()) updateRouteCams(r, curProg) }
        // on a route only the cameras on it are drawn (the ones still ahead); choosing a route, just the whole route's (not the ones
        // round you, which cluttered the overview); otherwise every camera around you
        val shown = when {
            navigatingNow() -> routeCams.filter { it.second > curProg - 20.0 }.map { it.first }
            previewing && route != null -> if (camsRoute === route) routeCams.map { it.first } else emptyList()
            route != null && camsRoute === route -> (routeCams.map { it.first } + out).distinct()
            else -> out
        }
        // (the route's own come first: those show however far you zoom out)
        val far = when { navigatingNow() || (previewing && route != null) -> shown.size; route != null && camsRoute === route -> routeCams.distinctBy { it.first }.size; else -> 0 }
        if (shown != camsShown || far != camsShownFar) { camsShown = shown; camsShownFar = far; map.setCameras(shown, far) }
    }
    private var camsShown: List<LL>? = null
    private var camsShownFar = 0
    /** Changes when any of the lists the route's cameras come from does. */
    private fun camsSig() = (System.identityHashCode(knownCams) * 31 + System.identityHashCode(aroundCams)) * 31 + SpeedCams.version
    private var camsMergedAt = 0L
    /** How far along the route you are (updated with every GPS fix while on it). */
    @Volatile private var curProg = 0.0
    /** Where along the route the camera being counted down to is (−1 for none), so its distance runs down with the arrow. */
    private var camOnRoute = -1.0
    private var onRouteNow = false
    private fun navigatingNow() = route != null && !previewing

    /** Every speed camera found along routes so far (by the map's search along the route, together with the traffic lights). */
    @Volatile private var knownCams: List<LL> = emptyList()
    private var camsCount = -1
    init { map.onRouteCameras = { c -> if (c != knownCams) knownCams = c; if (camerasOn()) mergeCams() } }

    /** How far along the route each traffic light on it is (metres, in order), for zooming in as you come up to one. */
    @Volatile private var lightOffs = DoubleArray(0)
    private var lightRoute: Route? = null
    private var lightPts: List<LL> = emptyList()
    init {
        map.onRouteSignals = { pts ->
            val r = route
            if (r == null || pts.isEmpty()) { lightOffs = DoubleArray(0); lightRoute = null; lightPts = emptyList() }
            // (the same lights on the same route: nothing to work out again)
            else if (r === lightRoute && pts == lightPts) { }
            else scope.launch(Dispatchers.Default) {
                val offs = try { pts.take(600).map { offsetAlong(r, it) }.sorted().toDoubleArray() } catch (e: Throwable) { DoubleArray(0) }
                withContext(Dispatchers.Main) { if (route === r) { lightOffs = offs; lightRoute = r; lightPts = pts } }
            }
        }
    }

    /** How far along [r] the point nearest to [p] is, in metres (on its own: it doesn't touch the position tracking). */
    private fun offsetAlong(r: Route, p: LL): Double {
        val pts = r.pts
        val k = cos(Geo.rad(p.lat)) * 111320.0; val k2 = 110574.0
        var bd = 1e12; var bo = 0.0
        for (i in 0 until pts.size - 1) {
            val ax = (pts[i].lon - p.lon) * k; val ay = (pts[i].lat - p.lat) * k2
            val bx = (pts[i + 1].lon - p.lon) * k; val by = (pts[i + 1].lat - p.lat) * k2
            if ((ax > bd && bx > bd) || (ax < -bd && bx < -bd) || (ay > bd && by > bd) || (ay < -bd && by < -bd)) continue
            val dx = bx - ax; val dy = by - ay
            val l2 = dx * dx + dy * dy
            val t = (if (l2 > 0) -(ax * dx + ay * dy) / l2 else 0.0).coerceIn(0.0, 1.0)
            val d = hypot(ax + dx * t, ay + dy * t)
            if (d < bd) { bd = d; bo = r.cum[i] + (r.cum[i + 1] - r.cum[i]) * t }
        }
        return bo
    }

    /** Recent speeds (time, m/s), to tell whether you're slowing down for a traffic light. */
    private val speedLog = ArrayDeque<Pair<Long, Double>>()

    /** Distance to the next traffic light on the route ahead (null when none within 400 m). */
    private fun nextLightDist(): Double? {
        val r = route ?: return null
        if (lightRoute !== r) return null
        val offs = lightOffs
        val prog = curProgress
        for (o in offs) { val d = o - prog; if (d > 5.0) return if (d < 400.0) d else null }
        return null
    }

    /**
     * The driving zoom on a route: closer the slower you go, and by the kind of road you're on (closer on town streets, further out
     * on motorways). About z17.6 at 30 mph in town, z16 at 70 on a motorway.
     */
    private fun navZoom(sp: Double): Double {
        val f = fix
        val cls = if (f != null) try { map.roadAt(f.pos, f.heading)?.cls } catch (e: Throwable) { null } else null
        return NavigationPolicy.routeSpeedZoom(sp, cls)
    }

    /**
     * Speed cameras along the whole route, with how far along it each one is. The cameras come from the map's search along the
     * route (one combined request per stretch with the traffic lights), so this needs no requests of its own: it just matches
     * them to the route whenever more arrive or the route changes.
     */
    private fun updateRouteCams(r: Route, @Suppress("UNUSED_PARAMETER") progress: Double) {
        // the ones found along the route and the ones from the search round you: on a route only the matched ones are shown and
        // warned about, so a camera the route search missed (a busy server, a stretch not searched yet) used to be left out
        // altogether even though the search round you had it
        val cams = knownCams + aroundCams
        // (redone when either list is replaced, not just when the count changes: a fresh search round you can have as many
        // cameras as the last one but different ones)
        val sig = camsSig()
        if (camsRoute === r && camsCount == sig) return
        camsRoute = r; camsCount = sig
        if (cams.isEmpty() && !SpeedCams.ready) { routeCams = emptyList(); return }
        scope.launch {
            val found = withContext(Dispatchers.Default) {
                // points every ~50 m along the route, in a coarse grid so each camera only checks the route nearby
                val grid = HashMap<Long, ArrayList<Int>>()
                val pts = ArrayList<LL>(); val offs = ArrayList<Double>()
                var last = -1e9
                fun key(lat: Double, lon: Double) = Math.floor(lat / 0.002).toLong() * 1000003L + Math.floor(lon / 0.003).toLong()
                for (n in r.pts.indices) if (r.cum[n] - last >= 50.0 || n == r.pts.size - 1) {
                    grid.getOrPut(key(r.pts[n].lat, r.pts[n].lon)) { ArrayList() }.add(pts.size)
                    pts += r.pts[n]; offs += r.cum[n]; last = r.cum[n]
                }
                // the world list's cameras near the route, from one end of it to the other
                val listed = if (pts.isEmpty()) emptyList() else SpeedCams.box(pts.minOf { it.lat } - 0.002, pts.minOf { it.lon } - 0.003, pts.maxOf { it.lat } + 0.002, pts.maxOf { it.lon } + 0.003) { y, x ->
                    val k = key(y, x); (-1..1).any { dy -> (-1..1).any { dx -> grid.containsKey(k + dy * 1000003L + dx) } }
                }.orEmpty()
                val out = ArrayList<Pair<LL, Double>>()
                val kx = 111_320.0 * cos(Math.toRadians(c0Lat(r))); val ky = 110_540.0
                for (c in listed + cams) {
                    // the distance from the camera to the route's line itself (not just its nearest point, which could be 25 m
                    // away along the road): within 30 m it's on the route. It used to be 45 m from a point, which took in
                    // cameras on a road alongside and gave alerts with no camera coming up
                    var bestD = 30.0; var off = -1.0
                    val k = key(c.lat, c.lon)
                    var bi = -1
                    for (dy in -1..1) for (dx in -1..1) grid[k + dy * 1000003L + dx]?.forEach { i ->
                        if (i + 1 >= pts.size) return@forEach
                        val ax = (pts[i].lon - c.lon) * kx; val ay = (pts[i].lat - c.lat) * ky
                        val bx = (pts[i + 1].lon - c.lon) * kx; val by = (pts[i + 1].lat - c.lat) * ky
                        val dx2 = bx - ax; val dy2 = by - ay
                        val l2 = dx2 * dx2 + dy2 * dy2
                        val t = if (l2 > 0.01) (-(ax * dx2 + ay * dy2) / l2).coerceIn(0.0, 1.0) else 0.0
                        val d = Math.hypot(ax + dx2 * t, ay + dy2 * t)
                        if (d < bestD) { bestD = d; off = offs[i] + (offs[i + 1] - offs[i]) * t; bi = i }
                    }
                    // a camera that checks a side road, or stands on the other carriageway: not on your route
                    val cd = Overpass.camDir[Overpass.camKey(c)]
                    // Directionless camera records are ambiguous on divided roads: require a tighter route-line match.
                    if (cd == null && bestD > 17.0) off = -1.0
                    if (off >= 0 && cd != null && bi >= 0 && bi + 1 < pts.size) { val w = SpeedCams.way(cd, Geo.bearing(pts[bi], pts[bi + 1])); if (w == 0 || w < 0 && bestD > SpeedCams.AGAINST) off = -1.0 }
                    // (the same camera mapped twice, on the road and beside it, is one camera: one alert)
                    if (off >= 0 && out.none { abs(it.second - off) < 40.0 && Geo.dist(it.first, c) < 60.0 }) out += c to off
                }
                out.sortBy { it.second }
                out
            }
            if (camsRoute === r) { routeCams = found; hazardSig = 0; mergeCams() }
        }
    }

    private fun c0Lat(r: Route): Double = r.pts.firstOrNull()?.lat ?: 0.0

    /** A report you made from the map: what it is, where, and when. They are kept on this device only. */
    class Report(val kind: String, val pos: LL, val t: Long)

    /** How long each kind of report lasts, its map icon, and what is said when you come up to it. */
    private fun reportLife(k: String) = when (k) { "hazard", "traffic" -> 3_600_000L; "accident", "breakdown" -> 2 * 3_600_000L; "mobilecam" -> 4 * 3_600_000L; "roadworks" -> 8 * 3_600_000L; else -> 3 * 3_600_000L }
    // (roadworks and closed roads come only from other drivers or other sources, with the map's roadworks and closure icons)
    private fun reportIcon(k: String) = when (k) { "accident" -> 4; "hazard" -> 5; "breakdown" -> 6; "mobilecam" -> 7; "traffic" -> 8; "roadworks" -> 1; "closed" -> 2; else -> 3 }
    fun reportName(k: String) = when (k) { "accident" -> "Accident"; "hazard" -> "Hazard"; "breakdown" -> "Broken-down vehicle"; "mobilecam" -> "Mobile speed camera"; "traffic" -> "Traffic jam"; "roadworks" -> "Roadworks"; "closed" -> "Road closed"; else -> "Police" }

    /** Reports still in force (older police-only reports are read too). */
    fun reportsActive(): List<Report> {
        val now = System.currentTimeMillis()
        val out = ArrayList<Report>()
        for (r in prefs.s(PreferenceKeys.POLICEREP, "").split(";")) {
            val q = r.split(",")
            val la = q.getOrNull(0)?.toDoubleOrNull(); val lo = q.getOrNull(1)?.toDoubleOrNull(); val t = q.getOrNull(2)?.toLongOrNull()
            if (la != null && lo != null && t != null && now - t < reportLife("police")) out += Report("police", LL(la, lo), t)
        }
        for (r in prefs.s(PreferenceKeys.REPORTS, "").split(";")) {
            val q = r.split(",")
            val k = q.getOrNull(0).orEmpty()
            val la = q.getOrNull(1)?.toDoubleOrNull(); val lo = q.getOrNull(2)?.toDoubleOrNull(); val t = q.getOrNull(3)?.toLongOrNull()
            if (k.isNotBlank() && la != null && lo != null && t != null && now - t < reportLife(k)) out += Report(k, LL(la, lo), t)
        }
        return out
    }

    fun report(kind: String) {
        val p = fix?.pos
        if (p == null) { toast(L.t("Waiting for GPS"), 2500); return }
        val keep = reportsActive().takeLast(29)
        val list = keep + Report(kind, p, System.currentTimeMillis())
        prefs.put(PreferenceKeys.REPORTS, list.joinToString(";") { "${it.kind},${it.pos.lat},${it.pos.lon},${it.t}" })
        prefs.put(PreferenceKeys.POLICEREP, "")
        val made = list.last()
        // a report made by mistake can be taken back straight away
        toastAction(L.t("{0} report saved here", L.t(reportName(kind))), L.t("Undo"), 6000) { removeReport(made) }
        pushHazards(hzProgress)
        shareReport(made)
    }

    /** The report of yours nearest [p] (where the map was tapped), within about 60 m. */
    fun reportAt(p: LL): Report? = reportsActive().minByOrNull { Geo.dist(it.pos, p) }?.takeIf { Geo.dist(it.pos, p) < 60.0 }

    /** The roadworks or closure sign tapped on the map, and where its card is on the screen (left, top, right, bottom as parts of it). */
    var signCard by mutableStateOf<SignInfo?>(null)
    @Volatile var signBox = FloatArray(4)
    /** The same for the route choice's cards: along the bottom, and at the top on an upright phone. */
    val choiceBoxes = Array(2) { FloatArray(4) }
    private var signToken = 0
    /** Its card, which closes by itself after 15 seconds. Worked out from the traffic already on the device: nothing is asked for. */
    private fun showSign(p: LL, shut: Boolean) {
        val token = ++signToken
        scope.launch {
            val info = withContext(Dispatchers.Default) {
                val dLat = 0.1; val dLon = 0.1 / kotlin.math.cos(Math.toRadians(p.lat)).coerceAtLeast(0.2)
                val all = HereTraffic.events(p.lon - dLon, p.lat - dLat, p.lon + dLon, p.lat + dLat).filter { hazardKind(it) == if (shut) 2 else 1 }
                // (the sign may be from the open data, a little way from where HERE has the same thing)
                val it = all.minByOrNull { i -> Geo.dist(i.pts.first(), p) }?.takeIf { i -> Geo.dist(i.pts.first(), p) < 100.0 }
                val pts = if (it == null) emptyList() else all.filter { i -> HereTraffic.whole(i.id) == HereTraffic.whole(it.id) }.flatMap { i -> i.pts }
                fun form(want: String, plain: String) = try { android.text.format.DateFormat.getBestDateTimePattern(L.locale, want) ?: plain } catch (e: Exception) { plain }
                SignInfo(p, shut, if (it == null) "" else SignWords.until(it.until, System.currentTimeMillis(), Clock.hmPattern(), L.locale, form("dMMM", "d MMM"), form("dMMMyyyy", "d MMM yyyy")), SignWords.span(pts))
            }
            if (token != signToken) return@launch
            here = null; reportCard = null; myCard = null; signCard = info
            delay(15_000); if (token == signToken) signCard = null
        }
    }

    /** Shows the Remove / Keep card for one of your reports; it closes by itself after 10 seconds. */
    private var reportCardToken = 0
    /** The card of the report whose sign stands at [p], which closes by itself after 15 seconds. False: there is none. */
    private fun showReport(p: LL): Boolean {
        val info = reportsActive().firstOrNull { it.pos == p }?.let { ReportInfo(it.kind, reportIcon(it.kind), reportName(it.kind), reportAge(it), p, own = it) }
            ?: sharedPins.firstOrNull { it.first == p }?.let { (_, m) ->
                val r = m.report; val kind = SharedReportLogic.kindOf(r.type); val sec = System.currentTimeMillis() / 1000L
                // (those grouped with it too: what is said about the sign is about all of them)
                val near = SharedReportSync.all.filter { it.type == r.type && it.expires > sec && it.id != r.id && Geo.dist(LL(it.lat, it.lon), p) < 150.0 }.map { it.id }
                ReportInfo(kind, reportIcon(kind), sharedName(r), sharedFrom(r), p, ids = if (r.id in sharedVoted) emptyList() else listOf(r.id) + near.take(3))
            }
            // (roadworks and closures have their own card)
            ?: (incMatches.map { it.inc } + nearIncidents).firstOrNull { official(it) && it.pts.firstOrNull() == p }?.let {
                val dgt = it.id.startsWith("dgt-")
                ReportInfo(it.cat, hazardKind(it), incidentLabel(it), L.t(if (dgt) "From the DGT (Spain)" else "From the official traffic service"), p, if (dgt) it.text else "", hide = it.id)
            } ?: return false
        signCard = null; myCard = null; here = null; reportCard = info
        val token = ++reportCardToken
        scope.launch { delay(15_000); if (token == reportCardToken) reportCard = null }
        return true
    }
    private fun official(i: Incident) = (i.id.startsWith("dgt-") || i.id.startsWith(RoadEvents.ID)) && hazardKind(i) in 3..8

    /** "Hide from my map" on an official report: its sign goes, and nothing more is said about it on this device. */
    fun hideReport(r: ReportInfo) {
        reportCard = null; reportCardToken++
        HiddenReports.add(prefs, listOf(r.hide)); dropHidden()
    }
    private var hiddenSeen = 0
    /** Takes what was hidden (here, or on the phone's or the car's screen) off the map and out of the warnings. */
    private fun dropHidden() {
        if (hiddenSeen == HiddenReports.version) return
        hiddenSeen = HiddenReports.version
        nearIncidents = nearIncidents.filterNot { HiddenReports.has(prefs, it.id) }
        if (incMatches.any { HiddenReports.has(prefs, it.inc.id) }) { incMatches = incMatches.filterNot { HiddenReports.has(prefs, it.inc.id) }; holdUps = HoldUps.joined(incMatches) }
        sharedSortVersion = -1
        pushHazards(hzProgress)
    }

    /** "Still there" or "Gone" on the card of other drivers' reports. */
    fun voteReport(r: ReportInfo, still: Boolean) {
        reportCard = null; reportCardToken++
        val ids = r.ids; if (ids.isEmpty()) return
        voteShared(ids.first(), still)
        if (!still) for (id in ids.drop(1)) voteShared(id, false, quiet = true)
    }

    /** "Your report · 12 min ago" for the card. */
    fun reportAge(r: Report): String {
        val min = ((System.currentTimeMillis() - r.t) / 60_000L).toInt()
        val ago = when { min < 1 -> L.t("just now"); min < 60 -> L.t("{0} min ago", min); else -> L.t("{0} h ago", min / 60) }
        return L.t("Your report · {0}", ago)
    }

    /** Takes one report away (the rest stay). */
    fun removeReport(r: Report) {
        val keep = reportsActive().filterNot { it.kind == r.kind && it.t == r.t && Geo.dist(it.pos, r.pos) < 1.0 }
        prefs.put(PreferenceKeys.REPORTS, keep.joinToString(";") { "${it.kind},${it.pos.lat},${it.pos.lon},${it.t}" })
        prefs.put(PreferenceKeys.POLICEREP, "")
        if (reportCard != null) { reportCard = null; reportCardToken++ }
        pushHazards(hzProgress)
        // (and from other drivers' maps, if it was shared)
        if (SharedReportSync.available) scope.launch(Dispatchers.IO) { SharedReportSync.takeBack(prefs, r.kind, r.t) }
        toast(L.t("Report removed"), 2500)
    }

    fun reportPolice() = report("police")

    // ------------------------------------------------------------------ shared road reports (other drivers' reports; SharedReportSync)

    /** Other drivers' reports are fetched and shown: the switch in Settings (on until it's touched). */
    fun sharedShowOn(): Boolean = SharedReportSync.available && prefs.b(PreferenceKeys.SHARED_SHOW, true)

    private var sharedOffText = ""
    private var sharedOffSet = emptySet<String>()
    private fun sharedOffTypes(): Set<String> {
        val t = prefs.s(PreferenceKeys.SHARED_OFF, "")
        if (t != sharedOffText) { sharedOffText = t; sharedOffSet = t.split(',').filter { it.isNotBlank() }.toSet() }
        return sharedOffSet
    }

    /** Asks once, the first time you report something, whether your reports may be shared with other drivers. */
    var askShare by mutableStateOf(false)
    /** The report waiting for that answer (sent if the answer is yes). */
    private var shareWaiting: Report? = null

    /** The markers for shared reports near you (grouped and capped), worked out in the background; and those worth a warning. */
    @Volatile private var sharedMarkers: List<Pair<LL, Int>> = emptyList()
    /** Which report each of them stands for, for a tap. */
    private var sharedPins: List<Pair<LL, SharedMarker>> = emptyList()
    @Volatile private var sharedNear: List<SharedReport> = emptyList()
    private var sharedSortAt = 0L
    private var sharedSortPos: LL? = null
    /** Where the map was being looked at, away from you, when reports were last asked for and last sorted. */
    private var sharedLookAsked: LL? = null
    private var sharedSortLook: LL? = null
    private var sharedSortVersion = -1
    private var sharedSortRules = ""
    private val sharedAlerted = HashSet<String>()
    @Volatile private var sharedBusy = false
    @Volatile private var sharedRound = 0
    private var sharedLoadAsked = false

    private fun shareReport(r: Report) {
        if (!SharedReportSync.available || simMode != 0) return
        when (prefs.s(PreferenceKeys.SHARED_SEND, "")) {
            "yes" -> sendShared(r)
            "no" -> {}
            else -> { shareWaiting = r; askShare = true }
        }
    }

    /** The answer to "Share your reports with other drivers?" (also the switch in Settings); [partner]: with Pusula Maps as well. */
    fun setShareReports(yes: Boolean, partner: Boolean? = null) {
        if (partner != null) prefs.put(PreferenceKeys.SHARED_PARTNER, if (partner) "yes" else "no")
        prefs.put(PreferenceKeys.SHARED_SEND, if (yes) "yes" else "no")
        askShare = false
        val w = shareWaiting; shareWaiting = null
        // (the report that asked the question goes too, if it's still recent)
        if (yes && w != null && System.currentTimeMillis() - w.t < 10 * 60_000L) sendShared(w)
    }

    private fun sendShared(r: Report) {
        val f = fix
        val heading = if (f != null && f.speed > 3.0) f.heading else -1.0
        val acc = f?.acc ?: 0.0
        scope.launch(Dispatchers.IO) { SharedReportSync.send(prefs, SharedReportLogic.Waiting(r.kind, r.pos, heading, acc, r.t)) }
    }

    /** What another driver's report is called. (Pusula Maps' cameras can be fixed or mobile: their app has one kind for both.) */
    private fun sharedName(r: SharedReport): String = if (SharedReportLogic.anyCamera(r)) "Speed camera" else reportName(SharedReportLogic.kindOf(r.type))

    /** "From Horizon · 12 min ago". */
    private fun sharedFrom(r: SharedReport): String {
        val min = ((System.currentTimeMillis() / 1000L - r.created) / 60L).toInt().coerceAtLeast(0)
        val ago = when { min < 1 -> L.t("just now"); min < 60 -> L.t("{0} min ago", min); else -> L.t("{0} h ago", min / 60) }
        return when (r.source) { "user" -> L.t("From Horizon · {0}", ago); "pusula" -> L.t("From Pusula Maps · {0}", ago); else -> ago }
    }

    /** "Still there" or "Gone" pressed on the pop-up for another driver's report [id]. Never waits for the server. */
    fun voteShared(id: String, still: Boolean, quiet: Boolean = false) {
        if (id.isBlank()) return
        // (the pop-up goes at once; a second tap on it can't vote twice)
        if (alert?.voteId == id) { alertToken++; alert = null; nextAlert() }
        if (!sharedVoted.add(id)) return
        if (!quiet) toast(L.t(if (still) "Thanks: confirmed" else "Thanks: marked as gone"), 2000)
        // (gone from your own map at once: other drivers' votes may be needed before it goes from theirs)
        if (!still) { HiddenReports.add(prefs, listOf(id)); sharedPins.filter { it.second.report.id == id }.map { it.first }.let { gone -> sharedMarkers = sharedMarkers.filterNot { it.first in gone } }; dropHidden() }
        scope.launch(Dispatchers.IO) {
            if (SharedReportSync.vote(prefs, id, still)) withContext(Dispatchers.Main) { sharedSortVersion = -1 }
        }
    }
    private val sharedVoted = HashSet<String>()

    /** Settings > Shared reports > New random ID. */
    fun resetSharedId() { SharedReportSync.resetId(prefs); toast(L.t("New ID made"), 2000) }

    /**
     * Called with each position: fetches reports for the map on screen and the route ahead now and then (in the background),
     * re-sorts the nearby ones when you've moved or new ones came, and warns about one just ahead. All the heavy work is off the
     * main thread; what runs here every second is a loop over at most a few hundred nearby reports.
     */
    private fun sharedTick(p: Fix) {
        if (!SharedReportSync.available) return
        // (one of yours that couldn't be sent, with no signal say: tried again every half a minute until it's 10 minutes old)
        if (SharedReportSync.retryDue() && !Net.offline) scope.launch(Dispatchers.IO) { SharedReportSync.sendWaiting(prefs) }
        if (!sharedShowOn()) {
            if (sharedMarkers.isNotEmpty() || sharedNear.isNotEmpty()) { sharedMarkers = emptyList(); sharedNear = emptyList(); pushHazards(hzProgress) }
            return
        }
        val now = System.currentTimeMillis()
        // the reports kept from last time, read once in the background (so they're there with no signal, or in offline mode)
        if (!sharedLoadAsked) { sharedLoadAsked = true; scope.launch(Dispatchers.IO) { try { SharedReportSync.load(ctx.filesDir, prefs) } catch (e: Exception) { } } }
        // the map moved somewhere else: reports there are wanted as well
        val view = try { map.visibleBox() } catch (e: Throwable) { null }
        val look = SharedReportLogic.lookingAt(view, p.pos)
        if (!sharedBusy && !Net.offline) {
            val r = route
            // (when the fetch was last tried is kept for the whole app: the phone and Android Auto never both fetch)
            val lastAt = SharedReportSync.triedAt
            val moved = SharedReportSync.triedPos?.let { Geo.dist(it, p.pos) } ?: Double.MAX_VALUE
            val every = SharedReportLogic.refreshEvery(p.speed, r != null)
            // (not for what the map is only flying over on its way)
            val newLook = look != null && !MapLibreEngine.sweeping() && sharedLookAsked.let { it == null || Geo.dist(it, look) > 10_000.0 }
            if (now - lastAt > every || (moved > 6_000.0 && now - lastAt > 45_000L) || (newLook && now - lastAt > 2_000L)) {
                SharedReportSync.triedAt = now; SharedReportSync.triedPos = p.pos; sharedLookAsked = look
                val ahead = if (r != null) SharedReportLogic.routeAhead(r.pts, r.cum, hzProgress) else listOf(p.pos)
                sharedBusy = true
                scope.launch(Dispatchers.IO) {
                    try {
                        SharedReportSync.load(ctx.filesDir, prefs)   // (no-op once read)
                        // (the squares nearest you each time, the rest of the route ahead every third time: the server's free daily
                        // allowance is shared by everyone)
                        val all = SharedReportLogic.boxesFor(view, ahead)
                        SharedReportSync.fetch(prefs, if (sharedRound++ % 3 == 0) all else all.take(2), p.pos)
                    } catch (e: Exception) { } finally { sharedBusy = false }
                }
            }
        }
        // re-sort what to draw and warn about: when new reports came, the rules changed, or every 1.5 km / 2 minutes
        val sp = sharedSortPos
        val lookMoved = look != null && sharedSortLook.let { it == null || Geo.dist(it, look) > 10_000.0 }
        val rulesKey = sharedOffText + "|" + detectedCountry + "|" + SharedReportSync.rules.hashCode()
        if (SharedReportSync.version != sharedSortVersion || rulesKey != sharedSortRules || sp == null || Geo.dist(sp, p.pos) > 1_500.0 || lookMoved || now - sharedSortAt > 120_000L) {
            sharedSortVersion = SharedReportSync.version; sharedSortRules = rulesKey; sharedSortPos = p.pos; sharedSortLook = look; sharedSortAt = now
            val at = p.pos
            val own = reportsActive().map { it.kind to it.pos }
            val off = sharedOffTypes(); val rules = SharedReportSync.rules; val cc = detectedCountry; val cams = cameras
            scope.launch {
                val (pins, near) = withContext(Dispatchers.Default) {
                    val list = SharedReportSync.all.filterNot { HiddenReports.has(prefs, it.id) || SharedReportLogic.knownCamera(it, cams) }
                    val sec = System.currentTimeMillis() / 1000L
                    val ok = { t: String -> SharedReportLogic.allowed(t, off, rules, cc) }
                    // (with a badge: the count when several are grouped, else a tick when confirmed; see MapBinding.setHazards)
                    val m = SharedReportLogic.markersAt(list, at, look, sec, ok, own).map { LL(it.report.lat, it.report.lon) to it }
                    m to SharedReportLogic.near(list, at, sec, ok)
                }
                sharedPins = pins; sharedNear = near
                sharedMarkers = pins.map { (p, m) -> p to reportIcon(SharedReportLogic.kindOf(m.report.type)) + 16 * SharedReportLogic.badge(m.count, m.report.sure) }
                pushHazards(hzProgress)
            }
        }
        // the warning, as for your own reports
        if (!prefs.b(PreferenceKeys.POLICEALERTS, true) || p.speed < 4.0) return
        val sec = now / 1000L
        val r = SharedReportLogic.ahead(sharedNear, p.pos, p.heading) { it.id in sharedAlerted || it.expires <= sec } ?: return
        sharedAlerted.add(r.id)
        if (sharedAlerted.size > 500) sharedAlerted.clear()
        // (the app's own cameras may have come since the reports were last sorted)
        if (SharedReportLogic.knownCamera(r, cameras)) return
        val kind = SharedReportLogic.kindOf(r.type)
        val text = L.t(if (r.sure) "{0} reported ahead" else "{0} reported ahead, not confirmed", L.t(sharedName(r)))
        chime(android.media.ToneGenerator.TONE_PROP_PROMPT)
        val from = sharedFrom(r)
        // (shown 9 s rather than 5, to leave time for the buttons; a report you've already voted on gets none)
        raiseAlert(if (kind == "mobilecam") "camera" else if (kind == "traffic") "jam" else "report", text, 9000, force = true,
            voteId = if (r.id in sharedVoted) "" else r.id, sub = from)
        speak(L.voiced { L.t(if (r.sure) "{0} reported ahead" else "{0} reported ahead, not confirmed", L.t(sharedName(r))) }, true)
    }

    /** Electric car with "Show petrol stations too" off: the Fuel button gives way to Charging (and Toilets fills the gap). */
    val hideFuel: Boolean get() = prefs.s(PreferenceKeys.FUEL_TYPE, "E10") == "EV" && !prefs.b(PreferenceKeys.EV_SHOW_FUEL, false)

    /** What the driver's display shows (Android Auto's instrument cluster): where your arrow is, the way the map faces, the route. */
    fun clusterState(): Triple<LL, Double, List<LL>>? {
        val p = gPos ?: fix?.pos ?: return null
        val r = if (!previewing) route?.pts ?: emptyList() else emptyList()
        return Triple(p, if (northUp) 0.0 else gHead, r)
    }

    // ---- number-plate (ALPR) cameras, such as Flock's: shown on the map only (Settings > Map), no alerts ----
    private var alprAt = 0L
    private var alprPos: LL? = null
    private var alprShown = false

    /** Every few km (or half an hour), the number-plate cameras within 10 km are looked up again, so the ones ahead are always there. */
    private fun checkAlpr(p: Fix) {
        if (!prefs.b(PreferenceKeys.ALPR_CAMS, true)) {
            if (alprShown) { alprShown = false; map.setAlpr(emptyList()) }
            alprPos = null
            return
        }
        val now = System.currentTimeMillis()
        val ap = alprPos
        if (ap != null && Geo.dist(ap, p.pos) < 4000.0 && now - alprAt < 30 * 60_000L) return
        if (now - alprAt < 20_000L || !online()) return
        alprAt = now; alprPos = p.pos
        scope.launch {
            val found = withContext(Dispatchers.IO) { Overpass.alpr(p.pos, 10_000) }
            // a failed lookup keeps the ones shown and tries again in a little while
            if (found == null) { alprPos = null; return@launch }
            if (prefs.b(PreferenceKeys.ALPR_CAMS, true)) { map.setAlpr(found); alprShown = true }
        }
    }

    /** A lorry's limit ahead that it's over (a low bridge, a weight limit...): the red card under the turn card. */
    var lorryWarn by mutableStateOf<LorryWarn?>(null)
    private var lorryLims: List<LorryLimits.Lim> = emptyList()
    private var lorryRoute: Route? = null
    private var lorryUpTo = 0.0
    private var lorryAt = 0L
    @Volatile private var lorryBusy = false
    private var lorryShown = false
    private val lorrySpoken = HashSet<String>()

    /**
     * For a lorry on a route: the height, weight, width and length limits on the next 15 km (looked up again as you get near
     * the end of that, or for a new route), drawn on the map, with a warning card and a spoken warning (at about 1 km and
     * again at 300 m) for one the lorry is over. Nothing at all for a car.
     */
    private fun checkLorry() {
        Vehicle.load(prefs)
        val rt = route
        if (!Vehicle.lorry || rt == null || previewing) {
            if (lorryShown) { lorryShown = false; map.setLimits(emptyList()) }
            lorryWarn = null; lorryLims = emptyList(); lorryRoute = null
            return
        }
        val prog = curProgress
        val now = System.currentTimeMillis()
        if ((rt !== lorryRoute || prog > lorryUpTo - 4000.0) && !lorryBusy && now - lorryAt > 15_000L && online()) {
            lorryBusy = true; lorryAt = now
            val from = maxOf(0.0, prog - 100.0)
            scope.launch {
                try {
                    val found = withContext(Dispatchers.IO) { LorryLimits.along(rt, from, 15_000.0) }
                    if (found != null && route === rt) {
                        lorryLims = found; lorryRoute = rt; lorryUpTo = from + 15_000.0
                        map.setLimits(found.map { Triple(it.pos, LorryLimits.signText(it, imperial), it.over) })
                        lorryShown = true
                    }
                } finally { lorryBusy = false }
            }
        }
        if (lorryRoute !== rt) { lorryWarn = null; return }
        // the nearest one ahead (within 1.5 km) that the lorry is over
        val l = lorryLims.firstOrNull { it.over && it.off - prog > -30.0 && it.off - prog < 1500.0 }
        if (l == null) { lorryWarn = null; return }
        val d = maxOf(0.0, l.off - prog)
        val mine = when (l.kind) {
            "height" -> Vehicle.heightText(Vehicle.heightCm, false)
            "width" -> String.format(java.util.Locale.US, "%.2f m", Vehicle.widthCm / 100.0)
            "length" -> String.format(java.util.Locale.US, "%.1f m", Vehicle.lengthCm / 100.0)
            else -> (Vehicle.weightT10 / 10.0).let { if (it % 1.0 == 0.0) "${it.toInt()} t" else String.format(java.util.Locale.US, "%.1f t", it) }
        }
        val limTxt = LorryLimits.signText(l, false).replace("m", " m").replace("t", " t")
        lorryWarn = LorryWarn(l.kind, LorryLimits.title(l.kind), LorryLimits.signText(l, imperial), d, "$limTxt. Your lorry is $mine")
        val key = "${l.kind}@${Math.round(l.off)}"
        val unit = if (l.kind == "weight") "tonnes" else "metres"
        val said = LorryLimits.signText(l, false).dropLast(1)
        if (d <= 1100.0 && lorrySpoken.add("$key/1")) {
            if (d <= 320.0) lorrySpoken.add("$key/2")
            chime(android.media.ToneGenerator.TONE_PROP_PROMPT)
            speak(L.voiced { L.t("{0} ahead, {1} {2}", L.t(LorryLimits.title(l.kind)), said, L.t(unit)) }, true)
        } else if (d <= 320.0 && lorrySpoken.add("$key/2")) {
            speak(L.voiced { L.t(LorryLimits.title(l.kind)) + ", " + said + " " + L.t(unit) }, true)
        }
        if (lorrySpoken.size > 200) lorrySpoken.clear()
    }

    /**
     * The lorry check on the route choice: the height, weight, width and length limits along the whole route (the first 400 km),
     * looked up 25 km at a time in the background. [Route] with "" while it's checking, then the line to show.
     */
    var lorryCheck by mutableStateOf<Pair<Route, String>?>(null)
    @Volatile private var lorryCheckToken = 0

    fun lorryRouteCheck(r: Route?) {
        Vehicle.load(prefs)
        if (r == null || !Vehicle.lorry) return
        if (lorryCheck?.first === r) return
        val token = ++lorryCheckToken
        lorryCheck = r to ""
        scope.launch {
            val over = ArrayList<LorryLimits.Lim>()
            var failed = false
            val end = min(r.len, 400_000.0)
            withContext(Dispatchers.IO) {
                var o = 0.0
                while (o < end && token == lorryCheckToken) {
                    val got = LorryLimits.along(r, o, 25_000.0)
                    if (got == null) { failed = true; break }
                    over += got.filter { it.over }
                    o += 25_000.0
                }
            }
            if (token != lorryCheckToken) return@launch
            val text = when {
                over.isEmpty() && failed -> "Lorry check couldn't finish (no signal, or the map server is busy)"
                over.isEmpty() -> "Lorry check: no limits under your lorry" + (if (r.len > end) " in the first ${Geo.fmtDist(end, imperial)}" else "")
                else -> {
                    // each kind once, with how many and the lowest ("1 low bridge (3.9 m)")
                    val parts = over.groupBy { it.kind }.map { (k, list) ->
                        val n = list.size
                        val name = when (k) { "height" -> "low bridge"; "weight" -> "weight limit"; "width" -> "width limit"; else -> "length limit" } + (if (n == 1) "" else "s")
                        val lowest = LorryLimits.signText(list.minBy { it.value }, imperial).replace(Regex("([0-9])([mt])$"), "$1 $2")
                        "$n $name ($lowest)"
                    }
                    "Lorry check: " + parts.joinToString(", ") + " on this route"
                }
            }
            lorryCheck = r to text
        }
    }

    fun clearReports() { prefs.put(PreferenceKeys.REPORTS, ""); prefs.put(PreferenceKeys.POLICEREP, ""); pushHazards(hzProgress); toast(L.t("Reports cleared"), 2000) }

    /** Refreshes the map icons when reports change or expire, and warns when one is just ahead. */
    private fun checkPolice(p: Fix) {
        val list = reportsActive()
        var sig = list.size
        for (r in list) sig = sig * 31 + (r.t % 100000).toInt()
        if (sig != policeSig) { policeSig = sig; pushHazards(hzProgress) }
        if (!prefs.b(PreferenceKeys.POLICEALERTS, true) || p.speed < 4.0) return
        for (r in list) {
            val d = Geo.dist(p.pos, r.pos)
            if (d < 40 || d > 600) continue
            val diff = abs(((Geo.bearing(p.pos, r.pos) - p.heading + 540.0) % 360.0) - 180.0)
            if (diff < 50 && policeAlerted.add(r.t)) {
                chime(android.media.ToneGenerator.TONE_PROP_PROMPT)
                raiseAlert(if (r.kind == "mobilecam") "camera" else if (r.kind == "traffic") "jam" else "report", L.t("{0} reported ahead", L.t(reportName(r.kind))))
                speak(L.voiced { L.t("{0} reported ahead", L.t(reportName(r.kind))) }, true)
            }
        }
    }

    /**
     * The What's here card (holding on the map): the place, and what's known about it as it comes in: the road (name, kind, number
     * and class for its badge), the speed limit, what the land is, the area, and how far it is from you.
     */
    class HereCard(
        val place: Place, val loading: Boolean, val road: String = "", val roadKind: String = "", val roadClass: String = "", val ref: String = "",
        val limitMs: Double = 0.0, val limitEstimated: Boolean = false, val land: String = "", val landClass: String = "", val area: String = "", val distM: Double = -1.0,
        /** From OpenStreetMap: opening hours, phone, website, address, plugs (null until found, or none there). */
        val details: PlaceDetails? = null,
        /** The drive there in seconds, or -1 while it's being worked out (or with no way to work it out). */
        val etaSecs: Double = -1.0,
        /** A petrol station's price for your fuel, already formatted ("129.9p"), or "". */
        val fuelPrice: String = "",
    )
    private var hereState by mutableStateOf<HereCard?>(null)
    /** The What's here card; while it's open, a red pin marks the spot on the map. */
    var here: HereCard?
        get() = hereState
        set(v) {
            if (v != null) { signCard = null; reportCard = null }
            val was = hereState; hereState = v; try { map.setTapPin(v?.place?.pos) } catch (e: Exception) { }
            // a different place (or none): the searched place's building goes back to normal
            val fp = focusPlace
            if (fp != null && (v == null || Geo.dist(v.place.pos, fp) > 30.0)) { focusPlace = null; try { map.highlightPlace(null) } catch (e: Exception) { } }
            // the card closed on a route with the map moved away: back to following you shortly
            if (was != null && v == null && !following && route != null) scheduleRecentre(1_500)
        }

    /**
     * The place preview (Dry-Secretary2456: like Google Maps'): what's here, then, as they arrive, the place's details from
     * OpenStreetMap (hours, phone, website, plugs), the drive there and a petrol station's price. Everything is free: the drive
     * comes from the downloaded map when there is one, or one route request otherwise.
     */
    fun showHere(place: Place, kind: String = "") {
        if (pinPick != null) return
        val p = place.pos
        val dist = fix?.pos?.let { Geo.dist(it, p) } ?: -1.0
        here = HereCard(place, true, distM = dist)
        // (a place tapped on the map too: the map moves so it isn't left under the card; not on a route, which keeps following you)
        if (!isCar && route == null) { following = false; focusPlace = p; focusUntil = android.os.SystemClock.uptimeMillis() + 4_000L; requestFocus() }
        scope.launch {
            // (a station, charger or car park with no name on the map goes by its kind: its details are then looked up by where it is)
            val dropped = place.name == "Dropped pin" || place.name == L.t("Dropped pin") ||
                (kind.isNotEmpty() && place.name in listOf(L.t("Fuel"), L.t("Charger"), L.t("Car park")))
            // (where an address from HERE is isn't passed on to other services)
            val own = !HereSearch.from(place)
            val limJob = async(Dispatchers.IO) { try { if (own) Overpass.speedLimit(p) else null } catch (e: Exception) { null } }
            val detJob = async(Dispatchers.IO) { try { if (own && online() && !ContactPlaces.isContact(place)) PlaceInfo.lookup(p, if (dropped) "" else place.name) else null } catch (e: Exception) { null } }
            val etaJob = async(Dispatchers.IO) { try { previewEta(p) } catch (e: Exception) { -1.0 } }
            val lim = limJob.await()
            fun card(det: PlaceDetails?, eta: Double, price: String) = HereCard(
                place, false,
                road = lim?.road.orEmpty(),
                limitMs = lim?.ms ?: 0.0, limitEstimated = lim?.estimated ?: false,
                distM = dist,
                details = det, etaSecs = eta, fuelPrice = price,
            )
            if (here?.place !== place) return@launch
            here = card(null, -1.0, "")
            val det = detJob.await()
            if (here?.place !== place) return@launch
            // ([kind]: tapped on the app's own petrol station icon, so its price is looked for even when its details can't be found)
            val price = if (det?.kind == "fuel" || kind == "fuel") withContext(Dispatchers.IO) { try { fuelPriceAt(p) } catch (e: Exception) { "" } } else ""
            here = card(det, -1.0, price)
            val eta = etaJob.await()
            if (here?.place !== place) return@launch
            here = card(det, eta, price)
        }
    }

    /** The drive to [to] for the preview: from the downloaded map if there is one, else one quick route request; -1 if neither. */
    private fun previewEta(to: LL): Double {
        val from = fix?.pos ?: return -1.0
        if (Geo.dist(from, to) < 150.0) return -1.0
        // (from the small road files only when they're already here: a look at a place downloads nothing)
        if (roadsFor(listOf(from, to))) return if (RoadPieces.need(ctx, listOf(from, to), net = false)?.missing?.isEmpty() == true)
            withUsualTimes(OfflineRouter.pieceRoutes(ctx, from, to, emptyList(), -1.0), to).firstOrNull()?.time ?: -1.0 else -1.0
        if (OfflineRouter.installed(ctx)) return offlineRoutes(from, to, emptyList()).firstOrNull()?.time ?: -1.0
        if (!online() || !hasKey) return -1.0
        return netRoutes(from, to, false, 0L, emptyList(), -1.0, true).firstOrNull()?.time ?: -1.0
    }

    /**
     * A petrol station's price for your fuel at [p], formatted, or "": Fuel Finder in the UK, and outside it the country's own price
     * service where the app has one (the same ones the fuel search uses). Network work: call it off the main thread.
     */
    private fun fuelPriceAt(p: LL): String {
        val fuel = prefs.s(PreferenceKeys.FUEL_TYPE, "E10")
        if (fuel == "EV") return ""
        if (FuelFinder.configured(prefs)) {
            FuelFinder.stations(ctx).filter { Geo.dist(it.pos, p) < 120.0 }.minByOrNull { Geo.dist(it.pos, p) }?.let { st ->
                FuelFinder.priceOf(ctx, st.id, fuel)?.let { pr -> return L.t(FuelFinder.fuelName(fuel)) + " " + fmtFuelPrice(pr.pence, "p") }
            }
        }
        val cc = detectedCountry.uppercase()
        // (one price for the whole of Malaysia, so all its fuels: #926)
        if (cc == "MY") return if (!online()) "" else EuFuel.malaysia()?.let { v -> MyFuel.at(v, p).joinToString(" · ") { it.first + " " + it.second } } ?: ""
        if (cc == "GB" || !EuFuel.supported(cc, prefs) || !EuFuel.hasFuel(cc, fuel) || !online()) return ""
        val st = EuFuel.near(cc, prefs, p, 1, fuel).filter { Geo.dist(it.pos, p) < 150.0 }.minByOrNull { Geo.dist(it.pos, p) } ?: return ""
        return L.t(FuelFinder.fuelName(fuel)) + " " + fmtFuelPrice(st.cents, EuFuel.unit(cc))
    }

    /** Share trip's panel is open. */
    var tripShareOpen by mutableStateOf(false)
    fun startTripShare() = TripShare.start(scope, prefs) { tripShareNow() }
    /** The trip as Share trip sends it; null when there's nothing to share (no trip, choosing a route, a simulation). */
    private fun tripShareNow(): TripShare.State? {
        val r = route ?: return null; val f = fix ?: return null; val e = eta ?: return null
        if (previewing || simMode != 0) return null
        return TripShare.State(f.pos, f.heading, f.speed, e.secs, e.dist, curProgress, r, dest?.pos ?: r.pts.last(), imperial)
    }

    /** "On my way to …, arriving about 10:42 (24 min)" with a map link to the destination, to send from the trip card (#213). */
    fun etaShareText(): String? {
        val e = eta ?: return null
        val d = dest ?: return null
        if (HereSearch.from(d)) return L.t("On my way to {0}, arriving about {1} ({2}).", d.sub.substringBefore(" · ").substringAfterLast(", ").ifBlank { L.t("your destination") }, e.arrive, Geo.fmtDur(e.secs))
        val link = String.format(java.util.Locale.US, "https://www.openstreetmap.org/?mlat=%.6f&mlon=%.6f#map=17/%.6f/%.6f", d.pos.lat, d.pos.lon, d.pos.lat, d.pos.lon)
        return L.t("On my way to {0}, arriving about {1} ({2}).", d.name, e.arrive, Geo.fmtDur(e.secs)) + "\n" + link
    }

    /** A place picked from the search results: its preview first (GPX tracks and saving Home / Work as before). */
    fun openPlace(p: Place) {
        if (p.web.startsWith("gpx:") || pendingSave != null || !prefs.b(PreferenceKeys.WHATS_HERE, true)) { pickPlace(p); return }
        results = emptyList()
        showHere(p)
        // the map goes to the place, in the middle of what the card and the search bar leave clear, with its building lit up,
        // and stays there while the card is open
        if (!isCar) { following = false; focusPlace = p.pos; focusUntil = android.os.SystemClock.uptimeMillis() + 4_000L; requestFocus() }
    }

    // ---- centring a searched place in the clear part of the map ----
    private var focusPlace: LL? = null
    private var focusUntil = 0L
    private var focusToken = 0
    private val hereRect = FloatArray(4)

    /** The place card's outline (as parts of the screen), reported as it's laid out. */
    fun setHereRect(l: Float, t: Float, r: Float, b: Float) {
        val moved = Math.abs(hereRect[0] - l) + Math.abs(hereRect[1] - t) + Math.abs(hereRect[2] - r) + Math.abs(hereRect[3] - b) > 0.03f
        hereRect[0] = l; hereRect[1] = t; hereRect[2] = r; hereRect[3] = b
        if (moved) requestFocus()
    }

    /** (a moment after the last change, so a card or list still settling moves the map once, not several times) */
    private fun requestFocus() {
        if (focusPlace == null || android.os.SystemClock.uptimeMillis() > focusUntil) return
        val t = ++focusToken
        scope.launch { delay(250); if (t == focusToken) focusNow() }
    }

    private fun focusNow() {
        val p = focusPlace ?: return
        if (here == null) return
        // what's left clear of the search bar, the map buttons, the trip card and the place card: each takes its side away
        var l = 0f; var t = 0f; var r = 1f; var b = 1f
        for (q in panels.toList() + listOf(hereRect)) {
            if (q[2] - q[0] <= 0.01f || q[3] - q[1] <= 0.01f) continue
            var nl = l; var nt = t; var nr = r; var nb = b
            if (q[2] - q[0] > 0.6f) { if ((q[1] + q[3]) / 2 < 0.5f) nt = maxOf(t, q[3]) else nb = minOf(b, q[1]) }
            else { if ((q[0] + q[2]) / 2 < 0.5f) nl = maxOf(l, q[2]) else nr = minOf(r, q[0]) }
            // (something covering most of the screen, like a list still closing, is left out rather than leaving no room)
            if (nr - nl < 0.25f || nb - nt < 0.2f) continue
            l = nl; t = nt; r = nr; b = nb
        }
        try {
            // you and the place both, when it's near enough to show the two together (within 25 km); further, the place close in
            val you = fix?.pos
            if (you != null && Geo.dist(you, p) in 60.0..25_000.0)
                map.fitFrac(listOf(you, p), l + 0.08, t + 0.08, 1.0 - r + 0.08, 1.0 - b + 0.08)
            else map.centreIn(p, l.toDouble(), t.toDouble(), (1f - r).toDouble(), (1f - b).toDouble())
            map.highlightPlace(p)
        } catch (e: Exception) { }
    }

    /** Saves the What's here place as a favourite (or takes it off again). */
    /**
     * Where you are now, as a place to save as Home or Work (GitHub #263): just the spot ("Your location"). Null with no GPS fix yet.
     */
    suspend fun placeHereNow(): Place? {
        val p = fix?.pos ?: return null
        return Place(L.t("Your location"), "", p)
    }

    fun hereSave(): Boolean {
        val h = here ?: return false
        if (HereSearch.from(h.place)) return if (keepable(h.place)) places.toggleFavourite(h.place) else false
        val name = h.place.name.takeIf { it != "Dropped pin" && it != L.t("Dropped pin") } ?: h.road.ifBlank { L.t("Saved place") }
        return places.toggleFavourite(Place(name, h.area, h.place.pos, pinPos = h.place.pinPos))
    }

    /** From the What's here card: go there, or add it as a stop when driving a route. */
    /**
     * "Start from here" (GitHub #88): the spot held on the map stands in for your position, for planning a trip from somewhere
     * else or with no GPS. Real GPS fixes are set aside while it's on, until you're actually moving (or ✕ on its pill).
     */
    var startFrom by mutableStateOf<Place?>(null)
        private set

    /** Where you really are, while [startFrom] stands in for it, to go back to. */
    private var realFix: Fix? = null

    /** The start picked from the route choice's From line (desko1973, #637), or null for where you are: the routes are worked out again. */
    fun planFrom(p: Place?) {
        if (p == null && startFrom == null) return
        if (p == null) clearStartFrom() else {
            if (startFrom == null) realFix = fix
            startFrom = p
            onPosition(Fix(p.pos, fix?.heading ?: 0.0, 0.0, 0.0), true)
        }
        if (previewing) dest?.let { holdMode(); startRoute(it, departMin, keepVia = true) }
    }

    /** Another destination picked on the route choice: same start, stops and leaving time, and the routes are worked out again. */
    fun planTo(p: Place) {
        if (!previewing || dest?.let { Geo.dist(it.pos, p.pos) < 1.0 } == true) return
        holdMode()
        stopTrackDrive()
        // (a stop you now end at is no longer a stop on the way)
        via = via.filter { Geo.dist(it.pos, p.pos) > 60.0 }
        startRoute(p, departMin, keepVia = true)
    }

    /** Another of your vehicles picked on the route choice: the routes are worked out again for its size (#876). */
    fun useVehicle(id: String) {
        if (Garage.use(prefs, id)) vehicleChanged()
    }
    fun vehicleChanged() {
        if (previewing) dest?.let { holdMode(); startRoute(it, departMin, keepVia = true) }
    }

    /** "Plan a route" under Saved (#867): the route page for [p], waiting there. Nothing starts by itself. */
    fun planNew(p: Place) { startRoute(p); voiceHold = true; planOnly = true }
    // (not even with Settings › My routes › Start on it)
    private var planOnly = false

    /** The walk or cycle route on the choice goes between the old places: back to Drive, waiting for a tap. */
    private fun holdMode() { if (tripMode != "drive") { resetTripMode(); voiceHold = true } }

    fun hereStartFrom() {
        if (startFrom == null) realFix = fix
        val h = here ?: return
        here = null
        val dropped = h.place.name == L.t("Dropped pin")
        val name = if (dropped) h.road.ifBlank { L.t("This spot") } else (HereSearch.keep(h.place) ?: h.place).name
        startFrom = Place(name, h.area, h.place.pos, pinPos = h.place.pinPos)
        onPosition(Fix(h.place.pos, fix?.heading ?: 0.0, 0.0, 0.0), true)
        try { recenter() } catch (e: Exception) { }
    }

    /** Back to the GPS: its next fix takes over. */
    fun clearStartFrom() {
        if (startFrom == null) return
        startFrom = null
        // (straight away, not at the next fix: a phone indoors can be a while without one)
        realFix?.let { onPosition(it, true) }; realFix = null
    }

    fun hereGo(asStop: Boolean) {
        val h = here ?: return
        here = null
        // (while choosing a route too: a stop held on the map goes on the route being planned)
        if (asStop && route != null && dest != null) addStop(h.place) else startRoute(h.place)
    }

    /** Road closures the route is being kept off this trip (id to the closed road's points). */
    private val closuresAvoided = LinkedHashMap<String, List<LL>>()

    /**
     * Closures that may affect route planning: confirmed full-road closures on the current route, and those the trip has already
     * been routed round. Without the second, a closure stopped counting as soon as the new route went round it, so the next
     * reroute or faster-route check could send you straight back into it, and back and forth.
     */
    private fun closedRoads(): List<List<LL>> {
        val out = ArrayList<List<LL>>()
        val seen = HashSet<String>()
        for ((id, pts) in closuresAvoided) if (pts.isNotEmpty() && seen.add(id)) out += pts
        val r = route
        for ((inc, off, _) in incMatches) if (inc.cat.equals("roadclosed", true) && inc.pts.isNotEmpty() && (r == null || Closures.onRoute(r.pts, r.cum, inc.pts, off)) && seen.add(inc.id)) out += inc.pts
        return out.take(20)
    }

    /** How far [q] is from the route [r] near [atOff] metres along it (the nearest stretch within 600 m either side). */
    private fun distToRoute(r: Route, q: LL, atOff: Double): Double {
        var best = Double.MAX_VALUE
        val k = 111_320.0 * kotlin.math.cos(Math.toRadians(q.lat))
        for (i in 0 until r.pts.size - 1) {
            if (r.cum[i + 1] < atOff - 600 || r.cum[i] > atOff + 600) continue
            val ax = (r.pts[i].lon - q.lon) * k; val ay = (r.pts[i].lat - q.lat) * 110_540.0
            val bx = (r.pts[i + 1].lon - q.lon) * k; val by = (r.pts[i + 1].lat - q.lat) * 110_540.0
            val dx = bx - ax; val dy = by - ay
            val l2 = dx * dx + dy * dy
            val t = if (l2 > 0) (-(ax * dx + ay * dy) / l2).coerceIn(0.0, 1.0) else 0.0
            val cx = ax + dx * t; val cy = ay + dy * t
            best = min(best, kotlin.math.sqrt(cx * cx + cy * cy))
        }
        return best
    }

    /**
     * A closed road on the route ahead: the route is worked out again, keeping off it. Only when the closure really runs along the
     * route (not a closed side road that just meets it at a junction), and once per closure, so a closure with no way round (the
     * only road to where you're going) doesn't keep rerouting.
     */
    private fun avoidClosuresAhead(r: Route, found: List<OnRoute>, progress: Double) {
        var hit: Incident? = null
        for ((inc, off, _) in found) {
            if (!inc.cat.equals("roadclosed", true) || inc.id in closuresAvoided) continue
            if (off < progress + 30 || off > progress + 30_000) continue
            if (!Closures.onRoute(r.pts, r.cum, inc.pts, off)) continue
            closuresAvoided[inc.id] = inc.pts
            if (hit == null) hit = inc
        }
        if (hit == null) return
        raiseAlert("incident", L.t("Road closed ahead. Finding a way round"), 6000)
        speak(L.voiced { L.t("Road closed ahead. Finding a way round.") }, true)
        reroute()
    }

    /** Roadworks and closures round about (from TomTom, with a key), shown on the map whether or not they're on your route. */
    @Volatile private var nearIncidents: List<Incident> = emptyList()
    private var nearIncAt = 0L
    private var nearIncPos: LL? = null

    /** The same from HERE's traffic, which is on the device already: looked through again when there is new traffic or you've gone 2 km. */
    @Volatile private var hereIncidents: List<Incident> = emptyList()
    private var hereIncStamp = -1
    private var hereIncPos: LL? = null
    private fun hereAround(pos: LL) {
        if (!HereTraffic.on(prefs) || !prefs.b(PreferenceKeys.INCIDENTS, true) || !prefs.b(PreferenceKeys.HAZARD_ICONS, true) || simMode != 0) {
            hereIncStamp = -1; if (hereIncidents.isNotEmpty()) { hereIncidents = emptyList(); pushHazards(hzProgress) }
            return
        }
        val stamp = HereTraffic.stamp.intValue
        if (stamp == hereIncStamp && hereIncPos?.let { Geo.dist(it, pos) < 2000.0 } == true) return
        hereIncStamp = stamp; hereIncPos = pos
        // (and where the map was dragged to)
        val spots = listOfNotNull(pos, HereTraffic.lookedAt?.takeIf { Geo.dist(it, pos) > 5000.0 })
        scope.launch {
            hereIncidents = withContext(Dispatchers.Default) { spots.flatMap { at ->
                val dLat = 0.1; val dLon = 0.1 / kotlin.math.cos(Math.toRadians(at.lat)).coerceAtLeast(0.2)
                HereTraffic.events(at.lon - dLon, at.lat - dLat, at.lon + dLon, at.lat + dLat)
                .filter { hazardKind(it) >= 0 }.distinctBy { HereTraffic.whole(it.id) }.let { it + HereTraffic.closedLines(at.lon - dLon, at.lat - dLat, at.lon + dLon, at.lat + dLat) }
                // (closures first, so a town full of roadworks doesn't leave them out)
                .sortedWith(compareBy({ hazardKind(it) != 2 }, { Geo.dist(it.pts.first(), at) })).take(if (at == pos) 80 else 40) }.distinctBy { HereTraffic.whole(it.id) } }
            pushHazards(hzProgress)
        }
    }

    /** Looks them up for about 7 km round you, every 5 minutes, or sooner once you've gone 4 km. */
    private fun areaIncidents(pos: LL) {
        dropHidden()
        try { hereAround(pos) } catch (e: Exception) { }
        val dgt = dgtOn(pos); val hz = eventsOn(pos); val tom = hasKey && !hz
        if ((!tom && !dgt && !hz) || !prefs.b(PreferenceKeys.INCIDENTS, true) || !prefs.b(PreferenceKeys.HAZARD_ICONS, true) || simMode != 0) {
            if (nearIncidents.isNotEmpty()) { nearIncidents = emptyList(); pushHazards(hzProgress) }
            return
        }
        val now = System.currentTimeMillis()
        val moved = nearIncPos?.let { Geo.dist(it, pos) } ?: Double.MAX_VALUE
        if (now - nearIncAt < (if (frugal) 15 else 5) * 60_000L && moved < (if (frugal) 8000.0 else 4000.0)) return
        if (now - nearIncAt < 60_000L) return
        nearIncAt = now; nearIncPos = pos
        val dLat = 0.065; val dLon = 0.065 / kotlin.math.cos(Math.toRadians(pos.lat)).coerceAtLeast(0.2)
        scope.launch {
            val got = withContext(Dispatchers.IO) {
                val tt = if (tom) try { TomTomRest.incidents(apiKey, pos.lon - dLon, pos.lat - dLat, pos.lon + dLon, pos.lat + dLat) } catch (e: Exception) { null } else emptyList()
                // Spain: the DGT's own incidents too, with the V16 beacons of broken-down cars (free, no key needed)
                val dg = if (dgt) try { DgtIncidents.near(pos.lon - dLon, pos.lat - dLat, pos.lon + dLon, pos.lat + dLat) } catch (e: Exception) { emptyList() } else emptyList()
                // our own list of closures, roadworks and queues, nearest first
                val own = if (hz) RoadEvents.near(pos.lon - dLon, pos.lat - dLat, pos.lon + dLon, pos.lat + dLat, route = false).sortedBy { i -> i.pts.minOf { Geo.dist(it, pos) } } else emptyList()
                if (tt == null && dg.isEmpty()) null else (tt ?: emptyList()) to dg + own
            } ?: return@launch
            val tt = got.first.filter { it.cat.lowercase() in setOf("roadclosed", "roadworks", "laneclosed") }
            nearIncidents = (tt + withoutDuplicates(got.second.filter { hazardKind(it) >= 0 }, got.first)).filterNot { HiddenReports.has(prefs, it.id) }.take(80)
            pushHazards(hzProgress)
        }
    }

    /** Pushes the camera, roadworks and closure icons for what is still ahead on the route (only when something changed). */
    private fun pushHazards(progress: Double) {
        hzProgress = progress
        val list = ArrayList<Pair<LL, Int>>()
        if (prefs.b(PreferenceKeys.HAZARD_ICONS, true)) {
            for (r in reportsActive()) list += r.pos to reportIcon(r.kind)
            // other drivers' reports (already grouped and capped, see sharedTick)
            list.addAll(sharedMarkers)
            val shown = HashSet<String>()
            for ((inc, off, _) in incMatches) {
                if (off <= progress - 20) continue
                val k = hazardKind(inc)
                // (one icon for something in several pieces)
                if (k >= 0 && shown.add(HereTraffic.whole(inc.id))) list += inc.pts.first() to k
            }
            // roadworks and closures round about, on the route or not (as Google Maps and Waze show them)
            // (a closure isn't left out for the roadworks at the same spot that it's for, and its sign goes on top)
            val open = nearIncidents.filter { hazardKind(it) == 2 }
            val more = hereIncidents.filter { hazardKind(it) == 2 }.let { withoutDuplicates(it, open) } + withoutDuplicates(hereIncidents.filter { hazardKind(it) != 2 }, nearIncidents)
            for (inc in (nearIncidents + more).sortedBy { hazardKind(it) == 2 }) {
                if (HereTraffic.whole(inc.id) in shown || inc.pts.isEmpty()) continue
                val k = hazardKind(inc)
                if (k >= 0) list += inc.pts.first() to k
            }
        }
        var sig = list.size
        for ((p, k) in list) sig = sig * 31 + (p.lat * 1e5).toInt() * 7 + (p.lon * 1e5).toInt() + k
        if (sig == hazardSig) return
        hazardSig = sig
        map.setHazards(list)
    }

    /** Spain's DGT incidents are used here: in Spain (or, before the country is known, inside its borders). */
    private fun dgtOn(p: LL): Boolean = prefs.b(PreferenceKeys.INCIDENTS, true) &&
        (detectedCountry.equals("ES", true) || (detectedCountry.isBlank() && DgtIncidents.inSpain(p)))

    /** Our own closures, roadworks and queues are used here: with no key, or with traffic from Horizon chosen. */
    private fun eventsOn(p: LL): Boolean = prefs.b(PreferenceKeys.INCIDENTS, true) && (!hasKey || HorizonTraffic.on(prefs)) && RoadEvents.covers(p)

    /** The map icon for an incident: roadworks and closures from anyone; accidents, hazards and broken-down cars from the DGT. */
    private fun hazardKind(inc: Incident): Int = when (inc.cat.lowercase()) {
        "roadclosed" -> 2; "roadworks", "laneclosed", "maybeshut" -> 1
        else -> if (!inc.id.startsWith("dgt-") && !inc.id.startsWith(RoadEvents.ID)) -1 else when (inc.cat) { "breakdown" -> reportIcon("breakdown"); "accident" -> reportIcon("accident"); "danger" -> reportIcon("hazard"); else -> -1 }
    }

    /** The DGT incidents that TomTom (or the route) doesn't already have within 100 m, so nothing is announced twice. */
    private fun withoutDuplicates(dgt: List<Incident>, others: List<Incident>): List<Incident> =
        dgt.filter { d -> others.none { o -> o.pts.isNotEmpty() && Geo.dist(o.pts.first(), d.pts.first()) < 100.0 } }

    private fun checkIncidents(r: Route, progress: Double) {
        try { if (camerasOn()) updateRouteCams(r, progress); pushHazards(progress) } catch (e: Exception) { }
        try { pushJams(progress) } catch (e: Exception) { }
        // TomTom's incident data when there's a key; otherwise any that came with the route
        val fromRoute = !hasKey && r.incidents.isNotEmpty()
        val here = r.pts.getOrNull(r.cum.indexOfFirst { it >= progress }.coerceAtLeast(0)) ?: r.pts.firstOrNull()
        val dgt = here != null && dgtOn(here); val hz = here != null && eventsOn(here); val live = HereTraffic.on(prefs)
        // (HERE's come with its traffic, a moment after the route starts: looked at as soon as they are there)
        if (live && incHereStamp != HereTraffic.stamp.intValue) { incHereStamp = HereTraffic.stamp.intValue; incAt = 0L }
        // (HERE's switched off: what it had goes too)
        if (!live && incMatches.any { it.inc.id.startsWith(HereTraffic.ID) }) { incMatches = incMatches.filter { !it.inc.id.startsWith(HereTraffic.ID) }; holdUps = HoldUps.joined(incMatches); incHereStamp = -1 }
        if ((!hasKey && !fromRoute && !dgt && !hz && !live) || simMode != 0 || !prefs.b(PreferenceKeys.INCIDENTS, true)) { incidentAhead = null; return }
        val now = System.currentTimeMillis()
        if (now - incAt > 180_000) {
            incAt = now
            scope.launch {
                val found = withContext(Dispatchers.IO) {
                    try {
                        var minLat = 90.0; var maxLat = -90.0; var minLon = 180.0; var maxLon = -180.0
                        var any = false
                        for (n in r.pts.indices) {
                            if (r.cum[n] < progress - 200 || r.cum[n] > progress + 40_000) continue
                            val q = r.pts[n]; any = true
                            minLat = min(minLat, q.lat); maxLat = max(maxLat, q.lat); minLon = min(minLon, q.lon); maxLon = max(maxLon, q.lon)
                        }
                        if (!any) emptyList() else {
                            val dg = if (dgt) try { DgtIncidents.near(minLon - 0.01, minLat - 0.01, maxLon + 0.01, maxLat + 0.01) } catch (e: Exception) { emptyList() } else emptyList()
                            val base = when {
                                hz -> RoadEvents.near(minLon - 0.01, minLat - 0.01, maxLon + 0.01, maxLat + 0.01, route = true).let { RoadEvents.beside(it, r.pts, r.cum, progress - 200, progress + 40_000) }
                                fromRoute -> r.incidents
                                hasKey -> try { TomTomRest.incidents(apiKey, minLon - 0.01, minLat - 0.01, maxLon + 0.01, maxLat + 0.01) } catch (e: Exception) { if (dg.isEmpty()) throw e else emptyList() }
                                else -> emptyList()
                            }
                            val known = (base + withoutDuplicates(dg, base)).filterNot { HiddenReports.has(prefs, it.id) }
                            val list = if (live) known + withoutDuplicates(HereTraffic.events(minLon - 0.01, minLat - 0.01, maxLon + 0.01, maxLat + 0.01), known) else known
                            val out = ArrayList<OnRoute>()
                            for (inc in list) {
                                if (inc.id.startsWith(RoadEvents.ID)) {
                                    RoadEvents.match(inc, r.pts, r.cum, progress - 200, progress + 40_000)?.let { (off, it) ->
                                        out += OnRoute(it, off, incidentLabel(it), if (it.pts.size < 2) off else HoldUps.extent(it.pts, r.pts, r.cum, off - 1, r.len)?.second ?: off)
                                    }
                                    continue
                                }
                                // A point incident has no direction metadata: require it to be very close to this route.
                                // A line incident must also follow the route's direction; nearby parallel roads are not enough.
                                // Measured to where it begins (it was to its nearest point, so often its middle or end, #771)
                                HoldUps.extent(inc.pts, r.pts, r.cum, progress - 200, progress + 40_000)?.let { (a, b) -> out += OnRoute(inc, a, incidentLabel(inc), b) }
                            }
                            out
                        }
                    } catch (e: Exception) { null }
                }
                if (found != null) {
                    val joined = HoldUps.joined(found)
                    incMatches = found; holdUps = joined
                    try { applyIncidentSev(r, found) } catch (e: Exception) { }
                    if (route === r && !previewing && simMode == 0) try { avoidClosuresAhead(r, found, curProgress) } catch (e: Exception) { }
                }
            }
        }
        // "Roadworks warnings" off (Settings > Hazards): roadworks stay on the map but give no line, pop-up or voice
        val worksOn = prefs.b("roadworkswarn", true)
        // "Police warnings" off: the traffic service's "Police directing traffic" gives no line, pop-up or voice (desko1973, #569)
        val policeOn = prefs.b(PreferenceKeys.POLICE_WARN, true)
        val list = holdUps.filter { (worksOn || !it.inc.cat.contains("work", true)) && (policeOn || !isPolice(it.inc)) && !it.over(progress) }
        val how = prefs.s(PreferenceKeys.HOLDUP_WARN, "normal"); val speed = fix?.speed ?: 0.0
        val show = HoldUps.shown(list, progress, max(HoldUps.firstAt("normal", imperial), speed * 60.0))
        incidentAhead = show?.let { h -> val left = if (h.inside(progress)) h.end - progress else null; IncidentAhead(h.label, max(0.0, h.start - progress), h.delaySec, left) }
        // twice: in good time, and again just before it (it was once, up to 8 km ahead: Erik, #771). One at a time, the nearest first
        for (h in list) {
            val d = h.start - progress; val done = h.ids.maxOf { incAlerted[it] ?: 0 }
            val inside = h.inside(progress)
            // (already in it with nothing said, having just joined the road: it isn't ahead any more)
            val stage = if (inside) (if (done == 0) 2 else 0) else HoldUps.due(max(0.0, d), speed, how, imperial, HoldUps.closed(h.inc), done)
            if (stage == 0) continue
            for (id in h.ids) incAlerted[id] = if (inside) 2 else HoldUps.said(stage, d, speed)
            val kind = if (h.inc.cat == "jam") "jam" else "incident"
            if (inside) {
                val left = h.end - progress
                if (left < HoldUps.LONG_M) continue
                raiseAlert(kind, L.t("{0} for the next {1}", L.t(h.label), Geo.fmtDist(left, imperial)), 7000)
                speak(L.voiced { L.t("{0} for the next {1}", L.t(h.label), Geo.spoken(left, imperial)) }, true)
            } else {
                val mins = h.delaySec / 60
                val sx = if (mins >= 2 && done == 0) L.t(", about {0} minutes delay", mins) else ""
                val len = h.end - h.start
                raiseAlert(kind, L.t("{0} ahead, {1}", L.t(h.label), Geo.fmtDist(max(0.0, d), imperial)) + (if (sx.isEmpty() && h.long && done == 0) L.t(", {0} long", Geo.fmtDist(len, imperial)) else sx), 7000)
                speak(L.voiced {
                    val spokenDelay = if (mins >= 2 && done == 0) L.t(", about {0} minutes delay", mins) else ""
                    L.t("{0} ahead in {1}{2}", L.t(h.label), Geo.spoken(max(0.0, d), imperial), (if (h.long && done == 0) L.t(", {0} long", Geo.spoken(len, imperial)) else "") + spokenDelay)
                }, true)
            }
            break
        }
    }

    private var sevBase: IntArray? = null
    private var sevBaseRoute: Route? = null
    // the route service's own traffic colours, before TomTom's view and the incidents are painted on: each refresh starts from
    // these, so a jam that clears goes back to normal (they used to be built on the painted line, so red never faded)
    private var ownSev: IntArray? = null
    private var ownSevRoute: Route? = null
    private fun ownOf(r: Route): IntArray {
        ownSev?.let { if (ownSevRoute === r && it.size == r.sev.size) return it }
        val o = sevBase?.takeIf { sevBaseRoute === r && it.size == r.sev.size }?.copyOf() ?: r.sev.copyOf()
        ownSev = o; ownSevRoute = r
        return o
    }

    /** Colours the stretch of road around each live incident amber (slow) or red (heavy), on top of the route's own traffic data. */
    private fun applyIncidentSev(r: Route, found: List<OnRoute>) {
        if (sevBaseRoute !== r) { sevBase = r.sev.copyOf(); sevBaseRoute = r }
        val base = sevBase ?: return
        if (base.size != r.sev.size) return
        System.arraycopy(base, 0, r.sev, 0, base.size)
        val hz = HorizonTraffic.on(prefs) || HereTraffic.on(prefs)
        val extra = ArrayList<DelaySeg>()
        val shut = ArrayList<Pair<Double, Double>>()
        val freeMs = if (r.freeFlow > 1) r.len / r.freeFlow else 13.0
        for ((inc, startOff, _) in found) {
            val jam = inc.cat.equals("jam", true)
            // a jam is always at least amber (it used to need a delay, which often isn't given, so a jam that was announced
            // wasn't coloured); red for a major hold-up or a closure
            val level = when {
                inc.cat.contains("close", true) && !inc.cat.equals("laneClosed", true) -> 2
                inc.delaySec >= 300 || inc.mag >= 3 -> 2
                jam || inc.delaySec >= 90 || inc.mag == 2 -> 1
                else -> 0
            }
            if (level == 0) continue
            val closed = inc.cat.contains("close", true) && !inc.cat.equals("laneClosed", true)
            var endOff = startOff + 250.0
            if (inc.pts.size > 1) {
                val last = inc.pts.last()
                var bd = 70.0
                for (n in r.pts.indices) {
                    if (r.cum[n] < startOff - 50) continue
                    val d = Geo.dist(r.pts[n], last)
                    if (d < bd) { bd = d; endOff = r.cum[n] }
                }
            }
            if (endOff < startOff) endOff = startOff + 250.0
            // (only where the closure really runs along the route, not a closed side road or exit that just meets it)
            if (closed && Closures.onRoute(r.pts, r.cum, inc.pts, startOff)) shut += startOff to min(endOff, r.len)
            // (with our own traffic colours, TomTom's jams are left out of them, or the test would show theirs)
            if (closed || !hz || inc.id.startsWith(RoadEvents.ID)) for (i in r.sev.indices) if (r.cum[i] >= startOff - 20 && r.cum[i] <= endOff + 20) r.sev[i] = max(r.sev[i], level)
            // its hold-up in the time left, unless the route's own traffic already has it: the delay given, or for a jam with none
            // given, the stretch at a crawl (about 25, 15 or 7 km/h by how bad it is)
            if (inc.cat.equals("roadClosed", true)) continue
            val len = endOff - startOff
            val est = if (inc.delaySec > 0) inc.delaySec.toDouble() else if (jam && !inc.id.startsWith(RoadEvents.ID)) {
                val crawl = when (inc.mag) { 3 -> 7.0; 2 -> 15.0; else -> 25.0 } / 3.6
                max(0.0, len / crawl - len / freeMs)
            } else 0.0
            if (est < 30) continue
            val own = r.delays.sumOf { d -> val o = min(d.end, endOff) - max(d.off, startOff); if (o > 0) d.secs * o / max(1.0, d.end - d.off) else 0.0 }
            if (own < est * 0.6) extra += DelaySeg(startOff, endOff, est - own)
        }
        incDelays = extra; incDelaysRoute = r
        r.closedInc = shut; showClosed(r)
        lastDraw = 0L; sevTick++
    }

    /** Hold-ups from live incidents that the route's own traffic doesn't have, added to the time left. */
    private var incDelays: List<DelaySeg> = emptyList()
    private var incDelaysRoute: Route? = null

    private fun p0Speed(): Double = fix?.speed ?: 0.0

    /**
     * The "Other routes" button: asks for other ways to go now, shows them on the map in grey with how they compare (tap one to
     * switch), and zooms out to show them. Says so when there aren't any.
     */
    fun findAlternatives() {
        val r = route ?: return
        if (previewing) return
        // the routes box opens at once (with "Looking for other routes" until they come)
        altListOpen = true
        altSearching = true
        // (already looking, every couple of minutes: that answer fills the box)
        if (altBusy) return
        checkFaster(r, Double.MAX_VALUE, force = true)
    }
    @Volatile private var altBusy = false
    /** Closes the routes box, keeping your route, and goes back to following you. */
    fun closeAlternatives() {
        altListOpen = false
        pickAlt(null)
        recenter(byUser = true)
    }

    /**
     * The other route tapped once (fahadfadi): shown in yellow on the map and marked in the routes box; tapping it again switches
     * to it. Null when none is picked. Forgotten when the routes are looked up afresh and it's no longer one of them.
     */
    var altPicked by mutableStateOf<LiveAlt?>(null)
        private set

    private fun pickAlt(a: LiveAlt?) {
        altPicked = a
        map.setPickedAlt(if (a == null) -1 else liveAlts.indexOf(a))
    }

    /** Keeps the picked route's mark right after the other routes change (its number can change; it's let go if it's gone). */
    private fun syncPicked() {
        val a = altPicked ?: return
        val l = liveAlts
        // (looked up afresh, it's a new copy of the same way: matched by where it turns off yours)
        var i = l.indexOfFirst { it === a }
        if (i < 0) i = l.indexOfFirst { Geo.dist(it.bubble, a.bubble) < 60.0 && it.diffMin == a.diffMin }
        altPicked = l.getOrNull(i)
        map.setPickedAlt(i)
    }

    /**
     * A tap on another route, in the routes box or on the map: the first tap shows it (yellow on the map), a second tap on the
     * same one switches to it. (The car screen's own list of routes still switches with one tap: it has no map beside it.)
     */
    fun tapAlt(i: Int) {
        val a = liveAlts.getOrNull(i) ?: return
        if (altPicked === a) { switchToAlt(i); return }
        pickAlt(a)
        // (on the map with the routes box closed there's no line saying so: a short note instead)
        if (!altListOpen) toast(L.t("Tap again to switch"), 2500)
    }

    /** The routes box beside the Other routes button: open, and still looking. */
    var altListOpen by mutableStateOf(false)
    var altSearching by mutableStateOf(false)

    /**
     * Every couple of minutes while driving, asks for fresh routes: the other ways stay on the map in grey with how they compare
     * (Live alternatives), or a much faster one is offered. It used to skip the last 10 minutes of a trip, any time you were in slow
     * traffic (under about 7 mph, when other routes matter most) and the first 3 minutes after a reroute, so they often didn't show.
     */
    private fun checkFaster(cur: Route, remainingSecs: Double, force: Boolean = false) {
        // (no route service, so routes are planned on the device)
        if (!hasOnline) { checkFasterHere(cur, remainingSecs, force); return }
        val now = System.currentTimeMillis()
        val f = fix ?: return
        val d = dest ?: return
        val live = force || prefs.b(PreferenceKeys.LIVE_ALTERNATIVES, true)
        if (!force) {
            if (previewing || simMode != 0 || faster != null || !prefs.b(PreferenceKeys.FASTER_ROUTE, true) || shadow() || altBusy) return
            if (remainingSecs < (if (live) 300 else 900) || now - lastFasterCheck < (if (frugal) 480_000L else if (live) 120_000L else 240_000L)) return
        }
        // (driving a GPX track: a "faster" way would leave the track, so none is offered)
        if (trackVia.isNotEmpty()) return
        lastFasterCheck = now
        altBusy = true
        val ahead = cur.pts.drop(lastIdx.coerceIn(0, max(0, cur.pts.size - 2))).filterIndexed { i, _ -> i % 3 == 0 }
        val viaPts = via.map { it.pos }
        scope.launch {
            try {
                syncRoutePrefs(f.pos, d.pos)
                // (both route services when there are keys for both, so there are more ways to choose from)
                val rs = withContext(Dispatchers.IO) { netRoutes(f.pos, d.pos, true, 0L, viaPts, -1.0, false, eco = if (ecoTrip == true) TomTomRest.Eco.ALSO else ecoAlso()) }
                if (route !== cur) return@launch
                if (rs.size < 2) return@launch
                // (you're on a road these routes don't know: they begin somewhere else, so there's nothing to switch to)
                if (NavigationPolicy.startsElsewhere(startGap(f.pos, rs), f.speed)) return@launch
                // how much of each candidate runs along the road we are already following (off the main thread: two long routes are a lot of
                // points to compare, #735)
                val share = withContext(Dispatchers.Default) { val road = RoadGrid(ahead); rs.map { road.shareOf(it.pts) } }
                if (route !== cur) return@launch
                val sameAt = rs.indices.maxByOrNull { share[it] } ?: return@launch
                val same = rs[sameAt]
                // (Prefer main roads: a quicker way through small roads isn't offered, or it would undo the choice, #402)
                val mainOnly = prefs.b(PreferenceKeys.PREFER_MAIN_ROADS, false)
                fun allowed(r: Route) = !mainOnly || !MainRoadPolicy.clearlyMoreMinor(r.minorM, same.minorM)
                val differ = rs.filterIndexed { i, r -> i != sameAt && share[i] < 0.8 && allowed(r) }
                try { refreshTraffic(cur, same) } catch (e: Exception) { }
                // (electric: an eco route that saves no battery isn't offered here either)
                val judge = isEv && differ.any { it.eco }
                val all = if (judge) evCompare(rs) else emptyMap()
                val fit = if (judge) EcoPolicy.worth(rs, all, evBatteryKwh()) else rs
                val offers = differ.filter { it in fit }
                if (route !== cur) return@launch
                if (live) {
                    // live comparison: every other way stays on the map in grey with how it compares, to tap any time
                    val others = EcoPolicy.two(offers)
                    val kwh = if (!evOnCards || others.isEmpty()) emptyMap() else if (judge) all else evCompare(others + same)
                    val list = withContext(Dispatchers.Default) { altsFor(cur, same, others, curProgress, kwh = kwh) }
                    if (route !== cur) return@launch
                    showOthers(list, force) { true }
                    return@launch
                }
                val best = offers.minByOrNull { it.time } ?: return@launch
                val saved = ((same.time - best.time) / 60.0).toInt()
                if (saved >= 3 && best.time < same.time * 0.95) {
                    val kwh = if (!evOnCards) emptyMap() else if (judge) all else evCompare(listOf(best, same))
                    if (route !== cur) return@launch
                    faster = FasterRoute(best, saved, evDiff(kwh, best, same))
                    speak(L.voiced { L.t("A faster route is available, saving {0} minutes", saved) }, true)
                    val shown = faster
                    delay(25_000)
                    if (faster === shown) { faster = null; lastFasterCheck = System.currentTimeMillis() + 300_000L }
                }
            } catch (e: Exception) { if (force) toast(L.t("Couldn't look for other routes"), 3000) }
            finally { altBusy = false; altSearching = false }
        }
    }

    /** Puts other ways on the map with how they compare, and says so when one is at least three minutes quicker and [worth] it. */
    private fun showOthers(list: List<LiveAlt>, force: Boolean, worth: (LiveAlt) -> Boolean) {
        liveAlts = list
        showLiveAlts(list)
        if (force && list.isNotEmpty()) showAlternatives(list.map { it.line() })
        val best = list.minByOrNull { it.diffMin }
        if (best != null && best.diffMin <= -3 && worth(best) && liveSaid.add(best.diffMin / 2)) {
            if (isCar) {
                // the car screen has no grey routes to tap: the same Switch / Keep offer as without live alternatives, so the voice isn't alone (#525)
                val offer = FasterRoute(best.route, -best.diffMin, best.batDiff)
                faster = offer
                speak(L.voiced { L.t("A faster route is available, saving {0} minutes", -best.diffMin) }, true)
                scope.launch { delay(25_000); if (faster === offer) { faster = null; lastFasterCheck = System.currentTimeMillis() + 300_000L } }
            } else speak(L.voiced { L.t("A faster route is available, saving {0} minutes. Tap it on the map to switch.", -best.diffMin) }, true)
        }
    }

    /** The queue has gone: a way on the map that says it's quicker isn't any more. */
    private fun dropFaster() { if (liveAlts.any { it.diffMin < 0 }) clearLiveAlts() }

    /** The traffic a way round was last looked for with. */
    private var fasterStamp = -1
    /**
     * The same with routes planned on the device and HERE's traffic. By itself only when there is new traffic with a real hold-up on the way ahead: with
     * none, the route is the quickest already. Without live traffic, only for the Other routes button.
     */
    private fun checkFasterHere(cur: Route, remainingSecs: Double, force: Boolean) {
        val f = fix; val d = dest; val now = System.currentTimeMillis()
        val here = HereTraffic.on(prefs); val live = force || prefs.b(PreferenceKeys.LIVE_ALTERNATIVES, true)
        if (f == null || d == null || trackVia.isNotEmpty() || cur.len <= 0) { if (force) altSearching = false; return }
        if (!force) {
            if (!here || previewing || simMode != 0 || faster != null || !prefs.b(PreferenceKeys.FASTER_ROUTE, true) || shadow() || altBusy || busy || via.isNotEmpty() || offCount > 0) return
            if (remainingSecs < (if (live) 300 else 900) || now - lastFasterCheck < 120_000L) return
            val stamp = HereTraffic.stamp.intValue
            if (stamp == fasterStamp || liveStamp != stamp || ownTrafficRoute !== cur) return
            fasterStamp = stamp
            if ((cur.live?.late(curProgress, jam = true) ?: 0.0) < FasterWay.LOOK_FROM) { dropFaster(); return }
        }
        lastFasterCheck = now
        altBusy = true
        val ahead = cur.pts.drop(lastIdx.coerceIn(0, max(0, cur.pts.size - 2))).filterIndexed { i, _ -> i % 3 == 0 }
        val at = curProgress; val viaPts = via.map { it.pos }; val hd = if (f.speed > 2.0) f.heading else -1.0
        scope.launch {
            try {
                syncRoutePrefs(f.pos, d.pos)
                val to = cur.pts.last()
                val rings = if (here && viaPts.isEmpty()) FasterWay.spots(cur.live?.counted(at) ?: emptyArray(), at + 700.0, cur.len - 700.0).map { p -> FasterWay.box(pointAt(cur, p).first) } else emptyList()
                val rs = withContext(Dispatchers.IO) { deviceWays(f.pos, to, viaPts, hd, rings) { route === cur } }
                if (route !== cur || rs.isEmpty()) return@launch
                // (you're on a road these routes don't know: there's nothing to switch to)
                if (NavigationPolicy.startsElsewhere(startGap(f.pos, rs), f.speed)) return@launch
                val mainOnly = prefs.b(PreferenceKeys.PREFER_MAIN_ROADS, false)
                val differ = withContext(Dispatchers.Default) {
                    val road = RoadGrid(ahead); val out = ArrayList<Route>()
                    for (r in rs) {
                        if (road.shareOf(r.pts) >= 0.8 || mainOnly && MainRoadPolicy.clearlyMoreMinor(r.minorM, cur.minorM)) continue
                        if (out.none { o -> RoadGrid(o.pts).shareOf(r.pts) >= 0.9 }) out += r
                    }
                    out
                }
                if (differ.isEmpty()) { if (force) showOthers(emptyList(), true) { false } else dropFaster(); return@launch }
                if (here) { HereTraffic.more(prefs, differ); if (route !== cur) return@launch; if (!force) fasterStamp = HereTraffic.stamp.intValue }
                val t = System.currentTimeMillis(); val doubt = if (here) 0.1 else 0.0
                val pos = curProgress; val moved = max(0.0, pos - at)
                val (mine, times) = withContext(Dispatchers.Default) {
                    if (here) for (r in differ) r.live = HereTraffic.put(r).live
                    // (you've driven on while it was looking: as far along the other ways too)
                    FasterWay.left(cur, pos, t, 0.0) to differ.associateWith { FasterWay.left(it, min(moved, it.len), t, doubt) }
                }
                if (route !== cur) return@launch
                fun saved(r: Route) = mine - (times[r] ?: mine)
                val good = differ.sortedByDescending { saved(it) }
                if (live) {
                    val list = withContext(Dispatchers.Default) { altsFor(cur, cur, good.take(2), pos, trafficComparable = { r -> here && HereTraffic.fresh && cur.live?.let { it.share >= 0.9 } == true && r.live?.let { it.share >= 0.9 } == true }) { r -> -saved(r) to (r.live?.late(0.0, jam = true) ?: 0.0) - (cur.live?.late(pos, jam = true) ?: 0.0) } }
                    if (route !== cur) return@launch
                    showOthers(list, force) { FasterWay.worth(saved(it.route), mine) }
                    return@launch
                }
                val best = good.first()
                if (FasterWay.worth(saved(best), mine)) {
                    val offer = FasterRoute(best, (saved(best) / 60.0).toInt()); faster = offer
                    speak(L.voiced { L.t("A faster route is available, saving {0} minutes", offer.savedMin) }, true)
                    delay(25_000)
                    if (faster === offer) { faster = null; lastFasterCheck = System.currentTimeMillis() + 300_000L }
                }
            } catch (e: kotlinx.coroutines.CancellationException) { throw e } catch (e: Exception) { if (force) toast(L.t("Couldn't look for other routes"), 3000) }
            finally { altBusy = false; altSearching = false }
        }
    }

    /**
     * Ways to [to] planned on the device: the best, up to two others, and one that keeps out of [rings]. From the small road files where they're used,
     * fetching what is missing only when it's little. Not for the main thread.
     */
    private fun deviceWays(from: LL, to: LL, via: List<LL>, hd: Double, rings: List<List<LL>>, alive: () -> Boolean): List<Route> {
        val stops = listOf(from) + via + to
        val pieces = roadsFor(stops)
        if (pieces) {
            val need = try { RoadPieces.need(ctx, stops) } catch (e: Exception) { null }
            if (need != null && need.missing.isNotEmpty() && online() && (need.bytes <= 4_000_000L || RoadPieces.unmetered(ctx))) try { RoadPieces.fetch(ctx, need, alive) } catch (e: Exception) { }
        }
        if (!alive()) return emptyList()
        val rs = if (pieces) OfflineRouter.pieceRoutes(ctx, from, to, via, hd, true) else OfflineRouter.routes(ctx, from, to, via, hd, true)
        val round = if (rings.isEmpty() || !alive()) null else OfflineRouter.round(ctx, from, to, hd, rings, pieces)
        return withUsualTimes(rs + listOfNotNull(round), to)
    }

    // ---- the route choice: what each way takes now, with HERE's traffic
    /** Goes up when the choices' live times change. */
    var choiceTick by mutableIntStateOf(0)
        private set
    private var choiceStamp = -1
    private var choiceFor: List<Route>? = null
    private var choiceBusy = false
    private fun choiceTraffic() {
        if (!previewing || choiceBusy || hasOnline) return
        val rs = routes; if (rs.isEmpty()) return
        // (setting off later: today's traffic says nothing about then)
        if (!HereTraffic.on(prefs) || departAtMs > System.currentTimeMillis()) {
            if (rs.any { it.nowTime > 0 }) { for (r in rs) { r.nowTime = 0.0; r.sev.fill(0) }; choiceTick++; drawRoutes() }
            choiceStamp = -1; return
        }
        if (!HereTraffic.fresh || (choiceStamp == HereTraffic.stamp.intValue && choiceFor === rs)) return
        choiceBusy = true
        scope.launch {
            try {
                if (choiceFor !== rs && rs.size > 1 && !HereTraffic.more(prefs, rs)) return@launch
                val stamp = HereTraffic.stamp.intValue
                val looks = withContext(Dispatchers.Default) { rs.map { r -> if (r.sev.isNotEmpty()) HereTraffic.put(r) else null } }
                // (its colours go on the line as well as in the times)
                for ((r, x) in rs.zip(looks)) if (x != null) { r.live = x.live; if (previewing || r !== route) x.levels.copyInto(r.sev) }
                if (previewing && routes === rs) drawRoutes()
                for (r in rs) { val l = r.live; if (l != null && l.share >= 0.25) { r.nowDelay = l.late(0.0, jam = true); r.nowTime = remainFrom(r, 0.0) } else r.nowTime = 0.0 }
                choiceStamp = stamp; choiceFor = rs; choiceTick++
            } catch (e: kotlinx.coroutines.CancellationException) { throw e } catch (e: Exception) { choiceStamp = HereTraffic.stamp.intValue; choiceFor = rs } finally { choiceBusy = false }
        }
    }

    /** Zooms out to your route and the other ways, for the Other routes button (back to following you after a while). */
    private fun showAlternatives(lines: List<List<LL>>) {
        val r = route ?: return
        val pts = ArrayList<LL>()
        fix?.pos?.let { pts += it }
        pts += r.pts.drop(lastIdx.coerceIn(0, max(0, r.pts.size - 2))).filterIndexed { n, _ -> n % 8 == 0 }
        for (l in lines) pts += l.filterIndexed { n, _ -> n % 8 == 0 }
        pts += r.pts.last()
        following = false
        altFitting = true
        // a phone held upright: the routes panel is along the bottom (this part of the screen), with the one-line turn card above
        val cover = altSheetCover
        val side = altSideCover
        when {
            cover > 0.0 -> map.fitFrac(pts, 0.07, 0.14, 0.07, (cover + 0.04).coerceAtMost(0.7))
            // a phone held sideways: the panel down one side, the one-line turn card at the top of the other
            side != null -> map.fitFrac(pts, (side.first + 0.04).coerceAtMost(0.75), 0.2, (side.second + 0.04).coerceAtMost(0.75), 0.08)
            else -> fitMap(pts)
        }
        scheduleRecentre(15_000)
    }

    /** How much of the screen's height the routes panel takes along the bottom (a phone held upright; 0 otherwise). */
    @Volatile var altSheetCover = 0.0
    /** A phone held sideways: how much of the screen's width the routes panel takes from the left and from the right (null otherwise). */
    @Volatile var altSideCover: Pair<Double, Double>? = null
    // the map is showing the routes zoomed out (not moved by hand since): so it can be fitted again when the panel changes height
    private var altFitting = false

    /** Fits the routes into the map again (the panel along the bottom has changed height), unless the map has been moved since. */
    fun refitAlternatives() {
        if (!altListOpen || following || !altFitting || route == null) return
        val l = liveAlts
        if (l.isEmpty()) return
        try { showAlternatives(l.map { it.line() }) } catch (e: Exception) { }
    }

    private var curProgress = 0.0
    private var lastTrafficAt = 0L
    private var trafficBusy = false

    /** Every few minutes asks TomTom for the same trip again, so the amber/red road and the time left follow the traffic as it changes. */
    // Settings > Traffic from > Horizon: the route is coloured again whenever our own traffic is newer; back on TomTom, its colours are
    // asked for straight away
    private var ownTrafficOn = false
    private var ownTrafficStamp = -1
    private var ownTrafficHere = false
    private var ownTrafficRoute: Route? = null
    /** The traffic the route's own [Route.live] was worked out with. */
    private var liveStamp = -1
    private fun ownTraffic(cur: Route) {
        val here = HereTraffic.on(prefs); val on = here || HorizonTraffic.on(prefs)
        if (on != ownTrafficOn) { ownTrafficOn = on; ownTrafficStamp = -1; if (!on) { lastTrafficAt = 1L; if (cur.unknown != null) { cur.unknown = null; lastDraw = 0L } } }
        val stamp = if (here) HereTraffic.stamp.intValue else HorizonTraffic.stamp.intValue
        // (HERE's switched off or no longer allowed: its colours go from the route line too)
        if (!on && ownTrafficHere) {
            ownTrafficHere = false; cur.live = null; cur.sev.fill(0); ownSev = null; sevBase = null
            try { applyIncidentSev(cur, incMatches) } catch (e: Exception) { }
            lastDraw = 0L; sevTick++
        }
        // (HERE's colours are put on a route here only, so a new route, or a changed one, needs them again)
        if (!on || (stamp == ownTrafficStamp && (!here || ownTrafficRoute === cur)) || cur.sev.isEmpty()) return
        ownTrafficHere = here; ownTrafficRoute = cur
        ownTrafficStamp = stamp
        scope.launch {
            // (HERE's: where it says nothing the line just stays blue)
            val u = if (here) null else BooleanArray(cur.sev.size)
            var live: RouteLive? = null
            val now = withContext(Dispatchers.Default) { try { if (here) { val k = cur.clock; val even = cur.freeFlow / max(1.0, cur.len)
                HereTraffic.look(cur.pts, cur.cum, cur.sev.size) { p -> if (k != null) k.at(p) / k.scale else p * even }.also { live = it.live }.levels } else HorizonTraffic.levels(cur.pts, cur.sev.size, u) } catch (e: Exception) { if (here) HereTraffic.failed(e); null } } ?: return@launch
            if (route !== cur) { ownTrafficStamp = -1; return@launch }
            cur.live = live; if (here) liveStamp = stamp
            ownSev = now.copyOf(); ownSevRoute = cur
            sevBase = now.copyOf(); sevBaseRoute = cur
            now.copyInto(cur.sev); cur.unknown = u
            try { applyIncidentSev(cur, incMatches) } catch (e: Exception) { }
            lastDraw = 0L; sevTick++
        }
    }

    private fun checkTraffic(cur: Route) {
        val now = System.currentTimeMillis()
        val f = fix ?: return
        val d = dest ?: return
        if (previewing || simMode != 0 || trafficBusy || !hasOnline || shadow()) return
        if (lastTrafficAt == 0L) { lastTrafficAt = now - 120_000L }   // first refresh about a minute after setting off
        // every 3 minutes, every 2 when you're crawling along (in a queue the time left goes stale fastest)
        if (now - lastTrafficAt < (if (frugal) (if (f.speed < 4.0) 240_000L else 360_000L) else if (f.speed < 4.0) 120_000L else 180_000L)) return
        lastTrafficAt = now
        trafficBusy = true
        val viaPts = routeVia()
        val at = curProgress
        scope.launch {
            try {
                syncRoutePrefs(f.pos, d.pos)
                val rs = try { withContext(Dispatchers.IO) { netRoutes(f.pos, d.pos, false, 0L, viaPts, -1.0, true, eco = ecoOnly(EcoPolicy.isEco(cur))) } }
                    catch (e: kotlinx.coroutines.CancellationException) { throw e } catch (e: Exception) { emptyList() }
                if (route !== cur) return@launch
                val fresh = rs.firstOrNull() ?: return@launch
                // (a route from the device's own roads has its own points: matched by closeness, away from the main thread)
                val near = if (cur.noLive && !fresh.noLive) withContext(Dispatchers.Default) { SameRoad.levels(fresh.pts, fresh.sev, cur.pts, cur.sev.size) } else null
                if (route !== cur) return@launch
                refreshTraffic(cur, fresh, at, near)
            } catch (e: Exception) { }
            finally { trafficBusy = false }
        }
    }

    /** Copies the latest traffic colouring from a fresh request for the same road onto the route being driven, so amber and red stay current. */
    private fun refreshTraffic(cur: Route, fresh: Route, at: Double = curProgress, near: IntArray? = null) {
        if (fresh.sev.isEmpty() || cur.sev.isEmpty()) return
        fun key(p: LL) = Math.round(p.lat * 1e4) * 1000003L + Math.round(p.lon * 1e4)
        val m = HashMap<Long, Int>(fresh.sev.size * 2)
        for (i in fresh.sev.indices) m[key(fresh.pts[i])] = fresh.sev[i]
        fun level(i: Int): Int? = m[key(cur.pts[i])] ?: near?.getOrNull(i)?.takeIf { it >= 0 }
        val own = ownOf(cur)
        val base = IntArray(cur.sev.size)
        for (i in cur.sev.indices) base[i] = level(i) ?: own[i]
        // only trust it when it is the same road: a good share of the points still ahead must line up with the fresh route
        val firstAhead = max(0, idxAt(cur, at))
        var ahead = 0; var match = 0
        for (i in firstAhead until cur.sev.size) { ahead++; if (level(i) != null) match++ }
        if (ahead > 0 && match < ahead * 0.6) return
        // fresh offsets count from where you were when it was asked, so shift them onto the full route
        if (fresh.len > 0) {
            cur.freeFlow = max(0.0, fresh.time - fresh.delay) / fresh.len * cur.len
            if (!fresh.noLive) cur.noLive = false
            cur.delays = fresh.delays.map { DelaySeg(it.off + at, it.end + at, it.secs) }
            cur.closed = fresh.closed.map { (a, b) -> a + at to b + at }
        }
        ownSev = base.copyOf(); ownSevRoute = cur
        sevBase = base.copyOf(); sevBaseRoute = cur
        System.arraycopy(base, 0, cur.sev, 0, base.size)
        try { applyIncidentSev(cur, incMatches) } catch (e: Exception) { }
        lastDraw = 0L; sevTick++
    }

    fun acceptFaster() {
        val fr = faster ?: return
        // (offered from the live alternatives: switched the same way as a tap on one of them, so they're cleared too)
        val i = liveAlts.indexOfFirst { it.route === fr.route }
        if (i >= 0) { faster = null; switchToAlt(i); return }
        routeFracBase = routeFrac.coerceIn(0f, 1f)
        ecoTrip = EcoPolicy.trip(fr.route, listOfNotNull(route, fr.route), ecoTrip)
        routes = listOf(fr.route); active = 0
        RouteSync.switched(ecoTrip)
        said.clear(); offCount = 0; lastIdx = 0; trustProg = -1.0
        faster = null
        // (the grey alternatives were worked out from the old route: an offer from them that a refresh has since replaced lands
        // here, and they'd stay drawn until the next refresh, so they go now)
        if (liveAlts.isNotEmpty()) clearLiveAlts()
        drawRoutes()
        toast(L.t("Switched to the faster route"), 2500)
    }

    fun dismissFaster() { faster = null; lastFasterCheck = System.currentTimeMillis() + 300_000L }

    private val liveSaid = HashSet<Int>()
    private var lastBeat = 0L

    /** "Not now" on the offer to carry on: it's forgotten. */
    fun forgetResume() { resume = null; prefs.put(PreferenceKeys.RESUME, "{}") }

    /** A trip ended by itself while you were stopped part way (see onPosition): kept as paused, to offer for 3 hours (#pc4096). */
    private fun keepPaused(saved: String) {
        try {
            val o = org.json.JSONObject(saved)
            if (!o.has("la")) return
            prefs.put(PreferenceKeys.RESUME, o.put("pause", true).put("b", System.currentTimeMillis()).toString())
        } catch (e: Exception) { }
    }

    /** While navigating, notes every 20 s that a route is running (with its stops), so a restart can carry straight on. */
    private fun saveResumeBeat() {
        val now = System.currentTimeMillis()
        if (now - lastBeat < 20_000L || previewing || simMode != 0) return
        lastBeat = now
        val d = HereSearch.keep(dest ?: return); val stops = HereSearch.keep(via)
        if (d == null || stops == null) { prefs.put(PreferenceKeys.RESUME, "{}"); return }
        try {
            val o = org.json.JSONObject(prefs.s(PreferenceKeys.RESUME, "{}"))
            PlacePin.write(d, o).put("b", now)
            if (!o.has("t")) o.put("t", now)
            val a = org.json.JSONArray()
            for (v in stops) a.put(PlacePin.write(v))
            o.put("v", a).put("eco", ecoTrip as Any?)   // (null takes it out)
            prefs.put(PreferenceKeys.RESUME, o.toString())
        } catch (e: Exception) { }
    }

    /** Switches to one of the grey alternatives on the map. */
    fun switchToAlt(i: Int) {
        val a = liveAlts.getOrNull(i) ?: return
        altListOpen = false
        val old = route; val oldProg = curProgress
        routeFracBase = routeFrac.coerceIn(0f, 1f)
        ecoTrip = EcoPolicy.trip(a.route, listOfNotNull(old, a.route), ecoTrip)
        routes = listOf(a.route); active = 0
        RouteSync.switched(ecoTrip)
        // Seed matching at the car's actual location and direction instead of route index zero.
        val atCar = fix?.let { f -> RouteMatcher.snap(a.route, f.pos, 0, if (f.speed > 2.5) f.heading else goodHead) }
        lastIdx = atCar?.segmentIndex ?: 0
        if (atCar != null) curProgress = atCar.progress
        said.clear(); offCount = 0; trustProg = atCar?.progress ?: -1.0; liveSaid.clear()
        // the arrow's smooth movement still held the distance along the OLD route: read against this one (which starts later) it put
        // you hundreds of metres ahead, with the directions to match, until the next GPS fix (Mikrz, #580)
        if (atCar != null && atCar.dist < 45.0) { glideRoute = a.route; glideOnRoute = true; gProg = atCar.progress; mProg = atCar.progress; gPos = atCar.point }
        else { glideRoute = null; glideOnRoute = false }
        clearLiveAlts()
        lastFasterCheck = System.currentTimeMillis()
        drawRoutes()
        updateRouteZones()
        toast(if (a.diffMin < 0) L.t("Switched: about {0} min quicker", -a.diffMin) else if (a.diffMin > 0) L.t("Switched: about {0} min longer", a.diffMin) else L.t("Switched route"), 3000)
        // back to following you on the new route (the map had zoomed out to show the routes)
        recenter(byUser = true)
        // the way you were going stays on the map as an alternative, with its card (the other way round: slower becomes faster)
        if (old != null && old !== a.route && prefs.b(PreferenceKeys.LIVE_ALTERNATIVES, true)) {
            val nr = a.route
            scope.launch {
                val back = withContext(Dispatchers.Default) { try { altsFor(nr, nr, listOf(old), curProgress, oldProg) } catch (e: Exception) { emptyList() } }
                    .map { LiveAlt(it.route, -a.diffMin, it.bubble, it.divergeOff, AlternativeTraffic.reverse(a.traffic), it.divIdx, a.batDiff?.let { b -> -b }) }
                if (route !== nr || back.isEmpty()) return@launch
                liveAlts = back
                showLiveAlts(back)
            }
        }
    }

    /**
     * The other ways to go, as cards on the map: where each leaves your road, a spot a little way along its own road for its card,
     * the minutes it saves or costs compared with [same] (your way, worked out at the same moment) and how its traffic compares.
     * [kwh]: the battery each takes, from the same place too ([evCompare]).
     */
    private fun altsFor(cur: Route, same: Route, others: List<Route>, progress: Double, altFrom: Double = 0.0, kwh: Map<Route, Double> = emptyMap(),
                        trafficComparable: (Route) -> Boolean = { !same.noLive && !it.noLive && same.from == "tomtom" && it.from == same.from && same.reportedTrafficDelay && it.reportedTrafficDelay },
                        /** For each: how much longer it takes, and how much more of that is traffic (seconds). */ than: (Route) -> Pair<Double, Double> = { (it.time - same.time) to (it.delay - same.delay) }): List<LiveAlt> = others.mapNotNull { alt ->
        val (longer, later) = than(alt)
        // [altFrom]: how far along the other route you are (it may have started further back, like the way you just left)
        var div = -1
        for (i in alt.pts.indices step 2) {
            if (alt.cum[i] < altFrom) continue
            if (alt.cum[i] > altFrom + 60_000.0) break
            if (RouteExtras.project(cur, alt.pts[i], 35.0, progress) == null) { div = i; break }
        }
        if (div < 0 || cur.pts.isEmpty()) return@mapNotNull null
        // the line starts right where it leaves your road (back to its last point that's still on it), so the two lines join up
        var join = div
        while (join > 0 && alt.cum[join - 1] >= altFrom && RouteExtras.project(cur, alt.pts[join - 1], 6.0, progress) == null) join--
        if (join > 0) join--
        val divOff = RouteExtras.project(cur, alt.pts[max(0, div - 2)], 60.0, progress)?.first ?: progress
        val own = alt.cum[div]
        // the card a short way along it, so it's on screen near the turn-off (it used to be miles away, off the screen)
        val bi = alt.cum.indexOfFirst { it >= own + min(320.0, (alt.len - own) * 0.3) }.let { if (it < 0) alt.pts.size / 2 else it }
        // traffic: the delay on it compared with the delay on your way (two minutes either way counts as similar)
        val tr = AlternativeTraffic.compare(later, trafficComparable(alt))
        LiveAlt(alt, Math.round(longer / 60.0).toInt(), alt.pts[bi], divOff, tr, join, evDiff(kwh, alt, same))
    }

    /**
     * Setting off with alternatives on the map: they get their cards straight away (they used to stay as plain grey lines until
     * the first check for a faster way, a few minutes in).
     */
    private fun cardsForStartAlts() {
        val cur = route ?: return
        if (!prefs.b(PreferenceKeys.FASTER_ROUTE, true) || !prefs.b(PreferenceKeys.LIVE_ALTERNATIVES, true)) return
        val others = routes.filter { it !== cur }
        if (others.isEmpty()) return
        scope.launch {
            val kwh = if (!evOnCards) emptyMap() else evUse.takeIf { u -> routes.all { it in u } } ?: evCompare(routes)
            val list = withContext(Dispatchers.Default) { try { altsFor(cur, cur, others, 0.0, kwh = kwh, trafficComparable = { r ->
                if (cur.nowTime > 0 || r.nowTime > 0) HereTraffic.fresh && cur.nowTime > 0 && r.nowTime > 0 && cur.live?.let { it.share >= 0.9 } == true && r.live?.let { it.share >= 0.9 } == true
                else !cur.noLive && !r.noLive && cur.from == "tomtom" && r.from == cur.from && cur.reportedTrafficDelay && r.reportedTrafficDelay
            }) { r -> (r.shownTime - cur.shownTime) to (r.shownDelay - cur.shownDelay) } } catch (e: Exception) { emptyList() } }
            if (route !== cur || previewing || list.isEmpty()) return@launch
            liveAlts = list
            // the plain grey lines make way for the ones with cards
            setDrawn(cur, emptyList())
            map.setStopFlags(via.map { it.pinPos }); map.setStopPins(via.map { it.pinPos to it.name })
            map.setTunnels(cur.tunnels.map { (a, b) -> slice(r = cur, a = a, b = b) }); showClosed(cur)
            showLiveAlts(list)
        }
    }

    private fun showLiveAlts(l: List<LiveAlt>) {
        map.setLiveAlts(l.map { it.line() }, l.map { it.bubble }, l.map { it.diffMin }, l.map { it.traffic }, l.map { it.batDiff }, l.map { EcoPolicy.leaf(it.route) }); syncPicked()
    }

    private fun clearLiveAlts() { if (liveAlts.isNotEmpty()) liveAlts = emptyList(); map.setLiveAlts(emptyList(), emptyList(), emptyList(), emptyList()); pickAlt(null) }

    /** Drops alternatives whose turn-off is already behind you. */
    private fun pruneLiveAlts(progress: Double) {
        val l = liveAlts
        if (l.isEmpty()) return
        val keep = l.filter { it.divergeOff > progress - 15.0 }
        if (keep.size != l.size) {
            liveAlts = keep
            showLiveAlts(keep)
        }
    }

    // where each stop is along the route (m from its start), and how far from the route it is: worked out when the route or
    // the stops change
    private var stopOffs = DoubleArray(0)
    private var stopNear = DoubleArray(0)
    private var stopOffsRoute: Route? = null
    private var stopOffsVia: List<Place>? = null

    private fun stopOffsFor(r: Route, progress: Double): DoubleArray {
        if (stopOffsRoute === r && stopOffsVia === via) return stopOffs
        val nearD = DoubleArray(via.size)
        val offs = offsAlong(r, via, progress, nearD)
        stopOffsRoute = r; stopOffsVia = via; stopOffs = offs; stopNear = nearD
        return offs
    }

    private fun offsAlong(r: Route, via: List<Place>, progress: Double, nearD: DoubleArray?): DoubleArray {
        val n = minOf(r.pts.size, r.cum.size)
        val offs = DoubleArray(via.size)
        // (in order along the route from where you are, so a road that passes a later stop on the way to an earlier one
        // doesn't put them the wrong way round)
        var from = 0
        while (from < n - 1 && r.cum[from] < progress - 50.0) from++
        for ((k, v) in via.withIndex()) {
            var best = from; var bd = Double.MAX_VALUE
            for (i in from until n) { val d = Geo.dist(r.pts[i], v.pos); if (d < bd) { bd = d; best = i } }
            offs[k] = if (n > 0) r.cum[best] else 0.0; nearD?.set(k, bd); from = best
        }
        return offs
    }

    /** The time the route takes from [p] metres along it to its end: the road with no traffic, plus the delays still ahead. */
    private fun remainFrom(r: Route, p: Double): Double {
        val frac = if (r.len > 0) max(0.0, r.len - p) / r.len else 0.0
        val ahead = if (r.delays.isEmpty()) r.delay * frac else r.delays.sumOf { d ->
            val span = max(1.0, d.end - d.off)
            d.secs * ((d.end - max(p, d.off)) / span).coerceIn(0.0, 1.0)
        }
        return NavigationPolicy.remainingSegmentTime(r.cum, r.segmentTimes, p) ?: (r.freeFlow * frac + ahead + liveChange(r, p)).coerceAtLeast(0.0)
    }

    /** What HERE's live traffic does to the time left from [p] metres along (0 without it). */
    private fun liveChange(r: Route, p: Double): Double {
        val l = r.live ?: return 0.0
        val usual = if (r.baseTime > 0) min(r.clock?.scale ?: 1.0, r.time / r.baseTime) else 1.0
        return l.change(p, r.freeFlow, r.len, usual)
    }

    /** Arrival estimates for intermediate stops while choosing between route options (#405). */
    fun previewStopEtas(r: Route, departAtMs: Long): List<StopEta> {
        if (via.isEmpty() || r.pts.isEmpty() || r.time <= 0.0) return emptyList()
        val offsets = stopOffsFor(r, 0.0)
        val estimates = RouteStopPreviewPolicy.estimate(
            offsets, stopNear, r.time, remainFrom(r, 0.0),
        ) { p -> remainFrom(r, p) }
        return estimates.mapNotNull { estimate ->
            val place = via.getOrNull(estimate.index) ?: return@mapNotNull null
            StopEta(place, Clock.hm(departAtMs + (estimate.travelSeconds * 1000.0).toLong()),
                estimate.distanceMeters, estimate.travelSeconds)
        }
    }

    private var etaSmoothSecs = -1.0
    private var etaSmoothAt = 0L
    /** The route the smoothing is for: a new route, a reroute or another route picked shows its own time straight away. */
    private var etaSmoothFor: Route? = null

    private fun updateGuidance(progress: Double, light: Boolean = false) {
        val r = route ?: return
        val rem = max(0.0, r.len - progress)
        val frac = if (r.len > 0) rem / r.len else 0.0
        // the camera's distance runs down between GPS positions too (it only moved once a second, so it was always behind)
        val cd = cameraDist
        if (cd != null && camOnRoute >= 0.0) { val n = max(0.0, camOnRoute - progress).toInt(); if (abs(n - cd) >= 3) cameraDist = n }
        if (!light) {
            try { checkIncidents(r, progress) } catch (e: Exception) { }
            // a stop is reached within 80 m of it, or once you're past the point on the route nearest to it: a stop set back from
            // the road (a pin in the middle of a car park) was never within 80 m, stayed on the list, and the next time the route
            // was worked out again it went back there
            if (via.isNotEmpty()) {
                val near = fix?.let { f -> Geo.dist(f.pos, via[0].pos) < 80 } == true
                val passed = !busy && stopOffsFor(r, progress).let { o -> o.isNotEmpty() && stopNear.getOrElse(0) { 1e9 } < 400.0 && progress > o[0] + 25.0 }
                if (near || passed) { toast(L.t("Stop reached: {0}", via[0].name), 3000); val was = via; lastPassed = lastPassed + via[0]; if (simMode == 0) { stopWatch.reached(via[0].pos); stopTrip = dest?.pos; askStopFuel(via[0]) }; via = via.drop(1); tripMoved(was) }
            }
            if (via.isEmpty()) checkParking(r, rem)
            curProgress = progress
            try { paceTick(r, progress) } catch (e: Exception) { }
            // time left = what the rest of the road takes with no traffic + the delays that are still ahead of you
            val ahead = if (r.delays.isEmpty()) r.delay * frac else r.delays.sumOf { d ->
                val span = max(1.0, d.end - d.off)
                d.secs * ((d.end - max(progress, d.off)) / span).coerceIn(0.0, 1.0)
            }
            val liveLate = r.live?.late(progress) ?: 0.0
            // plus live incidents' hold-ups that the route's own traffic doesn't know about (a jam announced but not in the time)
            // (only what goes beyond the delay the route already has: the same jam was being counted twice, once in the route's
            // traffic and again as an incident, which could nearly double the time, GitHub #514)
            val incAhead = if (incDelaysRoute !== r) 0.0 else max(0.0, incDelays.sumOf { d ->
                val span = max(1.0, d.end - d.off)
                d.secs * ((d.end - max(progress, d.off)) / span).coerceIn(0.0, 1.0)
            } - ahead - liveLate)
            val ahead2 = ahead + incAhead + (r.live?.late(progress, jam = true) ?: 0.0)
            // Mapbox supplies a duration for each road segment. Sum the time still ahead on those segments rather than
            // spreading the whole route's free-flow time evenly by distance (which made ETA wrong on mixed-speed roads).
            // Those segment durations already include traffic, so add only separately detected incident delays here.
            val segmentRemaining = NavigationPolicy.remainingSegmentTime(r.cum, r.segmentTimes, progress)
            var secs = (segmentRemaining ?: (r.freeFlow * frac + ahead + liveChange(r, progress)).coerceAtLeast(0.0)) + incAhead
            // Keep the delay figure separate from travel time; it is the traffic delay still ahead, not a second addition.
            var delayMin = Math.round(ahead2 / 60.0).toInt()
            // the time left is smoothed over about half a minute, so a traffic figure that flips back and forth between route
            // refreshes doesn't make the arrival time jump up and down; a change of over 15 minutes shows at once
            val nowMs = System.currentTimeMillis()
            // (not in a demo drive: skipping ahead or playing at 2x or 4x moves you along far faster than the clock, so the time left
            // lagged behind by minutes: it said 7 minutes with 0.3 miles to go)
            if (simMode == 0 && eta != null && etaSmoothFor === r && etaSmoothSecs >= 0.0 && etaSmoothAt > 0L && nowMs >= etaSmoothAt) {
                val expected = etaSmoothSecs - (nowMs - etaSmoothAt) / 1000.0
                if (expected > 0.0 && Math.abs(secs - expected) < 900.0) {
                    val a = ((nowMs - etaSmoothAt) / 30000.0).coerceIn(0.0, 1.0)
                    secs = expected + (secs - expected) * a
                }
            }
            etaSmoothSecs = secs; etaSmoothAt = nowMs; etaSmoothFor = r
            val arrive = Clock.hm(nowMs + (secs * 1000).toLong())
            if (isEv) evPlanStart(r)
            val noLive = r.noLive && delayMin < 1
            eta = EtaInfo(arrive, rem, secs, delayMin, noLive && (r.live?.share ?: 0.0) < 0.25, noLive && signalGone())
            // each stop's share of the time left (the same sums, up to where the stop is on the route). While a changed route is
            // being worked out the last ones stay
            if (via.isEmpty()) { if (stopEtas.isNotEmpty()) stopEtas = emptyList() }
            else if (!busy) {
                val offs = stopOffsFor(r, progress)
                val base = remainFrom(r, progress)
                val now = System.currentTimeMillis()
                stopEtas = via.mapIndexed { n, v ->
                    val o = offs.getOrElse(n) { r.len }
                    val s = if (base > 0) secs * (1.0 - remainFrom(r, o) / base).coerceIn(0.0, 1.0) else 0.0
                    StopEta(v, Clock.hm(now + (s * 1000).toLong()), max(0.0, o - progress), s)
                }
            }
            // #287: the new route begins at the current position; scale its local progress into the trip still remaining.
            routeFrac = (routeFracBase + (1f - routeFracBase) * (1.0 - frac).toFloat()).coerceIn(0f, 1f)
            pruneLiveAlts(progress)
            saveResumeBeat()
            checkFaster(r, secs)
            try { ownTraffic(r) } catch (e: Exception) { }
            try { checkTraffic(r) } catch (e: Exception) { }
        }

        if (!light && !shadow()) try { routeExtrasTick(r, progress) } catch (e: Exception) { android.util.Log.w("NavEngine", "route extras failed", e) }
        // (the filtered step list is kept per route: it was made afresh four times a second, garbage on a slow head unit)
        val mineNow = r.mine.isNotBlank() || drivingMine.isNotBlank()
        val ins = insCache?.takeIf { insFor === r && insForSteps === r.steps && insMine == mineNow }
            ?: RouteGuidancePolicy.guidanceSteps(r.steps, mineNow).also { insCache = it; insFor = r; insForSteps = r.steps; insMine = mineNow }
        var k = ins.indexOfFirst { it.off > progress + 4 }
        if (k < 0) k = ins.size - 1
        // (on a roundabout: its own instruction, arrow and exit number stay until you've left it, and the next one isn't said before then, #932)
        val onRb = k > 0 && ins[k - 1].let { it.maneuver.startsWith("ROUNDABOUT", true) && progress < it.off + 250.0 && progress < roundaboutEnd(r, it, ins[k].off) }
        if (onRb) k--
        if (k >= 0) {
            val realCur = ins[k]
            // a turn at the end of a slip road (the route data puts it where the slip road meets the next road): until you're on
            // the slip road, the card, the voice and the lanes are for leaving the main road where the slip road splits off, so the
            // countdown runs to there (the start of the slip road), not to the far end of it. The turn itself comes after.
            val split = slipSplit(r, k, realCur, progress, ins)
            val onApproach = split != null && progress < split - 3.0
            val cur = withShape(r, Geo.exitNamed(if (onApproach) realCur.copy(off = split!!, maneuver = if (splitLeft) "MOTORWAY_EXIT_LEFT" else "MOTORWAY_EXIT_RIGHT", roundExit = 0, exitNo = "") else realCur))
            // (its own keys, so the turn at the end of the slip road still gets its spoken call-outs and arrow afterwards)
            val sk = if (onApproach) "s$k" else "$k"
            // (going round it: how far it is to where you leave it)
            val d = if (onRb) max(0.0, rbEnd - progress) else max(0.0, cur.off - progress)
            if (onRb) { said.add("${sk}w"); said.add("${sk}e"); said.add("${sk}f"); said.add("${sk}n") }
            if (d < 2500.0) { roundaboutShape(r, realCur); ins.getOrNull(k + 1)?.let { roundaboutShape(r, it) } }
            val arriving = cur.maneuver.uppercase().startsWith("ARRIVE")
            val side = if (arriving) arrivalSide(r, cur.maneuver) else ""
            val nxt = (if (onApproach) realCur else ins.getOrNull(k + 1))?.let { withShape(r, it) }
            val street = if (arriving) (dest?.name ?: L.t("Destination")) + (if (side.isNotEmpty()) L.t(" · on the $side") else "") else cur.street.ifBlank { Geo.maneuverText(cur.maneuver, cur.roundExit).replaceFirstChar { it.uppercase() } }
            // several lane sections can touch one junction (the road often widens on the approach): use the one with the most lanes, then the nearest to the junction
            // on motorways and dual carriageways the lanes are looked at (and shown, and spoken) much earlier, as there's further to move over
            // Kept once seen for this junction: the road under you is read off the map each time, and when that read came back
            // empty (often, on a slower phone or at speed) the lanes on the turn card vanished between 1.9 and 1 km, and the lane
            // view's closer zoom came and went with them, so the map kept zooming in and out (GitHub #271, video)
            // (the road under you is looked up at most once a second, not at every guidance update: it scans the map's road lines)
            val nowRoad = android.os.SystemClock.uptimeMillis()
            if (nowRoad - roadFastAt >= 1000L || roadFastFor != cur.off) {
                roadFastAt = nowRoad; roadFastFor = cur.off
                roadFastNow = fix?.let { f -> try { map.roadAt(f.pos, f.heading)?.cls } catch (e: Throwable) { null } }?.let { it.startsWith("motorway") || it.startsWith("trunk") } == true
            }
            val seenFast = cur.exitNo.isNotBlank() || roadFastNow
            val fastRoad = seenFast || (laneFastFor == cur.off && laneFast)
            laneFast = fastRoad; laneFastFor = cur.off
            // (kept once picked, until the junction is behind you: with several sections on the way in, passing the end of one swapped the
            // lanes shown for the next one's, or for the painted ones, so they jumped about, Last_Lion_437 on Reddit)
            if (laneHeldRoute !== r || laneHeldFor != cur.off) { laneHeldRoute = r; laneHeldFor = cur.off; laneHeld = null }
            val realSec = if (arriving || onRb) null else laneHeld ?: (if (d < (if (fastRoad) 1900 else 1000)) LaneChoice.turn(r.lanes, progress, cur.off, nxt?.off, fastRoad) else null)
                .also { laneHeld = it }
            // for the feedback report: the lane list in use, as the route data gives it (so a junction with the wrong arrows can be
            // traced to the data or the app)
            laneNote = realSec?.let { s0 ->
                "Lanes for the next turn (${provider.ifBlank { "offline" }}, ${Math.round(s0.off - cur.off)} to ${Math.round(s0.end - cur.off)} m from it): " +
                    s0.lanes.joinToString(" | ") { ln -> ln.dirs.joinToString("+") { it.lowercase() } + (ln.follow?.let { f -> " (use: ${f.lowercase()})" } ?: "") }
            } ?: laneNote
            // for the feedback report: the roundabout ahead as the route data gives it (the exit number and the roads' compass bearings),
            // so a wrong exit can be traced to the data or the app (#589)
            if (cur.off != rbNoteFor && cur.maneuver.uppercase().startsWith("ROUNDABOUT")) rbNoteFor = cur.off
                .also { rbNote = "Last roundabout ahead (${provider.ifBlank { "offline" }}): ${cur.maneuver}, exit ${cur.roundExit}, " +
                "way in ${Math.round(cur.rbIn)}, way out ${Math.round(cur.rbOut)}, other roads ${cur.rbExits.joinToString(" ") { Math.round(it).toString() }.ifBlank { "none" }}, " +
                "traffic goes ${if (roundaboutClockwise) "clockwise" else "anticlockwise"} (${detectedCountry.ifBlank { "country unknown" }})" }
            // the route has no lanes for this turn: the arrows painted on the road, from OpenStreetMap, instead
            val turnSec = (realSec ?: if (arriving || onRb) null else paintedLanes(r, cur, d))?.let { s0 ->
                // (worked out once for each list: a new one every time would redraw the turn card and the lanes on the map)
                if (sideFrom !== s0 || sideMan != cur.maneuver) { sideFrom = s0; sideMan = cur.maneuver; sideSec = LaneChoice.oneSide(s0, cur.maneuver) }
                sideSec
            }
            val laneAdv = turnSec?.let { Geo.laneAdvice(it, cur.maneuver) }
            val laneMove = turnSec?.let { Geo.laneAdvice(it, cur.maneuver, move = true) }
            // the early lane call on fast roads, about a mile out (once per junction): "In about a mile, move into the left two lanes"
            // (parked at a stop: nothing is said until you drive on, #877)
            val hush = stopPause != null
            if (!hush && fastRoad && laneAdv != null && d in 1250.0..1850.0 && earlyLaneFor != cur.off) {
                earlyLaneFor = cur.off
                // (said at two miles already: the lanes are the call for a mile, without the exit itself again straight after, #835)
                if ("${sk}w" in said) said.add("${sk}e")
                L.voiced {
                    val said0 = turnSec?.let { Geo.laneAdvice(it, cur.maneuver, move = true) ?: Geo.laneAdvice(it, cur.maneuver) }
                    speak(L.voiced { L.t(if (imperial) "In about a mile, {0}" else "In about one and a half kilometres, {0}", said0) })
                }
            }
            // no turn close enough to have its lanes up: a junction on the way that you drive straight on through, where some of the lanes leave
            val thruSec = if (turnSec == null && !onRb) LaneChoice.through(r.lanes, progress, cur.off, if (fastRoad) 1200.0 else 450.0) else null
            val laneSec = turnSec ?: thruSec
            val laneDist = if (thruSec != null) max(0.0, thruSec.end - progress) else d
            laneThru = thruSec != null
            if (thruSec != null) updateLaneMarks(r, cur.copy(off = thruSec.end, maneuver = "STRAIGHT"), thruSec, laneDist)
            else updateLaneMarks(r, cur, laneSec, d)
            updateTurnArrow(r, if (onApproach) k + 100_000 else k, cur, d, arriving, sk)
            // (after an unnamed slip road the step's "street" is the exit sign's text, not a road: the map's own name is used then)
            onRoad = ins.getOrNull(k - 1)?.let { st -> if (st.exitNo.isNotBlank() || st.maneuver.uppercase().contains("RAMP")) "" else st.street } ?: ""
            refreshRoad()
            // the turn after this one: only when you're near this one and it comes soon after it (about 15 seconds at your speed, and never less than 300 m),
            // unless set to always show or never
            val gap = if (nxt != null) nxt.off - cur.off else Double.MAX_VALUE
            val thenOn = nxt != null && !arriving && when (prefs.s(PreferenceKeys.THEN_MODE, "close")) {
                "always" -> true
                "off" -> false
                // (and only once you're near the first of them: on a long road it stood there all the way, desko1973 #809. Once up for a
                // turn it stays, whatever your speed does)
                else -> ThenTurn.close(gap, d, fix?.speed ?: 0.0, thenUpFor === cur).also { if (it) thenUpFor = cur }
            }
            // what's at the turn (lights or a stop sign), worked out again every 20 m or so from about 600 m out
            val lmK = "$sk|${(progress / 20).toInt()}"
            if (lmK != lmKey) { lmKey = lmK; lmVal = if (d <= 600 && !arriving) (try { landmarkAt(r, cur, progress) } catch (e: Throwable) { 0 }) else 0 }
            val lm = lmVal
            val jn = if (cur.exitNo.isBlank() && Geo.isExit(cur.maneuver)) junctionAt(r, cur.off, d) else null
            val newTurn = TurnInfo(
                d, street, cur.maneuver, if (thenOn) nxt?.maneuver else null,
                if (thenOn && nxt != null) ThenTurn.words(nxt.maneuver, nxt.roundExit, nxt.street, gap, imperial) else "",
                laneSec, Geo.stepTag(cur), if (thruSec != null) Geo.laneAdvice(thruSec, "STRAIGHT") else laneAdv, cur.roundExit, cur.sign,
                exitNo = cur.exitNo.ifBlank { jn?.ref.orEmpty() }, exitName = jn?.name.orEmpty(), rbIn = cur.rbIn, rbOut = cur.rbOut, rbExits = cur.rbExits, thenGap = if (thenOn) gap else 0.0, thenExit = if (thenOn) (nxt?.roundExit ?: 0) else 0,
                sides = cur.sides,
                thenStreet = if (thenOn) nxt?.street.orEmpty() else "",
                ref = cur.ref.ifBlank { mapRef(cur, sk, r, d) }, thenRef = if (thenOn) nxt?.ref.orEmpty() else "",
                thenRbIn = if (thenOn) (nxt?.rbIn ?: -1.0) else -1.0, thenRbOut = if (thenOn) (nxt?.rbOut ?: -1.0) else -1.0,
                landmark = if (d <= 500) when (lm) { 1 -> L.t("At the lights"); 2 -> L.t("At the second set of lights"); 3 -> L.t("At the stop sign"); else -> "" } else "",
                laneDist = laneDist,
                secs = (remainFrom(r, progress) - remainFrom(r, if (onRb) rbEnd else cur.off)).coerceAtLeast(0.0).toInt(),
            )
            // only publish a new turn card when something a driver can see changed (about 3 m of distance), so the screen is not redrawn four times a second for nothing
            val ot = turn
            if (ot == null || ot.maneuver != newTurn.maneuver || ot.street != newTurn.street || ot.lanes !== newTurn.lanes || ot.thenText != newTurn.thenText || ot.landmark != newTurn.landmark || ot.exitName != newTurn.exitName || ot.exitNo != newTurn.exitNo || ot.rbIn != newTurn.rbIn || abs(ot.dist - newTurn.dist) >= 3.0 || ot.secs / 60 != newTurn.secs / 60 || newTurn.dist < 30.0) turn = newTurn
            L.voiced {
            val laneAdv = turnSec?.let { Geo.laneAdvice(it, cur.maneuver) }
            val word = Geo.maneuverText(cur.maneuver, cur.roundExit)
            // (Settings > Sound > Say road names off: just the direction, "In 200 metres, turn left")
            val tail = if (arriving || cur.street.isBlank() || !prefs.b(PreferenceKeys.VOICE_ROADS, true)) "" else L.t(" onto {0}", cur.street)
            val lane = if (laneAdv != null) ". $laneAdv" else ""
            if (onRoad.isNotBlank()) tripRoads.add(onRoad)
            // smarter voice: junction numbers, sign destinations and the next move when it follows quickly
            val phrase0 = if (arriving) word else smartPhrase(cur, nxt, word, tail)
            // "At the traffic lights, turn right onto Smith Street" in place of the distance, when the turn is at the lights
            val lmPhrase = when (lm) { 1 -> L.t("At the traffic lights, {0}", phrase0); 2 -> L.t("At the second set of lights, {0}", phrase0); 3 -> L.t("At the stop sign, {0}", phrase0); else -> "" }
            val phrase = phrase0
            // on roads you drive a lot the early heads-ups are skipped and the main one comes a little later
            val familiar = prefs.b(PreferenceKeys.SMARTVOICE, true) && onRoad.isNotBlank() && (roadFam[onRoad] ?: 0) >= 6
            val fFrom = if (familiar) 330.0 else 520.0
            // a heads-up well ahead on fast roads, then the main call-out, then the final one at the junction
            // (the early heads-up names just this turn: the one after it was said three times over, from 1.5 km out)
            // (at motorway speed the first one is two miles out, or 3 km, as on the signs: a mile is under a minute, #835)
            if (!hush && !familiar && p0Speed() > 24.5 && !arriving && (if (imperial) d <= 3260 && d > 2900 else d <= 3050 && d > 2700) && said.add("${sk}w"))
                speak(L.voiced { L.t("In {0}, {1}", if (imperial) L.t("{0} miles", "2") else L.t("{0} kilometres", "3"), smartPhrase(cur, null, word, tail)) })
            if (!hush && !familiar && d <= 1700 && d > 1100 && p0Speed() > 18.0 && !arriving && said.add("${sk}e"))
                speak(L.voiced { L.t("In {0}, {1}", Geo.spoken(d, imperial), smartPhrase(cur, null, word, tail)) })
            if (!hush && d <= fFrom && d > 200 && said.add("${sk}f"))
                turnSay(if (lmPhrase.isNotEmpty()) lmPhrase + lane else if (arriving) L.t("In {0}, you will arrive", Geo.spoken(d, imperial)) + (if (side.isNotEmpty()) ". " + L.t("Your destination is on the $side") else "") else L.t("In {0}, {1}", Geo.spoken(d, imperial), phrase) + lane)
            // (the last call, close to it: just what to do, not the road names and signs again if the call before had them: they were
            // spoken three times over, "towards Josep Street, Josep Street…", then again at the junction)
            val finalPhrase = if (said.contains("${sk}f") || said.contains("${sk}e")) smartPhrase(cur, null, word, "", brief = true) else phrase
            // (one chime for a turn: not again here if it chimed on the way in)
            if (!hush && d <= 120 && said.add("${sk}n"))
                turnSay(chimeNow = "${sk}f" !in said, text = if (arriving) (if (side.isNotEmpty()) L.t("Your destination is on the $side") else L.t("You have arrived")) else if (lmPhrase.isNotEmpty()) lmPhrase else finalPhrase.replaceFirstChar { it.uppercase() })
            }
        }
        // a route that stops short of the destination (the downloaded map ran out): at its end, plan on from here instead
        if (shortRoute && rem < 200) {
            val f = fix
            val away = if (f != null) Geo.dist(f.pos, dest?.pos ?: f.pos) else 0.0
            if (f != null && away > OfflineRouteCoveragePolicy.SHORT_M) {
                // (every 30 seconds at most, then less often: with still no signal it would only find the same short route again)
                val now = System.currentTimeMillis()
                // (a beach or a hut a walk from the last road: parked at the end for a minute is an arrival all the same)
                if (rem >= 25 || f.speed > 1.5 || away > 1500.0) shortStopAt = 0L else if (shortStopAt == 0L) shortStopAt = now
                if (shortStopAt == 0L || now - shortStopAt < 60_000L) {
                    if (rem < 25 && now - shortRetryAt > OfflineRouteCoveragePolicy.retryMs(shortTries)) { shortRetryAt = now; shortTries++; reroute() }
                    return
                }
            }
        }
        // arrived: at the end of the route and really there (not just level with the end of the route on another road)
        val nearEnd = rem < 25 && fix.let { f -> f == null || Geo.dist(f.pos, dest?.pos ?: r.pts.last()) < 120.0 || Geo.dist(f.pos, r.pts.last()) < 120.0 }
        // parked in a big car park: the route ends at the shop's door, so you'd never get within 25 m of it (pc4096). Stopped for a
        // minute within 250 m of the destination, with less than 400 m of the route left, counts as having arrived
        val f0 = fix
        val closeBy = f0 != null && rem < 400 && (Geo.dist(f0.pos, dest?.pos ?: r.pts.last()) < 250.0 || Geo.dist(f0.pos, r.pts.last()) < 250.0)
        val nowP = android.os.SystemClock.elapsedRealtime()
        if (!closeBy || (f0?.speed ?: 0.0) > 1.5) parkedSince = 0L else if (parkedSince == 0L) parkedSince = nowP
        val parked = closeBy && parkedSince > 0L && nowP - parkedSince > 60_000L
        // stopped right by the destination (within 40 m for 15 s), however much of the route is left: the route may go on past it
        // and round to come back (Nubber99 was outside his own house with the route still saying 1.9 km)
        val dNow = dest
        val atDoor = f0 != null && dNow != null && Geo.dist(f0.pos, dNow.pos) < 40.0 && f0.speed <= 1.5 && simMode == 0
        if (!atDoor) atDoorSince = 0L else if (atDoorSince == 0L) atDoorSince = nowP
        val atEnd = (nearEnd || parked || (atDoor && nowP - atDoorSince > 15_000L)) &&
            NavigationPolicy.mayDeclareArrival(isCar, RouteSync.carConnected(), simMode != 0, navStartMs, liveFixAt)
        if (atEnd && said.add("end")) {
            toast(L.t("You have arrived"), 5000)
            if (simMode == 0) TripShare.stop(prefs, true)
            // an electric car: the battery you're likely to have now becomes the starting level for the next trip, instead of the one
            // typed in before this one (not when the car itself reports it, nor in a simulation; Dixet, #675)
            if (simMode == 0 && CarData.soc == null && evLevelKnown && navStartMs > 0 && tripDist - navStartDist > 1000.0) try {
                evArrivalPct()?.let { prefs.put(PreferenceKeys.EV_CHARGE_PCT, it.coerceIn(5, 100)) }
            } catch (e: Exception) { }
            // (why it counted as arrived, for the problem report: distances only, never places; carlb051, #360)
            val stationarySeconds = if (parkedSince > 0L) ((nowP - parkedSince) / 1000L) else 0L
            val speedKmh = f0?.let { Math.round(it.speed * 3.6).toString() + " km/h" } ?: "unknown"
            arrivedWhy = "arrived: " + listOf(if (nearEnd) "end of route" else "", if (parked) "parked near" else "", if (atDoor) "stopped at the door" else "").filter { it.isNotEmpty() }.joinToString("+") +
                " · route " + Math.round(r.len) + " m, " + Math.round(rem) + " m left, " + (f0?.let { Math.round(Geo.dist(it.pos, dest?.pos ?: r.pts.last())).toString() + " m from the destination" } ?: "no GPS fix") +
                ", speed " + speedKmh + ", stationary " + stationarySeconds + " s, mode " + (if (simMode == 0) "live" else "simulation") +
                ", started " + (if (navStartMs > 0) ((System.currentTimeMillis() - navStartMs) / 1000).toString() + " s ago" else "unknown")
            if (navStartMs > 0) {
                val secsT = (System.currentTimeMillis() - navStartMs) / 1000.0
                val dd = max(0.0, tripDist - navStartDist)
                val sideA = try { arrivalSide(r, r.steps.lastOrNull()?.maneuver ?: "") } catch (e: Exception) { "" }
                val a = ArrivalInfo(dest, dest?.name ?: "Destination", dd, secsT, if (secsT > 0) dd / secsT else 0.0, sideA, if (liveFuelOn()) fuelCostOf(dd) else null)
                try { finishDriven(dest?.let { HereSearch.keep(it) }?.name ?: L.t("Destination")) } catch (e: Exception) { }
                // how long it really took, for next time ([JourneyTimes]; offline routes, real drives only)
                val tf = tripFrom; val td = dest?.let { HereSearch.keep(it) }?.pos
                if (tripBase > 0 && tf != null && td != null && simMode == 0 && (isCar || !RouteSync.carConnected())) {
                    val b = tripBase; val st = navStartMs
                    scope.launch(Dispatchers.IO) { try { JourneyTimes.record(ctx, tf, td, st, b, secsT) } catch (e: Exception) { } }
                }
                tripBase = 0.0
                arrival = a
                exactSpot = try { spotFor(dest) } catch (e: Exception) { null }
                evPieceEnd()
                navStartMs = 0L
                arrivalMoment(a)
                scope.launch { delay(20_000); if (arrival === a) dismissArrival() }
            }
            arriveFlash = true
            scope.launch { delay(7000); arriveFlash = false }
            val doneRoute = r
            scope.launch { delay(4000); if (route === doneRoute || route == null) endRoute() }
        }
    }

    /** On a route, with the app in the background: since when you've been standing still (0 = not). */
    private var idleSince = 0L
    /** When you stopped near the destination (0 = not stopped there), for arriving in a big car park. */
    private var parkedSince = 0L
    private var atDoorSince = 0L
    /** What made the last arrival count, kept for the problem report's list of how trips ended. */
    private var arrivedWhy = ""

    // ---- live rain radar ----
    private var radarJob: Job? = null
    private var radarOnNow = false

    /** Switches the rain radar layer on or off; while on it picks up the newest radar picture every 10 minutes. */
    fun setRadarOn(on: Boolean) {
        if (on == radarOnNow) return
        radarOnNow = on
        radarJob?.cancel(); radarJob = null
        if (!on) { map.setRadar(null); return }
        radarJob = scope.launch {
            var warned = false
            while (true) {
                val url = withContext(Dispatchers.IO) {
                    try {
                        val c = java.net.URL("https://api.rainviewer.com/public/weather-maps.json").also { com.headunit.launcher.Net.check() }.openConnection() as java.net.HttpURLConnection
                        c.connectTimeout = 10_000; c.readTimeout = 15_000
                        val body = c.inputStream.bufferedReader().use { it.readText() }
                        val o = org.json.JSONObject(body)
                        val host = o.optString("host", "https://tilecache.rainviewer.com")
                        val past = o.getJSONObject("radar").getJSONArray("past")
                        val path = past.getJSONObject(past.length() - 1).getString("path")
                        "$host$path/256/{z}/{x}/{y}/2/1_1.png"
                    } catch (e: Exception) { null }
                }
                if (url != null) map.setRadar(url)
                else if (!warned) { warned = true; toast(L.t("Rain radar isn't available right now (needs signal)"), 3500) }
                delay(if (url != null) 600_000L else 120_000L)
            }
        }
    }

    /**
     * Predictive destinations: where you are probably heading now (a place you often drive to at this time, or work in the
     * morning and home later on), with the live journey time. Checked at most every 5 minutes, and only while idle.
     */
    fun refreshPrediction(force: Boolean = false) {
        val guess = prefs.b(PreferenceKeys.PREDICT, true); val calendar = prefs.b(PreferenceKeys.CALENDAR_NEXT, false) && CalendarNext.on(ctx, prefs)
        if (!guess && !calendar) { prediction = null; return }
        if (route != null || previewing) return
        val now = System.currentTimeMillis()
        if (!force && now - predictionAt < (if (frugal) 900_000L else 300_000L)) return
        val here = fix?.pos ?: return
        predictionAt = now
        if (!calendar) { suggestNow(here, now); return }
        scope.launch {
            val next = try { nextAppointment(here, now) } catch (e: kotlinx.coroutines.CancellationException) { throw e } catch (e: Exception) { null }
            if (route != null) return@launch
            if (next != null) prediction = next else if (guess) suggestNow(here, now) else prediction = null
        }
    }

    /** The next appointment with an address you're not already at, with when to leave. */
    private suspend fun nextAppointment(here: LL, now: Long): Prediction? {
        for (e in withContext(Dispatchers.IO) { CalendarNext.upcoming(ctx, now) }.take(3)) {
            val p = addressSpot(e.where, here) ?: continue
            val far = Geo.dist(here, p.pos)
            // (further than anyone drives in three hours: the wrong place of that name)
            if (far < 300.0 || far > 400_000.0) continue
            val r = liveRoute(here, p.pos)
            val mins = r?.let { Math.round(it.time / 60.0).toInt() } ?: -1
            // (the address as the place's name, not the appointment's title, which stays between you and your calendar)
            return Prediction(p, e.title.ifBlank { p.name }, mins, r?.let { Math.round(it.delay / 60.0).toInt() } ?: 0, "", e.begin, CalendarNext.leaveBy(e.begin, mins))
        }
        return null
    }

    /** The quickest way there now, online only: offline routing loads large files into memory, too heavy for a suggestion in the background. */
    private suspend fun liveRoute(from: LL, to: LL): Route? = kotlinx.coroutines.withTimeoutOrNull(15_000L) {
        withContext(Dispatchers.IO) { try { if (hasOnline && online()) netRoutes(from, to, false, 0L, emptyList(), -1.0, true).firstOrNull() else null } catch (e: Exception) { null } }
    }

    private fun suggestNow(here: LL, now: Long) {
        val cal = java.util.Calendar.getInstance()
        val hm = cal.get(java.util.Calendar.HOUR_OF_DAY) * 60 + cal.get(java.util.Calendar.MINUTE)
        val dow = cal.get(java.util.Calendar.DAY_OF_WEEK)
        val weekend = dow == java.util.Calendar.SATURDAY || dow == java.util.Calendar.SUNDAY
        val home = places.slot("home"); val work = places.slot("work")
        var cand: Place? = habits.suggest(now)
        if (cand == null && !weekend && work != null && hm in 360..630 && Geo.dist(here, work.pos) > 1500) cand = work
        if (cand == null && home != null && hm >= (if (weekend) 1020 else 930) && Geo.dist(here, home.pos) > 1500) cand = home
        val pl = cand
        if (pl == null || Geo.dist(here, pl.pos) < 800) { prediction = null; return }
        val title = when {
            home != null && Geo.dist(home.pos, pl.pos) < 150 -> "Home"
            work != null && Geo.dist(work.pos, pl.pos) < 150 -> "Work"
            else -> pl.name
        }
        scope.launch {
            val r = liveRoute(here, pl.pos)
            if (route != null) return@launch
            val mins = r?.let { Math.round(it.time / 60.0).toInt() } ?: -1
            val dmin = if (r != null) Math.round(r.delay / 60.0).toInt() else 0
            val note = when { r == null -> ""; dmin >= 10 -> "heavy traffic"; dmin >= 3 -> "some traffic"; else -> "light traffic" }
            prediction = Prediction(pl, title, mins, dmin, note)
        }
    }

    /**
     * Drive times in minutes to Home and Work, for their tiles on the map page (0 = you're there; missing or -1 = not known, and the
     * tile shows the distance instead). Online only, so it never runs the offline router on the head unit in the background: at most
     * once every 10 minutes, sooner if you've moved 3 km or Home / Work changed. Two small route requests at a time.
     */
    val slotMins = androidx.compose.runtime.mutableStateMapOf<String, Int>()
    /** Minutes of traffic delay on the way to Home and Work just now (with [slotMins]; 0 when clear). */
    val slotDelay = androidx.compose.runtime.mutableStateMapOf<String, Int>()
    private var slotMinsAt = 0L
    private var slotMinsFrom: LL? = null
    private var slotMinsKey = ""
    private var slotMinsJob: Job? = null
    /** HERE's traffic was there when the times were worked out. (It comes a few seconds after the app is opened: they're worked out again then.) */
    private var slotLive = false
    private var placeLive = false
    /** The traffic arrives a square at a time: with a time still without its colour, it's worked out again after a minute, twice at most. */
    private var slotAgain = 0
    private fun lateSquares(ms: Long) = !hasOnline && slotAgain < 2 && ms > 50_000L && trafficIn() && slotMins.any { (k, v) -> v > 0 && k !in slotDelay }
    private fun trafficIn() = HereTraffic.on(prefs) && HereTraffic.fresh
    fun refreshSlotTimes() {
        if (route != null || previewing || (!hasOnline && !DeviceClass.strong())) return
        val here = fix?.pos ?: return
        val home = places.slot("home"); val work = places.slot("work")
        val key = "${home?.pos?.lat},${home?.pos?.lon}|${work?.pos?.lat},${work?.pos?.lon}"
        val now = System.currentTimeMillis()
        val moved = slotMinsFrom?.let { Geo.dist(it, here) > 3000.0 } ?: true
        if (key == slotMinsKey && !moved && now - slotMinsAt < 600_000L && !(!slotLive && trafficIn()) && !lateSquares(now - slotMinsAt)) return
        if (slotMinsJob?.isActive == true) return
        if (key != slotMinsKey) slotMins.clear()
        slotAgain = if (key == slotMinsKey && !moved && slotLive && now - slotMinsAt < 600_000L) slotAgain + 1 else 0
        slotMinsAt = now; slotMinsFrom = here; slotMinsKey = key; slotLive = trafficIn()
        slotMinsJob = scope.launch {
            for ((k, p) in listOf("home" to home, "work" to work)) {
                if (p == null) { slotMins.remove(k); continue }
                if (Geo.dist(here, p.pos) < 800.0) { slotMins[k] = 0; continue }
                if (!hasOnline) {
                    val r = withContext(Dispatchers.IO) { try { quickWay(here, p.pos) } catch (e: Exception) { null } }
                    if (route != null) return@launch
                    slotMins[k] = r?.let { Math.round((if (it.live != null) remainFrom(it, 0.0) else it.time) / 60.0).toInt().coerceAtLeast(1) } ?: -1
                    // (its colour says how the roads are, so only when that is known for a good part of them)
                    val l = r?.live
                    if (l != null && l.share >= 0.3) slotDelay[k] = Math.round(l.late(0.0, jam = true) / 60.0).toInt() else slotDelay.remove(k)
                    continue
                }
                val r = kotlinx.coroutines.withTimeoutOrNull(15_000L) {
                    withContext(Dispatchers.IO) {
                        try { if (online()) netRoutes(here, p.pos, false, 0L, emptyList(), -1.0, true).firstOrNull() else null } catch (e: Exception) { null }
                    }
                }
                if (route != null) return@launch
                slotMins[k] = r?.let { Math.round(it.time / 60.0).toInt() } ?: -1
                slotDelay[k] = r?.let { Math.round(it.delay / 60.0).toInt().coerceAtLeast(0) } ?: 0
            }
        }
    }

    /** The way there from roads already on the device, with the traffic already here: nothing is downloaded for it. Null when it isn't known, or is over 200 km. */
    private fun quickWay(from: LL, to: LL): Route? {
        if (Geo.dist(from, to) > 200_000.0) return null
        val stops = listOf(from, to)
        val r = (if (roadsFor(stops)) { if (RoadPieces.need(ctx, stops, net = false)?.missing?.isEmpty() != true) return null; OfflineRouter.pieceRoutes(ctx, from, to, emptyList(), -1.0) }
            else if (OfflineRouter.installed(ctx)) OfflineRouter.routes(ctx, from, to) else return null).firstOrNull() ?: return null
        if (Geo.dist(r.pts.last(), to) > 1000.0) return null
        val out = withUsualTimes(listOf(r), to).first()
        if (HereTraffic.on(prefs) && HereTraffic.fresh) out.live = HereTraffic.put(out).live
        return out
    }

    /**
     * Drive times to your other saved places (the chips along the bottom of a wide screen), keyed by [placeTimeKey]. Works like
     * [refreshSlotTimes] (online only, at most every 10 minutes unless you've moved 3 km or the list changed), but only for the first
     * [PLACE_TIMES_MAX] places, one small route request after another, so a long list never sends a burst of requests.
     */
    val placeMins = androidx.compose.runtime.mutableStateMapOf<String, Int>()
    val placeDelay = androidx.compose.runtime.mutableStateMapOf<String, Int>()
    private var placeMinsAt = 0L
    private var placeMinsFrom: LL? = null
    private var placeMinsKey = ""
    private var placeMinsJob: Job? = null
    private val PLACE_TIMES_MAX = 10

    fun placeTimeKey(p: LL): String = "%.5f,%.5f".format(java.util.Locale.ROOT, p.lat, p.lon)

    fun refreshPlaceTimes(list: List<LL>) {
        if (route != null || previewing || (!hasOnline && !DeviceClass.strong())) return
        val here = fix?.pos ?: return
        val want = list.take(PLACE_TIMES_MAX)
        val key = want.joinToString("|") { placeTimeKey(it) }
        val now = System.currentTimeMillis()
        val moved = placeMinsFrom?.let { Geo.dist(it, here) > 3000.0 } ?: true
        if (key == placeMinsKey && !moved && now - placeMinsAt < 600_000L && !(!placeLive && trafficIn())) return
        if (placeMinsJob?.isActive == true) return
        if (key != placeMinsKey) { val keep = want.map { placeTimeKey(it) }.toSet(); placeMins.keys.retainAll(keep); placeDelay.keys.retainAll(keep) }
        placeMinsAt = now; placeMinsFrom = here; placeMinsKey = key; placeLive = trafficIn()
        if (want.isEmpty()) return
        placeMinsJob = scope.launch {
            for (p in want) {
                val k = placeTimeKey(p)
                if (Geo.dist(here, p) < 800.0) { placeMins[k] = 0; continue }
                if (!hasOnline) {
                    // (from the roads on the device, like Home and Work, one at a time with a breather between)
                    val r = withContext(Dispatchers.IO) { try { quickWay(here, p) } catch (e: Exception) { null } }
                    if (route != null) return@launch
                    placeMins[k] = r?.let { Math.round((if (it.live != null) remainFrom(it, 0.0) else it.time) / 60.0).toInt().coerceAtLeast(1) } ?: -1
                    val l = r?.live
                    if (l != null && l.share >= 0.3) placeDelay[k] = Math.round(l.late(0.0, jam = true) / 60.0).toInt() else placeDelay.remove(k)
                    delay(250); continue
                }
                val r = kotlinx.coroutines.withTimeoutOrNull(15_000L) {
                    withContext(Dispatchers.IO) {
                        try { if (online()) netRoutes(here, p, false, 0L, emptyList(), -1.0, true).firstOrNull() else null } catch (e: Exception) { null }
                    }
                }
                if (route != null) return@launch
                placeMins[k] = r?.let { Math.round(it.time / 60.0).toInt() } ?: -1
                placeDelay[k] = r?.let { Math.round(it.delay / 60.0).toInt().coerceAtLeast(0) } ?: 0
            }
        }
    }

    // ---- turn arrow on the route ----
    private var turnArrowKey = -1

    /** Draws a white arrow on the route through the next junction once it's within ~700 m (not for "carry straight on"). */
    // ---- slip roads: where the route leaves the main road for a slip road that ends at the next turn ----
    private var splitFor = -1.0
    private var splitAt: Double? = null
    private var splitDone = false
    private var splitAskAt = 0L
    /** The slip road leaves to the left (true) or right. */
    private var splitLeft = true

    /**
     * Where the slip road leading to step [k] splits off the main road (a distance along the route), when that step is a turn at the
     * far end of a slip road and no step of its own covers leaving the main road. Read from the map's road types (a "link" road is
     * a slip road) along the route, looking back from the turn. Null when it isn't one, or the map hasn't shown it yet (asked again
     * every 2 seconds while the turn is within a kilometre).
     */
    private fun slipSplit(r: Route, k: Int, cur: Step, progress: Double, steps: List<Step>): Double? {
        if (splitFor != cur.off) { splitFor = cur.off; splitAt = null; splitDone = false }
        if (splitDone) return splitAt
        val m = cur.maneuver.uppercase()
        if (m.startsWith("ARRIVE") || m.startsWith("ROUNDABOUT") || m.contains("EXIT") || m.contains("RAMP") || m.startsWith("DEPART")) { splitDone = true; return null }
        val d = cur.off - progress
        if (d > 1000.0) return null
        // too late to matter once you're nearly there
        if (d < 120.0) { splitDone = true; return null }
        val now = android.os.SystemClock.uptimeMillis()
        if (now - splitAskAt < 2000L) return null
        splitAskAt = now
        fun cls(off: Double): String? {
            val (p, b) = pointAt(r, off)
            return try { map.roadAt(p, b, maxDistance = 8.0, headingTolerance = 30.0)?.cls } catch (e: Throwable) { null }
        }
        // just before the turn the route has to be on a slip road; if the map says it isn't, it's an ordinary turn
        val last = cls(cur.off - 25.0) ?: return null
        if (!last.endsWith("_link")) { splitDone = true; return null }
        val prevOff = steps.getOrNull(k - 1)?.off ?: 0.0
        val stopAt = max(prevOff + 5.0, max(progress - 50.0, cur.off - 700.0))
        var o = cur.off - 25.0
        var start: Double? = null
        while (o - 10.0 > stopAt) {
            o -= 10.0
            val c = cls(o) ?: return null   // (not on the map yet: asked again shortly)
            if (!c.endsWith("_link")) { start = o + 10.0; break }
        }
        // no main road found before the turn (or a step of its own already covers it): nothing to change
        if (start == null || cur.off - start < 60.0) { splitDone = true; return null }
        // which side it leaves to: the route's direction just before the split against just after it
        val b0 = pointAt(r, max(0.0, start - 30.0)).second
        val b1 = pointAt(r, min(r.len, start + 40.0)).second
        splitLeft = ((b1 - b0 + 540.0) % 360.0) - 180.0 < 0.0
        splitAt = start; splitDone = true
        return start
    }

    private fun updateTurnArrow(r: Route, k: Int, cur: Step, d: Double, arriving: Boolean, sk: String) {
        val m = cur.maneuver.uppercase()
        // (not where the lane is drawn green round this turn: that shows the way, and the white arrow covered most of it)
        val wanted = prefs.b(PreferenceKeys.TURNARROWS, true) && !previewing && !arriving && d < 700.0 && greenFor != cur.off &&
            !(m == "STRAIGHT" || m == "FOLLOW" || m.startsWith("DEPART"))
        // (redrawn when the lane offset changes, so the arrow always carries on from the route line in your lane)
        // (the road's number goes with it, desko1973 #819: found a little later for some roads, so it's part of what's checked)
        val ref = if (wanted) TurnRef.of(cur.ref.ifBlank { mapRef(cur, sk, r, d) }, cur.street, detectedCountry == "GB") else ""
        val key = if (wanted) ((System.identityHashCode(r) * 31 + k) * 31 + System.identityHashCode(laneLatAt)) * 31 + ref.hashCode() + System.identityHashCode(roadLine) else -1
        if (key == turnArrowKey) return
        turnArrowKey = key
        if (!wanted) { map.setTurnArrow(emptyList()); return }
        // a roundabout needs a longer arrow (round to the exit); a plain turn a short one
        val back = 38.0
        var fwd = if (m.startsWith("ROUNDABOUT")) 70.0 else 30.0
        // (on a big one, on until the route is heading the way it leaves: 70 m stopped short of the exit, #832)
        if (m.startsWith("ROUNDABOUT") && cur.rbOut >= 0.0) fwd = max(fwd, Geo.roundLength(cur.off, r.len, cur.rbOut) { pointAt(r, it).second })
        val pts = ArrayList<LL>()
        var o = max(0.0, cur.off - back)
        val end = min(r.len, cur.off + fwd)
        val lat = laneLatAt
        fun at(off: Double): LL {
            val (p, brg) = drawAt(r, off)
            val l = lat?.invoke(off) ?: 0.0
            if (Math.abs(l) < 0.01) return p
            val rad = Math.toRadians(brg + 90.0)
            return LL(p.lat + l * Math.cos(rad) / 111320.0, p.lon + l * Math.sin(rad) / (111320.0 * Math.cos(Math.toRadians(p.lat))))
        }
        while (o < end) { pts += at(o); o += 4.0 }
        pts += at(end)
        map.setTurnArrow(pts, ref)
    }

    /** The hazard radar: everything in the next two miles (1 km or half a mile at town speeds), nearest first. Only republished when what you would see changes. */
    private fun updateRadar(r: Route, progress: Double, pl: Placed) {
        if (bendsFor !== r) {
            bendsFor = r; bends = emptyList()
            scope.launch { val b = withContext(Dispatchers.Default) { try { routeBends(r) } catch (e: Exception) { emptyList() } }; if (bendsFor === r) bends = b }
        }
        radarNear = RouteExtras.nearRadar(radarNear, fix?.speed ?: 0.0)
        val reach = RouteExtras.radarReach(radarNear, imperial)
        val out = ArrayList<RadarItem>()
        fun add(kind: String, off: Double, label: String) { val d = off - progress; if (d in -5.0..reach) out += RadarItem(kind, max(0.0, d), label) }
        if (camerasOn()) for ((_, off) in routeCams) add("camera", off, "Speed camera")
        for ((inc, off, _) in incMatches) add(if (inc.cat.contains("work", true)) "works" else "incident", off, incidentLabel(inc))
        if (prefs.b(PreferenceKeys.AVGZONES, true)) for (a in pl.avg) add("avg", a.start, "Average speed check")
        val school = RouteExtras.schoolTime(System.currentTimeMillis())
        for (h in pl.hz) when (h.poi.kind) {
            "bump" -> if (prefs.b(PreferenceKeys.BUMPS, true)) add("bump", h.off, "Speed bump")
            "school" -> if (prefs.b(PreferenceKeys.SCHOOLS, true)) add("school", h.off, if (school) "School · school run" else "School")
            // (with Zebra crossings switched off in Settings › On the map, they leave the radar too: joel941703)
            "crossing" -> if (prefs.b("zebras", true)) add("crossing", h.off, "Crossing")
            "rail" -> if (prefs.b(PreferenceKeys.RAILFORD, true)) add("rail", h.off, "Level crossing")
            "ford" -> if (prefs.b(PreferenceKeys.RAILFORD, true)) add("ford", h.off, "Ford")
        }
        for ((o, dir) in bends) add("bend", o, if (dir < 0) "Bend left" else "Bend right")
        out.sortBy { it.dist }
        val shown = out.take(14)
        var sig = shown.size
        for (e in shown) sig = sig * 31 + e.kind.hashCode() + (e.dist / 40.0).toInt()
        if (sig != radarSig) { radarSig = sig; radar = shown }
    }

    private val refRx = Regex("\\b([MAB][0-9]{1,4}(?:\\(M\\))?)\\b")

    /** Road numbers on a sign ("A34", "M3"). */
    private fun signRefs(sign: String): List<String> = refRx.findAll(sign).map { it.groupValues[1] }.distinct().toList()

    /** Place names on a sign, without the road numbers ("Winchester", "Basingstoke"). */
    private fun signDests(sign: String): List<String> =
        sameNamesOnce(sign.split(',', '/', ';', '|').map { refRx.replace(it, "").replace(Regex("[()]"), "").trim() }.filter { it.length >= 3 && it.any { ch -> ch.isLetter() } })

    /**
     * The same name once: a sign can list "Josep Street", "Josep Street" and "Jose Street" (the same road in two spellings), and all
     * three were spoken. Names that match when case, accents and spacing are ignored, or that differ by a letter or two, count as the
     * same; the first is kept. ("Southampton" and "Southampton Airport" are different places: one beginning with the other isn't enough.)
     */
    private fun sameNamesOnce(names: List<String>): List<String> {
        fun key(s: String) = java.text.Normalizer.normalize(s, java.text.Normalizer.Form.NFD).replace(Regex("\\p{M}+"), "").lowercase().replace(Regex("[^\\p{L}\\p{N}]+"), " ").trim()
        fun close(a: String, b: String): Boolean {
            if (a == b) return true
            if (a.length < 5 || b.length < 5 || Math.abs(a.length - b.length) > 2) return false
            // (at most two letters different)
            val d = Array(a.length + 1) { IntArray(b.length + 1) }
            for (i in 0..a.length) d[i][0] = i
            for (j in 0..b.length) d[0][j] = j
            for (i in 1..a.length) for (j in 1..b.length) d[i][j] = minOf(d[i - 1][j] + 1, d[i][j - 1] + 1, d[i - 1][j - 1] + (if (a[i - 1] == b[j - 1]) 0 else 1))
            return d[a.length][b.length] <= 2
        }
        val out = ArrayList<String>(); val keys = ArrayList<String>()
        for (n in names) { val k = key(n); if (k.isEmpty() || keys.any { close(it, k) }) continue; out += n; keys += k }
        return out
    }

    /** "take junction 9 towards Winchester, then keep left for the A34", from the route's step and sign data. */
    /**
     * What's at the turn ahead, for "At the traffic lights, turn right" (GitHub request): 1 the lights (the only set between here and
     * the turn), 2 the second set of lights, 3 a stop sign, 0 nothing to name (or too many lights on the way to be clear, when the
     * distance is said as before). The lights are the ones found on the route from OpenStreetMap, or Mapbox's own marks on its routes.
     */
    private var mapRefKey = ""
    private var mapRefVal = ""
    /**
     * In Norway: the number of the road you turn into, from the map's roads, when the route gives only its name (local roads there have
     * four-digit numbers the route leaves out, #819). Looked for every 20 m or so on the way in, until it's found.
     */
    private fun mapRef(cur: Step, sk: String, r: Route, d: Double): String {
        if (d > 600.0 || cur.street.isBlank()) return ""
        val turnKey = "$sk|${cur.off}|${cur.street}|"
        if (mapRefVal.isNotEmpty() && mapRefKey.startsWith(turnKey)) return mapRefVal
        val key = turnKey + (d / 20).toInt()
        if (key == mapRefKey) return ""
        mapRefKey = key
        val at = pointAt(r, cur.off + 15.0).first
        mapRefVal = if (Overpass.countryHere(at) == "NO") Overpass.refOf(cur.street, at) else ""
        return mapRefVal
    }

    private fun landmarkAt(r: Route, cur: Step, progress: Double): Int {
        if (!prefs.b(PreferenceKeys.LANDMARK_DIRS, true)) return 0
        val m = cur.maneuver.uppercase()
        // only plain turns at a junction: roundabouts already say so, and motorway exits, slip roads and "keep" have no lights to name
        if (m.startsWith("ROUNDABOUT") || m.startsWith("ARRIVE") || m.startsWith("DEPART") || m.contains("EXIT") || m.contains("RAMP") ||
            m.contains("MOTORWAY") || m.contains("FREEWAY") || m.contains("HIGHWAY") || m.startsWith("KEEP") || m == "STRAIGHT" || m == "FOLLOW" ||
            m.contains("FERRY") || m.contains("PARALLEL") || m.contains("MAIN_ROAD")) return 0
        val offs = if (lightRoute === r) lightOffs else DoubleArray(0)
        // the sets of lights from here to the turn (lights within 60 m of each other are one junction)
        var sets = 0; var last = -1e9
        for (o in offs) {
            if (o <= progress + 5.0) continue
            if (o > cur.off + 25.0) break
            if (o - last > 60.0) sets++
            last = o
        }
        val atTurn = sets > 0 && last >= cur.off - 35.0
        return when {
            atTurn && sets == 1 -> 1
            atTurn && sets == 2 -> 2
            sets > 0 -> 0
            // none found from OpenStreetMap here: Mapbox's own marks, when it shows lights at the turn and none on the way to it
            cur.lights && cur.lightsBefore == 0 -> 1
            cur.stopSign && cur.lightsBefore == 0 -> 3
            else -> 0
        }
    }
    private var lmKey = ""
    private var lmVal = 0

    private fun smartPhrase(cur: Step, nxt: Step?, word: String, tail: String, brief: Boolean = false): String {
        if (brief) {
            // (just the move, with the junction or exit number where there is one)
            val m0 = cur.maneuver.uppercase()
            val exitLike0 = m0.contains("EXIT") || m0.contains("KEEP") || m0.contains("BEAR") || m0.contains("RAMP")
            val jw = if (detectedCountry.ifBlank { "GB" }.uppercase() in setOf("GB", "IE", "IM", "JE", "GG")) "junction" else "exit"
            return if (cur.exitNo.isNotBlank() && exitLike0 && prefs.b(PreferenceKeys.SMARTVOICE, true)) L.t("take $jw {0}", cur.exitNo) else word
        }
        if (!prefs.b(PreferenceKeys.SMARTVOICE, true)) return word + tail
        val sayRoads = prefs.b(PreferenceKeys.VOICE_ROADS, true)
        val m = cur.maneuver.uppercase()
        val exitLike = m.contains("EXIT") || m.contains("KEEP") || m.contains("BEAR") || m.contains("RAMP")
        // "junction 9" is how it's said in the UK and Ireland; everywhere else it's "exit 9"
        val jWord = if (detectedCountry.ifBlank { "GB" }.uppercase() in setOf("GB", "IE", "IM", "JE", "GG")) "junction" else "exit"
        var main = if (cur.exitNo.isNotBlank() && exitLike) L.t("take $jWord {0}", cur.exitNo) else word
        val dests = signDests(cur.sign)
        val refs = signRefs(cur.sign)
        main += when {
            !sayRoads -> tail
            dests.isNotEmpty() -> (if (refs.isNotEmpty() && cur.exitNo.isNotBlank()) L.t(" for the {0}", refs[0]) else "") + L.t(" towards {0}", dests.take(2).joinToString(L.t(" and ")))
            refs.isNotEmpty() && exitLike -> L.t(" for the {0}", refs[0])
            else -> tail
        }
        // "then …" only when the next move really follows straight after (about 10 seconds on, at least 200 m, at most 450 m): it was
        // added whenever the next turn was within 450 m, so a roundabout well after the turn was announced again and again
        val thenWithin = (p0Speed() * 10.0).coerceIn(200.0, 450.0)
        if (nxt != null && nxt.off - cur.off in 1.0..thenWithin && !nxt.maneuver.uppercase().startsWith("ARRIVE")) {
            val target = signRefs(nxt.sign).firstOrNull() ?: nxt.street
            val forWhat = when {
                target.isBlank() || !sayRoads -> ""
                refRx.matches(target) -> L.t(" for the {0}", target)
                else -> L.t(" onto {0}", target)
            }
            main += ThenTurn.followUp(nxt.maneuver, Geo.maneuverText(nxt.maneuver, nxt.roundExit), forWhat, spoken = true)
        }
        return main
    }

    /** Counts the roads driven on this trip into the familiar-roads list (kept to the 300 most driven). */
    private fun flushRoads() {
        if (tripRoads.isEmpty()) return
        if (simMode != 0) { tripRoads.clear(); return }   // the demo drive doesn't count
        for (r in tripRoads) roadFam[r] = (roadFam[r] ?: 0) + 1
        tripRoads.clear()
        val top = roadFam.entries.sortedByDescending { it.value }.take(300)
        val o = org.json.JSONObject()
        for ((k, v) in top) o.put(k, v)
        prefs.put(PreferenceKeys.ROADFAM, o.toString())
    }

    /** The arrival moment: the camera swoops down to the destination, and the nearest car park is looked up. */
    private fun arrivalMoment(a: ArrivalInfo) {
        arrivalParking = null
        val place = a.place ?: return
        val d = place.pos
        arrivalPlaceLoop(a, place.pinPos)
        if (prefs.b(PreferenceKeys.ARRIVALFX, true)) {
            following = false
            recentreToken++
            map.cameraTo(place.pinPos, fix?.heading ?: map.cameraNow()?.get(2), 58.0, 17.4, 2600, 0.25)
        }
        if (simMode != 0) return
        scope.launch {
            val list = kotlinx.coroutines.withTimeoutOrNull(15_000L) {
                withContext(Dispatchers.IO) {
                    try { if (hasOnline && online()) netPoiNearby("parking", d, 700) else osmNearby("parking", d, 700) }
                    catch (e: Exception) { try { osmNearby("parking", d, 700) } catch (e2: Exception) { emptyList() } }
                }
            }
            if (arrival === a) arrivalParking = list?.minByOrNull { Geo.dist(d, it.place.pos) }?.let { it.copy(dist = Geo.dist(d, it.place.pos)) }
        }
    }

    /**
     * While the arrival card is up: your destination's building stays lit, its entrance (the side of it nearest where you pulled up)
     * gets a marker, and a dotted walk runs from the suggested car park to it. Cleared with the card.
     */
    private fun arrivalPlaceLoop(a: ArrivalInfo, d: LL) {
        val from = fix?.pos
        scope.launch {
            while (arrival === a) {
                if (prefs.b(PreferenceKeys.ARRIVAL_PLACE, true)) map.showArrivalPlace(d, from, arrivalParking?.place?.pos)
                delay(1000)
            }
            map.showArrivalPlace(null, null, null)
        }
    }

    /** Closes the arrival card and goes back to following the car. */
    fun dismissArrival() {
        arrival = null; arrivalParking = null; finishedDrive = null; walkOn = null; exactSpot = null
        if (route == null) {
            // The arrival camera deliberately leaves the locator at the destination view. The route glide can
            // still hold its last route-projected point when the route ends, so rebuild every position anchor
            // from the latest GPS fix before following again. Do not reuse the cached fix through onPosition:
            // it is the same object, so its normal new-fix path will not refresh these anchors.
            val latest = fix
            if (latest != null) {
                val heading = if (latest.speed > 2.5) latest.heading else goodHead ?: latest.heading
                gPos = latest.pos
                gHead = heading
                gSpeed = 0.0
                gProg = 0.0
                glideRoute = null
                glideOnRoute = false
                mAt = android.os.SystemClock.elapsedRealtime()
                mProg = 0.0
                mSpeed = 0.0
                mPos = latest.pos; mAhead = null
                mHead = heading
                camReady = false
                camCatchUp = false
                camTargetAt = 0L
                lastCamSet = null
                map.setMe(latest.pos, heading, 0)
            }
            // Always return the map to the actual last-known GPS position, even if the arrival
            // camera had already left following enabled (for example when the arrival effect is off).
            recenter()
        }
    }

    /** "left" or "right" for the side of the road the destination is on, from the route's own instruction or from where the pin is. */
    /** Which side of the road the destination is on ("left", "right" or "" when not known), for the trip sheet as you arrive. */
    fun destSide(): String = try { route?.let { r -> r.steps.lastOrNull()?.let { arrivalSide(r, it.maneuver) } }.orEmpty() } catch (e: Exception) { "" }

    private fun arrivalSide(r: Route, maneuver: String): String {
        val m = maneuver.uppercase()
        val said = if (m.endsWith("LEFT")) "left" else if (m.endsWith("RIGHT")) "right" else ""
        // worked out from where the place itself is against the way you drive the last stretch of road, which is trusted over the
        // route service's own left / right when it's clear-cut (the service's could be the wrong way round: "on the right" for an
        // office on the left). The service's is used when the place is too close to the road, or almost straight ahead, to tell
        val d = dest?.pos ?: return said
        if (r.pts.size < 2) return said
        // the direction over the last 25 m or so (a single last segment can be a stub of a metre or two)
        val (a, _) = pointAt(r, max(0.0, r.len - 25.0))
        return ArrivalSide.of(a, r.pts.last(), ArrivalSide.houseAt(d)).ifEmpty { said }
    }

    // ---- arrive by ----
    /** The service's time to leave, moved for how fast you usually drive. */
    private fun atMyPace(leave: Long, arriveMs: Long, from: LL, to: LL, r: Route?): Long =
        if (paceOn()) YourPace.leaveBy(ctx, leave, arriveMs, r?.len ?: (Geo.dist(from, to) * 1.3)) else leave

    /** Works out when to leave the chosen destination's route to arrive at [arriveMs], and reminds you when it is time. */
    fun planArriveBy(arriveMs: Long) {
        val d = dest ?: return
        if (!keepable(d, via)) return
        val from = fix?.pos ?: map.center() ?: return
        val r = route
        val viaPts = routeVia()
        val dKept = HereSearch.keep(d) ?: return
        val viaNow = HereSearch.keep(via) ?: return; val road = route?.let { com.headunit.launcher.ui.viaOf(it) }.orEmpty()
        scope.launch {
            val leave = withContext(Dispatchers.IO) {
                try { if (hasKey && online()) TomTomRest.departureFor(apiKey, from, d.pos, viaPts, arriveMs)?.let { atMyPace(it, arriveMs, from, d.pos, r) } else null } catch (e: Exception) { null }
            } ?: (arriveMs - ((r?.time ?: 1800.0) * 1000).toLong() - 5 * 60_000L)
            syncPlanned()
            putPlanned(plannedTrips + PlannedTrip(dKept, arriveMs, leave, viaNow, road, id = System.currentTimeMillis()))
            // back to the map, where the planned card shows the leave time
            if (previewing) endRoute()
            val f = Clock.format()
            toast(if (leave <= System.currentTimeMillis()) L.t("Leave now to arrive by {0}", f.format(Date(arriveMs))) else L.t("Leave by {0} to arrive by {1}. I'll remind you.", f.format(Date(leave)), f.format(Date(arriveMs))), 5000)
            watchPlanned()
        }
    }

    /** "Schedule route", for a trip planned from somewhere else (or for later): kept with its stops and road until [leaveMs]. */
    fun schedulePlanned(leaveMs: Long) {
        val d = dest ?: return
        if (!keepable(d, via)) return
        syncPlanned()
        putPlanned(plannedTrips + PlannedTrip(HereSearch.keep(d) ?: return, 0L, leaveMs, HereSearch.keep(via) ?: return, route?.let { com.headunit.launcher.ui.viaOf(it) }.orEmpty(), startFrom?.name.orEmpty(), System.currentTimeMillis()))
        if (previewing) endRoute()
        clearStartFrom()
        toast(L.t("Planned for {0}. I'll remind you.", PlannedReminder.time(leaveMs)), 4000)
        watchPlanned()
    }

    /** "Save without a time": among your saved routes, and back to the map. */
    fun savePlan() {
        if (!routeIsSaved()) toggleSaveRoute() else toast(L.t("Route saved: {0}", dest?.name ?: ""), 2500)
        if (previewing) endRoute()
        clearStartFrom()
    }

    /** "Save for later" on the route page (#867). An address that can't be kept stays on the page, with why. */
    fun saveForLater() { if (keepable(dest, via)) savePlan() }

    fun cancelPlanned(p: PlannedTrip) {
        syncPlanned()
        putPlanned(plannedTrips.filter { it.id != p.id })
        PlannedReminder.hide(ctx, p.id)
    }

    /** The trips as last kept: the other screen (phone or car) may have added or cancelled one. */
    private fun syncPlanned() {
        val raw = prefs.s(PreferenceKeys.PLANNED, "")
        if (raw == plannedRaw) return
        plannedRaw = raw; plannedTrips = PlannedReminder.readAll(raw)
        plannedDue = plannedDue.filter { d -> plannedTrips.any { it.id == d } }
    }

    /** The planned trips changed: kept, the next one's reminder set, and any question about one that's gone taken away. */
    private fun putPlanned(list: List<PlannedTrip>) {
        plannedTrips = list.sortedBy { it.leaveBy }
        plannedDue = plannedDue.filter { d -> list.any { it.id == d } }
        plannedRaw = PlannedReminder.writeAll(plannedTrips)
        prefs.put(PreferenceKeys.PLANNED, plannedRaw)
        PlannedReminder.arm(ctx, prefs, plannedTrips)
    }
    private var plannedRaw = prefs.s(PreferenceKeys.PLANNED, "")

    /** Starts a planned trip now: its route choice, from where you are, with its stops and the way picked. */
    fun startPlanned(p: PlannedTrip) {
        cancelPlanned(p)
        clearStartFrom()
        if (p.stops.isEmpty() && p.road.isBlank()) startRoute(p.dest)
        else { via = p.stops; startRoute(p.dest, keepVia = true, preferVia = p.road) }
    }

    /** Checks the planned trips twice a minute: refreshes "arrive by" leave times with live traffic half an hour before, and gives the reminders. */
    private fun watchPlanned() {
        if (plannedJob?.isActive == true) return
        plannedJob = scope.launch {
            val warned0 = HashSet<Long>(); val refreshed = HashSet<Long>(); val warned10 = HashSet<Long>(); val seen = HashSet<Long>()
            while (true) {
                // (one added, cancelled or started on the other screen)
                syncPlanned()
                val now = System.currentTimeMillis()
                if (plannedTrips.any { now > it.until }) putPlanned(plannedTrips.filter { now <= it.until })
                if (plannedTrips.isEmpty()) break
                for (p in plannedTrips) if (!p.scheduled && p.id !in refreshed && now > p.leaveBy - 35 * 60_000L && hasKey && online()) {
                    refreshed += p.id
                    val from = fix?.pos ?: continue
                    val l = withContext(Dispatchers.IO) { try { TomTomRest.departureFor(apiKey, from, p.dest.pos, p.stops.map { it.pos }, p.arriveBy)?.let { atMyPace(it, p.arriveBy, from, p.dest.pos, null) } } catch (e: Exception) { null } }
                    if (l != null && plannedTrips.any { it.id == p.id })
                        putPlanned(plannedTrips.map { if (it.id == p.id) PlannedTrip(p.dest, p.arriveBy, l, p.stops, p.road, p.from, p.id) else it })
                }
                val busyDriving = route != null && !previewing || plannedOpening
                for (cur in plannedTrips) {
                    // (planned for a few minutes from now: "leave in 10 minutes" would be wrong)
                    if (seen.add(cur.id) && cur.leaveBy - now < 9 * 60_000L) warned10 += cur.id
                    if (!busyDriving && now >= cur.leaveBy - 10 * 60_000L && now < cur.leaveBy && warned10.add(cur.id)) {
                        raiseAlert("plan", L.t("Leave in 10 minutes for {0}", cur.dest.name), 7000)
                        speak(L.voiced { L.t("Leave in about 10 minutes for {0}", cur.dest.name) }, true)
                    }
                    if (!busyDriving && now >= cur.leaveBy && warned0.add(cur.id)) {
                        chime(android.media.ToneGenerator.TONE_PROP_PROMPT)
                        raiseAlert("plan", L.t("Time to leave for {0}", cur.dest.name), 8000)
                        speak(L.voiced { L.t("It's time to leave for {0}", cur.dest.name) }, true)
                        if (cur.scheduled && !isCar) { plannedDue = plannedDue + cur.id; if (!appVisible) PlannedReminder.show(ctx, cur) }
                    }
                }
                delay(30_000)
            }
        }
    }

    // ---- smart fuel stop ----
    /** On a long trip, finds a good place to fill up around the middle of the route: the cheapest (with Fuel Finder) or the quickest detour. */
    // ---- electric cars: battery estimate ----
    val isEv: Boolean get() = prefs.s(PreferenceKeys.FUEL_TYPE, "E10") == "EV"
    /** Settings › Routes › Eco routes: the most economical route is offered too. */
    val ecoOn: Boolean get() = prefs.b(PreferenceKeys.ROUTE_ECO, false)
    /** The trip was planned with Eco routes on. */
    private var ecoPlanned = false
    /** The kind of trip being driven ([EcoPolicy.trip]): kept for the whole trip, also over a stretch planned offline, where no route is the eco one. */
    @Volatile private var ecoTrip: Boolean? = null
    /** The same, of the trip being driven when the app was restarted. */
    private var ecoBefore: Boolean? = null
    /** Every route of the last plan, before the choice is made of them: late battery figures can bring one back. */
    private var ecoChoice: List<Route> = emptyList()
    /** The route on the route choice was tapped (or is the one driven before), not just the first. */
    private var routePicked = false
    private fun loadEcoBefore() {
        try { val o = org.json.JSONObject(prefs.s(PreferenceKeys.RESUME, "{}")); ecoBefore = if (o.has("eco")) o.optBoolean("eco") else null } catch (e: Exception) { }
    }
    private fun ecoAlso() = if (ecoOn) TomTomRest.Eco.ALSO else TomTomRest.Eco.NO
    /** Rerouting and fresh traffic stay on the eco route when that's the one being driven. */
    private fun ecoOnly(eco: Boolean) = if (eco) TomTomRest.Eco.ONLY else TomTomRest.Eco.NO
    /** An electric car whose battery use has been learned from its drives (the trip card says so). */
    val evHasLearned: Boolean get() = isEv && prefs.s(PreferenceKeys.EV_SAMPLES, "").isNotEmpty()
    /** Usable battery (kWh), from Settings > Fuel (60 if not set). */
    internal fun evBatteryKwh(): Double = (prefs.s(PreferenceKeys.EV_BATTERY_KWH, "").toDoubleOrNull() ?: 60.0).coerceIn(10.0, 200.0)
    /** kWh used per km: from the efficiency in Settings > Fuel (miles per kWh), or a typical 0.18. */
    internal fun evKwhPerKm(): Double = prefs.s(PreferenceKeys.EVMPK, "").toDoubleOrNull()?.takeIf { it in 1.0..8.0 }?.let { 1.0 / (it * 1.609344) } ?: 0.18
    /** Roughly how much battery (%) you'll arrive with: the charge you set before the trip, less what's been driven and what's left. */
    /** The battery estimate for the trip card, or null when it's switched off (Settings > Fuel). */
    fun evCardPct(): Int? = if (evLevelKnown && prefs.b(PreferenceKeys.EV_PCT_CARD, true)) evArrivalPct() else null
    fun evArrivalPct(): Int? {
        if (!isEv) return null
        val e = eta ?: return null
        val start = evNowPct().coerceIn(1, 100)
        // (the car's live battery level already has what's been driven taken off)
        val driven = if (CarData.soc == null && navStartMs > 0) max(0.0, tripDist - navStartDist) else 0.0
        // the route's own battery use (speed, cold, hills) once it's worked out; until then the flat figure
        val r = route
        val kwh = r?.let { rt -> evCum?.takeIf { evPlanFor === rt && evLen(rt) > 0.0 }?.let { pl ->
            val len = evLen(rt)
            // what's left, plus what's been driven on this route (its own modelled use), plus any earlier driving (before a reroute) at the route's average
            val at = (rt.len - e.dist).coerceIn(0.0, len) // (the remaining distance is on the route's own length scale)
            EvModel.between(pl, len, at, len) + EvModel.at(pl, len, min(at, driven)) + max(0.0, driven - at) / 1000.0 * pl.last() / (len / 1000.0)
        } } ?: ((driven + e.dist) / 1000.0 * evKwhPerKm())
        val usedPct = kwh / evBatteryKwh() * 100.0
        return Math.round(start - usedPct).toInt().coerceIn(-50, 100)
    }

    /** The battery each route on the route choice takes (kWh): empty until it's worked out, and for a car that isn't electric. */
    var evUse by mutableStateOf<Map<Route, Double>>(emptyMap())
        private set
    private var evUseJob: Job? = null

    /** Whether the route cards have a battery line (Settings › Fuel › Battery estimate on the trip card). */
    val evOnCards: Boolean get() = isEv && prefs.b(PreferenceKeys.EV_PCT_CARD, true)

    /** Percent of the battery [r] takes, or null when it isn't known (yet) or isn't shown. */
    internal fun evUsePct(r: Route): Int? = if (evOnCards) evUse[r]?.let { EvText.pct(it, evBatteryKwh()) } else null

    /** "−34%", what [r] takes of the battery, for beside its distance; "…" while it's being worked out, null when it isn't shown. */
    internal fun evUseText(r: Route): String? = if (evOnCards) evUsePct(r)?.let { "−$it%" } ?: "…" else null

    /** What you'd arrive with and its tint ([EvText.arrive]); "…" while it's being worked out, null when the battery's level isn't known. */
    internal fun evArriveLine(r: Route): Pair<String, Int>? {
        if (!evOnCards || !evLevelKnown) return null
        return EvText.arrive(evNowPct() - (evUsePct(r) ?: return "…" to 0), prefs.i(PreferenceKeys.EV_MIN_ARRIVE, 20))
    }

    /** The heights along each of [rs], one route after another, or null when any of them can't be had: with hills on some and not on others they couldn't be compared. */
    private fun CoroutineScope.evHeightsAll(rs: List<Route>): kotlinx.coroutines.Deferred<List<DoubleArray?>?> = async(Dispatchers.IO) {
        try {
            val fetch = online()
            // (the last first: the first one's are being looked up for the trip's own estimate, and are kept by the time it's their turn)
            rs.asReversed().map { r ->
                if (!isActive) return@async null
                if (r.len <= 3000.0) null else evHeightsOf?.takeIf { it.first === r }?.second
                    ?: EvModel.heights(EvModel.samplePoints(r.pts, r.cum, evLen(r)), fetch)?.also { MapLibreEngine.hillsUsed = true } ?: return@async null
            }.asReversed()
        } catch (e: Exception) { if (e is kotlinx.coroutines.CancellationException) throw e; null }
    }

    private suspend fun evKwh(rs: List<Route>, heights: List<DoubleArray?>?): Map<Route, Double> = withContext(Dispatchers.Default) {
        val p = EvModel.params(prefs.s(PreferenceKeys.EV_SAMPLES, ""), evKwhPerKm(), evBatteryKwh())
        val temp = Weather.shared?.tempC
        rs.withIndex().associate { (i, r) -> r to EvModel.plan(r.cum, r.segmentTimes, evLen(r), r.time, heights?.get(i), temp, p).last() }
    }

    /** The battery each of [rs] takes, to compare them while driving: without the hills when those take longer than 4 s. */
    private suspend fun evCompare(rs: List<Route>): Map<Route, Double> {
        if (!isEv) return emptyMap()
        val job = scope.evHeightsAll(rs)
        return evKwh(rs, kotlinx.coroutines.withTimeoutOrNull(4000) { job.await() })
    }

    private fun evDiff(kwh: Map<Route, Double>, r: Route, yours: Route): Int? {
        // (each rounded first, as on the route choice, so both say the same)
        return EvText.pct(kwh[r] ?: return null, evBatteryKwh()) - EvText.pct(kwh[yours] ?: return null, evBatteryKwh())
    }

    /**
     * Works out [evUse] for the routes just planned ([plan]). With an eco route among them that isn't the quickest it waits for the figures (4 s at
     * most), as they say whether that one is offered at all, and first; and they're worked out again once late hills or the temperature are in.
     */
    private suspend fun evUseStart(rs: List<Route>, plan: Long) {
        evUseJob?.cancel(); evUse = emptyMap()
        if (!isEv) return
        val job = scope.evHeightsAll(rs)
        // (the weather is fetched only with the weather effects on)
        val wx = prefs.b(PreferenceKeys.RAIN_EFFECTS, DeviceClass.strong()) && online()
        var temp = false
        var hills: List<DoubleArray?>? = null
        suspend fun first() {
            kotlinx.coroutines.withTimeoutOrNull(4000) { job.await(); while (wx && Weather.shared == null) delay(100) }
            temp = Weather.shared != null
            hills = if (job.isCompleted) job.await() else null
            val kwh = evKwh(rs, hills)
            if (plan == planGen) evUse = kwh
        }
        val wait = rs.any { it.eco || it.ecoSame } && rs.minByOrNull { it.time }?.let { it.eco || it.ecoSame } != true
        if (wait) first()
        if (plan != planGen) return
        evUseJob = scope.launch {
            if (!wait) first()
            if (hills == null) job.await()?.let { hills = it; evUse = evKwh(rs, it); ecoCheck() }
            if (!temp && kotlinx.coroutines.withTimeoutOrNull(30_000) { while (Weather.shared == null) delay(1000) } != null) { evUse = evKwh(rs, hills); ecoCheck() }
        }
    }

    /** The late figures say something else about the eco route (offered or not, first or not): the route choice follows (never a trip under way). */
    private fun ecoCheck() {
        if (!previewing) return
        val now = EcoPolicy.first(EcoPolicy.three(EcoPolicy.worth(ecoChoice, evUse, evBatteryKwh())), evUse, evBatteryKwh())
        if (now == routes) return
        // (one that was tapped stays, and so does the choice when it would no longer be in it)
        val on = if (routePicked) now.indexOf(routes.getOrNull(active)) else 0
        if (on < 0) return
        routes = now
        selectRoute(on, byDriver = false)
    }

    /** The length the battery plan is laid out on: the distance of the route's last point, which is what route progress is measured in. */
    private fun evLen(r: Route): Double = r.cum.lastOrNull()?.takeIf { it > 0.0 } ?: r.len

    /** The route [evCum] is for, and the battery use along it ([EvModel.plan]: speed, cold and hills; null while it's being worked out). */
    @Volatile private var evPlanFor: Route? = null
    @Volatile private var evCum: DoubleArray? = null
    @Volatile private var evJob: kotlinx.coroutines.Deferred<DoubleArray?>? = null
    /** The heights along [evPlanFor] (kept so working the plan out again, once the weather is known, doesn't ask again) and whether the plan knew the temperature. */
    @Volatile private var evHeightsOf: Pair<Route, DoubleArray?>? = null
    @Volatile private var evPlanHadTemp = false
    @Volatile private var evPlanGen = 0
    @Volatile private var evHeightsTriedAt = 0L

    /** Starts working out [r]'s battery use, once per route (again once the temperature is known), off the main thread (the heights come from elevation tiles, fetched when online). */
    private fun evPlanStart(r: Route): kotlinx.coroutines.Deferred<DoubleArray?> {
        // (a plan still being worked out is reused; only a finished one that lacked the temperature is done again)
        // (a finished plan that has no heights, because the lookup failed, is tried again once a minute while there's a connection)
        val noHeights = { r.len > 3000.0 && evHeightsOf?.first !== r && System.currentTimeMillis() - evHeightsTriedAt > 60_000L && online() }
        evJob?.takeIf { evPlanFor === r && (it.isActive || ((evPlanHadTemp || Weather.shared == null) && !noHeights())) }?.let { return it }
        if (evPlanFor !== r) { evPlanFor = r; evCum = null; evPlanHadTemp = false }
        val gen = ++evPlanGen
        val job = scope.async(Dispatchers.Default) {
            try {
                val p = EvModel.params(prefs.s(PreferenceKeys.EV_SAMPLES, ""), evKwhPerKm(), evBatteryKwh())
                // (under 3 km hills make no difference to speak of, so no lookup)
                val have = evHeightsOf?.takeIf { it.first === r }
                val h = if (have != null) have.second else if (r.len > 3000.0) {
                    // (offline, only elevation tiles already kept on the device are used)
                    val fetch = online()
                    if (fetch) evHeightsTriedAt = System.currentTimeMillis()
                    // (only heights that came back are kept; a failure is tried again later)
                    withContext(Dispatchers.IO) { EvModel.heights(EvModel.samplePoints(r.pts, r.cum, evLen(r)), fetch) }
                        ?.also { if (evPlanFor === r) evHeightsOf = r to it; MapLibreEngine.hillsUsed = true }   // (their credit then shows in Data and credits)
                } else null
                val temp = Weather.shared?.tempC
                val e = EvModel.plan(r.cum, r.segmentTimes, evLen(r), r.time, h, temp, p)
                // (only the newest plan for the current route is kept: an older one finishing late, after a route change and back, is dropped)
                if (evPlanFor === r && gen == evPlanGen) {
                    val old = evCum
                    evCum = e; evPlanHadTemp = temp != null
                    // the plan changed by more than 1 % (the temperature or the heights came in): look again for a charging stop, so the old answer doesn't stay
                    if (old != null && abs(e.last() - old.last()) > 0.01 * old.last() && route === r && prefs.b(PreferenceKeys.SMARTFUEL, true)) scope.launch { if (route === r) suggestFuel(r) }
                }
                e
            } catch (e: Exception) { if (e is kotlinx.coroutines.CancellationException) throw e; null }
        }
        evJob = job
        return job
    }

    // ---- electric cars: learning your car from its battery level (Android Auto, when the car shares it) ----
    // The driving is cut into pieces of 5 % of battery (a piece starts when the level first drops, so the car's whole-number
    // rounding only counts at one end). Each piece keeps the distance at each speed, hours, cold and hills, and the kWh it took.
    private val evLearner = EvLearner { p -> prefs.put(PreferenceKeys.EV_SAMPLES, EvModel.add(prefs.s(PreferenceKeys.EV_SAMPLES, ""), p)) }
    private var pcPos: LL? = null

    private fun evPieceEnd() = evLearner.end(if (isCar) CarData.soc else null)

    /** Every real position, in the Android Auto engine only (the phone's would count each drive twice). */
    private fun evLearnTick(l: Location, cur: LL, speed: Double, now: Long) {
        val prev = pcPos; pcPos = cur
        val soc = CarData.soc
        if (!isCar || soc == null || !isEv || !prefs.b(PreferenceKeys.EV_LEARN, true)) { evLearner.off(); return }
        evLearner.tick(soc, now, if (prev != null) Geo.dist(prev, cur) else 0.0, speed,
            if (l.hasAltitude()) l.altitude else Double.NaN, EvModel.coldDeg(Weather.shared?.tempC))
    }

    /** The battery level now: the car's own (Android Auto) when it gives one, otherwise the one set on the route options. */
    fun evNowPct(): Int = CarData.soc ?: prefs.i(PreferenceKeys.EV_CHARGE_PCT, 80)
    /** Whether that level is a real one: until the car gives it or it has been set, 80% is assumed, and a battery at arrival worked out from it means nothing. */
    val evLevelKnown: Boolean get() = CarData.soc != null || prefs.s(PreferenceKeys.EV_CHARGE_PCT, "").isNotEmpty()

    /** Adds the suggested fuel or charging stop to the trip. */
    fun takeFuelStop() { val n = fuelSuggestion ?: return; fuelSuggestion = null; fuelTaken = n.place.pos; addStop(n.place) }
    private var fuelTaken: LL? = null

    /** The battery level or the charge to arrive with changed on the route options: look again for a charging stop. */
    fun refreshEvPlan() { val r = route ?: return; fuelSuggestion = null; suggestFuel(r) }

    /** Counts the charging-stop searches, so an older one that finishes late can't replace a newer answer. */
    @Volatile private var evSearchGen = 0

    private fun suggestFuel(r: Route) {
        val fuel = prefs.s(PreferenceKeys.FUEL_TYPE, "E10")
        val short = r.len < 150_000
        if (fuel != "EV" && short && !prefs.b(PreferenceKeys.FUEL_ALWAYS, false)) return
        // (the suggested one is a stop on the way already: not another one)
        if (fuel != "EV" && fuelTaken?.let { t -> via.any { Geo.dist(it.pos, t) < 200.0 } } == true) return
        var a = r.len * 0.35; var b = r.len * 0.75
        if (short) { a = 0.0; b = r.len * 0.95 }
        // electric: a charger before the battery gets down to the charge you want to keep (Settings > Fuel), with the shortest
        // detour, and how much you'll have when you get there. Only when the trip needs one.
        if (fuel == "EV") {
            val cons = evKwhPerKm(); val batt = evBatteryKwh()
            val minPct = prefs.i(PreferenceKeys.EV_MIN_ARRIVE, 20).coerceIn(0, 60)
            val gen = ++evSearchGen
            scope.launch {
                // the route's own battery use (speed, cold, hills) when it can be worked out, else the flat figure
                val plan = try { evPlanStart(r).await() } catch (e: Exception) { if (e is kotlinx.coroutines.CancellationException) throw e; null }
                val len = evLen(r)
                val p0 = if (navStartMs > 0L && route === r) curProgress.coerceIn(0.0, len) else 0.0
                // the level is read now, after the wait, with the position; a level set in Settings is the one at departure, so what's been used since comes off
                val used0 = if (CarData.soc != null || p0 <= 0.0) 0.0 else if (plan != null) EvModel.at(plan, len, p0) else p0 / 1000.0 * cons
                val startPct = (evNowPct().coerceIn(1, 100) - used0 / batt * 100.0).coerceAtLeast(0.0)
                val usable = max(0.0, (startPct - minPct) / 100.0 * batt)
                val rangeM = if (plan != null) EvModel.reach(plan, len, p0, usable) else p0 + usable / cons * 1000.0
                if (len <= rangeM) { if (route === r && gen == evSearchGen) fuelSuggestion = null; return@launch }
                a = max(5_000.0, p0 + (rangeM - p0) * 0.5); b = max(a + 5_000.0, p0 + (rangeM - p0) * 0.92)
                val best = withContext(Dispatchers.IO) {
                    try {
                        val out = ArrayList<Nearby>()
                        if (hasKey && online()) {
                            val line = RouteExtras.line(r, a, b, 800.0, 140)
                            try {
                                for ((n, secs) in TomTomRest.poiAlong(apiKey, "charging", line, 600)) {
                                    val pr = RouteExtras.project(r, n.place.pos, 3000.0) ?: continue
                                    out += n.copy(dist = pr.first, detourMin = if (secs >= 0) Math.round(secs / 60.0).toInt() else detour(pr.second), ahead = true)
                                }
                            } catch (e: Exception) { }
                        }
                        if (out.isEmpty()) {
                            val line = RouteExtras.line(r, a, b, 1500.0, 45)
                            for (n in osmAlong("charging", line, 900)) {
                                val pr = RouteExtras.project(r, n.place.pos, 1200.0) ?: continue
                                if (pr.first in a..b) out += n.copy(dist = pr.first, detourMin = detour(pr.second), ahead = true)
                            }
                        }
                        val part = RouteExtras.line(r, a, b, 800.0, 140)
                        withLiveSites(out, warmLiveChargers(3.0) { part }, false, { part.size > 1 && NearFiles.off(part, it) <= 2500.0 }) { n ->
                            // (a stop on the way: only the quick ones)
                            if ((kwRe.find(n.extra)?.groupValues?.get(1)?.toDoubleOrNull() ?: 0.0) < 43.0) null
                            else RouteExtras.project(r, n.place.pos, 2500.0)?.takeIf { it.first in a..b }?.let { n.copy(dist = it.first, detourMin = detour(it.second), ahead = true) }
                        }?.drop(out.size)?.let { out += it }
                        out.filter { it.detourMin >= 0 }.minByOrNull { it.detourMin }?.let { n ->
                            val used = if (plan != null) EvModel.between(plan, len, p0, n.dist) else (n.dist - p0) / 1000.0 * cons
                            val arr = Math.round(startPct - used / batt * 100.0).toInt().coerceAtLeast(0)
                            val mins = Math.round((80 - arr).coerceAtLeast(10) / 100.0 * batt / 50.0 * 60.0).toInt()
                            // how many are free there now, where the operator shares it
                            val freeNow = liveChargers(listOf(Triple(n.place, n.extra, n.chargeId)))[0]?.let { (f, t) -> " · $f of $t free now" } ?: ""
                            n.copy(extra = "arrive about $arr% · charge to 80%, about $mins min$freeNow")
                        }
                    } catch (e: Exception) { null }
                }
                if (route === r && gen == evSearchGen) fuelSuggestion = best
            }
            return
        }
        scope.launch {
            val best = withContext(Dispatchers.IO) {
                try {
                    val out = ArrayList<Nearby>()
                    if (FuelFinder.configured(prefs)) {
                        try { FuelFinder.refresh(ctx, prefs) } catch (e: Exception) { }
                        var minLat = 90.0; var maxLat = -90.0; var minLon = 180.0; var maxLon = -180.0
                        for (i in r.pts.indices) if (r.cum[i] in a..b) { val q = r.pts[i]; minLat = min(minLat, q.lat); maxLat = max(maxLat, q.lat); minLon = min(minLon, q.lon); maxLon = max(maxLon, q.lon) }
                        for (s0 in FuelFinder.stations(ctx)) {
                            if (s0.pos.lat < minLat - 0.015 || s0.pos.lat > maxLat + 0.015 || s0.pos.lon < minLon - 0.025 || s0.pos.lon > maxLon + 0.025) continue
                            val pr = RouteExtras.project(r, s0.pos, 1200.0) ?: continue
                            if (pr.first !in a..b) continue
                            val price = FuelFinder.priceOf(ctx, s0.id, fuel) ?: continue
                            out += Nearby(Place(s0.name, s0.brand, s0.pos), pr.first, if (s0.motorway) "Motorway services" else "", price.pence, detour(pr.second), true)
                        }
                    }
                    // outside the UK: the country's own price service, at a few points along the middle of the trip
                    val cc = detectedCountry.uppercase()
                    if (out.isEmpty() && cc != "GB" && EuFuel.supported(cc, prefs) && EuFuel.hasFuel(cc, fuel) && online()) {
                        for (s0 in EuFuel.along(cc, prefs, RouteExtras.line(r, a, b, 1500.0, 45), fuel, maxAsks = 5)) {
                            val pr = RouteExtras.project(r, s0.pos, 1200.0) ?: continue
                            if (pr.first !in a..b) continue
                            out += Nearby(Place(s0.name, s0.sub, s0.pos), pr.first, "", s0.cents, detour(pr.second), true, unit = EuFuel.unit(cc))
                        }
                    }
                    if (out.isEmpty() && hasKey && online() && fuel != "E85" && fuel != "LPG") {
                        val line = RouteExtras.line(r, a, b, 800.0, 140)
                        for ((n, secs) in TomTomRest.poiAlong(apiKey, "fuel", line, 600)) {
                            val pr = RouteExtras.project(r, n.place.pos, 3000.0) ?: continue
                            out += n.copy(dist = pr.first, detourMin = if (secs >= 0) Math.round(secs / 60.0).toInt() else detour(pr.second), ahead = true)
                        }
                    }
                    // nobody's prices or place search for here: the stations on OpenStreetMap
                    if (out.isEmpty()) {
                        val only = fuel == "E85" || fuel == "LPG"
                        for (n in osmAlong(if (fuel == "LPG") "fuel_lpg" else if (only) "fuel_e85" else "fuel", RouteExtras.line(r, a, b, 1500.0, 45), if (only) 1500 else 900)) {
                            val pr = RouteExtras.project(r, n.place.pos, if (only) 2000.0 else 1200.0) ?: continue
                            if (pr.first in a..b) out += n.copy(dist = pr.first, detourMin = detour(pr.second), ahead = true)
                        }
                    }
                    // your fuel brands: one of them if there's one on the way; with "Only these" nothing else is suggested (#880)
                    val want = fuelWanted()
                    if (want.isNotEmpty()) {
                        val mine = out.filter { FuelBrands.hit(want, it.place.name, it.place.sub, it.extra) }
                        if (mine.isNotEmpty() || fuelOnly()) { out.clear(); out.addAll(mine) }
                    }
                    // price matters most, but a long detour costs time (each minute counts as a penny a litre)
                    if (out.any { it.price != null }) out.filter { it.detourMin in 0..8 }.minByOrNull { (it.price ?: 999.0) + it.detourMin }
                    else out.filter { it.detourMin >= 0 }.minWithOrNull(compareBy({ it.detourMin }, { it.dist }))
                } catch (e: Exception) { null }
            }
            if (route === r) fuelSuggestion = best
        }
    }

    // ---- wrong way ----
    private fun checkWrongWay(p: Fix) {
        // only with a sharp GPS fix, and not while the arrow is on your route (a route never sends you the wrong way down a road)
        if (simMode != 0 || !prefs.b(PreferenceKeys.WRONGWAY, true) || p.speed < 4.0 || (p.acc > 0 && p.acc > 12.0) || (route != null && glideOnRoute)) { wrongCount = 0; return }
        // the check runs through every nearby road, so it's done in the background (it used to stall the screen once a second)
        if (wrongBusy) return
        wrongBusy = true
        scope.launch {
            val wrong = withContext(Dispatchers.Default) { try { Overpass.wrongWay(p.pos, p.heading) } catch (e: Exception) { false } }
            wrongBusy = false
            if (wrong) wrongCount++ else wrongCount = 0
            wrongResult()
        }
    }
    private var wrongBusy = false

    private fun wrongResult() {
        val now = System.currentTimeMillis()
        if (wrongCount >= 4 && now - wrongAt > 60_000L) {
            wrongAt = now
            chime(android.media.ToneGenerator.TONE_PROP_BEEP2)
            raiseAlert("wrongway", L.t("Wrong way! This is a one-way road"), 7000)
            speak(L.voiced { L.t("Warning. You may be going the wrong way on a one-way road.") }, true)
        }
    }

    // ---- voice commands ----
    /**
     * Understands simple spoken commands. Returns null when it isn't a command (the words are then searched for),
     * "share" when the ETA should be shared, "search:<place>" to search for a place, or "" when it was handled.
     */
    fun handleVoice(raw: String): String? {
        // (a command in Dutch, German, French or Spanish is turned into the English words matched below)
        val t = L.voiceToEnglish(raw.lowercase(Locale.UK).trim().removePrefix("hey horizon").trim(' ', ',', '.', '?', '!'))
        fun has(vararg w: String) = w.any { t.contains(it) }
        val f = Clock.format()
        fun say(s: String) { toast(L.t(s), 3500); speak(L.voiced { L.t(s) }, true) }
        // places you have saved
        if (Regex("^(go|take me|navigate|drive|directions|head)( back)?( to)? ?home$").matches(t) || t == "home") {
            val h = places.slot("home"); if (h != null) { say("Going home"); startRoute(h) } else say("Home isn't set yet"); return ""
        }
        if (Regex("^(go|take me|navigate|drive|directions|head)( to)? ?work$").matches(t) || t == "work") {
            val w = places.slot("work"); if (w != null) { say("Going to work"); startRoute(w) } else say("Work isn't set yet"); return ""
        }
        // reports
        if (t.startsWith("report")) {
            val k = when { has("police", "cop") -> "police"; has("accident", "crash") -> "accident"; has("breakdown", "broken") -> "breakdown"; has("camera") -> "mobilecam"; has("traffic", "jam") -> "traffic"; else -> "hazard" }
            report(k); return ""
        }
        // finding things
        val kind = when {
            has("fuel", "petrol", "diesel", "filling station", "gas station", "find gas", "need gas", "nearest gas", "cheap gas", "cheapest gas") -> "fuel"
            has("charg") -> "charging"; has("toilet", "loo", "bathroom", "restroom") -> "toilets"; has("coffee", "cafe", "café") -> "coffee"
            has("food", "eat", "restaurant", "hungry") -> "food"; has("services", "rest stop", "rest area") -> "services"
            has("parking", "car park", "somewhere to park") -> "parking"; else -> null
        }
        if (kind != null && has("find", "nearest", "look for", "search for", "where", "any ", "need", "show", "cheap", "stop for", "add a stop", "add stop", "near")) {
            nearbySort = if (has("cheap")) "cheap" else "near"
            if (has("stop") && route != null) stopMode = true
            loadNearby(kind, has("destination", "when i get there"))
            val what = L.t(Overpass.kindLabel(kind)).let { if (L.en) it.lowercase() else it }
            say(L.t(if (route != null) "Looking for {0} along your route" else "Looking for {0} nearby", what))
            return ""
        }
        // route preferences
        if (has("avoid toll")) { prefs.put(PreferenceKeys.AVOID_TOLL, true); say("Avoiding toll roads"); dest?.let { startRoute(it, departMin, true, startNow = route != null && !previewing) }; return "" }
        if (has("avoid motorway", "avoid highway", "avoid freeway", "avoid the motorway", "avoid the highway", "avoid the freeway")) { prefs.put(PreferenceKeys.AVOID_MOTORWAY, true); say("Avoiding motorways"); dest?.let { startRoute(it, departMin, true, startNow = route != null && !previewing) }; return "" }
        if (has("avoid this road", "avoid the road")) { if (route != null) { say("Looking for a way round"); avoidRoadAhead() } else say("There's no route to change"); return "" }
        // trip info
        if (has("eta", "arrive", "how long", "how far", "time left", "when will i")) {
            val e = eta
            if (e == null) say("There's no route at the moment")
            else say(L.t("You'll arrive at {0}, in {1}. {2} to go.", e.arrive, Geo.fmtDur(e.secs), Geo.spoken(e.dist, imperial)) + if (e.delayMin >= 1) L.t(" {0} minutes of traffic.", e.delayMin) else "")
            return ""
        }
        if (has("share")) return "share"
        // sound
        if (has("unmute", "sound on", "turn the voice on", "voice on")) { prefs.put(PreferenceKeys.SOUND_MODE, 0); say("Voice guidance on"); return "" }
        if (has("alerts only")) { prefs.put(PreferenceKeys.SOUND_MODE, 1); say("Alerts only"); return "" }
        if (has("mute", "be quiet", "quiet", "stop talking", "silence", "voice off")) { say("Voice off"); prefs.put(PreferenceKeys.SOUND_MODE, 2); return "" }
        // the map
        if (has("stop navigation", "end route", "end navigation", "cancel route", "cancel navigation", "stop the route", "stop route")) { endRoute(); say("Route ended"); return "" }
        if (has("overview", "show the route", "show route", "whole route")) { overview(); return "" }
        if (has("zoom in")) { zoom(1.0); return "" }
        if (has("zoom out")) { zoom(-1.0); return "" }
        if (has("north up")) { if (!northUp) toggleNorthUp(); return "" }
        if (t == "3d" || t == "2d" || has("three d", "two d")) { if ((t.contains("3") || t.contains("three")) != tilt3d) toggleTilt(); return "" }
        if (has("what time")) { say(L.t("It's {0}", f.format(Date()))); return "" }
        // "take me to …", "navigate to …"
        Regex("^(?:go to|take me to|navigate to|drive to|directions to|head to|find|search for|show me)\\s+(.+)$").find(t)?.let { return "search:" + it.groupValues[1] }
        return null
    }

    // ---- the line on the drawn streets ([RoadLine]): only what is drawn; the route itself stays as it came ----
    private var roadLine = RoadLine.EMPTY
    private var roadLineFor: Route? = null
    private var roadLineBusy = false
    private val roadLineTried = HashMap<Int, Long>()
    private val roadOff = DoubleArray(2)
    /** The part of the route on the map now, by its points. */
    private var drawnFrom = 0
    private var drawnTo = 0
    /** How far your arrow is moved, and what is left of the last change of it (eased away, so it never jumps sideways). */
    private var movedE = 0.0
    private var movedN = 0.0
    private var easeE = 0.0
    private var easeN = 0.0
    private var easeFor: RoadLine? = null

    /** [pointAt], where the line is drawn. */
    private fun drawAt(r: Route, d: Double): Pair<LL, Double> {
        val p = pointAt(r, d)
        if (roadLineFor !== r || roadLine.size == 0) return p
        roadLine.offset(d.coerceIn(0.0, r.len), roadOff)
        return if (roadOff[0] == 0.0 && roadOff[1] == 0.0) p else Pair(RoadLine.shifted(p.first, roadOff[0], roadOff[1]), p.second)
    }

    /** Your place on the drawn line, [dt] seconds after the last one. */
    private fun eased(r: Route, d: Double, dt: Double): LL {
        if (roadLineFor === r) roadLine.offset(d, roadOff) else { roadOff[0] = 0.0; roadOff[1] = 0.0 }
        if (easeFor !== roadLine) { easeFor = roadLine; easeE = movedE - roadOff[0]; easeN = movedN - roadOff[1] }
        val k = Math.exp(-dt / 0.6); easeE *= k; easeN *= k
        movedE = roadOff[0] + easeE; movedN = roadOff[1] + easeN
        val p = pointAt(r, d).first
        return if (abs(movedE) < 0.01 && abs(movedN) < 0.01) p else RoadLine.shifted(p, movedE, movedN)
    }

    private fun drawMain(r: Route, i0: Int, i1: Int) {
        drawnFrom = i0; drawnTo = i1
        if (roadLineFor !== r || roadLine.size == 0) map.setMainOnly(r.pts.subList(i0, i1 + 1), r.sev, i0, r.unknown)
        else { val (pts, idx) = roadLine.line(r.pts, r.cum, i0, i1); map.setMainOnly(pts, r.sev, 0, r.unknown, idx) }
    }

    private fun setDrawn(r: Route, others: List<List<LL>>) {
        drawnFrom = 0; drawnTo = r.pts.size - 1
        if (roadLineFor !== r || roadLine.size == 0) map.setRoute(r.pts, others, r.sev, r.unknown)
        else { val (pts, idx) = roadLine.line(r.pts, r.cum, 0, r.pts.size - 1); map.setRoute(pts, others, r.sev, r.unknown, idx) }
    }

    /**
     * Works out the drawn line for the next few kilometres (and, with the map moved by hand, for the part of the route you are looking at),
     * in the background. What is already drawn round you never changes; each new piece comes in well ahead.
     */
    private fun roadLineTick(r: Route, prog: Double) {
        if (r.pts.size < 2 || r.len < 50.0 || tripMode != "drive") return
        if (!prefs.b(PreferenceKeys.ROAD_LINE, true)) {
            // (switched off, on the way too: the route's own line again, exactly as it came)
            val had = roadLineFor === r && roadLine.size > 0
            roadLineFor = null; roadLine = RoadLine.EMPTY; roadLineTried.clear()
            if (had) redrawOnRoads(r, true)
            return
        }
        if (roadLineFor !== r) { roadLineFor = r; roadLine = RoadLine.EMPTY; roadLineTried.clear() }
        if (roadLineBusy) return
        val now = android.os.SystemClock.elapsedRealtime(); val last = (r.len / RoadLine.PIECE).toInt(); val here = (prog / RoadLine.PIECE).toInt()
        fun wanted(k: Int) = k in 0..last && !roadLine.has(k) && now - (roadLineTried[k] ?: -60_000L) > 30_000L
        val want = (((prog - 900.0).coerceAtLeast(0.0) / RoadLine.PIECE).toInt()..((prog + 6000.0) / RoadLine.PIECE).toInt()).filter { wanted(it) }.sortedBy { abs(it - here) }
        val box = if (want.isEmpty() && !following && !previewing) map.visibleBox()?.takeIf { it[3] - it[1] < 0.04 } else null
        if (want.isEmpty() && box == null) return
        roadLineBusy = true
        scope.launch {
            try {
                val list = if (box == null) want else {
                    val mid = LL((box[1] + box[3]) / 2, (box[0] + box[2]) / 2)
                    val at = withContext(Dispatchers.Default) { r.pts.indices.minByOrNull { Geo.dist(r.pts[it], mid) }?.takeIf { Geo.dist(r.pts[it], mid) < 3000.0 }?.let { r.cum[it] } } ?: return@launch
                    val k = (at / RoadLine.PIECE).toInt(); listOf(k, k + 1, k - 1).filter { wanted(it) }
                }
                for ((n, k) in list.withIndex()) {
                    roadLineTried[k] = now
                    val piece = withContext(Dispatchers.IO) {
                        try {
                            val span = RoadLine.reach(k, r.len); val places = ArrayList<LL>(); var d = span.start
                            while (d < span.endInclusive) { places += pointAt(r, d).first; d += 20.0 }
                            places += pointAt(r, span.endInclusive).first
                            TileRoads.along(StreetEnds.tiles(ctx), places)?.let { RoadLine.match(r.pts, r.cum, k, it) }
                        } catch (e: Exception) { null }
                    }
                    if (roadLineFor !== r || route !== r) return@launch
                    if (piece != null) roadLine = roadLine.with(k, piece, here)
                    // (drawn again after the first piece, the one you are in, and once more when all are there)
                    if (n == 0 || n == list.size - 1) redrawOnRoads(r, k == here || k == here + 1)
                }
            } finally { roadLineBusy = false }
        }
    }

    /** Everything that lies on the route line, drawn again where the line now is; [near]: the lanes at the next turn too. */
    private fun redrawOnRoads(r: Route, near: Boolean) {
        drawMain(r, drawnFrom.coerceIn(0, r.pts.size - 1), drawnTo.coerceIn(0, r.pts.size - 1))
        map.setTunnels(r.tunnels.map { (a, b) -> slice(r, a, b) }); showClosed(r)
        if (sharpFor === r) map.setBends(sharpBends.filter { bendMatters(r, it, null) }.map { slice(r, it.start, it.end) })
        doneRoute = null
        if (near && laneKey != null) laneKey = null
    }

    /** The route's line from [a] to [b] metres along it. */
    private fun slice(r: Route, a: Double, b: Double): List<LL> {
        val out = ArrayList<LL>()
        // (on the line as it is drawn, see [RoadLine])
        val line = if (roadLineFor === r) roadLine else RoadLine.EMPTY
        out += drawAt(r, a).first
        var i = idxAt(r, a); var from = a
        while (i < r.pts.size && r.cum[i] < b) {
            val c = r.cum[i]
            if (c > a) { line.between(from, c) { out += drawAt(r, it).first }; out += line.move(r.pts[i], c); from = c }
            i++
        }
        line.between(from, b) { out += drawAt(r, it).first }
        out += drawAt(r, b).first
        return out
    }

    /** Draws the average speed zones on the route on the map: the road between the cameras, and the cameras at each end. */
    private fun pushAvgZones(r: Route, zones: List<AvgOnRoute>) {
        val lines = ArrayList<List<LL>>()
        val cams = ArrayList<Pair<LL, Double>>()
        for (z in zones) {
            val pts = ArrayList<LL>()
            val step = if (z.end - z.start > 20_000.0) 60.0 else 25.0
            var o = z.start
            while (o < z.end) { pts += drawAt(r, o).first; o += step }
            pts += drawAt(r, z.end).first
            lines += pts
            cams += drawAt(r, z.start); cams += drawAt(r, z.end)
        }
        map.setAvgZones(lines, cams)
    }

    /** Once a second while navigating: fetches and places services, bumps, schools and average speed checks, and raises their alerts. */
    private fun routeExtrasTick(r: Route, progress: Double) {
        if (previewing) return
        // your destination's building lights up for the last 400 m (and goes back to normal when you get there)
        run {
            val dp = dest?.pos
            val left = r.len - progress
            map.highlightDestination(if (dp != null && left <= 400.0) dp else null)
        }
        try { bendTick(r, progress) } catch (e: Exception) { }
        val now = System.currentTimeMillis()
        // #280: hazards belong to a particular route. Discard the old route's cache immediately, rather than
        // projecting its stop signs onto a replacement route that may run alongside it.
        if (hzWinRoute !== r) {
            rawHz = emptyList(); hzWinRoute = r; hzWinEnd = -1.0; hzRetryAt = 0L
            placed = null; placedSig = 0
            map.setStopSigns(emptyList()); map.setGiveWaySigns(emptyList()); map.setBoxJunctions(emptyList()); map.setCrossings(emptyList()); map.setSpeedBumps(emptyList()); bumpsShownSig = -1; signsShownSig = -1; nextSign = null; map.setSignPill(null)
        }
        barProgress = progress
        val d = dest
        // motorway services: once per destination, for longer trips
        if (d != null && servicesFor !== d && !servicesBusy && r.len > 15_000 && now > servicesRetryAt && online()) {
            servicesBusy = true
            val line = RouteExtras.line(r, progress, progress + 400_000.0, 2000.0, 220)
            scope.launch {
                try { rawServices = withContext(Dispatchers.IO) { RouteExtras.services(line) }; servicesFor = d }
                catch (e: Exception) { servicesRetryAt = System.currentTimeMillis() + 120_000L }
                finally { servicesBusy = false }
            }
        }
        // speed bumps, schools and average speed checks: a window of the next 20 km, fetched again before you reach its end
        val bumpOn = prefs.b(PreferenceKeys.BUMPS, true)
        val zebraOn = prefs.b(PreferenceKeys.ZEBRAS, true)
        val stopSignsOn = prefs.b(PreferenceKeys.STOP_SIGNS, true)
        val wantHz = bumpOn || prefs.b(PreferenceKeys.SCHOOLS, true) || prefs.b(PreferenceKeys.AVGZONES, true) || zebraOn || stopSignsOn
        // (a new route after a reroute is looked up again, but not more than once every 45 seconds)
        if (wantHz && !hzBusy && (progress + 6000.0 > hzWinEnd || (hzWinRoute !== r && now - hzLastAt > 45_000L)) && now > hzRetryAt && online()) {
            hzBusy = true; hzLastAt = now
            val to = progress + 20_000.0
            scope.launch {
                try {
                    // (the route's line kept within 6 m of the road, so a winding road's crossings, bumps and stop signs are all found, #481)
                    val (p, _) = withContext(Dispatchers.IO) { RouteExtras.hazards(RouteExtras.lineTight(r, progress - 300.0, to, 6.0, 200)) }
                    // #280: an Overpass reply can arrive after a reroute; never attach its old-route signs to the new route.
                    if (route === r && !previewing && hzWinRoute === r) {
                        rawHz = p.distinctBy { "${it.kind}${Math.round(it.pos.lat * 1e5)},${Math.round(it.pos.lon * 1e5)}" }.takeLast(1500)
                        hzWinEnd = to
                    }
                } catch (e: Exception) { hzRetryAt = System.currentTimeMillis() + 60_000L }
                finally { hzBusy = false }
            }
        }
        // average speed checks: first the ones kept from earlier drives along this route (shown straight away, signal or not), then
        // a lookup of the next 30 km of their own, tried again after 20 seconds if the server is busy
        if (prefs.b(PreferenceKeys.AVGZONES, true)) {
            if (avgCacheFor !== r) {
                avgCacheFor = r; avgListTo = progress + 200_000.0
                val whole = RouteExtras.line(r, progress, progress + 400_000.0, 2000.0, 220)
                scope.launch {
                    val kept = withContext(Dispatchers.IO) { AvgList.load(ctx); AvgList.near(whole) ?: run { AvgCache.load(ctx); AvgCache.near(whole) } }
                    if (kept.isNotEmpty()) rawAvg = (rawAvg + kept).distinctBy { it.id }.takeLast(120)
                }
            }
            // (the whole world's list has them all: nothing to ask for. It only covers the next 400 km, so it's looked at again on the way)
            if (AvgList.ready && progress > avgListTo) { avgListTo = progress + 200_000.0; avgCacheFor = null }
            if (!AvgList.ready && !avgBusy && (progress + 8000.0 > avgWinEnd || (avgWinRoute !== r && now - avgLastAt > 45_000L)) && now > avgRetryAt && online()) {
                avgBusy = true; avgLastAt = now
                val to = progress + 30_000.0
                val line = RouteExtras.line(r, progress - 300.0, to, 250.0, 90)
                scope.launch {
                    try {
                        val a = withContext(Dispatchers.IO) { RouteExtras.avgZones(line).also { AvgCache.put(ctx, line, it) } }
                        rawAvg = (rawAvg + a).distinctBy { it.id }.takeLast(120)
                        avgWinRoute = r; avgWinEnd = to
                    } catch (e: Exception) { avgRetryAt = System.currentTimeMillis() + 20_000L }
                    finally { avgBusy = false }
                }
            }
        }
        // place everything on this route (in the background) whenever the route or what was found changes
        val sig = (((((System.identityHashCode(r) * 31 + rawServices.size) * 31 + rawHz.size) * 31 + rawAvg.size * 7 + via.size * 13 + zonesVersion * 17) * 31 + (if (bumpOn) 1 else 0)) * 31 + (if (zebraOn) 1 else 0)) * 31 + (if (stopSignsOn) 1 else 0)
        if (sig != placedSig && !placing) {
            placing = true
            val sv = rawServices; val hz = rawHz; val av = rawAvg; val vs = via
            val zoneWarn = prefs.b(PreferenceKeys.ZONEWARN, true)
            val fuel = prefs.s(PreferenceKeys.FUEL_TYPE, "E10")
            val fuelOn = FuelFinder.configured(prefs) && fuel != "EV"
            scope.launch {
                try {
                    val pl = withContext(Dispatchers.Default) {
                        val svc = sv.mapNotNull { poi -> RouteExtras.project(r, poi.pos, 400.0)?.let { (o, side) -> PoiOnRoute(poi, o, side) } }.sortedBy { it.off }
                        val fuelText = HashMap<RoutePoi, String>()
                        if (fuelOn) {
                            val st = FuelFinder.stations(ctx)
                            for (s in svc) {
                                val near = st.filter { Geo.dist(it.pos, s.poi.pos) < 700.0 }.minByOrNull { Geo.dist(it.pos, s.poi.pos) } ?: continue
                                FuelFinder.priceOf(ctx, near.id, fuel)?.let { fuelText[s.poi] = String.format(java.util.Locale.UK, "%s %.1fp", if (fuel == "B7") "Diesel" else fuel, it.pence) }
                            }
                        }
                        val hzOn = hz.mapNotNull { poi -> RouteExtras.project(r, poi.pos, if (poi.kind == "school") 90.0 else if (poi.kind == "crossing") 12.0 else 15.0)?.let { (o, side) -> PoiOnRoute(poi, o, side) } }
                            // (nothing on a road above or beside a tunnel counts: speed bumps there were warned about from inside it, desko1973 #471)
                            .filter { h -> r.tunnels.none { t -> h.off >= t.first - 10.0 && h.off <= t.second + 10.0 } }
                        val avg = av.mapNotNull { RouteExtras.placeAvg(r, it) }.sortedBy { it.start }
                        val stops = vs.mapNotNull { RouteExtras.project(r, it.pos, 300.0)?.first }
                        val zs = if (zoneWarn) Zones.entries(r, Zones.all(ctx)).map { it.first.name to it.second } else emptyList()
                        Placed(r, svc, fuelText, hzOn, avg, stops, zs)
                    }
                    // #280: route placement is asynchronous too; an old result must not repaint signs after a reroute.
                    if (route !== r || previewing) return@launch
                    placed = pl; placedSig = sig
                    pushAvgZones(r, if (prefs.b(PreferenceKeys.AVGZONES, true)) pl.avg else emptyList())
                    // zebra and other marked crossings on the route, painted on the road
                    // (drawn only once within about 500 m ahead, see the check as you drive, #510)
                    crossShownSig = -1; map.setCrossings(emptyList())
                    // Speed bumps and raised tables are also marked on the map, reusing the existing route lookup.
                    // (drawn only once close: see the hazard checks as you drive, #476)
                    bumpsShownSig = -1; map.setSpeedBumps(emptyList())
                    // STOP and Give Way signs and yellow box junctions (#603): drawn only once near, see the check as you drive (#799)
                    signsShownSig = -1
                } catch (e: Exception) { placedSig = sig } finally { placing = false }
            }
        }
        val pl = placed?.takeIf { it.route === r }
        if (pl == null) { if (avgInfo != null) avgInfo = null; return }
        val sp = fix?.speed ?: 0.0

        // average speed check
        if (prefs.b(PreferenceKeys.AVGZONES, true)) {
            val cur = pl.avg.firstOrNull { progress >= it.start && progress < it.end }
            if (cur != null) {
                if (avgInId == cur.def.id && avgInRoute != null && avgInRoute !== r) {
                    // rerouted inside the same check: the time and the distance driven in it carry on (the entry point moves back by
                    // what's been driven since, on the new route's own measure), so the average and safe speed don't start again
                    avgEnterProg = progress - (avgLastProg - avgEnterProg).coerceAtLeast(0.0)
                    avgInRoute = r; avgIn = cur
                } else if (avgInId != cur.def.id || avgInRoute !== r) {
                    avgInId = cur.def.id; avgInRoute = r
                    avgIn = cur; avgEnterAt = now; avgEnterProg = progress; avgOverWarned = false
                    if (avgAlerted.add(cur.def.id)) {
                        chime(android.media.ToneGenerator.TONE_PROP_PROMPT)
                        raiseAlert("avg", L.t("Average speed check for {0}", Geo.fmtDist(cur.end - progress, imperial)), 6000)
                        speak(L.voiced { L.t("Average speed check for {0}", Geo.spoken(cur.end - progress, imperial)) }, true)
                    }
                }
                avgLastProg = progress
                val secs = (now - avgEnterAt) / 1000.0
                val avg = if (secs > 4.0) (progress - avgEnterProg) / secs / demoTimes else sp / demoTimes
                // the check's own limit, unless the road you're on has a lower one signed (a mapping slip shouldn't ever tell you
                // to go faster than the sign beside you)
                val roadLim = speedLimit?.takeIf { !limitEstimated }
                val zoneLim = cur.def.limit
                val lim = if (zoneLim == null) speedLimit else if (roadLim != null && roadLim < zoneLim - 1.4) roadLim else zoneLim
                val over = lim != null && secs > 15.0 && avg > lim + 0.45
                if (over && !avgOverWarned) {
                    avgOverWarned = true
                    chime(android.media.ToneGenerator.TONE_PROP_BEEP2)
                    speak(L.voiced { L.t("Your average speed is over the limit") }, true)
                } else if (!over && lim != null && avg < lim - 0.5) avgOverWarned = false
                // the speed you can do for the rest of the zone and still average under the limit: the time the whole zone may take
                // at the limit, less the time used so far, spread over what's left
                val left = cur.end - progress
                val safe = if (lim != null && secs > 4.0) {
                    val allowed = (cur.end - avgEnterProg) / lim - secs * demoTimes
                    if (allowed > 1.0) left / allowed else 0.0
                } else null
                avgInfo = AvgInfo(avg, lim, left, over, false, 0.0, safe, lenM = cur.end - cur.start)
            } else {
                if (avgIn != null) { avgIn = null; avgInId = 0L; avgInRoute = null; toast(L.t("End of average speed check"), 2500) }
                val next = pl.avg.filter { it.start > progress && it.start - progress < 1200.0 }.minByOrNull { it.start }
                avgInfo = next?.let { AvgInfo(0.0, it.def.limit ?: speedLimit, it.end - it.start, false, true, it.start - progress) }
                // (warned as early as a plain camera would be: at least 500 m, or about 18 seconds ahead at speed)
                if (next != null && next.start - progress < max(500.0, sp * 18.0) && avgAlerted.add(next.def.id)) {
                    chime(android.media.ToneGenerator.TONE_PROP_PROMPT)
                    raiseAlert("avg", L.t("Average speed check ahead, {0} long", Geo.fmtDist(next.end - next.start, imperial)), 6000)
                    speak(L.voiced { L.t("Average speed check ahead") }, true)
                }
            }
        } else if (avgInfo != null) avgInfo = null

        if (prefs.b(PreferenceKeys.HAZARDRADAR, false)) updateRadar(r, progress, pl)

        // weather and night advice: a quiet note (no sound) in heavy rain, snow, fog or ice when you're near the limit, once per 10 minutes
        run {
            val code = weather?.code
            val lim = speedLimit
            val what = when (code) {
                45, 48 -> "fog" to "Fog"
                63, 65, 81, 82 -> "rain" to "Heavy rain"
                in 95..99 -> "storm" to "Thunderstorms"
                56, 57, 66, 67 -> "ice" to "Freezing rain"
                in 71..77, 85, 86 -> "snow" to "Snow"
                else -> null
            }
            val nowMs = System.currentTimeMillis()
            if (prefs.b(PreferenceKeys.WXADVICE, true) && what != null && lim != null && sp > lim * 0.85 && nowMs - adviceAt > 600_000L) {
                adviceAt = nowMs
                val k = if (imperial) 2.23694 else 3.6
                adviceKind = what.first
                advice = L.t("{0} · take it steady, limit {1}", L.t(what.second), Math.round(lim * k / 5.0) * 5)
                scope.launch { delay(9000); advice = null }
            }
        }

        // stop signs on the route just ahead: a short chime and a pill (Settings > Junctions and lanes > Stop signs)
        if (prefs.b(PreferenceKeys.STOP_SIGNS, true)) for (h in pl.hz) {
            if (h.poi.kind != "stop") continue
            val ahead = h.off - progress
            if (ahead < 0.0 || ahead > max(80.0, sp * 6.0)) continue
            val key = "stop${Math.round(h.poi.pos.lat * 1e5)},${Math.round(h.poi.pos.lon * 1e5)}"
            if (!hzAlerted.add(key)) continue
            chime(android.media.ToneGenerator.TONE_PROP_ACK)
            // (the map says it, with the distance beside the sign; a pop-up only when you've moved the map away from yourself)
            if (!following) raiseAlert("stop", L.t("Stop sign ahead"), 4000)
        }

        // the crossing being warned about: its distance counts down, and the pop-up goes once you're over it (or the route no longer crosses it)
        if (railDist != null) {
            var d = Double.MAX_VALUE
            for (h in pl.hz) if (h.poi.kind == "rail") { val a = h.off - progress; if (a > -10.0 && a < d) d = a }
            if (d > max(600.0, sp * 20.0) || !prefs.b(PreferenceKeys.RAILFORD, true)) { railDist = null; clearHeldAlert("rail") }
            else { val m = (Math.round(max(0.0, d) / 10.0) * 10).toInt(); if (m != railDist) railDist = m }
        }
        // level crossings and fords just ahead: a sign and a spoken warning
        if (prefs.b(PreferenceKeys.RAILFORD, true)) for (h in pl.hz) {
            if (h.poi.kind != "rail" && h.poi.kind != "ford") continue
            val ahead = h.off - progress
            // (a level crossing from further out than a ford: time to slow for the barriers, #817)
            if (ahead < 0.0 || ahead > (if (h.poi.kind == "rail") max(500.0, sp * 15.0) else max(220.0, sp * 9.0))) continue
            val key = "${h.poi.kind}${Math.round(h.poi.pos.lat * 1e5)},${Math.round(h.poi.pos.lon * 1e5)}"
            if (!hzAlerted.add(key)) continue
            if (h.poi.kind == "rail") { railDist = (Math.round(ahead / 10.0) * 10).toInt(); raiseAlert("rail", L.t("Level crossing ahead"), 6000, stay = true)
                // (two tracks side by side are one crossing: said once)
                if (pl.hz.none { it.poi.kind == "rail" && it.off < h.off && it.off > h.off - 80.0 }) speak(L.voiced { L.t("Level crossing ahead") }, true) }
            else { raiseAlert("ford", L.t("Ford ahead: the road may be flooded"), 7000); speak(L.voiced { L.t("Ford ahead. The road may be flooded") }, true) }
        }

        // speed bump markers on the map only when one is close ahead (about 100 m, a little more at speed), not all along the route
        // from far off: on Android Auto they showed from a long way away (desko1973, #476). Sent to the map only when that changes
        run {
            val reach = max(100.0, sp * 7.0).coerceAtMost(250.0)
            var near: ArrayList<LL>? = null
            if (prefs.b(PreferenceKeys.BUMPS, true)) for (h in pl.hz) {
                if (h.poi.kind != "bump") continue
                val ahead = h.off - progress
                if (ahead >= -15.0 && ahead <= reach) (near ?: ArrayList<LL>().also { near = it }).add(h.poi.pos)
            }
            val sig = near?.hashCode() ?: 0
            if (sig != bumpsShownSig) { bumpsShownSig = sig; map.setSpeedBumps(near ?: emptyList(), BumpWarn.diamond(countryCode())) }
        }
        // STOP and Give Way signs and box junctions from half a mile ahead, like the next speed limits: they showed all along the route
        // (desko1973 #799). Sent to the map only when the ones in range change
        run {
            val on = prefs.b(PreferenceKeys.STOP_SIGNS, true)
            fun near(h: PoiOnRoute) = (h.poi.kind == "stop" || h.poi.kind == "give_way" || h.poi.kind == "box") && NextSign.inSight(h.off - progress)
            var sig = 0
            if (on) for (i in pl.hz.indices) if (near(pl.hz[i])) sig = sig * 31 + i + 1
            if (sig != signsShownSig) {
                signsShownSig = sig
                val l = if (on) pl.hz.filter { near(it) } else emptyList()
                fun of(kind: String) = l.filter { it.poi.kind == kind }.map { it.poi.pos }
                map.setStopSigns(of("stop")); map.setGiveWaySigns(of("give_way")); map.setBoxJunctions(of("box"))
            }
        }
        // zebra and other marked crossings only once within about 500 m ahead: on Android Auto they showed from 2 km away (#510).
        // Which ones are in range is worked out without making a list; the list is made and sent to the map only when that changes
        run {
            val zebrasOn = prefs.b(PreferenceKeys.ZEBRAS, true)
            var sig = 0
            if (zebrasOn) for (i in pl.hz.indices) {
                val h = pl.hz[i]
                if (h.poi.kind != "crossing" || h.poi.name !in CROSSING_NAMES) continue
                val ahead = h.off - progress
                if (ahead >= -30.0 && ahead <= 500.0) sig = sig * 31 + i + 1
            }
            if (sig != crossShownSig) {
                crossShownSig = sig
                map.setCrossings(if (sig == 0) emptyList() else pl.hz.filter { h ->
                    h.poi.kind == "crossing" && h.poi.name in CROSSING_NAMES && (h.off - progress).let { it >= -30.0 && it <= 500.0 }
                }.map { h -> Triple(h.poi.pos, pointAt(r, h.off).second, h.poi.name == "zebra" && RouteExtras.beaconsAt(h.poi.pos)) })
            }
        }
        // speed bumps: one warning for a run of them, before the first
        if (bumpRunsFor !== pl || nextSign == null) {
            bumpRunsFor = pl
            fun of(kind: String) = pl.hz.filter { it.poi.kind == kind }.map { it.off to it.poi.pos }
            val signs = prefs.b(PreferenceKeys.STOP_SIGNS, true); val bumps = of("bump")
            bumpRuns = BumpWarn.runs(bumps.map { it.first })
            nextSign = NextSign(if (signs) of("stop") else emptyList(), if (signs) of("give_way") else emptyList(), bumps, if (prefs.b(PreferenceKeys.BUMPS, true)) bumpRuns else emptyList())
        }
        // the distance beside the next STOP or Give Way sign or speed bump
        nextSign?.let { ns ->
            val i = ns.next(max(progress, if (glideOnRoute && glideRoute === r) gProg else 0.0), sp)
            if (i == null) map.setSignPill(null)
            else map.setSignPill(i.pos, i.kind, NextSign.label(ns.metres, imperial, Geo.yards), if (i.run > 0.0) L.t("for {0}", Geo.fmtDist(i.run, imperial)) else "", i.kind == "bump" && BumpWarn.diamond(countryCode()))
        }
        if (sp > 6.7 && bumpRuns.isNotEmpty() && prefs.b(PreferenceKeys.BUMPS, true)) {
            // (from where your arrow is on the road, not where the last position was measured, which is up to a second behind)
            val at = max(progress, if (glideOnRoute && glideRoute === r) gProg else 0.0)
            BumpWarn.due(bumpRuns, at, sp)?.let { run ->
                if (hzAlerted.add("bumps${Math.round(run.from)}")) {
                    chime(android.media.ToneGenerator.TONE_PROP_ACK)
                    if (!following) raiseAlert("bump", if (run.count == 1) L.t("Speed bump ahead") else L.t("Speed bumps for {0}", Geo.fmtDist(run.to - run.from, imperial)), 6000)
                }
            }
        }
        // schools just ahead
        for (h in pl.hz) {
            val ahead = h.off - progress
            if (ahead < 0.0 || ahead > 320.0 || h.poi.kind == "crossing" || h.poi.kind == "rail" || h.poi.kind == "ford" || h.poi.kind == "stop") continue
            val key = "${h.poi.kind}${Math.round(h.poi.pos.lat * 1e5)},${Math.round(h.poi.pos.lon * 1e5)}"
            // (only a school close to the road: one found within 90 m, measured to the middle of its grounds, was warned about too, with
            // the school well away from the street, joel941703-hash #462)
            if (h.poi.kind == "school" && prefs.b(PreferenceKeys.SCHOOLS, true) && ahead < 300.0 && h.side < 60.0 && RouteExtras.schoolTime(now) && hzAlerted.add(key)) {
                raiseAlert("school", L.t("School ahead: {0}", h.poi.name), 5000)
                speak(L.voiced { L.t("School ahead") }, true)
            }
        }

        // clean air / low emission zones
        if (prefs.b(PreferenceKeys.ZONEWARN, true)) for ((name, off) in pl.zones) {
            val ahead = off - progress
            if (ahead in -50.0..1500.0 && zoneAlerted.add(name)) {
                raiseAlert("zone", if (ahead <= 0) L.t("You are in {0}", name) else L.t("Entering {0} in {1}", name, Geo.fmtDist(ahead, imperial)), 7000)
                speak(L.voiced { if (ahead <= 0) L.t("You are in {0}. A charge may apply.", name) else L.t("You are about to enter {0}. A charge may apply.", name) }, true)
            }
        }

        // next services (only republished when what a driver would see changes)
        // (one entry per services: the map data often has the same services twice, as the services and as its fuel station or car park,
        // or once per side of the motorway, which showed the same name twice)
        val nextSvc = ArrayList<PoiOnRoute>()
        for (sv in pl.services.filter { it.off > progress + 150.0 && it.off - progress < 130_000.0 && it.side < 400.0 }.sortedBy { it.off }) {
            val nm = sv.poi.name.lowercase().replace(Regex("\\b(services|service area|motorway services|moto|welcome break|roadchef|extra)\\b"), "").replace(Regex("[^a-z0-9]"), "")
            if (nextSvc.any { o -> Math.abs(o.off - sv.off) < 2500.0 || (nm.isNotEmpty() && o.poi.name.lowercase().replace(Regex("\\b(services|service area|motorway services|moto|welcome break|roadchef|extra)\\b"), "").replace(Regex("[^a-z0-9]"), "") == nm) }) continue
            nextSvc += sv
            if (nextSvc.size >= 1) break
        }
        var ss = nextSvc.size
        for (s in nextSvc) ss = ss * 31 + s.poi.name.hashCode() + ((s.off - progress) / 160.0).toInt()
        if (ss != servicesSig) {
            servicesSig = ss
            servicesAhead = nextSvc.map { ServiceAhead(it.poi.name, it.off - progress, pl.serviceFuel[it.poi].orEmpty(), it.poi.pos, it.off) }
        }

        // route bar markers
        if (prefs.b(PreferenceKeys.ROUTEBAR, true)) {
            val span = r.len
            val ev = ArrayList<BarEvent>()
            if (camerasOn()) for ((_, off) in routeCams) ev += BarEvent(off, "camera")
            if (myCamsOn() && mineRoute === r) for (s in mineSpans) ev += BarEvent(s.start, "camera")
            for ((inc, off, _) in incMatches) ev += BarEvent(off, if (inc.cat.contains("work", true)) "works" else "incident")
            // (services only with the services card on: switching that off in Settings didn't take them off the bar)
            if (prefs.b(PreferenceKeys.SERVICESCARD, true)) for (s in pl.services) if (s.side < 400.0) ev += BarEvent(s.off, "services")
            for (a in pl.avg) ev += BarEvent(a.start, "avg")
            for (o in pl.stops) ev += BarEvent(o, "stop")
            for ((_, o) in pl.zones) ev += BarEvent(o, "zone")
            val shown = ev.filter { it.off >= progress - 30.0 && it.off <= span }
            var bs = shown.size
            for (e in shown) bs = bs * 31 + e.off.toInt() / 50 + e.kind.hashCode()
            if (bs != barSig) { barSig = bs; barEvents = shown }
        }
    }

    fun speakForce(text: String) {
        if (!ttsReady) return
        tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "read")
    }

    /** Turn-by-turn guidance is spoken only in "all" mode; alerts are also spoken in "alerts only". */
    /** True for the engine running the Android Auto screen. */
    /** How far the media bar at the bottom of the phone's map reaches up (dp, 0 when it's not showing), so the road name pill can sit above it (GitHub #277). */
    var mediaLiftDp by mutableStateOf(0f)
    /** The portrait sheet (Settings › Screen & sizes › New portrait layout) is up: the road name pill goes in it, not over the map. */
    var portraitSheetOn by mutableStateOf(false)
    /** The portrait route layout is up: warnings pop up just under the turn card (drawn there) instead of above the trip card. */
    var alertsUnderTurn by mutableStateOf(false)
    /** The minimal view is on (the lane close-up under the turn card is left out then, so the turn card keeps its own lanes). */
    var minimalHud by mutableStateOf(false)
    /** Settings' live map preview is showing (see [previewInSettings]). */
    var settingsPreview = false
        private set

    /** Settings' live map preview opened or closed: it's re-centred on you (a map you'd moved showed the wrong place, or sky). */
    fun previewInSettings(on: Boolean) {
        settingsPreview = on
        // (leaving the settings: the map is never left in the preview's Day or Night light)
        if (!on) try { map.forceLight(null) } catch (e: Throwable) { }
        if (on && fix != null) recenter() else fix?.let { try { onPosition(it, true) } catch (e: Exception) { } }
    }
    /** The road name pill would show (worked out on the map screen), for the portrait sheet to show it in its place. */
    var cruisePillWanted by mutableStateOf(false)
    /** How wide the speedometer is (dp) when it sits in a bottom corner of the phone / head unit screen, else 0: the road name
     *  pill along the bottom keeps clear of it (a long name ran under it, ILDEMONICO #421). */
    var speedCornerDp by mutableIntStateOf(0)
    /** When the map was last moved by hand (elapsed ms), for going back to following the car once it drives off (GitHub #273). */
    @Volatile private var gestureAt = 0L
    @Volatile var isCar = false

    /** The phone keeps quiet while the car screen is connected: the car says the directions and alerts. */
    private fun quiet() = !isCar && RouteSync.carConnected()

    /**
     * The car screen with another app in front of Horizon (Waze, music) and no Horizon route: its engine keeps running, so it kept
     * calling out speed limit changes, speeding and cameras over the other app (pc4096). It stays quiet then, unless Settings ›
     * Alerts › Speed alert in the background is on. A route still speaks behind another app, as in other sat navs.
     */
    @Volatile var carHidden = false
    private fun carHiddenQuiet() = isCar && carHidden && (route == null || previewing) && !prefs.b(PreferenceKeys.BG_SPEED_ALERT, false)

    /** The phone's app is showing its own map (set by the screen; with Android Auto connected it normally shows the trip in brief). */
    @Volatile var showingMap = true

    /**
     * The phone while the car screen runs the trip and the phone isn't showing its map: it keeps following the route (so it can
     * carry on by itself when the phone is unplugged) but leaves the lookups to the car: speed limits, cameras, traffic and faster
     * routes aren't fetched twice, which halves the requests on your TomTom key and saves the phone's battery.
     */
    private fun shadow() = quiet() && !showingMap

    /** Joins a trip started on the other screen (the phone or the car): the same destination and stops, straight into guidance. */
    fun followRoute(to: Place, stops: List<Place>, eco: Boolean?) {
        val d = dest
        if (d != null && Geo.dist(d.pos, to.pos) < 30.0 && route != null) {
            // already showing this route's choice (a place shared to both screens): set off with it
            if (previewing) {
                if (eco != null) { ecoTrip = eco; if (eco != EcoPolicy.isEco(route)) selectRoute(EcoPolicy.pick(routes, eco)) }
                beginNavigation()
            }
            return
        }
        scope.launch {
            // a screen that has only just started may not know where it is yet: give the GPS a moment first
            var n = 0
            while (fix == null && n < 40) { delay(500); n++ }
            via = stops
            startRoute(to, keepVia = true, startNow = true, stay = eco, join = true)
        }
    }

    /**
     * Offline mode switched on or off: nothing goes online while it's on, and the map is drawn from the downloaded pack (or what
     * the map has stored) without trying for a signal. Switching it off picks the online map and live data straight back up.
     */
    fun setOfflineMode(on: Boolean) {
        if (Net.offline == on) return
        Net.offline = on
        styleRetry = 0
        try { applyStyle(lastDark) } catch (e: Exception) { }
    }

    /**
     * Gives the speech engine the language's voice: the first of [L.voiceLocales] it has (for Hong Kong, Cantonese before
     * Mandarin). The answer for the last one tried if none is there.
     */
    private fun setVoiceLanguage(): Int? {
        val t = tts ?: return null
        var r: Int? = null
        for (loc in L.voiced { L.voiceLocales }) {
            r = try { t.setLanguage(loc) } catch (e: Exception) { TextToSpeech.LANG_NOT_SUPPORTED }
            if (r != null && r >= TextToSpeech.LANG_AVAILABLE) return r
        }
        return r
    }

    /** The language setting changed: the directions and the voice switch to it (the voice says so if it has no voice for it). */
    fun setLanguage(setting: String) {
        if (!L.set(setting)) return
        said.clear()
        applyMapLanguage()
        val r = try { setVoiceLanguage() } catch (e: Exception) { null }
        if (r == TextToSpeech.LANG_MISSING_DATA || r == TextToSpeech.LANG_NOT_SUPPORTED)
            toast(L.t("The phone's voice has no {0} installed: add it in Settings > Sound & voice > Voice and language", L.voiced { L.locale }.getDisplayLanguage(L.locale)), 8000)
    }

    /** The voice's own language ("" for the app's), for screens in one language and directions in another (#672). */
    fun setVoiceOwn(setting: String) {
        prefs.put(PreferenceKeys.VOICE_LANG, setting)
        L.setVoice(setting)
        said.clear()
        val r = try { setVoiceLanguage() } catch (e: Exception) { null }
        if (r == TextToSpeech.LANG_MISSING_DATA || r == TextToSpeech.LANG_NOT_SUPPORTED)
            toast(L.t("The phone's voice has no {0} installed: add it in Settings > Sound & voice > Voice and language", L.voiced { L.locale }.getDisplayLanguage(L.locale)), 8000)
    }

    /** The map's place and road names in the app's language. */
    private fun applyMapLanguage() {
        try { map.setTomTomLabelLanguage(L.locale) } catch (e: Throwable) { }
    }

    // ---- the voice played by the app itself (Settings › Sound & voice › Play the voice like the chimes, bluelions25 #331) ----
    // The speech engine plays the voice from its own process, and some head units only lower the music for sound the navigation
    // app plays itself (the chimes were lowered for, the voice wasn't). With this on, the voice is made into a short sound file and
    // played here, on the voice channel, like a chime. A direction still cuts off what's being said; an alert waits its turn.
    private class ViaItem(val id: String, val file: java.io.File, var ready: Boolean = false, var failed: Boolean = false, val text: String, val duck: Boolean = true)
    private val viaQueue = java.util.ArrayDeque<ViaItem>()
    private var viaPlayer: android.media.MediaPlayer? = null
    private var viaGain: android.media.audiofx.LoudnessEnhancer? = null
    private var viaSeq = 0
    /** The app is making or playing a spoken line (counts as speaking for giving the music back). */
    @Volatile private var viaBusy = false
    private val viaMain = android.os.Handler(android.os.Looper.getMainLooper())

    /** Queues [text] to be made into a file and played; false if that couldn't be started (then it's spoken as usual). */
    private fun speakViaApp(text: String, alert: Boolean, shouldDuck: Boolean): Boolean {
        val t = tts ?: return false
        val dir = java.io.File(ctx.cacheDir, "voice").apply { mkdirs() }
        val item = synchronized(viaQueue) {
            // (nothing waiting or playing: any lines left from before, cut off part way, are cleared out)
            if (viaQueue.isEmpty() && !viaBusy) try { dir.listFiles()?.forEach { it.delete() } } catch (e: Exception) { }
            if (!alert) { for (q in viaQueue) try { q.file.delete() } catch (e: Exception) { }; viaQueue.clear(); viaMain.post { stopViaPlayer() } }
            // (never more than a few waiting: a backlog would be out of date by the time it's heard)
            while (viaQueue.size >= 4) viaQueue.pollFirst()?.let { try { it.file.delete() } catch (e: Exception) { } }
            val id = "file${++viaSeq}"
            ViaItem(id, java.io.File(dir, "$id.wav"), text = text, duck = shouldDuck).also { viaQueue.addLast(it); viaBusy = true }
        }
        val r = try { t.synthesizeToFile(text, null, item.file, item.id) } catch (e: Exception) { TextToSpeech.ERROR }
        if (r != TextToSpeech.SUCCESS) { synchronized(viaQueue) { viaQueue.remove(item); viaBusy = viaQueue.isNotEmpty() || viaPlayer != null }; return false }
        // (a speech engine that never says the file is made mustn't hold up everything after it: after 6 s it's said the usual way)
        viaMain.postDelayed({
            val stuck = synchronized(viaQueue) { if (!item.ready && viaQueue.remove(item)) true else false }
            if (stuck) { if (item.duck) duck() else if (viaPlayer == null) unduck(); try { item.file.delete() } catch (e: Exception) { }; try { tts?.speak(item.text, TextToSpeech.QUEUE_ADD, null, "nav") } catch (e: Exception) { }; playNextVia() }
        }, 6_000L)
        return true
    }

    private fun voiceFileReady(id: String, ok: Boolean) {
        synchronized(viaQueue) { viaQueue.firstOrNull { it.id == id }?.let { it.ready = true; it.failed = !ok } }
        viaMain.post { playNextVia() }
    }

    /** Plays the first line in the queue once it's made (main thread). */
    private fun playNextVia() {
        if (viaPlayer != null) return
        val item = synchronized(viaQueue) {
            val f = viaQueue.firstOrNull()
            if (f == null) { viaBusy = false; null } else if (!f.ready) null else viaQueue.pollFirst()
        } ?: return
        // Release a prior direction's focus hold before starting a queued non-ducking alert (or re-acquire if needed).
        if (item.duck) duck() else unduck()
        if (item.failed || !item.file.exists() || item.file.length() < 100) {
            // (the file couldn't be made: said the usual way instead)
            try { item.file.delete() } catch (e: Exception) { }
            try { tts?.speak(item.text, TextToSpeech.QUEUE_ADD, null, "nav") } catch (e: Exception) { }
            playNextVia(); return
        }
        try {
            val mp = android.media.MediaPlayer()
            viaPlayer = mp
            mp.setAudioAttributes(speechAttrs)
            phoneSpeaker()?.let { d -> try { mp.setPreferredDevice(d) } catch (e: Throwable) { } } // (Android 8 has no such call: an Error, not an Exception)
            mp.setDataSource(item.file.absolutePath)
            mp.setOnCompletionListener { finishVia(it, item.file) }
            mp.setOnErrorListener { m, _, _ -> finishVia(m, item.file); true }
            mp.prepare()
            // Settings › Sound & voice › Voice boost: louder than the audio's own level, for voices that come out quietly. The
            // enhancer limits the peaks rather than letting them clip
            val gainDb = prefs.i(PreferenceKeys.VOICE_GAIN, 0).coerceIn(0, 18)
            if (gainDb > 0) try { viaGain = android.media.audiofx.LoudnessEnhancer(mp.audioSessionId).apply { setTargetGain(gainDb * 100); setEnabled(true) } } catch (e: Throwable) { }
            mp.start()
        } catch (e: Exception) {
            releaseViaGain()
            viaPlayer?.let { try { it.release() } catch (x: Exception) { } }
            viaPlayer = null
            try { item.file.delete() } catch (x: Exception) { }
            playNextVia()
        }
    }

    private fun releaseViaGain() { try { viaGain?.release() } catch (e: Throwable) { }; viaGain = null }

    private fun finishVia(mp: android.media.MediaPlayer, file: java.io.File) {
        releaseViaGain()
        try { mp.release() } catch (e: Exception) { }
        if (viaPlayer === mp) viaPlayer = null
        try { file.delete() } catch (e: Exception) { }
        playNextVia()
    }

    /**
     * The phone's own speaker, when Settings › Sound & voice › Voice comes out of is "Phone speaker" (benkkwok #314): the voice
     * (played by the app, as with Play the voice like the chimes) and the chimes go there, while music carries on over Bluetooth.
     * Only on the phone itself (not for Android Auto, whose sound is the car's), and on Android 9 or later. Null otherwise.
     */
    private fun phoneSpeaker(): android.media.AudioDeviceInfo? {
        if (isCar || android.os.Build.VERSION.SDK_INT < 28 || prefs.s(PreferenceKeys.VOICE_OUT, "auto") != "phone") return null
        return try { audioMgr.getDevices(android.media.AudioManager.GET_DEVICES_OUTPUTS).firstOrNull { it.type == android.media.AudioDeviceInfo.TYPE_BUILTIN_SPEAKER } } catch (e: Exception) { null }
    }

    /** Drops what's waiting and stops what's playing (the route ended, or the app is closing). */
    private fun clearVia() {
        synchronized(viaQueue) { for (q in viaQueue) try { q.file.delete() } catch (e: Exception) { }; viaQueue.clear(); viaBusy = false }
        viaMain.post { stopViaPlayer() }
    }

    private fun stopViaPlayer() {
        val mp = viaPlayer ?: return
        viaPlayer = null
        releaseViaGain()
        try { mp.stop() } catch (e: Exception) { }
        try { mp.release() } catch (e: Exception) { }
    }

    /** A direction for a turn: said, or with "Chimes for turns" just a short chime ([chimeNow] false: no chime for this one). */
    private fun turnSay(text: String, chimeNow: Boolean = true) {
        if (soundMode != 3) speak(text) else if (chimeNow) chime(android.media.ToneGenerator.TONE_PROP_PROMPT)
    }

    fun speak(text: String, alert: Boolean = false) {
        if (quiet() || carHiddenQuiet()) return
        if (alert && walk != null && !isCar) return
        val m = soundMode
        if (m == 2 || (m != 0 && !alert) || !ttsReady) return
        // the same words twice within 6 s are one prompt said once (a prompt asked for again and again used to loop)
        val nowMs = System.currentTimeMillis()
        if (text == lastSpoken && nowMs - lastSpokenAt < 6000) return
        lastSpoken = text; lastSpokenAt = nowMs
        val ch = prefs.s(PreferenceKeys.VOICE_CHANNEL, "nav")
        if (ch != voiceChan) { voiceChan = ch; try { tts?.setAudioAttributes(speechAttrs) } catch (e: Exception) { } }
        val shouldDuck = !alert || prefs.b(PreferenceKeys.ALERT_DUCK, true)
        if (shouldDuck) duck()
        // a direction cuts off whatever is being said; an alert waits its turn, so a speed limit or camera call can no longer
        // cut a direction off half way (with limits changing often in town, some directions were never heard)
        val mode = if (alert) TextToSpeech.QUEUE_ADD else TextToSpeech.QUEUE_FLUSH
        val parts = try { foreignParts(text) } catch (e: Exception) { null }
        if (parts == null && (prefs.b(PreferenceKeys.VOICE_VIA_APP, false) || phoneSpeaker() != null) && speakViaApp(text, alert, shouldDuck)) return
        if (parts == null) { tts?.speak(text, mode, null, "nav"); return }
        // a street name in letters the voice can't read (Hebrew names with an English voice, say): it used to be skipped. Each such
        // part is said in the phone's voice for those letters, and the rest in the usual voice (Dotancom). Each part takes the
        // voice set when it's queued, so the usual voice is put back at the end.
        val t = tts ?: return
        try {
            parts.forEachIndexed { i, (part, loc) ->
                if (loc != null) t.setLanguage(loc) else setVoiceLanguage()
                t.speak(part, if (i == 0) mode else TextToSpeech.QUEUE_ADD, null, if (i == parts.lastIndex) "nav" else "part$i")
            }
        } finally {
            try { setVoiceLanguage() } catch (e: Exception) { }
        }
    }

    /** The phone voices for letters other than the Latin ones, by script (kept as found, for the next direction). */
    private val scriptVoice = HashMap<Character.UnicodeScript, Locale?>()

    /**
     * [text] cut into parts where it has words in letters the voice can't read, each with the voice to say it in (null: the usual
     * voice), or null when there are none or the phone has no voice for them (then it's said as before).
     */
    private fun foreignParts(text: String): List<Pair<String, Locale?>>? {
        val t = tts ?: return null
        val own = scriptsOf(L.voiced { L.locale.language })
        fun scriptAt(cp: Int): Character.UnicodeScript? {
            if (!Character.isLetter(cp)) return null
            val sc = Character.UnicodeScript.of(cp)
            return if (sc == Character.UnicodeScript.LATIN || sc == Character.UnicodeScript.COMMON || sc == Character.UnicodeScript.INHERITED || sc in own) null else sc
        }
        if (text.codePoints().noneMatch { scriptAt(it) != null }) return null
        val out = ArrayList<Pair<String, Locale?>>()
        val cur = StringBuilder()
        var curLoc: Locale? = null
        var i = 0
        while (i < text.length) {
            val cp = text.codePointAt(i)
            val sc = scriptAt(cp)
            // (spaces, digits and marks stay with the part they're in)
            val loc = if (sc == null) (if (Character.isLetter(cp)) null else curLoc) else scriptVoice.getOrPut(sc) { voiceFor(t, sc) }
            if (loc != curLoc && cur.isNotBlank()) { out += cur.toString() to curLoc; cur.setLength(0) }
            curLoc = loc
            cur.appendCodePoint(cp)
            i += Character.charCount(cp)
        }
        if (cur.isNotBlank()) out += cur.toString() to curLoc
        return if (out.none { it.second != null } || out.size > 12) null else out
    }

    /** The scripts a language's voice reads besides Latin ones. */
    private fun scriptsOf(lang: String): Set<Character.UnicodeScript> = when (lang) {
        "he", "iw" -> setOf(Character.UnicodeScript.HEBREW)
        "ar", "ur", "fa" -> setOf(Character.UnicodeScript.ARABIC)
        "ru", "bg", "uk", "sr", "mk", "be", "kk" -> setOf(Character.UnicodeScript.CYRILLIC)
        "el" -> setOf(Character.UnicodeScript.GREEK)
        "th" -> setOf(Character.UnicodeScript.THAI)
        "ja" -> setOf(Character.UnicodeScript.HAN, Character.UnicodeScript.HIRAGANA, Character.UnicodeScript.KATAKANA)
        "zh" -> setOf(Character.UnicodeScript.HAN)
        "ko" -> setOf(Character.UnicodeScript.HANGUL, Character.UnicodeScript.HAN)
        "hi", "mr", "ne" -> setOf(Character.UnicodeScript.DEVANAGARI)
        "kn" -> setOf(Character.UnicodeScript.KANNADA)
        "ml" -> setOf(Character.UnicodeScript.MALAYALAM)
        else -> emptySet()
    }

    /** A phone voice that reads [sc]'s letters, or null if the phone has none. */
    private fun voiceFor(t: TextToSpeech, sc: Character.UnicodeScript): Locale? {
        val tries = when (sc) {
            Character.UnicodeScript.HEBREW -> listOf(Locale("he", "IL"), Locale("iw", "IL"))
            Character.UnicodeScript.ARABIC -> listOf(Locale("ar"), Locale("ar", "SA"))
            Character.UnicodeScript.CYRILLIC -> listOf(Locale("ru", "RU"), Locale("uk", "UA"), Locale("bg", "BG"))
            Character.UnicodeScript.GREEK -> listOf(Locale("el", "GR"))
            Character.UnicodeScript.THAI -> listOf(Locale("th", "TH"))
            Character.UnicodeScript.HIRAGANA, Character.UnicodeScript.KATAKANA -> listOf(Locale.JAPAN)
            Character.UnicodeScript.HAN -> listOf(Locale.CHINA, Locale.JAPAN)
            Character.UnicodeScript.HANGUL -> listOf(Locale.KOREA)
            Character.UnicodeScript.DEVANAGARI -> listOf(Locale("hi", "IN"))
            Character.UnicodeScript.KANNADA -> listOf(Locale("kn", "IN"))
            Character.UnicodeScript.MALAYALAM -> listOf(Locale("ml", "IN"))
            Character.UnicodeScript.GEORGIAN -> listOf(Locale("ka", "GE"))
            Character.UnicodeScript.ARMENIAN -> listOf(Locale("hy", "AM"))
            Character.UnicodeScript.TAMIL -> listOf(Locale("ta", "IN"))
            Character.UnicodeScript.TELUGU -> listOf(Locale("te", "IN"))
            Character.UnicodeScript.BENGALI -> listOf(Locale("bn", "IN"))
            else -> emptyList()
        }
        return tries.firstOrNull { try { t.isLanguageAvailable(it) >= TextToSpeech.LANG_AVAILABLE } catch (e: Exception) { false } }
    }

    // ---- demo drive ----
    /** Demo drive: starts it, or ends it if it's playing (its speed has its own button now: [cycleSimSpeed]). */
    fun cycleSim() {
        val r = route
        if (r == null) { toast(L.t("Pick a destination first, then start the demo drive")); return }
        if (simMode == 0) { simMode = 1; startSim(r) } else stopSim()
    }

    /** The demo's speed: 1x, 2x, 4x and back to 1x, without restarting it. */
    fun cycleSimSpeed() { if (simMode != 0) simMode = when (simMode) { 1 -> 2; 2 -> 4; else -> 1 } }

    /** "Demo" on the route choice: the countdown (or Start) then begins the trip as a demo drive. */
    var demoNext by mutableStateOf(false)
    fun toggleDemoNext() { demoNext = !demoNext }

    /** A demo of a route planned from somewhere else is playing: it ends back on the route choice. */
    private var demoPlan = false

    /** "Demo route", on a route planned from another start: plays it straight away. */
    fun demoRoute() {
        if (!previewing || route == null || busy) return
        demoPlan = true; demoNext = true
        beginNavigation()
        if (simMode == 0) { demoPlan = false; demoNext = false }
    }

    /** Demo drive: jumps to about 250 m before the next turn (the one after, when you're already that close). */
    fun skipTurn() {
        val r = route ?: return
        if (simMode == 0 || previewing) return
        val next = r.steps.firstOrNull { it.off > simDist + 260.0 } ?: return
        simDist = max(simDist, next.off - 250.0)
        // a jump along the route on purpose: not mistaken for having left it (a far-off point on the route reads as a different
        // road), and the arrow is put there straight away rather than gliding the whole way
        trustProg = -1.0; offCount = 0
        lastIdx = r.cum.indexOfFirst { it > simDist }.let { if (it <= 0) 0 else it - 1 }.coerceAtMost(max(0, r.pts.size - 2))
        gPos = null
        val (pt, hd) = pointAt(r, simDist)
        onPosition(Fix(pt, hd, 13.0 * simMode, 0.0), false)
    }

    private fun startSim(r: Route) {
        simJob?.cancel()
        gpsLost = false
        // The demo calls the ordinary matcher as it advances. Preserve the genuine trip's
        // matching baseline so stopping the demo cannot leave the matcher at the demo endpoint.
        demoStartRoute = route
        demoStartLastIdx = lastIdx
        demoStartTrustProg = trustProg
        demoStartTrustAt = trustAt
        demoStartInitialSnapPending = initialRouteSnapPending
        demoStartGoodHead = goodHead
        val startingFix = demoGpsFix.begin(fix)
        simDist = startingFix?.let { snap(r, it.pos).progress } ?: 0.0
        following = true
        simJob = scope.launch {
            while (true) {
                val cur = route ?: break
                // (it stops short of the end, so it goes back to the route choice and not to the arrival screen)
                if (demoPlan && simDist >= cur.len - 90.0) break
                // the position moves by exactly the speed it reports, so the arrow glide never sees a gap it has to jump to close
                // (the old demo moved 16 m a second while claiming 7 m/s near a turn, which the glide "corrected" with a jump halfway round the roundabout)
                val td = turn?.dist ?: 1000.0
                val demoSpeed = (if (td < 150) 7.0 else if (td < 400) 13.0 else if (td < 1200) 20.0 else 27.0) * simMode
                simDist = min(cur.len, simDist + demoSpeed)
                val (pt, hd) = pointAt(cur, simDist)
                demoTimes = max(1, simMode)
                onPosition(Fix(pt, hd, demoSpeed, 0.0), false)
                if (simDist >= cur.len) break
                delay(1000)
            }
            finishSim(cancelJob = false)
        }
    }

    /** How many times faster than real the demo drive was going at the last position: the speed shown, and its warnings, leave it out. */
    private var demoTimes = 1
    /** Your speed to show, m/s: at 4x the demo's speedometer read 389 km/h. */
    val shownSpeed: Double? get() = fix?.let { it.speed / demoTimes }

    /** Ends simulation and returns the engine to the latest genuine GPS position. */
    private fun finishSim(cancelJob: Boolean = true) {
        if (cancelJob) simJob?.cancel()
        simJob = null
        simMode = 0
        demoTimes = 1

        // Restore the matcher baseline from before the simulated drive. Resetting to index zero
        // would be wrong for a demo started part-way through a real journey; keeping the demo's
        // final index is what made the next GPS fix snap to the demo stopping point.
        if (route === demoStartRoute) {
            lastIdx = demoStartLastIdx
            trustProg = demoStartTrustProg
            trustAt = android.os.SystemClock.elapsedRealtime()
            initialRouteSnapPending = demoStartInitialSnapPending
            goodHead = demoStartGoodHead
        } else {
            lastIdx = 0
            trustProg = -1.0
            trustAt = 0L
            initialRouteSnapPending = false
        }
        offCount = 0
        demoStartRoute = null

        val real = demoGpsFix.finish()
        if (real != null) {
            // Rebuild the glide anchors from genuine GPS too: none of the demo endpoint's
            // dead-reckoning position or progress should survive the handover.
            glideRoute = null
            glideOnRoute = false
            gPos = real.pos
            gHead = real.heading
            gSpeed = 0.0
            gProg = 0.0
            mAt = android.os.SystemClock.elapsedRealtime()
            mProg = 0.0
            mSpeed = 0.0
            mPos = real.pos; mAhead = null
            mHead = real.heading
            lastDraw = 0L; sevTick++

            // Re-run the normal position pipeline so route progress and guidance are rebuilt
            // from the restored real fix and the pre-demo matcher baseline.
            onPosition(real, true)
        }
        if (demoPlan) {
            demoPlan = false
            // back to choosing, with the same stops, time and road (not when the trip itself has just ended)
            val d = dest
            if (d != null && route != null && startFrom != null) startRoute(d, departMin, keepVia = true, preferVia = route?.let { com.headunit.launcher.ui.viaOf(it) }.orEmpty())
        }
    }

    fun stopSim() = finishSim()

    var onRoad by mutableStateOf("")
    private var limitRoad = ""
    private var roadShown = ""

    private var limitRoadAt = 0L
    private var limitRoadHead = -1.0
    private var roadCandidate = ""

    /**
     * A road name from the lookup round you. A different name only shows once a second lookup agrees, or straight away if you've
     * clearly turned (40 degrees or more), so it no longer jumps to a side road for a moment at junctions. An empty name (no road
     * found, like a car park) clears it.
     */
    private fun noteRoad(name: String, heading: Double) {
        val now = System.currentTimeMillis()
        val turned = heading >= 0 && limitRoadHead >= 0 && abs(((heading - limitRoadHead + 540.0) % 360.0) - 180.0) >= 40.0
        if (name == limitRoad || name.isBlank() || limitRoad.isBlank() || turned || name == roadCandidate) {
            limitRoad = name; roadCandidate = ""
            limitRoadAt = now; if (heading >= 0) limitRoadHead = heading
        } else roadCandidate = name
        refreshRoad()
    }

    /** The name of the road under the arrow as the map itself draws it, once it has been the same for two checks in a row. */
    private var drawnRoad = ""
    private var drawnCand = ""

    private fun drawnRoadNow(): String {
        val f = fix ?: return ""
        // (in a tunnel the roads read off the map are the ones above it)
        val here = if (deadReckoning) null else try { map.roadAt(mPos ?: f.pos, f.heading, 12.0, 35.0)?.name } catch (e: Throwable) { null }
        if (here == null) { drawnRoad = ""; drawnCand = ""; return "" }
        if (here == drawnRoad) drawnCand = ""
        else if (here == drawnCand || drawnRoad.isEmpty()) { drawnRoad = here; drawnCand = "" }
        else drawnCand = here
        return drawnRoad
    }

    /**
     * Name of the road you are on. First the road the map draws under the arrow (it changes as soon as the real road does, and
     * needs no lookup), then the route's step while navigating, then the map data round you. The route's step used to come first:
     * where the name changed without a turn it stayed on the old road until the next turn (GitHub #35, #36).
     */
    private fun refreshRoad() {
        // the map-data name is dropped once it's 45 seconds old (lookups that kept failing used to leave the last road up)
        val mapRoad = if (System.currentTimeMillis() - limitRoadAt < 45_000L) limitRoad else ""
        val drawn = if (fix != null && (fix?.speed ?: 0.0) > 1.0) drawnRoadNow() else drawnRoad
        val n = Geo.shortRoad(drawn.ifBlank { if (route != null && !previewing && onRoad.isNotBlank()) onRoad else mapRoad })
        // (the town on a line of its own under the road, so a long road name isn't cut short, desko1973 #513, #574)
        val area = if (n.isNotBlank() && prefs.b(PreferenceKeys.ROAD_AREA, false)) { lookUpRoadArea(); roadArea } else ""
        val town = if (n.contains(area, true)) "" else area
        if (townNow != town) townNow = town
        val pill = if (town.isBlank()) n else "$n\n$town"
        if (pill != roadShown) { roadShown = pill; map.setRoadName(pill) }
        if (roadNow != n) roadNow = n
    }

    /** The town or district you're in, for the road name at the bottom of the screen; "" when that is switched off or there is none. */
    var townNow by mutableStateOf("")
    private var roadArea = ""
    private var roadAreaAt: LL? = null
    private var roadAreaBusy = false
    /** Looks up the town under the arrow in the background, once you've gone 50 m from the last lookup. A wrong one is never left up. */
    private fun lookUpRoadArea() {
        val at = fix?.pos ?: return
        val last = roadAreaAt
        if (roadAreaBusy || (last != null && Geo.dist(last, at) < 50.0)) return
        roadAreaBusy = true
        scope.launch {
            val a = try { withContext(Dispatchers.IO) { Towns.at(ctx, at) } } catch (e: Exception) { null } finally { roadAreaBusy = false }
            // (not known: asked again next time round, and the last town goes once it's 500 m behind)
            if (a != null) { roadAreaAt = at; roadArea = a } else if (last == null || Geo.dist(last, at) > 500.0) roadArea = ""
        }
    }

    // the real shapes of the roundabouts ahead (see [RoundaboutShape]), by how far along the route they are; null: asked, and not known
    private var rbRoute: Route? = null
    private val rbShapes = HashMap<Double, RoundaboutShape.Shape?>()

    /** Works out the shape of the roundabout [st] in the background, once, where the route itself doesn't give it (#803). Main thread. */
    private fun roundaboutShape(r: Route, st: Step) {
        if (rbRoute !== r) { rbRoute = r; rbShapes.clear() }
        if (st.rbIn >= 0 || !st.maneuver.startsWith("ROUNDABOUT", true) || rbShapes.containsKey(st.off)) return
        rbShapes[st.off] = null
        val clockwise = roundaboutClockwise
        scope.launch {
            val s = withContext(Dispatchers.IO) { try { RoundaboutShape.of(ctx, r, st.off, clockwise) } catch (e: Exception) { null } } ?: return@launch
            if (rbRoute === r && RoundaboutShape.agrees(s, st)) rbShapes[st.off] = s
        }
    }

    /** Where the roundabout you're on is left (metres along the route): worked out once for each. */
    private var rbEnd = 0.0
    private var rbEndFor: Step? = null
    private var rbEndRoute: Route? = null
    private fun roundaboutEnd(r: Route, st: Step, next: Double): Double {
        if (rbEndFor === st && rbEndRoute === r) return rbEnd
        rbEndFor = st; rbEndRoute = r
        val ring = try { RoundaboutShape.ring(r.pts, r.cum, st.off, roundaboutClockwise)?.to ?: 0.0 } catch (e: Exception) { 0.0 }
        val out = if (ring <= 0.0 && st.rbOut >= 0.0) Geo.roundLength(st.off, r.len, st.rbOut) { pointAt(r, it).second } else 0.0
        rbEnd = RouteGuidancePolicy.roundaboutEnd(st.off, ring, out, next)
        return rbEnd
    }

    private fun withShape(r: Route, st: Step): Step {
        if (st.rbIn >= 0 || rbRoute !== r || !st.maneuver.startsWith("ROUNDABOUT", true)) return st
        val s = rbShapes[st.off] ?: return st
        return st.copy(rbIn = s.into, rbOut = s.out, rbExits = s.others)
    }

    private var laneKey: Pair<Double, LaneSec>? = null
    /** Those lanes are for a junction you drive straight on through: they show, but the map doesn't close in as if you were leaving there (#842). */
    private var laneThru = false

    private fun laneHit(dir: String, maneuver: String): Boolean {
        val m = maneuver.uppercase()
        return when {
            m.contains("U_TURN") -> dir.endsWith("U_TURN")
            m.contains("LEFT") -> dir.contains("LEFT")
            m.contains("RIGHT") -> dir.contains("RIGHT")
            else -> dir == "STRAIGHT"
        }
    }

    /** The turn [paintSec] was looked up for (its route and place), when it was last asked, and whether a lookup is running. */
    private var paintFor: Pair<Route, Double>? = null
    private var paintSec: LaneSec? = null
    /** The lane list [LaneChoice.oneSide] was last asked about, the turn it was for, and its answer. */
    private var sideFrom: LaneSec? = null
    private var sideMan = ""
    private var sideSec: LaneSec? = null
    private var paintAskAt = 0L
    private var paintTries = 0

    /**
     * The lanes for the turn [cur] from the arrows painted on the road just before it (OpenStreetMap, the same data as the lanes drawn on
     * the map), for a route that has none there. Looked up in the background, every 3 s until found (the roads ahead may still be loading).
     */
    private fun paintedLanes(r: Route, cur: Step, d: Double): LaneSec? {
        if (paintFor?.first !== r || paintFor?.second != cur.off) { paintFor = r to cur.off; paintSec = null; paintAskAt = 0L; paintTries = 0 }
        paintSec?.let { return it }
        val now = android.os.SystemClock.uptimeMillis()
        if (d > (if (laneFast) 1500.0 else 800.0) || d < 30.0 || paintTries >= 15 || now - paintAskAt < 3000L) return null
        paintAskAt = now; paintTries++
        val at = listOf(20.0, 40.0).filter { cur.off - it > 0.0 }.map { drawAt(r, cur.off - it) }
        val off = cur.off; val man = cur.maneuver; val rbTurn = cur.rbTurn
        // (where the lane beside the ones leaving usually goes both ways)
        val shared = detectedCountry.uppercase() in setOf("US", "CA", "PR")
        var how = ""
        scope.launch {
            val found = withContext(Dispatchers.Default) {
                try {
                    // (no arrows mapped there: on a motorway or main road, from how many lanes go on and how many the slip road has)
                    val arrows = at.firstNotNullOfOrNull { (p, b) -> LaneLines.turnsAt(p.lat, p.lon, b) }
                    if (arrows != null) { how = "arrows"; LaneChoice.fromPainted(arrows, man, off) }
                    else {
                        how = "lane counts"
                        at.firstNotNullOfOrNull { (p, b) -> LaneLines.exitLanesAt(p.lat, p.lon, b, shared) }?.let { LaneChoice.fromCounts(it, man, off) }
                            // (any other junction: the outside lane on the side you turn to)
                            ?: at.firstNotNullOfOrNull { (p, b) -> LaneLines.sideLanesAt(p.lat, p.lon, b) }?.let { how = "outside lane"; LaneChoice.fromSide(it, man, rbTurn, off) }
                    }
                } catch (e: Exception) { null }
            }
            if (found != null && paintFor?.first === r && paintFor?.second == off) {
                paintSec = found
                // (for the feedback report, as for the route's own lanes)
                laneNote = "Lanes for the next turn (OpenStreetMap's $how): " +
                    found.lanes.joinToString(" | ") { ln -> ln.dirs.joinToString("+") { it.lowercase() }.ifEmpty { "-" } + (ln.follow?.let { f -> " (use: ${f.lowercase()})" } ?: "") }
            }
        }
        return null
    }

    /** Paints the lane arrows on the road ahead of the junction (approximate: placed across the route line). */
    /** Set when you're on a motorway or dual carriageway: lane guidance then starts further out. */
    private var laneFast = false
    /** The junction (its distance along the route) [laneFast] was worked out for. */
    private var laneFastFor = -1.0
    /** The route's own lane list picked for a junction, that junction (its distance along the route) and the route. */
    private var laneHeld: LaneSec? = null
    private var laneHeldFor = -1.0
    private var laneHeldRoute: Route? = null
    private var earlyLaneFor = -1.0

    private fun updateLaneMarks(r: Route, cur: Step, sec: LaneSec?, d: Double) {
        // how lanes show on the map (Settings > Turn card & lanes): the close-up picture is drawn by the screen itself, so nothing
        // goes on the map for it
        val style = prefs.s(PreferenceKeys.LANE_MAP_STYLE, "lit")
        if (style != laneStyleSeen) { laneStyleSeen = style; laneKey = null; map.setLaneSign(null, emptyList()); laneSignFor = -1.0 }
        val key = if (sec != null && d < (if (laneFast) 1300.0 else 400.0) && prefs.b(PreferenceKeys.LANEMAP, true) && style != "closeup") Pair(cur.off, sec) else null
        // the route line stays in its lane until you're past the end of its ease back after the junction (clearing it as soon as
        // the lane guidance ended made the line just ahead of you jump sideways)
        // (and a new route starts clean: the old one's lane stayed drawn until you had driven as far along the new one)
        if (greenRoute != null && greenRoute !== r) { clearGreen(); map.setRouteShift(emptyList()); laneLatAt = null; laneShiftEnd = 0.0; laneKey = null }
        if (greenEnd > 0.0 && key == null && curProgress >= greenEnd) clearGreen()
        if (laneShiftEnd > 0.0 && key == null && curProgress >= laneShiftEnd) { map.setRouteShift(emptyList()); laneLatAt = null; laneShiftEnd = 0.0; turnArrowKey = -2 }
        // the lane sign goes once you're up to it
        if (laneSignFor >= 0.0 && curProgress > laneSignFor - 15.0) { map.setLaneSign(null, emptyList()); laneSignFor = -1.0 }
        if (key == laneKey) {
            // lanes drawn without the junction's road (the map hadn't shown it yet): look again, cheaply, and redraw only once it's
            // there (redrawing on every update restarted the lane blink and resent the lanes to the map each second)
            // (or the lanes round there weren't drawn yet: once they are, everything goes on them)
            if (key != null && lanePlanFor != cur.off && d > 60.0 && LaneLines.pieces !== lanePieces) {
                if (planLanes(r, cur, sec!!) == null) return
                laneRoadFor = -1.0
            } else {
            if (key == null || laneRoadFor != cur.off || d <= 80.0) return
            val (ap, ab) = drawAt(r, max(0.0, cur.off - 45.0))
            if (map.roadAt(ap, ab, maxDistance = 10.0, headingTolerance = 25.0) == null) return
            laneRoadFor = -1.0
            }
        }
        laneKey = key
        if (key == null || sec == null) {
            // (switched off, or the lanes turned out to be another junction's, while it's still well ahead)
            if (greenFor >= 0.0 && curProgress < greenFor - 30.0) clearGreen()
            map.setLaneSign(null, emptyList()); laneSignFor = -1.0
            map.setLanes(emptyList())
            if (laneShiftEnd <= 0.0 || curProgress >= laneShiftEnd) { map.setRouteShift(emptyList()); laneLatAt = null; laneShiftEnd = 0.0 }
            return
        }
        val n = sec.lanes.size
        val anyFollow = sec.lanes.any { it.follow != null }
        val activeIdx = activeLanes(sec, cur)
        val plan = planLanes(r, cur, sec)
        // Lined up with the real lanes (the ones Mapbox's map paints where it has them): the route line runs down the middle of the
        // road as mapped, so the lanes are laid out from there, at real lane widths. On a one-way road or a dual carriageway the
        // lanes are centred on the line; on a two-way road they're all on your side of it (the left in the UK).
        // the road on the approach, looked for a few places back from the junction (the nearest one may be under the junction itself)
        var road: MapBinding.RoadPiece? = null
        for (back in listOf(45.0, 80.0, 120.0, 25.0)) {
            if (road != null) break
            val (approach, approachB) = drawAt(r, max(0.0, cur.off - back))
            road = map.roadAt(approach, approachB, maxDistance = 10.0, headingTolerance = 25.0)
        }
        // Require a close, direction-compatible road match here: at exits and junctions a nearby ramp or cross-road can
        // otherwise supply the wrong one-way/road-centre metadata and offset the highlighted lane away from the route.
        // If the match is ambiguous, use the lane-relative fallback below so the route remains in the selected lane.
        // (with no road data from the map the old way is used: the lanes laid out with the lane to be in under the route line)
        // Only lined up with the road on one-way motorway and trunk carriageways (not slip roads), where the mapped line really
        // runs down the middle of the lanes. On ordinary A roads and town junctions the lanes often widen or gain a turning lane
        // that the mapped line doesn't follow, which put the lanes (and the route line moved into them) off the road; there the
        // lanes are laid out with the lane to be in under the route line, and the route line stays where it is.
        val big = road?.cls?.let { (it == "motorway" || it == "trunk") } == true
        // (the map's roads are only read close in: on a motorway, zoomed further out, they often aren't there. A motorway junction
        // is then taken as a one-way carriageway too, so its lanes are still laid out on the road)
        val aligned = (road != null && road.oneway == true && big) || (road == null && laneFast)
        // Lit lane on a road the map has: the lanes are laid out on the road itself (centred on a one-way road's line; on a two-way
        // road all on your side of its middle line) as wide as the map draws them, rather than around the route line, which is what pushed
        // them over the verge before. Only where the map has no road there is just your lane drawn, under the route line.
        val roadLaid = style == "lit" && road != null && !aligned
        val laneW = if (!aligned) (if (roadLaid) 3.3 else 3.6) else if (big) 3.6 else 3.5
        // Lined up: before a junction the mapped line runs down the middle of the main carriageway, which is the lanes that carry
        // straight on. The lanes peeling off to an exit are extra lanes beside it (at the junction Mapbox lists them all together),
        // so the straight-on lanes are centred on the line and the exit lanes sit off to their side. Centring all of them on the
        // line put every lane a lane or two out towards the exit, over the verge. A true split (no straight-on lane) stays centred.
        val throughIdx = sec.lanes.indices.filter { i -> sec.lanes[i].dirs.any { it == "STRAIGHT" } }
        val centre = if (roadLaid) (if (road?.oneway == true) (n - 1) / 2.0 else if (mirrored) -0.5 else n - 0.5)
            else if (!aligned) (if (activeIdx.isEmpty()) (n - 1) / 2.0 else activeIdx.average())
            else if (throughIdx.isNotEmpty() && throughIdx.size < n && isContiguous(throughIdx)) throughIdx.average()
            else (n - 1) / 2.0
        // each lane's middle and edges, sideways from the route line (metres, + to the right): the real ones read off the map when
        // they match the lane list, else laid out at standard widths as described above
        // Lanes are only painted on the road (and the route line moved into them) once the real lanes have been read off the
        // map and matched at 3 or more places along the approach. Everywhere else a lane sign stands over the road at the junction
        // instead, like a motorway gantry, so nothing is drawn that might not sit on the painted lanes.
        val lined = plan != null
        if (!lined && style == "sign" && curProgress < cur.off - 15.0) {
            map.setLaneSign(drawAt(r, max(0.0, cur.off - 10.0)).first, sec.lanes.mapIndexed { i, lane ->
                val active = i in activeIdx
                lane.dirs.map { dir -> dir to (active && (if (anyFollow) dir == lane.follow else laneHit(dir, cur.maneuver))) } to active
            })
            laneSignFor = cur.off
        } else { map.setLaneSign(null, emptyList()); laneSignFor = -1.0 }
        fun shifted(p: LL, brg: Double, lateral: Double): LL {
            val rad = Math.toRadians(brg + 90.0)
            return LL(p.lat + lateral * Math.cos(rad) / 111320.0, p.lon + lateral * Math.sin(rad) / (111320.0 * Math.cos(Math.toRadians(p.lat))))
        }
        val marks = ArrayList<MapBinding.LaneMark>()
        // Lit lane, where the real lanes aren't known: only the lane to use is drawn, the route line itself turned green where it is
        // (on the road), with its arrows. No other lanes, so nothing can end up over the verge.
        // every lane's arrows painted: where the real lanes are known (any style but the sign), or laid out on the road (lit lane)
        val paint = lined || (style == "lit" && (road != null || aligned) && activeIdx.isNotEmpty())
        val litOnly = style == "lit" && !paint && activeIdx.isNotEmpty()
        if (litOnly) {
            val lane = sec.lanes[activeIdx.first()]
            for (back in listOf(26.0)) {
                val off = cur.off - back
                if (off < 0) continue
                val (p, brg) = drawAt(r, off)
                lane.dirs.forEach { dir -> marks += MapBinding.LaneMark(p, brg, dir, if (anyFollow) dir == lane.follow else laneHit(dir, cur.maneuver)) }
            }
        }
        for (back in if (paint) listOf(26.0) else emptyList()) {
            val off = cur.off - back
            if (off < 0) continue
            val (p, brg) = drawAt(r, off)
            // (on the lanes drawn; where the road there has another number of them than the list, only the ones to use)
            val m = if (plan == null) List(n) { it to (it - centre) * laneW } else if (plan.arrows.size == n) plan.arrows.mapIndexed { i, x -> i to x } else plan.lit
            for ((i, x) in m) {
                val lane = sec.lanes[i]
                val at = shifted(p, brg, x)
                val active = i in activeIdx
                lane.dirs.forEach { dir ->
                    val hit = active && (if (anyFollow) dir == lane.follow else laneHit(dir, cur.maneuver))
                    marks += MapBinding.LaneMark(at, brg, dir, hit)
                }
            }
        }
        // the route line moved into the lane you need (when the lanes are lined up with the road). One sideways offset along the
        // route, used for both the route line and the turn arrow so they always meet with no step: it eases across (over up to
        // 60 m), stays in the middle of the lit-up lanes right up to the junction, then eases back onto the road's line over the first
        // 25 m after it (where the route carries on along the slip road or the main road). Before, the line only came back in the
        // last 8 m while the turn arrow, drawn on the road's own line from 38 m out, left a gap and a step where they met.
        val shift = ArrayList<LL>()
        // (straight on from one junction's lanes to the next's: the line carries on from where it is)
        val oldLat = laneLatAt?.takeIf { laneLatFor != cur.off && laneShiftEnd > curProgress }
        laneLatAt = null; laneShiftEnd = 0.0; laneLatFor = cur.off
        val oneWay = aligned || road?.oneway == true
        // (the green starts further back where the lanes run side by side for longer)
        val greenBack = if (lined || aligned) 130.0 else if (oneWay) 95.0 else 70.0
        val prevOff = r.steps.lastOrNull { it.off < cur.off - 1.0 && !it.maneuver.uppercase().startsWith("DEPART") }?.off ?: -1.0
        // (wherever the lanes are painted, so the lit lane and the route line always line up: on ordinary roads the lanes sit on
        // your side of the road's middle line, and the route line, which follows that middle line, used to stay beside them)
        var planOffs = emptyList<Double>()
        if (plan != null) {
            // the middle of one drawn lane, all the way to the junction and on along the road taken (see [LaneGuide])
            val s1 = plan.to
            // (further back on a motorway, as far as its lanes are drawn: you need to be in the lane well before the exit, #835)
            val s0 = maxOf(0.0, minOf(cur.off - 250.0, plan.from), if (prevOff >= 0.0) prevOff + 15.0 else 0.0).let { if (oldLat != null) min(it, max(0.0, curProgress - 10.0)) else it }
            val stripStart = cur.off - greenBack
            val ramp = if (stripStart - s0 >= 40.0) min(if (stripStart - s0 > 300.0) 200.0 else 90.0, stripStart - s0) else max(15.0, (cur.off - s0) * 0.5)
            val fn: (Double) -> Double = { o ->
                val f = ((o - s0) / ramp).coerceIn(0.0, 1.0).let { it * it * (3 - 2 * it) }
                if (o > s1) 0.0 else (if (f < 1.0) (oldLat?.invoke(o) ?: 0.0) * (1 - f) else 0.0) + plan.lateral(o) * f
            }
            laneLatAt = fn; laneShiftEnd = s1
            planOffs = GreenLane.steps(s0, s1, cur.off)
            val raw = planOffs.map { o -> val (p, brg) = drawAt(r, o); shifted(p, brg, fn(o)) }
            shift += if (plan.gentle) LaneGuide.glide(raw) else raw
        } else if (paint && activeIdx.isNotEmpty()) {
            // the middle of the lit-up lanes, wherever they are along the approach
            fun midAt(o: Double): Double = (activeIdx.average() - centre) * laneW
            val mid = midAt(cur.off - 40.0)
            // (on ordinary roads the move across starts 110 to 150 m out, but not before the junction before this one)
            // (from just before the lanes appear: the
            // lane list often only starts at the junction itself, which left too little room and the line didn't move over at all)
            val s0 = maxOf(0.0, cur.off - (if (aligned) 250.0 else if (oneWay) 150.0 else 110.0), if (prevOff >= 0.0) prevOff + 15.0 else 0.0)
            val s1 = min(r.len, cur.off + 25.0)
            // (fully in the lane by the time it turns green, when there's room; else over the first half)
            val stripStart = cur.off - greenBack
            val ramp = if (stripStart - s0 >= 20.0) min(60.0, stripStart - s0) else max(10.0, (cur.off - s0) * 0.5)
            if (maxOf(Math.abs(mid), Math.abs(midAt(cur.off - 100.0)), Math.abs(midAt(cur.off - 10.0))) > 0.3 && cur.off - s0 > 30.0) {
                val fn: (Double) -> Double = { o ->
                    val inF = ((o - s0) / ramp).coerceIn(0.0, 1.0)
                    val outF = ((s1 - o) / 35.0).coerceIn(0.0, 1.0)     // from 10 m before the junction to 25 m after it
                    val f = minOf(inF, outF)
                    midAt(min(o, cur.off)) * f * f * (3 - 2 * f)
                }
                laneLatAt = fn; laneShiftEnd = s1
                for (o in GreenLane.steps(s0, s1, cur.off)) { val (p, brg) = drawAt(r, o); shift += shifted(p, brg, fn(o)) }
            }
        }
        // (a U-turn really does go back on itself)
        val uTurn = cur.maneuver.uppercase().contains("U_TURN")
        map.setRouteShift(if (uTurn) shift else MapRouteGeometry.tidyTurn(shift))
        // the green lane: the route line as it now runs, from before the junction to just round the turn (further round a roundabout)
        val span = if (paint || litOnly) GreenLane.span(cur.off, prevOff, greenBack, if (cur.maneuver.uppercase().startsWith("ROUNDABOUT")) 70.0 else 32.0, r.len) else null
        if (span != null) {
            val lat = laneLatAt
            // (a piece of the line itself where that was evened out, so the green lies exactly on it)
            val pts = if (plan?.gentle == true) shift.filterIndexed { i, _ -> planOffs[i] in span.first..span.second } else GreenLane.steps(span.first, span.second, cur.off).map { o -> val (p, brg) = drawAt(r, o); lat?.let { shifted(p, brg, it(o)) } ?: p }
            // (rounded at the corner exactly as the route line under it is)
            // the light over the lane or lanes to use: as wide as they are drawn, where they are known; else round the line itself
            val band = if (plan == null) emptyList() else GreenLane.steps(span.first, min(span.second, plan.to), cur.off).map { o ->
                val (p, brg) = drawAt(r, o); shifted(p, brg, plan.bandMid(o)) }.let { if (plan.gentle) LaneGuide.glide(it) else it }
            map.setGreenLane(if (uTurn || lat == null) pts else MapRouteGeometry.tidyTurn(pts), if (uTurn) band else MapRouteGeometry.tidyTurn(band), plan?.bandWidth ?: 0.0); greenFor = cur.off; greenEnd = span.second; greenRoute = r
        } else clearGreen()
        map.setLanes(marks)
        // The map's roads are only known close in (they're read off the screen), so 400 m out the junction's road often isn't there
        // yet, and the lanes fell back to just your lane, with the route line left where it was, for that whole junction ("sometimes
        // the route line moves over and sometimes it doesn't"). Until the road is found, the lanes are worked out again on the next
        // update, until 80 m out.
        laneRoadFor = if (road == null && !lined && !aligned && style == "lit" && d > 80.0) cur.off else -1.0
    }

    /** The lanes to be in: the ones marked for this turn. */
    private fun activeLanes(sec: LaneSec, cur: Step): List<Int> {
        val follow = sec.lanes.any { it.follow != null }
        return sec.lanes.indices.filter { i -> val ln = sec.lanes[i]; if (follow) ln.follow != null else ln.dirs.any { laneHit(it, cur.maneuver) } }
    }

    /** The junction [planLanes] last found drawn lanes for, and the drawn lanes it last looked in. */
    private var lanePlanFor = -1.0
    private var lanePieces: List<LaneShapes.Piece>? = null
    private var laneLatFor = -1.0
    private var laneDiagFor = -1.0
    /** The lanes to be in, on the lanes as the map draws them (see [LaneGuide]); null where it draws none on the way in. */
    private fun planLanes(r: Route, cur: Step, sec: LaneSec): LaneGuide.Plan? {
        val pieces = LaneLines.pieces; lanePieces = pieces; lanePlanFor = -1.0
        val use = activeLanes(sec, cur)
        val m = cur.maneuver.uppercase()
        val side = if (m.contains("LEFT")) -1 else if (m.contains("RIGHT")) 1 else 0
        val prev = r.steps.lastOrNull { it.off < cur.off - 1.0 && !it.maneuver.uppercase().startsWith("DEPART") }?.off ?: -1.0
        val p = try { LaneGuide.plan(pieces, cur.off, sec.lanes.size, use, side, prev, r.len, mirrored,
            { drawAt(r, it) }, if (laneFast) LaneGuide.FAST_BACK else 260.0, LaneGuide.nextSide(r.steps, cur.off)) } catch (e: Exception) { null }
        laneDiag = if (p == null) "Lane data: no lanes drawn here (laid out from the road's line)" else "Lane data: on the lanes drawn (${sec.lanes.size} listed" + (if (p.arrows.isEmpty()) ", another number drawn)" else ")")
        if (laneDiagFor != cur.off && (p != null || pieces.isNotEmpty()) && prefs.b(PreferenceKeys.DEMO, false) && prefs.b(PreferenceKeys.HD_LANE_DIAGNOSTICS, false)) { laneDiagFor = cur.off; toast(laneDiag, 5000) }
        if (p != null) lanePlanFor = cur.off
        return p
    }

    /** The green lane on the map: the junction it's for and where it ends (metres along [greenRoute]); -1 and 0 for none. */
    private var greenFor = -1.0
    private var greenEnd = 0.0
    private var greenRoute: Route? = null
    private fun clearGreen() { if (greenRoute == null) return; map.setGreenLane(emptyList()); greenFor = -1.0; greenEnd = 0.0; greenRoute = null }

    /** The sideways offset (metres, + to the right) of the route line in the lane you need, by distance along the route; null when none. */
    private var laneLatAt: ((Double) -> Double)? = null
    /** The last lane list shown, as the route data gave it (for the feedback report). */
    var laneNote = ""
        private set
    /** The last roundabout ahead, as the route data gave it (for the feedback report, #589). */
    var rbNote = ""
        private set
    /** (the roundabout [rbNote] was written for, so it isn't rebuilt every second on the way to it) */
    private var rbNoteFor = -1.0
    /** What the last look for the real lanes found (for Demo mode and the feedback report). */
    var laneDiag = ""
        private set
    /** The junction whose lanes were drawn before its road was found on the map (looked for again as you get closer); −1 for none. */
    private var laneRoadFor = -1.0
    /** The lane style last drawn with ("lit", "closeup" or "sign"): a change redraws the junction's lanes. */
    private var laneStyleSeen = ""
    /** The junction the lane sign is standing at (−1 for none). */
    private var laneSignFor = -1.0

    /** Where along the route that offset has eased back to nothing (0 when there's none). */
    private var laneShiftEnd = 0.0

    /** True when the lane numbers follow on from each other (2, 3, 4), so they form one block of lanes. */
    private fun isContiguous(idx: List<Int>): Boolean = idx.isNotEmpty() && idx.last() - idx.first() == idx.size - 1

    /** Index of the last route point at or before [d] metres along the route. */
    private fun idxAt(r: Route, d: Double): Int {
        val c = r.cum
        var lo = 0; var hi = c.size - 1
        while (lo < hi) { val m = (lo + hi + 1) ushr 1; if (c[m] <= d) lo = m else hi = m - 1 }
        return lo
    }

    private var gDoneAt = 0L
    private var doneShown = false
    private var doneRoute: Route? = null
    private var doneProg = 0.0
    private var doneStart = 0.0

    private fun updateDone(r: Route, prog: Double) {
        // grey right back to where the blue line starts (it's drawn from a little behind the car), so no blue shows behind you;
        // with the whole route on screen (map moved by hand), the whole driven part is grey
        val start = if (!following) 0.0 else max(0.0, min(prog - 800.0, lastDrawProg - 950.0))
        if (prog - start < 2.0) { if (doneShown) { map.setDone(emptyList()); doneShown = false }; return }
        // nothing moved (standing still): the line isn't sent to the map again, which re-parsed its tiles about three times a second
        // (stingone #463)
        if (doneShown && r === doneRoute && abs(prog - doneProg) < 1.0 && abs(start - doneStart) < 1.0) return
        doneRoute = r; doneProg = prog; doneStart = start
        map.setDone(slice(r, start, prog)); doneShown = true
    }

    private var junctionFor: Pair<Route, Int>? = null
    private var junctionTryAt = 0L
    @Volatile private var junctionVal: Pair<Pair<Route, Int>, TileRoads.Junction?>? = null

    /** The map's junction at an exit the route has no number for (see [JunctionNames]); looked up once per exit, in the background. */
    private fun junctionAt(r: Route, off: Double, d: Double): TileRoads.Junction? {
        val key = r to off.toInt()
        junctionVal?.let { if (it.first.first === r && it.first.second == key.second) return it.second }
        if (d > JunctionNames.FROM) return null
        val now = android.os.SystemClock.uptimeMillis()
        val same = junctionFor?.let { it.first === r && it.second == key.second } == true
        if (same && now < junctionTryAt) return null
        junctionFor = key; junctionTryAt = now + 20_000L
        val p = RouteLimitsAhead.pointAt(r, off) ?: return null
        scope.launch(Dispatchers.IO) {
            val all = StreetEnds.junctions(ctx, p, JunctionNames.REACH) ?: return@launch
            junctionVal = key to JunctionNames.pick(p, all)
        }
        return null
    }

    private fun pointAt(r: Route, d: Double): Pair<LL, Double> {
        val c = r.cum
        var lo = 0; var hi = c.size - 1
        while (lo < hi - 1) { val m = (lo + hi) ushr 1; if (c[m] <= d) lo = m else hi = m }
        val seg = (c[hi] - c[lo]).takeIf { it > 0 } ?: 1.0
        val t = ((d - c[lo]) / seg).coerceIn(0.0, 1.0)
        val a = r.pts[lo]; val b = r.pts[hi]
        return Pair(LL(a.lat + (b.lat - a.lat) * t, a.lon + (b.lon - a.lon) * t), Geo.bearing(a, b))
    }
}

/** What the Android Auto screen last looked like to the app (its size, the visible area it reported, where the cards were), for the
 *  feedback report, which is made on the phone. */
object CarDiag {
    @Volatile var screen = ""
    /** The last "stable area" Android Auto gave: the part free even with all its buttons up. */
    @Volatile var stable = ""
    @Volatile var shift = ""
    @Volatile var cluster = ""
    @Volatile var gps = ""
}

/** What the car itself reports over Android Auto (Car App API 3), shared by the car's and the phone's engines. */
object CarData {
    /** Battery %, or null when the car gives none (the one set on the route options is used then). */
    var soc by mutableStateOf<Int?>(null)
    /** Runtime permissions (granted through Android Auto) for the car's speed and its battery level. */
    const val CAR_SPEED = "com.google.android.gms.permission.CAR_SPEED"
    const val CAR_FUEL = "com.google.android.gms.permission.CAR_FUEL"
}

/**
 * About how many pixels of a screen the picture moves between two places of the camera: the distance at that zoom, and how far the edge of
 * the screen ([half] pixels from the middle) moves with a turn, a tilt, a zoom or a shift.
 */
internal fun glideStep(lat0: Double, lon0: Double, lat1: Double, lon1: Double, zoom: Double, turn: Double, tilt: Double, dz: Double, dPad: Double, dSide: Double, half: Double): Double {
    // (a point of the map is counted as two pixels, and near the bottom of a tilted view it is drawn larger)
    val mpp = 78271.517 * Math.cos(Math.toRadians(lat1)) / Math.pow(2.0, zoom) / 2.5
    val e = (lon1 - lon0) * 111320.0 * Math.cos(Math.toRadians(lat1)); val n = (lat1 - lat0) * 110574.0
    return Math.hypot(e, n) / mpp + (Math.abs(Math.toRadians(turn)) + Math.abs(Math.toRadians(tilt)) + Math.abs(dz) * 0.7 + Math.abs(dPad) + Math.abs(dSide)) * half
}
