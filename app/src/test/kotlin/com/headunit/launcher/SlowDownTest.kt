package com.headunit.launcher

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SlowDownTest {
    @Test fun saidOnceFurtherOver() {
        val s = SlowDown()
        assertFalse(s.due(14.0, 13.9, 1.4, 1.4)); assertFalse(s.due(16.0, 13.9, 1.4, 1.4))
        assertTrue(s.due(17.0, 13.9, 1.4, 1.4)); assertFalse(s.due(18.0, 13.9, 1.4, 1.4)); assertFalse(s.due(15.0, 13.9, 1.4, 1.4)); assertFalse(s.due(18.0, 13.9, 1.4, 1.4))
    }
    @Test fun againOnceBackDownOrTheLimitChanges() {
        val s = SlowDown()
        assertTrue(s.due(17.0, 13.9, 1.4, 1.4)); assertFalse(s.due(13.0, 13.9, 1.4, 1.4)); assertTrue(s.due(17.0, 13.9, 1.4, 1.4))
        assertTrue(s.due(17.0, 8.3, 1.4, 1.4))
    }
    @Test fun neverWithTheBeepOrNoLimit() { val s = SlowDown(); assertFalse(s.due(30.0, 13.9, 1.4, 0.0)); assertFalse(s.due(30.0, null, 1.4, 1.4)) }
}
