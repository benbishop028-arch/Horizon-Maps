package com.headunit.launcher

/** The MapLibre test map's light buttons (Day, Dusk, Night and Automatic are translated already). Each language: the 2 strings of [en]. */
internal object I18nMapLight {
    private val en: List<String> = listOf(
        "Map light",
        "Dawn",
    )

    private val t: Map<String, List<String>> get() = mapOf(
        "nl" to listOf("Kaartlicht", "Dageraad"),
        "de" to listOf("Kartenlicht", "Morgendämmerung"),
        "fr" to listOf("Lumière de la carte", "Aube"),
        "es" to listOf("Luz del mapa", "Amanecer"),
        "esar" to listOf("Luz del mapa", "Amanecer"),
        "esmx" to listOf("Luz del mapa", "Amanecer"),
        "it" to listOf("Luce della mappa", "Alba"),
        "pt" to listOf("Luz do mapa", "Amanhecer"),
        "ptbr" to listOf("Luz do mapa", "Amanhecer"),
        "pl" to listOf("Światło mapy", "Świt"),
        "th" to listOf("แสงของแผนที่", "รุ่งอรุณ"),
        "ja" to listOf("地図の光", "夜明け"),
        "id" to listOf("Cahaya peta", "Fajar"),
        "bg" to listOf("Светлина на картата", "Зазоряване"),
        "sl" to listOf("Svetloba zemljevida", "Zora"),
        "ro" to listOf("Lumina hărții", "Zori"),
        "eu" to listOf("Maparen argia", "Egunsentia"),
        "zh" to listOf("地圖光線", "黎明"),
        "zhhk" to listOf("地圖光線", "黎明"),
        "zhs" to listOf("地图光线", "黎明"),
        "el" to listOf("Φως χάρτη", "Αυγή"),
        "cs" to listOf("Světlo mapy", "Svítání"),
        "fi" to listOf("Kartan valo", "Aamunkoitto"),
        "sk" to listOf("Svetlo mapy", "Úsvit"),
        "da" to listOf("Kortets lys", "Daggry"),
        "hr" to listOf("Svjetlo karte", "Zora"),
        "bs" to listOf("Svjetlo mape", "Zora"),
        "sr" to listOf("Светло мапе", "Зора"),
        "ms" to listOf("Cahaya peta", "Subuh"),
        "hu" to listOf("Térkép fénye", "Hajnal"),
        "tr" to listOf("Harita ışığı", "Şafak"),
        "ar" to listOf("إضاءة الخريطة", "الفجر"),
        "he" to listOf("תאורת המפה", "שחר"),
        "ur" to listOf("نقشے کی روشنی", "صبح صادق"),
        "sv" to listOf("Kartans ljus", "Gryning"),
        "kn" to listOf("ನಕ್ಷೆಯ ಬೆಳಕು", "ಮುಂಜಾನೆ"),
        "mr" to listOf("नकाशाचा प्रकाश", "पहाट"),
        "nb" to listOf("Kartlys", "Daggry"),
        "ru" to listOf("Освещение карты", "Рассвет"),
        "uk" to listOf("Освітлення мапи", "Світанок"),
        "vi" to listOf("Ánh sáng bản đồ", "Bình minh"),
        "ml" to listOf("മാപ്പിലെ വെളിച്ചം", "പുലരി"),
        "ta" to listOf("வரைபட ஒளி", "விடியல்"),
        "te" to listOf("మ్యాప్ వెలుగు", "తెల్లవారుజాము"),
        "ko" to listOf("지도 조명", "새벽"),
        "ca" to listOf("Llum del mapa", "Alba"),
        "mk" to listOf("Светлина на картата", "Зора"),
    )

    fun rows(code: String): List<Pair<String, String>> {
        val x = t[code] ?: return emptyList()
        return en.zip(x)
    }
}
