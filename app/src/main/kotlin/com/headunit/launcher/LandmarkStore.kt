package com.headunit.launcher

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.ConcurrentHashMap
import java.util.zip.GZIPInputStream

/**
 * The downloadable landmark library: about 3,000 more landmarks (mostly in the US), hosted on the owner's own storage (the files made by
 * tools/landmarks/build_dataset.py, published by .github/workflows/landmarks.yml and copied to the storage by upload-landmarks.yml). Nothing is bundled in the app: the map asks for the
 * small list of landmarks around where it is looking (one file per ~10 km square), then downloads each model the first time the map is
 * near it. Everything is kept in the app's cache folder, so a place seen once works again without a connection.
 *
 * All the work happens on background threads; [onChanged] is called (from one of them) after new landmarks or models arrive.
 */
object LandmarkStore {
    /** Where the published files live: the app's own storage, and a second copy (GitHub Pages of the `landmark-data` branch) for when that is down. */
    private val places = Places(listOf("https://files.hrznmaps.com/landmarks/", "https://benbishop028-arch.github.io/Horizon-Maps/")) { fetchUrl(it) }

    /** The address answered, but without the file. */
    internal class NotThere(code: Int) : java.io.IOException("HTTP $code")

    /**
     * The same files at more than one address. One is used until it fails while another works; that one is then used until the app closes.
     * A file missing from the address in use is taken as missing (some landmarks have no distant copy), except the manifest, which every
     * address has: without it, that address isn't set up.
     */
    internal class Places(private val urls: List<String>, private val get: (String) -> ByteArray) {
        @Volatile var at = 0; private set
        fun fetch(path: String): ByteArray {
            val first = at; var err: Throwable? = null
            for (k in urls.indices) {
                val i = (first + k) % urls.size
                try { val b = get(urls[i] + path); if (k > 0) at = i; return b }
                catch (e: NotThere) { if (path != "manifest.json" && k == 0) throw e; err = err ?: e }
                catch (e: java.io.IOException) { err = err ?: e }
            }
            throw err ?: java.io.IOException("no address")
        }
    }
    private fun fetch(path: String): ByteArray = places.fetch(path)

    private const val ZOOM = 12
    private const val RETRY_MS = 60_000L
    private const val MAX_BYTES = 8 * 1024 * 1024

    @Volatile var onChanged: (() -> Unit)? = null
    /** For the status line and the problem report. */
    @Volatile var status = ""

    // (what is close by first: the lists, then the full models near the map, then the light copies of the distant ones; of the same kind,
    // the newest asked for first. In the order they were asked for, the landmark you were looking at waited behind a whole city's)
    internal const val LIST = 0; internal const val NEAR = 1; internal const val DISTANT = 2
    internal class Job(val rank: Int, val seq: Long, val batch: Long = seq, private val work: () -> Unit) : Runnable, Comparable<Job> {
        override fun run() = work()
        override fun compareTo(other: Job): Int = when {
            rank != other.rank -> rank.compareTo(other.rank)
            // (asked for together, they come in the order asked, nearest first: they used to come furthest first)
            batch != other.batch -> other.batch.compareTo(batch)
            else -> seq.compareTo(other.seq)
        }
    }
    private val seq = java.util.concurrent.atomic.AtomicLong()
    private val net = java.util.concurrent.ThreadPoolExecutor(5, 5, 0L, java.util.concurrent.TimeUnit.MILLISECONDS, java.util.concurrent.PriorityBlockingQueue<Runnable>()) { r ->
        Thread(r, "landmark-net").apply { isDaemon = true; priority = Thread.NORM_PRIORITY - 1 } }
    private fun later(rank: Int, batch: Long = 0L, work: () -> Unit) { val n = seq.incrementAndGet(); net.execute(Job(rank, n, if (batch == 0L) n else batch, work)) }
    /** For models asked for together (see [fetchModel]). */
    fun batch(): Long = seq.incrementAndGet()
    private val tileDone = ConcurrentHashMap.newKeySet<String>()
    private val tileBusy = ConcurrentHashMap.newKeySet<String>()
    private val failedAt = ConcurrentHashMap<String, Long>()
    private val modelBusy = ConcurrentHashMap.newKeySet<String>()
    @Volatile private var tiles: Set<String>? = null
    @Volatile private var manifestTried = 0L

