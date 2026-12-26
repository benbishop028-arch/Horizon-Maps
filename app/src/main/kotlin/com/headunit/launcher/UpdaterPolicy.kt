package com.headunit.launcher

import java.net.URI

/** Pure validation rules for update metadata, kept outside Android I/O to make them easy to test. */
internal object UpdaterPolicy {
    /** Accept only a SHA-256 hex digest, normalizing harmless surrounding whitespace and case. */
    fun parseSha256(text: String): String? {
        val value = text.trim().lowercase()
        return value.takeIf { it.length == 64 && it.all { ch -> ch in '0'..'9' || ch in 'a'..'f' } }
    }

    /** Validate structured release metadata without relying on mutable release titles or prose. */
    fun isValidReleaseMetadata(version: String, build: Int, versionCode: Int): Boolean =
        build >= 0 && versionCode == 100 + build && version == "1.0.$build"

    /**
     * Time to look again by itself: half an hour after a check that worked, 5 minutes after one that didn't. [sinceMs] is counted by the
     * time the unit has been running, not its clock, which on a head unit can be years out until it has a signal.
     */
    fun due(sinceMs: Long, worked: Boolean): Boolean = sinceMs >= if (worked) 30 * 60_000L else 5 * 60_000L

    const val LATER_MS = 12 * 3600_000L

    /** What "Later" saves: until when, and for which version. */
    fun later(now: Long, build: Int): String = "${now + LATER_MS}:$build"

    /** Whether "Later" ([saved]) still keeps [build] away: never a newer version than the one put off, nor longer than it said (a clock that was wrong). */
    fun putOff(saved: String, now: Long, build: Int): Boolean {
        val until = saved.substringBefore(':').toLongOrNull() ?: return false
        val which = saved.substringAfter(':', "").toIntOrNull()
        return until - now in 1..LATER_MS && (which == null || build <= which)
    }

    /** Update assets must be HTTPS URLs with a real host; malformed URLs fail closed. */
    fun isHttpsUrl(address: String): Boolean = try {
        val uri = URI(address)
        uri.scheme.equals("https", ignoreCase = true) && !uri.host.isNullOrBlank()
    } catch (_: Exception) { false }
}
