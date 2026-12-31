package com.headunit.launcher

import java.text.Normalizer
import kotlin.math.cos
import kotlin.math.floor

/**
 * Turns what was typed into a query for the offline search files (see OfflineSearchDb and .github/scripts/search/searchdb.py).
 * Plain Kotlin with no Android in it, so it's unit tested.
 */
object SearchQuery {
    /** Short forms people type for whole words that are in the names ("Portswood Rd" is "Portswood Road" in the data). */
    private val ABBREV = mapOf(
        "rd" to "road", "ln" to "lane", "sq" to "square", "gdns" to "gardens", "mt" to "mount", "pk" to "park",
        "hwy" to "highway", "blvd" to "boulevard", "av" to "avenue", "ave" to "avenue", "cres" to "crescent",
        // (as they are typed in Colombia: "Cra 57 # 38C-30")
        "cra" to "carrera", "kra" to "carrera", "kr" to "carrera", "cll" to "calle",
    )
    private val HOUSE = Regex("^[0-9]{1,5}[a-z]?$")

    class Parsed(
        /** The words to look for; the last one is a beginning ("st" finds Street) unless [lastWhole]. */
        val words: List<String>,
        /** A house number typed before or after the street ("12 Portswood Road", "Portswood Road 12"), lower case. */
        val house: String?,
        /** A single letter typed last ("High S"): too short to look up, so the results are filtered by it instead. */
        val letter: String?,
        /** The postcode key ("so171bj", "so17"), when what was typed could be the start of one. */
        val postcodeKey: String?,
    )

    private val MARKS = Regex("\\p{Mn}+")
    private val GAPS = Regex("[^\\p{L}\\p{N}]+")
    // "St Mary's" and "Sainsbury\u2019s" are typed without the mark as often as with it
    private val APOSTROPHE_S = Regex("(?<=\\p{L})['\u2019`]s(?![\\p{L}\\p{N}])")

    /** Lower case, accents off, everything but letters and digits as spaces, "Mary's" as "marys". (The index has "mary" and "s": see [matches].) */
    fun words(s: String): List<String> {
        val n = Normalizer.normalize(s.lowercase(), Normalizer.Form.NFKD).replace(MARKS, "").replace(APOSTROPHE_S, "s")
        return n.split(GAPS).filter { it.isNotEmpty() }
    }

    // (in Japanese the number follows the name with no space)
    // (by their ranges: Android 9 and older refuse the script names, the "IsHan" kind, and the app then closed as it started, #894)
    private val JOINED = Regex("(?<=[\u3005\u3040-\u30ff\u3400-\u4dbf\u4e00-\u9fff\uf900-\ufaff])(?=[0-9]{1,5}$)")

    fun parse(q: String): Parsed? {
        var w = words(q.trim().replace(JOINED, " "))
        if (w.isEmpty()) return null
        val compact = q.lowercase().filter { it.isLetterOrDigit() }
        // (letters first, as in the UK and Canada, or digits first, as in the Netherlands, France, Spain, the US and most places)
        val pc = if (compact.length in 2..10 && compact.any { it.isDigit() } && (compact.first().isLetter() || compact.length >= 3) && w.size <= 2) compact else null
        var house: String? = null
        if (w.size >= 2) {
            if (HOUSE.matches(w.first())) { house = w.first(); w = w.drop(1) }
            else if (HOUSE.matches(w.last())) { house = w.last(); w = w.dropLast(1) }
        }
        var letter: String? = null
        if (w.size >= 2 && w.last().length == 1) { letter = w.last(); w = w.dropLast(1) }
        w = w.mapIndexed { i, x -> if (i < w.size - 1 || x.length >= 2) ABBREV[x] ?: x else x }
        if (w.isEmpty() || (w.size == 1 && w[0].length < 2)) return if (pc != null) Parsed(emptyList(), null, null, pc) else null
        return Parsed(w, house, letter, pc)
    }

