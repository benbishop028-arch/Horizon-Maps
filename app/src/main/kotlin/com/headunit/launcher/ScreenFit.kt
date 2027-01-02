package com.headunit.launcher

import kotlin.math.max
import kotlin.math.min

/**
 * Every rule for how big things are on a screen and which layout it gets, in one place and in plain maths (no Android), so they
 * can be checked against real screens in ScreenFitTest. Before this the car screen's cards worked their size out one way and
 * the signs on its map another, and each layout had its own thresholds scattered through the screens: fixing one car's screen
 * kept breaking another's (#367, #418, #449, #455, #470).
 *
 * The app's cards are laid out in "units". On a phone a unit is Android's own (a dp, at the app's size setting). On the car
 * screen it's worked out below from what the car reports.
 */
internal object ScreenFit {

    // ---- your arrow's place across a wide screen (Horizon theme) ----

    /**
     * How far your arrow sits from the middle, as the camera's side padding (it moves by half of it; positive is to the right): the
     * middle of the map left clear between the cards on one side and the buttons on the other, whatever height they reach, so it
     * doesn't wander as they grow and fold. Never dead centre: with nothing beside it, still a little to the driver's side, away from
     * the cards. [panels]: outlines as parts of the screen (left, top, right, bottom); [cardsRight]: the cards are on the right (left-hand drive).
     * [folded]: only the search bar is up, the recent places folded away: half as far from the middle, as there's more map beside it.
     */
    fun arrowShift(panels: List<FloatArray>, cardsRight: Boolean, folded: Boolean = false): Double {
        var left = 0.0; var right = 1.0
        for (p in panels) {
            if (p[2] - p[0] < 0.02f || p[3] - p[1] < 0.02f || p[2] - p[0] > 0.7f) continue
            if (p[0] + p[2] < 1f) left = max(left, p[2].toDouble()) else right = min(right, p[0].toDouble())
        }
        val shift = if (right - left < 0.2) 0.0 else 2.0 * ((left + right) / 2.0 - 0.5)
        return (if (cardsRight) shift.coerceIn(-MAX_SHIFT, -MIN_SHIFT) else shift.coerceIn(MIN_SHIFT, MAX_SHIFT)) * (if (folded) 0.5 else 1.0)
    }
    /**
     * The same on the car screen, where the side the cards are on is known ([cardsRight]) and not read from where they seem to be: a car that
     * reports its screen oddly (Uconnect) had the arrow pushed under them.
     */
    fun carArrowShift(panels: List<FloatArray>, cardsRight: Boolean): Double {
        var cover = 0f
        for (p in panels) if (p[2] - p[0] in 0.02f..0.7f && p[3] - p[1] >= 0.02f) cover = max(cover, (if (cardsRight) 1f - p[0] else p[2]).coerceIn(0f, 1f))
        return arrowShift(listOf(if (cardsRight) floatArrayOf(1f - cover, 0f, 1f, 1f) else floatArrayOf(0f, 0f, cover, 1f)), cardsRight)
    }
    /**
     * "Keep the arrow in the middle" (leedank93, #896): the middle of the whole screen, unless a card on the car screen would cover it there; then
     * beside the cards as ever. [free]: the edges of the part Android Auto's own buttons leave clear, as parts of the screen.
     */
    fun carMiddleShift(panels: List<FloatArray>, cardsRight: Boolean, free: DoubleArray): Double {
        val l = free[0]; val w = free[1] - l
        // (split screen: the middle of the part that is ours)
        val at = if (w < 0.75) 0.5 else (0.5 - l) / w
        val covered = panels.any { p -> p[2] - p[0] in 0.02f..0.7f && p[3] - p[1] >= 0.02f && at > p[0] - ARROW_ROOM && at < p[2] + ARROW_ROOM }
        return if (covered) carArrowShift(panels, cardsRight) else (2.0 * (at - 0.5)).coerceIn(-MAX_SHIFT, MAX_SHIFT)
    }
    /**
     * The car screen with no route and only the search bar up: where the app has your arrow with the recent places folded away, a little to
     * the driver's side of the middle of the whole screen, whether Android Auto's buttons are up or not (it was measured in the part they
     * leave free, which with left-hand drive put it twice as far out). [free]: that part's left and right edges, as parts of the screen.
     */
    fun carFoldedShift(cardsRight: Boolean, free: DoubleArray): Double {
        val l = free[0]; val w = free[1] - l; val side = if (cardsRight) -FOLDED else FOLDED
        // (split screen: the middle of the part that is ours)
        return (if (w < 0.75) 2.0 * side else 2.0 * ((0.5 + side - l) / w - 0.5)).coerceIn(-MAX_SHIFT, MAX_SHIFT)
    }
    /**
     * Your arrow's height as the camera's top padding ([pad]; the arrow sits at (1 + pad) / 2 of the height, so 0.6 is 80% of the way
     * down), kept clear of what covers the bottom [cover] of the screen. [low]: the least it may be; under 0 the arrow goes above the
     * middle, for a card that reaches half way up an upright screen.
     */
    fun arrowPad(pad: Double, cover: Double, low: Double = 0.0): Double =
        if (cover <= 0.0) pad else min(pad, 2.0 * (1.0 - cover - 0.09) - 1.0).coerceAtLeast(low)

