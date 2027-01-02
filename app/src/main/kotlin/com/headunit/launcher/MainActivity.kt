package com.headunit.launcher

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.snapshotFlow
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.lifecycleScope
import com.headunit.launcher.ui.App
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

class MainActivity : ComponentActivity() {
    private lateinit var map: MapBinding
    private lateinit var engine: NavEngine

    private val perm = registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { }

    private fun hasLocation() =
        ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED

    /** A route is being followed (not just previewed) or the demo drive is on, so guidance should carry on when another app is in front. */
    private var idleStopped = false
    // (a walk or a ride too: its GPS and voice went quiet as soon as the phone went in a pocket)
    private fun guiding() = (engine.route != null && !engine.previewing) || engine.simMode != 0 || engine.walk != null

    /** Settings > Turn & trip cards > Close the app when the car disconnects: the car screen calls this when it's unplugged. */
    private val closeOnUnplug: () -> Unit = { runOnUiThread { if (!isFinishing) closeApp() } }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        RouteSync.closePhoneApp = closeOnUnplug
        // keep the last crash so it can be read in Settings > About & backup
        val prev = Thread.getDefaultUncaughtExceptionHandler()
        val crashFile = java.io.File(applicationContext.filesDir, "lastcrash.txt")
        val boot = getSharedPreferences(CrashGuardPrefs.FILE, android.content.Context.MODE_PRIVATE)
        val prefs = Prefs(applicationContext)
        // Set the chosen language before any recovery or compatibility screen is shown.
        try { L.set(prefs.s(PreferenceKeys.APP_LANG, "auto")) } catch (e: Exception) { }
        val startedAt = System.currentTimeMillis()
        Thread.setDefaultUncaughtExceptionHandler { t, e ->
            // (with the version and time, so a report left over from an older version can be told apart)
            try {
                val stamp = java.text.SimpleDateFormat("d MMM HH:mm", java.util.Locale.UK).format(java.util.Date())
                crashFile.writeText("Horizon Nav ${BuildConfig.VERSION_NAME} · $stamp\nThread ${t.name}\n" + android.util.Log.getStackTraceString(e).take(3000))
            } catch (x: Throwable) { }
            // a crash in the first 25 seconds counts as "crashed while starting"
            try { if (System.currentTimeMillis() - startedAt < 25_000L) boot.edit().putInt(CrashGuardPrefs.START_FAILURES, boot.getInt(CrashGuardPrefs.START_FAILURES, 0) + 1).commit() } catch (x: Throwable) { }
            prev?.uncaughtException(t, e)
        }
        // freezes ("isn't responding") don't reach the crash handler: watch for them, and pick up Android's record of the last one
        FreezeWatch.start(applicationContext)
        Thread { FreezeWatch.collectLastExit(applicationContext) }.start()
        // it crashed while starting twice running: show a plain page that can send the crash report (it doesn't start the map),
        // instead of crashing again before anything can be tapped
        if (boot.getInt(CrashGuardPrefs.START_FAILURES, 0) >= 2 && crashFile.exists()) {
            setContent { StartupCrashPage(crashReport(crashFile)) { boot.edit().putInt(CrashGuardPrefs.START_FAILURES, 0).commit(); recreate() } }
            return
        }
        // running fine for 25 seconds: clear the counts and the "starting" marker
        window.decorView.postDelayed({ try { boot.edit().putInt(CrashGuardPrefs.START_FAILURES, 0).putBoolean(CrashGuardPrefs.STARTING, false).putInt(CrashGuardPrefs.BAD_STARTS, 0).apply() } catch (x: Throwable) { } }, 25_000L)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        hideBars()
        // on Android 10 and older the bars come back whenever anything pops up (a dialog, the keyboard, a system message): hide them again
        @Suppress("DEPRECATION")
        window.decorView.setOnSystemUiVisibilityChangeListener { vis ->
            if (vis and android.view.View.SYSTEM_UI_FLAG_FULLSCREEN == 0) window.decorView.postDelayed({ if (!isFinishing) hideBars() }, 2500)
        }

