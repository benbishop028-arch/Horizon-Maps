package com.headunit.launcher

/** The setting for how far before a speed camera you are warned. */
internal object I18nCamDistance {
    private val KEYS = listOf("Camera warning distance", "How far before a speed camera you're warned. A bit sooner at high speed")

    fun rows(code: String): List<Pair<String, String>> = WORDS[code]?.let { KEYS.zip(it) }.orEmpty()

    private val WORDS = mapOf(
        "nl" to listOf("Flitswaarschuwing vanaf", "Kies op welke afstand je een flitswaarschuwing krijgt. Bij hogere snelheid krijg je de waarschuwing iets eerder."),
        "de" to listOf("Abstand der Blitzerwarnung", "Wie weit vor einem Blitzer du gewarnt wirst. Bei hohem Tempo etwas früher"),
        "fr" to listOf("Distance d'alerte radar", "À quelle distance d'un radar vous êtes averti. Un peu plus tôt à grande vitesse"),
        "es" to listOf("Distancia del aviso de radar", "A qué distancia de un radar se te avisa. Un poco antes a gran velocidad"),
        "esar" to listOf("Distancia del aviso de radar", "A qué distancia de un radar se te avisa. Un poco antes a alta velocidad"),
        "esmx" to listOf("Distancia del aviso de radar", "A qué distancia de un radar se te avisa. Un poco antes a alta velocidad"),
        "it" to listOf("Distanza avviso autovelox", "Quanto prima di un autovelox vieni avvisato. Un po' prima ad alta velocità"),
        "pt" to listOf("Distância do aviso de radar", "A que distância de um radar é avisado. Um pouco mais cedo a alta velocidade"),
        "ptbr" to listOf("Distância do aviso de radar", "A que distância de um radar você é avisado. Um pouco antes em alta velocidade"),
        "pl" to listOf("Odległość ostrzeżenia o fotoradarze", "Jak daleko przed fotoradarem pojawia się ostrzeżenie. Przy dużej prędkości nieco wcześniej"),
        "th" to listOf("ระยะเตือนกล้องจับความเร็ว", "เตือนก่อนถึงกล้องจับความเร็วไกลเท่าใด เร็วขึ้นเล็กน้อยเมื่อขับด้วยความเร็วสูง"),
        "ja" to listOf("速度取締りカメラの警告距離", "カメラのどのくらい手前で警告するか。高速走行時は少し早めです"),
        "id" to listOf("Jarak peringatan kamera", "Seberapa jauh sebelum kamera kecepatan Anda diperingatkan. Sedikit lebih awal saat melaju kencang"),
        "bg" to listOf("Разстояние за предупреждение за камера", "Колко преди камера за скорост получавате предупреждение. Малко по-рано при висока скорост"),
        "sl" to listOf("Razdalja opozorila na radar", "Kako daleč pred radarjem ste opozorjeni. Pri visoki hitrosti malo prej"),
        "ro" to listOf("Distanța avertizării radar", "Cu cât înainte de un radar ești avertizat. Puțin mai devreme la viteză mare"),
        "eu" to listOf("Radar-abisuaren distantzia", "Radar bat baino zenbat lehenago abisatzen zaizun. Abiadura handian apur bat lehenago"),
        "zh" to listOf("測速照相提醒距離", "在測速照相前多遠提醒您。高速行駛時會稍早一些"),
        "zhhk" to listOf("快相機提示距離", "在快相機前多遠提示你。高速行駛時會稍早一些"),
        "zhs" to listOf("测速摄像头提醒距离", "在测速摄像头前多远提醒您。高速行驶时会稍早一些"),
        "el" to listOf("Απόσταση προειδοποίησης κάμερας", "Πόσο πριν από μια κάμερα ταχύτητας ειδοποιείστε. Λίγο νωρίτερα σε μεγάλη ταχύτητα"),
        "cs" to listOf("Vzdálenost upozornění na radar", "Jak daleko před radarem budete upozorněni. Při vysoké rychlosti o něco dříve"),
        "fi" to listOf("Kameravaroituksen etäisyys", "Kuinka kaukana ennen nopeuskameraa sinua varoitetaan. Kovassa vauhdissa hieman aiemmin"),
        "sk" to listOf("Vzdialenosť upozornenia na radar", "Ako ďaleko pred radarom budete upozornení. Pri vysokej rýchlosti o niečo skôr"),
        "da" to listOf("Afstand for kameraadvarsel", "Hvor langt før et fartkamera du advares. Lidt tidligere ved høj fart"),
        "hr" to listOf("Udaljenost upozorenja na kameru", "Koliko prije kamere za brzinu dobivate upozorenje. Malo ranije pri velikoj brzini"),
        "bs" to listOf("Udaljenost upozorenja na kameru", "Koliko prije kamere za brzinu dobijate upozorenje. Malo ranije pri velikoj brzini"),
        "sr" to listOf("Udaljenost upozorenja na kameru", "Koliko pre kamere za brzinu dobijate upozorenje. Malo ranije pri velikoj brzini"),
        "ms" to listOf("Jarak amaran kamera", "Berapa jauh sebelum kamera laju anda diberi amaran. Lebih awal sedikit pada kelajuan tinggi"),
        "hu" to listOf("Traffipax-figyelmeztetés távolsága", "Milyen messze a traffipax előtt kapsz figyelmeztetést. Nagy sebességnél kicsit korábban"),
        "tr" to listOf("Kamera uyarı mesafesi", "Hız kamerasından ne kadar önce uyarılacağınız. Yüksek hızda biraz daha erken"),
        "ar" to listOf("مسافة التنبيه إلى الكاميرا", "كم تبعد كاميرا السرعة عند تنبيهك. أبكر قليلًا عند السرعة العالية"),
        "he" to listOf("מרחק ההתראה על מצלמה", "כמה לפני מצלמת מהירות תקבלו התראה. מעט מוקדם יותר במהירות גבוהה"),
        "ur" to listOf("کیمرے کی وارننگ کا فاصلہ", "اسپیڈ کیمرے سے کتنا پہلے آپ کو خبردار کیا جائے۔ تیز رفتار پر کچھ پہلے"),
        "sv" to listOf("Avstånd för kameravarning", "Hur långt före en fartkamera du varnas. Lite tidigare i hög fart"),
        "kn" to listOf("ಕ್ಯಾಮೆರಾ ಎಚ್ಚರಿಕೆಯ ದೂರ", "ವೇಗ ಕ್ಯಾಮೆರಾಗೆ ಎಷ್ಟು ಮೊದಲು ಎಚ್ಚರಿಸಬೇಕು. ಹೆಚ್ಚಿನ ವೇಗದಲ್ಲಿ ಸ್ವಲ್ಪ ಬೇಗ"),
        "mr" to listOf("कॅमेरा इशाऱ्याचे अंतर", "स्पीड कॅमेऱ्याच्या किती आधी इशारा मिळेल. जास्त वेगात थोडा लवकर"),
        "nb" to listOf("Avstand for kameravarsel", "Hvor langt før en fotoboks du varsles. Litt tidligere i høy fart"),
        "ru" to listOf("Расстояние предупреждения о камере", "За сколько до камеры скорости вас предупредят. На высокой скорости чуть раньше"),
        "uk" to listOf("Відстань попередження про камеру", "За скільки до камери швидкості вас попередять. На високій швидкості трохи раніше"),
        "vi" to listOf("Khoảng cách cảnh báo camera", "Cảnh báo trước camera tốc độ bao xa. Sớm hơn một chút khi chạy nhanh"),
        "ml" to listOf("ക്യാമറ മുന്നറിയിപ്പിന്റെ ദൂരം", "സ്പീഡ് ക്യാമറയ്ക്ക് എത്ര മുമ്പ് മുന്നറിയിപ്പ് നൽകണം. ഉയർന്ന വേഗതയിൽ അൽപ്പം നേരത്തെ"),
        "ta" to listOf("கேமரா எச்சரிக்கை தூரம்", "வேகக் கேமராவுக்கு எவ்வளவு முன்னால் எச்சரிக்க வேண்டும். அதிக வேகத்தில் சற்று முன்னதாக"),
        "te" to listOf("కెమెరా హెచ్చరిక దూరం", "స్పీడ్ కెమెరాకు ఎంత ముందు హెచ్చరించాలి. ఎక్కువ వేగంలో కొంచెం ముందుగా"),
        "ko" to listOf("카메라 경고 거리", "과속 카메라 얼마나 전에 경고할지 정합니다. 고속에서는 조금 더 일찍 경고합니다"),
        "ca" to listOf("Distància de l'avís de radar", "A quina distància d'un radar se t'avisa. Una mica abans a gran velocitat"),
        "mk" to listOf("Растојание за предупредување за камера", "Колку пред камера за брзина добивате предупредување. Малку порано при голема брзина"),
        "sq" to listOf("Largësia e paralajmërimit për radarin", "Sa larg para një radari paralajmëroheni. Pak më herët me shpejtësi të lartë"),
    )
}