    /** Half your arrow and a little air, as a part of the screen's width. */
    private const val ARROW_ROOM = 0.05
    private const val MIN_SHIFT = 0.10
    private const val MAX_SHIFT = 0.42
    /** How far from the middle it is in the app on a wide screen with the recent places folded, as a part of the screen. */
    private const val FOLDED = 0.07

    // ---- Android Auto: the size of a unit ----

    /**
     * Screen pixels per unit on the car screen at Overall size 100%. Based on the screen size the car reports (its dpi, which
     * Android Auto gets from the car maker for the screen's real size), at half Android's standard size (the app's cards are
     * made for a phone held at arm's length; a car screen is further away but has fewer pixels per inch), then kept within
     * the pixel rule: the screen's short edge is never fewer than [MIN_UNITS] units (so cards can't swamp a small screen that
     * reports a high dpi) nor more than [MAX_UNITS] (so they can't come out tiny on a big screen that reports a low one).
     * A squarer screen (Renault's upright ones) goes smaller again for its shape ([shapeFactor], #418).
     */
    fun carUnitPx(wPx: Int, hPx: Int, dpi: Int): Float {
        val dens = (dpi / 160f).coerceAtLeast(0.5f)
        val short = min(wPx, hPx).coerceAtLeast(1).toFloat()
        // (a narrow part of the screen, Android Auto's split screen, a little smaller so the cards fit beside the map)
        val narrow = wPx < 760 || wPx < hPx
        val byDpi = dens * (if (narrow) 0.45f else 0.5f)
        return byDpi.coerceIn(short / MAX_UNITS, short / MIN_UNITS) * shapeFactor(wPx, hPx)
    }
    /**
     * Car screen pixels per Android Auto dp (dpi / 160): the size Android Auto draws its own buttons and text at. Only an impossible
     * dpi is held back, so a 76 dp button stays between a sixteenth and a quarter of the screen's short edge (CroniX-Business, #681).
     */
    fun aaDpPx(wPx: Int, hPx: Int, dpi: Int): Float {
        val short = min(wPx, hPx).coerceAtLeast(1).toFloat()
        return (dpi.coerceAtLeast(1) / 160f).coerceIn(short / 16f / AA_TOUCH_DP, short / 4f / AA_TOUCH_DP)
    }
    /** Android Auto's tap area for a button, in its dp. */
    const val AA_TOUCH_DP = 76f
    /** Android Auto's round buttons as drawn (64 px on Google's test head unit at 800 x 480, 160 dpi); the tap area is a fifth bigger. */
    const val AA_BUTTON_DP = 64f

