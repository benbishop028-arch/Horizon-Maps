package com.headunit.launcher

import kotlin.math.max

/** How far before a speed camera you are warned (Settings > Alerts > Camera warning distance). */
internal object CamWarn {
    /** Metres before a camera, at [speed] metres a second: the distance chosen, or about 18 seconds' driving when that is further. */
    fun at(choice: String, speed: Double): Double = max(if (choice == "far") 1000.0 else 500.0, speed * 18.0)

    /** How much further out than [at] the roads by a camera are looked up, so they are known by the time the warning is due. */
    const val AHEAD = 1200.0

    /**
     * Whether to go on waiting for the roads by a camera [d] metres off, to tell which side it is on: only for about 2 seconds from when
     * the warning was due. It used to wait until 250 m whenever they couldn't be looked up, so the warning came far too late.
     */
    fun wait(d: Double, at: Double, speed: Double): Boolean = d > at - max(40.0, speed * 2.0)
}
