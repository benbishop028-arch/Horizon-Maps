package com.headunit.launcher

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.headunit.launcher.ui.underWhite
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AppColoursTest {
    @Test fun `white writing can be read on a button in the wallpaper's colours`() {
        for (c in listOf(0xFFF0BD85, 0xFFFFFFFF, 0xFFA8C7FA, 0xFFB5E3A0, 0xFFFFB4AB)) {
            val l = underWhite(Color(c)).luminance()
            assertTrue("$c $l", 1.05f / (l + 0.05f) >= 4f); assertTrue("$c isn't black", l > 0.1f)
        }
        // one that's dark enough already is left alone
        assertEquals(Color(0xFF7D5260), underWhite(Color(0xFF7D5260)))
    }
}
