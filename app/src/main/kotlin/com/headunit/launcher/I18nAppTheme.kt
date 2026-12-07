package com.headunit.launcher

/**
 * Hand-written (not made by tr/genlang.py, so a regenerate won't lose them): Settings › Screen › App theme (Classic or Horizon).
 * Order: the setting, the old look's name, the explanation ("Horizon" is a name and stays as it is).
 */
internal object I18nAppTheme {
    private val keys = listOf(
        "App theme",
        "Classic",
        "Horizon: deeper colours, shaded cards and coloured place icons, by day and by night"
    )

    private val t: Map<String, List<String>> = mapOf(
        "nl" to listOf("App-thema", "Klassiek", "Horizon: diepere kleuren, kaarten met schaduw en gekleurde plaatspictogrammen, overdag en 's nachts"),
        "de" to listOf("App-Design", "Klassisch", "Horizon: tiefere Farben, schattierte Karten und farbige Ortssymbole, bei Tag und bei Nacht"),
        "fr" to listOf("Thème de l'appli", "Classique", "Horizon : couleurs plus profondes, cartes ombrées et icônes de lieux en couleur, de jour comme de nuit"),
        "es" to listOf("Tema de la app", "Clásico", "Horizon: colores más profundos, tarjetas sombreadas e iconos de lugares en color, de día y de noche"),
        "esar" to listOf("Tema de la app", "Clásico", "Horizon: colores más profundos, tarjetas sombreadas e íconos de lugares en color, de día y de noche"),
        "esmx" to listOf("Tema de la app", "Clásico", "Horizon: colores más profundos, tarjetas sombreadas e íconos de lugares en color, de día y de noche"),
        "it" to listOf("Tema dell'app", "Classico", "Horizon: colori più profondi, schede ombreggiate e icone dei luoghi a colori, di giorno e di notte"),
        "pt" to listOf("Tema da app", "Clássico", "Horizon: cores mais profundas, cartões sombreados e ícones de locais a cores, de dia e de noite"),
        "ptbr" to listOf("Tema do app", "Clássico", "Horizon: cores mais profundas, cartões sombreados e ícones de lugares coloridos, de dia e de noite"),
        "pl" to listOf("Motyw aplikacji", "Klasyczny", "Horizon: głębsze kolory, cieniowane karty i kolorowe ikony miejsc, w dzień i w nocy"),
        "th" to listOf("ธีมแอป", "คลาสสิก", "Horizon: สีที่ลึกขึ้น การ์ดมีเงา และไอคอนสถานที่เป็นสี ทั้งกลางวันและกลางคืน"),
        "ja" to listOf("アプリのテーマ", "クラシック", "Horizon：深みのある色、陰影のあるカード、色付きの場所アイコン（昼も夜も）"),
        "id" to listOf("Tema aplikasi", "Klasik", "Horizon: warna lebih dalam, kartu berbayang, dan ikon tempat berwarna, siang dan malam"),
        "bg" to listOf("Тема на приложението", "Класическа", "Horizon: по-дълбоки цветове, сенчести карти и цветни икони на места, денем и нощем"),
        "sl" to listOf("Tema aplikacije", "Klasična", "Horizon: globlje barve, senčene kartice in barvne ikone krajev, podnevi in ponoči"),
        "ro" to listOf("Tema aplicației", "Clasică", "Horizon: culori mai profunde, carduri umbrite și pictograme colorate pentru locuri, ziua și noaptea"),
        "eu" to listOf("Aplikazioaren gaia", "Klasikoa", "Horizon: kolore sakonagoak, txartel itzaldunak eta lekuen ikono koloretsuak, egunez eta gauez"),
        "zh" to listOf("應用程式主題", "經典", "Horizon：更深的色彩、帶陰影的卡片和彩色地點圖示，白天和夜晚皆適用"),
        "zhhk" to listOf("應用程式主題", "經典", "Horizon：更深的色彩、帶陰影的卡片和彩色地點圖示，日夜皆適用"),
        "zhs" to listOf("应用主题", "经典", "Horizon：更深的色彩、带阴影的卡片和彩色地点图标，白天和夜晚都适用"),
        "el" to listOf("Θέμα εφαρμογής", "Κλασικό", "Horizon: βαθύτερα χρώματα, σκιασμένες κάρτες και χρωματιστά εικονίδια τοποθεσιών, μέρα και νύχτα"),
        "cs" to listOf("Motiv aplikace", "Klasický", "Horizon: hlubší barvy, stínované karty a barevné ikony míst, ve dne i v noci"),
        "fi" to listOf("Sovelluksen teema", "Klassinen", "Horizon: syvemmät värit, varjostetut kortit ja värilliset paikkakuvakkeet, päivällä ja yöllä"),
        "sk" to listOf("Motív aplikácie", "Klasický", "Horizon: hlbšie farby, tieňované karty a farebné ikony miest, cez deň aj v noci"),
        "da" to listOf("App-tema", "Klassisk", "Horizon: dybere farver, skyggede kort og farvede stedikoner, dag og nat"),
        "hr" to listOf("Tema aplikacije", "Klasična", "Horizon: dublje boje, sjenčane kartice i obojene ikone mjesta, danju i noću"),
        "bs" to listOf("Tema aplikacije", "Klasična", "Horizon: dublje boje, sjenčane kartice i obojene ikone mjesta, danju i noću"),
        "sr" to listOf("Tema aplikacije", "Klasična", "Horizon: dublje boje, senčene kartice i obojene ikone mesta, danju i noću"),
        "ms" to listOf("Tema aplikasi", "Klasik", "Horizon: warna lebih dalam, kad berbayang dan ikon tempat berwarna, siang dan malam"),
        "hu" to listOf("Alkalmazás témája", "Klasszikus", "Horizon: mélyebb színek, árnyékolt kártyák és színes helyikonok, nappal és éjjel"),
        "tr" to listOf("Uygulama teması", "Klasik", "Horizon: daha derin renkler, gölgeli kartlar ve renkli yer simgeleri, gece ve gündüz"),
        "ar" to listOf("سمة التطبيق", "كلاسيكي", "Horizon: ألوان أعمق وبطاقات مظللة وأيقونات أماكن ملونة، نهارًا وليلًا"),
        "he" to listOf("ערכת נושא", "קלאסי", "Horizon: צבעים עמוקים יותר, כרטיסים מוצללים וסמלי מקומות צבעוניים, ביום ובלילה"),
        "ur" to listOf("ایپ تھیم", "کلاسک", "Horizon: گہرے رنگ، سایہ دار کارڈ اور رنگین مقام آئیکن، دن اور رات دونوں میں"),
        "sv" to listOf("Apptema", "Klassiskt", "Horizon: djupare färger, skuggade kort och färgade platsikoner, dag och natt"),
        "kn" to listOf("ಆ್ಯಪ್ ಥೀಮ್", "ಕ್ಲಾಸಿಕ್", "Horizon: ಗಾಢ ಬಣ್ಣಗಳು, ನೆರಳಿನ ಕಾರ್ಡ್‌ಗಳು ಮತ್ತು ಬಣ್ಣದ ಸ್ಥಳ ಐಕಾನ್‌ಗಳು, ಹಗಲು ಮತ್ತು ರಾತ್ರಿ"),
        "mr" to listOf("ॲप थीम", "क्लासिक", "Horizon: गडद रंग, सावलीची कार्डे आणि रंगीत ठिकाण चिन्हे, दिवसा आणि रात्री"),
        "nb" to listOf("Apptema", "Klassisk", "Horizon: dypere farger, skyggelagte kort og fargede stedsikoner, dag og natt"),
        "ru" to listOf("Тема приложения", "Классическая", "Horizon: более глубокие цвета, карточки с тенями и цветные значки мест, днём и ночью"),
        "uk" to listOf("Тема застосунку", "Класична", "Horizon: глибші кольори, картки з тінями та кольорові значки місць, удень і вночі"),
        "vi" to listOf("Giao diện ứng dụng", "Cổ điển", "Horizon: màu sâu hơn, thẻ có bóng đổ và biểu tượng địa điểm có màu, cả ngày lẫn đêm"),
        "ml" to listOf("ആപ്പ് തീം", "ക്ലാസിക്", "Horizon: കൂടുതൽ ആഴമുള്ള നിറങ്ങൾ, നിഴലുള്ള കാർഡുകൾ, നിറമുള്ള സ്ഥല ഐക്കണുകൾ, പകലും രാത്രിയും"),
        "ta" to listOf("ஆப் தீம்", "கிளாசிக்", "Horizon: ஆழமான நிறங்கள், நிழலுள்ள அட்டைகள் மற்றும் வண்ண இட ஐகான்கள், பகலிலும் இரவிலும்"),
        "te" to listOf("యాప్ థీమ్", "క్లాసిక్", "Horizon: లోతైన రంగులు, నీడ ఉన్న కార్డులు, రంగుల స్థల చిహ్నాలు, పగలు మరియు రాత్రి"),
        "ko" to listOf("앱 테마", "클래식", "Horizon: 더 깊은 색상, 음영이 있는 카드, 색이 있는 장소 아이콘 (낮과 밤 모두)"),
        "ca" to listOf("Tema de l'app", "Clàssic", "Horizon: colors més profunds, targetes ombrejades i icones de llocs en color, de dia i de nit"),
        "mk" to listOf("Тема на апликацијата", "Класична", "Horizon: подлабоки бои, засенчени картички и обоени икони за места, дење и ноќе"),
    )

    fun rows(code: String): List<Pair<String, String>> = t[code]?.let { keys.zip(it) } ?: emptyList()
}