        // the Mapbox map needs OpenGL ES 3.0: on an older unit, say so plainly instead of showing a black map (or closing)
        val gl = try { (getSystemService(ACTIVITY_SERVICE) as android.app.ActivityManager).deviceConfigurationInfo.reqGlEsVersion } catch (e: Throwable) { 0x30000 }
        if (gl in 1 until 0x30000) {
            setContent { NoGlesPage(gl) }
            return
        }
        // Safe start. Some freezes never reach the crash handler: the graphics driver takes the app (or the whole head unit) down
        // with it, so nothing is recorded and it just happens again on every start. A marker is set while starting and cleared
        // once the map has run for 25 seconds, or when the app is closed normally; if it's still set on the next start, that start
        // went wrong. After three in a row the heavy map features are turned down (a fourth turns the map down to Lightest), and
        // the app says so once, so it can be turned back up in Settings.
        val safeLevel = try { safeStart(boot, prefs) } catch (e: Throwable) { 0 }
        // the whole head unit restarting while the app was open (which nothing above can see): after two, safer drawing
        val sessionStep = try { SessionWatch.onStartup(applicationContext, prefs) } catch (e: Throwable) { 0 }
        // the media controls are off on a new install, but stay as they were for anyone who already had the app (it used to
        // be on unless switched off): set once, the first time this version starts
        try {
            if (prefs.s(PreferenceKeys.MEDIA_BAR, "").isBlank())
                prefs.put(PreferenceKeys.MEDIA_BAR, prefs.b(PreferenceKeys.SETUP_DONE, false) || prefs.s(PreferenceKeys.PLACE_HOME, "").isNotBlank() || prefs.s(PreferenceKeys.HABITS, "").isNotBlank())
        } catch (e: Throwable) { }
        // (this one draws nothing itself: its scale is fixed, as the route's width is worked out from it. Settings' Map sharpness is the
        // visible map's, in MapLibreEngine)
        map = MapBinding(this, true, 0.8f).also { it.setArrowScale(prefs.arrowScale()) }
        lifecycle.addObserver(map)
        // open where you were last time (the GPS takes over as soon as it answers)
        try {
            val sp = prefs.s(PreferenceKeys.STARTPOS, "").split(',')
            val la = sp.getOrNull(0)?.toDoubleOrNull(); val lo = sp.getOrNull(1)?.toDoubleOrNull(); val br = sp.getOrNull(2)?.toDoubleOrNull()
            if (la != null && lo != null) map.startAt(LL(la, lo), br?.takeIf { it >= 0 })
        } catch (e: Throwable) { }
        // (the car disconnected a while ago with "Close the app when the car disconnects" on: that trip is over)
        CloseOnUnplug.phoneOpens(prefs)
        engine = NavEngine(applicationContext, prefs, map)
        CarBluetooth.start(applicationContext, engine)
        SessionWatch.speed = { try { engine.fix?.speed ?: 0.0 } catch (e: Throwable) { 0.0 } }
        SessionWatch.perf = { try { engine.perfLine } catch (e: Throwable) { "" } }
        SessionWatch.resumed(applicationContext)
        if (sessionStep > 0) window.decorView.postDelayed({ try { engine.toast(L.t(SessionWatch.message(sessionStep)), 12_000) } catch (e: Throwable) { } }, 5000L)
        if (safeLevel > 0) window.decorView.postDelayed({
            try { engine.toast(L.t("Horizon Nav had trouble starting, so the heaviest 3D map features are off. You can turn them back on in Settings > Light & 3D and On the map").replace(L.t("Light & 3D"), L.t("3D & light")).replace(L.t("On the map"), L.t("Shown on the map")), 10_000) } catch (e: Throwable) { }
        }, 4000L)

        setContent { App(prefs, engine, map) }