    /**
     * How much bigger than [carUnitPx] everything is drawn at Overall size 100%, so that one unit is one Android Auto dp and the
     * cards come out the size of Android Auto's own buttons and text on every screen. Before, on small and sharp screens (800 x 480,
     * 1024 x 600, 1280 x 720, any 240 dpi screen) they were about half that, and people had to set Overall size to about 200%
     * (CroniX-Business, #681; windrush50, #680; N8-Yue, #629). 1920 x 1080 at 160 dpi stays as it was (1). Never below 1. The
     * squarer-screen (#418) and split-screen allowances of [carUnitPx] are kept.
     */
    fun carAutoScale(wPx: Int, hPx: Int, dpi: Int): Float {
        if (wPx <= 0 || hPx <= 0 || dpi <= 0) return 1f
        val narrow = wPx < 760 || wPx < hPx
        // (a small screen that says it's sharp, 800 x 480 at 240 dpi: at Android Auto's size "Where to?", Home and the trip card's
        // times were cut short, so a wide screen always keeps room for [MIN_WIDE_UNITS] across)
        val most = if (narrow) Float.MAX_VALUE else wPx / MIN_WIDE_UNITS
        val target = min(aaDpPx(wPx, hPx, dpi) * shapeFactor(wPx, hPx) * (if (narrow) 0.9f else 1f), most)
        return (target / carUnitPx(wPx, hPx, dpi)).coerceIn(1f, AUTO_MAX)
    }
    /** A wide car screen is at least this many units across at Overall size 100%: what the cards' words need. */
    const val MIN_WIDE_UNITS = 700f
    /** The most [carAutoScale] makes things bigger. */
    const val AUTO_MAX = 2.5f

    /** The car screen's short edge is at least this many units: the cards never take more of a small screen than this allows. */
    const val MIN_UNITS = 800f
    /** ...and at most this many: the cards never come out smaller on a big screen than this allows. */
    const val MAX_UNITS = 1050f

    /** How much smaller the cards are drawn on a car screen of this shape (1 = no change). See [CarScalePolicy.shapeFactor]. */
    fun shapeFactor(wPx: Int, hPx: Int): Float = CarScalePolicy.shapeFactor(wPx, hPx)

    /**
     * Screen pixels per unit for the signs on the car's map (speed limits, cameras, hazards), at Overall size 100%. The same unit
     * as the cards, 1.4 times over (a sign has to be read at a glance from further away than a card), kept so the speed limit sign
     * (56 units wide) is between [SIGN_MIN_SHARE] and [SIGN_MAX_SHARE] of the screen's short edge. They used to be worked out from
     * the pixels alone, apart from the cards, and the two didn't agree.
     */
    fun carSignPx(unitPx: Float, shortPx: Int): Float {
        val short = shortPx.coerceAtLeast(1).toFloat()
        return (unitPx * 1.4f).coerceIn(short * SIGN_MIN_SHARE / 56f, short * SIGN_MAX_SHARE / 56f)
    }
    const val SIGN_MIN_SHARE = 0.07f
    const val SIGN_MAX_SHARE = 0.09f

    // ---- Which layout: picked from the room there is, the same way on the phone and the car ----

    /**
     * How much room a screen has, in units (at Overall size 100%, so a bigger Overall size makes things bigger in the same layout
     * rather than switching to a cramped one, #242).
     *  - TILE: hardly any (Android Auto's split-screen tile, a very short screen): the turn, a one-line trip strip and the speed.
     *  - SHORT: short and wide (a 7-inch 800 x 480 unit, a phone held sideways): side by side, the essentials, one row of shortcuts.
     *  - NARROW: too narrow for cards beside the map: stacked, across the width.
     *  - NORMAL and WIDE: cards beside the map; WIDE has room for everything.
     */
    enum class Room { TILE, SHORT, NARROW, NORMAL, WIDE }

    /** The layout for the car screen, as the car screen's own flags (thresholds as they were, now in one place). */
    class CarLayout(
        val room: Room,
        /** Short, narrow or very wide: smaller gaps and lines. */
        val compact: Boolean,
        /** Really short: no junction close-up or advice. */
        val tiny: Boolean,
        /** Cards across the width, stacked at the bottom. */
        val portrait: Boolean,
        val tile: Boolean,
        val short: Boolean,
    ) { val small: Boolean get() = tile || short }

