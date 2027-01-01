package com.headunit.launcher

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The size rules checked against real screens, so a fix for one car or phone can't quietly break another (#367, #418, #449, #455,
 * #470). Add a reporter's screen here when one comes in: its pixels and the dpi it reports (in the problem report).
 */
class ScreenFitTest {
    private val S = ScreenFit::Screen

    /** Car screens seen in reports and the common Android Auto sizes. */
    private val cars = listOf(
        S("7-inch 800x480", 800, 480, 160),
        S("7-inch 1024x600", 1024, 600, 160),
        S("1280x720", 1280, 720, 160),
        S("1280x720 sharp", 1280, 720, 240),
        S("wide 1920x720", 1920, 720, 160),
        S("wide 1920x720 sharp", 1920, 720, 240),
        S("1920x1080", 1920, 1080, 240),
        S("1920x1080 low dpi", 1920, 1080, 160),
        S("ultra-wide 1280x480", 1280, 480, 120),
        S("small screen, high dpi", 800, 480, 240),
        S("2560x1440", 2560, 1440, 320),
        S("ultra-wide 2400x900", 2400, 900, 240),
        S("ultra-wide 1440x540", 1440, 540, 160),
        S("Renault upright", 1024, 1200, 200),
        S("tall 9:16", 1080, 1920, 320),
        S("split-screen tile", 640, 720, 160),
        // a screen from a report (its size, as the problem report gives it; the dpi is assumed): add more as they come in
        S("reported wide 1801x809", 1801, 809, 240),
    )

    /** The rule before it moved here: unchanged for the common screens. */
    private fun oldUnit(s: ScreenFit.Screen): Float {
        val dens = s.dpi / 160f; val short = minOf(s.wPx, s.hPx).toFloat()
        val narrow = s.wPx < 760 || s.wPx < s.hPx
        return (short / 1050f).coerceIn(dens * (if (narrow) 0.45f else 0.5f), dens * 0.98f) * CarScalePolicy.shapeFactor(s.wPx, s.hPx)
    }

    @Test fun commonCarScreensKeepTheirSize() {
        for (s in cars) {
            if (s.name == "1920x1080 low dpi" || s.name == "small screen, high dpi") continue
            assertEquals(s.name, oldUnit(s), ScreenFit.carUnitPx(s.wPx, s.hPx, s.dpi), 0.001f)
        }
    }

    @Test fun pixelRuleKeepsCardsInBoundsWhateverTheDpi() {
        // a small screen that says it's sharp no longer gets cards made for a big one...
        val small = cars.first { it.name == "small screen, high dpi" }
        assertTrue(ScreenFit.carUnitPx(small.wPx, small.hPx, small.dpi) < oldUnit(small))
        // ...and every screen's short edge is between the limits (before the shape and split-screen adjustments)
        for (s in cars) {
            val units = minOf(s.wPx, s.hPx) / (ScreenFit.carUnitPx(s.wPx, s.hPx, s.dpi) / ScreenFit.shapeFactor(s.wPx, s.hPx))
            assertTrue("${s.name}: $units", units >= ScreenFit.MIN_UNITS - 1f && units <= ScreenFit.MAX_UNITS + 1f)
        }
    }

    @Test fun cardsFitEveryCarScreenAtEveryOverallSize() {
        for (s in cars) for (pct in listOf(40, 70, 100, 130, 150, 200, 250, 300)) {
            val u = ScreenFit.carUnitPx(s.wPx, s.hPx, s.dpi)
            val eff = CarScalePolicy.resolve(pct, s.wPx / u, s.hPx / u).effective
            // (when they'd cover too much, the screen makes room: a size down)
            val k = if (ScreenFit.needsRoom(ScreenFit.carCardsCover(s, eff), false)) ScreenFit.TIGHT_SCALE else 1f
            assertTrue("${s.name} at $pct%", ScreenFit.carCardsFit(s, eff * k))
            assertTrue("${s.name} at $pct%: covers ${ScreenFit.carCardsCover(s, eff * k)}", ScreenFit.carCardsCover(s, eff * k) <= 0.4f)
        }
    }

    // ---- 100% is Android Auto's own size (#681) ----

