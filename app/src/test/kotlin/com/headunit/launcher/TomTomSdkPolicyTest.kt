package com.headunit.launcher

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TomTomSdkPolicyTest {
    @Test fun strongDeviceIsAllowed() = assertNull(TomTomSdkPolicy.problem(true, true, 6000))
    @Test fun thirtyTwoBitIsRefused() = assertEquals(TomTomSdkPolicy.Problem.NEEDS_64_BIT, TomTomSdkPolicy.problem(false, true, 6000))
    @Test fun noVulkanIsRefused() = assertEquals(TomTomSdkPolicy.Problem.NEEDS_VULKAN, TomTomSdkPolicy.problem(true, false, 6000))
    @Test fun littleMemoryIsRefused() = assertEquals(TomTomSdkPolicy.Problem.LOW_MEMORY, TomTomSdkPolicy.problem(true, true, 1000))
    @Test fun twoGbUnitThatReportsALittleUnderIsAllowed() = assertNull(TomTomSdkPolicy.problem(true, true, 1900))
    @Test fun the32BitProblemComesFirst() = assertEquals(TomTomSdkPolicy.Problem.NEEDS_64_BIT, TomTomSdkPolicy.problem(false, false, 500))
}