        // while a route runs, a foreground service keeps GPS and voice going in the background; it stops when the route ends
        lifecycleScope.launch {
            // (Settings › Alerts › Speed alert in the background: with no route, "" keeps the service and GPS going just for the alert)
            snapshotFlow { if (guiding()) (engine.walk?.let { if (it.car) "your car" else it.name } ?: engine.dest?.name ?: "your destination") else if (engine.prefs.b(PreferenceKeys.BG_SPEED_ALERT, false)) "" else null }
                .distinctUntilChanged()
                .collect { to ->
                    if (to != null && hasLocation()) NavService.start(applicationContext, if (to.isEmpty()) "Speed alert on" else "Navigating to $to")
                    else if (to == null && !RouteSync.carConnected()) {
                        // (not while Android Auto is showing the map: its location service is the same one, and stays on)
                        NavService.stop(applicationContext)
                        // the route ended (arrived or cancelled) while another app was in front: GPS can rest too
                        if (!lifecycle.currentState.isAtLeast(androidx.lifecycle.Lifecycle.State.STARTED)) engine.stopLocation()
                    }
                }
        }

        // (downloaded areas marked as driving on the wrong side: put right once, out of the way of starting up)
        lifecycleScope.launch { kotlinx.coroutines.delay(8000L); DriveSide.check(applicationContext) }

        // a route (or the background speed alert) left running while you've parked and gone off to something else: after 30 minutes
        // without moving more than 200 m, with the app out of sight, the service and GPS rest (they start again when you open the app)
        lifecycleScope.launch {
            var anchor: LL? = null; var since = 0L
            while (true) {
                kotlinx.coroutines.delay(120_000L)
                val p = engine.fix?.pos
                val watching = !engine.appVisible && !RouteSync.carConnected() && (guiding() || engine.prefs.b(PreferenceKeys.BG_SPEED_ALERT, false))
                if (!watching || p == null) { anchor = null; continue }
                val a = anchor
                if (a == null || Geo.dist(a, p) > 200.0) { anchor = p; since = System.currentTimeMillis(); continue }
                if (System.currentTimeMillis() - since >= 30 * 60_000L) {
                    idleStopped = true
                    NavService.stop(applicationContext); engine.stopLocation(); anchor = null
                }
            }
        }

        // Full screen switched on or off in Settings: the bars hide or come back straight away
        lifecycleScope.launch {
            snapshotFlow { prefs.b(PreferenceKeys.FULLSCREEN, true) }.distinctUntilChanged().collect { hideBars() }
        }

        // the next turn in the navigation notification (for car launchers, watches and other screens that read it);
        // NavService only posts when what's shown changes, at most about once a second
        lifecycleScope.launch {
            snapshotFlow { if (guiding()) Pair(engine.turn, engine.eta) else null }
                .collect { te ->
                    // (with Android Auto on, the car screen's guidance keeps the notification up to date: one source, so it can't
                    // flick between two slightly different distances)
                    if (te != null && !RouteSync.carConnected()) try {
                        NavService.update(applicationContext, te.first, te.second, engine.imperial, !engine.mirrored,
                            engine.roundaboutClockwise, prefs.b(PreferenceKeys.TURN_NOTIF, true), engine.speedLimit, engine.limitEstimated, engine.notifRoute())
                    } catch (e: Throwable) { }
                }
        }

        // no route, the speed alert in the background: the limit here, in the same notification
        lifecycleScope.launch {
            snapshotFlow { if (!guiding() && engine.prefs.b(PreferenceKeys.BG_SPEED_ALERT, false)) Triple(engine.speedLimit, engine.imperial, engine.limitEstimated) else null }
                .collect { l -> if (l != null) try { NavService.limitOnly(applicationContext, l.first, l.second, l.third, post = !RouteSync.carConnected()) } catch (e: Throwable) { } }
        }

        // (opened again from the list of recent apps: Android hands over whatever first opened it, so a place shared a week ago came
        // back as a new route every time, GitHub #724)
        if (savedInstanceState == null && !ExternalLinks.fromRecents(intent?.flags ?: 0)) handleShared(intent)

