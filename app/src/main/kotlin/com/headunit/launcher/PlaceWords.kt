package com.headunit.launcher

import java.text.Normalizer
import java.util.Locale

/**
 * Kinds of place typed or said in ordinary words ("gym", "pharmacy near me", "Apotheke in der Nähe"): they open the numbered list and
 * its pins on the map, as the round buttons do ([NavEngine.loadNearby]), instead of a plain search. In the app's own language and in
 * English. The words, and the titles, are in [I18nPlaceWords].
 */
object PlaceWords {
    /** A kind: its [title] in English, what TomTom calls it ([tomtom]), how it's mapped on OpenStreetMap ([osm]) and how far to look, in metres. */
    class Kind(val id: String, val title: String, val tomtom: String, val osm: List<Pair<String, String>>, val radius: Int = 8000)

    /** The kinds with no round button of their own, in the order of the words in [I18nPlaceWords]. */
    val KINDS = listOf(
        Kind("gym", "Gyms", "fitness club center", listOf("leisure" to "fitness_centre")),
        Kind("pharmacy", "Pharmacies", "pharmacy", listOf("amenity" to "pharmacy")),
        Kind("hospital", "Hospitals", "hospital", listOf("amenity" to "hospital"), 25_000),
        Kind("doctor", "Doctors", "doctor", listOf("amenity" to "doctors|clinic")),
        Kind("dentist", "Dentists", "dentist", listOf("amenity" to "dentist")),
        Kind("atm", "Cash machines", "cash dispenser", listOf("amenity" to "atm"), 5000),
        Kind("bank", "Banks", "bank", listOf("amenity" to "bank")),
        Kind("hotel", "Hotels", "hotel motel", listOf("tourism" to "hotel|motel|guest_house"), 10_000),
        Kind("pub", "Pubs and bars", "pub", listOf("amenity" to "pub|bar"), 5000),
        Kind("bakery", "Bakeries", "bakery", listOf("shop" to "bakery"), 5000),
        Kind("post", "Post offices", "post office", listOf("amenity" to "post_office")),
        Kind("carwash", "Car washes", "car wash", listOf("amenity" to "car_wash"), 10_000),
        Kind("repair", "Car repairs", "repair facility", listOf("shop" to "car_repair|tyres"), 10_000),
        Kind("hair", "Hairdressers", "hairdresser", listOf("shop" to "hairdresser"), 5000),
        Kind("cinema", "Cinemas", "cinema", listOf("amenity" to "cinema"), 20_000),
        Kind("mall", "Shopping centres", "shopping center", listOf("shop" to "mall"), 20_000),
        Kind("park", "Parks", "park recreation area", listOf("leisure" to "park"), 5000),
        Kind("vet", "Vets", "veterinarian", listOf("amenity" to "veterinary"), 15_000),
        Kind("police", "Police stations", "police station", listOf("amenity" to "police"), 20_000),
        Kind("library", "Libraries", "library", listOf("amenity" to "library"), 10_000),
        Kind("camp", "Campsites", "camping ground", listOf("tourism" to "camp_site|caravan_site"), 30_000),
    )
    private val byId = KINDS.associateBy { it.id }
    fun of(kind: String?): Kind? = byId[kind]

    /** Places by a name of their own ("Walmart near me"): "word~walmart". */
    const val WORD = "word~"

    /** The list's title for one of these kinds, in the app's language; null for the kinds with a button of their own. */
    fun title(kind: String?): String? = when {
        kind == null -> null
        kind.startsWith(WORD) -> kind.removePrefix(WORD).replaceFirstChar { it.titlecase(L.locale) }
        else -> of(kind)?.let { L.t(it.title) }
    }

    /** What the kind is called in the search files' category column (build_search.py, label). */
    internal fun categories(k: Kind): List<String> = k.osm.flatMap { it.second.split('|') }.map { it.replace('_', ' ').replaceFirstChar { c -> c.uppercase() } }

    /** Small letters without accents, so "farmacia" and "Farmácia" are one word. */
    internal fun plain(s: String): String = Normalizer.normalize(s.lowercase(Locale.ROOT), Normalizer.Form.NFD)
        .replace(ACCENTS, "").replace('ı', 'i').replace(MARKS, " ").replace(SPACES, " ").trim()
    private val ACCENTS = Regex("[\\u0300-\\u036f]")
    private val MARKS = Regex("[-.,:~?!'’\"/]")
    private val SPACES = Regex("\\s+")
    private fun key(s: String) = s.replace(" ", "")

