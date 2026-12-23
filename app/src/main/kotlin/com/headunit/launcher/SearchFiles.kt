package com.headunit.launcher

import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.util.zip.GZIPInputStream

/**
 * Downloads an area's offline search files with the area (from the app's own storage, Cloudflare R2: BuildConfig.SEARCH_FILES),
 * as listed in that storage's manifest.json (made by the "Build search files" workflow). Each file comes packed (.gz) and is
 * unpacked as it arrives, so the phone never holds both. The manifest's entry for each file (its build date, sources, licences
 * and credit lines) is kept beside it as search-<kind>.json, for the credits screen and to skip files that haven't changed.
 *
 * Optional: with no address set, or the storage out of reach, nothing happens and the area's older search lists are used.
 */
object SearchFiles {
    val base: String get() = BuildConfig.SEARCH_FILES.trim().trimEnd('/')
    val enabled: Boolean get() = base.isNotEmpty()

    fun infoFile(d: File, kind: String) = File(d, "search-$kind.json")

    /** The manifest entries for one area (its pack name, like "pack-france"), or an empty list. */
    private fun entries(region: String): List<JSONObject> {
        val c = URL("$base/manifest.json").openConnection() as HttpURLConnection
        c.connectTimeout = 20000; c.readTimeout = 30000; c.instanceFollowRedirects = true
        try {
            if (c.responseCode !in 200..299) return emptyList()
            val m = JSONObject(c.inputStream.bufferedReader().use { it.readText() })
            if (m.optInt("format", 0) != 1) return emptyList()
            val files = m.optJSONArray("files") ?: return emptyList()
            // (the older Great Britain download, pack-gb, is the same area as today's pack-great-britain)
            val want = if (region == "pack-gb") "pack-great-britain" else region
            return (0 until files.length()).mapNotNull { files.optJSONObject(it) }.filter { it.optString("region") == want }
        } finally { c.disconnect() }
    }

    /** Keeps the credit lines of [region]'s search files in [d], as [download] does, for an area searched in pieces ([SearchPieces]). */
    fun saveCredits(d: File, region: String) {
        for (e in entries(region)) { val k = e.optString("kind"); if (k in OfflineSearchDb.KINDS) infoFile(d, k).writeText(e.toString()) }
    }

    /**
     * Fetches the area's search files into [d] (the area's folder). True when the storage lists files for this area and every one of
     * them is now on the device (then the area's older search lists aren't needed). Never throws: false leaves the older lists.
     */
    fun download(d: File, region: String, progress: (String) -> Unit): Boolean {
        if (!enabled) return false
        return try {
            val list = entries(region)
            var all = list.isNotEmpty()
            for (e in list) {
                val kind = e.optString("kind")
                if (kind !in OfflineSearchDb.KINDS) continue
                val path = e.optString("file")
                if (path.isBlank() || path.contains("..")) { all = false; continue }
                val dst = OfflineSearchDb.file(d, kind)
                val info = infoFile(d, kind)
                val have = try { JSONObject(info.readText()) } catch (x: Exception) { null }
                if (dst.length() > 4096 && have != null && have.optString("built") == e.optString("built") && have.optLong("size") == e.optLong("size")) {
                    progress(L.t("Already have {0}", dst.name)); continue
                }
                // (a rebuilt file keeps its name, and Cloudflare holds on to copies for a while: asked for by its date, so an old copy is
                // never taken for the new one)
                fetchUnpacked("$base/$path?v=${e.optString("built")}-${e.optLong("size")}", dst, e.optLong("size"), progress)
                info.writeText(e.toString())
            }
            if (all) progress(L.t("Search index ready"))
            all
        } catch (x: Exception) {
            // (the area still works: its older search lists are used)
            false
        }
    }

    /** The older search lists (and their parts), which an area with search files no longer uses: removed to free the space. */
    val OLD_LISTS = listOf("places.tsv", "addresses.tsv", "postcodes.tsv", "names.idx")

    fun removeOldLists(d: File) {
        for (name in OLD_LISTS) {
            File(d, name).delete()
            File(d, "$name.joining").delete()
            (d.listFiles { f -> f.name.startsWith("$name.part") } ?: emptyArray()).forEach { it.delete() }
        }
    }

    private fun fetchUnpacked(url: String, dst: File, size: Long, progress: (String) -> Unit) {
        val c = URL(url).openConnection() as HttpURLConnection
        c.connectTimeout = 20000; c.readTimeout = 60000; c.instanceFollowRedirects = true
        try {
            if (c.responseCode !in 200..299) throw java.io.IOException("HTTP " + c.responseCode)
            val total = if (c.contentLengthLong > 0) c.contentLengthLong else size
            val tmp = File(dst.path + ".part")
            val counted = object : java.io.FilterInputStream(c.inputStream) {
                var done = 0L; var lastMb = -1L
                private fun step(n: Int) {
                    if (n <= 0) return
                    done += n
                    val mb = done / 8_000_000
                    if (mb != lastMb) { lastMb = mb; progress(if (total > 0) L.t("Downloading {0}… {1} MB of {2} MB", dst.name, done / 1_048_576, total / 1_048_576) else L.t("Downloading {0}… {1} MB", dst.name, done / 1_048_576)) }
                }
                override fun read(): Int = super.read().also { if (it >= 0) step(1) }
                override fun read(b: ByteArray, off: Int, len: Int): Int = super.read(b, off, len).also { step(it) }
            }
            progress(L.t("Downloading {0}…", dst.name))
            GZIPInputStream(counted, 64 * 1024).use { i -> tmp.outputStream().use { o -> i.copyTo(o, 64 * 1024) } }
            // (the old file may be open for searching: closed first, then replaced)
            OfflineSearchDb.closeAll()
            dst.delete()
            if (!tmp.renameTo(dst)) throw java.io.IOException("rename")
        } finally { c.disconnect() }
    }
}
