package com.headunit.launcher

/** When "Next turn on the turn card" set to "When close" shows the turn after the next one. */
object ThenTurn {
    /**
     * [gap]: metres between the two turns; [toFirst]: metres still to go to the first; [speed]: metres a second. Both have to be close: 15
     * seconds or 300 m between them, and the first within 20 seconds or 300 m. [up]: it's already showing for this turn.
     */
    fun close(gap: Double, toFirst: Double, speed: Double, up: Boolean): Boolean =
        up || (gap <= maxOf(300.0, speed * 15.0) && toFirst <= maxOf(300.0, speed * 20.0))
}
