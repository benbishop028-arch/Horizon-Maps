package com.headunit.launcher

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.os.SystemClock

/**
 * Keeps an offline map download going while the app is in the background (GitHub #599): a foreground service that does no work
 * itself, so Android doesn't stop the app part-way through a download of several GB, with the progress in its notification.
 * It runs only while a download does.
 */
class PackDownloadService : Service() {
    override fun onBind(intent: Intent?): IBinder? = null

    /** Keeps the processor awake while the screen is off, or the download slows to a crawl or stops (released when the service ends). */
    private var wake: PowerManager.WakeLock? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val n = notification(this, intent?.getStringExtra(EXTRA_TEXT).orEmpty())
        try {
            if (Build.VERSION.SDK_INT >= 29) startForeground(ID, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC) else startForeground(ID, n)
        } catch (e: Exception) { stopSelf() }
        starting = false
        if (stopAsked) { stopAsked = false; stopSelf() }
        if (wake == null) try {
            wake = (getSystemService(Context.POWER_SERVICE) as PowerManager).newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "horizonnav:packdl").apply { acquire(4 * 60 * 60 * 1000L) }
        } catch (e: Exception) { }
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        try { wake?.takeIf { it.isHeld }?.release() } catch (e: Exception) { }
        wake = null
        super.onDestroy()
    }

    /** Android 15 limits a data service to a few hours a day: the download carries on as it can, the notification goes. */
    override fun onTimeout(startId: Int, fgsType: Int) { stopSelf() }
    override fun onTimeout(startId: Int) { stopSelf() }

    companion object {
        private const val ID = 8
        private const val CHANNEL = "packdl"
        private const val EXTRA_TEXT = "text"
        @Volatile private var lastPost = 0L

        private fun notification(ctx: Context, text: String): Notification {
            val nm = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.createNotificationChannel(NotificationChannel(CHANNEL, L.t("Offline maps"), NotificationManager.IMPORTANCE_LOW).apply { setShowBadge(false) })
            val open = PendingIntent.getActivity(ctx, 2, Intent(ctx, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            return Notification.Builder(ctx, CHANNEL).setSmallIcon(R.drawable.ic_stat_nav)
                .setContentTitle(L.t("Offline maps")).setContentText(text.ifBlank { L.t("Downloading…") })
                .setProgress(0, 0, true).setContentIntent(open).setOngoing(true).setOnlyAlertOnce(true).build()
        }

        fun start(ctx: Context, text: String) {
            stopAsked = false
            try { ctx.startForegroundService(Intent(ctx, PackDownloadService::class.java).putExtra(EXTRA_TEXT, text)); starting = true }
            catch (e: Exception) { /* not allowed to start in the foreground right now: the download carries on while the app is open */ }
        }

        /** The progress line, at most once a second (the download reports every megabyte). */
        fun update(ctx: Context, text: String) {
            val now = SystemClock.elapsedRealtime()
            if (now - lastPost < 1000L) return
            lastPost = now
            try { (ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager).notify(ID, notification(ctx, text)) } catch (e: Exception) { }
        }

        /** Asked to start, and not on its feet yet: Android ends the whole app when such a service is stopped before it has shown its notification. */
        @Volatile private var starting = false
        @Volatile private var stopAsked = false

        fun stop(ctx: Context) {
            if (starting) stopAsked = true   // (it stops itself as soon as it has started)
            else try { ctx.stopService(Intent(ctx, PackDownloadService::class.java)) } catch (e: Exception) { }
            // (when the service couldn't start, the progress updates were plain notifications: taken away too, or one stayed for good)
            try { (ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager).cancel(ID) } catch (e: Exception) { }
        }
    }
}
