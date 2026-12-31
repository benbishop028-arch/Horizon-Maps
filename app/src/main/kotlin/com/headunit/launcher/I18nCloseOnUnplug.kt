package com.headunit.launcher

/**
 * Hand-written (not made by tr/genlang.py, so a regenerate won't lose them): Settings › Android Auto › Close the app when Android
 * Auto disconnects. Order: the switch, its explanation.
 */
internal object I18nCloseOnUnplug {
    private val keys = listOf(
        "Close the app when Android Auto disconnects",
        "When the phone disconnects from the car, by cable or wireless, Horizon Nav on the phone closes too and any trip on the phone ends"
    )

    private val t: Map<String, List<String>> get() = mapOf(
        "nl" to listOf("App sluiten als Android Auto de verbinding verbreekt", "Als de telefoon de verbinding met de auto verbreekt, via kabel of draadloos, sluit Horizon Nav op de telefoon ook en stopt een rit op de telefoon"),
        "de" to listOf("App schließen, wenn Android Auto getrennt wird", "Wenn das Handy die Verbindung zum Auto trennt, per Kabel oder kabellos, schließt sich Horizon Nav auch auf dem Handy und eine Fahrt auf dem Handy endet"),
        "fr" to listOf("Fermer l'appli quand Android Auto se déconnecte", "Quand le téléphone se déconnecte de la voiture, par câble ou sans fil, Horizon Nav se ferme aussi sur le téléphone et tout trajet en cours s'y arrête"),
        "es" to listOf("Cerrar la app cuando Android Auto se desconecte", "Cuando el teléfono se desconecta del coche, por cable o inalámbrico, Horizon Nav también se cierra en el teléfono y termina cualquier viaje en él"),
        "esar" to listOf("Cerrar la app cuando Android Auto se desconecte", "Cuando el teléfono se desconecta del auto, por cable o inalámbrico, Horizon Nav también se cierra en el teléfono y termina cualquier viaje en él"),
        "esmx" to listOf("Cerrar la app cuando Android Auto se desconecte", "Cuando el teléfono se desconecta del auto, por cable o inalámbrico, Horizon Nav también se cierra en el teléfono y termina cualquier viaje en él"),
        "it" to listOf("Chiudi l'app quando Android Auto si disconnette", "Quando il telefono si disconnette dall'auto, via cavo o wireless, anche Horizon Nav sul telefono si chiude e l'eventuale viaggio sul telefono termina"),
        "pt" to listOf("Fechar a app quando o Android Auto se desligar", "Quando o telemóvel se desliga do carro, por cabo ou sem fios, o Horizon Nav também fecha no telemóvel e qualquer viagem no telemóvel termina"),
        "ptbr" to listOf("Fechar o app quando o Android Auto desconectar", "Quando o celular se desconecta do carro, por cabo ou sem fio, o Horizon Nav também fecha no celular e qualquer viagem no celular termina"),
        "pl" to listOf("Zamknij aplikację po rozłączeniu Android Auto", "Gdy telefon rozłączy się z samochodem, przewodowo lub bezprzewodowo, Horizon Nav na telefonie też się zamknie, a trasa na telefonie się zakończy"),
        "th" to listOf("ปิดแอปเมื่อ Android Auto ตัดการเชื่อมต่อ", "เมื่อโทรศัพท์ตัดการเชื่อมต่อกับรถ ไม่ว่าจะผ่านสายหรือไร้สาย Horizon Nav บนโทรศัพท์จะปิดด้วย และการเดินทางบนโทรศัพท์จะสิ้นสุด"),
        "ja" to listOf("Android Auto の接続が切れたらアプリを閉じる", "スマホと車の接続が切れると（ケーブルでもワイヤレスでも）、スマホの Horizon Nav も閉じ、スマホでの案内も終了します"),
        "id" to listOf("Tutup aplikasi saat Android Auto terputus", "Saat ponsel terputus dari mobil, lewat kabel atau nirkabel, Horizon Nav di ponsel juga ditutup dan perjalanan di ponsel berakhir"),
        "bg" to listOf("Затваряне на приложението при прекъсване на Android Auto", "Когато телефонът прекъсне връзката с колата, с кабел или безжично, Horizon Nav на телефона също се затваря и пътуването на телефона приключва"),
        "sl" to listOf("Zapri aplikacijo, ko se Android Auto prekine", "Ko se telefon odklopi od avtomobila, prek kabla ali brezžično, se zapre tudi Horizon Nav na telefonu in vožnja na telefonu se konča"),
        "ro" to listOf("Închide aplicația când Android Auto se deconectează", "Când telefonul se deconectează de la mașină, prin cablu sau wireless, Horizon Nav se închide și pe telefon, iar orice traseu de pe telefon se încheie"),
        "eu" to listOf("Itxi aplikazioa Android Auto deskonektatzean", "Telefonoa autotik deskonektatzen denean, kable bidez edo hari gabe, telefonoko Horizon Nav ere itxi egiten da eta telefonoko bidaia amaitzen da"),
        "zh" to listOf("Android Auto 中斷連線時關閉應用程式", "手機與車輛中斷連線時（有線或無線），手機上的 Horizon Nav 也會關閉，手機上的行程隨之結束"),
        "zhhk" to listOf("Android Auto 中斷連線時關閉應用程式", "手機與車輛中斷連線時（有線或無線），手機上的 Horizon Nav 亦會關閉，手機上的行程隨之結束"),
        "zhs" to listOf("Android Auto 断开连接时关闭应用", "手机与车辆断开连接时（有线或无线），手机上的 Horizon Nav 也会关闭，手机上的行程随之结束"),
        "el" to listOf("Κλείσιμο της εφαρμογής όταν αποσυνδέεται το Android Auto", "Όταν το τηλέφωνο αποσυνδέεται από το αυτοκίνητο, με καλώδιο ή ασύρματα, το Horizon Nav κλείνει και στο τηλέφωνο και κάθε διαδρομή στο τηλέφωνο τερματίζεται"),
        "cs" to listOf("Zavřít aplikaci po odpojení Android Auto", "Když se telefon odpojí od auta, kabelem nebo bezdrátově, zavře se i Horizon Nav v telefonu a jízda v telefonu skončí"),
        "fi" to listOf("Sulje sovellus, kun Android Auto katkeaa", "Kun puhelimen yhteys autoon katkeaa, johdolla tai langattomasti, puhelimen Horizon Nav sulkeutuu myös ja puhelimen matka päättyy"),
        "sk" to listOf("Zavrieť aplikáciu po odpojení Android Auto", "Keď sa telefón odpojí od auta, káblom alebo bezdrôtovo, zavrie sa aj Horizon Nav v telefóne a jazda v telefóne sa skončí"),
        "da" to listOf("Luk appen, når Android Auto afbrydes", "Når telefonen afbrydes fra bilen, via kabel eller trådløst, lukker Horizon Nav også på telefonen, og en tur på telefonen slutter"),
        "hr" to listOf("Zatvori aplikaciju kad se Android Auto odspoji", "Kad se telefon odspoji od automobila, kabelom ili bežično, Horizon Nav na telefonu se također zatvara i vožnja na telefonu završava"),
        "bs" to listOf("Zatvori aplikaciju kad se Android Auto odspoji", "Kad se telefon odspoji od automobila, kablom ili bežično, Horizon Nav na telefonu se također zatvara i vožnja na telefonu završava"),
        "sr" to listOf("Zatvori aplikaciju kad se Android Auto isključi", "Kad se telefon isključi iz automobila, kablom ili bežično, Horizon Nav na telefonu se takođe zatvara i vožnja na telefonu se završava"),
        "ms" to listOf("Tutup apl apabila Android Auto terputus", "Apabila telefon terputus daripada kereta, melalui kabel atau tanpa wayar, Horizon Nav pada telefon juga ditutup dan perjalanan pada telefon tamat"),
        "hu" to listOf("Az alkalmazás bezárása, ha az Android Auto leválik", "Ha a telefon kapcsolata megszakad az autóval, kábelen vagy vezeték nélkül, a telefonon is bezárul a Horizon Nav, és a telefonon futó út véget ér"),
        "tr" to listOf("Android Auto bağlantısı kesilince uygulamayı kapat", "Telefonun araçla bağlantısı kesildiğinde, kabloyla ya da kablosuz, telefondaki Horizon Nav da kapanır ve telefondaki yolculuk sona erer"),
        "ar" to listOf("إغلاق التطبيق عند فصل Android Auto", "عند انقطاع اتصال الهاتف بالسيارة، سلكيًا أو لاسلكيًا، يُغلق Horizon Nav على الهاتف أيضًا وتنتهي أي رحلة على الهاتف"),
        "he" to listOf("סגירת האפליקציה כש-Android Auto מתנתק", "כשהטלפון מתנתק מהרכב, בכבל או באלחוט, Horizon Nav נסגרת גם בטלפון וכל נסיעה בטלפון מסתיימת"),
        "ur" to listOf("Android Auto منقطع ہونے پر ایپ بند کریں", "جب فون کا گاڑی سے رابطہ ختم ہو، کیبل سے یا وائرلیس، تو فون پر Horizon Nav بھی بند ہو جاتا ہے اور فون پر سفر ختم ہو جاتا ہے"),
        "sv" to listOf("Stäng appen när Android Auto kopplas från", "När telefonen kopplas från bilen, via kabel eller trådlöst, stängs Horizon Nav även på telefonen och en resa på telefonen avslutas"),
        "kn" to listOf("Android Auto ಸಂಪರ್ಕ ಕಡಿತಗೊಂಡಾಗ ಆ್ಯಪ್ ಮುಚ್ಚಿ", "ಫೋನ್ ಕಾರಿನಿಂದ ಸಂಪರ್ಕ ಕಡಿತಗೊಂಡಾಗ, ಕೇಬಲ್ ಅಥವಾ ವೈರ್‌ಲೆಸ್, ಫೋನ್‌ನಲ್ಲಿನ Horizon Nav ಕೂಡ ಮುಚ್ಚುತ್ತದೆ ಮತ್ತು ಫೋನ್‌ನಲ್ಲಿನ ಪ್ರಯಾಣ ಕೊನೆಗೊಳ್ಳುತ್ತದೆ"),
        "mr" to listOf("Android Auto डिस्कनेक्ट झाल्यावर ॲप बंद करा", "फोन गाडीपासून डिस्कनेक्ट झाल्यावर, केबलने किंवा वायरलेस, फोनवरील Horizon Nav देखील बंद होते आणि फोनवरील प्रवास संपतो"),
        "nb" to listOf("Lukk appen når Android Auto kobles fra", "Når telefonen kobles fra bilen, med kabel eller trådløst, lukkes Horizon Nav også på telefonen, og en tur på telefonen avsluttes"),
        "ru" to listOf("Закрывать приложение при отключении Android Auto", "Когда телефон отключается от автомобиля, по кабелю или без проводов, Horizon Nav на телефоне тоже закрывается и поездка на телефоне завершается"),
        "uk" to listOf("Закривати застосунок після відключення Android Auto", "Коли телефон від'єднується від автомобіля, кабелем чи бездротово, Horizon Nav на телефоні теж закривається і поїздка на телефоні завершується"),
        "vi" to listOf("Đóng ứng dụng khi Android Auto ngắt kết nối", "Khi điện thoại ngắt kết nối với xe, qua cáp hoặc không dây, Horizon Nav trên điện thoại cũng đóng và mọi chuyến đi trên điện thoại sẽ kết thúc"),
        "ml" to listOf("Android Auto വിച്ഛേദിക്കുമ്പോൾ ആപ്പ് അടയ്ക്കുക", "ഫോൺ കാറിൽ നിന്ന് വിച്ഛേദിക്കപ്പെടുമ്പോൾ, കേബിളിലൂടെയോ വയർലെസ്സായോ, ഫോണിലെ Horizon Nav-ഉം അടയും, ഫോണിലെ യാത്ര അവസാനിക്കും"),
        "ta" to listOf("Android Auto துண்டிக்கப்படும்போது ஆப்பை மூடு", "தொலைபேசி காரிலிருந்து துண்டிக்கப்படும்போது, கேபிள் அல்லது வயர்லெஸ், தொலைபேசியில் உள்ள Horizon Nav-உம் மூடப்படும், தொலைபேசியில் உள்ள பயணம் முடியும்"),
        "te" to listOf("Android Auto డిస్‌కనెక్ట్ అయినప్పుడు యాప్‌ను మూసివేయి", "ఫోన్ కారు నుండి డిస్‌కనెక్ట్ అయినప్పుడు, కేబుల్ ద్వారా లేదా వైర్‌లెస్‌గా, ఫోన్‌లోని Horizon Nav కూడా మూసుకుంటుంది, ఫోన్‌లోని ప్రయాణం ముగుస్తుంది"),
        "ko" to listOf("Android Auto 연결이 끊기면 앱 닫기", "휴대전화와 차의 연결이 끊기면(유선이든 무선이든) 휴대전화의 Horizon Nav도 닫히고 휴대전화의 경로 안내가 끝납니다"),
        "ca" to listOf("Tanca l'app quan Android Auto es desconnecti", "Quan el telèfon es desconnecta del cotxe, per cable o sense fil, Horizon Nav també es tanca al telèfon i qualsevol trajecte al telèfon s'acaba"),
        "mk" to listOf("Затвори ја апликацијата кога Android Auto ќе се исклучи", "Кога телефонот ќе се исклучи од автомобилот, со кабел или безжично, Horizon Nav на телефонот исто така се затвора и патувањето на телефонот завршува"),
        "sq" to listOf("Mbyll aplikacionin kur shkëputet Android Auto", "Kur telefoni shkëputet nga makina, me kabllo ose pa tel, mbyllet edhe Horizon Nav në telefon dhe çdo udhëtim në telefon përfundon"),
        "gl" to listOf("Pechar a app ao desconectarse Android Auto", "Cando o teléfono se desconecta do coche, por cable ou sen fíos, Horizon Nav péchase tamén no teléfono e remata calquera viaxe nel"),
        "lt" to listOf("Uždaryti programą atsijungus „Android Auto“", "Telefonui atsijungus nuo automobilio, laidu ar belaidžiu ryšiu, telefone užsidaro ir „Horizon Nav“, o kelionė telefone baigiama"),
        "fil" to listOf("Isara ang app kapag nadiskonekta ang Android Auto", "Kapag nadiskonekta ang telepono sa kotse, sa kable o wireless, magsasara rin ang Horizon Nav sa telepono at matatapos ang anumang biyahe rito"),
    )

    fun rows(code: String): List<Pair<String, String>> = t[code]?.let { keys.zip(it) } ?: emptyList()
}
