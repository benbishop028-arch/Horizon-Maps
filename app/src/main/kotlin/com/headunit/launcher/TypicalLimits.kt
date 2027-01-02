package com.headunit.launcher

/**
 * Each country's ordinary speed limits (km/h), for the estimate shown on a road nobody has put a limit on (Settings' "Show estimated
 * limits"). It was one European set for the whole world, so South Africa's 100 km/h country roads said 80 (#857).
 */
object TypicalLimits {
    /** [motorway]; [main]: a trunk or primary road out of town; [minor]: a smaller one; [town]: a through road in town; [street]: a residential street. */
    class Set(val motorway: Int, val main: Int, val minor: Int, val town: Int, val street: Int)

    /** Countries not listed below. */
    private val OTHER = Set(130, 100, 80, 50, 30)

    private val BY: Map<String, Set> = HashMap<String, Set>().apply {
        fun put(codes: String, motorway: Int, main: Int, minor: Int, town: Int, street: Int) {
            val s = Set(motorway, main, minor, town, street)
            for (c in codes.split(' ')) put(c, s)
        }
        put("ZA", 120, 100, 100, 60, 60)
        // (no general limit in the open by law; smaller roads are mostly signed 60 or 80, iam-malc #857)
        put("BW", 120, 120, 80, 60, 60)
        put("AU", 110, 100, 100, 50, 50)
        put("NZ", 100, 100, 100, 50, 50)
        put("CA", 100, 80, 80, 50, 50)
        put("JP", 100, 60, 60, 60, 30)
        put("AR", 130, 110, 110, 60, 40)
        put("RU", 110, 90, 90, 60, 60)
        put("IE", 120, 100, 80, 50, 50)
        put("NL", 100, 80, 80, 50, 30)
        put("BE", 120, 90, 70, 50, 30)
        put("DE AT", 130, 100, 100, 50, 30)
        put("CH", 120, 80, 80, 50, 30)
        put("FR", 130, 80, 80, 50, 30)
        put("ES PT", 120, 90, 90, 50, 30)
        put("IT LU CZ SK HU SI HR RO GR UA LT", 130, 90, 90, 50, 30)
        put("PL BG", 140, 90, 90, 50, 30)
        put("RS", 130, 80, 80, 50, 30)
        put("LV EE", 90, 90, 90, 50, 30)
        put("SE", 110, 70, 70, 50, 30)
        put("NO", 110, 80, 80, 50, 30)
        put("DK", 130, 80, 80, 50, 30)
        put("FI", 120, 80, 80, 50, 30)
    }

    fun of(country: String): Set = BY[country] ?: OTHER

    /** The usual limit (km/h) of a road of OpenStreetMap kind [base] ("primary"); [link]: a slip road; [lit]: street lights, so in town. */
    fun kmh(country: String, base: String, link: Boolean, lit: Boolean): Int {
        val s = of(country)
        return when (base) {
            "motorway" -> if (link) 60 else s.motorway
            "trunk", "primary" -> if (link) 60 else if (lit) s.town else s.main
            "secondary", "tertiary", "unclassified" -> if (link) 50 else if (lit) s.town else s.minor
            "residential" -> s.street
            "living_street" -> 10
            else -> 20
        }
    }
}
