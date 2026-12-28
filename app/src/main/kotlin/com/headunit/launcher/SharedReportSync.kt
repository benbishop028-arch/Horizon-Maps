package com.headunit.launcher

import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Shared road reports: the talking to the report server (server/worker.js), and the copy kept on the device. One for the whole
 * app, so the phone's screen and Android Auto share the same reports and never fetch twice.
 *
 * Everything here runs on a background thread (the callers use Dispatchers.IO) and never throws: with no signal, or the server
 * down, the last reports kept on the device go on being used until they run out, and the map and the guidance never wait for it.
 *
 * Privacy: the server is sent a random ID made on this device (Settings can make a new one), never the Plus purchase or any
 * account. A report sends its type, position and heading only. Fetching sends the map box being looked at.
 */
object SharedReportSync {
    /** The report server's address, from the build (empty: shared reports are switched off in this build). */
    val server: String get() = BuildConfig.REPORT_SERVER.trimEnd('/')
    val available: Boolean get() = server.isNotBlank()

    /** Every shared report known (from the server, or kept from the last run), newest answer wins. */
    @Volatile var all: List<SharedReport> = emptyList()
        private set
    /** Report types switched off by country, from the server ({"CH": ["police", ...]}). */
    @Volatile var rules: Map<String, Set<String>> = emptyMap()
        private set
    /** Goes up by one each time [all] changes, so the screens know to redraw their markers. */
    @Volatile var version = 0
        private set
    /** When the server last answered (ms), and when it last failed: for the problem report and for backing off. */
    @Volatile var okAt = 0L
        private set
    @Volatile var failAt = 0L
        private set
    @Volatile var lastProblem = ""
        private set

    /** When and where a fetch was last tried (by either screen), so the phone and Android Auto don't both fetch. */
    @Volatile var triedAt = 0L
    @Volatile var triedPos: LL? = null

    @Volatile private var session = ""
    @Volatile private var sessionUntil = 0L
    @Volatile private var file: File? = null
    private val loaded = AtomicBoolean(false)
    private val lock = Any()

    private fun nowSec() = System.currentTimeMillis() / 1000L

    /** Reads the reports kept from last time (once; call on a background thread). */
    fun load(filesDir: File, prefs: Prefs) {
        if (!loaded.compareAndSet(false, true)) return
        val f = File(filesDir, "shared-reports.txt"); file = f
        rules = SharedReportLogic.rulesFrom(prefs.s(PreferenceKeys.SHARED_RULES, ""))
        try { if (f.exists() && f.length() < 2_000_000) set(SharedReportLogic.decode(f.readText(), nowSec())) } catch (e: Exception) { }
    }

    private fun set(list: List<SharedReport>) { all = list; version++ }

    private fun save() {
        val f = file ?: return
        try { val tmp = File(f.path + ".tmp"); tmp.writeText(SharedReportLogic.encode(all)); tmp.renameTo(f) } catch (e: Exception) { }
    }

    /** Forgets every shared report (Settings > Clear reports, or shared reports switched off). */
    fun clear() { set(emptyList()); try { file?.delete() } catch (e: Exception) { } }

    // ------------------------------------------------------------------ the random ID

    fun installId(prefs: Prefs): String {
        val id = prefs.s(PreferenceKeys.SHARED_INSTALL, "")
        if (id.isNotBlank()) return id
        val n = java.util.UUID.randomUUID().toString()
        prefs.put(PreferenceKeys.SHARED_INSTALL, n)
        return n
    }

    /** A new random ID: the server can no longer tell this phone's next reports from a new phone's. */
    fun resetId(prefs: Prefs) {
        // (removing an older report would tie the new ID to it)
        prefs.put(PreferenceKeys.SHARED_SENT, "")
        prefs.put(PreferenceKeys.SHARED_INSTALL, java.util.UUID.randomUUID().toString())
        session = ""; sessionUntil = 0L
    }

    // ------------------------------------------------------------------ talking to the server

    private class Answer(val code: Int, val text: String)

