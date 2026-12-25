package com.headunit.launcher

import java.io.File
import java.io.RandomAccessFile

/**
 * UK postcodes with no signal, from the pack's postcodes.tsv. Its lines are "key \t display \t lat \t lon", sorted by key (the
 * postcode in lower case without spaces): "so171bj \t SO17 1BJ \t 50.93410 \t -1.39571". Packs built from Ordnance Survey's
 * Code-Point Open also have a line per district ("so17 \t SO17 ..."), at the middle of its postcodes. Older packs (postcodes from
 * OpenStreetMap only) have none: there the district's middle is worked out from its postcodes as they're read.
 *
 * The file is never loaded: a GB pack has 1.75 million lines (about 60 MB). Each search finds its place with a binary search
 * and reads only the lines that start with what was typed, so a lookup reads a few kilobytes (a district, up to a few MB).
 */
object OfflinePostcodes {
    /** What was typed, read as a UK postcode: [outward] is the district ("SO17"); [inward] the rest, whole or begun ("1BJ", "1"). */
    data class Query(val kind: Kind, val outward: String, val inward: String) {
        /** The start of the lines to read: the postcode in lower case without its space. */
        val key: String get() = (outward + inward).lowercase()
    }
    enum class Kind {
        /** A whole postcode: "SO17 1BJ", "so171bj". */
        FULL,
        /** A district on its own, "SO17", or its start, "SO1". */
        DISTRICT,
        /** A postcode begun past its district: "SO17 1", "SO17 1B" (and "SO171", with no space). */
        PARTIAL,
    }

    private val FULL = Regex("^([A-Z]{1,2}[0-9][A-Z0-9]?) ?([0-9][A-Z]{2})$")
    private val DISTRICT = Regex("^[A-Z]{1,2}[0-9][A-Z0-9]?$")
    private val PART_SPACED = Regex("^([A-Z]{1,2}[0-9][A-Z0-9]?) ([0-9][A-Z]?)$")
    private val PART_JOINED = Regex("^[A-Z]{1,2}[0-9][A-Z0-9]?[0-9][A-Z]?$")
    private val HOUSE = Regex("^(\\d{1,4}[A-Za-z]?),?$")

    /** [q] read as a postcode, whole or begun, in any case and with or without its space; null when it isn't one. */
    fun parse(q: String): Query? {
        val t = q.trim().uppercase(java.util.Locale.ROOT).replace(Regex("\\s+"), " ")
        if (t.length < 2 || t.length > 8) return null
        FULL.matchEntire(t)?.let { return Query(Kind.FULL, it.groupValues[1], it.groupValues[2]) }
        if (DISTRICT.matches(t)) return Query(Kind.DISTRICT, t, "")
        PART_SPACED.matchEntire(t)?.let { return Query(Kind.PARTIAL, it.groupValues[1], it.groupValues[2]) }
        // no space: which part is the district isn't known ("M11" + "1" or "M1" + "11"): every postcode starting with it
        if (PART_JOINED.matches(t)) return Query(Kind.PARTIAL, "", t)
        return null
    }

    /** "12 SO17 1BJ" or "SO17 1BJ 12": the house number and the postcode; null for anything else. */
    fun houseAndPostcode(q: String): Pair<String, Query>? {
        val toks = q.trim().split(Regex("[ ,]+")).filter { it.isNotEmpty() }
        if (toks.size < 2 || toks.size > 4) return null
        for ((num, rest) in listOf(toks.first() to toks.drop(1), toks.last() to toks.dropLast(1))) {
            val n = HOUSE.matchEntire(num)?.groupValues?.get(1) ?: continue
            val pq = parse(rest.joinToString(" ")) ?: continue
            if (pq.kind == Kind.FULL) return n to pq
        }
        return null
    }

    /**
     * The credit Ordnance Survey's licence asks for (the words in Code-Point Open's licence.txt), shown in Settings › About & backup.
     * Code-Point Open is released under the Open Government Licence; the year is the year of the data, which is renewed quarterly.
     */
    fun attribution(year: Int = java.util.Calendar.getInstance().get(java.util.Calendar.YEAR)): String =
        "UK postcodes: Contains Ordnance Survey data © Crown copyright and database right $year. " +
            "Contains Royal Mail data © Royal Mail copyright and database right $year. " +
            "Contains National Statistics data © Crown copyright and database right $year."

