package com.headunit.launcher

import android.content.Context

/**
 * The street an address is really on, for the two ends of a route. An address is a point on the house or its plot, and routes go to the
 * road nearest to that: for about one house in twelve (one in six in the rural US) that is some other road, often the one behind it with
 * no way through. The map's own tiles have every street's name, so the right one is looked up there: at once when they are on the device
 * (or in a downloaded area), with no key and no other service.
 */
internal object StreetEnds {
    /** [names]: what the street is called (its local name, and its name in our letters). [pts]: longitude, latitude pairs. */
    class Street(val names: List<String>, val pts: DoubleArray)
    class Near(val at: LL, val metres: Double)

    /** How far from an address its street can be: long plots in the country are the longest. */
    const val FAR = 400.0

    private val SHORT = mapOf("rd" to "road", "ave" to "avenue", "av" to "avenue", "ln" to "lane", "dr" to "drive", "cl" to "close", "gdns" to "gardens", "gdn" to "garden",
        "ct" to "court", "cres" to "crescent", "pl" to "place", "sq" to "square", "blvd" to "boulevard", "hwy" to "highway", "pkwy" to "parkway", "ter" to "terrace",
        "terr" to "terrace", "gr" to "grove", "pde" to "parade", "n" to "north", "s" to "south", "e" to "east", "w" to "west", "c" to "calle", "avda" to "avenida")

    /** A street's name as it is compared: no accents, spaces or marks, and the usual short forms written out ("St. John's Rd" is "Saint Johns Road"). */
    fun key(name: String): String {
        val t = java.text.Normalizer.normalize(name.lowercase().replace("ß", "ss"), java.text.Normalizer.Form.NFD).replace(MARKS, "").replace(QUOTES, "")
        val w = t.split(SPLIT).filter { it.isNotEmpty() }
        return w.mapIndexed { i, x ->
            // ("St" is Saint at the front and Street at the end)
            if (x == "st") (if (i == 0) "saint" else "street") else if (x == "str" || x.length > 4 && x.endsWith("str")) x.removeSuffix("str") + "strasse" else SHORT[x] ?: x
        }.joinToString("")
    }
    private val MARKS = Regex("\\p{Mn}+"); private val QUOTES = Regex("['’`]"); private val SPLIT = Regex("[^\\p{L}\\p{N}]+")

    /** The nearest point of any of [lines] to [p] (longitude, latitude pairs). */
    fun nearest(p: LL, lines: List<DoubleArray>): Near? {
        val ky = 111_320.0; val kx = ky * Math.cos(Math.toRadians(p.lat))
        var bd = Double.MAX_VALUE; var bx = 0.0; var by = 0.0
        for (l in lines) {
            var i = 0
            while (i + 3 < l.size) {
                val ax = (l[i] - p.lon) * kx; val ay = (l[i + 1] - p.lat) * ky
                val dx = (l[i + 2] - p.lon) * kx - ax; val dy = (l[i + 3] - p.lat) * ky - ay
                val q = dx * dx + dy * dy
                val f = if (q <= 0.0) 0.0 else (-(ax * dx + ay * dy) / q).coerceIn(0.0, 1.0)
                val x = ax + dx * f; val y = ay + dy * f; val d = x * x + y * y
                if (d < bd) { bd = d; bx = x; by = y }
                i += 2
            }
        }
        return if (bd == Double.MAX_VALUE) null else Near(LL(p.lat + by / ky, p.lon + bx / kx), Math.sqrt(bd))
    }

    /** The nearest point to [p] of the street called [street], if it is within [far] metres. */
    fun on(p: LL, street: String, all: List<Street>, far: Double = FAR): Near? {
        val k = key(street); if (k.length < 3) return null
        return nearest(p, all.filter { s -> s.names.any { key(it) == k } }.map { it.pts })?.takeIf { it.metres <= far }
    }

    /**
     * Where a trip from [p] should start, when you are at a place on [street]: on that street. Null (leave it as it is) when you are
     * clearly out on some other road already, or already on that street.
     */
    fun start(p: LL, street: String, all: List<Street>, roads: List<DoubleArray>): LL? {
        val own = on(p, street, all, 250.0) ?: return null
        if (own.metres < 8.0) return null
        val any = nearest(p, roads)
        if (any != null && any.metres < 7.0 && any.metres < own.metres - 5.0) return null
        return own.at
    }

    @Volatile private var tiles: BuildingTiles? = null
    internal fun tiles(ctx: Context) = tiles ?: synchronized(this) { tiles ?: BuildingTiles(ctx.applicationContext) { }.also { tiles = it } }

    /** Every road within [reach] metres of [p], or null when the map there can't be had now. Fetches if it must: background threads only. */
    fun parts(ctx: Context, p: LL, reach: Double): List<TileRoads.Part>? = TileRoads.around(tiles(ctx), p.lat, p.lon, reach)

    /** The motorway junctions within [reach] metres of [p], or null when the map there can't be had now. Fetches if it must: background threads only. */
    fun junctions(ctx: Context, p: LL, reach: Double): List<TileRoads.Junction>? = try { TileRoads.junctions(tiles(ctx), p.lat, p.lon, reach) } catch (e: Throwable) { null }

    /** The streets round [p], or null when the map there can't be had now. Fetches if it must: background threads only. */
    fun around(ctx: Context, p: LL): TileRoads.Streets? = try { TileRoads.streets(tiles(ctx), p.lat, p.lon, FAR) } catch (e: Throwable) { null }
}
