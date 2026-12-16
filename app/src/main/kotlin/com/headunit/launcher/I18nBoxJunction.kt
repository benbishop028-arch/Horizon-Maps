package com.headunit.launcher

/** Hand-written (not made by tr/genlang.py, so a regenerate won't lose them): the Stop signs setting now also covers yellow box junctions (#603). */
internal object I18nBoxJunction {
    private const val KEY = "STOP and Give Way signs and yellow box junctions on your route shown on the map; a short chime before STOP signs (where OpenStreetMap has them)"

    private val t: Map<String, String> get() = mapOf(
        "nl" to "STOP- en voorrangsborden en gele kruispuntvakken op je route op de kaart; een korte toon vóór STOP-borden (waar OpenStreetMap ze heeft)",
        "de" to "STOP- und Vorfahrt-gewähren-Schilder sowie gelbe Kreuzungsfelder auf deiner Route auf der Karte; ein kurzer Ton vor STOP-Schildern (wo OpenStreetMap sie hat)",
        "fr" to "Panneaux STOP et Cédez le passage et cases jaunes de carrefour sur votre itinéraire, affichés sur la carte ; un court signal avant les STOP (là où OpenStreetMap les connaît)",
        "es" to "Señales de STOP y Ceda el paso y cuadrículas amarillas de cruce en tu ruta, en el mapa; un aviso corto antes de los STOP (donde OpenStreetMap los tiene)",
        "esar" to "Carteles de PARE y Ceda el paso y cuadrículas amarillas de cruce en tu ruta, en el mapa; un aviso corto antes de los PARE (donde OpenStreetMap los tiene)",
        "esmx" to "Señales de ALTO y Ceda el paso y cuadrículas amarillas de cruce en tu ruta, en el mapa; un aviso corto antes de los ALTO (donde OpenStreetMap los tiene)",
        "it" to "Segnali di STOP e Dare precedenza e riquadri gialli d'incrocio sul percorso, mostrati sulla mappa; un breve suono prima degli STOP (dove OpenStreetMap li ha)",
        "pt" to "Sinais de STOP e Cedência de passagem e quadrículas amarelas de cruzamento no percurso, no mapa; um aviso curto antes dos STOP (onde o OpenStreetMap os tem)",
        "ptbr" to "Placas de PARE e Dê a preferência e quadriculados amarelos de cruzamento na sua rota, no mapa; um aviso curto antes das placas PARE (onde o OpenStreetMap as tem)",
        "pl" to "Znaki STOP i Ustąp pierwszeństwa oraz żółte kratki na skrzyżowaniach na trasie, na mapie; krótki dźwięk przed znakami STOP (tam, gdzie ma je OpenStreetMap)",
        "th" to "ป้ายหยุดและป้ายให้ทาง และตารางเหลืองห้ามหยุดที่ทางแยกบนเส้นทาง แสดงบนแผนที่ มีเสียงสั้นๆ ก่อนป้ายหยุด (ที่ OpenStreetMap มีข้อมูล)",
        "ja" to "ルート上の一時停止・譲れ標識と黄色の格子状交差点マークを地図に表示。一時停止の前に短い音（OpenStreetMap にある場所）",
        "id" to "Rambu STOP dan Beri Jalan serta kotak kuning persimpangan di rute Anda, ditampilkan di peta; bunyi singkat sebelum rambu STOP (jika ada di OpenStreetMap)",
        "bg" to "Знаци STOP и Пропусни и жълти решетки на кръстовища по маршрута, на картата; кратък сигнал преди знаците STOP (където ги има в OpenStreetMap)",
        "sl" to "Znaki STOP in Križišče s prednostno cesto ter rumena polja v križiščih na poti, prikazani na zemljevidu; kratek zvok pred znaki STOP (kjer jih ima OpenStreetMap)",
        "ro" to "Indicatoare STOP și Cedează trecerea și careuri galbene de intersecție pe traseu, pe hartă; un sunet scurt înainte de STOP (unde OpenStreetMap le are)",
        "eu" to "STOP eta Bidea eman seinaleak eta bidegurutzeetako lauki horiak zure ibilbidean, mapan; soinu labur bat STOP seinaleen aurretik (OpenStreetMap-ek dituen tokietan)",
        "zh" to "路線上的停車再開與讓路標誌及黃色網格路口，顯示在地圖上；停車標誌前有短促提示音（OpenStreetMap 有資料處）",
        "zhhk" to "路線上的停車與讓路標誌及黃色方格路口，顯示喺地圖上；停車標誌前有短促提示音（OpenStreetMap 有資料嘅地方）",
        "zhs" to "路线上的停车与让行标志及黄色网格路口，显示在地图上；停车标志前有短促提示音（OpenStreetMap 有数据处）",
        "el" to "Πινακίδες STOP και Παραχώρησης προτεραιότητας και κίτρινα κουτιά διασταύρωσης στη διαδρομή, στον χάρτη· σύντομος ήχος πριν από τα STOP (όπου τα έχει το OpenStreetMap)",
        "cs" to "Značky STOP a Dej přednost a žluté mřížky na křižovatkách na trase, zobrazené na mapě; krátký tón před značkami STOP (kde je OpenStreetMap má)",
        "fi" to "STOP- ja väistämisvelvollisuusmerkit sekä keltaiset risteysruudut reitilläsi kartalla; lyhyt äänimerkki ennen STOP-merkkejä (missä OpenStreetMapissa niitä on)",
        "sk" to "Značky STOP a Daj prednosť v jazde a žlté mriežky na križovatkách na trase, zobrazené na mape; krátky tón pred značkami STOP (kde ich má OpenStreetMap)",
        "da" to "STOP- og vigepligtsskilte og gule krydsfelter på din rute vist på kortet; en kort tone før STOP-skilte (hvor OpenStreetMap har dem)",
        "hr" to "Znakovi STOP i Raskrižje s cestom s prednošću prolaska te žuta polja na raskrižjima na ruti, na karti; kratak zvuk prije znakova STOP (gdje ih ima OpenStreetMap)",
        "bs" to "Znakovi STOP i Ukrštanje s putem s prednošću prolaza te žuta polja na raskrsnicama na ruti, na mapi; kratak zvuk prije znakova STOP (gdje ih ima OpenStreetMap)",
        "sr" to "Znakovi STOP i Ukrštanje sa putem s pravom prvenstva i žuta polja na raskrsnicama na ruti, na mapi; kratak zvuk pre znakova STOP (gde ih ima OpenStreetMap)",
        "ms" to "Papan tanda BERHENTI dan Beri Laluan serta petak kuning simpang di laluan anda, ditunjukkan pada peta; bunyi pendek sebelum papan tanda BERHENTI (jika ada dalam OpenStreetMap)",
        "hu" to "STOP és Elsőbbségadás kötelező táblák, valamint sárga kereszteződési rácsok az útvonaladon a térképen; rövid hangjelzés a STOP táblák előtt (ahol az OpenStreetMap ismeri őket)",
        "tr" to "Rotanızdaki DUR ve Yol ver levhaları ile sarı kavşak kutuları haritada; DUR levhalarından önce kısa bir ses (OpenStreetMap'te olduğu yerlerde)",
        "ar" to "إشارات قف وأعطِ الأولوية ومربعات التقاطع الصفراء على مسارك تظهر على الخريطة؛ نغمة قصيرة قبل إشارات قف (حيث تتوفر في OpenStreetMap)",
        "he" to "תמרורי עצור ותן זכות קדימה ומשבצות צהובות בצמתים במסלול שלך, על המפה; צליל קצר לפני תמרורי עצור (היכן שהם קיימים ב-OpenStreetMap)",
        "ur" to "آپ کے راستے پر رکیں اور راستہ دیں کے نشان اور چوراہوں کے پیلے خانے نقشے پر؛ رکیں کے نشان سے پہلے ایک مختصر آواز (جہاں OpenStreetMap میں ہوں)",
        "sv" to "STOPP- och väjningspliktsskyltar samt gula korsningsrutor på din rutt visas på kartan; en kort ton före STOPP-skyltar (där OpenStreetMap har dem)",
        "kn" to "ನಿಮ್ಮ ಮಾರ್ಗದಲ್ಲಿನ ನಿಲ್ಲಿಸಿ ಮತ್ತು ದಾರಿ ಕೊಡಿ ಫಲಕಗಳು ಹಾಗೂ ಹಳದಿ ಬಾಕ್ಸ್ ಜಂಕ್ಷನ್‌ಗಳು ನಕ್ಷೆಯಲ್ಲಿ; ನಿಲ್ಲಿಸಿ ಫಲಕಗಳ ಮೊದಲು ಸಣ್ಣ ಸದ್ದು (OpenStreetMap ನಲ್ಲಿ ಇರುವಲ್ಲಿ)",
        "mr" to "तुमच्या मार्गावरील थांबा आणि मार्ग द्या फलक व पिवळे बॉक्स जंक्शन नकाशावर; थांबा फलकांपूर्वी छोटा आवाज (जिथे OpenStreetMap मध्ये आहेत)",
        "nb" to "STOPP- og vikepliktskilt og gule kryssfelt på ruten din vist på kartet; en kort tone før STOPP-skilt (der OpenStreetMap har dem)",
        "ru" to "Знаки STOP и «Уступите дорогу» и жёлтые вафельные разметки перекрёстков на маршруте, на карте; короткий сигнал перед знаками STOP (где они есть в OpenStreetMap)",
        "uk" to "Знаки STOP і «Дати дорогу» та жовті вафельні розмітки перехресть на маршруті, на мапі; короткий сигнал перед знаками STOP (де вони є в OpenStreetMap)",
        "vi" to "Biển DỪNG LẠI, biển Nhường đường và ô vàng cấm dừng tại giao lộ trên tuyến đường, hiển thị trên bản đồ; tiếng báo ngắn trước biển DỪNG LẠI (nơi OpenStreetMap có dữ liệu)",
        "ml" to "നിങ്ങളുടെ റൂട്ടിലെ നിർത്തുക, വഴി നൽകുക ബോർഡുകളും മഞ്ഞ ബോക്സ് ജംക്ഷനുകളും മാപ്പിൽ; നിർത്തുക ബോർഡുകൾക്ക് മുമ്പ് ചെറിയ ശബ്ദം (OpenStreetMap-ൽ ഉള്ളിടത്ത്)",
        "ta" to "உங்கள் வழியில் உள்ள நில், வழிவிடு பலகைகள் மற்றும் மஞ்சள் பெட்டிச் சந்திப்புகள் வரைபடத்தில்; நில் பலகைகளுக்கு முன் சிறு ஒலி (OpenStreetMap இல் உள்ள இடங்களில்)",
        "te" to "మీ మార్గంలోని ఆపు, దారి ఇవ్వు బోర్డులు మరియు పసుపు బాక్స్ జంక్షన్‌లు మ్యాప్‌లో; ఆపు బోర్డుల ముందు చిన్న శబ్దం (OpenStreetMap లో ఉన్నచోట)",
        "ko" to "경로 위의 정지·양보 표지와 노란색 교차로 정차 금지 구역을 지도에 표시; 정지 표지 전에 짧은 알림음(OpenStreetMap에 있는 곳)",
        "ca" to "Senyals de STOP i Cediu el pas i quadrícules grogues de cruïlla a la teva ruta, al mapa; un so curt abans dels STOP (on OpenStreetMap els té)",
    )

    fun rows(code: String): List<Pair<String, String>> = t[code]?.let { listOf(KEY to it) } ?: emptyList()
}