    /** The note under a postcode result: it's the middle of the postcode, not a house. */
    fun unitSub(): String = L.t("Postcode") + L.t(" · offline") + " · " + L.t("middle of the postcode (about 15 homes)")
    fun districtSub(): String = L.t("Postcode district") + L.t(" · offline")

    /** A postcode written the usual way, "SO17 1BJ", whatever was typed. */
    fun display(q: Query): String = if (q.kind == Kind.FULL) q.outward + " " + q.inward else (q.outward + " " + q.inward).trim()

    /**
     * Searches [file] for the postcode typed in [q]: the postcode itself; for a district, the district (at its middle) and the
     * other districts it could be the start of; for a postcode begun, the postcodes it could be, nearest first. Blocking: call it
     * off the main thread. [alive] turns false when a newer search replaces this one.
     */
    fun search(file: File, q: String, near: LL?, limit: Int = 6, alive: () -> Boolean = { true }): List<Place> {
        val pq = parse(q)
        if (pq == null && !looksLikeAny(q)) return emptyList()
        if (!file.exists()) return emptyList()
        return try {
            RandomAccessFile(file, "r").use { raf ->
                val uk = if (pq == null) emptyList() else when (pq.kind) {
                    Kind.FULL -> {
                        val hit = exact(raf, pq.key)
                        if (hit != null) listOf(Place(hit.display, subFor(hit.display), hit.pos))
                        // a postcode too new for the pack (or mistyped at the end): its district, so there's still somewhere to go
                        else districts(raf, pq.outward, near, 1, alive).filter { it.name == pq.outward }
                    }
                    Kind.DISTRICT -> districts(raf, pq.outward, near, limit, alive)
                    Kind.PARTIAL -> units(raf, pq, near, limit, alive)
                }
                // other countries' postcodes ("75001", "1012 AB", "90210", "00-950"), or a UK-shaped one this pack hasn't got
                uk.ifEmpty { if (looksLikeAny(q)) anyCountry(raf, q, near, limit, alive) else emptyList() }
            }
        } catch (e: Exception) { emptyList() }
    }

    // ---- any country's postcodes ----

    private val ANY = Regex("^[A-Za-z0-9]+(?:[ -][A-Za-z0-9]+)?$")
    private val ZIP4 = Regex("^(\\d{5})-\\d{4}$")

    /** The key a typed postcode is looked up by: lower case, no spaces (as the pack builder writes it; hyphens are kept). */
    fun anyKey(q: String): String = q.trim().lowercase(java.util.Locale.ROOT).replace(" ", "")

    /**
     * Whether [q] could be a postcode anywhere: one or two blocks of letters and figures ("75001", "1012 AB", "K1A 0B1",
     * "00-950", "90210-1234"), with at least two figures, 4 to 10 characters long. Short ones ("12", "A1") are left to the other
     * searches. A query like this that isn't a postcode just finds nothing: a lookup is one binary search in the file.
     */
    fun looksLikeAny(q: String): Boolean {
        val t = q.trim()
        return ANY.matches(t) && t.count { it.isDigit() } >= 2 && anyKey(t).length in 4..10
    }

    /** The note under another country's postcode: postcodes there can be a whole town (France) or one house (Ireland). */
    fun anySub(): String = L.t("Postcode") + L.t(" · offline") + " · " + L.t("middle of the postcode area")

    /** "about 15 homes" only for UK postcodes, which are that size; any other country's gets the plainer note. */
    private fun subFor(display: String): String = if (FULL.matches(display.trim().uppercase(java.util.Locale.ROOT))) unitSub() else anySub()

