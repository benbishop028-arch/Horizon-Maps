package com.headunit.launcher

/** The offline map's "Up to date" note, shown where Update was when nothing newer has been published (desko1973, #610). */
internal object I18nUpToDate {
    private val en: List<String> = listOf(
        "Up to date",
    )

    private val t: Map<String, List<String>> get() = mapOf(
        "nl" to listOf("Bijgewerkt"),
        "de" to listOf("Aktuell"),
        "fr" to listOf("À jour"),
        "es" to listOf("Actualizado"),
        "esar" to listOf("Actualizado"),
        "esmx" to listOf("Actualizado"),
        "it" to listOf("Aggiornato"),
        "pt" to listOf("Atualizado"),
        "ptbr" to listOf("Atualizado"),
        "pl" to listOf("Aktualne"),
        "th" to listOf("เป็นปัจจุบัน"),
        "ja" to listOf("最新です"),
        "id" to listOf("Sudah terbaru"),
        "bg" to listOf("Актуално"),
        "sl" to listOf("Posodobljeno"),
        "ro" to listOf("La zi"),
        "eu" to listOf("Eguneratua"),
        "zh" to listOf("已是最新"),
        "zhhk" to listOf("已是最新"),
        "zhs" to listOf("已是最新"),
        "el" to listOf("Ενημερωμένο"),
        "cs" to listOf("Aktuální"),
        "fi" to listOf("Ajan tasalla"),
        "sk" to listOf("Aktuálne"),
        "da" to listOf("Opdateret"),
        "hr" to listOf("Ažurno"),
        "bs" to listOf("Ažurno"),
        "sr" to listOf("Ажурно"),
        "ms" to listOf("Terkini"),
        "hu" to listOf("Naprakész"),
        "tr" to listOf("Güncel"),
        "ar" to listOf("محدّث"),
        "he" to listOf("מעודכן"),
        "ur" to listOf("تازہ ترین"),
        "sv" to listOf("Uppdaterad"),
        "kn" to listOf("ನವೀಕೃತವಾಗಿದೆ"),
        "mr" to listOf("अद्ययावत"),
        "nb" to listOf("Oppdatert"),
        "ru" to listOf("Актуально"),
        "uk" to listOf("Актуально"),
        "vi" to listOf("Đã cập nhật"),
        "ml" to listOf("അപ്‌ടു‌ഡേറ്റ്"),
        "ta" to listOf("புதுப்பிக்கப்பட்டது"),
        "te" to listOf("తాజాగా ఉంది"),
        "ko" to listOf("최신 상태"),
        "ca" to listOf("Al dia"),
        "mk" to listOf("Ажурно"),
    )

    fun rows(code: String): List<Pair<String, String>> {
        val x = t[code] ?: return emptyList()
        return en.zip(x)
    }
}
