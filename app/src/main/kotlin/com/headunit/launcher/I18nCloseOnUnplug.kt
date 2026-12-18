package com.headunit.launcher

/**
 * Hand-written (not made by tr/genlang.py, so a regenerate won't lose them): Settings › Android Auto › Close the app when Android
 * Auto disconnects. Order: the switch, its explanation.
 */
internal object I18nCloseOnUnplug {
    private val keys = listOf(
        "Close the app when Android Auto disconnects",
        "When you unplug from the car, Horizon Nav on the phone closes too and any trip on the phone ends"
    )

    private val t: Map<String, List<String>> get() = mapOf(
        "nl" to listOf("App sluiten als Android Auto de verbinding verbreekt", "Als je de telefoon loskoppelt van de auto, sluit Horizon Nav op de telefoon ook en stopt een rit op de telefoon"),
        "de" to listOf("App schließen, wenn Android Auto getrennt wird", "Wenn du das Handy vom Auto trennst, schließt sich Horizon Nav auch auf dem Handy und eine Fahrt auf dem Handy endet"),
        "fr" to listOf("Fermer l'appli quand Android Auto se déconnecte", "Quand vous débranchez le téléphone de la voiture, Horizon Nav se ferme aussi sur le téléphone et tout trajet en cours s'y arrête"),
        "es" to listOf("Cerrar la app cuando Android Auto se desconecte", "Al desconectar el teléfono del coche, Horizon Nav también se cierra en el teléfono y termina cualquier viaje en él"),
        "esar" to listOf("Cerrar la app cuando Android Auto se desconecte", "Al desconectar el teléfono del auto, Horizon Nav también se cierra en el teléfono y termina cualquier viaje en él"),
        "esmx" to listOf("Cerrar la app cuando Android Auto se desconecte", "Al desconectar el teléfono del auto, Horizon Nav también se cierra en el teléfono y termina cualquier viaje en él"),
        "it" to listOf("Chiudi l'app quando Android Auto si disconnette", "Quando scolleghi il telefono dall'auto, anche Horizon Nav sul telefono si chiude e l'eventuale viaggio sul telefono termina"),
        "pt" to listOf("Fechar a app quando o Android Auto se desligar", "Quando desliga o telemóvel do carro, o Horizon Nav também fecha no telemóvel e qualquer viagem no telemóvel termina"),
        "ptbr" to listOf("Fechar o app quando o Android Auto desconectar", "Quando você desconecta o celular do carro, o Horizon Nav também fecha no celular e qualquer viagem no celular termina"),
        "pl" to listOf("Zamknij aplikację po rozłączeniu Android Auto", "Po odłączeniu telefonu od samochodu Horizon Nav na telefonie też się zamknie, a trasa na telefonie się zakończy"),
        "th" to listOf("ปิดแอปเมื่อ Android Auto ตัดการเชื่อมต่อ", "เมื่อถอดโทรศัพท์ออกจากรถ Horizon Nav บนโทรศัพท์จะปิดด้วย และการเดินทางบนโทรศัพท์จะสิ้นสุด"),
        "ja" to listOf("Android Auto の接続が切れたらアプリを閉じる", "車から外すと、スマホの Horizon Nav も閉じ、スマホでの案内も終了します"),
        "id" to listOf("Tutup aplikasi saat Android Auto terputus", "Saat ponsel dilepas dari mobil, Horizon Nav di ponsel juga ditutup dan perjalanan di ponsel berakhir"),
        "bg" to listOf("Затваряне на приложението при прекъсване на Android Auto", "Когато откачите телефона от колата, Horizon Nav на телефона също се затваря и пътуването на телефона приключва"),
        "sl" to listOf("Zapri aplikacijo, ko se Android Auto prekine", "Ko telefon odklopite iz avtomobila, se zapre tudi Horizon Nav na telefonu in vožnja na telefonu se konča"),
        "ro" to listOf("Închide aplicația când Android Auto se deconectează", "Când deconectezi telefonul de la mașină, Horizon Nav se închide și pe telefon, iar orice traseu de pe telefon se încheie"),
        "eu" to listOf("Itxi aplikazioa Android Auto deskonektatzean", "Telefonoa autotik deskonektatzean, telefonoko Horizon Nav ere itxi egiten da eta telefonoko bidaia amaitzen da"),
        "zh" to listOf("Android Auto 中斷連線時關閉應用程式", "手機與車輛中斷連線時，手機上的 Horizon Nav 也會關閉，手機上的行程隨之結束"),
        "zhhk" to listOf("Android Auto 中斷連線時關閉應用程式", "手機與車輛中斷連線時，手機上的 Horizon Nav 亦會關閉，手機上的行程隨之結束"),
        "zhs" to listOf("Android Auto 断开连接时关闭应用", "手机与车辆断开连接时，手机上的 Horizon Nav 也会关闭，手机上的行程随之结束"),
        "el" to listOf("Κλείσιμο της εφαρμογής όταν αποσυνδέεται το Android Auto", "Όταν αποσυνδέετε το τηλέφωνο από το αυτοκίνητο, το Horizon Nav κλείνει και στο τηλέφωνο και κάθε διαδρομή στο τηλέφωνο τερματίζεται"),
        "cs" to listOf("Zavřít aplikaci po odpojení Android Auto", "Po odpojení telefonu od auta se zavře i Horizon Nav v telefonu a jízda v telefonu skončí"),
        "fi" to listOf("Sulje sovellus, kun Android Auto katkeaa", "Kun irrotat puhelimen autosta, puhelimen Horizon Nav sulkeutuu myös ja puhelimen matka päättyy"),
        "sk" to listOf("Zavrieť aplikáciu po odpojení Android Auto", "Po odpojení telefónu od auta sa zavrie aj Horizon Nav v telefóne a jazda v telefóne sa skončí"),
        "da" to listOf("Luk appen, når Android Auto afbrydes", "Når du kobler telefonen fra bilen, lukker Horizon Nav også på telefonen, og en tur på telefonen slutter"),
        "hr" to listOf("Zatvori aplikaciju kad se Android Auto odspoji", "Kad odspojite telefon od automobila, Horizon Nav na telefonu se također zatvara i vožnja na telefonu završava"),
        "bs" to listOf("Zatvori aplikaciju kad se Android Auto odspoji", "Kad odspojite telefon od automobila, Horizon Nav na telefonu se također zatvara i vožnja na telefonu završava"),
        "sr" to listOf("Zatvori aplikaciju kad se Android Auto isključi", "Kad isključite telefon iz automobila, Horizon Nav na telefonu se takođe zatvara i vožnja na telefonu se završava"),
        "ms" to listOf("Tutup apl apabila Android Auto terputus", "Apabila telefon dicabut daripada kereta, Horizon Nav pada telefon juga ditutup dan perjalanan pada telefon tamat"),
        "hu" to listOf("Az alkalmazás bezárása, ha az Android Auto leválik", "Ha leválasztod a telefont az autóról, a telefonon is bezárul a Horizon Nav, és a telefonon futó út véget ér"),
        "tr" to listOf("Android Auto bağlantısı kesilince uygulamayı kapat", "Telefonu araçtan ayırdığınızda telefondaki Horizon Nav da kapanır ve telefondaki yolculuk sona erer"),
        "ar" to listOf("إغلاق التطبيق عند فصل Android Auto", "عند فصل الهاتف عن السيارة، يُغلق Horizon Nav على الهاتف أيضًا وتنتهي أي رحلة على الهاتف"),
        "he" to listOf("סגירת האפליקציה כש-Android Auto מתנתק", "כשמנתקים את הטלפון מהרכב, Horizon Nav נסגרת גם בטלפון וכל נסיעה בטלפון מסתיימת"),
        "ur" to listOf("Android Auto منقطع ہونے پر ایپ بند کریں", "جب آپ فون کو گاڑی سے الگ کریں تو فون پر Horizon Nav بھی بند ہو جاتا ہے اور فون پر سفر ختم ہو جاتا ہے"),
        "sv" to listOf("Stäng appen när Android Auto kopplas från", "När du kopplar bort telefonen från bilen stängs Horizon Nav även på telefonen och en resa på telefonen avslutas"),
        "kn" to listOf("Android Auto ಸಂಪರ್ಕ ಕಡಿತಗೊಂಡಾಗ ಆ್ಯಪ್ ಮುಚ್ಚಿ", "ಕಾರಿನಿಂದ ಫೋನ್ ತೆಗೆದಾಗ ಫೋನ್‌ನಲ್ಲಿನ Horizon Nav ಕೂಡ ಮುಚ್ಚುತ್ತದೆ ಮತ್ತು ಫೋನ್‌ನಲ್ಲಿನ ಪ್ರಯಾಣ ಕೊನೆಗೊಳ್ಳುತ್ತದೆ"),
        "mr" to listOf("Android Auto डिस्कनेक्ट झाल्यावर ॲप बंद करा", "गाडीपासून फोन काढल्यावर फोनवरील Horizon Nav देखील बंद होते आणि फोनवरील प्रवास संपतो"),
        "nb" to listOf("Lukk appen når Android Auto kobles fra", "Når du kobler telefonen fra bilen, lukkes Horizon Nav også på telefonen, og en tur på telefonen avsluttes"),
        "ru" to listOf("Закрывать приложение при отключении Android Auto", "Когда вы отключаете телефон от автомобиля, Horizon Nav на телефоне тоже закрывается и поездка на телефоне завершается"),
        "uk" to listOf("Закривати застосунок після відключення Android Auto", "Коли ви від'єднуєте телефон від автомобіля, Horizon Nav на телефоні теж закривається і поїздка на телефоні завершується"),
        "vi" to listOf("Đóng ứng dụng khi Android Auto ngắt kết nối", "Khi bạn rút điện thoại khỏi xe, Horizon Nav trên điện thoại cũng đóng và mọi chuyến đi trên điện thoại sẽ kết thúc"),
        "ml" to listOf("Android Auto വിച്ഛേദിക്കുമ്പോൾ ആപ്പ് അടയ്ക്കുക", "കാറിൽ നിന്ന് ഫോൺ വേർപെടുത്തുമ്പോൾ ഫോണിലെ Horizon Nav-ഉം അടയും, ഫോണിലെ യാത്ര അവസാനിക്കും"),
        "ta" to listOf("Android Auto துண்டிக்கப்படும்போது ஆப்பை மூடு", "காரிலிருந்து தொலைபேசியைத் துண்டிக்கும்போது தொலைபேசியில் உள்ள Horizon Nav-உம் மூடப்படும், தொலைபேசியில் உள்ள பயணம் முடியும்"),
        "te" to listOf("Android Auto డిస్‌కనెక్ట్ అయినప్పుడు యాప్‌ను మూసివేయి", "కారు నుండి ఫోన్‌ను తీసివేసినప్పుడు ఫోన్‌లోని Horizon Nav కూడా మూసుకుంటుంది, ఫోన్‌లోని ప్రయాణం ముగుస్తుంది"),
        "ko" to listOf("Android Auto 연결이 끊기면 앱 닫기", "차에서 휴대전화를 분리하면 휴대전화의 Horizon Nav도 닫히고 휴대전화의 경로 안내가 끝납니다"),
        "ca" to listOf("Tanca l'app quan Android Auto es desconnecti", "Quan desconnectes el telèfon del cotxe, Horizon Nav també es tanca al telèfon i qualsevol trajecte al telèfon s'acaba"),
        "mk" to listOf("Затвори ја апликацијата кога Android Auto ќе се исклучи", "Кога ќе го исклучите телефонот од автомобилот, Horizon Nav на телефонот исто така се затвора и патувањето на телефонот завршува"),
    )

    fun rows(code: String): List<Pair<String, String>> = t[code]?.let { keys.zip(it) } ?: emptyList()
}
