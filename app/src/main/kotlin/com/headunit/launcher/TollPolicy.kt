package com.headunit.launcher

/**
 * Settings › Routes › Offer a route without tolls: when the best
 * route has tolls, a toll-free one is asked for too and shown next to it, unless it's the same road or far slower.
 */
internal object TollPolicy {
    /** TomTom's section types that mean the road costs money: usage-based tolls and vignettes. */
    private val tollSections = setOf("TOLL", "TOLL_VIGNETTE")

    fun isTollSection(sectionType: String): Boolean = sectionType.uppercase() in tollSections

    /** One of TomTom's route sections: what it is, where it starts and ends along the route, and its country (three letters) if it says. */
    class Sec(val type: String, val from: Int, val to: Int, val country: String)

    /** The countries (two letters) with a toll on the way: a vignette section says its own; any other toll's is the country section it's in. */
    fun countries(secs: List<Sec>): Set<String> {
        val lands = secs.filter { it.type.equals("COUNTRY", true) }
        val out = HashSet<String>()
        for (s in secs) if (isTollSection(s.type)) {
            if (s.country.isNotBlank()) out += two(s.country)
            else for (l in lands) if (l.from < s.to && s.from < l.to) out += two(l.country)
        }
        return out
    }

    private val twoOf by lazy { java.util.Locale.getISOCountries().associateBy { try { java.util.Locale("", it).isO3Country.uppercase() } catch (e: Exception) { "" } } }
    private fun two(cc: String): String = if (cc.length == 3) twoOf[cc.uppercase()] ?: cc.uppercase() else cc.uppercase()

    /**
     * Whether the toll-free route is worth showing next to the quickest one: really without tolls, a different road (over 1% longer
     * or shorter, or over 30 s apart) and not far slower (at most twice the time plus 15 minutes).
     */
    fun worthOffering(topLen: Double, topTime: Double, freeLen: Double, freeTime: Double, freeHasToll: Boolean): Boolean =
        !freeHasToll &&
            (kotlin.math.abs(freeLen - topLen) > 0.01 * topLen || kotlin.math.abs(freeTime - topTime) > 30.0) &&
            freeTime <= topTime * 2.0 + 900.0
}