    /**
     * Postcodes starting with what was typed: the exact one first, then the nearest. A US ZIP+4 ("90028-7567") counts as its
     * ZIP code ("90028"), at the middle of them when the list has no line for the ZIP code itself. An entry with two postcodes
     * ("45000;45100") is shown as the one typed.
     */
    private fun anyCountry(raf: RandomAccessFile, q: String, near: LL?, limit: Int, alive: () -> Boolean): List<Place> {
        val typed = anyKey(q)
        val tries = linkedSetOf(typed)
        ZIP4.matchEntire(typed)?.let { tries += it.groupValues[1] }       // "90210-1234": the ZIP code when the +4 isn't listed
        if (typed.contains('-')) tries += typed.replace("-", "")          // "00-950" typed for "00950", and the other way round
        for (key in tries) {
            val named = LinkedHashMap<String, LL>()                       // its own line
            val zips = LinkedHashMap<String, DoubleArray>()               // US ZIP+4 lines, by ZIP code
            scan(raf, key.toByteArray(Charsets.UTF_8), 20_000, alive) { b, s, e ->
                val l = parse(b, s, e) ?: return@scan
                val zip = ZIP4.matchEntire(l.key)?.groupValues?.get(1)
                // (grouped under the ZIP code, unless you're typing the +4 part yourself)
                if (zip != null && !key.contains('-')) {
                    val a = zips.getOrPut(zip) { DoubleArray(3) }
                    a[0] += l.pos.lat; a[1] += l.pos.lon; a[2] += 1.0
                } else {
                    val name = l.display.split(';').map { it.trim() }.firstOrNull { anyKey(it).startsWith(key) } ?: l.display
                    named.putIfAbsent(name, l.pos)
                }
            }
            for ((z, a) in zips) if (named.keys.none { anyKey(it) == z }) named[z] = LL(a[0] / a[2], a[1] / a[2])
            if (named.isEmpty()) continue
            val exact = named.entries.filter { anyKey(it.key) == key }
            val rest = named.entries.filter { anyKey(it.key) != key }
                .sortedWith(compareBy({ if (near != null) Geo.dist(near, it.value) else 0.0 }, { it.key }))
            return (exact + rest).take(limit).map { Place(it.key, subFor(it.key), it.value) }
        }
        return emptyList()
    }

    /** The point of postcode [pq] (a whole one), or null when the pack hasn't got it. */
    fun lookup(file: File, pq: Query): Place? = if (pq.kind != Kind.FULL || !file.exists()) null else try {
        RandomAccessFile(file, "r").use { raf -> exact(raf, pq.key)?.let { Place(it.display, unitSub(), it.pos) } }
    } catch (e: Exception) { null }

    /**
     * "12 SO17 1BJ": house [num] in postcode [pq], from the pack's addresses.tsv ("street key \t street \t number \t lat \t lon \t
     * postcode"), as "12 Wessex Lane" at its real point. Null when the list hasn't got it (most UK addresses in OpenStreetMap have
     * no postcode): the postcode's own point is used instead. The list is sorted by street, not postcode, so the whole file is read
     * (tens of MB for a big pack, comparing bytes only): it's only done for this one kind of search, and stops when [alive] is false.
     */
    fun findHouse(addresses: File, num: String, pq: Query, alive: () -> Boolean = { true }): Place? {
        if (pq.kind != Kind.FULL || !addresses.exists()) return null
        val nb = num.lowercase(java.util.Locale.ROOT).toByteArray(Charsets.UTF_8)
        val pb = pq.key.toByteArray(Charsets.UTF_8)
        var hit: Place? = null
        try {
            java.io.FileInputStream(addresses).use { ins ->
                val buf = ByteArray(1 shl 18)
                var have = 0
                while (hit == null && alive()) {
                    val r = ins.read(buf, have, buf.size - have)
                    val end = if (r < 0) have else have + r
                    var i = 0
                    while (i < end) {
                        var e = i
                        while (e < end && buf[e] != NL) e++
                        if (e >= end && r >= 0) break
                        if (houseMatches(buf, i, e, nb, pb)) {
                            val p = String(buf, i, e - i, Charsets.UTF_8).split('\t')
                            val la = p.getOrNull(3)?.toDoubleOrNull(); val lo = p.getOrNull(4)?.toDoubleOrNull()
                            if (la != null && lo != null) { hit = Place(p[2] + " " + p[1], display(pq) + L.t(" · offline"), LL(la, lo)); break }
                        }
                        i = e + 1
                    }
                    if (r < 0) break
                    val keep = end - i
                    if (keep > 0) System.arraycopy(buf, i, buf, 0, keep)
                    have = if (keep >= buf.size) 0 else keep
                }
            }
        } catch (e: Exception) { return null }
        return hit
    }

