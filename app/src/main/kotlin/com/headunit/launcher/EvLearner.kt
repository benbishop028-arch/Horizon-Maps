package com.headunit.launcher

/**
 * Cuts a drive into pieces of 5 % of battery for [EvModel] to learn from. A piece starts when the car's level first drops (so the
 * car's whole-number rounding only counts at one end); it keeps the kilometres at each speed, the hours (standing counts, the
 * heating runs), the cold and the hills. A piece is thrown away when the level goes up (charging) or the position fixes have a gap.
 * No Android in here, so it can be tested: the engine feeds it one reading per position fix.
 */
class EvLearner(private val save: (EvModel.Piece) -> Unit) {
    private var soc = -1
    private var armed = false
    private var last = -1
    private var rise = 0
    private val d = DoubleArray(3)
    private val w = DoubleArray(3)
    private var hours = 0.0
    private var coldH = 0.0
    private var climb = 0.0
    private var descent = 0.0
    private var altRef = Double.NaN
    private var prevAt = -1L

    private fun clear() { d.fill(0.0); hours = 0.0; coldH = 0.0; climb = 0.0; descent = 0.0; altRef = Double.NaN }
    private fun restart(level: Int) { soc = level; last = level; rise = 0; armed = false; clear() }

    private fun done(drop: Int) {
        // (under 2 km tells nothing; a car without GPS heights counts as flat)
        if (d.sum() < 2.0 || hours <= 0.0) return
        save(EvModel.Piece(d[0], d[1], d[2], hours, coldH, EvModel.hillKwh(climb, descent), drop / 100.0))
    }

    /** Not learning now (not the car's engine, no battery level, not an electric car). */
    fun off() { soc = -1; armed = false; prevAt = -1L }

    /** The end of a trip: what's left of a piece counts when the level has dropped by 3 or more. */
    fun end(level: Int?) {
        if (armed && level != null && soc - level >= 3) done(soc - level)
        off()
    }

    /**
     * One position fix. [level]: the car's battery %; [distM]: metres since the last fix; [speed]: m/s; [alt]: GPS height or NaN;
     * [coldDeg]: degrees below 18 now.
     */
    fun tick(level: Int, now: Long, distM: Double, speed: Double, alt: Double, coldDeg: Double) {
        val dt = if (prevAt >= 0) (now - prevAt) / 1000.0 else 0.0
        val gap = prevAt >= 0 && dt > 10.0
        prevAt = now
        // a gap in the fixes: the piece's distance and time stop short of its battery drop, so it's thrown away, never saved
        if (gap) { restart(level); return }
        if (soc < 0) restart(level)
        else {
            // charging: the level climbs by 2 or more in total with no drop in between (a single rise of 1 is the car's regeneration)
            if (level > last) rise += level - last else if (level < last) rise = 0
            last = level
            if (rise >= 2) restart(level)
            else if (level < soc) {
                if (!armed) { soc = level; armed = true; clear() }
                else if (soc - level >= 5) { done(soc - level); soc = level; clear() }
            }
        }
        if (!armed || dt < 0.2) return
        // time counts even when standing (heating still uses power); distance and hills only when moving
        hours += dt / 3600.0
        coldH += coldDeg * dt / 3600.0
        if (speed < 0.8 || distM > dt * 70.0) return
        EvModel.weights(distM / dt * 3.6, w)
        for (k in 0..2) d[k] += distM / 1000.0 * w[k]
        if (!alt.isNaN()) {
            // (GPS height jitters, so a climb or descent only counts once it passes 3 m from the last counted height)
            if (altRef.isNaN()) altRef = alt
            else if (alt - altRef >= 3.0) { climb += alt - altRef; altRef = alt }
            else if (altRef - alt >= 3.0) { descent += altRef - alt; altRef = alt }
        }
    }
}