    /** [layoutW]/[layoutH]: the screen in units at Overall size 100%; [w]/[h]: in the units the cards are drawn in now. */
    fun carLayout(layoutW: Float, layoutH: Float, w: Float, h: Float): CarLayout {
        val aspect = w / h.coerceAtLeast(1f)
        val lowVertical = layoutH < 460f
        val narrow = layoutW < 900f
        val wideLandscape = aspect > 2.0f
        val tiny = layoutH < 330f
        // short, wide screens (800 x 480) are side by side, not stacked: stacked, the cards ran into each other and the speed (#67)
        val shortWide = lowVertical && aspect >= 1.4f
        val portrait = h > w * 1.1f || (narrow && !shortWide)
        val tile = tiny || (layoutW < 600f && lowVertical)
        val short = !tile && lowVertical
        val room = when {
            tile -> Room.TILE
            short -> Room.SHORT
            portrait -> Room.NARROW
            layoutW >= 1400f && layoutH >= 640f -> Room.WIDE
            else -> Room.NORMAL
        }
        return CarLayout(room, lowVertical || narrow || wideLandscape, tiny, portrait, tile, short)
    }

    /** The phone's (and a head unit running the app itself) room, in the app's units (dp at its size setting). */
    fun phoneRoom(w: Float, h: Float): Room = when {
        h < 330f -> Room.TILE
        h < 460f && w > h -> Room.SHORT
        phoneNarrow(w, h) -> Room.NARROW
        w >= 1200f && h >= 640f -> Room.WIDE
        else -> Room.NORMAL
    }
    /**
     * The app's automatic size on a phone or head unit, in percent: 100 on a screen at least as roomy as a usual phone (390 x 820
     * dp), down to 85 on a smaller one, in steps of 5. Android's own dp already makes things the same physical size on every
     * screen, as Google Maps relies on; this stops a small screen being crowded, and a big head unit coming out tiny: many report
     * 160 dpi whatever their real size, so a 10-inch 1920 x 1080 one says it's as roomy as a 14-inch screen. Past the room of a
     * 10-inch tablet (about 1000 x 1000 dp) it grows with the screen, up to 140 (as far as the setting goes).
     */
    fun phoneScalePercent(widthDp: Int, heightDp: Int): Int {
        if (widthDp <= 0 || heightDp <= 0) return 100
        val short = min(widthDp, heightDp).toFloat(); val long = max(widthDp, heightDp).toFloat()
        val fit = min(short / 390f, long / 820f).coerceIn(0.85f, 1f)
        // (never so big that a wide, low screen runs out of height)
        val big = min(kotlin.math.sqrt(short * long) / 1000f, short / 600f).coerceIn(1f, 1.4f)
        return (Math.round(fit * big * 100f / 5f) * 5).coerceIn(85, 140)
    }

    /**
     * The upright layout (the turn card across the top, the trip sheet along the bottom, the map buttons down the side): picked by
     * the screen's width and its shape. Under 720 units wide it's always used; wider, when the screen is clearly taller than it is
     * wide (an upright tablet, a foldable opened out, a head unit turned upright: 800 dp wide used to get the side-by-side layout,
     * with small cards in the corners of a tall screen), up to [UPRIGHT_MAX_W] units wide, past which a screen is a big monitor.
     * [h] is 0 when not known: then width alone, as before.
     */
    fun phoneNarrow(w: Float, h: Float = 0f): Boolean = w < 720f || (h > w * 1.15f && w < UPRIGHT_MAX_W)
    const val UPRIGHT_MAX_W = 1100f
    /** The most the cards across the top and bottom of the upright layout reach, in units: on a wide upright screen they stay in the middle. */
    const val UPRIGHT_CARD_W = 600f

