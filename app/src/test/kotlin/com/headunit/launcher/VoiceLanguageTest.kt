package com.headunit.launcher

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** The voice in a language of its own (#672): only what's worked out inside [L.voiced] changes. */
class VoiceLanguageTest {
    @Test fun voiceSpeaksItsOwnLanguageAndTheScreensStay() {
        L.set("en"); L.setVoice("sv")
        try {
            val screen = L.t("You have arrived")
            val said = L.voiced { L.t("You have arrived") }
            assertEquals("You have arrived", screen)
            assertEquals("sv", L.voiced { L.lang })
            assertEquals("en", L.lang)
            L.set("sv"); val swedish = L.t("You have arrived"); L.set("en")
            assertEquals(swedish, said)
        } finally { L.setVoice(""); L.set("en") }
    }

    @Test fun belgianDutchIsDutchInItsOwnVoice() {
        L.set("en"); L.setVoice("nlbe")
        try {
            assertEquals("nl", L.voiced { L.lang })
            assertEquals(listOf("nl_BE", "nl_NL"), L.voiced { L.voiceLocales }.map { it.toString() })
            assertTrue(L.voiceLocales.all { it.language == "en" })
        } finally { L.setVoice("") }
    }

    @Test fun followsTheAppWhenNotSet() {
        L.set("de"); L.setVoice("")
        try { assertEquals("de", L.voiced { L.lang }) } finally { L.set("en") }
    }
}