    private fun root(ctx: Context) = File(ctx.applicationContext.cacheDir, "landmark-library").apply { mkdirs() }
    fun modelFile(ctx: Context, id: String) = File(root(ctx), "m/$id.lm.gz")
    private val kept = ConcurrentHashMap.newKeySet<String>()   // (ids known to be on disk, so the map needn't ask the file system again and again)
    fun isCached(ctx: Context, id: String): Boolean {
        if (id in kept) return true
        val ok = modelFile(ctx, id).length() > 0L
        if (ok) kept += id
        return ok
    }

    private fun fetchUrl(url: String): ByteArray {
        val c = URL(url).openConnection() as HttpURLConnection
        try {
            c.connectTimeout = 8000; c.readTimeout = 10000; c.instanceFollowRedirects = true
            c.setRequestProperty("User-Agent", "HorizonNav/1.0")
            val code = c.responseCode
            if (code == 404) throw NotThere(code)
            if (code != 200) throw java.io.IOException("HTTP $code")
            val out = ByteArrayOutputStream(maxOf(c.contentLength, 4096))
            // (read to the end and not closed: the next file comes over the same connection, about three times as fast as opening one each)
            c.inputStream.use { copyLimited(it, out) }
            return out.toByteArray()
        } catch (e: Throwable) { c.disconnect(); throw e }
    }

    private fun copyLimited(i: InputStream, o: ByteArrayOutputStream) {
        val b = ByteArray(16 * 1024); var total = 0
        while (true) {
            val n = i.read(b); if (n < 0) break
            total += n; if (total > MAX_BYTES) throw java.io.IOException("too big")
            o.write(b, 0, n)
        }
    }

    private fun write(f: File, data: ByteArray) {
        f.parentFile?.mkdirs()
        val t = File(f.path + ".part"); t.writeBytes(data)
        if (!t.renameTo(f)) { f.delete(); t.renameTo(f) }
    }

    /** True if a file is worth asking for again (not asked and failed within the last minute). */
    private fun mayTry(key: String): Boolean = (failedAt[key] ?: 0L) + RETRY_MS < System.currentTimeMillis()

    @Synchronized
    private fun loadManifest(ctx: Context): Set<String>? {
        tiles?.let { return it }
        val f = File(root(ctx), "manifest.json")
        var text: String? = null
        // (the copy on the device straight away, and a fresh one fetched for the next time the app opens: nothing near could be listed
        // until the server had answered)
        if (f.exists()) text = try { f.readText().also { JSONObject(it) } } catch (e: Throwable) { null }
        if (text != null) {
            if (manifestTried == 0L) { manifestTried = System.currentTimeMillis()
                later(DISTANT) { try { val b = fetch("manifest.json"); JSONObject(String(b, Charsets.UTF_8)); write(f, b) } catch (e: Throwable) { } } }
        } else if (System.currentTimeMillis() - manifestTried > RETRY_MS) {
            manifestTried = System.currentTimeMillis()
            try { val b = fetch("manifest.json"); text = String(b, Charsets.UTF_8); JSONObject(text); write(f, b) } catch (e: Throwable) { text = null }
        }
        if (text == null) return null
        return try {
            val j = JSONObject(text)
            val old = File(root(ctx), "version.txt")
            val v = j.optString("version")
            if (old.exists() && old.readText() != v) { File(root(ctx), "index").deleteRecursively(); File(root(ctx), "m").deleteRecursively(); tileDone.clear(); kept.clear() }
            old.writeText(v)
            val a = j.getJSONArray("tiles"); val s = HashSet<String>(a.length() * 2)
            for (i in 0 until a.length()) s += a.getString(i)
            tiles = s; s
        } catch (e: Throwable) { null }
    }

    private fun tileOf(lat: Double, lon: Double): Pair<Int, Int> {
        val n = 1 shl ZOOM
        val x = Math.floor((lon + 180.0) / 360.0 * n).toInt()
        val y = Math.floor((1.0 - Math.log(Math.tan(Math.toRadians(lat)) + 1.0 / Math.cos(Math.toRadians(lat))) / Math.PI) / 2.0 * n).toInt()
        return Pair(x.coerceIn(0, n - 1), y.coerceIn(0, n - 1))
    }