    /** A word that could be somebody's in the names: "marys" for "Mary's". */
    private fun owned(x: String) = x.length >= 3 && x.endsWith("s") && !x.endsWith("ss")

    /** The match texts to try: the words as typed, then, when one could be "Mary's" in the names, with it as the index has that ("mary s"). */
    fun matches(p: Parsed, cell: String? = null): List<String> {
        val a = match(p, cell)
        if (p.words.none { owned(it) }) return listOf(a)
        val sb = StringBuilder()
        p.words.forEachIndexed { i, x ->
            if (sb.isNotEmpty()) sb.append(' ')
            if (owned(x)) sb.append('"').append(x.dropLast(1)).append(" s\"") else { sb.append(x); if (i == p.words.size - 1) sb.append('*') }
        }
        if (cell != null) sb.append(" cell:").append(cell)
        return listOf(a, sb.toString())
    }

    /** For a search that found nothing: words of five letters or more by their first ones only, so a slip later in the word still finds it (see [close]). Null when none is long enough. */
    fun loose(p: Parsed, cell: String? = null): String? {
        if (p.words.none { it.length >= 5 }) return null
        return p.words.joinToString(" ") { if (it.length >= 5) it.take(4) + "*" else "$it*" } + (if (cell != null) " cell:$cell" else "")
    }

    /** Whether every word typed is in [all], give or take a slip: one letter in a word of five to seven, two in a longer one. The last may be unfinished. */
    fun close(p: Parsed, all: List<String>): Boolean = p.words.withIndex().all { (i, w) ->
        all.any { x ->
            if (w.length < 5) x.startsWith(w)
            else {
                val slips = if (w.length < 8) 1 else 2
                slipsBetween(w, x, slips) <= slips || i == p.words.size - 1 && x.length > w.length && slipsBetween(w, x.take(w.length), slips) <= slips
            }
        }
    }

    /** How many letters are missing, extra, wrong or swapped between two words; more than [max] when it's over that. */
    fun slipsBetween(a: String, b: String, max: Int): Int {
        if (kotlin.math.abs(a.length - b.length) > max) return max + 1
        var before = IntArray(b.length + 1); var last = IntArray(b.length + 1) { it }; var row = IntArray(b.length + 1)
        for (i in 1..a.length) {
            row[0] = i
            for (j in 1..b.length) {
                var v = minOf(last[j] + 1, row[j - 1] + 1, last[j - 1] + (if (a[i - 1] == b[j - 1]) 0 else 1))
                if (i > 1 && j > 1 && a[i - 1] == b[j - 2] && a[i - 2] == b[j - 1]) v = minOf(v, before[j - 2] + 1)
                row[j] = v
            }
            val t = before; before = last; last = row; row = t
        }
        return last[b.length]
    }

    /** How many of the words typed aren't in the name itself (they were found in its town instead). */
    fun missing(p: Parsed, nw: List<String>): Int {
        return p.words.indices.count { i -> nw.none { if (i == p.words.size - 1) it.startsWith(p.words[i]) else it == p.words[i] } }
    }

    /**
     * Where house [num] is, from the numbers mapped in its street ([known]: number, lat, lon): between the nearest ones either side, on
     * its own side of the road (odd or even) when that's known. Null when nothing near enough is mapped.
     */
    fun estimate(num: Int, known: List<Triple<Int, Double, Double>>): Pair<Double, Double>? {
        fun from(l: List<Triple<Int, Double, Double>>, gap: Int, end: Int): Pair<Double, Double>? {
            val lo = l.filter { it.first < num }.maxByOrNull { it.first }; val hi = l.filter { it.first > num }.minByOrNull { it.first }
            // (neighbours a long way apart belong to two roads of the same name, or a road that bends round)
            if (lo != null && hi != null && hi.first - lo.first <= gap && km(lo.second, lo.third, hi.second, hi.third) < 0.4) {
                val f = (num - lo.first).toDouble() / (hi.first - lo.first)
                return lo.second + (hi.second - lo.second) * f to lo.third + (hi.third - lo.third) * f
            }
            return l.filter { kotlin.math.abs(it.first - num) <= end }.minByOrNull { kotlin.math.abs(it.first - num) }?.let { it.second to it.third }
        }
        // ("12a", where 12 is known)
        known.firstOrNull { it.first == num }?.let { return it.second to it.third }
        val side = known.filter { (it.first - num) % 2 == 0 }
        return from(side, 40, 8) ?: from(known, 20, 5)
    }

