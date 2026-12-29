package com.headunit.launcher

/** The web address that opens a filled-in report on GitHub. */
object ReportLink {
    /**
     * GitHub refuses an address much over 8,000 characters, and a report in Hebrew or Cyrillic grows up to six times as long in one
     * (Dotancom #794): what counts is the length once written as an address, not the report's own.
     */
    const val MAX = 7000

    private fun enc(s: String) = java.net.URLEncoder.encode(s, "UTF-8").replace("+", "%20")

    /** [body] is cut at the end to fit; the note you typed comes first in it. */
    fun url(title: String, body: String): String {
        val start = "https://github.com/${BuildConfig.UPDATE_REPO}/issues/new?title=" + enc(title.take(120)) + "&body="
        val out = StringBuilder(start)
        var i = 0
        while (i < body.length) {
            // (one whole letter at a time, never half of one made of two parts)
            val n = Character.charCount(body.codePointAt(i))
            val e = enc(body.substring(i, i + n))
            if (out.length + e.length > MAX) break
            out.append(e); i += n
        }
        return out.toString()
    }
}
