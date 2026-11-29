package com.headunit.launcher

/**
 * Hand-written (not made by tr/genlang.py, so a regenerate won't lose it): the "Walk to {0}" button on the arrival card.
 */
internal object I18nWalkTo {
    private val keys = listOf("Walk to {0}")

    private val t: Map<String, List<String>> = mapOf(
        "nl" to listOf("Loop naar {0}"),
        "de" to listOf("Zu Fuß zu {0}"),
        "fr" to listOf("À pied vers {0}"),
        "es" to listOf("Ir a pie a {0}"),
        "esar" to listOf("Ir a pie a {0}"),
        "esmx" to listOf("Ir a pie a {0}"),
        "it" to listOf("A piedi a {0}"),
        "pt" to listOf("A pé até {0}"),
        "ptbr" to listOf("A pé até {0}"),
        "pl" to listOf("Idź pieszo do {0}"),
        "th" to listOf("เดินไป {0}"),
        "ja" to listOf("{0}まで徒歩"),
        "id" to listOf("Jalan kaki ke {0}"),
        "bg" to listOf("Пеша до {0}"),
        "sl" to listOf("Peš do {0}"),
        "ro" to listOf("Mergi pe jos la {0}"),
        "eu" to listOf("Oinez {0}ra"),
        "zh" to listOf("步行前往 {0}"),
        "zhhk" to listOf("步行前往 {0}"),
        "zhs" to listOf("步行前往 {0}"),
        "el" to listOf("Περπάτημα προς {0}"),
        "cs" to listOf("Pěšky k {0}"),
        "fi" to listOf("Kävele kohteeseen {0}"),
        "sk" to listOf("Pešo k {0}"),
        "da" to listOf("Gå til {0}"),
        "hr" to listOf("Pješice do {0}"),
        "bs" to listOf("Pješice do {0}"),
        "sr" to listOf("Pješke do {0}"),
        "ms" to listOf("Berjalan ke {0}"),
        "hu" to listOf("Séta ide: {0}"),
        "tr" to listOf("{0} konumuna yürü"),
        "ar" to listOf("المشي إلى {0}"),
        "he" to listOf("ללכת ברגל אל {0}"),
        "ur" to listOf("{0} تک پیدل چلیں"),
        "sv" to listOf("Gå till {0}"),
        "kn" to listOf("{0} ಗೆ ನಡೆದು ಹೋಗಿ"),
        "mr" to listOf("{0} पर्यंत चालत जा"),
        "nb" to listOf("Gå til {0}"),
        "ru" to listOf("Пешком до {0}"),
        "uk" to listOf("Пішки до {0}"),
        "vi" to listOf("Đi bộ đến {0}"),
        "ml" to listOf("{0} ലേക്ക് നടക്കുക"),
        "ta" to listOf("{0} க்கு நடந்து செல்லவும்"),
        "te" to listOf("{0} కి నడవండి"),
        "ko" to listOf("{0}까지 도보"),
        "ca" to listOf("A peu fins a {0}"),
        "mk" to listOf("Пешки до {0}"),
    )

    fun rows(code: String): List<Pair<String, String>> {
        val v = t[code] ?: return emptyList()
        return keys.zip(v)
    }
}
