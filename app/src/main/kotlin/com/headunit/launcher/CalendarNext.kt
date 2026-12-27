package com.headunit.launcher

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.pm.PackageManager
import android.provider.CalendarContract
import android.provider.CalendarContract.Instances

/** Your next appointment with an address, for the "Dentist at 14:30" card. Off until switched on; nothing but the address leaves the device. */
internal object CalendarNext {
    const val AHEAD_MS = 3 * 3600_000L
    /** Time to park and walk in, on top of the drive. */
    const val SPARE_MIN = 5

    class Event(val title: String, val begin: Long, val where: String, val allDay: Boolean = false, val off: Boolean = false)

    fun allowed(ctx: Context) = try { ctx.checkSelfPermission(Manifest.permission.READ_CALENDAR) == PackageManager.PERMISSION_GRANTED } catch (e: Exception) { false }
    fun on(ctx: Context, prefs: Prefs) = prefs.b(PreferenceKeys.CALENDAR_NEXT, false) && allowed(ctx)

    /** The appointments of the next three hours that are somewhere, soonest first. Not on the main thread. */
    fun upcoming(ctx: Context, now: Long): List<Event> {
        val out = ArrayList<Event>()
        try {
            val uri = Instances.CONTENT_URI.buildUpon().also { ContentUris.appendId(it, now); ContentUris.appendId(it, now + AHEAD_MS) }.build()
            ctx.contentResolver.query(uri, arrayOf(Instances.TITLE, Instances.BEGIN, Instances.EVENT_LOCATION, Instances.ALL_DAY, Instances.STATUS, Instances.SELF_ATTENDEE_STATUS), null, null, null)?.use { c ->
                while (c.moveToNext() && out.size < 100) out += Event(c.getString(0)?.trim().orEmpty(), c.getLong(1), ContactPlaces.oneLine(c.getString(2)), c.getInt(3) == 1,
                    !c.isNull(4) && c.getInt(4) == CalendarContract.Events.STATUS_CANCELED || !c.isNull(5) && c.getInt(5) == CalendarContract.Attendees.ATTENDEE_STATUS_DECLINED)
            }
        } catch (e: Exception) { }
        return pick(out, now)
    }

    fun pick(all: List<Event>, now: Long): List<Event> =
        all.filter { !it.allDay && !it.off && it.begin > now && it.begin <= now + AHEAD_MS && isPlace(it.where) }.sortedBy { it.begin }

    private val ONLINE = Regex("https?:|www\\.|\\b(zoom|teams|webex|skype|google meet|facetime|online|phone call|video call|virtual)\\b", RegexOption.IGNORE_CASE)
    private val ROOM = Regex("^((meeting|conference|board) ?)?room\\b|^(office|home|tbc|tba)$", RegexOption.IGNORE_CASE)

    /** Somewhere to drive to: not a video call, a link, or a room in a building it doesn't name. */
    fun isPlace(s: String): Boolean = s.length >= 5 && s.any { it.isLetter() } && !ONLINE.containsMatchIn(s) && !(ROOM.containsMatchIn(s) && ',' !in s)

    /** When to set off, or 0 when the drive's length isn't known. */
    fun leaveBy(begin: Long, mins: Int): Long = if (mins < 0) 0L else begin - (mins + SPARE_MIN) * 60_000L
}