    /** Whether the address line at b[s..e) has house number [nb] (3rd column) and postcode [pb] (6th, spaces and case ignored). */
    private fun houseMatches(b: ByteArray, s: Int, e: Int, nb: ByteArray, pb: ByteArray): Boolean {
        // the number column: after the 2nd tab
        var c = s; var tabs = 0
        while (c < e && tabs < 2) { if (b[c] == TAB) tabs++; c++ }
        if (tabs < 2) return false
        var k = c
        while (k < e && b[k] != TAB) k++
        if (k - c != nb.size) return false
        for (i in nb.indices) if (lower(b[c + i]) != (nb[i].toInt() and 0xff)) return false
        // the postcode: the last column
        var ps = e
        while (ps > s && b[ps - 1] != TAB) ps--
        var j = 0
        for (i in ps until e) {
            if (b[i] == SPACE) continue
            if (j >= pb.size || lower(b[i]) != (pb[j].toInt() and 0xff)) return false
            j++
        }
        return j == pb.size
    }

    // ---- reading the file ----

    private class Line(val key: String, val display: String, val pos: LL)

    private fun exact(raf: RandomAccessFile, key: String): Line? {
        var out: Line? = null
        val t = key.toByteArray(Charsets.UTF_8)
        scan(raf, t, 50, alive = { out == null }) { b, s, e ->
            val l = parse(b, s, e)
            if (l != null && l.key == key) out = l
        }
        return out
    }

    /** The districts starting with [outward]: the one typed first, then the others nearest first (by name with no position). */
    private fun districts(raf: RandomAccessFile, outward: String, near: LL?, limit: Int, alive: () -> Boolean): List<Place> {
        val rows = LinkedHashMap<String, LL>()          // from the district lines (packs from Ordnance Survey)
        val sums = LinkedHashMap<String, DoubleArray>()  // worked out from the postcodes (older packs)
        val t = outward.lowercase().toByteArray(Charsets.UTF_8)
        // (the lines starting "b1" are B1, B10-B19 and all their postcodes: about 10 000; 200 000 lines is ~7 MB at the very most)
        scan(raf, t, 200_000, alive) { b, s, e ->
            val tab1 = indexOf(b, s, e, TAB); if (tab1 < 0) return@scan
            val tab2 = indexOf(b, tab1 + 1, e, TAB); if (tab2 < 0) return@scan
            val sp = indexOf(b, tab1 + 1, tab2, SPACE)
            if (sp < 0) {
                // a district line ("so17 \t SO17 ..."), or an odd entry that is only a district
                val d = String(b, tab1 + 1, tab2 - tab1 - 1, Charsets.UTF_8).uppercase(java.util.Locale.ROOT)
                if (DISTRICT.matches(d)) parse(b, s, e)?.let { rows[d] = it.pos }
            } else {
                // a postcode: counted towards its district's middle, unless the pack has that district's own line (it comes first)
                val d = String(b, tab1 + 1, sp - tab1 - 1, Charsets.UTF_8).uppercase(java.util.Locale.ROOT)
                if (d in rows || !DISTRICT.matches(d) || !d.startsWith(outward)) return@scan
                val l = parse(b, s, e) ?: return@scan
                val a = sums.getOrPut(d) { DoubleArray(3) }
                a[0] += l.pos.lat; a[1] += l.pos.lon; a[2] += 1.0
            }
        }
        val all = LinkedHashMap<String, LL>()
        for ((d, a) in sums) if (a[2] > 0) all[d] = LL(a[0] / a[2], a[1] / a[2])
        all.putAll(rows)
        val exact = all[outward]?.let { listOf(Place(outward, districtSub(), it)) }.orEmpty()
        val others = all.filterKeys { it != outward }.entries
            .sortedWith(compareBy({ if (near != null) Geo.dist(near, it.value) else 0.0 }, { it.key.length }, { it.key }))
            .map { Place(it.key, districtSub(), it.value) }
        return (exact + others).take(limit)
    }