    /** Overall size 100% as drawn, with the automatic size, as CarOverlay and CarScreen work it out. */
    private fun drawnAt100(s: ScreenFit.Screen): Float {
        val u = ScreenFit.carUnitPx(s.wPx, s.hPx, s.dpi)
        val auto = ScreenFit.carAutoScale(s.wPx, s.hPx, s.dpi)
        return CarScalePolicy.resolve(CarScalePolicy.requestedPercent(100, auto), s.wPx / u, s.hPx / u).effective
    }

    @Test fun defaultSizeMatchesAndroidAutosOwn() {
        for (name in listOf("7-inch 800x480", "7-inch 1024x600", "1280x720", "1280x720 sharp", "1920x1080", "1920x1080 low dpi")) {
            val s = cars.first { it.name == name }
            val px = ScreenFit.carUnitPx(s.wPx, s.hPx, s.dpi) * drawnAt100(s)
            val aa = ScreenFit.aaDpPx(s.wPx, s.hPx, s.dpi)
            assertEquals(name, 1f, px / aa, 0.03f)
        }
        assertEquals(2f, ScreenFit.carAutoScale(800, 480, 160), 0.001f)
        // (a small screen that says it's sharp: held back, so words on the cards aren't cut short)
        assertTrue(800f / (ScreenFit.carUnitPx(800, 480, 240) * ScreenFit.carAutoScale(800, 480, 240)) >= ScreenFit.MIN_WIDE_UNITS - 1f)
        assertEquals(1f, ScreenFit.carAutoScale(1920, 1080, 160), 0.001f)
        for (s in cars) assertTrue(s.name, ScreenFit.carAutoScale(s.wPx, s.hPx, s.dpi) in 1f..ScreenFit.AUTO_MAX)
    }

    @Test fun cardsStillFitAndKeepTheirLayoutAtTheNewDefault() {
        for (s in cars) {
            val eff = drawnAt100(s)
            val k = if (ScreenFit.needsRoom(ScreenFit.carCardsCover(s, eff), false)) ScreenFit.TIGHT_SCALE else 1f
            assertTrue(s.name, ScreenFit.carCardsFit(s, eff * k))
            assertTrue("${s.name}: covers ${ScreenFit.carCardsCover(s, eff * k)}", ScreenFit.carCardsCover(s, eff * k) <= 0.4f)
            // (the layout is picked from the screen at the old 100%, so it doesn't change)
            val u = ScreenFit.carUnitPx(s.wPx, s.hPx, s.dpi); val w = s.wPx / u; val h = s.hPx / u
            assertEquals(s.name, ScreenFit.carLayout(w, h, w, h).room, ScreenFit.carLayout(w, h, w / eff, h / eff).room)
        }
    }

    @Test fun cardsLeaveMostOfTheMapAtNormalSize() {
        for (s in cars) assertTrue("${s.name}: ${ScreenFit.carCardsCover(s)}", ScreenFit.carCardsCover(s) <= 0.15f)
    }

    @Test fun mapSignsFollowTheCardsWithinABand() {
        for (s in cars) {
            val short = minOf(s.wPx, s.hPx)
            val sign = ScreenFit.carSignPx(ScreenFit.carUnitPx(s.wPx, s.hPx, s.dpi), short) * 56f / short
            assertTrue("${s.name}: $sign", sign >= ScreenFit.SIGN_MIN_SHARE - 0.001f && sign <= ScreenFit.SIGN_MAX_SHARE + 0.001f)
        }
        // on the usual screens the speed limit sign is about 7.5% of the short edge, as it was
        val wide = cars.first { it.name == "wide 1920x720" }
        assertEquals(0.075f, ScreenFit.carSignPx(ScreenFit.carUnitPx(wide.wPx, wide.hPx, wide.dpi), 720) * 56f / 720f, 0.003f)
    }