        val wanted = arrayListOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
        if (Build.VERSION.SDK_INT >= 33) wanted += Manifest.permission.POST_NOTIFICATIONS
        val missing = wanted.filter { ContextCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED }
        if (missing.isNotEmpty()) perm.launch(missing.toTypedArray())
    }

    /**
     * Hides the status and navigation bars: the newer way, plus the older flags that Android 10 and older head units go by.
     * With Full screen off (Settings > Screen & sizes) the bars stay and the app fits between them, so a head unit's own bar
     * (climate, home button) isn't covered.
     */
    private fun hideBars() {
        val full = try { Prefs(applicationContext).b(PreferenceKeys.FULLSCREEN, true) } catch (e: Throwable) { true }
        // (in a floating or split-screen window the bars stay: hiding them also hides the window's own title bar, the part used
        // to drag, resize and maximise it, so the window was stuck at its size: Grouchy_Promotion with Taskbar)
        val windowed = Build.VERSION.SDK_INT >= 24 && try { isInMultiWindowMode } catch (e: Throwable) { false }
        if (!full || windowed) { showBars(); return }
        try {
            window.addFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN)
            WindowCompat.setDecorFitsSystemWindows(window, false)
            cutoutMode(true)
            WindowInsetsControllerCompat(window, window.decorView).apply {
                hide(WindowInsetsCompat.Type.systemBars())
                systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            }
            if (Build.VERSION.SDK_INT < 30) {
                @Suppress("DEPRECATION")
                window.decorView.systemUiVisibility = (android.view.View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY or android.view.View.SYSTEM_UI_FLAG_FULLSCREEN or
                    android.view.View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or android.view.View.SYSTEM_UI_FLAG_LAYOUT_STABLE or
                    android.view.View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN or android.view.View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION)
            }
        } catch (e: Exception) { }
    }

    // ---- picture in picture (Settings › While driving › Picture in picture, Srikanth1022v #301) ----
    // On a phone, on a route, going to the home screen or another app keeps the map going in a small window, like Google Maps.
    // Not on head units (the app is the car's screen there), nor while Android Auto has the map.
    private fun pipWanted(): Boolean = Build.VERSION.SDK_INT >= 26 && ::engine.isInitialized && guiding() && engine.onPhone() &&
        !RouteSync.carConnected() && engine.prefs.b(PreferenceKeys.PIP, true) &&
        packageManager.hasSystemFeature(PackageManager.FEATURE_PICTURE_IN_PICTURE)

    /** The window's width (dp) at full size, from just before the picture-in-picture window, to scale the map to it. */
    private var fullWidthDp = 0

    /** Scales the map to the small window: further out, and the arrow shrunk with it (both put back at full size). */
    private fun fitPip(on: Boolean, widthDp: Int, heightDp: Int = resources.configuration.screenHeightDp) {
        if (!::engine.isInitialized) return
        val full = if (fullWidthDp > 0) fullWidthDp else resources.displayMetrics.let { (it.widthPixels / it.density).toInt() }
        val k = if (on && widthDp > 0 && full > 0) (widthDp.toFloat() / full).coerceIn(0.2f, 1f) else 1f
        // (not all the way out: the map in a quarter-size window at a quarter of the detail was too small to read)
        engine.pipZoomShift = if (k < 1f) (kotlin.math.ln(1.0 / k) / kotlin.math.ln(2.0)) * 0.8 else 0.0
        try { engine.map.setPipShrink(k) } catch (e: Exception) { }
        // your arrow about three quarters of the way down: its middle kept about 52 dp up from the bottom, clear of the time strip
        // (about 20 dp) and the arrow's own half height, however small the window is
        engine.pipPad = if (on && heightDp > 0) {
            val centre = (1.0 - 52.0 / heightDp).coerceIn(0.55, 0.78)
            2.0 * centre - 1.0
        } else -1.0
    }

    override fun onConfigurationChanged(newConfig: android.content.res.Configuration) {
        super.onConfigurationChanged(newConfig)
        // (the small window resized with two fingers)
        if (com.headunit.launcher.ui.PipUi.on) fitPip(true, newConfig.screenWidthDp, newConfig.screenHeightDp)
    }

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        if (!pipWanted() || Build.VERSION.SDK_INT < 26) return
        fullWidthDp = resources.configuration.screenWidthDp
        try {
            enterPictureInPictureMode(android.app.PictureInPictureParams.Builder().setAspectRatio(android.util.Rational(3, 4)).build())
        } catch (e: Exception) { }
    }

    override fun onPictureInPictureModeChanged(isInPictureInPictureMode: Boolean, newConfig: android.content.res.Configuration) {
        super.onPictureInPictureModeChanged(isInPictureInPictureMode, newConfig)
        com.headunit.launcher.ui.PipUi.on = isInPictureInPictureMode
        fitPip(isInPictureInPictureMode, newConfig.screenWidthDp, newConfig.screenHeightDp)
        // (the cards are gone in the small window: the map's room for them is given back, so your arrow sits in the middle)
        if (isInPictureInPictureMode && ::engine.isInitialized) for (i in 0..2) engine.setPanel(i, 0f, 0f, 0f, 0f)
    }

    override fun onMultiWindowModeChanged(isInMultiWindowMode: Boolean, newConfig: android.content.res.Configuration) {
        super.onMultiWindowModeChanged(isInMultiWindowMode, newConfig)
        // into or out of a floating / split window: the bars (and the window's title bar) back, or full screen again
        hideBars()
    }

    private fun showBars() {
        try {
            window.clearFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN)
            WindowCompat.setDecorFitsSystemWindows(window, true)
            cutoutMode(false)
            WindowInsetsControllerCompat(window, window.decorView).show(WindowInsetsCompat.Type.systemBars())
            if (Build.VERSION.SDK_INT < 30) {
                @Suppress("DEPRECATION")
                window.decorView.systemUiVisibility = android.view.View.SYSTEM_UI_FLAG_VISIBLE
            }
        } catch (e: Exception) { }
    }

    /**
     * Full screen reaches into the camera notch's strip. Android 15 does this by itself; from Android 9 to 14 a full-screen window
     * stops short of it unless asked, so the map sat under a black band (Huawei P30 Pro, GitHub #271). SafeArea keeps the cards clear.
     */
    private fun cutoutMode(reach: Boolean) {
        if (Build.VERSION.SDK_INT < 28) return
        com.headunit.launcher.ui.NotchUi.reach = reach
        val mode = if (reach) WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            else WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_DEFAULT
        // (only when it changes: setting it lays the window out again, and this runs every time the bars are hidden)
        if (window.attributes.layoutInDisplayCutoutMode == mode) return
        window.attributes = window.attributes.apply { layoutInDisplayCutoutMode = mode }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        // coming back from another app, a dialog or the notification shade: the bars may be showing again
        if (hasFocus) hideBars()
    }

    /** Buttons on a Bluetooth remote or keyboard with a job of their own (#828). */
    override fun dispatchKeyEvent(event: android.view.KeyEvent): Boolean {
        if (::engine.isInitialized) try { if (RemoteKeys.press(event, engine) { typing() }) return true } catch (e: Exception) { android.util.Log.w("MainActivity", "remote button failed", e) }
        return super.dispatchKeyEvent(event)
    }
    private fun typing(): Boolean = currentFocus?.onCheckIsTextEditor() == true ||
        androidx.core.view.ViewCompat.getRootWindowInsets(window.decorView)?.isVisible(androidx.core.view.WindowInsetsCompat.Type.ime()) == true

    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (::engine.isInitialized) handleShared(intent)
    }

    /** Ends any route, stops the GPS and the notification (unless Android Auto is still using them) and closes the app. */
    private fun closeApp() {
        try { if (engine.route != null || engine.previewing) engine.endRoute() } catch (e: Exception) { }
        try { if (!RouteSync.carConnected()) { engine.stopLocation(); NavService.stop(applicationContext) } } catch (e: Exception) { }
        try { finishAndRemoveTask() } catch (e: Exception) { }
    }

    /** The file a "Open with" or "Share" handed over (a GPX track from a browser, WhatsApp or a file manager), or null. */
    private fun gpxFileOf(i: android.content.Intent): android.net.Uri? {
        val u = when (i.action) {
            android.content.Intent.ACTION_VIEW -> i.data
            android.content.Intent.ACTION_SEND -> androidx.core.content.IntentCompat.getParcelableExtra(i, android.content.Intent.EXTRA_STREAM, android.net.Uri::class.java)
            else -> null
        } ?: return null
        return u.takeIf { it.scheme == "content" || it.scheme == "file" }
    }

    /** Adds the track to your routes and shows it on the map, as if it had been imported in Settings (#824, #841). */
    private fun openGpx(uri: android.net.Uri) {
        val app = applicationContext
        lifecycleScope.launch {
            val why = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                try { GpxStore.tracksNow(app); GpxStore.import(app, uri) } catch (e: Throwable) { "That isn't a GPX file" }
            }
            if (why != null) { engine.toast(L.t(why), 3500); return@launch }
            engine.toast(L.t("Track imported"), 3500)
            // (not over a route you're already driving)
            if (!engine.driving()) GpxStore.tracks.firstOrNull()?.let { engine.externalTick++; engine.showTrack(it.id) }
        }
    }

    /** A destination shared from another app (a Google Maps link, a geo: link or an address). */
    private fun handleShared(i: android.content.Intent?) {
        // the Close button on the notification (desko1973, #439): as Close Horizon Nav in the app's menu
        if (i?.action == NavService.ACTION_CLOSE) { closeApp(); return }
        // the reminder of a scheduled trip, tapped: its route
        if (i?.action == PlannedReminder.ACTION_OPEN) {
            engine.plannedOpening = true
            lifecycleScope.launch {
                var n = 0
                while (engine.fix == null && n < 20) { kotlinx.coroutines.delay(500); n++ }
                val p = engine.plannedTrips.firstOrNull { it.id == i.getLongExtra(PlannedReminder.EXTRA_ID, 0L) }
                if (p != null && (engine.route == null || engine.previewing)) engine.startPlanned(p)
                engine.plannedOpening = false
            }
            return
        }
        val file = i?.let { gpxFileOf(it) }
        if (file != null) { openGpx(file); return }
        val text = ExternalLinks.textOf(i) ?: return
        // a destination from a voice assistant (Gemini, Google Assistant): its route choice waits for a tap
        val fromAssistant = i?.action == "android.intent.action.NAVIGATE" || i?.dataString?.startsWith("google.navigation:") == true
        lifecycleScope.launch {
            val t = try { kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { ExternalLinks.parse(text) } } catch (e: Exception) { null }
            // wait (briefly) for a first position so the route can start from where you are
            var n = 0
            while (t?.pos != null && engine.fix == null && n < 20) { kotlinx.coroutines.delay(500); n++ }
            if (t != null) { if (fromAssistant) engine.voiceAsked(); engine.openShared(t) } else engine.toast(L.t("Couldn't read a place from that"), 3500)
        }
    }

    override fun onResume() {
        super.onResume()
        hideBars()
        if (!::engine.isInitialized) return
        // back in front: look for a new version and new map data
        engine.onOpened()
        try { PlusBilling.look() } catch (e: Throwable) { }   // (bought or ended on another device)
        // after the permission dialog closes, wait a beat so the UI is settled before starting GPS
        if (hasLocation()) window.decorView.postDelayed({ if (!isFinishing && !isDestroyed && engine.appVisible) engine.cameBack() }, 400)
        if (idleStopped) {
            idleStopped = false
            if (hasLocation()) {
                if (guiding()) NavService.start(applicationContext, "Navigating to " + (engine.walk?.let { if (it.car) "your car" else it.name } ?: engine.dest?.name ?: "your destination"))
                else if (engine.prefs.b(PreferenceKeys.BG_SPEED_ALERT, false)) NavService.start(applicationContext, "Speed alert on")
            }
        }
        // the phone's location switch is off: ask once per start whether to turn it on (GitHub #520)
        if (!locOffAsked && hasLocation()) window.decorView.postDelayed({ askLocationOn() }, 1500L)
        // the daily automatic backup, if it's on and due (a minute in, once the start's heavy work is done; its own thread)
        window.decorView.postDelayed({ if (!isFinishing && !isDestroyed) try { Backup.maybeRun(applicationContext, engine.prefs) } catch (e: Throwable) { } }, 60_000L)
    }

    private var locOffAsked = false
    private var locOffDialog: android.app.AlertDialog? = null

    private fun askLocationOn() {
        if (locOffAsked || isFinishing || isDestroyed || !::engine.isInitialized) return
        val on = try { androidx.core.location.LocationManagerCompat.isLocationEnabled(getSystemService(LOCATION_SERVICE) as android.location.LocationManager) } catch (e: Throwable) { true }
        if (on || guiding()) return
        locOffAsked = true
        try {
            locOffDialog = android.app.AlertDialog.Builder(this)
                .setTitle(L.t("Location is off"))
                .setMessage(L.t("Turn on your phone's location so Horizon Nav can show where you are and plan routes from here."))
                .setPositiveButton(L.t("Open settings")) { _, _ -> try { startActivity(android.content.Intent(android.provider.Settings.ACTION_LOCATION_SOURCE_SETTINGS)) } catch (e: Throwable) { } }
                .setNegativeButton(L.t("Not now"), null)
                .show()
        } catch (e: Throwable) { }
    }

    override fun onPause() {
        try { locOffDialog?.dismiss() } catch (e: Throwable) { }
        locOffDialog = null
        super.onPause()
    }

    /** Stops watching the car's Bluetooth (null: not watching). */
    private var btStop: (() -> Unit)? = null

    override fun onStart() {
        super.onStart()
        if (::engine.isInitialized) { engine.appVisible = true; SessionWatch.resumed(applicationContext) }
        // Settings › Turn & trip cards › Close the app when the car disconnects: driving with the app on the phone, it closes when the
        // car's Bluetooth goes too (SonicBjork). While Android Auto has the car screen, the car screen does this itself
        if (btStop == null) watchCarBt()
        if (btSetting == null) btSetting = CarBtGone.onSetting { watchCarBt() }
    }

    private var btSetting: (() -> Unit)? = null
    private fun watchCarBt() {
        try { btStop?.invoke() } catch (e: Exception) { }
        btStop = if (!::engine.isInitialized) null else try {
            CarBtGone.watch(applicationContext, "phone") { if (!RouteSync.carConnected() && !isFinishing) closeApp() }
        } catch (e: Exception) { null }
    }

    override fun onStop() {
        super.onStop()
        // closed or put away normally: not a failed start
        try { SessionWatch.stopped(applicationContext) } catch (e: Throwable) { }
        try { getSharedPreferences(CrashGuardPrefs.FILE, android.content.Context.MODE_PRIVATE).edit().putBoolean(CrashGuardPrefs.STARTING, false).apply() } catch (e: Throwable) { }
        if (!::engine.isInitialized) return
        engine.appVisible = false
        engine.wentAway()
        // with no route there is nothing to guide, so GPS is switched off while the app is in the background
        if (!guiding() && !engine.prefs.b(PreferenceKeys.BG_SPEED_ALERT, false)) engine.stopLocation()
    }

    override fun onDestroy() {
        super.onDestroy()
        if (RouteSync.closePhoneApp === closeOnUnplug) RouteSync.closePhoneApp = null
        btSetting?.invoke(); btSetting = null
        try { btStop?.invoke() } catch (e: Exception) { }
        btStop = null
        if (!::engine.isInitialized) return
        // (these outlive the screen, and kept its engine and map in memory)
        SessionWatch.speed = { 0.0 }; SessionWatch.perf = { "" }
        if (!RouteSync.carConnected()) NavService.stop(applicationContext)
        engine.shutdown()
    }
}