    private fun call(method: String, path: String, body: JSONObject?, withSession: Boolean): Answer {
        Net.check()
        val c = URL(server + path).openConnection() as HttpURLConnection
        try {
            c.connectTimeout = 8_000; c.readTimeout = 12_000
            c.requestMethod = method
            c.setRequestProperty("Accept", "application/json")
            if (withSession) c.setRequestProperty("X-Report-Session", session)
            if (body != null) {
                c.doOutput = true
                c.setRequestProperty("Content-Type", "application/json")
                c.outputStream.use { it.write(body.toString().toByteArray()) }
            }
            val code = c.responseCode
            val text = (if (code in 200..299) c.inputStream else c.errorStream)?.bufferedReader()?.use { it.readText() }.orEmpty()
            return Answer(code, text)
        } finally { c.disconnect() }
    }

    /** A session for reports (lasts 6 hours; asked for again a little before). */
    private fun ensureSession(prefs: Prefs): Boolean {
        if (session.isNotBlank() && System.currentTimeMillis() < sessionUntil) return true
        val a = call("POST", "/session", JSONObject().put("install", installId(prefs)).put("want", "reports"), false)
        if (a.code !in 200..299) { lastProblem = "session: HTTP ${a.code}"; return false }
        val o = JSONObject(a.text)
        session = o.optString("reports")
        sessionUntil = System.currentTimeMillis() + (o.optLong("expiresIn", 21_600L) - 600L).coerceAtLeast(300L) * 1000L
        return session.isNotBlank()
    }

    /** One call with a session; a refused session is asked for once more (it may have run out on the server's clock). */
    private fun withSession(prefs: Prefs, method: String, path: String, body: JSONObject?): Answer? {
        if (!ensureSession(prefs)) return null
        var a = call(method, path, body, true)
        if (a.code == 401) { session = ""; if (!ensureSession(prefs)) return null; a = call(method, path, body, true) }
        return a
    }

    /** Live trip sharing's requests ([TripShare]), over the same connection: the answer's code and text, or null with no session. */
    internal fun trip(prefs: Prefs, method: String, path: String, body: JSONObject, session: Boolean): Pair<Int, String>? =
        (if (session) withSession(prefs, method, path, body) else call(method, path, body, false))?.let { it.code to it.text }

    /** After a failure, nothing is tried for a while (longer each time up to 10 minutes), so no signal costs no battery. */
    @Volatile private var fails = 0
    private fun backingOff(): Boolean = fails > 0 && System.currentTimeMillis() - failAt < minOf(600_000L, 30_000L shl minOf(fails, 5))
    private fun failed(why: String) { fails++; failAt = System.currentTimeMillis(); lastProblem = why }

    private val fetching = AtomicBoolean(false)

    /**
     * Fetches the reports in [boxes] (from [SharedReportLogic.boxesFor]) and folds them into [all]. Background thread only.
     * Returns false when nothing was fetched (no signal, server down, already fetching, backing off).
     */
    fun fetch(prefs: Prefs, boxes: List<DoubleArray>, near: LL?): Boolean {
        if (!available || boxes.isEmpty() || backingOff()) return false
        if (!fetching.compareAndSet(false, true)) return false
        try {
            val fresh = ArrayList<SharedReport>()
            val done = ArrayList<DoubleArray>()
            for (b in boxes) {
                val q = "/reports?bbox=" + b.joinToString(",") { String.format(java.util.Locale.US, "%.4f", it) }
                val a = try { withSession(prefs, "GET", q, null) } catch (e: Exception) { failed(e.javaClass.simpleName); null } ?: break
                if (a.code !in 200..299) { failed("reports: HTTP ${a.code}"); break }
                val o = JSONObject(a.text)
                val arr = o.optJSONArray("reports") ?: JSONArray()
                for (i in 0 until arr.length()) parse(arr.optJSONObject(i))?.let { fresh += it }
                o.optJSONObject("rules")?.let { readRules(prefs, it) }
                o.optJSONObject("partner")?.let { readPartner(prefs, it) }
                // (what the server actually looked in: the box moved to its grid)
                val bb = o.optJSONArray("bbox")
                done += if (bb != null && bb.length() == 4) DoubleArray(4) { bb.optDouble(it) } else b
            }
            if (done.isEmpty()) return false
            fails = 0; okAt = System.currentTimeMillis()
            synchronized(lock) { set(SharedReportLogic.merge(all, fresh, done, nowSec(), near)) }
            save()
            return true
        } catch (e: Exception) {
            failed(e.javaClass.simpleName); return false
        } finally { fetching.set(false) }
    }

