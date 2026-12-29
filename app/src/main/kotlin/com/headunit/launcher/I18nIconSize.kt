package com.headunit.launcher

/** Settings › On the map › Places on the map › Place icon size ("Normal" and "Large" are in the main tables). */
internal object I18nIconSize {
    fun rows(code: String): List<Pair<String, String>> {
        val t = when (code) {
            "nl" -> "Grootte plaatspictogrammen" to "Klein"
            "de" -> "Größe der Ortssymbole" to "Klein"
            "fr" -> "Taille des icônes de lieux" to "Petite"
            "es", "esar", "esmx" -> "Tamaño de los iconos de lugares" to "Pequeño"
            "it" -> "Dimensione icone dei luoghi" to "Piccola"
            "pt" -> "Tamanho dos ícones de locais" to "Pequeno"
            "ptbr" -> "Tamanho dos ícones de lugares" to "Pequeno"
            "pl" -> "Rozmiar ikon miejsc" to "Mały"
            "th" -> "ขนาดไอคอนสถานที่" to "เล็ก"
            "ja" -> "場所アイコンの大きさ" to "小"
            "id" -> "Ukuran ikon tempat" to "Kecil"
            "bg" -> "Размер на иконите на места" to "Малък"
            "sl" -> "Velikost ikon krajev" to "Majhna"
            "ro" -> "Mărimea pictogramelor de locuri" to "Mică"
            "eu" -> "Lekuen ikonoen tamaina" to "Txikia"
            "zh", "zhhk" -> "地點圖示大小" to "小"
            "zhs" -> "地点图标大小" to "小"
            "el" -> "Μέγεθος εικονιδίων τοποθεσιών" to "Μικρό"
            "cs" -> "Velikost ikon míst" to "Malá"
            "fi" -> "Paikkakuvakkeiden koko" to "Pieni"
            "sk" -> "Veľkosť ikon miest" to "Malá"
            "da" -> "Størrelse på stedikoner" to "Lille"
            "hr" -> "Veličina ikona mjesta" to "Mala"
            "bs" -> "Veličina ikona mjesta" to "Mala"
            "sr" -> "Величина икона места" to "Мала"
            "ms" -> "Saiz ikon tempat" to "Kecil"
            "hu" -> "Helyikonok mérete" to "Kicsi"
            "tr" -> "Yer simgesi boyutu" to "Küçük"
            "ar" -> "حجم أيقونات الأماكن" to "صغير"
            "he" -> "גודל סמלי המקומות" to "קטן"
            "ur" -> "مقامات کے آئیکن کا سائز" to "چھوٹا"
            "sv" -> "Storlek på platsikoner" to "Liten"
            "kn" -> "ಸ್ಥಳ ಐಕಾನ್ ಗಾತ್ರ" to "ಚಿಕ್ಕದು"
            "mr" -> "ठिकाण चिन्हांचा आकार" to "लहान"
            "nb" -> "Størrelse på stedsikoner" to "Liten"
            "ru" -> "Размер значков мест" to "Маленький"
            "uk" -> "Розмір значків місць" to "Малий"
            "vi" -> "Kích thước biểu tượng địa điểm" to "Nhỏ"
            "ml" -> "സ്ഥല ഐക്കണുകളുടെ വലുപ്പം" to "ചെറുത്"
            "ta" -> "இட ஐகான்களின் அளவு" to "சிறியது"
            "te" -> "స్థల చిహ్నాల పరిమాణం" to "చిన్నది"
            "ko" -> "장소 아이콘 크기" to "작게"
            "ca" -> "Mida de les icones de llocs" to "Petita"
            "mk" -> "Големина на иконите за места" to "Мала"
            "sq" -> "Madhësia e ikonave të vendeve" to "E vogël"
            else -> return emptyList()
        }
        return listOf("Place icon size" to t.first, "Small" to t.second)
    }
}
