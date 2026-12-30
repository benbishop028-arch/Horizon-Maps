package com.headunit.launcher

/** Words for the car screen's street names choice (#840). */
internal object I18nStreetNames {
    private val en = listOf("Street names on the map", "Main roads only")

    private val t: Map<String, List<String>> = mapOf(
        "nl" to listOf("Straatnamen op de kaart", "Alleen hoofdwegen"),
        "de" to listOf("Straßennamen auf der Karte", "Nur Hauptstraßen"),
        "fr" to listOf("Noms de rues sur la carte", "Grands axes seulement"),
        "es" to listOf("Nombres de calles en el mapa", "Solo carreteras principales"),
        "esar" to listOf("Nombres de calles en el mapa", "Solo calles principales"),
        "esmx" to listOf("Nombres de calles en el mapa", "Solo vías principales"),
        "it" to listOf("Nomi delle strade sulla mappa", "Solo strade principali"),
        "pt" to listOf("Nomes de ruas no mapa", "Só estradas principais"),
        "ptbr" to listOf("Nomes de ruas no mapa", "Só vias principais"),
        "pl" to listOf("Nazwy ulic na mapie", "Tylko główne drogi"),
        "th" to listOf("ชื่อถนนบนแผนที่", "ถนนสายหลักเท่านั้น"),
        "ja" to listOf("地図の道路名", "主要道路のみ"),
        "id" to listOf("Nama jalan di peta", "Jalan utama saja"),
        "bg" to listOf("Имена на улици на картата", "Само главни пътища"),
        "sl" to listOf("Imena ulic na zemljevidu", "Samo glavne ceste"),
        "ro" to listOf("Nume de străzi pe hartă", "Doar drumurile principale"),
        "eu" to listOf("Kale-izenak mapan", "Errepide nagusiak soilik"),
        "zh" to listOf("地图上的街道名称", "仅主要道路"),
        "zhhk" to listOf("地圖上的街道名稱", "只顯示主要道路"),
        "zhs" to listOf("地图上的街道名称", "仅主干道"),
        "el" to listOf("Ονόματα δρόμων στον χάρτη", "Μόνο κύριοι δρόμοι"),
        "cs" to listOf("Názvy ulic na mapě", "Jen hlavní silnice"),
        "fi" to listOf("Kadunnimet kartalla", "Vain päätiet"),
        "sk" to listOf("Názvy ulíc na mape", "Len hlavné cesty"),
        "da" to listOf("Gadenavne på kortet", "Kun hovedveje"),
        "hr" to listOf("Nazivi ulica na karti", "Samo glavne ceste"),
        "bs" to listOf("Nazivi ulica na karti", "Samo glavni putevi"),
        "sr" to listOf("Називи улица на мапи", "Само главни путеви"),
        "ms" to listOf("Nama jalan pada peta", "Jalan utama sahaja"),
        "hu" to listOf("Utcanevek a térképen", "Csak a főutak"),
        "tr" to listOf("Haritada sokak adları", "Yalnızca ana yollar"),
        "ar" to listOf("أسماء الشوارع على الخريطة", "الطرق الرئيسية فقط"),
        "he" to listOf("שמות רחובות במפה", "כבישים ראשיים בלבד"),
        "ur" to listOf("نقشے پر سڑکوں کے نام", "صرف بڑی سڑکیں"),
        "sv" to listOf("Gatunamn på kartan", "Bara huvudvägar"),
        "kn" to listOf("ನಕ್ಷೆಯಲ್ಲಿ ರಸ್ತೆ ಹೆಸರುಗಳು", "ಮುಖ್ಯ ರಸ್ತೆಗಳು ಮಾತ್ರ"),
        "mr" to listOf("नकाशावरील रस्त्यांची नावे", "फक्त मुख्य रस्ते"),
        "nb" to listOf("Gatenavn på kartet", "Bare hovedveier"),
        "ru" to listOf("Названия улиц на карте", "Только главные дороги"),
        "uk" to listOf("Назви вулиць на карті", "Лише головні дороги"),
        "vi" to listOf("Tên đường trên bản đồ", "Chỉ đường chính"),
        "ml" to listOf("മാപ്പിലെ റോഡ് പേരുകൾ", "പ്രധാന റോഡുകൾ മാത്രം"),
        "ta" to listOf("வரைபடத்தில் தெருப் பெயர்கள்", "முதன்மைச் சாலைகள் மட்டும்"),
        "te" to listOf("మ్యాప్‌లో వీధి పేర్లు", "ప్రధాన రహదారులు మాత్రమే"),
        "ko" to listOf("지도의 도로 이름", "주요 도로만"),
        "ca" to listOf("Noms de carrers al mapa", "Només carreteres principals"),
        "mk" to listOf("Имиња на улици на картата", "Само главни патишта"),
        "sq" to listOf("Emrat e rrugëve në hartë", "Vetëm rrugët kryesore"),
    )

    fun rows(code: String): List<Pair<String, String>> = t[code]?.let { en.zip(it) } ?: emptyList()
}
