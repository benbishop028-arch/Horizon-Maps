package com.headunit.launcher

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TomTomRetryTest {
    @Test fun tooManyAtOnceIsAskedAgain() {
        assertTrue(TomTomRest.worthAnother(403, "<h1>Developer Over Qps</h1>", accepted = false))
        assertTrue(TomTomRest.worthAnother(429, "", accepted = false))
    }

    @Test fun aKeyThatWorkedBeforeIsNotSuddenlyWrong() = assertTrue(TomTomRest.worthAnother(403, "", accepted = true))

    @Test fun aWrongKeyOrTheDailyLimitIsNot() {
        assertFalse(TomTomRest.worthAnother(403, "Developer Inactive", accepted = false))
        assertFalse(TomTomRest.worthAnother(401, "", accepted = true))
        assertFalse(TomTomRest.worthAnother(429, "daily quota exceeded", accepted = false))
        assertFalse(TomTomRest.worthAnother(500, "", accepted = true))
    }
}
