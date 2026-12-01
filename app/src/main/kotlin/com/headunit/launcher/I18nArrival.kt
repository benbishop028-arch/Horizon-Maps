package com.headunit.launcher

/** The "arrival" label under the arrival time on the trip card (the Polish card showed it in English, #536). */
internal object I18nArrival {
    fun rows(code: String): List<Pair<String, String>> = listOf("arrival" to when (code) {
        "nl" -> "aankomst"; "de" -> "Ankunft"; "fr" -> "arrivée"; "es", "esar", "esmx" -> "llegada"; "it" -> "arrivo"
        "pt", "ptbr" -> "chegada"; "pl" -> "u celu"; "th" -> "ถึงที่หมาย"; "ja" -> "到着"; "id" -> "tiba"; "bg" -> "пристигане"
        "sl" -> "prihod"; "ro" -> "sosire"; "eu" -> "iritsiera"; "zh", "zhhk" -> "抵達"; "zhs" -> "到达"; "el" -> "άφιξη"
        "cs" -> "příjezd"; "fi" -> "saapuminen"; "sk" -> "príchod"; "da" -> "ankomst"; "hr", "bs" -> "dolazak"; "sr" -> "dolazak"
        "ms" -> "ketibaan"; "hu" -> "érkezés"; "tr" -> "varış"; "ar" -> "الوصول"; "he" -> "הגעה"; "ur" -> "آمد"; "sv" -> "ankomst"
        "kn" -> "ಆಗಮನ"; "mr" -> "आगमन"; "nb" -> "ankomst"; "ru" -> "прибытие"; "uk" -> "прибуття"; "vi" -> "đến nơi"
        "ml" -> "എത്തിച്ചേരൽ"; "ta" -> "வருகை"; "te" -> "రాక"; "ko" -> "도착"; "ca" -> "arribada"; "mk" -> "пристигнување"
        else -> "arrival"
    })
}
