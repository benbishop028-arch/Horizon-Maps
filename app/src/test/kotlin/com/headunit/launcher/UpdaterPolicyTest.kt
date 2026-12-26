package com.headunit.launcher

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdaterPolicyTest {
    @Test fun acceptsSha256HexAndNormalizesCaseAndWhitespace() {
        val digest = "ABCDEF0123456789".repeat(4)
        assertEquals(digest.lowercase(), UpdaterPolicy.parseSha256("  $digest\n"))
    }

    @Test fun rejectsMissingOrMalformedSha256() {
        assertNull(UpdaterPolicy.parseSha256(""))
        assertNull(UpdaterPolicy.parseSha256("0".repeat(63)))
        assertNull(UpdaterPolicy.parseSha256("0".repeat(65)))
        assertNull(UpdaterPolicy.parseSha256("g".repeat(64)))
        assertNull(UpdaterPolicy.parseSha256("0".repeat(63) + " "))
    }

    @Test fun validatesStructuredReleaseMetadata() {
        assertTrue(UpdaterPolicy.isValidReleaseMetadata("1.0.123", 123, 223))
        assertFalse(UpdaterPolicy.isValidReleaseMetadata("1.0.124", 123, 223))
        assertFalse(UpdaterPolicy.isValidReleaseMetadata("1.0.123", 123, 224))
        assertFalse(UpdaterPolicy.isValidReleaseMetadata("release 1.0.123", 123, 223))
        assertFalse(UpdaterPolicy.isValidReleaseMetadata("1.0.-1", -1, 99))
    }

    @Test fun acceptsOnlyHttpsUrlsWithHosts() {
        assertTrue(UpdaterPolicy.isHttpsUrl("https://github.com/releases/download/app.apk"))
        assertFalse(UpdaterPolicy.isHttpsUrl("http://github.com/app.apk"))
        assertFalse(UpdaterPolicy.isHttpsUrl("file:///tmp/app.apk"))
        assertFalse(UpdaterPolicy.isHttpsUrl("not a url"))
        assertFalse(UpdaterPolicy.isHttpsUrl("https:///missing-host"))
    }

    @Test fun looksAgainSoonerAfterACheckThatFailed() {
        assertFalse(UpdaterPolicy.due(29 * 60_000L, true)); assertTrue(UpdaterPolicy.due(30 * 60_000L, true))
        assertFalse(UpdaterPolicy.due(4 * 60_000L, false)); assertTrue(UpdaterPolicy.due(5 * 60_000L, false))
    }

    @Test fun laterIsForThatVersionOnly() {
        val now = 1_800_000_000_000L; val s = UpdaterPolicy.later(now, 1450)
        assertTrue(UpdaterPolicy.putOff(s, now + 1000, 1450))
        assertFalse(UpdaterPolicy.putOff(s, now + 1000, 1451))
        assertFalse(UpdaterPolicy.putOff(s, now + UpdaterPolicy.LATER_MS, 1450))
    }

    @Test fun laterSurvivesOldSettingsAndAWrongClock() {
        val now = 1_800_000_000_000L
        assertTrue(UpdaterPolicy.putOff("${now + 60_000}", now, 1450))
        assertFalse(UpdaterPolicy.putOff("0", now, 1450)); assertFalse(UpdaterPolicy.putOff("", now, 1450))
        // (the unit started up thinking it's years ago)
        assertFalse(UpdaterPolicy.putOff(UpdaterPolicy.later(now, 1450), now - 86_400_000L * 900, 1450))
    }
}
