package com.headunit.launcher

/**
 * Hand-written (not made by tr/genlang.py, so a regenerate won't lose them): Settings › Turn & trip cards › Arriving › Close the app
 * when the car disconnects. Order: the switch, its explanation.
 */
internal object I18nCloseOnUnplug {
    private val keys = listOf(
        "Close the app when the car disconnects",
        "When the car's Bluetooth or Android Auto disconnects, Horizon Nav on the phone closes too and any trip ends"
    )

    private val t: Map<String, List<String>> get() = mapOf(
        "nl" to listOf("App sluiten als de auto de verbinding verbreekt", "Als de bluetooth van de auto of Android Auto de verbinding verbreekt, sluit Horizon Nav op de telefoon ook en stopt een rit"),
        "de" to listOf("App schließen, wenn das Auto getrennt wird", "Wenn das Bluetooth des Autos oder Android Auto getrennt wird, schließt sich Horizon Nav auch auf dem Handy und eine Fahrt endet"),
        "fr" to listOf("Fermer l'appli quand la voiture se déconnecte", "Quand le Bluetooth de la voiture ou Android Auto se déconnecte, Horizon Nav se ferme aussi sur le téléphone et tout trajet s'arrête"),
        "es" to listOf("Cerrar la app cuando el coche se desconecte", "Cuando el Bluetooth del coche o Android Auto se desconecta, Horizon Nav también se cierra en el teléfono y termina cualquier viaje"),
        "esar" to listOf("Cerrar la app cuando el auto se desconecte", "Cuando el Bluetooth del auto o Android Auto se desconecta, Horizon Nav también se cierra en el teléfono y termina cualquier viaje"),
        "esmx" to listOf("Cerrar la app cuando el auto se desconecte", "Cuando el Bluetooth del auto o Android Auto se desconecta, Horizon Nav también se cierra en el teléfono y termina cualquier viaje"),
        "it" to listOf("Chiudi l'app quando l'auto si disconnette", "Quando il Bluetooth dell'auto o Android Auto si disconnette, anche Horizon Nav sul telefono si chiude e l'eventuale viaggio termina"),
        "pt" to listOf("Fechar a app quando o carro se desligar", "Quando o Bluetooth do carro ou o Android Auto se desliga, o Horizon Nav também fecha no telemóvel e qualquer viagem termina"),
        "ptbr" to listOf("Fechar o app quando o carro desconectar", "Quando o Bluetooth do carro ou o Android Auto desconecta, o Horizon Nav também fecha no celular e qualquer viagem termina"),
        "pl" to listOf("Zamknij aplikację po rozłączeniu z samochodem", "Gdy Bluetooth samochodu lub Android Auto się rozłączy, Horizon Nav na telefonie też się zamknie, a trasa się zakończy"),
        "th" to listOf("ปิดแอปเมื่อรถตัดการเชื่อมต่อ", "เมื่อบลูทูธของรถหรือ Android Auto ตัดการเชื่อมต่อ Horizon Nav บนโทรศัพท์จะปิดด้วย และการเดินทางจะสิ้นสุด"),
        "ja" to listOf("車との接続が切れたらアプリを閉じる", "車のBluetoothまたはAndroid Autoの接続が切れると、スマホのHorizon Navも閉じ、案内も終了します"),
        "id" to listOf("Tutup aplikasi saat mobil terputus", "Saat Bluetooth mobil atau Android Auto terputus, Horizon Nav di ponsel juga ditutup dan perjalanan berakhir"),
        "bg" to listOf("Затваряне на приложението при прекъсване с колата", "Когато Bluetooth на колата или Android Auto прекъсне, Horizon Nav на телефона също се затваря и пътуването приключва"),
        "sl" to listOf("Zapri aplikacijo, ko se avtomobil odklopi", "Ko se Bluetooth avtomobila ali Android Auto prekine, se zapre tudi Horizon Nav na telefonu in vožnja se konča"),
        "ro" to listOf("Închide aplicația când mașina se deconectează", "Când Bluetooth-ul mașinii sau Android Auto se deconectează, Horizon Nav se închide și pe telefon, iar orice traseu se încheie"),
        "eu" to listOf("Itxi aplikazioa autoa deskonektatzean", "Autoaren Bluetootha edo Android Auto deskonektatzen denean, telefonoko Horizon Nav ere itxi egiten da eta bidaia amaitzen da"),
        "zh" to listOf("車輛中斷連線時關閉應用程式", "車輛藍牙或 Android Auto 中斷連線時，手機上的 Horizon Nav 也會關閉，行程隨之結束"),
        "zhhk" to listOf("車輛中斷連線時關閉應用程式", "車輛藍牙或 Android Auto 中斷連線時，手機上的 Horizon Nav 亦會關閉，行程隨之結束"),
        "zhs" to listOf("车辆断开连接时关闭应用", "车辆蓝牙或 Android Auto 断开连接时，手机上的 Horizon Nav 也会关闭，行程随之结束"),
        "el" to listOf("Κλείσιμο της εφαρμογής όταν αποσυνδέεται το αυτοκίνητο", "Όταν αποσυνδέεται το Bluetooth του αυτοκινήτου ή το Android Auto, το Horizon Nav κλείνει και στο τηλέφωνο και η διαδρομή τερματίζεται"),
        "cs" to listOf("Zavřít aplikaci po odpojení auta", "Když se odpojí Bluetooth auta nebo Android Auto, zavře se i Horizon Nav v telefonu a jízda skončí"),
        "fi" to listOf("Sulje sovellus, kun auton yhteys katkeaa", "Kun auton Bluetooth tai Android Auto katkeaa, puhelimen Horizon Nav sulkeutuu myös ja matka päättyy"),
        "sk" to listOf("Zavrieť aplikáciu po odpojení auta", "Keď sa odpojí Bluetooth auta alebo Android Auto, zavrie sa aj Horizon Nav v telefóne a jazda sa skončí"),
        "da" to listOf("Luk appen, når bilen afbrydes", "Når bilens Bluetooth eller Android Auto afbrydes, lukker Horizon Nav også på telefonen, og en tur slutter"),
        "hr" to listOf("Zatvori aplikaciju kad se automobil odspoji", "Kad se Bluetooth automobila ili Android Auto odspoji, Horizon Nav na telefonu se također zatvara i vožnja završava"),
        "bs" to listOf("Zatvori aplikaciju kad se automobil odspoji", "Kad se Bluetooth automobila ili Android Auto odspoji, Horizon Nav na telefonu se također zatvara i vožnja završava"),
        "sr" to listOf("Zatvori aplikaciju kad se automobil isključi", "Kad se Bluetooth automobila ili Android Auto isključi, Horizon Nav na telefonu se takođe zatvara i vožnja se završava"),
        "ms" to listOf("Tutup apl apabila kereta terputus", "Apabila Bluetooth kereta atau Android Auto terputus, Horizon Nav pada telefon juga ditutup dan perjalanan tamat"),
        "hu" to listOf("Az alkalmazás bezárása, ha az autó leválik", "Ha az autó Bluetooth-kapcsolata vagy az Android Auto megszakad, a telefonon is bezárul a Horizon Nav, és az út véget ér"),
        "tr" to listOf("Araç bağlantısı kesilince uygulamayı kapat", "Aracın Bluetooth'u veya Android Auto bağlantısı kesildiğinde telefondaki Horizon Nav da kapanır ve yolculuk sona erer"),
        "ar" to listOf("إغلاق التطبيق عند انقطاع اتصال السيارة", "عند انقطاع بلوتوث السيارة أو Android Auto، يُغلق Horizon Nav على الهاتف أيضًا وتنتهي أي رحلة"),
        "he" to listOf("סגירת האפליקציה כשהרכב מתנתק", "כשה-Bluetooth של הרכב או Android Auto מתנתקים, Horizon Nav נסגרת גם בטלפון וכל נסיעה מסתיימת"),
        "ur" to listOf("گاڑی منقطع ہونے پر ایپ بند کریں", "جب گاڑی کا بلوٹوتھ یا Android Auto منقطع ہو تو فون پر Horizon Nav بھی بند ہو جاتا ہے اور سفر ختم ہو جاتا ہے"),
        "sv" to listOf("Stäng appen när bilen kopplas från", "När bilens Bluetooth eller Android Auto kopplas från stängs Horizon Nav även på telefonen och en resa avslutas"),
        "kn" to listOf("ಕಾರು ಸಂಪರ್ಕ ಕಡಿತಗೊಂಡಾಗ ಆ್ಯಪ್ ಮುಚ್ಚಿ", "ಕಾರಿನ ಬ್ಲೂಟೂತ್ ಅಥವಾ Android Auto ಸಂಪರ್ಕ ಕಡಿತಗೊಂಡಾಗ ಫೋನ್‌ನಲ್ಲಿನ Horizon Nav ಕೂಡ ಮುಚ್ಚುತ್ತದೆ ಮತ್ತು ಪ್ರಯಾಣ ಕೊನೆಗೊಳ್ಳುತ್ತದೆ"),
        "mr" to listOf("गाडी डिस्कनेक्ट झाल्यावर ॲप बंद करा", "गाडीचे ब्लूटूथ किंवा Android Auto डिस्कनेक्ट झाल्यावर फोनवरील Horizon Nav देखील बंद होते आणि प्रवास संपतो"),
        "nb" to listOf("Lukk appen når bilen kobles fra", "Når bilens Bluetooth eller Android Auto kobles fra, lukkes Horizon Nav også på telefonen, og en tur avsluttes"),
        "ru" to listOf("Закрывать приложение при отключении от автомобиля", "Когда Bluetooth автомобиля или Android Auto отключается, Horizon Nav на телефоне тоже закрывается и поездка завершается"),
        "uk" to listOf("Закривати застосунок після відключення від автомобіля", "Коли Bluetooth автомобіля або Android Auto відключається, Horizon Nav на телефоні теж закривається і поїздка завершується"),
        "vi" to listOf("Đóng ứng dụng khi xe ngắt kết nối", "Khi Bluetooth của xe hoặc Android Auto ngắt kết nối, Horizon Nav trên điện thoại cũng đóng và chuyến đi kết thúc"),
        "ml" to listOf("കാർ വിച്ഛേദിക്കുമ്പോൾ ആപ്പ് അടയ്ക്കുക", "കാറിന്റെ ബ്ലൂടൂത്തോ Android Auto-യോ വിച്ഛേദിക്കുമ്പോൾ ഫോണിലെ Horizon Nav-ഉം അടയും, യാത്ര അവസാനിക്കും"),
        "ta" to listOf("கார் துண்டிக்கப்படும்போது ஆப்பை மூடு", "காரின் புளூடூத் அல்லது Android Auto துண்டிக்கப்படும்போது தொலைபேசியில் உள்ள Horizon Nav-உம் மூடப்படும், பயணம் முடியும்"),
        "te" to listOf("కారు డిస్‌కనెక్ట్ అయినప్పుడు యాప్‌ను మూసివేయి", "కారు బ్లూటూత్ లేదా Android Auto డిస్‌కనెక్ట్ అయినప్పుడు ఫోన్‌లోని Horizon Nav కూడా మూసుకుంటుంది, ప్రయాణం ముగుస్తుంది"),
        "ko" to listOf("차 연결이 끊기면 앱 닫기", "차의 블루투스나 Android Auto 연결이 끊기면 휴대전화의 Horizon Nav도 닫히고 경로 안내가 끝납니다"),
        "ca" to listOf("Tanca l'app quan el cotxe es desconnecti", "Quan el Bluetooth del cotxe o Android Auto es desconnecta, Horizon Nav també es tanca al telèfon i qualsevol trajecte s'acaba"),
        "mk" to listOf("Затвори ја апликацијата кога автомобилот ќе се исклучи", "Кога Bluetooth на автомобилот или Android Auto ќе се исклучи, Horizon Nav на телефонот исто така се затвора и патувањето завршува"),
        "sq" to listOf("Mbyll aplikacionin kur makina shkëputet", "Kur Bluetooth-i i makinës ose Android Auto shkëputet, Horizon Nav në telefon mbyllet gjithashtu dhe çdo udhëtim përfundon"),
        "gl" to listOf("Pechar a app cando o coche se desconecte", "Cando o Bluetooth do coche ou Android Auto se desconecta, Horizon Nav tamén se pecha no teléfono e remata calquera viaxe"),
        "lt" to listOf("Uždaryti programą, kai automobilis atsijungia", "Kai atsijungia automobilio Bluetooth arba Android Auto, telefone esanti Horizon Nav taip pat užsidaro ir kelionė baigiasi"),
        "fil" to listOf("Isara ang app kapag nadiskonekta ang kotse", "Kapag nadiskonekta ang Bluetooth ng kotse o ang Android Auto, magsasara rin ang Horizon Nav sa telepono at matatapos ang anumang biyahe"),
    )

    fun rows(code: String): List<Pair<String, String>> = t[code]?.let { keys.zip(it) } ?: emptyList()
}