/** The crash report for the startup-crash page: the app, the unit and what went wrong. */
private fun crashReport(f: java.io.File): String = buildString {
    appendLine("Horizon Nav ${BuildConfig.VERSION_NAME} (${BuildConfig.FLAVOR}) crashed while starting")
    appendLine("Unit: ${Build.MANUFACTURER} ${Build.MODEL}, Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT}), 64-bit: ${Build.SUPPORTED_64_BIT_ABIS.isNotEmpty()} (${Build.SUPPORTED_ABIS.joinToString()})")
    appendLine()
    append(try { f.readText().take(3000) } catch (e: Exception) { "(couldn't read the crash)" })
}

@androidx.compose.runtime.Composable
private fun NoGlesPage(gl: Int) {
    val bg = androidx.compose.ui.graphics.Color(0xFF15171C)
    val fg = androidx.compose.ui.graphics.Color(0xFFF2F3F5)
    androidx.compose.foundation.layout.Column(
        androidx.compose.ui.Modifier.fillMaxSize().background(bg).verticalScroll(androidx.compose.foundation.rememberScrollState()).padding(32.dp),
        verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(14.dp),
    ) {
        androidx.compose.material3.Text(L.t("This head unit can't draw the map"), color = fg, fontSize = 24.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
        androidx.compose.material3.Text(L.t("Horizon Nav needs OpenGL ES 3.0 graphics, and this unit has version {0}.", "${gl shr 16}.${gl and 0xFFFF}"), color = fg.copy(alpha = 0.8f), fontSize = 16.sp)
    }
}

/**
 * Notes this start and, if the last start never got going (see onCreate), turns the map down. Returns 0 (normal), 1 (heavy
 * features off) or 2 (flat buildings and the lowest sharpness as well). Only ever turns things down, and only after repeated failures.
 */
private fun safeStart(boot: android.content.SharedPreferences, prefs: Prefs): Int {
    val bad = if (boot.getBoolean(CrashGuardPrefs.STARTING, false)) boot.getInt(CrashGuardPrefs.BAD_STARTS, 0) + 1 else 0
    boot.edit().putBoolean(CrashGuardPrefs.STARTING, true).putInt(CrashGuardPrefs.BAD_STARTS, bad).commit()
    // (three in a row before anything changes: a head unit losing power within 25 seconds of starting looks the same, and that
    // happening once or twice shouldn't turn anyone's map down)
    if (bad < 3) return 0
    // (only things the map really draws: see SessionWatch)
    SessionWatch.gentler(prefs)
    if (bad >= 4) { prefs.put(PreferenceKeys.MAP_RESOLUTION, "50"); prefs.put(PreferenceKeys.BUILDINGS_3D, false); return 2 }
    return 1
}

@androidx.compose.runtime.Composable
private fun StartupCrashPage(report: String, onRetry: () -> Unit) {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val bg = androidx.compose.ui.graphics.Color(0xFF15171C)
    val fg = androidx.compose.ui.graphics.Color(0xFFF2F3F5)
    androidx.compose.foundation.layout.Column(
        androidx.compose.ui.Modifier.fillMaxSize().background(bg).verticalScroll(androidx.compose.foundation.rememberScrollState()).padding(32.dp),
        verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(14.dp),
    ) {
        androidx.compose.material3.Text(L.t("Horizon Nav keeps closing while it starts"), color = fg, fontSize = 24.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
        androidx.compose.material3.Text(L.t("Sorry about that. Sending the report below lets it be fixed for this head unit. Nothing personal is in it."), color = fg.copy(alpha = 0.75f), fontSize = 15.sp)
        androidx.compose.foundation.layout.Row(horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(10.dp)) {
            androidx.compose.material3.Button({
                val url = ReportLink.url("Crash on start: ${Build.MANUFACTURER} ${Build.MODEL}", report)
                try { ctx.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(url)).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)) }
                catch (e: Exception) { android.widget.Toast.makeText(ctx, L.t("No browser on this unit: use Copy instead"), android.widget.Toast.LENGTH_LONG).show() }
            }) { androidx.compose.material3.Text(L.t("Send on GitHub")) }
            androidx.compose.material3.Button({
                val cm = ctx.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as? android.content.ClipboardManager
                cm?.setPrimaryClip(android.content.ClipData.newPlainText("Horizon Nav crash", report))
                android.widget.Toast.makeText(ctx, L.t("Copied: paste it into a message or a Reddit comment"), android.widget.Toast.LENGTH_LONG).show()
            }) { androidx.compose.material3.Text(L.t("Copy")) }
            androidx.compose.material3.OutlinedButton(onRetry) { androidx.compose.material3.Text(L.t("Try again"), color = fg) }
        }
        androidx.compose.material3.Text(report, color = fg.copy(alpha = 0.6f), fontSize = 11.sp, fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace)
    }
}
