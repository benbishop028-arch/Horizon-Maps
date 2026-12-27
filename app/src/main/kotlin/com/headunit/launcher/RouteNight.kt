package com.headunit.launcher

/** Settings > Route line at night: the route's own colour toned down on the dark map, and its edge no longer nearly white. */
object RouteNight {
    /** The dark map's ground, which the colour is mixed towards. */
    private const val GROUND = "#1B202C"

    /** The line and its edge at night for [look] ("soft", "dark", or anything else for as they are). */
    fun colours(look: String, line: String, edge: String): Pair<String, String> {
        val (keep, white) = when (look) { "soft" -> 0.72 to 0.22; "dark" -> 0.48 to 0.12; else -> return line to edge }
        // (a colour that can't be mixed, such as one with see-through: left as it is)
        if (!Regex("#[0-9a-fA-F]{6}").matches(line)) return line to edge
        val l = MapThemes.mix(GROUND, line, keep)
        return l to MapThemes.mix(l, "#FFFFFF", white)
    }
}
