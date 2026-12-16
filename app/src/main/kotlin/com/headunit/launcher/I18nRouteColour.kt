package com.headunit.launcher

/** Settings > Route line > Route line colour (mrumruf, #623). Each language: the 2 strings in the order of [en]. */
internal object I18nRouteColour {
    private val en: List<String> = listOf(
        "Route line colour",
        "Blue (default)",
    )

    private val t: Map<String, List<String>> get() = mapOf(
        "nl" to listOf("Kleur van de routelijn", "Blauw (standaard)"),
        "de" to listOf("Farbe der Routenlinie", "Blau (Standard)"),
        "fr" to listOf("Couleur de la ligne d'itinéraire", "Bleu (par défaut)"),
        "es" to listOf("Color de la línea de la ruta", "Azul (predeterminado)"),
        "esar" to listOf("Color de la línea de la ruta", "Azul (predeterminado)"),
        "esmx" to listOf("Color de la línea de la ruta", "Azul (predeterminado)"),
        "it" to listOf("Colore della linea del percorso", "Blu (predefinito)"),
        "pt" to listOf("Cor da linha do percurso", "Azul (predefinido)"),
        "ptbr" to listOf("Cor da linha da rota", "Azul (padrão)"),
        "pl" to listOf("Kolor linii trasy", "Niebieski (domyślny)"),
        "th" to listOf("สีเส้นทาง", "น้ำเงิน (ค่าเริ่มต้น)"),
        "ja" to listOf("ルート線の色", "青（初期設定）"),
        "id" to listOf("Warna garis rute", "Biru (bawaan)"),
        "bg" to listOf("Цвят на линията на маршрута", "Синьо (по подразбиране)"),
        "sl" to listOf("Barva črte poti", "Modra (privzeto)"),
        "ro" to listOf("Culoarea liniei traseului", "Albastru (implicit)"),
        "eu" to listOf("Ibilbide-lerroaren kolorea", "Urdina (lehenetsia)"),
        "zh" to listOf("路線顏色", "藍色（預設）"),
        "zhhk" to listOf("路線顏色", "藍色（預設）"),
        "zhs" to listOf("路线颜色", "蓝色（默认）"),
        "el" to listOf("Χρώμα γραμμής διαδρομής", "Μπλε (προεπιλογή)"),
        "cs" to listOf("Barva čáry trasy", "Modrá (výchozí)"),
        "fi" to listOf("Reittiviivan väri", "Sininen (oletus)"),
        "sk" to listOf("Farba čiary trasy", "Modrá (predvolená)"),
        "da" to listOf("Rutelinjens farve", "Blå (standard)"),
        "hr" to listOf("Boja crte rute", "Plava (zadano)"),
        "bs" to listOf("Boja linije rute", "Plava (zadano)"),
        "sr" to listOf("Боја линије руте", "Плава (подразумевано)"),
        "ms" to listOf("Warna garisan laluan", "Biru (lalai)"),
        "hu" to listOf("Az útvonalvonal színe", "Kék (alapértelmezett)"),
        "tr" to listOf("Rota çizgisi rengi", "Mavi (varsayılan)"),
        "ar" to listOf("لون خط المسار", "أزرق (افتراضي)"),
        "he" to listOf("צבע קו המסלול", "כחול (ברירת מחדל)"),
        "ur" to listOf("راستے کی لکیر کا رنگ", "نیلا (طے شدہ)"),
        "sv" to listOf("Ruttlinjens färg", "Blå (standard)"),
        "kn" to listOf("ಮಾರ್ಗ ರೇಖೆಯ ಬಣ್ಣ", "ನೀಲಿ (ಡೀಫಾಲ್ಟ್)"),
        "mr" to listOf("मार्ग रेषेचा रंग", "निळा (डीफॉल्ट)"),
        "nb" to listOf("Farge på rutelinjen", "Blå (standard)"),
        "ru" to listOf("Цвет линии маршрута", "Синий (по умолчанию)"),
        "uk" to listOf("Колір лінії маршруту", "Синій (за замовчуванням)"),
        "vi" to listOf("Màu đường lộ trình", "Xanh dương (mặc định)"),
        "ml" to listOf("റൂട്ട് ലൈനിന്റെ നിറം", "നീല (സ്ഥിരം)"),
        "ta" to listOf("வழிக் கோட்டின் நிறம்", "நீலம் (இயல்புநிலை)"),
        "te" to listOf("మార్గం రేఖ రంగు", "నీలం (డిఫాల్ట్)"),
        "ko" to listOf("경로선 색상", "파랑 (기본값)"),
        "ca" to listOf("Color de la línia de la ruta", "Blau (per defecte)"),
        "mk" to listOf("Боја на линијата на рутата", "Сина (стандардна)"),
    )

    fun rows(code: String): List<Pair<String, String>> {
        val x = t[code] ?: return emptyList()
        return en.zip(x)
    }
}