    /** The postcodes starting with what was typed, nearest first (in postcode order with no position). */
    private fun units(raf: RandomAccessFile, pq: Query, near: LL?, limit: Int, alive: () -> Boolean): List<Place> {
        val found = ArrayList<Pair<Double, Line>>()
        var n = 0
        val t = pq.key.toByteArray(Charsets.UTF_8)
        // (a sector, "SO17 1", has a few hundred postcodes; read at most 20 000 lines)
        scan(raf, t, 20_000, alive) { b, s, e ->
            val l = parse(b, s, e) ?: return@scan
            val sp = l.display.indexOf(' ')
            if (sp < 0) return@scan                                                    // a district line
            if (pq.outward.isNotEmpty() && !l.display.substring(0, sp).equals(pq.outward, true)) return@scan  // "SO17 1" isn't "SO1 71.."
            val d = if (near != null) Geo.dist(near, l.pos) else (n++).toDouble()
            found += d to l
            // keep the list small: only the nearest few are wanted
            if (found.size > 4 * limit + 64) { found.sortBy { it.first }; while (found.size > limit) found.removeAt(found.size - 1) }
        }
        return found.sortedBy { it.first }.take(limit).map { Place(it.second.display, subFor(it.second.display), it.second.pos) }
    }

    private const val TAB: Byte = 9
    private const val SPACE: Byte = 32
    private const val NL: Byte = 10

    private fun indexOf(b: ByteArray, from: Int, to: Int, c: Byte): Int { var i = from; while (i < to) { if (b[i] == c) return i; i++ }; return -1 }

    private fun parse(b: ByteArray, s: Int, e: Int): Line? {
        val p = String(b, s, e - s, Charsets.UTF_8).split('\t')
        if (p.size < 4) return null
        val la = p[2].toDoubleOrNull() ?: return null
        val lo = p[3].toDoubleOrNull() ?: return null
        return Line(p[0], p[1], LL(la, lo))
    }

    private fun lower(x: Byte): Int { val c = x.toInt() and 0xff; return if (c in 65..90) c + 32 else c }

    /** The key of the line at b[s..e) against [t]: negative before it, 0 when the key starts with it, positive after. */
    private fun cmp(b: ByteArray, s: Int, e: Int, t: ByteArray): Int {
        var k = 0
        while (s + k < e && b[s + k] != TAB) k++
        for (i in 0 until minOf(k, t.size)) {
            val d = lower(b[s + i]) - (t[i].toInt() and 0xff)
            if (d != 0) return d
        }
        return if (k < t.size) -1 else 0
    }

    /** Where the first line whose key isn't before [t] starts (a binary search on the sorted file). */
    private fun lowerBound(raf: RandomAccessFile, t: ByteArray): Long {
        var lo = 0L
        var hi = raf.length()
        val buf = ByteArray(1024)
        while (lo < hi) {
            val mid = (lo + hi) ushr 1
            // back to the start of the line that mid is in
            val from = maxOf(0L, mid - 512)
            raf.seek(from)
            val got = raf.read(buf, 0, (mid - from).toInt())
            var ls = from
            for (k in 0 until maxOf(got, 0)) if (buf[k] == NL) ls = from + k + 1
            raf.seek(ls)
            val n = raf.read(buf, 0, buf.size)
            if (n <= 0) { hi = ls; continue }
            var e = 0
            while (e < n && buf[e] != NL) e++
            if (cmp(buf, 0, e, t) < 0) lo = ls + e + 1 else hi = ls
        }
        return lo
    }

    /** Hands each line whose key starts with [t] to [onLine] (as bytes: buf, start, end), at most [maxLines], while [alive]. */
    private fun scan(raf: RandomAccessFile, t: ByteArray, maxLines: Int, alive: () -> Boolean, onLine: (ByteArray, Int, Int) -> Unit) {
        raf.seek(lowerBound(raf, t))
        val buf = ByteArray(1 shl 16)
        var have = 0
        var lines = 0
        while (true) {
            if (!alive()) return
            val r = raf.read(buf, have, buf.size - have)
            val end = if (r < 0) have else have + r
            var i = 0
            while (i < end) {
                var e = i
                while (e < end && buf[e] != NL) e++
                if (e >= end && r >= 0) break // the last line isn't whole yet: finish it after the next read
                if (cmp(buf, i, e, t) != 0) return
                onLine(buf, i, e)
                if (++lines >= maxLines || !alive()) return
                i = e + 1
            }
            if (r < 0) return
            val keep = end - i
            if (keep > 0) System.arraycopy(buf, i, buf, 0, keep)
            have = if (keep >= buf.size) 0 else keep
        }
    }
}
