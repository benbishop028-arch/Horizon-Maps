package com.headunit.launcher

/**
 * What a motorway exit is called when the route gives it no number (desko1973, #720). In Poland the junctions have names (Rzeszów Wschód)
 * and no numbers, and the turn card could only say "Exit". The map has them, so they're read from its own tiles (see [TileRoads.junctions]).
 */
internal object JunctionNames {
    /** How far from the exit the map's junction may be: it is where the slip road leaves, give or take. */
    const val REACH = 220.0
    /** How far before the exit it is looked up. */
    const val FROM = 6000.0

    /** The nearest junction to the exit at [p]: its number if the map has one, otherwise its name. Null for none. */
    fun pick(p: LL, all: List<TileRoads.Junction>): TileRoads.Junction? {
        val near = all.map { it to Geo.dist(p, LL(it.lat, it.lon)) }.filter { it.second <= REACH }.minByOrNull { it.second } ?: return null
        val j = near.first
        // (a list of numbers, or something that is no number at all, isn't on the sign like that)
        val ref = j.ref.takeIf { it.length <= 5 && it.any(Char::isDigit) }.orEmpty()
        return if (ref.isEmpty() && j.name.isEmpty()) null else TileRoads.Junction(if (ref.isEmpty()) j.name else "", ref, j.lat, j.lon)
    }
}
