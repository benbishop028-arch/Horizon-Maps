package com.headunit.launcher

/**
 * Hand-written (not made by tr/genlang.py, so a regenerate won't lose them): Settings › Screen › App theme (Classic or Horizon).
 * Order: the setting, the old look's name, the explanation ("Horizon" is a name and stays as it is).
 */
internal object I18nAppTheme {
    private val keys = listOf(
        "App theme",
        "Classic",
        "Horizon: a blue turn card, square buttons, flat panels and a blue arrow, by day and by night"
    )

    private val t: Map<String, List<String>> = mapOf(
        "nl" to listOf("App-thema", "Klassiek", "Horizon: een blauwe afslagkaart, vierkante knoppen, vlakke panelen en een blauwe pijl, overdag en 's nachts"),
        "de" to listOf("App-Design", "Klassisch", "Horizon: blaue Abbiegekarte, eckige Tasten, flache Felder und ein blauer Pfeil, bei Tag und bei Nacht"),
        "fr" to listOf("Thème de l'appli", "Classique", "Horizon : carte de virage bleue, boutons carrés, panneaux plats et flèche bleue, de jour comme de nuit"),
        "es" to listOf("Tema de la app", "Clásico", "Horizon: tarjeta de giro azul, botones cuadrados, paneles planos y flecha azul, de día y de noche"),
        "esar" to listOf("Tema de la app", "Clásico", "Horizon: tarjeta de giro azul, botones cuadrados, paneles planos y flecha azul, de día y de noche"),
        "esmx" to listOf("Tema de la app", "Clásico", "Horizon: tarjeta de giro azul, botones cuadrados, paneles planos y flecha azul, de día y de noche"),
        "it" to listOf("Tema dell'app", "Classico", "Horizon: scheda di svolta blu, pulsanti quadrati, pannelli piatti e freccia blu, di giorno e di notte"),
        "pt" to listOf("Tema da app", "Clássico", "Horizon: cartão de viragem azul, botões quadrados, painéis planos e seta azul, de dia e de noite"),
        "ptbr" to listOf("Tema do app", "Clássico", "Horizon: cartão de conversão azul, botões quadrados, painéis planos e seta azul, de dia e de noite"),
        "pl" to listOf("Motyw aplikacji", "Klasyczny", "Horizon: niebieska karta skrętu, kwadratowe przyciski, płaskie panele i niebieska strzałka, w dzień i w nocy"),
        "th" to listOf("ธีมแอป", "คลาสสิก", "Horizon: การ์ดเลี้ยวสีน้ำเงิน ปุ่มสี่เหลี่ยม แผงเรียบ และลูกศรสีน้ำเงิน ทั้งกลางวันและกลางคืน"),
        "ja" to listOf("アプリのテーマ", "クラシック", "Horizon：青い曲がり角カード、四角いボタン、フラットなパネル、青い矢印（昼も夜も）"),
        "id" to listOf("Tema aplikasi", "Klasik", "Horizon: kartu belokan biru, tombol persegi, panel datar, dan panah biru, siang dan malam"),
        "bg" to listOf("Тема на приложението", "Класическа", "Horizon: синя карта за завой, квадратни бутони, плоски панели и синя стрелка, денем и нощем"),
        "sl" to listOf("Tema aplikacije", "Klasična", "Horizon: modra kartica zavoja, kvadratni gumbi, ploske plošče in modra puščica, podnevi in ponoči"),
        "ro" to listOf("Tema aplicației", "Clasică", "Horizon: card de viraj albastru, butoane pătrate, panouri plate și săgeată albastră, ziua și noaptea"),
        "eu" to listOf("Aplikazioaren gaia", "Klasikoa", "Horizon: biraketa-txartel urdina, botoi karratuak, panel lauak eta gezi urdina, egunez eta gauez"),
        "zh" to listOf("應用程式主題", "經典", "Horizon：藍色轉彎卡片、方形按鈕、平面面板和藍色箭頭，白天和夜晚皆適用"),
        "zhhk" to listOf("應用程式主題", "經典", "Horizon：藍色轉彎卡片、方形按鈕、平面面板和藍色箭頭，日夜皆適用"),
        "zhs" to listOf("应用主题", "经典", "Horizon：蓝色转弯卡片、方形按钮、平面面板和蓝色箭头，白天和夜晚都适用"),
        "el" to listOf("Θέμα εφαρμογής", "Κλασικό", "Horizon: μπλε κάρτα στροφής, τετράγωνα κουμπιά, επίπεδα πάνελ και μπλε βέλος, μέρα και νύχτα"),
        "cs" to listOf("Motiv aplikace", "Klasický", "Horizon: modrá karta odbočení, čtvercová tlačítka, ploché panely a modrá šipka, ve dne i v noci"),
        "fi" to listOf("Sovelluksen teema", "Klassinen", "Horizon: sininen käännöskortti, neliönmalliset painikkeet, litteät paneelit ja sininen nuoli, päivällä ja yöllä"),
        "sk" to listOf("Motív aplikácie", "Klasický", "Horizon: modrá karta odbočenia, štvorcové tlačidlá, ploché panely a modrá šípka, cez deň aj v noci"),
        "da" to listOf("App-tema", "Klassisk", "Horizon: blåt svingkort, firkantede knapper, flade paneler og en blå pil, dag og nat"),
        "hr" to listOf("Tema aplikacije", "Klasična", "Horizon: plava kartica skretanja, četvrtasti gumbi, ravne ploče i plava strelica, danju i noću"),
        "bs" to listOf("Tema aplikacije", "Klasična", "Horizon: plava kartica skretanja, četvrtasta dugmad, ravni paneli i plava strelica, danju i noću"),
        "sr" to listOf("Tema aplikacije", "Klasična", "Horizon: plava kartica skretanja, četvrtasta dugmad, ravni paneli i plava strelica, danju i noću"),
        "ms" to listOf("Tema aplikasi", "Klasik", "Horizon: kad belok biru, butang segi empat, panel rata dan anak panah biru, siang dan malam"),
        "hu" to listOf("Alkalmazás témája", "Klasszikus", "Horizon: kék kanyarkártya, szögletes gombok, sík panelek és kék nyíl, nappal és éjjel"),
        "tr" to listOf("Uygulama teması", "Klasik", "Horizon: mavi dönüş kartı, kare düğmeler, düz paneller ve mavi ok, gece ve gündüz"),
        "ar" to listOf("سمة التطبيق", "كلاسيكي", "Horizon: بطاقة انعطاف زرقاء وأزرار مربعة ولوحات مسطحة وسهم أزرق، نهارًا وليلًا"),
        "he" to listOf("ערכת נושא", "קלאסי", "Horizon: כרטיס פנייה כחול, כפתורים מרובעים, לוחות שטוחים וחץ כחול, ביום ובלילה"),
        "ur" to listOf("ایپ تھیم", "کلاسک", "Horizon: نیلا موڑ کارڈ، چوکور بٹن، سادہ پینل اور نیلا تیر، دن اور رات دونوں میں"),
        "sv" to listOf("Apptema", "Klassiskt", "Horizon: blått svängkort, fyrkantiga knappar, platta paneler och en blå pil, dag och natt"),
        "kn" to listOf("ಆ್ಯಪ್ ಥೀಮ್", "ಕ್ಲಾಸಿಕ್", "Horizon: ನೀಲಿ ತಿರುವು ಕಾರ್ಡ್, ಚೌಕ ಬಟನ್‌ಗಳು, ಸಮತಟ್ಟಾದ ಫಲಕಗಳು ಮತ್ತು ನೀಲಿ ಬಾಣ, ಹಗಲು ಮತ್ತು ರಾತ್ರಿ"),
        "mr" to listOf("ॲप थीम", "क्लासिक", "Horizon: निळे वळण कार्ड, चौकोनी बटणे, सपाट पॅनेल आणि निळा बाण, दिवसा आणि रात्री"),
        "nb" to listOf("Apptema", "Klassisk", "Horizon: blått svingkort, firkantede knapper, flate paneler og en blå pil, dag og natt"),
        "ru" to listOf("Тема приложения", "Классическая", "Horizon: синяя карточка поворота, квадратные кнопки, плоские панели и синяя стрелка, днём и ночью"),
        "uk" to listOf("Тема застосунку", "Класична", "Horizon: синя картка повороту, квадратні кнопки, пласкі панелі та синя стрілка, удень і вночі"),
        "vi" to listOf("Giao diện ứng dụng", "Cổ điển", "Horizon: thẻ rẽ màu xanh, nút vuông, bảng phẳng và mũi tên xanh, cả ngày lẫn đêm"),
        "ml" to listOf("ആപ്പ് തീം", "ക്ലാസിക്", "Horizon: നീല തിരിവ് കാർഡ്, ചതുര ബട്ടണുകൾ, പരന്ന പാനലുകൾ, നീല അമ്പ്, പകലും രാത്രിയും"),
        "ta" to listOf("ஆப் தீம்", "கிளாசிக்", "Horizon: நீல திருப்ப அட்டை, சதுர பொத்தான்கள், தட்டையான பலகைகள் மற்றும் நீல அம்பு, பகலிலும் இரவிலும்"),
        "te" to listOf("యాప్ థీమ్", "క్లాసిక్", "Horizon: నీలి మలుపు కార్డు, చతురస్ర బటన్లు, చదునైన ప్యానెళ్లు, నీలి బాణం, పగలు మరియు రాత్రి"),
        "ko" to listOf("앱 테마", "클래식", "Horizon: 파란색 회전 카드, 네모난 버튼, 평평한 패널, 파란색 화살표 (낮과 밤 모두)"),
        "ca" to listOf("Tema de l'app", "Clàssic", "Horizon: targeta de gir blava, botons quadrats, panells plans i fletxa blava, de dia i de nit"),
        "mk" to listOf("Тема на апликацијата", "Класична", "Horizon: сина картичка за свртување, квадратни копчиња, рамни панели и сина стрелка, дење и ноќе"),
    )

    fun rows(code: String): List<Pair<String, String>> = t[code]?.let { keys.zip(it) } ?: emptyList()
}
