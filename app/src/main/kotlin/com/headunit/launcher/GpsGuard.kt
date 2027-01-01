package com.headunit.launcher

/**
 * Tells a false GPS position from a real one (Dotancom #862, #908). Where GPS is jammed the phone is told it's somewhere else altogether, another
 * country even, and the map went there with it. A GPS that runs on smoothly is always believed, whatever the Wi-Fi and phone masts say (a router that
 * has moved house puts you in the wrong town). It's doubted only when it leaps further than anything could travel, or starts off in
 * another part of the world from the network's; then it has to agree with the phone's network position, until it comes back or the network has nothing to say.
 */
internal class GpsGuard {
    private var last: LL? = null
    private var lastAt = 0L
    private var firstAt = 0L
    private var net: LL? = null
    private var netAcc = 0.0
    private var netAt = 0L
    /** When the doubt began (0: none). */
    private var since = 0L
    val doubting: Boolean get() = since > 0L

    /** A position from Wi-Fi and phone masts. [now]: milliseconds that only go up. */
    fun network(p: LL, accuracy: Double, now: Long) { if (accuracy in 0.1..MAX_NET_ACC) { net = p; netAcc = accuracy; netAt = now } }

    /** The network's position, if it's recent enough to go by. */
    fun network(now: Long): LL? = net?.takeIf { now - netAt < NET_FRESH_MS }

    /** Whether the GPS position [p] is to be used. */
    fun ok(p: LL, now: Long): Boolean {
        val was = last
        val near = network(now)
        val off = if (near == null) 0.0 else Geo.dist(near, p)
        val agrees = near != null && off < FAR_M + netAcc
        // (just opened: nothing yet says the GPS is right, so the network being in another part of the world is enough)
        val young = firstAt == 0L || now - firstAt < SETTLE_MS
        if (since == 0L) {
            if (agrees) return take(p, now)
            val odd = if (young && near != null && off > ELSEWHERE_M) { last = null; true }
                else was != null && lastAt > 0L && Geo.dist(was, p).let { d -> d > LEAP_M && d / (maxOf(now - lastAt, 1000L) / 1000.0) > FASTEST_MS }
            if (!odd) return take(p, now)
            since = now
            return false
        }
        // (back near where it left off, or the network says the same)
        if (agrees || (was != null && lastAt > 0L && Geo.dist(was, p) < minOf(LEAP_M + 60.0 * (now - lastAt) / 1000.0, if (near == null) Double.MAX_VALUE else 20_000.0))) return take(p, now)
        // (nothing to check it against: it can't be doubted for ever)
        if (near == null && now - maxOf(since, netAt) > GIVE_UP_MS) return take(p, now)
        return false
    }

    private fun take(p: LL, now: Long): Boolean { last = p; lastAt = now; since = 0L; if (firstAt == 0L) firstAt = now; return true }

    companion object {
        const val FAR_M = 5_000.0
        const val LEAP_M = 3_000.0
        /** Further off than a router that has moved house explains. */
        const val ELSEWHERE_M = 150_000.0
        const val SETTLE_MS = 60_000L
        /** Faster than an airliner. */
        const val FASTEST_MS = 340.0
        const val MAX_NET_ACC = 3_000.0
        const val NET_FRESH_MS = 90_000L
        const val GIVE_UP_MS = 120_000L
    }
}