    private class Words(val near: List<String>, val kinds: Map<String, String>)
    private var words: Pair<String, Words>? = null

    // (the kinds with a round button: in other languages they're known from the voice commands, [L.voiceToEnglish])
    private val ENGLISH = mapOf(
        "fuel" to "fuel|petrol|gas|gas station|petrol station|fuel station|filling station|service station|diesel",
        "charging" to "charging|charger|ev charger|ev charging|charging station|charging point|car charger|electric car charger|electric car charging|electric vehicle charging|ev charging station",
        "parking" to "parking|car park|parking lot|parking garage", "toilets" to "toilet|public toilet|restroom|bathroom|wc|loo",
        "food" to "food|restaurant|takeaway|take away|fast food|places to eat|somewhere to eat", "coffee" to "coffee|cafe|coffee shop",
        "services" to "services|motorway services|rest area|rest stop",
    )
    private val SAID = mapOf("fuel" to "fuel", "charging" to "charging", "toilet" to "toilets", "coffee" to "coffee", "food" to "food", "services" to "services", "parking" to "parking")
    /** Words round what's looked for that say nothing about it. */
    private val FILLERS = listOf("find", "find me", "show me", "search for", "where is", "the", "a", "an")

    private fun load(lang: String): Words {
        words?.let { if (it.first == lang) return it.second }
        val near = ArrayList<String>(); val kinds = HashMap<String, String>()
        for (code in listOf(lang, "en").distinct()) {
            val row = I18nPlaceWords.words(code) ?: continue
            near += row[0].split('|').map { plain(it) }
            for (w in row[1].split('|')) kinds.putIfAbsent(key(plain(w)), "groceries")
            for ((i, k) in KINDS.withIndex()) for (w in row[i + 2].split('|')) kinds.putIfAbsent(key(plain(w)), k.id)
        }
        for ((k, l) in ENGLISH) for (w in l.split('|')) kinds.putIfAbsent(key(plain(w)), k)
        return Words(near.sortedByDescending { it.length }, kinds).also { words = lang to it }
    }

    /** Without "find", "the"... in front. */
    private fun lead(text: String): String {
        var s = text
        while (true) { val f = FILLERS.firstOrNull { s.startsWith("$it ") } ?: return s; s = s.removePrefix(f).trim() }
    }

    private fun cut(text: String, phrases: List<String>): String {
        var s = text
        while (true) {
            val n = phrases.firstOrNull { p ->
                // (languages written without spaces: the phrase can be right up against the word)
                val joined = p.any { it.code >= 0x0E00 }
                s.length > p.length && (s.startsWith("$p ") || s.endsWith(" $p") || joined && (s.startsWith(p) || s.endsWith(p)))
            } ?: return s
            s = (if (s.startsWith(n)) s.removePrefix(n) else s.removeSuffix(n)).trim()
        }
    }

    /** [q] without its "near me" (in small letters), or null when it hasn't one. */
    fun withoutNear(q: String, lang: String = L.lang): String? {
        val s = lead(plain(q))
        val t = cut(s, load(lang).near)
        return if (t.isNotEmpty() && t != s) lead(t) else null
    }

    /** The kind of place [q] is the word for ("gym", "nearest pharmacy"), or null when it's a name or an address. */
    fun kindOf(q: String, lang: String = L.lang): String? {
        // (one letter is a word in Japanese or Korean)
        if (q.isBlank() || q.length > 60 || q.length < 2 && q[0].code < 0x0E00) return null
        val w = load(lang)
        w.kinds[key(plain(q))]?.let { return it }
        val s = withoutNear(q, lang) ?: lead(plain(q))
        w.kinds[key(s)]?.let { return it }
        // (one of several: "gyms")
        if (s.length > 3 && s.endsWith("s")) w.kinds[key(s).dropLast(1)]?.let { return it }
        // (the round buttons' own words in the app's language, as the voice commands know them: with the accents they're written with)
        if (lang == "en") return null
        val said = plain(L.voiceToEnglish(q))
        return SAID[withoutNear(said, lang) ?: lead(said)]
    }
}
