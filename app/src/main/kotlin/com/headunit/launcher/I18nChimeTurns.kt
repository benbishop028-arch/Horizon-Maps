package com.headunit.launcher

/** Words for the sound setting that chimes before turns instead of speaking (#839). */
internal object I18nChimeTurns {
    private val en = listOf("Chimes for turns", "A short chime before each turn. Warnings are still spoken")

    private val t: Map<String, List<String>> = mapOf(
        "nl" to listOf("Geluidje bij afslagen", "Een kort geluidje vóór elke afslag. Waarschuwingen worden nog uitgesproken"),
        "de" to listOf("Ton vor Abbiegungen", "Ein kurzer Ton vor jedem Abbiegen. Warnungen werden weiter angesagt"),
        "fr" to listOf("Carillon aux virages", "Un court carillon avant chaque virage. Les alertes restent parlées"),
        "es" to listOf("Tono en los giros", "Un tono corto antes de cada giro. Los avisos se siguen diciendo"),
        "esar" to listOf("Tono en los giros", "Un tono corto antes de cada giro. Las alertas se siguen diciendo"),
        "esmx" to listOf("Tono en las vueltas", "Un tono corto antes de cada vuelta. Las alertas se siguen diciendo"),
        "it" to listOf("Suono per le svolte", "Un breve suono prima di ogni svolta. Gli avvisi restano vocali"),
        "pt" to listOf("Toque nas viragens", "Um toque curto antes de cada viragem. Os avisos continuam a ser falados"),
        "ptbr" to listOf("Toque nas curvas", "Um toque curto antes de cada curva. Os alertas continuam falados"),
        "pl" to listOf("Sygnał przed skrętem", "Krótki sygnał przed każdym skrętem. Ostrzeżenia są nadal czytane"),
        "th" to listOf("เสียงเตือนก่อนเลี้ยว", "เสียงสั้น ๆ ก่อนเลี้ยวทุกครั้ง คำเตือนยังพูดตามปกติ"),
        "ja" to listOf("曲がり角はチャイム", "曲がる前に短いチャイムが鳴ります。警告は引き続き音声です"),
        "id" to listOf("Bunyi untuk belokan", "Bunyi pendek sebelum tiap belokan. Peringatan tetap diucapkan"),
        "bg" to listOf("Сигнал за завои", "Кратък сигнал преди всеки завой. Предупрежденията остават гласови"),
        "sl" to listOf("Zvok za zavoje", "Kratek zvok pred vsakim zavojem. Opozorila so še vedno govorjena"),
        "ro" to listOf("Sunet la viraje", "Un sunet scurt înaintea fiecărui viraj. Avertismentele sunt rostite în continuare"),
        "eu" to listOf("Tonua biraketetan", "Tonu labur bat biraketa bakoitzaren aurretik. Abisuak esan egiten dira oraindik"),
        "zh" to listOf("轉彎用提示音", "每次轉彎前播放短提示音。警告仍會語音播報"),
        "zhhk" to listOf("轉彎用提示音", "每次轉彎前播放短提示音。警告仍會以語音讀出"),
        "zhs" to listOf("转弯用提示音", "每次转弯前播放短提示音。警告仍会语音播报"),
        "el" to listOf("Ήχος στις στροφές", "Ένας σύντομος ήχος πριν από κάθε στροφή. Οι προειδοποιήσεις εκφωνούνται κανονικά"),
        "cs" to listOf("Tón před odbočením", "Krátký tón před každým odbočením. Varování se stále hlásí hlasem"),
        "fi" to listOf("Äänimerkki käännöksissä", "Lyhyt äänimerkki ennen jokaista käännöstä. Varoitukset puhutaan yhä"),
        "sk" to listOf("Tón pred odbočením", "Krátky tón pred každým odbočením. Upozornenia sa stále hlásia hlasom"),
        "da" to listOf("Lydsignal ved sving", "Et kort signal før hvert sving. Advarsler læses stadig op"),
        "hr" to listOf("Zvuk za skretanja", "Kratak zvuk prije svakog skretanja. Upozorenja se i dalje izgovaraju"),
        "bs" to listOf("Zvuk za skretanja", "Kratak zvuk prije svakog skretanja. Upozorenja se i dalje izgovaraju"),
        "sr" to listOf("Zvuk za skretanja", "Kratak zvuk pre svakog skretanja. Upozorenja se i dalje izgovaraju"),
        "ms" to listOf("Bunyi untuk selekoh", "Bunyi pendek sebelum setiap selekoh. Amaran masih disebut"),
        "hu" to listOf("Hangjelzés kanyaroknál", "Rövid hangjelzés minden kanyar előtt. A figyelmeztetéseket továbbra is bemondja"),
        "tr" to listOf("Dönüşlerde zil sesi", "Her dönüşten önce kısa bir ses. Uyarılar yine sesli söylenir"),
        "ar" to listOf("نغمة عند الانعطاف", "نغمة قصيرة قبل كل انعطاف. التحذيرات تبقى منطوقة"),
        "he" to listOf("צליל לפניות", "צליל קצר לפני כל פנייה. אזהרות עדיין נאמרות"),
        "ur" to listOf("موڑ پر گھنٹی", "ہر موڑ سے پہلے مختصر آواز۔ انتباہ اب بھی بولے جاتے ہیں"),
        "sv" to listOf("Ljudsignal vid svängar", "En kort signal före varje sväng. Varningar läses fortfarande upp"),
        "kn" to listOf("ತಿರುವುಗಳಿಗೆ ಚೈಮ್", "ಪ್ರತಿ ತಿರುವಿನ ಮೊದಲು ಸಣ್ಣ ಚೈಮ್. ಎಚ್ಚರಿಕೆಗಳನ್ನು ಇನ್ನೂ ಹೇಳಲಾಗುತ್ತದೆ"),
        "mr" to listOf("वळणांसाठी चाइम", "प्रत्येक वळणाआधी छोटा आवाज. इशारे अजूनही बोलून सांगितले जातात"),
        "nb" to listOf("Lydsignal ved svinger", "Et kort signal før hver sving. Advarsler leses fortsatt opp"),
        "ru" to listOf("Сигнал перед поворотом", "Короткий сигнал перед каждым поворотом. Предупреждения по-прежнему озвучиваются"),
        "uk" to listOf("Сигнал перед поворотом", "Короткий сигнал перед кожним поворотом. Попередження й далі озвучуються"),
        "vi" to listOf("Chuông báo khi rẽ", "Tiếng chuông ngắn trước mỗi lần rẽ. Cảnh báo vẫn được đọc"),
        "ml" to listOf("തിരിവുകൾക്ക് ചൈം", "ഓരോ തിരിവിനും മുമ്പ് ചെറിയ ശബ്ദം. മുന്നറിയിപ്പുകൾ ഇപ്പോഴും പറയും"),
        "ta" to listOf("திருப்பங்களுக்கு மணியொலி", "ஒவ்வொரு திருப்பத்திற்கு முன் சிறு ஒலி. எச்சரிக்கைகள் தொடர்ந்து பேசப்படும்"),
        "te" to listOf("మలుపులకు చైమ్", "ప్రతి మలుపు ముందు చిన్న శబ్దం. హెచ్చరికలు ఇంకా చెప్పబడతాయి"),
        "ko" to listOf("회전 시 알림음", "회전 전에 짧은 알림음이 납니다. 경고는 계속 음성으로 안내합니다"),
        "ca" to listOf("So als girs", "Un so curt abans de cada gir. Els avisos es continuen dient"),
        "mk" to listOf("Звук за свртувања", "Краток звук пред секое свртување. Предупредувањата и понатаму се изговараат"),
        "sq" to listOf("Sinjal për kthesat", "Një sinjal i shkurtër para çdo kthese. Paralajmërimet vazhdojnë të thuhen"),
    )

    fun rows(code: String): List<Pair<String, String>> = t[code]?.let { en.zip(it) } ?: emptyList()
}