    /**
     * How tall the screen is, in dp as Android reports the window (not the app's own units, so a split-screen half or a small phone
     * is short whatever the app's size setting): SHORT (under 640: a one-line turn card, a one-line sheet and one map button),
     * NORMAL (the slim sheet), TALL (900 and over, a tablet or foldable: room for everything, as it was).
     */
    enum class HeightClass { SHORT, NORMAL, TALL }
    fun heightClass(windowHeightDp: Int): HeightClass = when {
        windowHeightDp in 1..639 -> HeightClass.SHORT
        windowHeightDp >= 900 -> HeightClass.TALL
        else -> HeightClass.NORMAL
    }

    /** A landscape screen as short as a phone held sideways (or a split-screen half), in dp as Android reports the window: under 480. A
     *  7-inch head unit (600) isn't. */
    fun landscapeShort(windowHeightDp: Int): Boolean = windowHeightDp in 1..479

    /**
     * Small text is never drawn smaller than [floorSp] as the user sees it. The app draws everything at 85% of Android's size or less,
     * so a 12 sp label came out near 10 sp, and about 9 sp on a small phone. [density] is the app's own density, [systemDensity]
     * Android's: returns the size to use in the app's units (the same when it's already big enough).
     */
    fun legibleSp(sp: Float, density: Float, systemDensity: Float, floorSp: Float = 11f): Float {
        if (density <= 0f || systemDensity <= 0f) return sp
        return max(sp, floorSp * systemDensity / density)
    }

    /** The car screen's layout and whether it's making room, for the problem report. */
    fun carNote(wPx: Int, hPx: Int, dpi: Int, user: Float): String {
        val u = carUnitPx(wPx, hPx, dpi)
        val w = wPx / u; val h = hPx / u
        val l = carLayout(w, h, w / max(user, 0.01f), h / max(user, 0.01f))
        return "%dx%d px at %d dpi: %.0fx%.0f units, %s layout".format(java.util.Locale.US, wPx, hPx, dpi, w, h, l.room.name.lowercase())
    }

    // ---- Making room: when the cards would cover too much of the map ----

    /**
     * The cards on one side cover [coverShare] of the screen: whether to make room (step the cards down a size and leave the
     * optional cards, such as services and car parks, off). Over [TIGHT_AT] of a landscape screen the road ahead and your arrow
     * have too little room beside them.
     */
    fun needsRoom(coverShare: Float, portrait: Boolean): Boolean = !portrait && coverShare > TIGHT_AT
    const val TIGHT_AT = 0.34f
    /** Is there clearly room for full size again? [coverShare] as drawn now, at [scale] of it. */
    fun roomAgain(coverShare: Float, scale: Float): Boolean = coverShare / scale.coerceAtLeast(0.1f) < TIGHT_AT * 0.85f

    /**
     * How much smaller to draw the turn card and the trip card when together they are [needPx] tall and the screen has [roomPx] for them,
     * [now] being what it is already (1 = full size). Only ever gets smaller, down to 60%.
     */
    fun squeeze(now: Float, needPx: Float, roomPx: Float): Float =
        if (roomPx <= 0f || needPx <= roomPx) now else minOf(now, maxOf(0.6f, now * roomPx / needPx - 0.01f))

    /**
     * The size to give the cards back once there is room for it again (a junction with lanes and a sign is past), or [now] while there
     * isn't, or the difference would be too small to be worth a change. One crowded moment used to leave them small for the whole drive (#769).
     */
    fun unsqueeze(now: Float, needPx: Float, roomPx: Float): Float {
        if (now >= 1f || needPx <= 0f || roomPx <= 0f) return now
        val fits = minOf(1f, now * roomPx / needPx - 0.01f)
        return if (fits >= minOf(1f, now + 0.08f)) fits else now
    }

    /**
     * How much smaller to draw what's on the trip card so it fits across, in steps of 5% (so a figure changing by a digit doesn't resize the
     * card). [share]: the room across over the room needed, as drawn at [now].
     */
    fun tripFit(now: Float, share: Float): Float {
        val want = (now * share).coerceIn(0.6f, 1f)
        val step = kotlin.math.floor(want * 20f + 0.001f) / 20f
        return if (want < now - 0.001f || want >= minOf(1f, now + 0.07f)) step else now
    }
    /** How much smaller the cards are drawn while making room. */
    const val TIGHT_SCALE = 0.9f