    /** Whether house [num] is between two known ones on its own side of the road, close together: where a file leaves out what can be worked out, it's really there. */
    fun between(num: Int, known: List<Triple<Int, Double, Double>>): Boolean {
        if (known.any { it.first == num }) return true
        val side = known.filter { (it.first - num) % 2 == 0 }
        val lo = side.filter { it.first < num }.maxByOrNull { it.first } ?: return false; val hi = side.filter { it.first > num }.minByOrNull { it.first } ?: return false
        return hi.first - lo.first <= 40 && km(lo.second, lo.third, hi.second, hi.third) < 0.4
    }

    /** The FTS4 match text: whole words, then the last as a beginning, then the square ("high st* cell:c50578"). */
    fun match(p: Parsed, cell: String? = null): String {
        val sb = StringBuilder()
        p.words.forEachIndexed { i, x ->
            if (sb.isNotEmpty()) sb.append(' ')
            sb.append(x)
            if (i == p.words.size - 1) sb.append('*')
        }
        if (cell != null) sb.append(" cell:").append(cell)
        return sb.toString()
    }

    /** The 1 degree square a point is in, as the search file writes it (searchdb.py cell()). */
    fun cell(lat: Double, lon: Double): String = "c" + ((floor(lat).toInt() + 90) * 360 + floor(lon).toInt() + 180)

    /** The square you're in and the three next to it on your side (the corner you're nearest), nearest first. */
    fun nearCells(lat: Double, lon: Double): List<String> {
        val dy = if (lat - floor(lat) >= 0.5) 1 else -1
        val dx = if (lon - floor(lon) >= 0.5) 1 else -1
        return listOf(cell(lat, lon), cell(lat + dy, lon), cell(lat, lon + dx), cell(lat + dy, lon + dx)).distinct()
    }

    /** Kinds in the file: 1 city, 2 town, 3 village, 4 suburb or hamlet, 5 street, 6 a place (shop, business, landmark). */
    fun score(q: Parsed, name: String, kind: Int, weight: Int, distKm: Double?): Double {
        val nw = words(name)
        val first = q.words.first()
        var s = 0.0
        // the name starts with what was typed (or is it), ahead of a match somewhere in it
        if (nw.firstOrNull()?.startsWith(first) == true) s -= 3.0
        if (nw.size == q.words.size && nw.zip(q.words).all { (a, b) -> a.startsWith(b) }) s -= 2.0
        // a word that's only in the town's name: "Wymondley Road" comes before Grimstone Road in Little Wymondley
        s += 2.0 * missing(q, nw)
        // towns and cities count for more the bigger they are; streets with more house numbers a little more
        s -= when (kind) { 1 -> 4.0; 2 -> 3.0; 3 -> 1.5; 4 -> 0.5; else -> 0.0 }
        if (weight > 0) s -= kotlin.math.ln(1.0 + weight) * (if (kind <= 4) 0.15 else 0.08)
        // and nearer is better: 1 point for every doubling past 2 km
        if (distKm != null) s += kotlin.math.ln(1.0 + distKm / 2.0) / kotlin.math.ln(2.0)
        return s
    }

    /** Distance in km on a flat map: close enough to rank results. */
    fun km(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val x = (lon2 - lon1) * cos(Math.toRadians((lat1 + lat2) / 2)) * 111.2
        val y = (lat2 - lat1) * 111.2
        return kotlin.math.sqrt(x * x + y * y)
    }
}