    @Test fun eachCarScreenGetsTheLayoutForItsRoom() {
        fun room(s: ScreenFit.Screen): ScreenFit.Room {
            val u = ScreenFit.carUnitPx(s.wPx, s.hPx, s.dpi); val w = s.wPx / u; val h = s.hPx / u
            return ScreenFit.carLayout(w, h, w, h).room
        }
        assertEquals(ScreenFit.Room.NARROW, room(cars.first { it.name == "tall 9:16" }))
        assertEquals(ScreenFit.Room.NARROW, room(cars.first { it.name == "Renault upright" }))
        assertEquals(ScreenFit.Room.NARROW, room(cars.first { it.name == "split-screen tile" }))
        assertEquals(ScreenFit.Room.WIDE, room(cars.first { it.name == "wide 1920x720" }))
        // a bigger Overall size keeps the layout picked at 100% (#242)
        val s = cars.first { it.name == "7-inch 800x480" }
        val u = ScreenFit.carUnitPx(s.wPx, s.hPx, s.dpi); val w = s.wPx / u; val h = s.hPx / u
        assertEquals(ScreenFit.carLayout(w, h, w, h).room, ScreenFit.carLayout(w, h, w / 2f, h / 2f).room)
    }

    @Test fun carLayoutFlagsAreAsTheyWere() {
        // a short split-screen strip: the tile layout
        val t = ScreenFit.carLayout(560f, 300f, 560f, 300f)
        assertTrue(t.tile && t.small && t.tiny)
        // short and wide: side by side, not stacked (#67)
        val sw = ScreenFit.carLayout(1000f, 440f, 1000f, 440f)
        assertTrue(sw.short && !sw.portrait && !sw.tile)
        // narrow and tall: stacked
        assertTrue(ScreenFit.carLayout(800f, 1000f, 800f, 1000f).portrait)
    }

    @Test fun phoneRooms() {
        assertEquals(ScreenFit.Room.NARROW, ScreenFit.phoneRoom(390f, 840f))
        assertEquals(ScreenFit.Room.SHORT, ScreenFit.phoneRoom(840f, 390f))
        assertEquals(ScreenFit.Room.NORMAL, ScreenFit.phoneRoom(1024f, 600f))
        assertEquals(ScreenFit.Room.WIDE, ScreenFit.phoneRoom(1280f, 800f))
        assertTrue(ScreenFit.phoneNarrow(700f) && !ScreenFit.phoneNarrow(720f))
    }

    /** Phones and head units running the app itself: their size in dp (Android's own units), as Android reports it. */
    private val phones = listOf(
        Triple("small phone", 360, 740), Triple("usual phone", 390, 844), Triple("big phone", 412, 915),
        Triple("7-inch head unit 1024x600", 1024, 600), Triple("head unit 1280x720", 1280, 720), Triple("wide head unit 1920x720", 1280, 480),
        Triple("tablet", 800, 1280),
    )

    @Test fun phonesAndHeadUnitsGetAReadableSizeAndTheRightLayout() {
        for ((name, w, h) in phones) {
            val pct = ScreenFit.phoneScalePercent(w, h)
            assertTrue("$name: $pct", pct in 85..100)
            // the app's units: dp at the app's size (0.85 at 100%, as App does)
            val k = 0.85f * pct / 100f
            for ((ww, hh) in listOf(w to h, h to w)) {
                val room = ScreenFit.phoneRoom(ww / k, hh / k)
                if (ww < hh && ww < 500) assertEquals("$name upright", ScreenFit.Room.NARROW, room)
            }
        }
        // a usual phone held sideways is the short, side-by-side layout; a 7-inch head unit has room for everything beside the map
        assertEquals(ScreenFit.Room.SHORT, ScreenFit.phoneRoom(844f / 0.85f, 390f / 0.85f))
        assertEquals(ScreenFit.Room.WIDE, ScreenFit.phoneRoom(1024f / 0.85f, 600f / 0.85f))
        assertEquals(100, ScreenFit.phoneScalePercent(390, 844))
        assertEquals(85, ScreenFit.phoneScalePercent(300, 600))
    }

    @Test fun uprightLayoutByWidthAndShape() {
        // phones, as before
        assertTrue(ScreenFit.phoneNarrow(460f, 990f))
        assertTrue(ScreenFit.phoneNarrow(700f))
        // a tablet held upright and a foldable opened out are upright too; the same tablet sideways is not
        assertTrue(ScreenFit.phoneNarrow(941f, 1506f))
        assertTrue(!ScreenFit.phoneNarrow(1506f, 941f))
        // nearly square: not upright (a foldable's inner screen), so it keeps the side-by-side layout
        assertTrue(!ScreenFit.phoneNarrow(900f, 960f))
        // a big monitor turned upright is past the limit
        assertTrue(!ScreenFit.phoneNarrow(1300f, 2000f))
        assertEquals(ScreenFit.Room.NARROW, ScreenFit.phoneRoom(941f, 1506f))
    }