    /**
     * Whether the dpi a car reports looks wrong for its resolution: its screen would be under 5 or over 20 inches across the corners
     * (real car screens are about 6 to 16). "small": it says it's tiny, so its dpi is too high; "large": the other way; "" when it
     * looks right (or isn't known). Used to ask the person once whether the text on the car screen is the right size.
     */
    fun dpiDoubt(wPx: Int, hPx: Int, dpi: Int): String {
        if (wPx <= 0 || hPx <= 0 || dpi <= 0) return ""
        val inches = Math.sqrt(wPx.toDouble() * wPx + hPx.toDouble() * hPx) / dpi
        return if (inches < 5.0) "small" else if (inches > 20.0) "large" else ""
    }

    /** The width of Android Auto's column of buttons on the right, and the height of its row along the top, in its dp (measured: 76 to 84). */
    const val AA_BUTTONS = 76f

    /**
     * Android Auto's free part is out of date (the stable area sticks out of it): is the stable area as big as a whole screen
     * again, so the last full-size layout can be put back ([fullWidth] x [fullHeight])? Not a part of a split screen (#767).
     */
    fun wholeAgain(fullWidth: Int, fullHeight: Int, stableWidth: Int, stableHeight: Int): Boolean =
        fullWidth > 0 && fullHeight > 0 && stableWidth >= fullWidth * 0.8 && stableHeight >= fullHeight * 0.6

    /**
     * How far from the right edge the speed goes on the car screen, in pixels: clear of Android Auto's buttons while they are [up], in the
     * corner once they have hidden. Small car screens often go on reporting the free part with the buttons still in it: [right] and
     * [top] are its edges on a screen [width] wide, [stable] the right edge with the buttons always counted (0: not known), and [aaPx]
     * Android Auto's dp in pixels (#757). In split screen the rest of the screen on the right is another app's, not the buttons': the speed
     * only moves out as far as the app's part is known to reach ([edge], see [tileEdge]; JMonkeyy64 had it under the music player).
     */
    fun speedRight(width: Float, right: Float, top: Float, stable: Float, aaPx: Float, up: Boolean, edge: Float = 0f): Float {
        if (up) return (width - (if (stable > width * 0.3f) minOf(right, stable) else right)).coerceAtLeast(0f)
        val r = (width - right).coerceAtLeast(0f); val b = AA_BUTTONS * aaPx
        if (edge > 0f && r > b * 1.5f) return (width - maxOf(right, edge)).coerceAtLeast(0f)
        return if (aaPx > 0f && r >= b && top >= b) r - b else r
    }

    /**
     * Split screen: where the app's part of the screen ends on the right. Android Auto only says what its buttons leave free ([right]), so it is
     * the furthest that has reached, [was] so far (0: nothing yet). Falling back by more than a column of buttons ([column]) is another split.
     */
    fun tileEdge(was: Float, right: Float, column: Float): Float = if (was > right && was - right <= column * 1.4f) was else right

    /**
     * How far from the top the cards start on a tall car screen, in pixels, given the top of the free part it reports ([top]). Android Auto keeps
     * a row free for its buttons and often goes on doing so after they have hidden: then ([up] false) the cards move up into it.
     */
    fun cardsTop(top: Float, aaPx: Float, up: Boolean): Float = if (!up && aaPx > 0f && top >= AA_BUTTONS * aaPx) top - AA_BUTTONS * aaPx else top

    /**
     * Report drawn by the app in its own orange once Android Auto's buttons have faded (#916), in the top right corner or under the speedometer
     * there (#886), instead of Android Auto's own staying up, which it makes black or white. Only where a tap on the map reaches the app ([touch]), and where that corner is free: not on an upright or
     * round screen, nor with the cards on the right ([mirrored]), where Report is on the app's own strip already.
     */
    fun ownReport(keepReport: Boolean, touch: Boolean, upright: Boolean, mirrored: Boolean, round: Boolean): Boolean =
        keepReport && touch && !upright && !mirrored && !round

