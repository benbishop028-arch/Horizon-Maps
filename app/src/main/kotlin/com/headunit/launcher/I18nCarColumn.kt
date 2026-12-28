package com.headunit.launcher

/** The words for the trip card as a column in Android Auto's split screen. */
internal object I18nCarColumn {
    private val KEYS = listOf("Column under the turn card")

    fun rows(code: String): List<Pair<String, String>> = WORDS[code]?.let { KEYS.zip(it) }.orEmpty()

    private val WORDS = mapOf(
        "nl" to listOf("Kolom onder de afslagkaart"),
        "de" to listOf("Spalte unter der Abbiegekarte"),
        "fr" to listOf("Colonne sous la carte de virage"),
        "es" to listOf("Columna bajo la tarjeta de giro"),
        "esar" to listOf("Columna bajo la tarjeta de giro"),
        "esmx" to listOf("Columna bajo la tarjeta de giro"),
        "it" to listOf("Colonna sotto la scheda della svolta"),
        "pt" to listOf("Coluna por baixo do cartão da manobra"),
        "ptbr" to listOf("Coluna abaixo do cartão da manobra"),
        "pl" to listOf("Kolumna pod kartą skrętu"),
        "th" to listOf("คอลัมน์ใต้การ์ดการเลี้ยว"),
        "ja" to listOf("右左折カードの下の列"),
        "id" to listOf("Kolom di bawah kartu belokan"),
        "bg" to listOf("Колона под картата за завоя"),
        "sl" to listOf("Stolpec pod kartico zavoja"),
        "ro" to listOf("Coloană sub cardul virajului"),
        "eu" to listOf("Zutabea bira-txartelaren azpian"),
        "zh" to listOf("轉彎卡片下方的直欄"),
        "zhhk" to listOf("轉彎卡片下方的直欄"),
        "zhs" to listOf("转弯卡片下方的竖栏"),
        "el" to listOf("Στήλη κάτω από την κάρτα στροφής"),
        "cs" to listOf("Sloupec pod kartou odbočky"),
        "fi" to listOf("Sarake kääntymiskortin alla"),
        "sk" to listOf("Stĺpec pod kartou odbočky"),
        "da" to listOf("Kolonne under svingkortet"),
        "hr" to listOf("Stupac ispod kartice skretanja"),
        "bs" to listOf("Kolona ispod kartice skretanja"),
        "sr" to listOf("Колона испод картице скретања"),
        "ms" to listOf("Lajur di bawah kad selekoh"),
        "hu" to listOf("Oszlop a kanyarkártya alatt"),
        "tr" to listOf("Dönüş kartının altındaki sütun"),
        "ar" to listOf("عمود أسفل بطاقة الانعطاف"),
        "he" to listOf("עמודה מתחת לכרטיס הפנייה"),
        "ur" to listOf("موڑ کے کارڈ کے نیچے کالم"),
        "sv" to listOf("Kolumn under svängkortet"),
        "kn" to listOf("ತಿರುವಿನ ಕಾರ್ಡ್ ಕೆಳಗಿನ ಕಾಲಮ್"),
        "mr" to listOf("वळणाच्या कार्डखालील स्तंभ"),
        "nb" to listOf("Kolonne under svingkortet"),
        "ru" to listOf("Столбец под карточкой поворота"),
        "uk" to listOf("Стовпець під карткою повороту"),
        "vi" to listOf("Cột bên dưới thẻ rẽ"),
        "ml" to listOf("തിരിവ് കാർഡിന് താഴെയുള്ള കോളം"),
        "ta" to listOf("திருப்ப அட்டையின் கீழ் நெடுவரிசை"),
        "te" to listOf("మలుపు కార్డ్ కింద నిలువు వరుస"),
        "ko" to listOf("회전 카드 아래 열"),
        "ca" to listOf("Columna sota la targeta de gir"),
        "mk" to listOf("Колона под картичката за свртување"),
        "sq" to listOf("Kolonë nën kartën e kthesës"),
    )
}
