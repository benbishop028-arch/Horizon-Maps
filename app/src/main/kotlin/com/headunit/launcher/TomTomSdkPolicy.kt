package com.headunit.launcher

/**
 * Whether TomTom's Maps and Navigation SDK can run on this device. It only ships code for 64-bit chips (arm64-v8a, x86_64), needs
 * Vulkan 1.0 for its map, and TomTom recommends 2 GB of memory. Starting it on a device that can't run it would crash the app in
 * native code (which can't be caught), so this is asked first. Kept free of Android classes so it can be tested.
 */
object TomTomSdkPolicy {
    enum class Problem { NEEDS_64_BIT, NEEDS_VULKAN, LOW_MEMORY }

    /** TomTom's recommended minimum (2 GB); a unit reports a little under its label, so 1.8 GB counts. */
    const val MIN_MEMORY_MB = 1800L

    /** The first thing stopping the SDK from running here, or null when nothing does. */
    fun problem(is64BitProcess: Boolean, hasVulkan: Boolean, totalMemoryMb: Long): Problem? = when {
        !is64BitProcess -> Problem.NEEDS_64_BIT
        !hasVulkan -> Problem.NEEDS_VULKAN
        totalMemoryMb < MIN_MEMORY_MB -> Problem.LOW_MEMORY
        else -> null
    }
}