    // ------------------------------------------------------------------ the swap with Pusula Maps (server/partners.js)

    private fun readPartner(prefs: Prefs, o: JSONObject) {
        val t = SharedReportLogic.partnerText(o.optBoolean("get"), o.optBoolean("send"))
        if (t != prefs.s(PreferenceKeys.SHARED_PARTNER_ON, "")) prefs.put(PreferenceKeys.SHARED_PARTNER_ON, t)
    }

    /** Whether the server shows Pusula Maps' reports, and whether it sends ours there; nothing is said about it in the app before. */
    fun partnerGets(prefs: Prefs) = available && "get" in prefs.s(PreferenceKeys.SHARED_PARTNER_ON, "").split(',')
    fun partnerSends(prefs: Prefs) = available && "send" in prefs.s(PreferenceKeys.SHARED_PARTNER_ON, "").split(',')

    /** For the first-time setup, before any report has been fetched. Sends nothing about you. Background thread only. */
    fun askPartner(prefs: Prefs) {
        if (!available) return
        try { val a = call("GET", "/partner", null, false); if (a.code == 200) readPartner(prefs, JSONObject(a.text)) } catch (e: Exception) { /* asked again with the reports */ }
    }

    private fun readRules(prefs: Prefs, o: JSONObject) {
        val m = HashMap<String, Set<String>>()
        for (k in o.keys()) { val a = o.optJSONArray(k) ?: continue; m[k.uppercase()] = (0 until a.length()).map { a.optString(it) }.toSet() }
        if (m != rules) { rules = m; prefs.put(PreferenceKeys.SHARED_RULES, SharedReportLogic.rulesText(m)) }
    }

    private fun parse(o: JSONObject?): SharedReport? {
        o ?: return null
        val id = o.optString("id"); val type = o.optString("type")
        if (id.isBlank() || type.isBlank() || !o.has("lat") || !o.has("lon")) return null
        val v = o.optJSONObject("votes")
        return SharedReport(
            id, type, o.optDouble("lat"), o.optDouble("lon"),
            if (o.isNull("heading")) -1 else o.optInt("heading", -1),
            o.optLong("created"), o.optLong("confirmed"), o.optLong("expires"),
            v?.optInt("still") ?: 0, v?.optInt("gone") ?: 0,
            o.optString("confidence") == "confirmed", o.optString("source", "user"),
        )
    }

    // ------------------------------------------------------------------ your own reports

    private val waiting = ArrayList<SharedReportLogic.Waiting>()
    /** Taken back while still on their way: removed from the server as soon as it answers. */
    private val takenBack = HashSet<String>()
    @Volatile private var sendTriedAt = 0L
    private val sending = AtomicBoolean(false)

    /** Whether a report that couldn't be sent is due another try. */
    fun retryDue(): Boolean = sendTriedAt > 0L && System.currentTimeMillis() - sendTriedAt > 30_000L && synchronized(waiting) { waiting.isNotEmpty() }

    /** Sends one of your reports; if that fails it's kept and tried again (see [retryDue]). Background thread only. */
    fun send(prefs: Prefs, w: SharedReportLogic.Waiting) {
        if (!available) return
        synchronized(waiting) { waiting += w }
        sendWaiting(prefs)
    }

