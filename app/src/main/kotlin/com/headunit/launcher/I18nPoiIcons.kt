package com.headunit.launcher

/** Petrol stations, chargers and car parks as their own icons on the map (desko1973, #577). */
internal object I18nPoiIcons {
    private val en: List<String> = listOf("Places on the map", "Petrol stations", "Chargers", "Car parks", "Clear icons that stay on while you drive, on every screen")

    private val t: Map<String, List<String>> get() = mapOf(
        "nl" to listOf("Plaatsen op de kaart", "Tankstations", "Laadpalen", "Parkeerplaatsen", "Duidelijke pictogrammen die tijdens het rijden blijven staan, op elk scherm"),
        "de" to listOf("Orte auf der Karte", "Tankstellen", "Ladestationen", "Parkplätze", "Klare Symbole, die beim Fahren sichtbar bleiben, auf jedem Bildschirm"),
        "fr" to listOf("Lieux sur la carte", "Stations-service", "Bornes de recharge", "Parkings", "Des icônes claires qui restent affichées pendant la conduite, sur chaque écran"),
        "es" to listOf("Lugares en el mapa", "Gasolineras", "Cargadores", "Aparcamientos", "Iconos claros que se mantienen mientras conduce, en todas las pantallas"),
        "esar" to listOf("Lugares en el mapa", "Estaciones de servicio", "Cargadores", "Estacionamientos", "Íconos claros que se mantienen mientras manejás, en todas las pantallas"),
        "esmx" to listOf("Lugares en el mapa", "Gasolineras", "Cargadores", "Estacionamientos", "Íconos claros que se mantienen mientras manejas, en todas las pantallas"),
        "it" to listOf("Luoghi sulla mappa", "Distributori di carburante", "Colonnine di ricarica", "Parcheggi", "Icone chiare che restano visibili mentre guidi, su ogni schermo"),
        "pt" to listOf("Locais no mapa", "Postos de combustível", "Carregadores", "Parques de estacionamento", "Ícones claros que ficam visíveis enquanto conduz, em todos os ecrãs"),
        "ptbr" to listOf("Lugares no mapa", "Postos de combustível", "Carregadores", "Estacionamentos", "Ícones claros que ficam visíveis enquanto você dirige, em todas as telas"),
        "pl" to listOf("Miejsca na mapie", "Stacje paliw", "Ładowarki", "Parkingi", "Wyraźne ikony widoczne podczas jazdy, na każdym ekranie"),
        "th" to listOf("สถานที่บนแผนที่", "ปั๊มน้ำมัน", "จุดชาร์จ", "ที่จอดรถ", "ไอคอนชัดเจนที่แสดงอยู่ขณะขับ บนทุกหน้าจอ"),
        "ja" to listOf("地図上の場所", "ガソリンスタンド", "充電スポット", "駐車場", "運転中も表示される見やすいアイコン（すべての画面）"),
        "id" to listOf("Tempat di peta", "SPBU", "Stasiun pengisian", "Tempat parkir", "Ikon jelas yang tetap tampil saat berkendara, di setiap layar"),
        "bg" to listOf("Места на картата", "Бензиностанции", "Зарядни станции", "Паркинги", "Ясни икони, които остават, докато шофирате, на всеки екран"),
        "sl" to listOf("Kraji na zemljevidu", "Bencinske črpalke", "Polnilnice", "Parkirišča", "Jasne ikone, ki ostanejo med vožnjo, na vsakem zaslonu"),
        "ro" to listOf("Locuri pe hartă", "Benzinării", "Stații de încărcare", "Parcări", "Pictograme clare care rămân afișate în timp ce conduci, pe fiecare ecran"),
        "eu" to listOf("Lekuak mapan", "Gasolindegiak", "Kargagailuak", "Aparkalekuak", "Gidatzen duzun bitartean ikusgai dauden ikono argiak, pantaila guztietan"),
        "zh" to listOf("地圖上的地點", "加油站", "充電站", "停車場", "清楚的圖示，駕駛時也會顯示，所有螢幕皆適用"),
        "zhhk" to listOf("地圖上嘅地點", "油站", "充電站", "停車場", "清楚嘅圖示，揸車時都會顯示，所有螢幕都適用"),
        "zhs" to listOf("地图上的地点", "加油站", "充电站", "停车场", "清晰的图标，驾驶时也会显示，所有屏幕均适用"),
        "el" to listOf("Μέρη στον χάρτη", "Πρατήρια καυσίμων", "Φορτιστές", "Χώροι στάθμευσης", "Καθαρά εικονίδια που μένουν ενώ οδηγείτε, σε κάθε οθόνη"),
        "cs" to listOf("Místa na mapě", "Čerpací stanice", "Nabíječky", "Parkoviště", "Zřetelné ikony, které zůstávají i během jízdy, na každé obrazovce"),
        "fi" to listOf("Paikat kartalla", "Huoltoasemat", "Latauspisteet", "Pysäköintipaikat", "Selkeät kuvakkeet, jotka näkyvät ajon aikana, joka näytöllä"),
        "sk" to listOf("Miesta na mape", "Čerpacie stanice", "Nabíjačky", "Parkoviská", "Zreteľné ikony, ktoré zostávajú aj počas jazdy, na každej obrazovke"),
        "da" to listOf("Steder på kortet", "Tankstationer", "Ladestandere", "Parkeringspladser", "Tydelige ikoner, der bliver vist, mens du kører, på alle skærme"),
        "hr" to listOf("Mjesta na karti", "Benzinske postaje", "Punionice", "Parkirališta", "Jasne ikone koje ostaju tijekom vožnje, na svakom zaslonu"),
        "bs" to listOf("Mjesta na mapi", "Benzinske pumpe", "Punjači", "Parkinzi", "Jasne ikone koje ostaju tokom vožnje, na svakom ekranu"),
        "sr" to listOf("Места на мапи", "Бензинске пумпе", "Пуњачи", "Паркинзи", "Јасне иконе које остају током вожње, на сваком екрану"),
        "ms" to listOf("Tempat pada peta", "Stesen minyak", "Pengecas", "Tempat letak kereta", "Ikon jelas yang kekal semasa memandu, pada setiap skrin"),
        "hu" to listOf("Helyek a térképen", "Benzinkutak", "Töltőállomások", "Parkolók", "Jól látható ikonok, amelyek vezetés közben is látszanak, minden képernyőn"),
        "tr" to listOf("Haritadaki yerler", "Benzin istasyonları", "Şarj istasyonları", "Otoparklar", "Sürüş sırasında da görünen net simgeler, her ekranda"),
        "ar" to listOf("أماكن على الخريطة", "محطات الوقود", "أجهزة الشحن", "مواقف السيارات", "أيقونات واضحة تبقى ظاهرة أثناء القيادة، على كل شاشة"),
        "he" to listOf("מקומות על המפה", "תחנות דלק", "עמדות טעינה", "חניונים", "סמלים ברורים שנשארים בזמן הנסיעה, בכל מסך"),
        "ur" to listOf("نقشے پر مقامات", "پیٹرول پمپ", "چارجر", "پارکنگ", "واضح آئیکن جو ڈرائیونگ کے دوران بھی نظر آتے ہیں، ہر اسکرین پر"),
        "sv" to listOf("Platser på kartan", "Bensinstationer", "Laddstationer", "Parkeringar", "Tydliga ikoner som syns medan du kör, på varje skärm"),
        "kn" to listOf("ನಕ್ಷೆಯಲ್ಲಿನ ಸ್ಥಳಗಳು", "ಪೆಟ್ರೋಲ್ ಬಂಕ್‌ಗಳು", "ಚಾರ್ಜರ್‌ಗಳು", "ಪಾರ್ಕಿಂಗ್", "ಚಾಲನೆಯಲ್ಲೂ ಕಾಣುವ ಸ್ಪಷ್ಟ ಐಕಾನ್‌ಗಳು, ಪ್ರತಿಯೊಂದು ಪರದೆಯಲ್ಲಿ"),
        "mr" to listOf("नकाशावरील ठिकाणे", "पेट्रोल पंप", "चार्जर", "पार्किंग", "गाडी चालवताना दिसत राहणारे स्पष्ट चिन्ह, प्रत्येक स्क्रीनवर"),
        "nb" to listOf("Steder på kartet", "Bensinstasjoner", "Ladestasjoner", "Parkeringsplasser", "Tydelige ikoner som vises mens du kjører, på alle skjermer"),
        "ru" to listOf("Места на карте", "АЗС", "Зарядные станции", "Парковки", "Чёткие значки, которые видны и во время движения, на каждом экране"),
        "uk" to listOf("Місця на мапі", "АЗС", "Зарядні станції", "Парковки", "Чіткі значки, які видно й під час руху, на кожному екрані"),
        "vi" to listOf("Địa điểm trên bản đồ", "Trạm xăng", "Trạm sạc", "Bãi đỗ xe", "Biểu tượng rõ ràng vẫn hiện khi đang lái, trên mọi màn hình"),
        "ml" to listOf("മാപ്പിലെ സ്ഥലങ്ങൾ", "പെട്രോൾ പമ്പുകൾ", "ചാർജറുകൾ", "പാർക്കിംഗ്", "ഡ്രൈവ് ചെയ്യുമ്പോഴും കാണുന്ന വ്യക്തമായ ഐക്കണുകൾ, എല്ലാ സ്ക്രീനിലും"),
        "ta" to listOf("வரைபடத்தில் இடங்கள்", "பெட்ரோல் நிலையங்கள்", "சார்ஜர்கள்", "வாகன நிறுத்தங்கள்", "ஓட்டும்போதும் தெரியும் தெளிவான ஐகான்கள், எல்லா திரைகளிலும்"),
        "te" to listOf("మ్యాప్‌లో ప్రదేశాలు", "పెట్రోల్ బంకులు", "ఛార్జర్లు", "పార్కింగ్", "డ్రైవ్ చేస్తున్నప్పుడూ కనిపించే స్పష్టమైన ఐకాన్‌లు, ప్రతి స్క్రీన్‌లో"),
        "ko" to listOf("지도 위 장소", "주유소", "충전소", "주차장", "운전 중에도 보이는 선명한 아이콘, 모든 화면에서"),
        "ca" to listOf("Llocs al mapa", "Benzineres", "Carregadors", "Aparcaments", "Icones clares que es mantenen mentre condueixes, a totes les pantalles"),
        "mk" to listOf("Места на картата", "Бензински пумпи", "Полначи", "Паркинзи", "Јасни икони што остануваат додека возите, на секој екран"),
    )

    fun rows(code: String): List<Pair<String, String>> {
        val x = t[code] ?: return emptyList()
        return en.zip(x)
    }
}
