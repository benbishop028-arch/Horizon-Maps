package com.headunit.launcher

import android.content.Context
import org.json.JSONObject
import java.io.File
import java.text.Normalizer

/**
 * Where the addresses in your contacts and calendar are: each is looked up once, then kept on the device, so it's there at once next
 * time and with no signal. Only the addresses are kept, not whose they are.
 */
internal object AddressSpots {
    private const val MAX = 300
    private val MARKS = Regex("\\p{M}+")
    private val GAPS = Regex("[^\\p{L}\\p{N}]+")
    private var kept: LinkedHashMap<String, Place>? = null
    /** Addresses that weren't found this time the app has been open: not asked for again with every letter typed. */
    private val missing = java.util.Collections.synchronizedSet(HashSet<String>())

    fun words(s: String): List<String> =
        Normalizer.normalize(s.lowercase().replace("ß", "ss"), Normalizer.Form.NFD).replace(MARKS, "").split(GAPS).filter { it.isNotEmpty() }

    private fun key(address: String) = words(address).joinToString(" ")
    private fun file(ctx: Context) = File(ctx.filesDir, "address-spots.json")

    private fun all(ctx: Context): LinkedHashMap<String, Place> = kept ?: LinkedHashMap<String, Place>().also { m ->
        try {
            val f = file(ctx)
            if (f.isFile) {
                val o = JSONObject(f.readText())
                for (k in o.keys()) { val p = o.getJSONObject(k); m[k] = Place(p.optString("n"), p.optString("s"), LL(p.getDouble("la"), p.getDouble("lo"))) }
            }
        } catch (e: Exception) { m.clear() }
        kept = m
    }

    @Synchronized fun get(ctx: Context, address: String): Place? = all(ctx)[key(address)]
    fun known(address: String): Boolean = key(address) !in missing
    fun notFound(address: String) { if (missing.size > 500) missing.clear(); missing += key(address) }

    @Synchronized fun put(ctx: Context, address: String, p: Place) {
        val m = all(ctx)
        m[key(address)] = p
        while (m.size > MAX) m.remove(m.keys.first())
        try {
            val o = JSONObject()
            for ((k, v) in m) o.put(k, JSONObject().put("n", v.name).put("s", v.sub).put("la", v.pos.lat).put("lo", v.pos.lon))
            val t = File(ctx.filesDir, "address-spots.tmp"); t.writeText(o.toString())
            if (!t.renameTo(file(ctx))) t.delete()
        } catch (e: Exception) { }
    }

    /** Both switched off: nothing is kept. */
    @Synchronized fun clear(ctx: Context) { kept = null; missing.clear(); try { file(ctx).delete() } catch (e: Exception) { } }

    /**
     * What the search found really is [address]: a search service always answers with something, and a wrong place to drive to is worse
     * than none. Half the words of what it's called must be in the address, and when the address names a town, so must one of the place's own.
     */
    fun fits(address: String, p: Place): Boolean {
        val a = words(address); val set = a.toSet()
        if (a.isEmpty()) return false
        val joined = a.joinToString("")
        fun has(w: String) = w in set || w.length >= 2 && unspaced(w) && (joined.contains(w) || (0..w.length - 2).any { joined.contains(w.substring(it, it + 2)) })
        val name = words(p.name).filter { it.length > 1 || unspaced(it) }
        if (name.isEmpty() || name.count(::has) * 2 < name.size) return false
        // (its last part is usually the country, which says little)
        val parts = p.sub.split(',').filter { it.isNotBlank() }
        val where = words((if (parts.size > 1) parts.dropLast(1) else parts).joinToString(" ")).filter { it.length > 1 || unspaced(it) }
        return where.isEmpty() || address.count { it == ',' } < 1 || where.any { it !in name && has(it) } || where.all { it in name }
    }

    /** Written without gaps between words (Chinese, Japanese, Thai). */
    private fun unspaced(w: String) = w.any { it in '\u0E00'..'\u0E7F' || it in '\u3040'..'\u30FF' || it in '\u3400'..'\u9FFF' }
}
