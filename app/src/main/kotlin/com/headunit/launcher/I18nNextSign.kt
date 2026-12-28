package com.headunit.launcher

/** How long a run of speed bumps goes on for, under the distance to the first ("70 yd, for 300 yd"). */
internal object I18nNextSign {
    fun rows(code: String): List<Pair<String, String>> = WORDS[code]?.let { listOf("for {0}" to it) }.orEmpty()

    private val WORDS = mapOf(
        "nl" to "{0} lang", "de" to "auf {0}", "fr" to "sur {0}", "es" to "durante {0}", "esar" to "durante {0}", "esmx" to "durante {0}",
        "it" to "per {0}", "pt" to "durante {0}", "ptbr" to "por {0}", "pl" to "przez {0}", "th" to "ตลอด {0}", "ja" to "{0}続く",
        "id" to "sepanjang {0}", "bg" to "за {0}", "sl" to "še {0}", "ro" to "pe {0}", "eu" to "{0} bitartean", "zh" to "持續 {0}",
        "zhhk" to "持續 {0}", "zhs" to "持续 {0}", "el" to "για {0}", "cs" to "v délce {0}", "fi" to "{0} matkalla", "sk" to "v dĺžke {0}",
        "da" to "de næste {0}", "hr" to "idućih {0}", "bs" to "narednih {0}", "sr" to "narednih {0}", "ms" to "sepanjang {0}", "hu" to "{0} hosszan",
        "tr" to "{0} boyunca", "ar" to "لمسافة {0}", "he" to "לאורך {0}", "ur" to "{0} تک", "sv" to "i {0}", "kn" to "{0} ವರೆಗೆ",
        "mr" to "{0} पर्यंत", "nb" to "i {0}", "ru" to "ещё {0}", "uk" to "ще {0}", "vi" to "trong {0}", "ml" to "{0} ദൂരം",
        "ta" to "{0} வரை", "te" to "{0} వరకు", "ko" to "{0} 동안", "ca" to "durant {0}", "mk" to "следните {0}", "sq" to "për {0}",
    )
}
