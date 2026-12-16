package com.headunit.launcher

/** Hand-written (not made by tr/genlang.py, so a regenerate won't lose them): the label on the settings' card preview (ole1993). */
internal object I18nCardPreview {
    private const val KEY = "Example turn"

    private val t: Map<String, String> get() = mapOf(
        "nl" to "Voorbeeldafslag", "de" to "Beispielabbiegung", "fr" to "Exemple de virage", "es" to "Giro de ejemplo",
        "esar" to "Giro de ejemplo", "esmx" to "Vuelta de ejemplo", "it" to "Svolta di esempio", "pt" to "Viragem de exemplo",
        "ptbr" to "Conversão de exemplo", "pl" to "Przykładowy skręt", "th" to "ตัวอย่างการเลี้ยว", "ja" to "曲がり角の例",
        "id" to "Contoh belokan", "bg" to "Примерен завой", "sl" to "Primer zavoja", "ro" to "Viraj de exemplu",
        "eu" to "Bira adibidea", "zh" to "轉彎範例", "zhhk" to "轉彎例子", "zhs" to "转弯示例",
        "el" to "Παράδειγμα στροφής", "cs" to "Ukázková odbočka", "fi" to "Esimerkkikäännös", "sk" to "Ukážková odbočka",
        "da" to "Eksempel på sving", "hr" to "Primjer skretanja", "bs" to "Primjer skretanja", "sr" to "Primer skretanja",
        "ms" to "Contoh belokan", "hu" to "Példa kanyar", "tr" to "Örnek dönüş", "ar" to "منعطف كمثال",
        "he" to "פנייה לדוגמה", "ur" to "مثال کا موڑ", "sv" to "Exempelsväng", "kn" to "ಉದಾಹರಣೆ ತಿರುವು",
        "mr" to "उदाहरण वळण", "nb" to "Eksempelsving", "ru" to "Пример поворота", "uk" to "Приклад повороту",
        "vi" to "Ví dụ chỗ rẽ", "ml" to "ഉദാഹരണ തിരിവ്", "ta" to "எடுத்துக்காட்டுத் திருப்பம்", "te" to "ఉదాహరణ మలుపు",
        "ko" to "회전 예시", "ca" to "Gir d'exemple",
    )

    fun rows(code: String): List<Pair<String, String>> = t[code]?.let { listOf(KEY to it) } ?: emptyList()
}
