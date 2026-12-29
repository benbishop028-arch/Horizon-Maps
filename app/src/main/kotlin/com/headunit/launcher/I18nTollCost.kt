package com.headunit.launcher

/**
 * Hand-written (not made by tr/genlang.py, so a regenerate won't lose them): what a route's tolls cost, on its card.
 * Order: about that much, more than that (only part of it is known).
 */
internal object I18nTollCost {
    private val keys = listOf("Toll ≈ {0}", "Toll over {0}")

    private val t: Map<String, List<String>> get() = mapOf(
        "nl" to listOf("Tol ≈ {0}", "Tol meer dan {0}"),
        "de" to listOf("Maut ≈ {0}", "Maut über {0}"),
        "fr" to listOf("Péage ≈ {0}", "Péage : plus de {0}"),
        "es" to listOf("Peaje ≈ {0}", "Peaje: más de {0}"),
        "esar" to listOf("Peaje ≈ {0}", "Peaje: más de {0}"),
        "esmx" to listOf("Casetas ≈ {0}", "Casetas: más de {0}"),
        "it" to listOf("Pedaggio ≈ {0}", "Pedaggio oltre {0}"),
        "pt" to listOf("Portagem ≈ {0}", "Portagem: mais de {0}"),
        "ptbr" to listOf("Pedágio ≈ {0}", "Pedágio: mais de {0}"),
        "pl" to listOf("Opłata ≈ {0}", "Opłata ponad {0}"),
        "th" to listOf("ค่าผ่านทาง ≈ {0}", "ค่าผ่านทางเกิน {0}"),
        "ja" to listOf("通行料 ≈ {0}", "通行料 {0}以上"),
        "id" to listOf("Tol ≈ {0}", "Tol lebih dari {0}"),
        "bg" to listOf("Пътна такса ≈ {0}", "Пътна такса над {0}"),
        "sl" to listOf("Cestnina ≈ {0}", "Cestnina nad {0}"),
        "ro" to listOf("Taxă de drum ≈ {0}", "Taxă de drum peste {0}"),
        "eu" to listOf("Bidesaria ≈ {0}", "Bidesaria: {0} baino gehiago"),
        "zh" to listOf("過路費 ≈ {0}", "過路費超過 {0}"),
        "zhhk" to listOf("道路收費 ≈ {0}", "道路收費超過 {0}"),
        "zhs" to listOf("过路费 ≈ {0}", "过路费超过 {0}"),
        "el" to listOf("Διόδια ≈ {0}", "Διόδια πάνω από {0}"),
        "cs" to listOf("Mýtné ≈ {0}", "Mýtné přes {0}"),
        "fi" to listOf("Tiemaksu ≈ {0}", "Tiemaksu yli {0}"),
        "sk" to listOf("Mýto ≈ {0}", "Mýto viac ako {0}"),
        "da" to listOf("Vejafgift ≈ {0}", "Vejafgift over {0}"),
        "hr" to listOf("Cestarina ≈ {0}", "Cestarina preko {0}"),
        "bs" to listOf("Putarina ≈ {0}", "Putarina preko {0}"),
        "sr" to listOf("Putarina ≈ {0}", "Putarina preko {0}"),
        "ms" to listOf("Tol ≈ {0}", "Tol lebih {0}"),
        "hu" to listOf("Útdíj ≈ {0}", "Útdíj: több mint {0}"),
        "tr" to listOf("Geçiş ücreti ≈ {0}", "Geçiş ücreti: {0} üzeri"),
        "ar" to listOf("رسوم الطريق ≈ {0}", "رسوم الطريق أكثر من {0}"),
        "he" to listOf("אגרה ≈ {0}", "אגרה מעל {0}"),
        "ur" to listOf("ٹول ≈ {0}", "ٹول {0} سے زیادہ"),
        "sv" to listOf("Vägavgift ≈ {0}", "Vägavgift över {0}"),
        "nb" to listOf("Bompenger ≈ {0}", "Bompenger over {0}"),
        "kn" to listOf("ಟೋಲ್ ≈ {0}", "ಟೋಲ್ {0} ಕ್ಕಿಂತ ಹೆಚ್ಚು"),
        "mr" to listOf("टोल ≈ {0}", "टोल {0} पेक्षा जास्त"),
        "ru" to listOf("Платный проезд ≈ {0}", "Платный проезд: более {0}"),
        "uk" to listOf("Плата за проїзд ≈ {0}", "Плата за проїзд: понад {0}"),
        "vi" to listOf("Phí đường ≈ {0}", "Phí đường trên {0}"),
        "ml" to listOf("ടോൾ ≈ {0}", "ടോൾ {0}-ൽ കൂടുതൽ"),
        "ta" to listOf("சுங்கம் ≈ {0}", "சுங்கம் {0}-க்கு மேல்"),
        "te" to listOf("టోల్ ≈ {0}", "టోల్ {0} కంటే ఎక్కువ"),
        "ko" to listOf("통행료 ≈ {0}", "통행료 {0} 이상"),
        "ca" to listOf("Peatge ≈ {0}", "Peatge: més de {0}"),
        "mk" to listOf("Патарина ≈ {0}", "Патарина над {0}"),
        "sq" to listOf("Pagesa rrugore ≈ {0}", "Pagesa rrugore mbi {0}"),
    )

    fun rows(code: String): List<Pair<String, String>> = t[code]?.let { keys.zip(it) } ?: emptyList()
}
