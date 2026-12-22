package com.headunit.launcher

/**
 * Which car parks are for anyone to use. OpenStreetMap maps every residents' court, works yard and row of garages as a car park too,
 * mostly with no name; the public ones have a name, a charge, or are marked as open to all.
 */
object PublicParking {
    /** Words in a car park's name that mean it isn't for everyone. (In small letters: also used in the map's own filter.) */
    val PRIVATE_WORDS = listOf("staff", "permit", "resident", "private", "employee", "tenant", "customers only", "compound", "privé", "privat", "personeel", "mitarbeiter", "anwohner", "bewoner")

    /** OpenStreetMap's access values that shut the public out (asked of the server, so they don't fill up its answer). */
    const val SHUT = "^(private|no|customers|permit|residents|employees|staff|delivery|destination|military)$"
    /** Kinds of parking that are always somebody's own. */
    const val OWN = "^(garage_boxes|garage_box|carports|carport|sheds)$"

    fun nameOk(name: String): Boolean { val n = name.lowercase(); return PRIVATE_WORDS.none { it in n } }

    /** By its OpenStreetMap tags ([tag] gives "" for one it hasn't got). */
    fun isPublic(tag: (String) -> String): Boolean {
        val access = tag("access")
        if (Regex(SHUT).matches(access) || Regex(OWN).matches(tag("parking"))) return false
        val name = tag("name")
        if (!nameOk(name)) return false
        return name.isNotBlank() || access in setOf("yes", "public", "permissive") || tag("fee") == "yes" || tag("charge").isNotBlank() ||
            tag("park_ride").let { it.isNotBlank() && it != "no" } || tag("parking") == "multi-storey" || tag("operator").isNotBlank() || tag("brand").isNotBlank()
    }
}
