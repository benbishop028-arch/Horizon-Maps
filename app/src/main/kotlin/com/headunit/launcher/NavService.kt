package com.headunit.launcher

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.os.Build
import android.os.IBinder
import android.os.SystemClock
import androidx.car.app.notification.CarAppExtender
import androidx.car.app.notification.CarPendingIntent
import androidx.core.app.NotificationCompat

/**
 * Keeps navigation running while another app is in front (music, phone projection...).
 * It does no work itself: being a foreground location service lets the app keep its GPS updates and voice
 * guidance going in the background. It runs only while a route is active and shows a notification that opens the map.
 *
 * While navigating, the notification also shows the next turn (arrow, distance and road), marked as a navigation
 * notification, so car launchers, smartwatches and other screens that read navigation notifications can show it, and Android Auto
 * keeps it in its bar while another app has the car's screen.
 */
class NavService : Service() {
    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val text = intent?.getStringExtra(EXTRA_TEXT).orEmpty().ifBlank { L.t("Navigating") }
        plainText = text
        lastSig = ""
        // (in the speed alert's own mode the limit already known stays on it)
        val n = notification(this, text, if (text == "Speed alert on") lastLimit else null)
        try {
            if (Build.VERSION.SDK_INT >= 29) startForeground(ID, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION)
            else startForeground(ID, n)
            running = true
            starting = false
            if (stopAsked) { stopAsked = false; stopSelf() }
        } catch (e: Exception) {
            // not allowed to start in the foreground right now (e.g. no location permission): just stop
            running = false
            starting = false; stopAsked = false
            stopSelf()
        }
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        running = false
        lastSig = ""
        super.onDestroy()
    }

    /** What a launcher can show beside the turn (iam-malc #857, INTEGRATION.md): metres, seconds, and -1 or "" when not known. */
    class Route(val destination: String, val leftM: Double, val leftS: Double, val cameraM: Int = -1)

    companion object {
        private const val ID = 7
        private const val CHANNEL = "nav"
        private const val EXTRA_TEXT = "text"
        private const val GREEN = 0xFF1F6F43.toInt()

        @Volatile private var running = false
        @Volatile private var plainText = L.t("Navigating")
        private var lastSig = ""
        private var lastPost = 0L
        private val arrows = HashMap<Int, Bitmap>()

        private fun channel(ctx: Context) {
            val nm = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.createNotificationChannel(NotificationChannel(CHANNEL, L.t("Navigation"), NotificationManager.IMPORTANCE_LOW).apply {
                description = L.t("Shown while a route is running, with the next turn")
                setShowBadge(false)
            })
        }

        /** The notification's Close button: handled by the app's screen, which closes as its own Close Horizon Nav does. */
        const val ACTION_CLOSE = "com.headunit.launcher.CLOSE"
        private fun closeAction(ctx: Context): NotificationCompat.Action = NotificationCompat.Action.Builder(0, L.t("Close"),
            PendingIntent.getActivity(ctx, 1, Intent(ctx, MainActivity::class.java).setAction(ACTION_CLOSE)
                .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)).build()

        private fun openApp(ctx: Context): PendingIntent = PendingIntent.getActivity(
            ctx, 0,
            Intent(ctx, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        /** A tap on it in the car: back to the app on the car's screen. */
        private fun openInCar(ctx: Context): PendingIntent? = try {
            CarPendingIntent.getCarApp(ctx, 2, Intent(Intent.ACTION_VIEW).setComponent(android.content.ComponentName(ctx, com.headunit.launcher.car.CarNavService::class.java)),
                PendingIntent.FLAG_UPDATE_CURRENT)
        } catch (e: Throwable) { null }

        /**
         * What Android Auto shows of it: with this the next turn stays in the car's bar while another app has the screen (#726). Low
         * importance, so it never drops down over the other app as a message.
         */
        private fun forCar(ctx: Context, title: String, text: String, icon: Int, picture: Bitmap?): CarAppExtender {
            val b = CarAppExtender.Builder().setContentTitle(title).setContentText(text).setSmallIcon(icon)
                .setImportance(NotificationManager.IMPORTANCE_LOW)
            picture?.let { b.setLargeIcon(it) }
            openInCar(ctx)?.let { b.setContentIntent(it) }
            return b.build()
        }

        private fun notification(ctx: Context, text: String, extras: android.os.Bundle? = null): Notification {
            channel(ctx)
            return NotificationCompat.Builder(ctx, CHANNEL).setSmallIcon(R.drawable.ic_stat_nav)
                .setContentTitle(L.appName)
                .setContentText(text)
                .setContentIntent(openApp(ctx))
                .addAction(closeAction(ctx))
                .setCategory(NotificationCompat.CATEGORY_NAVIGATION)
                .setOngoing(true)
                .setOnlyAlertOnce(true)
                .apply { extras?.let { addExtras(it) } }
                .build()
        }

        fun start(ctx: Context, text: String) {
            try {
                val i = Intent(ctx, NavService::class.java).putExtra(EXTRA_TEXT, text)
                stopAsked = false
                ctx.startForegroundService(i)
                starting = true
            } catch (e: Exception) { /* background start not allowed: guidance still works while the app is open */ }
        }

        /** Asked to start, and not on its feet yet: Android ends the whole app when such a service is stopped before it has shown its notification. */
        @Volatile private var starting = false
        @Volatile private var stopAsked = false

        fun stop(ctx: Context) {
            if (starting) { stopAsked = true; return }   // (it stops itself as soon as it has started)
            try { ctx.stopService(Intent(ctx, NavService::class.java)) } catch (e: Exception) { }
        }

        /** The arrow picture for each kind of turn (the same arrows Android Auto's turn card uses). */
        internal fun arrowRes(maneuver: String, left: Boolean, roundaboutClockwise: Boolean): Int {
            val m = maneuver.uppercase()
            return when {
                m.startsWith("ROUNDABOUT") -> if (roundaboutClockwise) R.drawable.ic_man_roundabout_cw else R.drawable.ic_man_roundabout_ccw
                m == "TURN_LEFT" -> R.drawable.ic_man_turn_left
                m == "TURN_RIGHT" -> R.drawable.ic_man_turn_right
                m == "SHARP_LEFT" -> R.drawable.ic_man_sharp_left
                m == "SHARP_RIGHT" -> R.drawable.ic_man_sharp_right
                m == "BEAR_LEFT" || m.startsWith("MOTORWAY_EXIT_LEFT") -> R.drawable.ic_man_slight_left
                m == "BEAR_RIGHT" || m.startsWith("MOTORWAY_EXIT_RIGHT") -> R.drawable.ic_man_slight_right
                m == "KEEP_LEFT" -> R.drawable.ic_man_keep_left
                m == "KEEP_RIGHT" -> R.drawable.ic_man_keep_right
                m.contains("UTURN") || m.contains("U_TURN") -> if (left) R.drawable.ic_man_uturn_right else R.drawable.ic_man_uturn_left
                m.startsWith("ARRIVE") -> R.drawable.ic_man_destination
                else -> R.drawable.ic_man_straight
            }
        }

        /** What to do, in words: "Turn left", "Take exit 2", "Arrive"... */
        private fun what(t: TurnInfo): String {
            val m = t.maneuver.uppercase()
            return when {
                m.startsWith("ROUNDABOUT") && t.exit > 0 -> L.t("Take exit {0}", t.exit)
                m.startsWith("ROUNDABOUT") -> L.t("At the roundabout")
                m.startsWith("ARRIVE") -> L.t("Arrive")
                t.tag.isNotBlank() -> t.tag
                m == "STRAIGHT" || m == "FOLLOW" -> L.t("Continue")
                m == "DEPART" -> L.t("Head off")
                m.startsWith("MOTORWAY_EXIT_LEFT") -> L.t("Exit left")
                m.startsWith("MOTORWAY_EXIT_RIGHT") -> L.t("Exit right")
                else -> m.lowercase().replace('_', ' ').replaceFirstChar { it.uppercase() }
            }
        }

        /** The arrow, white on a green rounded square, for the notification's big picture (made once per arrow). */
        private fun bigArrow(ctx: Context, res: Int): Bitmap? = arrows[res] ?: try {
            val size = 144
            val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
            val c = Canvas(bmp)
            c.drawRoundRect(RectF(0f, 0f, size.toFloat(), size.toFloat()), 32f, 32f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = GREEN })
            val d = ctx.getDrawable(res)
            if (d != null) {
                val pad = 20
                d.setBounds(pad, pad, size - pad, size - pad)
                d.draw(c)
            }
            if (arrows.size > 20) arrows.clear()
            arrows[res] = bmp
            bmp
        } catch (e: Throwable) { null }

        /** The last roundabout's picture, and what it showed (the same one is posted many times on the way to it). */
        private var roundDrawn: Pair<String, Bitmap>? = null
        private fun roundArrow(t: TurnInfo, clockwise: Boolean, shape: String): Bitmap? {
            roundDrawn?.takeIf { it.first == shape }?.let { return it.second }
            val size = 144
            val turn = TurnPicture.draw(t, clockwise, size - 28) ?: return null
            val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
            val c = Canvas(bmp)
            c.drawRoundRect(RectF(0f, 0f, size.toFloat(), size.toFloat()), 32f, 32f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = GREEN })
            c.drawBitmap(turn, 14f, 14f, null)
            roundDrawn = shape to bmp
            return bmp
        }

        /**
         * Shows the next turn in the notification. Cheap to call often: it only posts when what's shown changes
         * (the distance as displayed, the turn or the road), and at most about once a second, so it never floods
         * the system (Android drops apps that update notifications too fast).
         * [on] false (the setting is off) keeps the plain "Navigating to ..." notification.
         */
        fun update(ctx: Context, t: TurnInfo?, eta: EtaInfo?, imperial: Boolean, left: Boolean, roundaboutClockwise: Boolean, on: Boolean, limit: Double? = null, limitGuess: Boolean = false, route: Route? = null) {
            if (!running) return
            // (posted on a thread of its own, and skipped while the last post is still going: the system's notification service can
            // stall for seconds on a hot phone, and called from the car screen's tick that froze the whole screen, Dotancom #489)
            if (!posting.compareAndSet(false, true)) return
            try { postExec.execute { try { updateNow(ctx, t, eta, imperial, left, roundaboutClockwise, on, limit, limitGuess, route) } finally { posting.set(false) } } }
            catch (e: Throwable) { posting.set(false) }
        }

        private val postExec = java.util.concurrent.Executors.newSingleThreadExecutor { r -> Thread(r, "nav-notify").apply { isDaemon = true } }
        private val posting = java.util.concurrent.atomic.AtomicBoolean(false)
        @Volatile private var lastLimit: android.os.Bundle? = null

        private fun updateNow(ctx: Context, t: TurnInfo?, eta: EtaInfo?, imperial: Boolean, left: Boolean, roundaboutClockwise: Boolean, on: Boolean, limit: Double?, limitGuess: Boolean, route: Route?) {
            try {
                val nm = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                if (!on || t == null) {
                    if (lastSig != "plain") {
                        lastSig = "plain"
                        nm.notify(ID, notification(ctx, plainText))
                    }
                    return
                }
                val dist = Geo.fmtDist(t.dist, imperial)
                val doing = what(t)
                val road = t.street.ifBlank { t.sign }
                val arrive = eta?.arrive.orEmpty()
                val res = arrowRes(t.maneuver, left, roundaboutClockwise)
                val round = t.maneuver.startsWith("ROUNDABOUT", true)
                val shape = if (round) TurnPicture.key(t, roundaboutClockwise) else ""
                // (the speed limit in your units, for car launchers that show their own sign, iam-malc #791)
                val lim = if (limit != null && limit > 0.0) Math.round(limit * (if (imperial) 2.23694 else 3.6)).toInt() else 0
                val lanes = laneText(t.lanes)
                val sig = "$dist|$doing|$road|$arrive|$res|$shape|$lim|$limitGuess|$lanes|${(route?.cameraM ?: -1) >= 0}"
                if (sig == lastSig) return
                val now = SystemClock.elapsedRealtime()
                val sameTurn = lastSig.substringAfter('|') == sig.substringAfter('|')
                if (sameTurn && now - lastPost < 1000) return
                lastSig = sig
                lastPost = now
                channel(ctx)
                val b = NotificationCompat.Builder(ctx, CHANNEL)
                    .setSmallIcon(res)
                    .setContentTitle("$dist · $doing")
                    .setContentText(road.ifBlank { plainText })
                    .setContentIntent(openApp(ctx))
                    .addAction(closeAction(ctx))
                    .setCategory(NotificationCompat.CATEGORY_NAVIGATION)
                    .setColor(GREEN)
                    .setShowWhen(false)
                    .setOngoing(true)
                    .setOnlyAlertOnce(true)
                b.addExtras(android.os.Bundle().apply {
                    if (lim > 0) limitExtras(this, lim, imperial, limitGuess)
                    putString("com.headunit.nav.MANEUVER", t.maneuver.uppercase())
                    putInt("com.headunit.nav.TURN_DISTANCE", Math.round(t.dist).toInt())
                    if (round && t.exit > 0) putInt("com.headunit.nav.ROUNDABOUT_EXIT", t.exit)
                    if (lanes.isNotEmpty()) putString("com.headunit.nav.LANES", lanes)
                    if (route != null) {
                        putString("com.headunit.nav.DESTINATION", route.destination)
                        putInt("com.headunit.nav.DISTANCE_LEFT", Math.round(route.leftM).toInt())
                        putInt("com.headunit.nav.TIME_LEFT", Math.round(route.leftS).toInt())
                        if (route.cameraM >= 0) putInt("com.headunit.nav.CAMERA_DISTANCE", route.cameraM)
                    }
                })
                if (arrive.isNotBlank()) b.setSubText(L.t("Arrive {0}", arrive))
                // (a roundabout with its real way out, as on the turn card)
                val picture = (if (round) roundArrow(t, roundaboutClockwise, shape) else null) ?: bigArrow(ctx, res)
                picture?.let { b.setLargeIcon(it) }
                b.extend(forCar(ctx, "$dist · $doing", road.ifBlank { plainText }, res, picture))
                nm.notify(ID, b.build())
            } catch (e: Throwable) { /* a notification problem must never stop guidance */ }
        }

        /** The lanes left to right, "|" between them, "," between a lane's arrows, a "*" before one to use: "left|*straight|*straight,right". */
        internal fun laneText(sec: LaneSec?): String = sec?.lanes?.joinToString("|") { l ->
            (if (l.follow != null) "*" else "") + l.dirs.joinToString(",") { it.lowercase() }
        }.orEmpty()

        private fun limitExtras(b: android.os.Bundle, lim: Int, imperial: Boolean, guess: Boolean) {
            b.putInt("com.headunit.nav.SPEED_LIMIT", lim)
            b.putString("com.headunit.nav.SPEED_LIMIT_UNIT", if (imperial) "mph" else "km/h")
            b.putBoolean("com.headunit.nav.SPEED_LIMIT_ESTIMATED", guess)
        }

        /** With no route (the speed alert in the background), the plain notification carries the speed limit for a launcher's tile. */
        fun limitOnly(ctx: Context, limit: Double?, imperial: Boolean, guess: Boolean, post: Boolean = true) {
            try { postExec.execute {
                try {
                    val lim = if (limit != null && limit > 0.0) Math.round(limit * (if (imperial) 2.23694 else 3.6)).toInt() else 0
                    val sig = "limit|$lim|$imperial|$guess"
                    val extras = android.os.Bundle().apply { if (lim > 0) limitExtras(this, lim, imperial, guess) }
                    // (kept even while nothing is showing, so the notification never starts with an old limit)
                    lastLimit = extras
                    if (!running || !post || sig == lastSig) return@execute
                    lastSig = sig
                    (ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager).notify(ID, notification(ctx, plainText, extras))
                } catch (e: Throwable) { }
            } } catch (e: Throwable) { }
        }
    }
}
