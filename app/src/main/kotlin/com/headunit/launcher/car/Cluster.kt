package com.headunit.launcher.car

import android.app.Presentation
import android.graphics.Rect
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.os.Handler
import android.os.Looper
import android.widget.FrameLayout
import androidx.car.app.AppManager
import androidx.car.app.CarContext
import androidx.car.app.Screen
import androidx.car.app.Session
import androidx.car.app.SurfaceCallback
import androidx.car.app.SurfaceContainer
import androidx.car.app.model.Action
import androidx.car.app.model.ActionStrip
import androidx.car.app.model.Template
import androidx.car.app.navigation.model.NavigationTemplate
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.headunit.launcher.CarDiag
import com.headunit.launcher.LL
import com.headunit.launcher.NavEngine
import com.headunit.launcher.PreferenceKeys
import com.headunit.launcher.Prefs

/**
 * The main car screen's engine, for the driver's display to follow (each Android Auto screen gets its own session, and they can't
 * reach each other otherwise). Null while the main car screen isn't running.
 */
object ClusterLink {
    @Volatile var engine: NavEngine? = null
    /** Day or night as the main car screen has it now (its Day / Night / phone / sun setting included); null while that screen isn't running. */
    @Volatile var dark: Boolean? = null
}

/**
 * The driver's display (the screen behind the steering wheel), on cars whose Android Auto offers it to navigation apps.
 * Android Auto only shows map tiles there, so this is just the map: Mapbox's plain 2D driving map (much lighter for the phone to
 * draw than the 3D one on the main screen), following your position, heading and route from the main car screen. It can be the
 * only Android Auto screen the app has (when the main screen is showing another app); then it shows the map where you last were.
 * Switched off in the car's Settings > Map on the driver's display.
 */
class ClusterSession : Session() {
    private var surface: ClusterSurface? = null

    override fun onCreateScreen(intent: android.content.Intent): Screen {
        val s = ClusterSurface(carContext)
        surface = s
        try { carContext.getCarService(AppManager::class.java).setSurfaceCallback(s) } catch (e: Exception) { }
        lifecycle.addObserver(object : DefaultLifecycleObserver {
            override fun onDestroy(owner: LifecycleOwner) { try { s.release() } catch (e: Exception) { } }
        })
        return ClusterScreen(carContext)
    }
}

/** The driver's display only shows the map: the template is just there because Android Auto needs one. */
class ClusterScreen(carContext: CarContext) : Screen(carContext) {
    override fun onGetTemplate(): Template = NavigationTemplate.Builder()
        .setActionStrip(ActionStrip.Builder().addAction(Action.Builder().setTitle("Horizon Nav").setOnClickListener { }.build()).build())
        .build()
}

class ClusterSurface(private val carContext: CarContext) : SurfaceCallback {
    private var display: VirtualDisplay? = null
    private var presentation: Presentation? = null
    private var map: ClusterMap? = null
    private val main = Handler(Looper.getMainLooper())
    private var width = 1
    private var height = 1
    private var routeShown: List<LL>? = null
    private var dark: Boolean? = null
    private var running = false
    /** The map needs a lifecycle to attach to (there's no activity on the driver's display): without it, it crashed the app. */
    private val owner = CarComposeOwner()
    @Volatile private var closing = false

    private val prefs: Prefs by lazy { Prefs(carContext.applicationContext) }