    @Test fun shortLandscapeIsAPhoneHeldSidewaysNotAHeadUnit() {
        assertTrue(ScreenFit.landscapeShort(390))    // a phone held sideways
        assertTrue(ScreenFit.landscapeShort(300))    // a split-screen half
        assertTrue(!ScreenFit.landscapeShort(600))   // a 7-inch 1024 x 600 head unit
        assertTrue(!ScreenFit.landscapeShort(720))
        assertTrue(!ScreenFit.landscapeShort(0))     // not known
    }

    @Test fun heightClasses() {
        assertEquals(ScreenFit.HeightClass.SHORT, ScreenFit.heightClass(400))   // a split-screen half
        assertEquals(ScreenFit.HeightClass.SHORT, ScreenFit.heightClass(639))
        assertEquals(ScreenFit.HeightClass.NORMAL, ScreenFit.heightClass(640))
        assertEquals(ScreenFit.HeightClass.NORMAL, ScreenFit.heightClass(840))  // a modern phone
        assertEquals(ScreenFit.HeightClass.TALL, ScreenFit.heightClass(900))
        assertEquals(ScreenFit.HeightClass.TALL, ScreenFit.heightClass(1280))  // a tablet
        assertEquals(ScreenFit.HeightClass.NORMAL, ScreenFit.heightClass(0))   // unknown
    }

    @Test fun smallTextIsNeverBelowTheFloorAsTheUserSeesIt() {
        // at the app's 85% a 12 sp label is drawn at 10.2 sp: raised so it's 11
        val up = ScreenFit.legibleSp(12f, 0.85f * 3f, 3f)
        assertEquals(11f, up * 0.85f, 0.01f)
        // on a small phone (77%) more so
        assertEquals(11f, ScreenFit.legibleSp(11f, 0.765f * 3f, 3f) * 0.765f, 0.01f)
        // already big enough: unchanged
        assertEquals(19f, ScreenFit.legibleSp(19f, 0.85f * 3f, 3f), 0.0001f)
        assertEquals(15f, ScreenFit.legibleSp(15f, 1f * 3f, 3f), 0.0001f)
        // never smaller than asked, and safe with a missing density
        assertTrue(ScreenFit.legibleSp(13f, 3f, 3f) >= 13f)
        assertEquals(12f, ScreenFit.legibleSp(12f, 0f, 3f), 0.0001f)
    }

    @Test fun aCarScreenWithADpiThatDoesNotFitItsSizeIsAskedAbout() {
        // real car screens: nothing to ask
        for (s in cars) if (s.name != "small screen, high dpi") assertEquals(s.name, "", ScreenFit.dpiDoubt(s.wPx, s.hPx, s.dpi))
        // 800 x 480 saying it's 240 dpi would make it under 4 inches across: asked
        assertEquals("small", ScreenFit.dpiDoubt(800, 480, 240))
        // a 1080p screen saying 60 dpi would be 37 inches: asked
        assertEquals("large", ScreenFit.dpiDoubt(1920, 1080, 60))
        // not known: nothing
        assertEquals("", ScreenFit.dpiDoubt(0, 0, 0))
    }

    @Test fun makingRoomOnlyOnLandscapeScreensThatAreReallyCovered() {
        assertTrue(ScreenFit.needsRoom(0.4f, false))
        assertTrue(!ScreenFit.needsRoom(0.2f, false))
        assertTrue(!ScreenFit.needsRoom(0.6f, true))
    }

    @Test fun arrowStaysAboveTheCardsAlongTheBottom() {
        fun y(cover: Double, low: Double = -0.4) = (1 + ScreenFit.arrowPad(0.6, cover, low)) / 2
        assertEquals(0.8, y(0.0), 0.001)                     // nothing there: low on the screen
        assertEquals(0.76, y(0.15), 0.001)                   // the trip card
        for (c in listOf(0.15, 0.3, 0.5, 0.6)) assertTrue(y(c) <= 1 - c - 0.08)   // always clear of the card, even one half way up
        assertEquals(0.5, y(0.5, 0.0), 0.001)                // Android Auto: never above the middle, as before
    }

