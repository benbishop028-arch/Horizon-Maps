package com.headunit.launcher

import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import org.json.JSONArray
import org.json.JSONObject
import java.util.Calendar
import java.util.Date

/**
 * The reminder for a trip made with "Schedule route": a notification at its time to leave, also when the app is closed; tapping it opens the
 * route. Android only promises other apps' exact alarms with a permission of their own, so it can come up to five minutes either side.
 */
internal object PlannedReminder {
    const val ACTION_OPEN = "com.headunit.launcher.PLANNED_TRIP"
    /** How long a scheduled trip waits after its time to leave. */
    const val KEEP_MS = 3 * 3_600_000L
    private const val EARLY_MS = 5 * 60_000L
    private const val CHANNEL = "planned_trips"
    private const val ID = 607

    private fun pack(p: Place) = JSONObject().put("n", p.name).put("s", p.sub).put("la", p.pos.lat).put("lo", p.pos.lon)
    private fun place(o: JSONObject) = Place(o.optString("n"), o.optString("s"), LL(o.getDouble("la"), o.getDouble("lo")))

    fun write(p: NavEngine.PlannedTrip): String = pack(p.dest).put("a", p.arriveBy).put("l", p.leaveBy).put("r", p.road).put("f", p.from)
        .put("v", JSONArray().apply { p.stops.forEach { put(pack(it)) } }).toString()

    /** The planned trip in [raw], or null when there's none or it can't be read. */
    fun read(raw: String): NavEngine.PlannedTrip? = try {
        val o = JSONObject(raw)
        if (!o.has("la")) null else {
            val v = o.optJSONArray("v") ?: JSONArray()
            NavEngine.PlannedTrip(place(o), o.getLong("a"), o.getLong("l"), (0 until v.length()).map { place(v.getJSONObject(it)) }, o.optString("r"), o.optString("f"))
        }
    } catch (e: Exception) { null }

    /** The time, with the day when it isn't today. */
    fun time(ms: Long): String = Clock.format(if (sameDay(ms, System.currentTimeMillis())) "" else "EEE ").format(Date(ms))

    fun sameDay(a: Long, b: Long): Boolean {
        val x = Calendar.getInstance().apply { timeInMillis = a }; val y = Calendar.getInstance().apply { timeInMillis = b }
        return x.get(Calendar.YEAR) == y.get(Calendar.YEAR) && x.get(Calendar.DAY_OF_YEAR) == y.get(Calendar.DAY_OF_YEAR)
    }

    /** Whether the notification for [p] is due at [now], and hasn't been shown ([told]: the time to leave it was last shown for). */
    fun due(p: NavEngine.PlannedTrip?, now: Long, told: String): Boolean =
        p != null && p.scheduled && now >= p.leaveBy - EARLY_MS - 60_000L && now < p.until && told != p.leaveBy.toString()

    private fun alarm(ctx: Context, n: Int) = PendingIntent.getBroadcast(ctx, ID + n, Intent(ctx, PlannedReceiver::class.java).setAction("remind$n"),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)

    /** Sets the reminder for [p] (none for an "arrive by" trip, or once its time has gone). */
    fun arm(ctx: Context, p: NavEngine.PlannedTrip) {
        val now = System.currentTimeMillis()
        if (!p.scheduled || p.leaveBy <= now) return
        try {
            val am = ctx.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            if (Build.VERSION.SDK_INT < 31) am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, p.leaveBy, alarm(ctx, 0))
            else {
                // (ten minutes is the shortest window Android keeps to; the second one also wakes a phone that has been left lying still)
                am.setWindow(AlarmManager.RTC_WAKEUP, maxOf(now, p.leaveBy - EARLY_MS), 2 * EARLY_MS, alarm(ctx, 0))
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, p.leaveBy, alarm(ctx, 1))
            }
        } catch (e: Exception) { }
    }

    fun cancel(ctx: Context) {
        val am = ctx.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        am.cancel(alarm(ctx, 0)); am.cancel(alarm(ctx, 1))
        (ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager).cancel(ID)
    }

    fun allowed(ctx: Context): Boolean = try { (ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager).areNotificationsEnabled() } catch (e: Exception) { true }

    fun show(ctx: Context, p: NavEngine.PlannedTrip) {
        val prefs = Prefs(ctx)
        if (!due(p, System.currentTimeMillis(), prefs.s(PreferenceKeys.PLANNED_TOLD, ""))) return
        prefs.put(PreferenceKeys.PLANNED_TOLD, p.leaveBy.toString())
        try {
            val nm = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.createNotificationChannel(NotificationChannel(CHANNEL, L.t("Planned trips"), NotificationManager.IMPORTANCE_HIGH))
            val open = PendingIntent.getActivity(ctx, ID, Intent(ctx, MainActivity::class.java).setAction(ACTION_OPEN)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            nm.notify(ID, Notification.Builder(ctx, CHANNEL).setSmallIcon(R.drawable.ic_stat_nav)
                .setContentTitle(L.t("Leave at {0} for {1}", time(p.leaveBy), p.dest.name)).setContentText(L.t("Tap to see the route"))
                .setContentIntent(open).setCategory(Notification.CATEGORY_REMINDER).setAutoCancel(true).build())
        } catch (e: Exception) { }
    }

    /** Whether the app is the one on screen (its own question comes up at the time then). */
    fun onScreen(): Boolean = try {
        val i = android.app.ActivityManager.RunningAppProcessInfo(); android.app.ActivityManager.getMyMemoryState(i)
        i.importance == android.app.ActivityManager.RunningAppProcessInfo.IMPORTANCE_FOREGROUND
    } catch (e: Exception) { false }
}

/** Woken by Android at a scheduled trip's time to leave. */
class PlannedReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        try {
            val prefs = Prefs(context)
            val p = PlannedReminder.read(prefs.s(PreferenceKeys.PLANNED, "{}")) ?: return
            if (PlannedReminder.onScreen()) return
            L.set(prefs.s(PreferenceKeys.APP_LANG, "auto"))
            Clock.init(context, prefs)
            PlannedReminder.show(context, p)
        } catch (e: Exception) { }
    }
}
