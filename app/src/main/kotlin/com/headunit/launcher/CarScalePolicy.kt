package com.headunit.launcher

import kotlin.math.floor
import kotlin.math.min

/** Resolves Android Auto's requested overall size against the available screen dimensions. */
internal object CarScalePolicy {
    data class Result(
        val requested: Float,
        val effective: Float,
        val maximumPercent: Int
    )

    fun resolve(userPercent: Int, widthDp: Float, heightDp: Float): Result {
        val user = userPercent.coerceIn(40, 300) / 100f
        val rawW = widthDp * user
        val rawH = heightDp * user
        val cap = min(rawW / 560f, rawH / 300f).coerceAtLeast(1f)
        val effective = if (user <= 1f) user else min(user, cap).coerceAtLeast(1f)
        val maximum = (floor(cap.coerceAtMost(3f) * 20.0) * 5).toInt().coerceAtLeast(100)
        return Result(user, effective, maximum)
    }

    /**
     * The size asked for: Overall size (Settings) times the automatic size ([ScreenFit.carAutoScale]), so 100% is Android Auto's
     * own size. Put on top of Overall size rather than into the unit, so the layout picked at 100% is kept and the size is held to
     * what fits, as a bigger Overall size always was (#242, #681).
     */
    fun requestedPercent(userPercent: Int, auto: Float): Int =
        Math.round(userPercent.coerceIn(40, 300) * auto.coerceIn(1f, ScreenFit.AUTO_MAX)).coerceIn(40, 300)

    /** "Up to …% fits", as an Overall size setting (without the automatic size), in steps of 5. */
    fun userMaximum(maximumPercent: Int, auto: Float): Int =
        (floor(maximumPercent / auto.coerceIn(1f, ScreenFit.AUTO_MAX) / 5.0).toInt() * 5).coerceIn(40, 300)

    /** An Overall size set before the automatic size came in, as the setting that looks the same now. */
    fun convertOldSetting(oldPercent: Int, auto: Float): Int =
        (Math.round(oldPercent.coerceIn(40, 300) / auto.coerceIn(1f, ScreenFit.AUTO_MAX) / 5f) * 5).coerceIn(40, 300)

    /**
     * The car screen size choices (Compact, Standard, Large, Extra large) for a screen where up to [maximumPercent] fits: the fixed
     * 135% and 175% were often more than fits, so they did nothing. 0: no car connected yet.
     */
    fun presets(maximumPercent: Int): List<Int> {
        val most = maximumPercent.coerceAtMost(300)
        return when {
            most <= 0 -> listOf(80, 100, 135, 175)
            most < 110 -> listOf(80, 100)
            most < 130 -> listOf(80, 100, most)
            else -> listOf(80, 100, ((100 + most) / 2 + 2) / 5 * 5, most)
        }
    }

    /**
     * How much smaller the app's cards are drawn on a car screen of this shape (1 = no change). The automatic size goes by the
     * screen's short edge, which suits a widescreen or a tall 9:16 screen; but a squarer screen (Renault's upright ones, about
     * 5:6) has a short edge nearly as long as its long one, so the cards came out as big as on a widescreen of far more area and
     * filled it (joel941703-hash, #418). Such a screen is now measured like a 16:9 one with the same area, easing back to
     * no change by 4:3, so landscape head units and widescreens are as before.
     */
    fun shapeFactor(widthPx: Int, heightPx: Int): Float {
        val w = widthPx.coerceAtLeast(1).toFloat(); val h = heightPx.coerceAtLeast(1).toFloat()
        val short = min(w, h)
        val sameArea169 = kotlin.math.sqrt(w * h) * 0.75f
        val geo = (sameArea169 / short).coerceAtMost(1f)
        val ratio = w / h
        // (between square and 4:3 landscape it eases back up to 1, so a screen whose shape changes doesn't jump in size)
        val t = ((ratio - 1f) / (4f / 3f - 1f)).coerceIn(0f, 1f)
        return if (ratio <= 1f) geo else geo + (1f - geo) * t
    }
}
