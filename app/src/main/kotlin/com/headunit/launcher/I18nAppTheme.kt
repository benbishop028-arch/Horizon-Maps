package com.headunit.launcher

/**
 * Hand-written (not made by tr/genlang.py, so a regenerate won't lose them): Settings › Screen › App theme (Classic or Horizon).
 * Order: the setting, the old look's name, the explanation ("Horizon" is a name and stays as it is).
 */
internal object I18nAppTheme {
    private val keys = listOf(
        "App theme",
        "Classic",
        "Horizon: square buttons and flat panels, by day and by night"
    )

    private val t: Map<String, List<String>> get() = mapOf(
        "nl" to listOf("App-thema", "Klassiek", "Horizon: vierkante knoppen en vlakke panelen, overdag en 's nachts"),
        "de" to listOf("App-Design", "Klassisch", "Horizon: eckige Tasten und flache Felder, bei Tag und bei Nacht"),
        "fr" to listOf("Thème de l'appli", "Classique", "Horizon : boutons carrés et panneaux plats, de jour comme de nuit"),
        "es" to listOf("Tema de la app", "Clásico", "Horizon: botones cuadrados y paneles planos, de día y de noche"),
        "esar" to listOf("Tema de la app", "Clásico", "Horizon: botones cuadrados y paneles planos, de día y de noche"),
        "esmx" to listOf("Tema de la app", "Clásico", "Horizon: botones cuadrados y paneles planos, de día y de noche"),
        "it" to listOf("Tema dell'app", "Classico", "Horizon: pulsanti quadrati e pannelli piatti, di giorno e di notte"),
        "pt" to listOf("Tema da app", "Clássico", "Horizon: botões quadrados e painéis planos, de dia e de noite"),
        "ptbr" to listOf("Tema do app", "Clássico", "Horizon: botões quadrados e painéis planos, de dia e de noite"),
        "pl" to listOf("Motyw aplikacji", "Klasyczny", "Horizon: kwadratowe przyciski i płaskie panele, w dzień i w nocy"),
        "th" to listOf("ธีมแอป", "คลาสสิก", "Horizon: ปุ่มสี่เหลี่ยมและแผงเรียบ ทั้งกลางวันและกลางคืน"),
        "ja" to listOf("アプリのテーマ", "クラシック", "Horizon：四角いボタンとフラットなパネル（昼も夜も）"),
        "id" to listOf("Tema aplikasi", "Klasik", "Horizon: tombol persegi dan panel datar, siang dan malam"),
        "bg" to listOf("Тема на приложението", "Класическа", "Horizon: квадратни бутони и плоски панели, денем и нощем"),
        "sl" to listOf("Tema aplikacije", "Klasična", "Horizon: kvadratni gumbi in ploske plošče, podnevi in ponoči"),
        "ro" to listOf("Tema aplicației", "Clasică", "Horizon: butoane pătrate și panouri plate, ziua și noaptea"),
        "eu" to listOf("Aplikazioaren gaia", "Klasikoa", "Horizon: botoi karratuak eta panel lauak, egunez eta gauez"),
        "zh" to listOf("應用程式主題", "經典", "Horizon：方形按鈕和平面面板，白天和夜晚皆適用"),
        "zhhk" to listOf("應用程式主題", "經典", "Horizon：方形按鈕和平面面板，日夜皆適用"),
        "zhs" to listOf("应用主题", "经典", "Horizon：方形按钮和平面面板，白天和夜晚都适用"),
        "el" to listOf("Θέμα εφαρμογής", "Κλασικό", "Horizon: τετράγωνα κουμπιά και επίπεδα πάνελ, μέρα και νύχτα"),
        "cs" to listOf("Motiv aplikace", "Klasický", "Horizon: čtvercová tlačítka a ploché panely, ve dne i v noci"),
        "fi" to listOf("Sovelluksen teema", "Klassinen", "Horizon: neliönmalliset painikkeet ja litteät paneelit, päivällä ja yöllä"),
        "sk" to listOf("Motív aplikácie", "Klasický", "Horizon: štvorcové tlačidlá a ploché panely, cez deň aj v noci"),
        "da" to listOf("App-tema", "Klassisk", "Horizon: firkantede knapper og flade paneler, dag og nat"),
        "hr" to listOf("Tema aplikacije", "Klasična", "Horizon: četvrtasti gumbi i ravne ploče, danju i noću"),
        "bs" to listOf("Tema aplikacije", "Klasična", "Horizon: četvrtasta dugmad i ravni paneli, danju i noću"),
        "sr" to listOf("Tema aplikacije", "Klasična", "Horizon: četvrtasta dugmad i ravni paneli, danju i noću"),
        "ms" to listOf("Tema aplikasi", "Klasik", "Horizon: butang segi empat dan panel rata, siang dan malam"),
        "hu" to listOf("Alkalmazás témája", "Klasszikus", "Horizon: szögletes gombok és sík panelek, nappal és éjjel"),
        "tr" to listOf("Uygulama teması", "Klasik", "Horizon: kare düğmeler ve düz paneller, gece ve gündüz"),
        "ar" to listOf("سمة التطبيق", "كلاسيكي", "Horizon: أزرار مربعة ولوحات مسطحة، نهارًا وليلًا"),
        "he" to listOf("ערכת נושא", "קלאסי", "Horizon: כפתורים מרובעים ולוחות שטוחים, ביום ובלילה"),
        "ur" to listOf("ایپ تھیم", "کلاسک", "Horizon: چوکور بٹن اور سادہ پینل، دن اور رات دونوں میں"),
        "sv" to listOf("Apptema", "Klassiskt", "Horizon: fyrkantiga knappar och platta paneler, dag och natt"),
        "kn" to listOf("ಆ್ಯಪ್ ಥೀಮ್", "ಕ್ಲಾಸಿಕ್", "Horizon: ಚೌಕ ಬಟನ್‌ಗಳು ಮತ್ತು ಸಮತಟ್ಟಾದ ಫಲಕಗಳು, ಹಗಲು ಮತ್ತು ರಾತ್ರಿ"),
        "mr" to listOf("ॲप थीम", "क्लासिक", "Horizon: चौकोनी बटणे आणि सपाट पॅनेल, दिवसा आणि रात्री"),
        "nb" to listOf("Apptema", "Klassisk", "Horizon: firkantede knapper og flate paneler, dag og natt"),
        "ru" to listOf("Тема приложения", "Классическая", "Horizon: квадратные кнопки и плоские панели, днём и ночью"),
        "uk" to listOf("Тема застосунку", "Класична", "Horizon: квадратні кнопки та пласкі панелі, удень і вночі"),
        "vi" to listOf("Giao diện ứng dụng", "Cổ điển", "Horizon: nút vuông và bảng phẳng, cả ngày lẫn đêm"),
        "ml" to listOf("ആപ്പ് തീം", "ക്ലാസിക്", "Horizon: ചതുര ബട്ടണുകളും പരന്ന പാനലുകളും, പകലും രാത്രിയും"),
        "ta" to listOf("ஆப் தீம்", "கிளாசிக்", "Horizon: சதுர பொத்தான்கள் மற்றும் தட்டையான பலகைகள், பகலிலும் இரவிலும்"),
        "te" to listOf("యాప్ థీమ్", "క్లాసిక్", "Horizon: చతురస్ర బటన్లు, చదునైన ప్యానెళ్లు, పగలు మరియు రాత్రి"),
        "ko" to listOf("앱 테마", "클래식", "Horizon: 네모난 버튼과 평평한 패널 (낮과 밤 모두)"),
        "ca" to listOf("Tema de l'app", "Clàssic", "Horizon: botons quadrats i panells plans, de dia i de nit"),
        "mk" to listOf("Тема на апликацијата", "Класична", "Horizon: квадратни копчиња и рамни панели, дење и ноќе"),
    )

    fun rows(code: String): List<Pair<String, String>> = t[code]?.let { keys.zip(it) } ?: emptyList()
}
