package com.headunit.launcher

import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.util.zip.GZIPInputStream

/**
 * Which areas of the world have small files on the app's storage ([SearchPieces], [RoadPieces]): each area with the squares of one degree
 * it has something in. One short list for the whole world, made by .github/scripts/areas.py when files are built, read about once a day.
 */
class PieceAreas(val areas: List<Area>, val groups: Map<String, String> = emptyMap()) {
    /** One area: its folder on the storage, its country ("" for one with several), and its squares, in order. */
    class Area(val id: String, val cc: String, private val cells: IntArray) {
        val size get() = cells.size
        fun has(cell: Int) = java.util.Arrays.binarySearch(cells, cell) >= 0
        fun has(p: LL) = has(cell(p.lat, p.lon))
        /** Whether it has anything within about [deg] degrees of [p] (north or south; a little less, east or west). */
        fun nearly(p: LL, deg: Double) = has(p) || listOf(-deg, 0.0, deg).any { a -> listOf(-deg, 0.0, deg).any { b -> has(cell(p.lat + a, p.lon + b)) } }
    }

    companion object {
        fun cell(lat: Double, lon: Double): Int {
            val a = (kotlin.math.floor(lat).toInt() + 90).coerceIn(0, 179); val b = Math.floorMod(kotlin.math.floor(lon).toInt() + 180, 360)
            return a * 360 + b
        }

        private val ID = Regex("[a-z0-9-]{2,80}")

        fun parse(text: String): PieceAreas {
            val j = JSONObject(text)
            if (j.optInt("format") != 1) throw IOException("a newer list")
            fun cells(l: JSONArray): IntArray {
                // (written as runs: a first square, and how many follow it)
                var n = 0
                for (i in 0 until l.length()) { val c = l.getJSONArray(i).getInt(1); if (c !in 0..359) throw IOException("odd list"); n += c + 1 }
                val out = IntArray(n); var k = 0
                for (i in 0 until l.length()) { val r = l.getJSONArray(i); for (x in 0..r.getInt(1)) out[k++] = r.getInt(0) + x }
                out.sort(); return out
            }
            val l = j.getJSONArray("areas"); val g = j.optJSONObject("groups") ?: JSONObject()
            fun safe(id: String) = if (ID.matches(id)) id else throw IOException("odd name")
            return PieceAreas((0 until l.length()).map { i -> l.getJSONObject(i).let { Area(safe(it.getString("id")), it.optString("cc"), cells(it.getJSONArray("cells"))) } },
                g.keys().asSequence().associateWith { k -> g.getString(k).also { if (!Regex("[0-9]{4}-[0-9]{2}-[0-9]{2}").matches(it)) throw IOException("odd date") } })
        }

        /** Great Britain alone: what's on the storage until the first list is. */
        fun britain() = PieceAreas(listOf(Area("pack-great-britain", "GB", (49..60).flatMap { a -> (-9..1).map { cell(a + 0.5, it + 0.5) } }.sorted().toIntArray())))

        /**
         * The list kept in [f], fetched anew by [get] when it's older than [age]. With no list on the storage it's [britain]. Throws only
         * when there is none at all and it can't be fetched.
         */
        fun load(f: File, age: Long, net: Boolean, gone: (Exception) -> Boolean, get: () -> ByteArray): PieceAreas? {
            val old = try { if (f.exists()) parse(f.readText()) else null } catch (e: Exception) { f.delete(); null }
            if (!net || old != null && System.currentTimeMillis() - f.lastModified() in 0..age) return old
            try {
                val text = GZIPInputStream(get().inputStream()).use { String(it.readBytes(), Charsets.UTF_8) }
                val new = parse(text)
                val tmp = File(f.path + ".part"); tmp.writeText(text); if (!tmp.renameTo(f)) tmp.delete()
                return new
            } catch (e: Exception) { return old ?: if (gone(e)) britain() else throw e }
        }
    }
}
