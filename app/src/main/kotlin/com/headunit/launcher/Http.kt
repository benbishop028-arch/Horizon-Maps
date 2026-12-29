package com.headunit.launcher

import java.io.IOException

/**
 * One place for the app's simple online requests (GitHub #571): offline mode, the app's name on every request, a limit on how big
 * a reply can be, the connection always closed (even when reading the reply fails), and the real reason a request failed noted
 * for the problem report. Large downloads with progress (map packs, the app update) stay as they are.
 */
object Http {
    private val UA get() = "HorizonNav/${BuildConfig.VERSION_NAME} (Android navigation app)"

    class Reply(val code: Int, val body: String) { val ok: Boolean get() = code in 200..299 }

    /**
     * Sends the request and returns the status and the reply's text, whatever the status. Throws an IOException when there is no
     * connection or the reply is bigger than [maxBytes]. [what] names the service for the problem report (never put the address
     * there: it can hold a key).
     */
    fun request(
        url: String,
        method: String = "GET",
        body: String? = null,
        contentType: String? = null,
        headers: Map<String, String> = emptyMap(),
        connectMs: Int = 10_000,
        readMs: Int = 20_000,
        maxBytes: Int = 8 * 1024 * 1024,
        what: String = "",
    ): Reply {
        Net.check()
        val c = java.net.URL(url).openConnection() as java.net.HttpURLConnection
        try {
            c.connectTimeout = connectMs
            c.readTimeout = readMs
            c.requestMethod = method
            c.setRequestProperty("User-Agent", UA)
            for ((k, v) in headers) c.setRequestProperty(k, v)
            if (body != null) {
                c.doOutput = true
                if (contentType != null) c.setRequestProperty("Content-Type", contentType)
                c.outputStream.use { it.write(body.toByteArray()) }
            }
            val code = c.responseCode
            val stream = if (code in 200..299) c.inputStream else c.errorStream
            return Reply(code, stream?.use { readCapped(it, maxBytes) }.orEmpty())
        } catch (e: IOException) {
            NetHealth.note(e, what)
            throw e
        } finally {
            try { c.disconnect() } catch (e: Exception) { }
        }
    }

    /** Like [request], but returns only the text, and throws [errors] (by default "HTTP <code>") for anything but a 2xx answer. */
    fun text(
        url: String,
        method: String = "GET",
        body: String? = null,
        contentType: String? = null,
        headers: Map<String, String> = emptyMap(),
        connectMs: Int = 10_000,
        readMs: Int = 20_000,
        maxBytes: Int = 8 * 1024 * 1024,
        what: String = "",
        errors: (Int, String) -> IOException = { code, _ -> IOException("HTTP $code") },
    ): String {
        val r = request(url, method, body, contentType, headers, connectMs, readMs, maxBytes, what)
        if (!r.ok) throw errors(r.code, r.body)
        return r.body
    }

    /** The reply's raw bytes (pictures) for a 2xx answer; throws an IOException otherwise, or when it is bigger than [maxBytes]. */
    fun bytes(url: String, maxBytes: Int, what: String = ""): ByteArray {
        Net.check()
        val c = java.net.URL(url).openConnection() as java.net.HttpURLConnection
        try {
            c.connectTimeout = 10_000
            c.readTimeout = 20_000
            c.setRequestProperty("User-Agent", UA)
            if (c.responseCode !in 200..299) throw IOException("HTTP ${c.responseCode}")
            val out = java.io.ByteArrayOutputStream()
            val buf = ByteArray(8192)
            c.inputStream.use { while (true) { val n = it.read(buf); if (n < 0) break; out.write(buf, 0, n); if (out.size() > maxBytes) throw IOException("reply too large") } }
            return out.toByteArray()
        } catch (e: IOException) {
            NetHealth.note(e, what)
            throw e
        } finally {
            try { c.disconnect() } catch (e: Exception) { }
        }
    }

    private fun readCapped(input: java.io.InputStream, max: Int): String {
        val out = java.io.ByteArrayOutputStream()
        val buf = ByteArray(8192)
        while (true) {
            val n = input.read(buf)
            if (n < 0) break
            out.write(buf, 0, n)
            if (out.size() > max) throw IOException("reply too large")
        }
        return out.toString("UTF-8")
    }
}