    @Test fun arrowSitsBetweenTheCardsAndTheButtons() {
        fun p(l: Float, t: Float, r: Float, b: Float) = floatArrayOf(l, t, r, b)
        val none = p(0f, 0f, 0f, 0f)
        val turn = p(0f, 0f, 0.35f, 0.3f); val trip = p(0f, 0.8f, 0.35f, 1f); val dock = p(0.92f, 0f, 1f, 0.35f)
        // the middle of the clear map (0.35 to 0.92), whether or not a card is level with the arrow
        assertEquals(0.635, 0.5 + ScreenFit.arrowShift(listOf(turn, trip, dock), false) / 2, 0.001)
        assertEquals(0.635, 0.5 + ScreenFit.arrowShift(listOf(turn, none, dock), false) / 2, 0.001)
        // cards on the right: the mirror image
        assertEquals(0.365, 0.5 + ScreenFit.arrowShift(listOf(p(0.65f, 0f, 1f, 0.3f), none, p(0f, 0f, 0.08f, 0.35f)), true) / 2, 0.001)
        // nothing on the screen, or only the buttons: never dead centre, still to the driver's side
        // the recent places folded away: half way back to the middle, on either side
        assertEquals(0.5675, 0.5 + ScreenFit.arrowShift(listOf(turn, none, dock), false, folded = true) / 2, 0.001)
        assertEquals(0.4325, 0.5 + ScreenFit.arrowShift(listOf(p(0.65f, 0f, 1f, 0.3f), none, p(0f, 0f, 0.08f, 0.35f)), true, folded = true) / 2, 0.001)
        assertTrue(ScreenFit.arrowShift(listOf(none, none, none), false) > 0.05)
        assertTrue(ScreenFit.arrowShift(listOf(none, none, dock), false) > 0.05)
        assertTrue(ScreenFit.arrowShift(listOf(none, none, none), true) < -0.05)
    }

    /** The car screen's speed: beside Android Auto's buttons while they are up, in the corner once they hide (areas from CroniX-Business's log, #757). */
    @Test fun carSpeedGoesBackIntoItsCorner() {
        // 800x480 at 160 dpi, never told that the buttons hid
        assertEquals(84f, ScreenFit.speedRight(800f, 716f, 84f, 716f, 1f, true), 0.1f)
        assertEquals(8f, ScreenFit.speedRight(800f, 716f, 84f, 716f, 1f, false), 0.1f)
        // told that they hid, but not that they came back
        assertEquals(84f, ScreenFit.speedRight(800f, 792f, 8f, 716f, 1f, true), 0.1f)
        // 1280x720 at 240 dpi, told both times: as before
        assertEquals(126f, ScreenFit.speedRight(1280f, 1154f, 126f, 1154f, 1.5f, true), 0.1f)
        assertEquals(12f, ScreenFit.speedRight(1280f, 1268f, 12f, 1154f, 1.5f, false), 0.1f)
        // something else on the right (no row of buttons along the top), or a size not known: kept clear of
        assertEquals(84f, ScreenFit.speedRight(800f, 716f, 0f, 0f, 1f, false), 0.1f)
        assertEquals(84f, ScreenFit.speedRight(800f, 716f, 84f, 0f, 0f, false), 0.1f)
    }

    /** Split screen, the music player on the right: the speed never goes past the app's own part (JMonkeyy64). */
    @Test fun splitScreenSpeedStaysInItsPart() {
        // buttons up, then only Report's row left: the part reaches 830
        var e = ScreenFit.tileEdge(0f, 754f, 76f)
        assertEquals(526f, ScreenFit.speedRight(1280f, 754f, 84f, 754f, 1f, false, e), 0.1f)
        e = ScreenFit.tileEdge(e, 830f, 76f)
        assertEquals(450f, ScreenFit.speedRight(1280f, 830f, 84f, 754f, 1f, false, e), 0.1f)
        // the buttons are back, and hidden again without Android Auto saying so
        e = ScreenFit.tileEdge(e, 754f, 76f)
        assertEquals(526f, ScreenFit.speedRight(1280f, 754f, 84f, 754f, 1f, true, e), 0.1f)
        assertEquals(450f, ScreenFit.speedRight(1280f, 754f, 84f, 754f, 1f, false, e), 0.1f)
        // a smaller part from now on
        assertEquals(430f, ScreenFit.tileEdge(e, 430f, 76f), 0.1f)
    }

