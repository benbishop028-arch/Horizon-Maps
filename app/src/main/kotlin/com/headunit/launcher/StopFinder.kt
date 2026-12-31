package com.headunit.launcher

/** Adding a stop without a TomTom key: which list a button's word means, and where along the route to look for a name (#873). */
object StopFinder {
    /** The kind of place (as [Overpass.nearbyAlong] and [NearFiles] know it) behind the "Find along the route" buttons' search words. */
    fun kind(term: String): String? = when (term) {
        "petrol station" -> "fuel"
        "EV charging station" -> "charging"
        "coffee" -> "coffee"
        "restaurant" -> "food"
        "rest area" -> "services"
        "public toilet" -> "toilets"
        else -> null
    }

    /**
     * Up to [max] points along [line] to search round, about [every] metres apart (further on a long route), starting with where you are:
     * a name was only looked for round the start, so a shop halfway along was never found.
     */
    fun points(line: List<LL>, max: Int, every: Double): List<LL> {
        if (line.isEmpty() || max < 1) return emptyList()
        var len = 0.0
        for (i in 1 until line.size) len += Geo.dist(line[i - 1], line[i])
        val step = if (max == 1) Double.MAX_VALUE else maxOf(every, len / (max - 1))
        val out = arrayListOf(line.first())
        var since = 0.0
        for (i in 1 until line.size) {
            since += Geo.dist(line[i - 1], line[i])
            // (a hair short counts: the last point falls exactly on the end)
            if (since >= step * 0.999 && out.size < max) { out += line[i]; since = 0.0 }
        }
        return out
    }
}
