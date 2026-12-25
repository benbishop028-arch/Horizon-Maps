package com.headunit.launcher

/** The walk card's "Then ↰ in 80 ft" line. {0} is the turn's arrow, {1} the distance. */
internal object I18nWalkThen {
    private const val EN = "Then {0} in {1}"

    private val t: Map<String, String> get() = mapOf(
        "nl" to "Dan {0} over {1}", "de" to "Dann {0} in {1}", "fr" to "Puis {0} dans {1}", "es" to "Luego {0} en {1}",
        "esar" to "Luego {0} en {1}", "esmx" to "Luego {0} en {1}", "it" to "Poi {0} tra {1}", "pt" to "Depois {0} em {1}",
        "ptbr" to "Depois {0} em {1}", "pl" to "Potem {0} za {1}", "th" to "จากนั้น {0} ในอีก {1}", "ja" to "その後 {0} まで {1}",
        "id" to "Lalu {0} dalam {1}", "bg" to "След това {0} след {1}", "sl" to "Nato {0} čez {1}", "ro" to "Apoi {0} în {1}",
        "eu" to "Gero {0} {1} barru", "zh" to "接著 {0}，{1} 後", "zhhk" to "跟住 {0}，{1} 後", "zhs" to "然后 {0}，{1} 后",
        "el" to "Μετά {0} σε {1}", "cs" to "Pak {0} za {1}", "fi" to "Sitten {0} {1} päästä", "sk" to "Potom {0} o {1}",
        "da" to "Så {0} om {1}", "hr" to "Zatim {0} za {1}", "bs" to "Zatim {0} za {1}", "sr" to "Затим {0} за {1}",
        "ms" to "Kemudian {0} dalam {1}", "hu" to "Majd {0} {1} múlva", "tr" to "Sonra {1} içinde {0}", "ar" to "ثم {0} بعد {1}",
        "he" to "אחר כך {0} בעוד {1}", "ur" to "پھر {0} {1} بعد", "sv" to "Sedan {0} om {1}", "kn" to "ನಂತರ {0}, {1} ನಂತರ",
        "mr" to "नंतर {0}, {1} नंतर", "nb" to "Så {0} om {1}", "ru" to "Затем {0} через {1}", "uk" to "Потім {0} через {1}",
        "vi" to "Sau đó {0} sau {1}", "ml" to "പിന്നെ {0}, {1} കഴിഞ്ഞ്", "ta" to "பிறகு {0}, {1} கழித்து", "te" to "తర్వాత {0}, {1} తర్వాత",
        "ko" to "그다음 {0}, {1} 후", "ca" to "Després {0} a {1}", "mk" to "Потоа {0} по {1}",
    )

    fun rows(code: String): List<Pair<String, String>> {
        val x = t[code] ?: return emptyList()
        return listOf(EN to x)
    }
}
