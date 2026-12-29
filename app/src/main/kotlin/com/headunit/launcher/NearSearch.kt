package com.headunit.launcher

/** When a search for a shop or place only brings back ones far away: whether to ask again for round here only, and how the two are put together. */
internal object NearSearch {
    const val RADIUS_M = 30_000
    private const val FAR_M = 15_000.0

    /** [place]: the top result is a shop, business or the like, not a town, street or address (those are rightly far away). */
    fun wanted(near: LL?, found: List<Place>, place: Boolean): Boolean = near != null && place && found.isNotEmpty() && found.none { Geo.dist(it.pos, near) < FAR_M }

    /** Whether something round here has every word typed in its name (a house number aside). True when that can't be told: no position, or a postcode. */
    fun hasNear(q: String, near: LL?, found: List<Place>): Boolean {
        val p = SearchQuery.parse(q)
        if (near == null || p == null || p.words.isEmpty() || SearchPieces.firstPart(SearchQuery.words(q)) != null) return true
        return found.any { Geo.dist(it.pos, near) < FAR_M && SearchQuery.missing(p, SearchQuery.words(it.name)) == 0 }
    }

    /** The nearby ones first, then the rest of what was found. */
    fun merge(by: List<Place>, into: MutableList<Place>) {
        val new = by.filter { b -> into.none { it.name.equals(b.name, true) && Geo.dist(it.pos, b.pos) < 60.0 } }
        into.addAll(0, new)
    }

    /** The box round [p] as west, south, east, north. */
    fun box(p: LL): String {
        val la = RADIUS_M / 110_540.0; val lo = RADIUS_M / (111_320.0 * Math.cos(Math.toRadians(p.lat)).coerceAtLeast(0.1))
        return String.format(java.util.Locale.US, "%.4f,%.4f,%.4f,%.4f", p.lon - lo, p.lat - la, p.lon + lo, p.lat + la)
    }
}