    override fun onSurfaceAvailable(surfaceContainer: SurfaceContainer) {
        // switched off in the car's settings: nothing is drawn (Android Auto shows its own plain screen)
        if (!prefs.b(PreferenceKeys.CLUSTER_MAP, true)) return
        val s = surfaceContainer.surface ?: return
        width = surfaceContainer.width.coerceAtLeast(1); height = surfaceContainer.height.coerceAtLeast(1)
        val existing = display
        if (existing != null) {
            existing.surface = s
            existing.resize(width, height, surfaceContainer.dpi)
            map?.start()
            start()
            return
        }
        try {
            val dm = carContext.getSystemService(DisplayManager::class.java)
            val vd = dm.createVirtualDisplay("HorizonNavCluster", width, height, surfaceContainer.dpi, s, DisplayManager.VIRTUAL_DISPLAY_FLAG_OWN_CONTENT_ONLY)
            display = vd
            // (kept open if the driver's display changes size, as the main car screen's is: Android would otherwise close it)
            val p = object : Presentation(carContext, vd.display) {
                override fun cancel() { if (closing) super.cancel() }
            }
            val dens = p.context.resources.displayMetrics.density
            // Fork FR : un petit écran conducteur (la carte Android Auto de MG4Dash, 595 × 410) a la carte et la flèche
            // réduites avec lui
            small = (minOf(width, height) / 720f).coerceIn(0.55f, 1f)
            // the lightest map: flat, with only the route and your arrow (it's a second map for the phone to draw, beside the main one)
            val m = ClusterMap(p.context)
            // (a new card: its colour, size, arrow and words all set afresh, or it stayed hidden until the words next changed)
            arrowSet = -1; turnColSet = 0; barText = ""; barSize = 0f; barAt = 0L
            val root = FrameLayout(p.context)
            root.addView(m.mapView, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT))
            // the turn card, only with a route: green like the main screen's turn card (the arrow in a darker square, the distance and
            // the road), with time left · distance · arrival under it. Its place from the car's settings (Driver's display card), as the
            // car's own pictures cover different parts of the display in each car (#566). (It began at the bottom with only the trip
            // figures, where a Renault Captur's own bar hid it, joel941703-hash #430; then at the top, where a Cupra's lane picture
            // and speed sign hid it)
            val ctx = p.context
            val card = android.widget.LinearLayout(ctx).apply {
                orientation = android.widget.LinearLayout.VERTICAL
                background = android.graphics.drawable.GradientDrawable().apply { cornerRadius = 12f * dens; setColor(0xE610151D.toInt()) }
                clipToOutline = true
                visibility = android.view.View.GONE
            }
            val turnRow = android.widget.LinearLayout(ctx).apply {
                orientation = android.widget.LinearLayout.HORIZONTAL
                gravity = android.view.Gravity.CENTER_VERTICAL
                setBackgroundColor(0xFF127A6C.toInt())
                val pd = (6 * dens).toInt(); setPadding(pd, pd, (12 * dens).toInt(), pd)
            }
            fun label(bold: Boolean) = android.widget.TextView(ctx).apply {
                setTextColor(android.graphics.Color.WHITE)
                if (bold) typeface = android.graphics.Typeface.create(android.graphics.Typeface.DEFAULT, android.graphics.Typeface.BOLD)
                maxLines = 1; ellipsize = android.text.TextUtils.TruncateAt.END
            }
            // the turn's arrow picture, the same notched arrows as the main screen's turn card, on the card's own colour (it was a plain
            // text arrow on a darker square, GitHub #602)
            val arrow = android.widget.ImageView(ctx).apply {
                scaleType = android.widget.ImageView.ScaleType.FIT_CENTER
                setColorFilter(android.graphics.Color.WHITE)
                val pd = (4 * dens).toInt(); setPadding(pd, pd, pd, pd)
            }
            val words = android.widget.LinearLayout(ctx).apply { orientation = android.widget.LinearLayout.VERTICAL; setPadding((8 * dens).toInt(), 0, 0, 0) }
            val dist = label(true); val street = label(false).apply { alpha = 0.9f }
            words.addView(dist); words.addView(street)
            val box0 = (18f * 2.1f * dens).toInt()
            turnRow.addView(arrow, android.widget.LinearLayout.LayoutParams(box0, box0)); turnRow.addView(words)
            val trip = label(true).apply {
                gravity = android.view.Gravity.CENTER
                val ph = (10 * dens).toInt(); val pv = (3 * dens).toInt(); setPadding(ph, pv, ph, pv)
            }
            card.addView(turnRow, android.widget.LinearLayout.LayoutParams(android.widget.LinearLayout.LayoutParams.MATCH_PARENT, android.widget.LinearLayout.LayoutParams.WRAP_CONTENT))
            card.addView(trip, android.widget.LinearLayout.LayoutParams(android.widget.LinearLayout.LayoutParams.MATCH_PARENT, android.widget.LinearLayout.LayoutParams.WRAP_CONTENT))
            root.addView(card, FrameLayout.LayoutParams(FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT, android.view.Gravity.TOP or android.view.Gravity.CENTER_HORIZONTAL).apply { topMargin = (8 * dens).toInt() })
            // (placed again once it has its size, so the bottom setting keeps it just inside the display)
            card.addOnLayoutChangeListener { _, _, t, _, b, _, ot, _, ob -> if (b - t != ob - ot) main.post { placeCard() } }
            // Fork FR : la limitation, en petit en bas à gauche (rond blanc cerclé de rouge, rouge pâle quand vous la dépassez)
            val lim = android.widget.TextView(ctx).apply {
                gravity = android.view.Gravity.CENTER
                setTextColor(0xFF111111.toInt())
                typeface = android.graphics.Typeface.create(android.graphics.Typeface.DEFAULT, android.graphics.Typeface.BOLD)
                includeFontPadding = false
                visibility = android.view.View.GONE
            }
            val limPx = (58 * dens * small).toInt().coerceAtLeast((40 * dens).toInt())
            lim.setTextSize(android.util.TypedValue.COMPLEX_UNIT_PX, limPx * 0.40f)
            root.addView(lim, FrameLayout.LayoutParams(limPx, limPx, android.view.Gravity.BOTTOM or android.view.Gravity.START).apply {
                leftMargin = (8 * dens).toInt(); bottomMargin = (34 * dens).toInt() // (au-dessus du logo MapLibre)
            })
            limitView = lim; limitPx = limPx
                        cardView = card; cardTurn = turnRow; cardArrow = arrow; cardDist = dist; cardStreet = street; cardTrip = trip; barDens = dens
            owner.start()
            root.setViewTreeLifecycleOwner(owner)
            root.setViewTreeSavedStateRegistryOwner(owner)
            root.setViewTreeViewModelStoreOwner(owner)
            p.setContentView(root)
            p.show()
            m.start()
            presentation = p; map = m
            start()
        } catch (e: Exception) { android.util.Log.w("CarNav", "couldn't put the map on the driver's display", e) }
    }

    override fun onSurfaceDestroyed(surfaceContainer: SurfaceContainer) {
        stop()
        map?.pause()
        display?.surface = null
    }

    override fun onVisibleAreaChanged(visibleArea: Rect) {
        val m = map ?: return
        CarDiag.cluster = "${width}x$height, visible ${visibleArea.left},${visibleArea.top},${visibleArea.right},${visibleArea.bottom}"
        if (visibleArea.width() <= width * 0.3 || visibleArea.height() <= height * 0.3) return
        m.viewInset = Rect(visibleArea.left.coerceAtLeast(0), visibleArea.top.coerceAtLeast(0),
            (width - visibleArea.right).coerceAtLeast(0), (height - visibleArea.bottom).coerceAtLeast(0))
        visible = Rect(visibleArea)
        placeCard()
    }
    private var cardView: android.widget.LinearLayout? = null
    private var limitView: android.widget.TextView? = null
    private var limitPx = 0
    private var limitSet = ""
    private var camsSet: List<LL>? = null
    private var sevSet: IntArray? = null
    private var trafficSet: Boolean? = null
    private var cardTurn: android.view.View? = null
    private var cardArrow: android.widget.ImageView? = null
    private var cardDist: android.widget.TextView? = null
    private var cardStreet: android.widget.TextView? = null
    private var cardTrip: android.widget.TextView? = null
    private var barDens = 1f
    private var barText = ""
    private var barSize = 0f
    private var barAt = 0L
    /** The part of the display the car shows (null: all of it), and the card's place set in the car's settings (0 top to 100 bottom). */
    private var visible: Rect? = null
    private var cardPos = -1

    /** The turn card inside the part of the display the driver can see, centred across it, as high or low as set. */
    private fun placeCard() {
        val v = cardView ?: return
        try {
            val area = visible ?: Rect(0, 0, width, height)
            val top = area.top.coerceAtLeast(0); val bottom = area.bottom.coerceAtMost(height).coerceAtLeast(top + 1)
            val gap = (8 * barDens).toInt()
            val room = (bottom - top - 2 * gap - v.height).coerceAtLeast(0)
            val pos = prefs.i(PreferenceKeys.CLUSTER_CARD_POS, 0).coerceIn(0, 100)
            val lp = v.layoutParams as FrameLayout.LayoutParams
            lp.topMargin = top + gap + room * pos / 100
            val shift = (area.left.coerceAtLeast(0) - (width - area.right).coerceAtLeast(0)) / 2
            lp.leftMargin = shift.coerceAtLeast(0); lp.rightMargin = (-shift).coerceAtLeast(0)
            // (never wider than the part that shows: a long road name ends in "…")
            val maxW = (area.width() - 2 * gap).coerceAtLeast((120 * barDens).toInt())
            cardTrip?.maxWidth = maxW
            cardStreet?.maxWidth = (maxW - (cardArrow?.width ?: 0) - (24 * barDens).toInt()).coerceAtLeast((60 * barDens).toInt())
            v.layoutParams = lp
        } catch (e: Exception) { }
    }

    override fun onStableAreaChanged(stableArea: Rect) {}

    // ---- following the main car screen: about 15 times a second (smooth enough for a small screen, and light on the phone) ----
    private val tick = object : Runnable {
        override fun run() {
            if (!running) return
            try { follow() } catch (e: Exception) { }
            main.postDelayed(this, 66L)
        }
    }

    private fun start() { if (!running) { running = true; main.post(tick) } }
    private fun stop() { running = false; main.removeCallbacks(tick) }

    private fun follow() {
        val m = map ?: return
        val e = ClusterLink.engine
        // day or night the same as the main car screen (it used to ask the driver's display alone, which could stay on night all day),
        // with Mapbox's driving map in the matching colours
        // Fork FR : sans écran principal connu, le même choix que lui (« sun » par défaut, comme CarNav) : la carte restait
        // sombre en plein jour, l'écran conducteur suivant le mode nuit de la voiture quand l'écran principal suit le soleil
        val night = ClusterLink.dark ?: when (prefs.s(PreferenceKeys.CARTHEME, "sun")) {
            "day" -> false
            "night", "dusk" -> true
            "phone" -> try {
                (android.content.res.Resources.getSystem().configuration.uiMode and android.content.res.Configuration.UI_MODE_NIGHT_MASK) ==
                    android.content.res.Configuration.UI_MODE_NIGHT_YES
            } catch (x: Exception) { carContext.isDarkMode }
            "sun" -> sunDark() ?: try { carContext.isDarkMode } catch (x: Exception) { true }
            else -> try { carContext.isDarkMode } catch (x: Exception) { true }
        }
        // (the free OpenStreetMap map from OpenFreeMap, in the car's day or night colours)
        m.setNight(night)
        val st = e?.clusterState()
        val pos = st?.first ?: lastKnown() ?: return
        val bearing = st?.second ?: 0.0
        val route = st?.third ?: emptyList()
        // Fork FR : l'itinéraire avec les couleurs du trafic et les radars, comme sur l'écran principal
        val sev = if (route.isNotEmpty()) e?.clusterSev else null
        if (route !== routeShown || sev !== sevSet) {
            routeShown = route; sevSet = sev
            try { m.setRoute(route, sev) } catch (x: Exception) { }
        }
        val cams = e?.clusterCams ?: emptyList()
        if (cams != camsSet) { camsSet = cams; try { m.setCameras(cams) } catch (x: Exception) { } }
        val lv = limitView
        if (lv != null) {
            val n = e?.clusterLimit
            val over = e?.overLimit == true
            val key = "$n|$over"
            if (key != limitSet) {
                limitSet = key
                if (n == null) lv.visibility = android.view.View.GONE
                else {
                    lv.text = n.toString()
                    lv.setTextSize(android.util.TypedValue.COMPLEX_UNIT_PX, limitPx * (if (n >= 100) 0.34f else 0.42f))
                    lv.background = android.graphics.drawable.GradientDrawable().apply {
                        shape = android.graphics.drawable.GradientDrawable.OVAL
                        setColor(if (over) 0xFFFFC9C9.toInt() else android.graphics.Color.WHITE)
                        setStroke((limitPx * 0.11f).toInt().coerceAtLeast(3), 0xFFD32F2F.toInt())
                    }
                    lv.visibility = android.view.View.VISIBLE
                }
            }
        }
        // the arrow follows the car screen's Arrow size (it used to stay at the map's own, much bigger, size on the driver's display)
        val arrowPct = prefs.i(PreferenceKeys.CAR_ARROW_SIZE, 100).coerceIn(30, 180)
        if (arrowPct != arrowSet) { arrowSet = arrowPct; try { m.setArrowScale(0.8f * arrowPct / 100f * small) /* fork FR : plus petite sur l'écran de la MG4 */ } catch (x: Exception) { } }
        m.setMe(pos, bearing)
        // further out than before (it was too close to be much use, GitHub), a little closer with a route for the next turn, easing out
        // at speed so there's more road ahead, and Closer / Further from the car's settings
        val kmh = (e?.fix?.speed ?: 0.0) * 3.6
        val speedOut = ((kmh - 50.0) / 70.0).coerceIn(0.0, 1.0) * 0.8
        val user = prefs.i(PreferenceKeys.CLUSTER_ZOOM, 0).coerceIn(-2, 1) * 0.7
        // (closer as a turn comes up, as on the main screen: a little in the last 300 m, #430)
        val turnIn = e?.turn?.takeIf { route.isNotEmpty() }?.let { ((300.0 - it.dist) / 300.0).coerceIn(0.0, 1.0) * 0.7 } ?: 0.0
        val target = (if (route.isNotEmpty()) 15.1 else 14.7) - speedOut + user + turnIn
        // eased, so the speed part doesn't make the map breathe in and out
        zoomNow = if (zoomNow < 0) target else zoomNow + (target - zoomNow) * 0.05
        m.cameraSet(pos, bearing, 40.0, zoomNow, 0.35)
        updateTripBar(e, route.isNotEmpty())
    }

    /** The turn card: the next turn (arrow, distance, road) over time left · distance · arrival, refreshed once a second (only redrawn when they change). */
    private fun updateTripBar(e: NavEngine?, routing: Boolean) {
        val card = cardView ?: return
        val now = android.os.SystemClock.uptimeMillis()
        if (now - barAt < 1000L) return
        barAt = now
        // moved in the car's settings: put where it was asked
        val pos = prefs.i(PreferenceKeys.CLUSTER_CARD_POS, 0).coerceIn(0, 100)
        if (pos != cardPos) { cardPos = pos; placeCard() }
        val eta = if (routing) e?.eta else null
        val imp = e?.imperial == true
        val turn = if (eta != null) e?.turn else null
        val tripText = if (eta == null) "" else try {
            listOf(com.headunit.launcher.Geo.fmtDur(eta.secs), com.headunit.launcher.Geo.fmtDist(eta.dist, imp), eta.arrive).joinToString(" · ")
        } catch (x: Exception) { "" }
        // (at a roundabout, which exit: the arrow alone didn't say, joel941703-hash #587)
        val turnText = if (turn == null) "" else try {
            val rbExit = if (turn.maneuver.uppercase().startsWith("ROUNDABOUT") && turn.exit > 0) com.headunit.launcher.L.t("Take exit {0}", turn.exit) else ""
            val road = listOf(rbExit, turn.street.take(32)).filter { it.isNotBlank() }.joinToString(" · ")
            turn.maneuver + "|" + com.headunit.launcher.Geo.fmtDist(turn.dist, imp) + "|" + road
        } catch (x: Exception) { "" }
        // (the writing's size from Android Auto's settings: it was a fixed 13, very small on some cars, joel941703-hash #451)
        val size = when (prefs.i(PreferenceKeys.CLUSTER_TEXT, 0).coerceIn(-1, 2)) { -1 -> 14f; 1 -> 22f; 2 -> 28f; else -> 18f }
        if (size != barSize) {
            barSize = size
            val dip = android.util.TypedValue.COMPLEX_UNIT_DIP
            cardDist?.setTextSize(dip, size * 1.1f)
            cardStreet?.setTextSize(dip, size * 0.8f); cardTrip?.setTextSize(dip, size * 0.85f)
            cardArrow?.let { a -> val box = (size * 2.1f * barDens).toInt(); a.layoutParams = android.widget.LinearLayout.LayoutParams(box, box) }
        }
        // the card's colour as on the main screen: Settings › Map look › Turn card colour, or the road signs' colours for the country
        // and the road (GitHub #602)
        val cardCol = try {
            when (prefs.turnCardColour()) {
                "black" -> 0xFF0A0A0A.toInt()
                "blue" -> 0xFF2F6BF6.toInt()
                "grey" -> 0xFF373A40.toInt()
                "navy" -> 0xFF142864.toInt()
                "purple" -> 0xFF462870.toInt()
                else -> (if (e != null && prefs.turnCardColour() == "signs")
                    com.headunit.launcher.SignColours.card(e.detectedCountry, e.onMotorway == true)?.first?.toInt() else null) ?: 0xFF127A6C.toInt()
            }
        } catch (x: Exception) { 0xFF127A6C.toInt() }
        if (cardCol != turnColSet) { turnColSet = cardCol; cardTurn?.setBackgroundColor(cardCol) }
        val t = turnText + "\n" + tripText
        if (t == barText) return
        barText = t
        if (tripText.isEmpty()) { card.visibility = android.view.View.GONE; return }
        val parts = turnText.split("|")
        cardTurn?.visibility = if (turnText.isEmpty()) android.view.View.GONE else android.view.View.VISIBLE
        if (turnText.isNotEmpty()) {
            try { cardArrow?.setImageResource(com.headunit.launcher.NavService.arrowRes(parts.getOrNull(0).orEmpty(), e?.mirrored != true, e?.roundaboutClockwise == true)) } catch (x: Exception) { }
            cardDist?.text = parts.getOrNull(1).orEmpty()
            val road = parts.getOrNull(2).orEmpty()
            cardStreet?.text = road; cardStreet?.visibility = if (road.isBlank()) android.view.View.GONE else android.view.View.VISIBLE
        }
        cardTrip?.text = tripText
        card.visibility = android.view.View.VISIBLE
    }
    private var arrowSet = -1
    private var turnColSet = 0
    private var zoomNow = -1.0
    /** Fork FR : 1 sur un écran conducteur d'au moins 720 px de côté, moins sur un plus petit (carte et flèche réduites). */
    private var small = 1f

    /** Nuit d'après le lever et le coucher du soleil à la dernière position connue (null sans position). */
    private fun sunDark(): Boolean? {
        val pos = ClusterLink.engine?.fix?.pos
        val lat = pos?.lat ?: prefs.s(PreferenceKeys.LASTLAT, "").toDoubleOrNull() ?: return null
        val lon = pos?.lon ?: prefs.s(PreferenceKeys.LASTLON, "").toDoubleOrNull() ?: return null
        return try { !com.headunit.launcher.Sun.isDay(lat, lon, System.currentTimeMillis()) } catch (x: Exception) { null }
    }

    /** Where you were last, from the phone's saved start position (for when the main car screen isn't running). */
    private fun lastKnown(): LL? = try {
        val q = prefs.s(PreferenceKeys.STARTPOS, "").split(",")
        val la = q.getOrNull(0)?.toDoubleOrNull(); val lo = q.getOrNull(1)?.toDoubleOrNull()
        if (la != null && lo != null) LL(la, lo) else null
    } catch (e: Exception) { null }

    fun release() {
        closing = true
        stop()
        try { map?.destroy() } catch (e: Throwable) { }
        try { presentation?.dismiss() } catch (e: Throwable) { }
        try { display?.release() } catch (e: Throwable) { }
        try { owner.stop() } catch (e: Throwable) { }
        map = null; presentation = null; display = null; cardView = null
    }
}