    /** Where something starts from the top ([own]) so that it's level with a card at [card], when that is only a little lower; NaN: no card. */
    fun levelWith(own: Float, card: Float, most: Float = 34f): Float = if (card > own && card - own <= most) card else own

    /**
     * Where the road name under your arrow starts from the top, with its bottom on [line], the cards' bottom edge: one line or two, and whatever the
     * size of the arrow or 3D model, it stays put. [under]: just below your arrow, where it goes when it would be on top of it on that line, or
     * so far under it that it could be another road's. [was]: on the line already, so it doesn't change its mind over a pixel. NaN: not on the line.
     */
    fun nameOnLine(line: Float, h: Float, under: Float, screen: Float, slack: Float, was: Boolean): Float {
        if (line.isNaN() || screen <= 0f) return Float.NaN
        val y = line - h; val gap = y - under
        return if (gap >= (if (was) -slack else 0f) && gap <= screen * (if (was) 0.26f else 0.22f)) y else Float.NaN
    }

    /**
     * Split screen (#883): how wide the turn card can be beside Android Auto's buttons, right at the top of the map, in the cards' units; 0 when
     * it has to stay under them. [room]: the width the card has under the row, [buttons]: how many are up, [unit]: how wide one is.
     */
    fun besideButtons(room: Float, buttons: Int, unit: Float, least: Float = 220f): Float = (room - buttons * unit).let { if (it >= least) it else 0f }

    /**
     * The same on a wide car screen, where the cards go level with Android Auto's buttons and so ignore the row kept free for them. More than
     * that row at the top is something else, the car's own controls over the map (a Mini's round screen, SanStarko #763): the cards go under it.
     */
    fun wideTop(top: Float, aaPx: Float, most: Float): Float = if (aaPx > 0f && top > AA_BUTTONS * 1.35f * aaPx) maxOf(top - AA_BUTTONS * aaPx, most) else minOf(top, most)

    /**
     * Is the car screen a round one? Android Auto doesn't say: a square map is taken for one (car screens are otherwise wide or tall), unless
     * [mode] (Settings > Android Auto > Round screen) says "on" or "off".
     */
    fun round(wPx: Int, hPx: Int, mode: String): Boolean = when (mode) {
        "on" -> true
        "off" -> false
        else -> wPx > 1 && hPx > 1 && wPx.toFloat() / hPx in 0.94f..1.06f
    }

    /** The part (left, top, right, bottom) of the free area [l], [t], [r], [b] whose corners are still inside a round screen's circle. */
    fun insideCircle(wPx: Int, hPx: Int, l: Int, t: Int, r: Int, b: Int): IntArray {
        val rad = min(wPx, hPx) / 2f; val cx = wPx / 2f; val cy = hPx / 2f
        val out = intArrayOf(maxOf(l, (cx - rad * 0.72f).toInt()), maxOf(t, (cy - rad * 0.65f).toInt()), minOf(r, (cx + rad * 0.72f).toInt()), minOf(b, (cy + rad * 0.65f).toInt()))
        // (split screen, or an area that leaves next to nothing of it: as it was)
        return if (out[2] - out[0] < rad * 0.7f || out[3] - out[1] < rad * 0.6f) intArrayOf(l, t, r, b) else out
    }

    /**
     * Android Auto's split screen: is the app's part of it ([tileW] of a screen [h] high) clearly taller than wide? Then the cards stack across
     * it, as on an upright screen: sized for the whole screen beside it, they ran off its edge.
     */
    fun uprightTile(tileW: Float, h: Float): Boolean = tileW > 0f && h > tileW * 1.25f
    /** Such a part of a split screen, told from the whole screen ([w] by [h]) and what's taken off its left and right. */
    fun uprightPart(w: Int, h: Int, left: Int, right: Int): Boolean { val part = (w - left - right).toFloat(); return part < w * 0.75f && uprightTile(part, h.toFloat()) }

