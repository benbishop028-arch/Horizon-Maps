package com.headunit.launcher

/** Back asks once more before leaving the map during a route (#867). */
internal object I18nBackAgain {
    private const val EN = "Press Back again to leave"

    private val t: Map<String, String> get() = mapOf(
        "nl" to "Druk nogmaals op Terug om de app te verlaten",
        "de" to "Zum Verlassen noch einmal auf „Zurück“ drücken",
        "fr" to "Appuyez encore sur Retour pour quitter",
        "es" to "Pulsa Atrás otra vez para salir",
        "esar" to "Tocá Atrás otra vez para salir",
        "esmx" to "Presiona Atrás otra vez para salir",
        "it" to "Premi di nuovo Indietro per uscire",
        "pt" to "Prima Voltar novamente para sair",
        "ptbr" to "Toque em Voltar de novo para sair",
        "pl" to "Naciśnij Wstecz jeszcze raz, aby wyjść",
        "th" to "กดย้อนกลับอีกครั้งเพื่อออก",
        "ja" to "もう一度「戻る」を押すと終了します",
        "id" to "Tekan Kembali sekali lagi untuk keluar",
        "bg" to "Натиснете „Назад“ още веднъж за изход",
        "sl" to "Za izhod še enkrat pritisnite Nazaj",
        "ro" to "Apăsați din nou Înapoi pentru a ieși",
        "eu" to "Sakatu berriro Atzera irteteko",
        "zh" to "再按一次返回即可離開",
        "zhhk" to "再按一次返回即可離開",
        "zhs" to "再按一次返回即可离开",
        "el" to "Πατήστε ξανά Πίσω για έξοδο",
        "cs" to "Pro odchod stiskněte Zpět ještě jednou",
        "fi" to "Poistu painamalla Takaisin uudelleen",
        "sk" to "Ak chcete odísť, stlačte Späť ešte raz",
        "da" to "Tryk på Tilbage igen for at afslutte",
        "hr" to "Pritisnite Natrag još jednom za izlaz",
        "bs" to "Pritisnite Nazad još jednom za izlaz",
        "sr" to "Притисните Назад још једном за излаз",
        "ms" to "Tekan Kembali sekali lagi untuk keluar",
        "hu" to "A kilépéshez nyomja meg újra a Vissza gombot",
        "tr" to "Çıkmak için Geri'ye tekrar basın",
        "ar" to "اضغط على رجوع مرة أخرى للخروج",
        "he" to "יש ללחוץ שוב על 'הקודם' כדי לצאת",
        "ur" to "باہر جانے کے لیے دوبارہ واپس دبائیں",
        "sv" to "Tryck på Tillbaka igen för att lämna appen",
        "kn" to "ಹೊರಬರಲು ಮತ್ತೊಮ್ಮೆ ಹಿಂದೆ ಒತ್ತಿ",
        "mr" to "बाहेर पडण्यासाठी पुन्हा मागे दाबा",
        "nb" to "Trykk på Tilbake igjen for å avslutte",
        "ru" to "Нажмите «Назад» ещё раз, чтобы выйти",
        "uk" to "Натисніть «Назад» ще раз, щоб вийти",
        "vi" to "Nhấn Quay lại lần nữa để thoát",
        "ml" to "പുറത്തുകടക്കാൻ വീണ്ടും ബാക്ക് അമർത്തുക",
        "ta" to "வெளியேற மீண்டும் பின் செல் என்பதை அழுத்தவும்",
        "te" to "నిష్క్రమించడానికి మళ్లీ వెనుకకు నొక్కండి",
        "ko" to "종료하려면 뒤로를 한 번 더 누르세요",
        "ca" to "Prem Enrere un altre cop per sortir",
        "mk" to "Притиснете Назад уште еднаш за излез",
        "sq" to "Shtyp Prapa përsëri për të dalë",
    )

    fun rows(code: String): List<Pair<String, String>> = t[code]?.let { listOf(EN to it) } ?: emptyList()
}