    /** The row of buttons over the route choice, against a photo of one (about 457 dp), and never thought narrower than it is. */
    @Test fun routeButtonsRow() {
        val w = ScreenFit.stripWidth(listOf("Start", "Demo", "Next route", "Cancel"))
        assertTrue("$w", w in 457f..530f)
    }

    @Test fun onATallCarScreenTheCardsMoveUpOnceTheButtonsHide() {
        assertEquals(114f, ScreenFit.cardsTop(114f, 1.5f, true), 0.01f)
        assertEquals(0f, ScreenFit.cardsTop(114f, 1.5f, false), 0.01f)
        assertEquals(20f, ScreenFit.cardsTop(20f, 1.5f, false), 0.01f)
        assertEquals(114f, ScreenFit.cardsTop(114f, 0f, false), 0.01f)
    }

    @Test fun theCarsArrowGoesTowardsTheDriverOnEitherSide() {
        // the turn card and trip card on the left (right-hand drive), then the same mirrored
        val left = listOf(floatArrayOf(0.02f, 0.05f, 0.34f, 0.3f), floatArrayOf(0.02f, 0.7f, 0.34f, 0.97f))
        val right = left.map { floatArrayOf(1f - it[2], it[1], 1f - it[0], it[3]) }
        val r = ScreenFit.carArrowShift(left, false); val l = ScreenFit.carArrowShift(right, true)
        assertTrue(r > 0.0); assertEquals(r, -l, 1e-6)
        // the same place the app gives it for cards that size
        assertEquals(ScreenFit.arrowShift(listOf(floatArrayOf(0f, 0f, 0.34f, 1f)), false), r, 1e-6)
        // with no cards it is still a little to the driver's side
        assertTrue(ScreenFit.carArrowShift(emptyList(), false) > 0.0); assertTrue(ScreenFit.carArrowShift(emptyList(), true) < 0.0)
    }

    @Test fun theCarsArrowWithOnlyTheSearchBarIsWhereTheAppHasIt() {
        fun at(right: Boolean, l: Double, r: Double) = l + (r - l) * (0.5 + ScreenFit.carFoldedShift(right, doubleArrayOf(l, r)) / 2)
        // Android Auto's buttons up (a column on the right taken away) or not: the same place on the whole screen
        for (r in listOf(1.0, 0.95, 0.905)) { assertEquals(0.57, at(false, 0.0, r), 1e-6); assertEquals(0.43, at(true, 0.0, r), 1e-6) }
        // split screen: by the middle of our part
        assertEquals(0.285, at(false, 0.0, 0.5), 1e-6); assertEquals(0.215, at(true, 0.0, 0.5), 1e-6)
    }

    @Test fun aWholeScreenAgainIsToldFromAPartOfASplitOne() {
        // the buttons' column and row taken off a whole screen
        assertTrue(ScreenFit.wholeAgain(1280, 660, 1180, 580))
        // beside a music panel, about two thirds of the width
        assertFalse(ScreenFit.wholeAgain(1280, 660, 760, 580))
        assertFalse(ScreenFit.wholeAgain(0, 0, 1180, 580))
    }

    /** A narrow part of Android Auto's split screen stacks its cards; the wide part keeps them beside the map (JMonkeyy64). */
    @Test fun narrowSplitScreenIsUpright() {
        assertTrue(ScreenFit.uprightTile(435f, 720f)); assertTrue(ScreenFit.uprightTile(272f, 480f))
        assertFalse(ScreenFit.uprightTile(832f, 720f)); assertFalse(ScreenFit.uprightTile(756f, 720f)); assertFalse(ScreenFit.uprightTile(652f, 720f))
    }

    /** The road name under the arrow isn't half covered by the cards beside it. */
    @Test fun roadNameKeepsClearOfTheCards() {
        val cards = arrayOf(floatArrayOf(0f, 0.7f, 0.4f, 1f), floatArrayOf(0.7f, 0.8f, 0.8f, 1f), FloatArray(4))
        fun at(x: Float, y: Float, w: Float) = ScreenFit.nameClear(x, y, w, 30f, cards, 0, 1000f, 1000f, 10f)
        assertEquals(450f, at(450f, 900f, 100f), 0.01f)          // clear already
        assertEquals(380f, at(380f, 600f, 100f), 0.01f)          // above the cards
        assertEquals(410f, at(380f, 900f, 200f), 0.01f)          // moved over a little
        assertTrue(at(350f, 900f, 300f).isNaN())                  // no room between them
        assertTrue(at(260f, 900f, 200f).isNaN())                  // too far from your arrow
        assertEquals(350f, ScreenFit.nameClear(350f, 900f, 300f, 30f, cards, 2, 1000f, 1000f, 10f), 0.01f)
    }

