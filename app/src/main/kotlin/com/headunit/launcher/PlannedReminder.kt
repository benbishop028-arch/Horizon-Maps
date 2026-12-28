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
    const val EXTRA_ID = "trip"
    /** How long a scheduled trip waits after its time to leave. */
    const val KEEP_MS = 3 * 3_600_000L
    private const val EARLY_MS = 5 * 60_000L
    private const val CHANNEL = "planned_trips"
    private const val ID = 607

    private fun pack(p: Place) = JSONObject().put("n", p.name).put("s", p.sub).put("la", p.pos.lat).put("lo", p.pos.lon)
    private fun place(o: JSONObject) = Place(o.optString("n"), o.optString("s"), LL(o.getDouble("la"), o.getDouble("lo")))

    fun write(p: NavEngine.PlannedTrip): String = pack(p.dest).put("a", p.arriveBy).put("l", p.leaveBy).put("r", p.road).put("f", p.from).put("i", p.id)
        .put("v", JSONArray().apply { p.stops.forEach { put(pack(it)) } }).toString()

    /** The planned trip in [raw], or null when there's none or it can't be read. */
    fun read(raw: String): NavEngine.PlannedTrip? = try {
        val o = JSONObject(raw)
        if (!o.has("la")) null else {
            val v = o.optJSONArray("v") ?: JSONArray()
            NavEngine.PlannedTrip(place(o), o.getLong("a"), o.getLong("l"), (0 until v.length()).map { place(v.getJSONObject(it)) }, o.optString("r"), o.optString("f"), o.optLong("i", o.getLong("l")))
        }
    } catch (e: Exception) { null }

    fun writeAll(list: List<NavEngine.PlannedTrip>): String = list.joinToString(",", "[", "]") { write(it) }

    /** Every trip in [raw], soonest first (an earlier version kept just the one, not in a list). */
    fun readAll(raw: String): List<NavEngine.PlannedTrip> = try {
        if (raw.startsWith("[")) JSONArray(raw).let { a -> (0 until a.length()).mapNotNull { read(a.getJSONObject(it).toString()) } }.sortedBy { it.leaveBy }
        else listOfNotNull(read(raw))
    } catch (e: Exception) { emptyList() }

    /** The time, with the day when it isn't today. */
    fun time(ms: Long): String = Clock.format(if (sameDay(ms, System.currentTimeMillis())) "" else "EEE ").format(Date(ms))

    fun sameDay(a: Long, b: Long): Boolean {
        val x = Calendar.getInstance().apply { timeInMillis = a }; val y = Calendar.getInstance().apply { timeInMillis = b }
        return x.get(Calendar.YEAR) == y.get(Calendar.YEAR) && x.get(Calendar.DAY_OF_YEAR) == y.get(Calendar.DAY_OF_YEAR)
    }

    /** Whether the notification for [p] is due at [now], and hasn't been shown ([told]: the trips it has been shown for). */
    fun due(p: NavEngine.PlannedTrip, now: Long, told: Set<Long>): Boolean = p.scheduled && now >= p.leaveBy - EARLY_MS - 60_000L && now < p.until && p.id !in told

    /** The trip the next reminder is for: the soonest still to come that hasn't had one. */
    fun next(list: List<NavEngine.PlannedTrip>, now: Long, told: Set<Long>): NavEngine.PlannedTrip? =
        list.filter { it.scheduled && it.leaveBy > now && it.id !in told }.minByOrNull { it.leaveBy }

    private fun told(prefs: Prefs): Set<Long> = prefs.s(PreferenceKeys.PLANNED_TOLD, "").split(",").mapNotNull { it.toLongOrNull() }.toSet()

    private fun alarm(ctx: Context, n: Int) = PendingIntent.getBroadcast(ctx, ID + n, Intent(ctx, PlannedReceiver::class.java).setAction("remind$n"),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)

    /** Sets the reminder for the next trip in [list], or takes it away when there's none to come (an "arrive by" trip has none). */
    fun arm(ctx: Context, prefs: Prefs, list: List<NavEngine.PlannedTrip>) {
        try {
            val now = System.currentTimeMillis()
            val am = ctx.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            val p = next(list, now, told(prefs))
            if (p == null) { am.cancel(alarm(ctx, 0)); am.cancel(alarm(ctx, 1)); return }
            if (Build.VERSION.SDK_INT < 31) am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, p.leaveBy, alarm(ctx, 0))
            else {
                // (ten minutes is the shortest window Android keeps to; already inside it, not before its time, or it would come straight back.
                // The second one also wakes a phone that has been left lying still)
                am.setWindow(AlarmManager.RTC_WAKEUP, if (now >= p.leaveBy - EARLY_MS) p.leaveBy else p.leaveBy - EARLY_MS, 2 * EARLY_MS, alarm(ctx, 0))
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, p.leaveBy, alarm(ctx, 1))
            }
        } catch (e: Exception) { }
    }

    /** Takes a trip's notification away. */
    fun hide(ctx: Context, id: Long) { try { (ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager).cancel(id.toString(), ID) } catch (e: Exception) { } }

    fun allowed(ctx: Context): Boolean = try { (ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager).areNotificationsEnabled() } catch (e: Exception) { true }

    fun show(ctx: Context, p: NavEngine.PlannedTrip) {
        val prefs = Prefs(ctx)
        val told = told(prefs)
        if (!due(p, System.currentTimeMillis(), told)) return
        prefs.put(PreferenceKeys.PLANNED_TOLD, (told + p.id).toList().takeLast(40).joinToString(","))
        try {
            val nm = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.createNotificationChannel(NotificationChannel(CHANNEL, L.t("Planned trips"), NotificationManager.IMPORTANCE_HIGH))
            val open = PendingIntent.getActivity(ctx, ID, Intent(ctx, MainActivity::class.java).setAction(ACTION_OPEN).putExtra(EXTRA_ID, p.id)
                .setData(android.net.Uri.parse("horizontrip:" + p.id))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            nm.notify(p.id.toString(), ID, Notification.Builder(ctx, CHANNEL).setSmallIcon(R.drawable.ic_stat_nav)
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
            val trips = PlannedReminder.readAll(prefs.s(PreferenceKeys.PLANNED, ""))
            if (PlannedReminder.onScreen()) { PlannedReminder.arm(context, prefs, trips); return }
            L.set(prefs.s(PreferenceKeys.APP_LANG, "auto"))
            Clock.init(context, prefs)
            for (p in trips) PlannedReminder.show(context, p)
            PlannedReminder.arm(context, prefs, trips)
        } catch (e: Exception) { }
    }
}
