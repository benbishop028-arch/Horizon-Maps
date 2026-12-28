package com.headunit.launcher

/** When a fuel stop is suggested, and the road name's colour. */
internal object I18nFuelRoadName {
    private val KEYS = listOf("Suggest a fuel stop", "Long trips", "The best-value station along the way, on every route", "Road name colour")

    fun rows(code: String): List<Pair<String, String>> = WORDS[code]?.let { KEYS.zip(it) }.orEmpty()

    private val WORDS = mapOf(
        "nl" to listOf("Tankstop voorstellen", "Lange ritten", "Het voordeligste tankstation onderweg, op elke route", "Kleur van wegnaam"),
        "de" to listOf("Tankstopp vorschlagen", "Lange Fahrten", "Die günstigste Tankstelle unterwegs, auf jeder Route", "Farbe des Straßennamens"),
        "fr" to listOf("Proposer un arrêt carburant", "Longs trajets", "La station la plus avantageuse en chemin, sur chaque itinéraire", "Couleur du nom de la route"),
        "es" to listOf("Sugerir una parada para repostar", "Viajes largos", "La gasolinera más ventajosa del camino, en todas las rutas", "Color del nombre de la vía"),
        "esar" to listOf("Sugerir una parada para cargar combustible", "Viajes largos", "La estación más conveniente del camino, en todas las rutas", "Color del nombre de la calle"),
        "esmx" to listOf("Sugerir una parada para cargar gasolina", "Viajes largos", "La gasolinera más conveniente del camino, en todas las rutas", "Color del nombre de la calle"),
        "it" to listOf("Suggerisci una sosta carburante", "Viaggi lunghi", "Il distributore più conveniente lungo il percorso, su ogni itinerario", "Colore del nome della strada"),
        "pt" to listOf("Sugerir uma paragem para abastecer", "Viagens longas", "O posto mais vantajoso pelo caminho, em todos os percursos", "Cor do nome da estrada"),
        "ptbr" to listOf("Sugerir uma parada para abastecer", "Viagens longas", "O posto mais vantajoso no caminho, em todas as rotas", "Cor do nome da via"),
        "pl" to listOf("Proponuj postój na tankowanie", "Długie trasy", "Najkorzystniejsza stacja po drodze, na każdej trasie", "Kolor nazwy drogi"),
        "th" to listOf("แนะนำจุดแวะเติมน้ำมัน", "การเดินทางไกล", "ปั๊มที่คุ้มค่าที่สุดระหว่างทาง ในทุกเส้นทาง", "สีของชื่อถนน"),
        "ja" to listOf("給油スポットを提案", "長距離のみ", "すべてのルートで、途中の最もお得なスタンドを提案します", "道路名の色"),
        "id" to listOf("Sarankan pemberhentian isi BBM", "Perjalanan jauh", "SPBU paling hemat di sepanjang jalan, di setiap rute", "Warna nama jalan"),
        "bg" to listOf("Предлагай спиране за гориво", "Дълги пътувания", "Най-изгодната бензиностанция по пътя, при всеки маршрут", "Цвят на името на пътя"),
        "sl" to listOf("Predlagaj postanek za gorivo", "Dolge vožnje", "Najugodnejša črpalka na poti, na vsaki poti", "Barva imena ceste"),
        "ro" to listOf("Sugerează o oprire pentru carburant", "Călătorii lungi", "Cea mai avantajoasă benzinărie de pe drum, pe fiecare traseu", "Culoarea numelui drumului"),
        "eu" to listOf("Proposatu erregaia hartzeko geldialdia", "Bidaia luzeak", "Bideko gasolindegirik merkeena, ibilbide guztietan", "Errepide-izenaren kolorea"),
        "zh" to listOf("建議加油停靠點", "長途行程", "每條路線都建議沿途最划算的加油站", "道路名稱顏色"),
        "zhhk" to listOf("建議加油停靠點", "長途行程", "每條路線都建議沿途最抵的油站", "道路名稱顏色"),
        "zhs" to listOf("建议加油停靠点", "长途行程", "每条路线都建议沿途最划算的加油站", "道路名称颜色"),
        "el" to listOf("Πρόταση στάσης για καύσιμα", "Μεγάλα ταξίδια", "Το πιο συμφέρον πρατήριο στη διαδρομή, σε κάθε διαδρομή", "Χρώμα ονόματος δρόμου"),
        "cs" to listOf("Navrhovat zastávku na tankování", "Dlouhé cesty", "Nejvýhodnější čerpací stanice po cestě, na každé trase", "Barva názvu silnice"),
        "fi" to listOf("Ehdota tankkauspysähdystä", "Pitkät matkat", "Reitin varren edullisin asema, jokaisella reitillä", "Tien nimen väri"),
        "sk" to listOf("Navrhovať zastávku na tankovanie", "Dlhé cesty", "Najvýhodnejšia čerpacia stanica po ceste, na každej trase", "Farba názvu cesty"),
        "da" to listOf("Foreslå et tankstop", "Lange ture", "Den billigste tankstation undervejs, på alle ruter", "Vejnavnets farve"),
        "hr" to listOf("Predloži stajanje za gorivo", "Duga putovanja", "Najpovoljnija postaja na putu, na svakoj ruti", "Boja naziva ceste"),
        "bs" to listOf("Predloži stajanje za gorivo", "Duga putovanja", "Najpovoljnija pumpa na putu, na svakoj ruti", "Boja naziva ceste"),
        "sr" to listOf("Predloži stajanje za gorivo", "Duga putovanja", "Najpovoljnija pumpa na putu, na svakoj ruti", "Boja naziva puta"),
        "ms" to listOf("Cadangkan hentian minyak", "Perjalanan jauh", "Stesen paling berbaloi di sepanjang jalan, pada setiap laluan", "Warna nama jalan"),
        "hu" to listOf("Tankolási megálló javaslata", "Hosszú utak", "A legkedvezőbb benzinkút útközben, minden útvonalon", "Az útnév színe"),
        "tr" to listOf("Yakıt molası öner", "Uzun yolculuklar", "Her rotada, yol üzerindeki en hesaplı istasyon", "Yol adının rengi"),
        "ar" to listOf("اقتراح محطة للتزود بالوقود", "الرحلات الطويلة", "المحطة الأوفر على الطريق، في كل مسار", "لون اسم الطريق"),
        "he" to listOf("הצעת עצירה לתדלוק", "נסיעות ארוכות", "התחנה המשתלמת ביותר בדרך, בכל מסלול", "צבע שם הכביש"),
        "ur" to listOf("ایندھن کے لیے رکنے کی تجویز", "لمبے سفر", "ہر راستے پر، راہ میں سب سے کفایتی اسٹیشن", "سڑک کے نام کا رنگ"),
        "sv" to listOf("Föreslå ett tankstopp", "Långa resor", "Den mest prisvärda macken längs vägen, på alla rutter", "Vägnamnets färg"),
        "kn" to listOf("ಇಂಧನ ನಿಲುಗಡೆ ಸೂಚಿಸಿ", "ದೀರ್ಘ ಪ್ರಯಾಣಗಳು", "ಪ್ರತಿ ಮಾರ್ಗದಲ್ಲೂ ದಾರಿಯಲ್ಲಿನ ಅತ್ಯಂತ ಅಗ್ಗದ ಬಂಕ್", "ರಸ್ತೆ ಹೆಸರಿನ ಬಣ್ಣ"),
        "mr" to listOf("इंधन थांबा सुचवा", "लांबचे प्रवास", "प्रत्येक मार्गावर, वाटेतील सर्वात किफायतशीर पंप", "रस्त्याच्या नावाचा रंग"),
        "nb" to listOf("Foreslå et drivstoffstopp", "Lange turer", "Den rimeligste stasjonen underveis, på alle ruter", "Farge på veinavnet"),
        "ru" to listOf("Предлагать остановку на заправку", "Долгие поездки", "Самая выгодная заправка по пути, на каждом маршруте", "Цвет названия дороги"),
        "uk" to listOf("Пропонувати зупинку на заправку", "Далекі поїздки", "Найвигідніша заправка дорогою, на кожному маршруті", "Колір назви дороги"),
        "vi" to listOf("Gợi ý điểm dừng đổ xăng", "Chuyến đi dài", "Trạm xăng có giá tốt nhất trên đường, ở mọi tuyến", "Màu tên đường"),
        "ml" to listOf("ഇന്ധന സ്റ്റോപ്പ് നിർദ്ദേശിക്കുക", "ദീർഘയാത്രകൾ", "എല്ലാ റൂട്ടിലും, വഴിയിലെ ഏറ്റവും ലാഭകരമായ പമ്പ്", "റോഡിന്റെ പേരിന്റെ നിറം"),
        "ta" to listOf("எரிபொருள் நிறுத்தத்தைப் பரிந்துரை", "நீண்ட பயணங்கள்", "ஒவ்வொரு வழியிலும், வழியில் உள்ள மிகச் சிக்கனமான நிலையம்", "சாலைப் பெயரின் நிறம்"),
        "te" to listOf("ఇంధన స్టాప్‌ను సూచించు", "దూర ప్రయాణాలు", "ప్రతి మార్గంలో, దారిలో అత్యంత చవకైన బంక్", "రోడ్డు పేరు రంగు"),
        "ko" to listOf("주유 경유지 제안", "장거리 이동", "모든 경로에서 가는 길의 가장 경제적인 주유소를 제안합니다", "도로 이름 색상"),
        "ca" to listOf("Suggereix una parada per posar benzina", "Viatges llargs", "La benzinera més avantatjosa del camí, a totes les rutes", "Color del nom de la via"),
        "mk" to listOf("Предложи застанување за гориво", "Долги патувања", "Најповолната пумпа по пат, на секоја рута", "Боја на името на патот"),
        "sq" to listOf("Sugjero një ndalesë për karburant", "Udhëtime të gjata", "Pika më e leverdishme gjatë rrugës, në çdo itinerar", "Ngjyra e emrit të rrugës"),
    )
}
