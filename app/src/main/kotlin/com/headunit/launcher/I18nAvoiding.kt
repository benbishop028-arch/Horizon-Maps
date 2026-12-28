package com.headunit.launcher

/** The words for the note that a route keeps off motorways, and for the roads to avoid in the setup. */
internal object I18nAvoiding {
    private val KEYS = listOf("Avoiding motorways", "Use motorways", "Roads to avoid")

    fun rows(code: String): List<Pair<String, String>> = WORDS[code]?.let { KEYS.zip(it) }.orEmpty()

    private val WORDS = mapOf(
        "nl" to listOf("Snelwegen worden vermeden", "Snelwegen gebruiken", "Wegen om te vermijden"),
        "de" to listOf("Autobahnen werden gemieden", "Autobahnen nutzen", "Diese Straßen meiden"),
        "fr" to listOf("Autoroutes évitées", "Prendre les autoroutes", "Routes à éviter"),
        "es" to listOf("Evitando autopistas", "Usar autopistas", "Vías que evitar"),
        "esar" to listOf("Evitando autopistas", "Usar autopistas", "Rutas a evitar"),
        "esmx" to listOf("Evitando autopistas", "Usar autopistas", "Vías que evitar"),
        "it" to listOf("Autostrade evitate", "Usa le autostrade", "Strade da evitare"),
        "pt" to listOf("A evitar autoestradas", "Usar autoestradas", "Estradas a evitar"),
        "ptbr" to listOf("Evitando rodovias", "Usar rodovias", "Vias a evitar"),
        "pl" to listOf("Trasa omija autostrady", "Jedź autostradami", "Drogi do omijania"),
        "th" to listOf("กำลังเลี่ยงทางด่วน", "ใช้ทางด่วน", "ถนนที่ต้องการเลี่ยง"),
        "ja" to listOf("高速道路を避けています", "高速道路を使う", "避ける道路"),
        "id" to listOf("Menghindari jalan tol", "Gunakan jalan tol", "Jalan yang dihindari"),
        "bg" to listOf("Магистралите се избягват", "Използвай магистрали", "Пътища за избягване"),
        "sl" to listOf("Izogibanje avtocestam", "Uporabi avtoceste", "Ceste, ki se jim izogneš"),
        "ro" to listOf("Se evită autostrăzile", "Folosește autostrăzile", "Drumuri de evitat"),
        "eu" to listOf("Autobideak saihesten", "Erabili autobideak", "Saihestu beharreko errepideak"),
        "zh" to listOf("正在避開高速公路", "走高速公路", "要避開的道路"),
        "zhhk" to listOf("正在避開高速公路", "使用高速公路", "要避開的道路"),
        "zhs" to listOf("正在避开高速公路", "走高速公路", "要避开的道路"),
        "el" to listOf("Αποφεύγονται οι αυτοκινητόδρομοι", "Χρήση", "Δρόμοι προς αποφυγή"),
        "cs" to listOf("Trasa se vyhýbá dálnicím", "Použít dálnice", "Kterým silnicím se vyhnout"),
        "fi" to listOf("Moottoriteitä vältetään", "Käytä moottoriteitä", "Vältettävät tiet"),
        "sk" to listOf("Trasa sa vyhýba diaľniciam", "Použiť diaľnice", "Ktorým cestám sa vyhnúť"),
        "da" to listOf("Undgår motorveje", "Brug motorveje", "Veje, der skal undgås"),
        "hr" to listOf("Autoceste se izbjegavaju", "Koristi autoceste", "Ceste koje treba izbjegavati"),
        "bs" to listOf("Autoputevi se izbjegavaju", "Koristi autoputeve", "Putevi koje treba izbjegavati"),
        "sr" to listOf("Избегавају се аутопутеви", "Користи аутопутеве", "Путеви које треба избегавати"),
        "ms" to listOf("Mengelak lebuh raya", "Guna lebuh raya", "Jalan untuk dielakkan"),
        "hu" to listOf("Autópályák elkerülve", "Használat", "Elkerülendő utak"),
        "tr" to listOf("Otoyollardan kaçınılıyor", "Otoyolları kullan", "Kaçınılacak yollar"),
        "ar" to listOf("يتم تجنب الطرق السريعة", "استخدام الطرق السريعة", "طرق يجب تجنبها"),
        "he" to listOf("נמנעים מכבישים מהירים", "שימוש בכבישים מהירים", "כבישים להימנע מהם"),
        "ur" to listOf("موٹر ویز سے بچا جا رہا ہے", "موٹر ویز استعمال کریں", "جن سڑکوں سے بچنا ہے"),
        "sv" to listOf("Undviker motorvägar", "Använd motorvägar", "Vägar att undvika"),
        "kn" to listOf("ಹೆದ್ದಾರಿಗಳನ್ನು ತಪ್ಪಿಸಲಾಗುತ್ತಿದೆ", "ಬಳಸಿ", "ತಪ್ಪಿಸಬೇಕಾದ ರಸ್ತೆಗಳು"),
        "mr" to listOf("महामार्ग टाळत आहे", "महामार्ग वापरा", "टाळायचे रस्ते"),
        "nb" to listOf("Unngår motorveier", "Bruk motorveier", "Veier å unngå"),
        "ru" to listOf("Без автомагистралей", "Разрешить", "Каких дорог избегать"),
        "uk" to listOf("Без автомагістралей", "Дозволити", "Яких доріг уникати"),
        "vi" to listOf("Đang tránh đường cao tốc", "Đi đường cao tốc", "Đường cần tránh"),
        "ml" to listOf("മോട്ടോർവേകൾ ഒഴിവാക്കുന്നു", "ഉപയോഗിക്കുക", "ഒഴിവാക്കേണ്ട റോഡുകൾ"),
        "ta" to listOf("நெடுஞ்சாலை தவிர்க்கப்படுகிறது", "பயன்படுத்து", "தவிர்க்க வேண்டிய சாலைகள்"),
        "te" to listOf("మోటార్‌వేలను తప్పిస్తోంది", "వాడండి", "తప్పించాల్సిన రోడ్లు"),
        "ko" to listOf("고속도로를 피하는 중", "고속도로 이용", "피할 도로"),
        "ca" to listOf("S'eviten les autopistes", "Fes servir autopistes", "Vies per evitar"),
        "mk" to listOf("Се избегнуваат автопати", "Користи автопати", "Патишта за избегнување"),
        "sq" to listOf("Po shmangen autostradat", "Përdor autostradat", "Rrugë për t'u shmangur"),
    )
}