    fun sendWaiting(prefs: Prefs) {
        if (!sending.compareAndSet(false, true)) return
        try {
            while (true) {
                val now = System.currentTimeMillis()
                val w = synchronized(waiting) { waiting.removeAll { now - it.t > SharedReportLogic.SEND_WITHIN }; waiting.firstOrNull() } ?: break
                sendTriedAt = now
                val code = sendOne(prefs, w)
                if (SharedReportLogic.sendAgain(code)) break
                synchronized(waiting) { waiting.remove(w) }
            }
        } finally { sending.set(false) }
    }

    /** One try. Returns the server's answer code, or 0 for no answer. */
    private fun sendOne(prefs: Prefs, w: SharedReportLogic.Waiting): Int = try {
        val body = JSONObject().put("type", SharedReportLogic.typeOf(w.kind)).put("lat", w.pos.lat).put("lon", w.pos.lon)
        if (w.heading >= 0) body.put("heading", Math.round(w.heading).toInt())
        if (w.accuracy > 0) body.put("accuracy", Math.round(w.accuracy).toInt())
        // (only when you said yes to that, and only while there is such a swap)
        if (prefs.s(PreferenceKeys.SHARED_PARTNER, "") == "yes" && partnerSends(prefs)) body.put("partners", true)
        val a = withSession(prefs, "POST", "/reports", body)
        if (a == null) 0
        else if (a.code !in 200..299) { lastProblem = "send: HTTP ${a.code}"; a.code }
        else {
            val o = JSONObject(a.text)
            val id = o.optJSONObject("report")?.optString("id").orEmpty()
            // (merged: another driver had already reported it, so yours confirmed theirs, and there's nothing of yours to take back)
            if (id.isNotBlank() && !o.optBoolean("merged")) {
                if (synchronized(waiting) { takenBack.remove(w.key) }) vote(prefs, id, false)
                else prefs.put(PreferenceKeys.SHARED_SENT, SharedReportLogic.noteSent(prefs.s(PreferenceKeys.SHARED_SENT, ""), w.key, id))
            }
            // (the map asks again soon, rather than in a minute or two)
            triedAt = 0L
            a.code
        }
    } catch (e: Exception) { lastProblem = "send: " + e.javaClass.simpleName; 0 }

    /** You removed one of your reports: it goes from other drivers' maps too. Background thread only. */
    fun takeBack(prefs: Prefs, kind: String, t: Long) {
        val key = "$kind,$t"
        val id = SharedReportLogic.sentId(prefs.s(PreferenceKeys.SHARED_SENT, ""), key)
        if (id.isNotBlank()) { vote(prefs, id, false); return }
        synchronized(waiting) {
            val on = waiting.any { it.key == key }
            if (on && sending.get()) takenBack += key else waiting.removeAll { it.key == key }
        }
    }

    /** "Still there" ([still] true) or "gone" on a report. Background thread only. True when the server took it. */
    fun vote(prefs: Prefs, id: String, still: Boolean): Boolean {
        if (!available) return false
        return try {
            val a = withSession(prefs, "POST", "/reports/$id/vote", JSONObject().put("vote", if (still) "still_there" else "no_longer_there")) ?: return false
            if (a.code == 404) { synchronized(lock) { set(SharedReportLogic.replace(all, id, null)) }; return true }
            if (a.code !in 200..299) { lastProblem = "vote: HTTP ${a.code}"; return false }
            val o = JSONObject(a.text)
            val now = if (o.optBoolean("removed")) null else parse(o.optJSONObject("report"))
            synchronized(lock) { set(SharedReportLogic.replace(all, id, now)) }
            save()
            true
        } catch (e: Exception) { lastProblem = "vote: " + e.javaClass.simpleName; false }
    }

    /** For the problem report: whether it's working, never any report or place. */
    fun status(): String {
        if (!available) return "shared reports: not in this build"
        val ago = { t: Long -> if (t == 0L) "never" else "${(System.currentTimeMillis() - t) / 1000}s ago" }
        return "shared reports: ${all.size} kept, ${synchronized(waiting) { waiting.size }} waiting to be sent, last answer ${ago(okAt)}, last failure ${ago(failAt)}" + (if (lastProblem.isNotBlank()) " ($lastProblem)" else "")
    }
}
