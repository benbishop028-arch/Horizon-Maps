package com.headunit.launcher

/** The note under Settings > Fuel > Efficiency: the battery estimate allows for speed, cold and hills, and learns your car. */
internal object I18nEvLearn {
    private val en: List<String> = listOf(
        "Your usual mixed driving in mild weather. The app allows for speed, cold and hills, and on Android Auto it learns your car from its battery level, if the car shares it and car data is allowed",
    )

    private val t: Map<String, List<String>> get() = mapOf(
        "nl" to listOf("Je gebruikelijke rijstijl bij mild weer. De app houdt rekening met snelheid, kou en heuvels, en leert via Android Auto je auto kennen aan de hand van het accupercentage, als de auto dat deelt en autogegevens zijn toegestaan"),
        "de" to listOf("Dein üblicher Verbrauch bei mildem Wetter. Die App berücksichtigt Tempo, Kälte und Steigungen und lernt über Android Auto dein Auto aus dem Akkustand kennen, wenn das Auto ihn teilt und Fahrzeugdaten erlaubt sind"),
        "fr" to listOf("Votre conduite habituelle par temps doux. L'appli tient compte de la vitesse, du froid et du dénivelé, et sur Android Auto elle apprend votre voiture grâce au niveau de batterie, si la voiture le partage et si les données du véhicule sont autorisées"),
        "es" to listOf("Tu conducción habitual con buen tiempo. La app tiene en cuenta la velocidad, el frío y las pendientes, y con Android Auto aprende cómo es tu coche a partir del nivel de batería, si el coche lo comparte y se permiten los datos del coche"),
        "it" to listOf("La tua guida abituale con clima mite. L'app tiene conto di velocità, freddo e pendenze e, con Android Auto, impara com'è la tua auto dal livello della batteria, se l'auto lo condivide e i dati dell'auto sono consentiti"),
        "pt" to listOf("A sua condução habitual com tempo ameno. A app tem em conta a velocidade, o frio e as subidas e, com o Android Auto, aprende como é o seu carro a partir do nível da bateria, se o carro o partilhar e os dados do carro forem permitidos"),
        "ptbr" to listOf("Sua direção habitual com clima ameno. O app considera velocidade, frio e subidas e, com o Android Auto, aprende como é o seu carro pelo nível da bateria, se o carro compartilhar e os dados do carro estiverem permitidos"),
        "pl" to listOf("Twoja zwykła jazda przy łagodnej pogodzie. Aplikacja uwzględnia prędkość, zimno i wzniesienia, a z Android Auto uczy się Twojego auta na podstawie poziomu baterii, jeśli auto go udostępnia i dane auta są dozwolone"),
        "th" to listOf("การขับขี่ปกติของคุณในอากาศไม่รุนแรง แอปจะคำนึงถึงความเร็ว อากาศหนาว และทางลาดชัน และเมื่อใช้ Android Auto จะเรียนรู้รถของคุณจากระดับแบตเตอรี่ หากรถแชร์ข้อมูลนี้และอนุญาตข้อมูลรถ"),
        "ja" to listOf("穏やかな天候での普段の走行。アプリは速度・寒さ・坂道を考慮し、Android Auto では、車がバッテリー残量を共有し車のデータが許可されていれば、それをもとにお使いの車を学習します"),
        "id" to listOf("Cara mengemudi biasa Anda saat cuaca sedang. Aplikasi memperhitungkan kecepatan, dingin, dan tanjakan, dan dengan Android Auto aplikasi mempelajari mobil Anda dari level baterainya, jika mobil membagikannya dan data mobil diizinkan"),
        "bg" to listOf("Обичайното ви шофиране при умерено време. Приложението отчита скоростта, студа и наклоните, а с Android Auto се учи от нивото на батерията на колата ви, ако колата го споделя и данните на колата са разрешени"),
        "sl" to listOf("Vaša običajna vožnja v blagem vremenu. Aplikacija upošteva hitrost, mraz in vzpone, z Android Auto pa se uči vašega avtomobila iz ravni baterije, če jo avtomobil deli in so podatki avtomobila dovoljeni"),
        "ro" to listOf("Condusul tău obișnuit pe vreme blândă. Aplicația ține cont de viteză, frig și pante, iar cu Android Auto învață cum e mașina ta din nivelul bateriei, dacă mașina îl transmite și datele mașinii sunt permise"),
        "eu" to listOf("Zure ohiko gidatzeko modua eguraldi epelean. Aplikazioak abiadura, hotza eta aldapak kontuan hartzen ditu, eta Android Autorekin zure autoa ikasten du bateria-mailatik, autoak partekatzen badu eta autoaren datuak baimenduta badaude"),
        "zh" to listOf("你平常在溫和天氣下的駕駛情況。應用程式會考慮速度、寒冷和坡度；使用 Android Auto 時，若車輛提供電量且已允許車輛資料，還會根據電量學習你的車輛"),
        "zhhk" to listOf("你平常喺溫和天氣下嘅駕駛情況。應用程式會考慮速度、寒冷同坡度；使用 Android Auto 時，如果車輛提供電量而且已允許車輛資料，仲會根據電量學習你部車"),
        "zhs" to listOf("你平时在温和天气下的驾驶情况。应用会考虑速度、寒冷和坡度；使用 Android Auto 时，如果汽车提供电量且已允许车辆数据，还会根据电量学习你的汽车"),
        "el" to listOf("Η συνηθισμένη οδήγησή σας με ήπιο καιρό. Η εφαρμογή λαμβάνει υπόψη την ταχύτητα, το κρύο και τις ανηφόρες και, με το Android Auto, μαθαίνει το αυτοκίνητό σας από το επίπεδο μπαταρίας, αν το αυτοκίνητο το μοιράζεται και επιτρέπονται τα δεδομένα του αυτοκινήτου"),
        "cs" to listOf("Vaše obvyklá jízda za mírného počasí. Aplikace bere v úvahu rychlost, chlad a kopce a s Android Auto se učí vaše auto podle stavu baterie, pokud ho auto sdílí a data auta jsou povolena"),
        "fi" to listOf("Tavallinen ajotapasi leudossa säässä. Sovellus ottaa huomioon nopeuden, kylmän ja mäet, ja Android Autolla se oppii autosi akun varaustasosta, jos auto jakaa sen ja auton tiedot on sallittu"),
        "sk" to listOf("Vaša bežná jazda za miernych poveternostných podmienok. Aplikácia berie do úvahy rýchlosť, chlad a kopce a s Android Auto sa učí vaše auto podľa stavu batérie, ak ho auto zdieľa a údaje auta sú povolené"),
        "da" to listOf("Din almindelige kørsel i mildt vejr. Appen tager højde for fart, kulde og bakker, og med Android Auto lærer den din bil at kende ud fra batteriniveauet, hvis bilen deler det, og bildata er tilladt"),
        "hr" to listOf("Vaša uobičajena vožnja po blagom vremenu. Aplikacija uzima u obzir brzinu, hladnoću i uspone, a s Android Autom uči vaš automobil prema razini baterije, ako je automobil dijeli i podaci automobila su dopušteni"),
        "bs" to listOf("Vaša uobičajena vožnja po blagom vremenu. Aplikacija uzima u obzir brzinu, hladnoću i uspone, a uz Android Auto uči vaš automobil prema nivou baterije, ako ga automobil dijeli i podaci o automobilu su dozvoljeni"),
        "sr" to listOf("Ваша уобичајена вожња по благом времену. Апликација узима у обзир брзину, хладноћу и успоне, а уз Android Auto учи ваш аутомобил према нивоу батерије, ако га аутомобил дели и подаци о аутомобилу су дозвољени"),
        "ms" to listOf("Pemanduan biasa anda dalam cuaca sederhana. Apl mengambil kira kelajuan, kesejukan dan bukit, dan dengan Android Auto ia mempelajari kereta anda daripada paras bateri, jika kereta berkongsinya dan data kereta dibenarkan"),
        "hu" to listOf("Szokásos vezetési stílusod enyhe időben. Az alkalmazás figyelembe veszi a sebességet, a hideget és az emelkedőket, Android Autóval pedig az akkumulátor töltöttségéből megtanulja az autódat, ha az autó megosztja és az autóadatok engedélyezettek"),
        "tr" to listOf("Ilıman havada alışılmış sürüşünüz. Uygulama hızı, soğuğu ve yokuşları hesaba katar; Android Auto ile araç pil seviyesini paylaşıyorsa ve araç verilerine izin verilmişse aracınızı pil seviyesinden öğrenir"),
        "ar" to listOf("قيادتك المعتادة في طقس معتدل. يأخذ التطبيق السرعة والبرد والمنحدرات في الحسبان، ومع Android Auto يتعلّم سيارتك من مستوى البطارية إذا شاركته السيارة وكانت بيانات السيارة مسموحًا بها"),
        "he" to listOf("הנהיגה הרגילה שלך במזג אוויר מתון. האפליקציה מתחשבת במהירות, בקור ובעליות, ועם Android Auto היא לומדת את הרכב שלך ממפלס הסוללה, אם הרכב משתף אותו ונתוני הרכב מאושרים"),
        "ur" to listOf("ہلکے موسم میں آپ کی معمول کی ڈرائیونگ۔ ایپ رفتار، سردی اور چڑھائی کا خیال رکھتی ہے، اور Android Auto کے ساتھ بیٹری کی سطح سے آپ کی گاڑی کو سیکھتی ہے، اگر گاڑی اسے شیئر کرے اور گاڑی کے ڈیٹا کی اجازت ہو"),
        "sv" to listOf("Din vanliga körning i milt väder. Appen tar hänsyn till fart, kyla och backar, och med Android Auto lär den sig din bil utifrån batterinivån, om bilen delar den och bildata är tillåtet"),
        "kn" to listOf("ಸೌಮ್ಯ ಹವಾಮಾನದಲ್ಲಿ ನಿಮ್ಮ ಸಾಮಾನ್ಯ ಚಾಲನೆ. ಆ್ಯಪ್ ವೇಗ, ಚಳಿ ಮತ್ತು ಏರುಗಳನ್ನು ಪರಿಗಣಿಸುತ್ತದೆ, ಮತ್ತು Android Auto ನಲ್ಲಿ ಕಾರು ಬ್ಯಾಟರಿ ಮಟ್ಟವನ್ನು ಹಂಚಿಕೊಂಡರೆ ಮತ್ತು ಕಾರಿನ ಡೇಟಾಗೆ ಅನುಮತಿ ಇದ್ದರೆ ಅದರಿಂದ ನಿಮ್ಮ ಕಾರನ್ನು ಕಲಿಯುತ್ತದೆ"),
        "mr" to listOf("सौम्य हवामानात तुमची नेहमीची ड्रायव्हिंग. अ‍ॅप वेग, थंडी आणि चढ-उतार लक्षात घेते, आणि Android Auto वर कारने बॅटरी पातळी शेअर केल्यास आणि कारच्या डेटाला परवानगी असल्यास त्यावरून तुमची कार शिकते"),
        "nb" to listOf("Din vanlige kjøring i mildt vær. Appen tar hensyn til fart, kulde og bakker, og med Android Auto lærer den bilen din å kjenne ut fra batterinivået, hvis bilen deler det og bildata er tillatt"),
        "ru" to listOf("Ваша обычная езда в мягкую погоду. Приложение учитывает скорость, холод и подъёмы, а с Android Auto узнаёт вашу машину по уровню заряда, если машина его передаёт и данные автомобиля разрешены"),
        "uk" to listOf("Ваша звичайна їзда за м'якої погоди. Застосунок враховує швидкість, холод і підйоми, а з Android Auto вивчає ваш автомобіль за рівнем заряду, якщо автомобіль його передає і дані автомобіля дозволено"),
        "vi" to listOf("Cách lái thông thường của bạn khi thời tiết ôn hòa. Ứng dụng tính đến tốc độ, thời tiết lạnh và dốc, và với Android Auto, ứng dụng học về xe của bạn từ mức pin nếu xe chia sẻ và dữ liệu xe được cho phép"),
        "ml" to listOf("മിതമായ കാലാവസ്ഥയിൽ നിങ്ങളുടെ സാധാരണ ഡ്രൈവിംഗ്. ആപ്പ് വേഗം, തണുപ്പ്, കയറ്റങ്ങൾ എന്നിവ പരിഗണിക്കുന്നു, Android Auto-യിൽ കാർ ബാറ്ററി നില പങ്കിടുകയും കാർ ഡാറ്റ അനുവദിക്കുകയും ചെയ്താൽ അതിൽ നിന്ന് നിങ്ങളുടെ കാറിനെ പഠിക്കുന്നു"),
        "ta" to listOf("மிதமான வானிலையில் உங்கள் வழக்கமான ஓட்டம். செயலி வேகம், குளிர் மற்றும் ஏற்றங்களைக் கணக்கில் கொள்கிறது; Android Auto-வில் கார் பேட்டரி அளவைப் பகிர்ந்து, கார் தரவுக்கு அனுமதி இருந்தால், அதிலிருந்து உங்கள் காரைக் கற்றுக்கொள்கிறது"),
        "te" to listOf("తేలికపాటి వాతావరణంలో మీ సాధారణ డ్రైవింగ్. యాప్ వేగం, చలి, ఎత్తులను పరిగణనలోకి తీసుకుంటుంది, మరియు Android Autoలో కారు బ్యాటరీ స్థాయిని పంచుకుని, కారు డేటాకు అనుమతి ఉంటే దాని నుండి మీ కారును నేర్చుకుంటుంది"),
        "ko" to listOf("온화한 날씨에서의 평소 주행. 앱은 속도, 추위, 언덕을 고려하며, Android Auto에서는 차량이 배터리 잔량을 공유하고 차량 데이터가 허용된 경우 이를 바탕으로 내 차를 학습합니다"),
        "ca" to listOf("La teva conducció habitual amb temps suau. L'aplicació té en compte la velocitat, el fred i els pendents i, amb Android Auto, aprèn com és el teu cotxe a partir del nivell de bateria, si el cotxe el comparteix i les dades del cotxe estan permeses"),
        "mk" to listOf("Вашето вообичаено возење по блага временска прилика. Апликацијата ги зема предвид брзината, студот и угорниците, а со Android Auto го учи вашиот автомобил според нивото на батеријата, ако автомобилот го споделува и податоците на автомобилот се дозволени"),
        "sq" to listOf("Vozitja juaj e zakonshme në mot të butë. Aplikacioni merr parasysh shpejtësinë, të ftohtin dhe pjerrësitë, dhe me Android Auto mëson makinën tuaj nga niveli i baterisë, nëse makina e ndan dhe të dhënat e makinës lejohen"),
        "esar" to listOf("Tu conducción habitual con buen tiempo. La app tiene en cuenta la velocidad, el frío y las pendientes, y con Android Auto aprende cómo es tu coche a partir del nivel de batería, si el coche lo comparte y se permiten los datos del coche"),
        "esmx" to listOf("Tu conducción habitual con buen tiempo. La app tiene en cuenta la velocidad, el frío y las pendientes, y con Android Auto aprende cómo es tu coche a partir del nivel de batería, si el coche lo comparte y se permiten los datos del coche"),
    )

    fun rows(code: String): List<Pair<String, String>> {
        val x = t[code] ?: return emptyList()
        return en.zip(x)
    }
}
