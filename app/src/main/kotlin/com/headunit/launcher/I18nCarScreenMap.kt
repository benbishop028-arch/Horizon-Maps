package com.headunit.launcher

/** The phone's message while Android Auto shows the map. Each language: the 2 strings of [en]. */
internal object I18nCarScreenMap {
    private val en: List<String> = listOf(
        "The map is on the car screen",
        "Your route and guidance carry on here, and the phone saves its battery",
    )

    private val t: Map<String, List<String>> get() = mapOf(
        "nl" to listOf("De kaart staat op het autoscherm", "Je route en begeleiding gaan hier gewoon door, en de telefoon spaart zijn batterij"),
        "de" to listOf("Die Karte ist auf dem Autobildschirm", "Route und Zielführung laufen hier weiter, und das Handy schont seinen Akku"),
        "fr" to listOf("La carte est sur l'écran de la voiture", "Votre itinéraire et le guidage continuent ici, et le téléphone économise sa batterie"),
        "es" to listOf("El mapa está en la pantalla del coche", "Tu ruta y la guía siguen aquí, y el teléfono ahorra batería"),
        "esar" to listOf("El mapa está en la pantalla del auto", "Tu ruta y la guía siguen acá, y el teléfono ahorra batería"),
        "esmx" to listOf("El mapa está en la pantalla del auto", "Tu ruta y la guía siguen aquí, y el teléfono ahorra batería"),
        "it" to listOf("La mappa è sullo schermo dell'auto", "Il percorso e la guida continuano qui, e il telefono risparmia batteria"),
        "pt" to listOf("O mapa está no ecrã do carro", "O seu percurso e a orientação continuam aqui, e o telemóvel poupa bateria"),
        "ptbr" to listOf("O mapa está na tela do carro", "Sua rota e a orientação continuam aqui, e o celular economiza bateria"),
        "pl" to listOf("Mapa jest na ekranie samochodu", "Trasa i prowadzenie działają tu dalej, a telefon oszczędza baterię"),
        "th" to listOf("แผนที่แสดงอยู่บนหน้าจอรถ", "เส้นทางและการนำทางยังทำงานต่อที่นี่ และโทรศัพท์ช่วยประหยัดแบตเตอรี่"),
        "ja" to listOf("地図は車の画面に表示されています", "ルートと案内はここで続き、スマホはバッテリーを節約します"),
        "id" to listOf("Peta ada di layar mobil", "Rute dan panduan tetap berjalan di sini, dan ponsel menghemat baterai"),
        "bg" to listOf("Картата е на екрана в колата", "Маршрутът и указанията продължават тук, а телефонът пести батерията си"),
        "sl" to listOf("Zemljevid je na zaslonu avtomobila", "Pot in navodila se tukaj nadaljujejo, telefon pa varčuje z baterijo"),
        "ro" to listOf("Harta este pe ecranul mașinii", "Traseul și ghidarea continuă aici, iar telefonul economisește bateria"),
        "eu" to listOf("Mapa autoaren pantailan dago", "Ibilbideak eta gidaritzak hemen jarraitzen dute, eta telefonoak bateria aurrezten du"),
        "zh" to listOf("地圖顯示在車輛螢幕上", "路線和導航會在這裡繼續，手機也能省電"),
        "zhhk" to listOf("地圖顯示喺汽車螢幕上", "路線同導航會喺呢度繼續，手機亦都可以慳電"),
        "zhs" to listOf("地图显示在车机屏幕上", "路线和导航会在这里继续，手机也能省电"),
        "el" to listOf("Ο χάρτης είναι στην οθόνη του αυτοκινήτου", "Η διαδρομή και η καθοδήγηση συνεχίζονται εδώ, και το τηλέφωνο εξοικονομεί μπαταρία"),
        "cs" to listOf("Mapa je na obrazovce auta", "Trasa a navigace tu pokračují dál a telefon šetří baterii"),
        "fi" to listOf("Kartta näkyy auton näytöllä", "Reitti ja opastus jatkuvat täällä, ja puhelin säästää akkuaan"),
        "sk" to listOf("Mapa je na obrazovke auta", "Trasa a navigácia tu pokračujú ďalej a telefón šetrí batériu"),
        "da" to listOf("Kortet vises på bilens skærm", "Din rute og vejledning fortsætter her, og telefonen sparer på batteriet"),
        "hr" to listOf("Karta je na zaslonu automobila", "Ruta i navođenje nastavljaju se ovdje, a telefon štedi bateriju"),
        "bs" to listOf("Mapa je na ekranu automobila", "Ruta i navođenje se nastavljaju ovdje, a telefon štedi bateriju"),
        "sr" to listOf("Мапа је на екрану аутомобила", "Рута и навођење се настављају овде, а телефон штеди батерију"),
        "mk" to listOf("Картата е на екранот во автомобилот", "Маршрутата и упатствата продолжуваат тука, а телефонот штеди батерија"),
        "sq" to listOf("Harta është në ekranin e makinës", "Itinerari dhe udhëzimet vazhdojnë këtu, dhe telefoni kursen baterinë"),
        "ms" to listOf("Peta dipaparkan pada skrin kereta", "Laluan dan panduan anda diteruskan di sini, dan telefon menjimatkan bateri"),
        "hu" to listOf("A térkép az autó képernyőjén látható", "Az útvonal és a navigáció itt folytatódik, a telefon pedig kíméli az akkumulátort"),
        "tr" to listOf("Harita araç ekranında", "Rotanız ve yönlendirme burada devam ediyor, telefon da pilden tasarruf ediyor"),
        "ar" to listOf("الخريطة معروضة على شاشة السيارة", "يستمر مسارك والإرشاد هنا، ويوفّر الهاتف البطارية"),
        "he" to listOf("המפה מוצגת במסך הרכב", "המסלול וההנחיות ממשיכים כאן, והטלפון חוסך בסוללה"),
        "ur" to listOf("نقشہ گاڑی کی اسکرین پر ہے", "آپ کا راستہ اور رہنمائی یہاں جاری رہتی ہے، اور فون بیٹری بچاتا ہے"),
        "sv" to listOf("Kartan visas på bilens skärm", "Din rutt och vägledning fortsätter här, och telefonen sparar batteri"),
        "nb" to listOf("Kartet vises på bilskjermen", "Ruten og veiledningen fortsetter her, og telefonen sparer batteri"),
        "kn" to listOf("ನಕ್ಷೆ ಕಾರಿನ ಪರದೆಯಲ್ಲಿದೆ", "ನಿಮ್ಮ ಮಾರ್ಗ ಮತ್ತು ಮಾರ್ಗದರ್ಶನ ಇಲ್ಲಿ ಮುಂದುವರಿಯುತ್ತದೆ, ಮತ್ತು ಫೋನ್ ಬ್ಯಾಟರಿ ಉಳಿಸುತ್ತದೆ"),
        "mr" to listOf("नकाशा कारच्या स्क्रीनवर आहे", "तुमचा मार्ग आणि मार्गदर्शन इथे सुरू राहते, आणि फोन बॅटरी वाचवतो"),
        "ru" to listOf("Карта показана на экране автомобиля", "Маршрут и подсказки продолжаются здесь, а телефон экономит батарею"),
        "uk" to listOf("Мапа показана на екрані авто", "Маршрут і підказки тривають тут, а телефон заощаджує батарею"),
        "vi" to listOf("Bản đồ đang hiển thị trên màn hình xe", "Lộ trình và chỉ dẫn vẫn tiếp tục ở đây, và điện thoại tiết kiệm pin"),
        "ml" to listOf("മാപ്പ് കാറിന്റെ സ്ക്രീനിലാണ്", "നിങ്ങളുടെ റൂട്ടും മാർഗനിർദ്ദേശവും ഇവിടെ തുടരും, ഫോൺ ബാറ്ററി ലാഭിക്കും"),
        "ta" to listOf("வரைபடம் காரின் திரையில் உள்ளது", "உங்கள் வழியும் வழிகாட்டலும் இங்கே தொடரும், தொலைபேசி பேட்டரியைச் சேமிக்கும்"),
        "te" to listOf("మ్యాప్ కారు స్క్రీన్‌పై ఉంది", "మీ మార్గం మరియు మార్గదర్శనం ఇక్కడ కొనసాగుతాయి, ఫోన్ బ్యాటరీని ఆదా చేస్తుంది"),
        "ko" to listOf("지도는 차량 화면에 표시됩니다", "경로와 안내는 여기서 계속되며, 휴대폰은 배터리를 아낍니다"),
        "ca" to listOf("El mapa és a la pantalla del cotxe", "La ruta i les indicacions continuen aquí, i el telèfon estalvia bateria"),
    )

    fun rows(code: String): List<Pair<String, String>> {
        val x = t[code] ?: return emptyList()
        return en.zip(x)
    }
}
