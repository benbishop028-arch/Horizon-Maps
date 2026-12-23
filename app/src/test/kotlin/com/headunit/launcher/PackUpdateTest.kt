package com.headunit.launcher

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PackUpdateTest {
    private val h = 3_600_000L
    private val now = 1_800_000_000_000L

    @Test fun `a new build is offered only once it has settled`() {
        val had = now - 2000 * h
        assertFalse(PackRegions.isNewer(now - 1 * h, had, h, now))
        assertTrue(PackRegions.isNewer(now - 13 * h, had, h, now))
        assertFalse("the same build", PackRegions.isNewer(had - h, had, h, now))
        assertFalse("no date from the server", PackRegions.isNewer(0L, had, h, now))
    }

    @Test fun `parts from two builds are never joined`() {
        assertTrue(OfflineRouter.sameBuild(now, now + h / 2))
        assertFalse(OfflineRouter.sameBuild(now, now - 2000 * h))
        assertTrue("no dates to go by", OfflineRouter.sameBuild(0L, now))
    }
}
