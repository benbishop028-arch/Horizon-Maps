package com.headunit.launcher

/** Settings > Clean air zones on this unit: "3 zones: London, Birmingham, Bristol" (desko1973, #634). */
internal object I18nZoneList {
    private const val KEY = "{0} zones: {1}"

    private val t: Map<String, String> get() = mapOf(
        "nl" to "{0} zones: {1}", "de" to "{0} Zonen: {1}", "fr" to "{0} zones : {1}", "es" to "{0} zonas: {1}",
        "esar" to "{0} zonas: {1}", "esmx" to "{0} zonas: {1}", "it" to "{0} zone: {1}", "pt" to "{0} zonas: {1}",
        "ptbr" to "{0} zonas: {1}", "pl" to "Strefy ({0}): {1}", "th" to "{0} โซน: {1}", "ja" to "{0} 区域：{1}",
        "id" to "{0} zona: {1}", "bg" to "{0} зони: {1}", "sl" to "Območja ({0}): {1}", "ro" to "{0} zone: {1}",
        "eu" to "{0} gune: {1}", "zh" to "{0} 個區域：{1}", "zhhk" to "{0} 個區域：{1}", "zhs" to "{0} 个区域：{1}",
        "el" to "{0} ζώνες: {1}", "cs" to "Zóny ({0}): {1}", "fi" to "{0} vyöhykettä: {1}", "sk" to "Zóny ({0}): {1}",
        "da" to "{0} zoner: {1}", "hr" to "Zone ({0}): {1}", "ms" to "{0} zon: {1}", "hu" to "{0} zóna: {1}",
        "tr" to "{0} bölge: {1}", "sr" to "Zone ({0}): {1}", "mk" to "Зони ({0}): {1}", "ar" to "{0} مناطق: {1}",
        "he" to "{0} אזורים: {1}", "ur" to "{0} زونز: {1}", "sv" to "{0} zoner: {1}", "bs" to "Zone ({0}): {1}",
        "kn" to "{0} ವಲಯಗಳು: {1}", "mr" to "{0} क्षेत्रे: {1}", "nb" to "{0} soner: {1}", "ru" to "Зоны ({0}): {1}",
        "uk" to "Зони ({0}): {1}", "vi" to "{0} khu vực: {1}", "ml" to "{0} മേഖലകൾ: {1}", "ta" to "{0} மண்டலங்கள்: {1}",
        "ko" to "{0}개 구역: {1}", "ca" to "{0} zones: {1}", "sq" to "{0} zona: {1}", "te" to "{0} మండలాలు: {1}",
    )

    fun rows(code: String): List<Pair<String, String>> = t[code]?.let { listOf(KEY to it) } ?: emptyList()
}
