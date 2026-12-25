package com.headunit.launcher

/** Search: a house number that isn't mapped, placed from the numbers either side. */
internal object I18nApproximate {
    private val t: Map<String, String> get() = mapOf(
        "nl" to "Bij benadering", "de" to "Ungefähr", "fr" to "Approximatif", "es" to "Aproximado", "esar" to "Aproximado", "esmx" to "Aproximado",
        "it" to "Approssimativo", "pt" to "Aproximado", "ptbr" to "Aproximado", "pl" to "W przybliżeniu", "th" to "โดยประมาณ", "ja" to "おおよその位置",
        "id" to "Perkiraan", "bg" to "Приблизително", "sl" to "Približno", "ro" to "Aproximativ", "eu" to "Gutxi gorabehera", "zh" to "大約位置",
        "zhhk" to "大約位置", "zhs" to "大致位置", "el" to "Κατά προσέγγιση", "cs" to "Přibližně", "fi" to "Likimääräinen", "sk" to "Približne",
        "da" to "Omtrentlig", "hr" to "Približno", "bs" to "Približno", "sr" to "Приближно", "mk" to "Приближно", "sq" to "Përafërsisht",
        "ms" to "Anggaran", "hu" to "Hozzávetőleges", "tr" to "Yaklaşık", "ar" to "موقع تقريبي", "he" to "מיקום משוער", "ur" to "تخمینی",
        "sv" to "Ungefärlig", "nb" to "Omtrentlig", "kn" to "ಅಂದಾಜು", "mr" to "अंदाजे", "ru" to "Приблизительно", "uk" to "Приблизно",
        "vi" to "Gần đúng", "ml" to "ഏകദേശം", "ta" to "தோராயமாக", "te" to "సుమారుగా", "ko" to "대략적인 위치", "ca" to "Aproximat",
    )

    fun rows(code: String): List<Pair<String, String>> = listOfNotNull(t[code]?.let { "Approximate" to it })
}