    /**
     * Where the road name under your arrow starts from the left so the cards ([cards]: left, top, right, bottom as parts of a screen [sw] x [sh])
     * don't cover it: [x] if it's clear, moved over a little if that's enough, or NaN when there's no room for it. [w] x [h] at [y], in pixels.
     */
    fun nameClear(x: Float, y: Float, w: Float, h: Float, cards: Array<FloatArray>, from: Int, sw: Float, sh: Float, gap: Float): Float {
        var lo = 0f; var hi = sw; val mid = x + w / 2f; var hit = false
        for (i in from until cards.size) {
            val c = cards[i]
            if (c[2] - c[0] < 0.02f || c[3] - c[1] < 0.02f || y >= c[3] * sh || y + h <= c[1] * sh) continue
            if ((c[0] + c[2]) / 2f * sw < mid) lo = maxOf(lo, c[2] * sw + gap) else hi = minOf(hi, c[0] * sw - gap)
            hit = true
        }
        if (!hit || (x >= lo && x + w <= hi)) return x
        if (hi - lo < w) return Float.NaN
        val to = x.coerceIn(lo, hi - w)
        // (still under your arrow, or it looks like another road's name)
        return if (kotlin.math.abs(to - x) > w * 0.4f) Float.NaN else to
    }

    /**
     * A road name cut in two at the space nearest its middle, for where it has no room on one line (mronion212 #899), or null when it can't be:
     * one word, or so short that it wouldn't help.
     */
    fun nameInTwo(name: String): Pair<String, String>? {
        if (name.length < 12) return null
        val mid = name.length / 2
        val at = name.indices.filter { name[it] == ' ' || name[it] == '-' && it < name.length - 1 }.minByOrNull { kotlin.math.abs(it - mid) } ?: return null
        val a = name.substring(0, if (name[at] == ' ') at else at + 1).trim(); val b = name.substring(at + 1).trim()
        return if (a.length < 3 || b.length < 3) null else a to b
    }

    /** About how wide Android Auto's row of buttons with these [titles] is, in its dp (measured: 457 for Start, Demo, Next route, Cancel). */
    fun stripWidth(titles: List<String>): Float = titles.sumOf { it.length * 10 + 60 } + 12f

    // ---- For checking against real screens (ScreenFitTest) ----

    /** A screen: its size in pixels and the dpi it reports. */
    class Screen(val name: String, val wPx: Int, val hPx: Int, val dpi: Int)

    /**
     * Roughly how much of a car screen the turn card and the trip card under it take at Overall size [user], in units, as the
     * car screen lays them out (turn card width as CarOverlay works it out; heights of a full turn card with one line under it
     * and a trip card with its route bar). For the checks only: the real cards are measured as they're drawn.
     */
    fun carCardsCover(s: Screen, user: Float = 1f): Float {
        val unit = carUnitPx(s.wPx, s.hPx, s.dpi) * user
        val w = s.wPx / unit; val h = s.hPx / unit
        val l = carLayout(w * max(user, 1f), h * max(user, 1f), w, h)
        if (l.portrait) return 0f
        val turnW = if (l.small) min(340f, w * 0.42f) else min(420f, w * 0.36f)
        val turnH = if (l.tile) 70f else if (l.small) 110f else 150f
        val tripH = if (l.tile) 44f else 96f
        return turnW * (turnH + tripH + 40f) / (w * h)
    }

    /** Whether the turn card, trip card and speedometer fit the car screen's height at Overall size [user] (units). */
    fun carCardsFit(s: Screen, user: Float = 1f): Boolean {
        val unit = carUnitPx(s.wPx, s.hPx, s.dpi) * user
        val w = s.wPx / unit; val h = s.hPx / unit
        val l = carLayout(w * max(user, 1f), h * max(user, 1f), w, h)
        val turnH = if (l.tile) 70f else if (l.small) 110f else 150f
        val tripH = if (l.tile) 44f else 96f
        return turnH + tripH + 40f <= h
    }
}
