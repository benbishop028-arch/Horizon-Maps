package com.headunit.launcher

/**
 * Settings › Routes › Offer a route without tolls, the same rules for every route service (Mapbox and TomTom): when the best
 * route has tolls, a toll-free one is asked for too and shown next to it, unless it's the same road or far slower.
 */
internal object TollPolicy {
    /** TomTom's section types that mean the road costs money: usage-based tolls and vignettes. */
    private val tollSections = setOf("TOLL", "TOLL_VIGNETTE")

    fun isTollSection(sectionType: String): Boolean = sectionType.uppercase() in tollSections

    /**
     * Whether the toll-free route is worth showing next to the quickest one: really without tolls, a different road (over 1% longer
     * or shorter, or over 30 s apart) and not far slower (at most twice the time plus 15 minutes).
     */
    fun worthOffering(topLen: Double, topTime: Double, freeLen: Double, freeTime: Double, freeHasToll: Boolean): Boolean =
        !freeHasToll &&
            (kotlin.math.abs(freeLen - topLen) > 0.01 * topLen || kotlin.math.abs(freeTime - topTime) > 30.0) &&
            freeTime <= topTime * 2.0 + 900.0
}
