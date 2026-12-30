package com.headunit.launcher

/** The heading of the turn list on the phone while the car navigates (#858). */
internal object I18nCarTurnList {
    private val en = listOf("Navigating on Android Auto")

    private val t: Map<String, List<String>> = mapOf(
        "nl" to listOf("Navigeren via Android Auto"),
        "de" to listOf("Navigation über Android Auto"),
        "fr" to listOf("Navigation sur Android Auto"),
        "es" to listOf("Navegando en Android Auto"),
        "esar" to listOf("Navegando en Android Auto"),
        "esmx" to listOf("Navegando en Android Auto"),
        "it" to listOf("Navigazione su Android Auto"),
        "pt" to listOf("A navegar no Android Auto"),
        "ptbr" to listOf("Navegando no Android Auto"),
        "pl" to listOf("Nawigacja w Android Auto"),
        "th" to listOf("กำลังนำทางบน Android Auto"),
        "ja" to listOf("Android Auto で案内中"),
        "id" to listOf("Navigasi di Android Auto"),
        "bg" to listOf("Навигация в Android Auto"),
        "sl" to listOf("Navigacija v Android Auto"),
        "ro" to listOf("Navigare pe Android Auto"),
        "eu" to listOf("Android Auto-n nabigatzen"),
        "zh" to listOf("正在 Android Auto 上導航"),
        "zhhk" to listOf("正在 Android Auto 上導航"),
        "zhs" to listOf("正在 Android Auto 上导航"),
        "el" to listOf("Πλοήγηση στο Android Auto"),
        "cs" to listOf("Navigace v Android Auto"),
        "fi" to listOf("Navigointi Android Autossa"),
        "sk" to listOf("Navigácia v Android Auto"),
        "da" to listOf("Navigerer på Android Auto"),
        "hr" to listOf("Navigacija na Android Autu"),
        "bs" to listOf("Navigacija na Android Autu"),
        "sr" to listOf("Navigacija na Android Auto"),
        "ms" to listOf("Menavigasi di Android Auto"),
        "hu" to listOf("Navigálás Android Autón"),
        "tr" to listOf("Android Auto’da yol tarifi"),
        "ar" to listOf("الملاحة على Android Auto"),
        "he" to listOf("ניווט ב-Android Auto"),
        "ur" to listOf("Android Auto پر رہنمائی جاری"),
        "sv" to listOf("Navigerar i Android Auto"),
        "kn" to listOf("Android Auto ನಲ್ಲಿ ನ್ಯಾವಿಗೇಟ್ ಆಗುತ್ತಿದೆ"),
        "mr" to listOf("Android Auto वर मार्गदर्शन सुरू"),
        "nb" to listOf("Navigerer på Android Auto"),
        "ru" to listOf("Навигация в Android Auto"),
        "uk" to listOf("Навігація в Android Auto"),
        "vi" to listOf("Đang dẫn đường trên Android Auto"),
        "ml" to listOf("Android Auto-യിൽ നാവിഗേറ്റ് ചെയ്യുന്നു"),
        "ta" to listOf("Android Auto-இல் வழிசெலுத்துகிறது"),
        "te" to listOf("Android Auto‌లో నావిగేట్ చేస్తోంది"),
        "ko" to listOf("Android Auto에서 길 안내 중"),
        "ca" to listOf("Navegant a Android Auto"),
        "mk" to listOf("Навигација на Android Auto"),
        "sq" to listOf("Navigim në Android Auto"),
    )

    fun rows(code: String): List<Pair<String, String>> = t[code]?.let { en.zip(it) } ?: emptyList()
}
