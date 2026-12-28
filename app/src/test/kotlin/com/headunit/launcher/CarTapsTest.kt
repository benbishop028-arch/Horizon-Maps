package com.headunit.launcher

import androidx.compose.ui.geometry.Rect
import com.headunit.launcher.ui.CarTaps
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class CarTapsTest {
    @Test fun theSharingQuestionTakesTheTapFromWhatIsUnderIt() {
        val did = ArrayList<String>()
        fun put(id: String, r: Rect) = CarTaps.set(id, r) { did += id }
        put("ask-yes", Rect(100f, 100f, 200f, 150f)); put(CarTaps.ASK_CARD, Rect(50f, 50f, 300f, 200f))
        // (placed again after the question, as the trip card is when its figures change)
        put("end", Rect(120f, 90f, 400f, 400f))
        CarTaps.hit(150f, 120f); CarTaps.hit(150f, 180f); CarTaps.hit(350f, 350f)
        assertEquals(listOf("ask-yes", CarTaps.ASK_CARD, "end"), did)
        listOf("ask-yes", CarTaps.ASK_CARD).forEach(CarTaps::remove)
        did.clear(); CarTaps.hit(150f, 120f); assertEquals(listOf("end"), did)
        CarTaps.remove("end"); assertFalse(CarTaps.hit(150f, 120f))
    }
}
