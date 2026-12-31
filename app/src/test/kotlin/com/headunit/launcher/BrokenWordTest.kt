package com.headunit.launcher

import com.headunit.launcher.ui.brokenWord
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BrokenWordTest {
    @Test fun splitInsideAWord() = assertTrue(brokenWord("Roadworks", listOf(8)))
    @Test fun splitAtASpace() = assertFalse(brokenWord("Road closed", listOf(5)))
    @Test fun splitAtAHyphen() = assertFalse(brokenWord("Speed-check", listOf(6)))
    @Test fun thaiAndChineseBreakAnywhere() { assertFalse(brokenWord("การตั้งค่า", listOf(3))); assertFalse(brokenWord("道路施工", listOf(2))) }
    @Test fun oneLine() = assertFalse(brokenWord("Police", emptyList()))
}
