package com.headunit.launcher

import android.content.Context
import java.util.Locale

/**
 * Which state, region or country you're in, for "Welcome to Texas" (Settings > Alerts): from the boundaries themselves, in the same kind of
 * files as the towns' (see [Towns]), made by .github/scripts/borders. Kept on the device once fetched, so it works with no signal after that.
 */
internal object Borders {
    /** [code]: "US-TX", or only "SI" where the regions are too small to be worth saying. [local]: its name there; [en]: in English. */
    class Area(val code: String, val local: String, val en: String) {
        val country: String get() = code.substringBefore('-')
        fun sameCountry(other: String) = other.substringBefore('-') == country
        /** "TX" for the sign; "" for a number or a long code, which mean nothing to a driver. */
        val letters: String get() = code.substringAfter('-', "").takeIf { it.length in 1..3 && it.all { c -> c in 'A'..'Z' } }.orEmpty()
        /** Its own name, or the English one when it's in letters that [lang] isn't written in. */
        fun name(lang: String): String = if (local.isEmpty() || en.isEmpty() || script(local) in (scripts[lang] ?: emptySet()) || script(local) == Character.UnicodeScript.LATIN) local.ifEmpty { en } else en
    }

    private val files = Towns.MapSquares("borders")

    /** Null when it can't be told just now, or at sea. Background threads only. */
    fun at(ctx: Context, p: LL): Area? = parse(files.at(ctx, p).orEmpty())

    fun parse(s: String): Area? { val p = s.split('|'); return if (p.size == 3 && p[0].isNotEmpty()) Area(p[0], p[1], p[2]) else null }

    /** The country's name in the app's language. */
    fun country(cc: String, locale: Locale): String = Locale("", cc).getDisplayCountry(locale).takeIf { it != cc }.orEmpty()

    /** "the United States", "the Northern Territory": English only. */
    fun the(name: String): String = if (THE.containsMatchIn(name)) "the $name" else name
    private val THE = Regex("^(United |Netherlands|Philippines|Bahamas|Dominican Republic|Central African|Isle of|Northern Territory|Australian Capital|Northwest Territories|District of|State of|Republic of)|Islands$|Emirates$")

    private fun script(s: String) = s.firstOrNull { it.isLetter() }?.let { Character.UnicodeScript.of(it.code) }
    private val scripts: Map<String, Set<Character.UnicodeScript>> = HashMap<String, Set<Character.UnicodeScript>>().apply {
        fun put(langs: String, vararg s: Character.UnicodeScript) { for (l in langs.split(' ')) this[l] = s.toSet() }
        put("ja", Character.UnicodeScript.HAN, Character.UnicodeScript.HIRAGANA, Character.UnicodeScript.KATAKANA)
        put("zh zhhk zhs", Character.UnicodeScript.HAN); put("ko", Character.UnicodeScript.HANGUL); put("bg sr ru uk mk", Character.UnicodeScript.CYRILLIC)
        put("ar ur", Character.UnicodeScript.ARABIC); put("he", Character.UnicodeScript.HEBREW); put("el", Character.UnicodeScript.GREEK); put("th", Character.UnicodeScript.THAI)
        put("kn", Character.UnicodeScript.KANNADA); put("mr", Character.UnicodeScript.DEVANAGARI); put("ml", Character.UnicodeScript.MALAYALAM)
        put("ta", Character.UnicodeScript.TAMIL); put("te", Character.UnicodeScript.TELUGU)
    }

    /** Which crossings are worth saying: the first area is only where you started, and one along a border isn't said over and over. */
    class Crossings {
        var now = ""; private set
        private var maybe = ""
        private val told = HashMap<String, Long>()
        fun reset() { now = ""; maybe = "" }

        /** The area just entered, to be said, or null. It counts from the second look in a row (150 m apart) that finds you there. */
        fun next(a: Area, ms: Long): Area? {
            if (now.isEmpty()) { now = a.code; return null }
            if (a.code == now) { maybe = ""; return null }
            if (a.code != maybe) { maybe = a.code; return null }
            maybe = ""
            val left = now; now = a.code
            // (the one you left counts as said too: back over the border within the hour is no news)
            told[left] = ms
            val before = told.put(a.code, ms)
            return a.takeIf { before == null || ms - before > AGAIN_MS }
        }
    }
    const val AGAIN_MS = 60 * 60_000L
}
