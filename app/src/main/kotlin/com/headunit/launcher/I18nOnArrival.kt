package com.headunit.launcher

/**
 * The trip card's battery figure is the estimate for when you arrive, not the car's level now: it's labelled "on arrival" (it said
 * "battery", which read as a live reading from the car, reported by a tester with a Toyota C-HR+).
 */
internal object I18nOnArrival {
    private const val KEY = "on arrival"

    private val t: Map<String, String> get() = mapOf(
        "nl" to "bij aankomst", "de" to "bei Ankunft", "fr" to "à l'arrivée", "es" to "al llegar", "esar" to "al llegar",
        "esmx" to "al llegar", "it" to "all'arrivo", "pt" to "à chegada", "ptbr" to "na chegada", "pl" to "na miejscu",
        "th" to "เมื่อถึง", "ja" to "到着時", "id" to "saat tiba", "bg" to "при пристигане", "sl" to "ob prihodu",
        "ro" to "la sosire", "eu" to "iristean", "zh" to "抵達時", "zhhk" to "抵達時", "zhs" to "到达时",
        "el" to "κατά την άφιξη", "cs" to "při příjezdu", "fi" to "perillä", "sk" to "pri príchode", "da" to "ved ankomst",
        "hr" to "po dolasku", "ms" to "semasa tiba", "hu" to "érkezéskor", "tr" to "varışta", "sr" to "po dolasku",
        "mk" to "при пристигнување", "ar" to "عند الوصول", "he" to "בהגעה", "ur" to "پہنچنے پر", "sv" to "vid ankomst",
        "bs" to "po dolasku", "kn" to "ತಲುಪಿದಾಗ", "mr" to "पोहोचताना", "nb" to "ved ankomst", "ru" to "по прибытии",
        "uk" to "після прибуття", "vi" to "khi đến", "ml" to "എത്തുമ്പോൾ", "ta" to "சேரும்போது", "ko" to "도착 시",
        "ca" to "en arribar", "sq" to "në mbërritje", "te" to "చేరినప్పుడు",
    )

    fun rows(code: String): List<Pair<String, String>> = t[code]?.let { listOf(KEY to it) } ?: emptyList()
}
