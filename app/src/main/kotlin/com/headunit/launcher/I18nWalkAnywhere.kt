package com.headunit.launcher

/** The Walk buttons on a place's card and the route choice, and the messages while a walking route is looked for. */
internal object I18nWalkAnywhere {
    private val en: List<String> = listOf("Walk", "Finding a walking route…", "No walking route found")

    private val t: Map<String, List<String>> get() = mapOf(
        "nl" to listOf("Lopen", "Looproute zoeken…", "Geen looproute gevonden"), "de" to listOf("Zu Fuß", "Fußweg wird gesucht…", "Kein Fußweg gefunden"), "fr" to listOf("À pied", "Recherche d'un itinéraire à pied…", "Aucun itinéraire à pied trouvé"),
        "es" to listOf("A pie", "Buscando una ruta a pie…", "No se encontró una ruta a pie"), "esar" to listOf("A pie", "Buscando una ruta a pie…", "No se encontró una ruta a pie"), "esmx" to listOf("A pie", "Buscando una ruta a pie…", "No se encontró una ruta a pie"),
        "it" to listOf("A piedi", "Ricerca di un percorso a piedi…", "Nessun percorso a piedi trovato"), "pt" to listOf("A pé", "A procurar um percurso a pé…", "Nenhum percurso a pé encontrado"), "ptbr" to listOf("A pé", "Procurando uma rota a pé…", "Nenhuma rota a pé encontrada"),
        "pl" to listOf("Pieszo", "Szukanie trasy pieszej…", "Nie znaleziono trasy pieszej"), "th" to listOf("เดิน", "กำลังค้นหาเส้นทางเดิน…", "ไม่พบเส้นทางเดิน"), "ja" to listOf("徒歩", "徒歩ルートを検索中…", "徒歩ルートが見つかりません"),
        "id" to listOf("Jalan kaki", "Mencari rute jalan kaki…", "Rute jalan kaki tidak ditemukan"), "bg" to listOf("Пеша", "Търсене на пешеходен маршрут…", "Няма намерен пешеходен маршрут"), "sl" to listOf("Peš", "Iskanje peš poti…", "Peš pot ni najdena"),
        "ro" to listOf("Pe jos", "Se caută un traseu pe jos…", "Niciun traseu pe jos găsit"), "eu" to listOf("Oinez", "Oinezko ibilbidea bilatzen…", "Ez da oinezko ibilbiderik aurkitu"), "zh" to listOf("步行", "正在尋找步行路線…", "找不到步行路線"),
        "zhhk" to listOf("步行", "正在搵步行路線…", "搵唔到步行路線"), "zhs" to listOf("步行", "正在查找步行路线…", "找不到步行路线"), "el" to listOf("Με τα πόδια", "Αναζήτηση διαδρομής με τα πόδια…", "Δεν βρέθηκε διαδρομή με τα πόδια"),
        "cs" to listOf("Pěšky", "Hledání pěší trasy…", "Pěší trasa nenalezena"), "fi" to listOf("Kävellen", "Haetaan kävelyreittiä…", "Kävelyreittiä ei löytynyt"), "sk" to listOf("Pešo", "Hľadá sa pešia trasa…", "Pešia trasa sa nenašla"),
        "da" to listOf("Gå", "Finder en gårute…", "Ingen gårute fundet"), "hr" to listOf("Pješice", "Traženje pješačke rute…", "Pješačka ruta nije pronađena"), "bs" to listOf("Pješice", "Traženje pješačke rute…", "Pješačka ruta nije pronađena"),
        "sr" to listOf("Пешке", "Тражење пешачке руте…", "Пешачка рута није пронађена"), "ms" to listOf("Berjalan", "Mencari laluan berjalan kaki…", "Tiada laluan berjalan kaki ditemui"), "hu" to listOf("Gyalog", "Gyalogos útvonal keresése…", "Nem található gyalogos útvonal"),
        "tr" to listOf("Yürü", "Yürüyüş rotası aranıyor…", "Yürüyüş rotası bulunamadı"), "ar" to listOf("سيرًا", "جارٍ البحث عن مسار سير…", "لم يُعثر على مسار سير"), "he" to listOf("ברגל", "מחפש מסלול הליכה…", "לא נמצא מסלול הליכה"),
        "ur" to listOf("پیدل", "پیدل راستہ تلاش ہو رہا ہے…", "کوئی پیدل راستہ نہیں ملا"), "sv" to listOf("Gå", "Söker en gångväg…", "Ingen gångväg hittades"), "kn" to listOf("ನಡೆಯಿರಿ", "ನಡಿಗೆ ಮಾರ್ಗ ಹುಡುಕಲಾಗುತ್ತಿದೆ…", "ನಡಿಗೆ ಮಾರ್ಗ ಸಿಗಲಿಲ್ಲ"),
        "mr" to listOf("चालत", "चालण्याचा मार्ग शोधत आहे…", "चालण्याचा मार्ग सापडला नाही"), "nb" to listOf("Gå", "Finner en gårute…", "Fant ingen gårute"), "ru" to listOf("Пешком", "Поиск пешеходного маршрута…", "Пешеходный маршрут не найден"),
        "uk" to listOf("Пішки", "Пошук пішохідного маршруту…", "Пішохідний маршрут не знайдено"), "vi" to listOf("Đi bộ", "Đang tìm đường đi bộ…", "Không tìm thấy đường đi bộ"), "ml" to listOf("നടക്കുക", "നടപ്പാത തിരയുന്നു…", "നടപ്പാത കണ്ടെത്തിയില്ല"),
        "ta" to listOf("நடை", "நடைப் பாதை தேடப்படுகிறது…", "நடைப் பாதை கிடைக்கவில்லை"), "te" to listOf("నడక", "నడక మార్గం వెతుకుతోంది…", "నడక మార్గం దొరకలేదు"), "ko" to listOf("도보", "도보 경로를 찾는 중…", "도보 경로를 찾지 못했습니다"),
        "ca" to listOf("A peu", "Cercant una ruta a peu…", "No s'ha trobat cap ruta a peu"), "mk" to listOf("Пешки", "Барање пешачка рута…", "Не е најдена пешачка рута"),
    )

    fun rows(code: String): List<Pair<String, String>> {
        val x = t[code] ?: return emptyList()
        return en.zip(x)
    }
}