    @Test fun `split screen, the turn card goes beside one button but not beside three, #883`() {
        assertEquals(338f, ScreenFit.besideButtons(414f, 1, 76f), 0.1f)
        assertEquals(414f, ScreenFit.besideButtons(414f, 0, 76f), 0.1f)
        assertEquals(0f, ScreenFit.besideButtons(414f, 3, 76f), 0.1f)
    }

    @Test fun `Report goes under the speed only with the speed top right on a wide touch screen, #886`() {
        assertTrue(ScreenFit.reportUnderSpeed(true, true, true, false, false, false))
        assertFalse(ScreenFit.reportUnderSpeed(false, true, true, false, false, false))
        assertFalse(ScreenFit.reportUnderSpeed(true, false, true, false, false, false))
        assertFalse(ScreenFit.reportUnderSpeed(true, true, false, false, false, false))
        assertFalse(ScreenFit.reportUnderSpeed(true, true, true, true, false, false))
        assertFalse(ScreenFit.reportUnderSpeed(true, true, true, false, true, false))
        assertFalse(ScreenFit.reportUnderSpeed(true, true, true, false, false, true))
    }

    /** The tall narrow part of a split car screen, where the cards stack: the arrow goes in the middle (#875). */
    @Test fun anUprightPartOfASplitScreenIsTold() {
        assertTrue(ScreenFit.uprightPart(1920, 1080, 0, 1150)); assertTrue(ScreenFit.uprightPart(1920, 1080, 1150, 0))
        assertFalse(ScreenFit.uprightPart(1920, 1080, 0, 900))      // half: nearly square
        assertFalse(ScreenFit.uprightPart(1920, 1080, 0, 0))
        assertFalse(ScreenFit.uprightPart(1080, 1920, 0, 100))      // an upright screen, not split
    }

    @Test fun `the arrow stays in the middle of the car screen unless a card covers it, #896`() {
        val whole = doubleArrayOf(0.0, 1.0)
        val card = floatArrayOf(0.02f, 0.02f, 0.38f, 0.4f)
        assertEquals(0.0, ScreenFit.carMiddleShift(listOf(card), false, whole), 0.001)
        assertEquals(0.0, ScreenFit.carMiddleShift(listOf(floatArrayOf(0.62f, 0.02f, 0.98f, 0.4f)), true, whole), 0.001)
        // Android Auto's buttons down the left: the middle of the screen is left of the middle of what they leave
        assertEquals(2.0 * (0.4 / 0.9 - 0.5), ScreenFit.carMiddleShift(emptyList(), false, doubleArrayOf(0.1, 1.0)), 0.001)
        // split screen: the middle of the app's own part
        assertEquals(0.0, ScreenFit.carMiddleShift(emptyList(), false, doubleArrayOf(0.4, 1.0)), 0.001)
        // a wide card reaches it: beside the card, as without the setting
        val wide = listOf(floatArrayOf(0.02f, 0.02f, 0.48f, 0.4f))
        assertEquals(ScreenFit.carArrowShift(wide, false), ScreenFit.carMiddleShift(wide, false, whole), 0.001)
        // the search bar along the top isn't in the way
        assertEquals(0.0, ScreenFit.carMiddleShift(listOf(floatArrayOf(0.1f, 0f, 0.9f, 0.1f)), false, whole), 0.001)
    }

    /** A long road name goes on two lines where it has no room (#899). */
    @Test fun aLongNameIsCutNearItsMiddle() {
        assertEquals("Burgemeester" to "van Haarenlaan", ScreenFit.nameInTwo("Burgemeester van Haarenlaan"))
        assertEquals("Karl-Schwed-" to "Gasse Nord", ScreenFit.nameInTwo("Karl-Schwed-Gasse Nord"))
        for (n in listOf("High Street", "Burgemeesterslaan", "A very")) assertNull(ScreenFit.nameInTwo(n))
    }
}
