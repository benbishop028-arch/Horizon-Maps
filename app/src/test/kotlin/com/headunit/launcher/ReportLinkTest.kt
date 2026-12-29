package com.headunit.launcher

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** The address a report opens on GitHub with (#794). */
class ReportLinkTest {
    private fun body(u: String) = java.net.URLDecoder.decode(u.substringAfter("&body="), "UTF-8")

    @Test fun `a short report is sent whole`() {
        val text = "Rerouted the wrong way & back\n---\nHorizon Nav 100% + more"
        assertEquals(text, body(ReportLink.url("Title", text)))
    }

    @Test fun `a long one in Hebrew still fits, cut between letters`() {
        val text = "הניווט לא עובד 🚗 ".repeat(600)
        val u = ReportLink.url("כותרת", text)
        assertTrue(u.length <= ReportLink.MAX)
        assertTrue(body(u).length > 500); assertTrue(text.startsWith(body(u)))
    }
}