    /** Makes sure the landmark lists for the map's tile and its eight neighbours are loaded (downloading what is missing). Returns at once. */
    fun nearTiles(ctx: Context, lat: Double, lon: Double) {
        val app = ctx.applicationContext
        later(LIST) {
            try {
                val have = loadManifest(app) ?: run { status = "landmark library: not reachable"; return@later }
                val (cx, cy) = tileOf(lat, lon)
                val b = batch()
                // (the square you're in first, and all of them at once rather than one after another)
                for ((dx, dy) in AROUND) {
                    val key = "${cx + dx}/${cy + dy}"
                    if (key !in have || key in tileDone || !tileBusy.add(key)) continue
                    later(LIST, b) { try { loadTile(app, key) } finally { tileBusy.remove(key) } }
                }
            } catch (e: Throwable) { status = "landmark library: ${e.javaClass.simpleName}" }
        }
    }

    private val AROUND = (-1..1).flatMap { x -> (-1..1).map { y -> Pair(x, y) } }.sortedBy { (x, y) -> x * x + y * y }

    private fun loadTile(ctx: Context, key: String) {
        val f = File(root(ctx), "index/$ZOOM/$key.json")
        var text: String? = null
        if (f.exists()) text = try { f.readText() } catch (e: Throwable) { null }
        if (text == null) {
            if (!mayTry("t$key")) return
            try { val b = fetch("index/$ZOOM/$key.json"); text = String(b, Charsets.UTF_8); JSONArray(text); write(f, b) }
            catch (e: Throwable) { failedAt["t$key"] = System.currentTimeMillis(); return }
        }
        val a = try { JSONArray(text) } catch (e: Throwable) { f.delete(); return }
        val l = ArrayList<LandmarkIndex.Entry>(a.length())
        for (i in 0 until a.length()) {
            val o = a.optJSONObject(i) ?: continue
            val id = o.optString("id"); if (id.isEmpty() || !id.all { it.isLetterOrDigit() || it == '-' || it == '_' }) continue
            l += LandmarkIndex.Entry(id, o.optString("name"), o.optDouble("lat"), o.optDouble("lon"), o.optJSONArray("fp"), remote = true)
        }
        tileDone += key
        val added = LandmarkIndex.addRemote(l)
        status = "landmark library: ${LandmarkIndex.remoteCount()} nearby"
        if (added > 0) onChanged?.invoke()
    }

    /** Downloads one model if it isn't already kept; [done] is called (on a background thread) with whether the model is now on disk. */
    fun fetchModel(ctx: Context, id: String, batch: Long = 0L, done: (Boolean) -> Unit) {
        val app = ctx.applicationContext
        if (isCached(app, id)) { done(true); return }
        if (!mayTry("m$id") || !modelBusy.add(id)) { done(false); return }
        later(if (id.endsWith(".far")) DISTANT else NEAR, batch) {
            var ok = false
            try {
                val b = fetch("models/$id.lm.gz")
                if (b.size > 12) { write(modelFile(app, id), b); kept += id; ok = true }
            } catch (e: Throwable) { failedAt["m$id"] = System.currentTimeMillis() }
            modelBusy.remove(id)
            done(ok)
        }
    }

    /** The model's bytes (the .lm layout, see LandmarkLayer), or null if it isn't kept or is damaged (a damaged file is removed so it's fetched again). */
    fun readModel(ctx: Context, id: String): ByteArray? {
        val f = modelFile(ctx, id)
        if (!f.exists()) return null
        return try {
            val raw = f.readBytes()
            val bytes = if (raw.size > 2 && raw[0] == 0x1f.toByte() && raw[1] == 0x8b.toByte()) GZIPInputStream(raw.inputStream()).use { it.readBytes() } else raw
            val n = (bytes[0].toInt() and 255) or ((bytes[1].toInt() and 255) shl 8) or ((bytes[2].toInt() and 255) shl 16) or ((bytes[3].toInt() and 255) shl 24)
            if (n <= 0 || n % 3 != 0 || bytes.size != 12 + n * 12) { f.delete(); null } else bytes
        } catch (e: Throwable) { f.delete(); null }
    }
}
