package com.headunit.launcher

/** Hand-written (not made by tr/genlang.py, so a regenerate won't lose them): the landscape home column's "Recent places" line. */
internal object I18nRecentPlaces {
    private val keys = listOf("Recent places")

    private val t: Map<String, List<String>> get() = mapOf(
        "nl" to listOf("Recente plaatsen"),
        "de" to listOf("Zuletzt besucht"),
        "fr" to listOf("Lieux récents"),
        "es" to listOf("Lugares recientes"),
        "esar" to listOf("Lugares recientes"),
        "esmx" to listOf("Lugares recientes"),
        "it" to listOf("Luoghi recenti"),
        "pt" to listOf("Locais recentes"),
        "ptbr" to listOf("Locais recentes"),
        "pl" to listOf("Ostatnie miejsca"),
        "th" to listOf("สถานที่ล่าสุด"),
        "ja" to listOf("最近の場所"),
        "id" to listOf("Tempat terbaru"),
        "bg" to listOf("Скорошни места"),
        "sl" to listOf("Nedavni kraji"),
        "ro" to listOf("Locuri recente"),
        "eu" to listOf("Azken lekuak"),
        "zh" to listOf("最近的地點"),
        "zhhk" to listOf("最近嘅地點"),
        "zhs" to listOf("最近的地点"),
        "el" to listOf("Πρόσφατα μέρη"),
        "cs" to listOf("Nedávná místa"),
        "fi" to listOf("Viimeaikaiset paikat"),
        "sk" to listOf("Nedávne miesta"),
        "da" to listOf("Seneste steder"),
        "hr" to listOf("Nedavna mjesta"),
        "bs" to listOf("Nedavna mjesta"),
        "sr" to listOf("Nedavna mesta"),
        "ms" to listOf("Tempat terkini"),
        "hu" to listOf("Legutóbbi helyek"),
        "tr" to listOf("Son yerler"),
        "ar" to listOf("الأماكن الأخيرة"),
        "he" to listOf("מקומות אחרונים"),
        "ur" to listOf("حالیہ مقامات"),
        "sv" to listOf("Senaste platser"),
        "kn" to listOf("ಇತ್ತೀಚಿನ ಸ್ಥಳಗಳು"),
        "mr" to listOf("अलीकडील ठिकाणे"),
        "nb" to listOf("Siste steder"),
        "ru" to listOf("Недавние места"),
        "uk" to listOf("Нещодавні місця"),
        "vi" to listOf("Địa điểm gần đây"),
        "ml" to listOf("സമീപകാല സ്ഥലങ്ങൾ"),
        "ta" to listOf("சமீபத்திய இடங்கள்"),
        "te" to listOf("ఇటీవలి ప్రదేశాలు"),
        "ko" to listOf("최근 장소"),
        "ca" to listOf("Llocs recents"),
        "mk" to listOf("Неодамнешни места"),
    )

    fun rows(code: String): List<Pair<String, String>> = t[code]?.let { v -> keys.zip(v) } ?: emptyList()
}
