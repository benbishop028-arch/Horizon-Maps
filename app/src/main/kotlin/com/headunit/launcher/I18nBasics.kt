package com.headunit.launcher

/**
 * Hand-written (not made by tr/genlang.py, so a regenerate won't lose them): the Settings > Basics page, its "Jump to" group, the
 * "Voice not working?" group in Sound & voice and the "Slow head unit? Try these" group in Performance.
 * Order: Basics, its short description, Jump to, Voice not working?, Slow head unit? Try these.
 */
internal object I18nBasics {
    private val keys = listOf(
        "Basics",
        "Language and units",
        "Jump to",
        "Voice not working?",
        "Slow head unit? Try these"
    )

    private val t: Map<String, List<String>> get() = mapOf(
        "nl" to listOf("Basis", "Taal en eenheden", "Snel naar", "Werkt de stem niet?", "Trage headunit? Probeer deze opties"),
        "de" to listOf("Grundlagen", "Sprache und Einheiten", "Springen zu", "Stimme funktioniert nicht?", "Langsame Head Unit? Probier das"),
        "fr" to listOf("Les bases", "Langue et unités", "Aller à", "La voix ne fonctionne pas ?", "Autoradio lent ? Essayez ceci"),
        "es" to listOf("Lo básico", "Idioma y unidades", "Ir a", "¿No funciona la voz?", "¿Radio del coche lenta? Prueba esto"),
        "esar" to listOf("Lo básico", "Idioma y unidades", "Ir a", "¿No funciona la voz?", "¿Equipo del auto lento? Probá esto"),
        "esmx" to listOf("Lo básico", "Idioma y unidades", "Ir a", "¿No funciona la voz?", "¿Autoestéreo lento? Prueba esto"),
        "it" to listOf("Le basi", "Lingua e unità", "Vai a", "La voce non funziona?", "Autoradio lento? Prova questi"),
        "pt" to listOf("Básico", "Idioma e unidades", "Ir para", "A voz não funciona?", "Rádio do carro lento? Experimente isto"),
        "pl" to listOf("Podstawy", "Język i jednostki", "Przejdź do", "Głos nie działa?", "Wolne radio samochodowe? Spróbuj tego"),
        "th" to listOf("พื้นฐาน", "ภาษาและหน่วย", "ไปที่", "เสียงไม่ทำงาน?", "หน้าจอรถช้า? ลองตัวเลือกเหล่านี้"),
        "ja" to listOf("基本", "言語と単位", "移動", "音声が出ないとき", "ヘッドユニットが重いとき：こちらをお試しください"),
        "id" to listOf("Dasar", "Bahasa dan satuan", "Buka", "Suara tidak berfungsi?", "Head unit lambat? Coba ini"),
        "bg" to listOf("Основни", "Език и мерни единици", "Отиди на", "Гласът не работи?", "Бавно радио? Опитайте това"),
        "sl" to listOf("Osnove", "Jezik in enote", "Pojdi na", "Glas ne deluje?", "Počasna naprava? Poskusite to"),
        "ro" to listOf("Elementele de bază", "Limba și unitățile", "Mergi la", "Vocea nu funcționează?", "Unitate auto lentă? Încearcă aceste setări"),
        "eu" to listOf("Oinarrizkoak", "Hizkuntza eta unitateak", "Joan hona", "Ahotsak ez du funtzionatzen?", "Gailua motela da? Saiatu hauek"),
        "zh" to listOf("基本設定", "語言與單位", "前往", "語音無法使用？", "車機太慢？試試這些"),
        "zhhk" to listOf("基本設定", "語言與單位", "前往", "語音無法使用？", "車機太慢？試試這些"),
        "zhs" to listOf("基本设置", "语言和单位", "前往", "语音无法使用？", "车机太慢？试试这些"),
        "el" to listOf("Βασικά", "Γλώσσα και μονάδες", "Μετάβαση σε", "Δεν λειτουργεί η φωνή;", "Αργό ραδιόφωνο αυτοκινήτου; Δοκιμάστε αυτά"),
        "cs" to listOf("Základy", "Jazyk a jednotky", "Přejít na", "Hlas nefunguje?", "Pomalé autorádio? Zkuste tohle"),
        "fi" to listOf("Perusasetukset", "Kieli ja yksiköt", "Siirry kohtaan", "Eikö ääni toimi?", "Hidas pääyksikkö? Kokeile näitä"),
        "sk" to listOf("Základy", "Jazyk a jednotky", "Prejsť na", "Hlas nefunguje?", "Pomalé autorádio? Skúste toto"),
        "da" to listOf("Grundlæggende", "Sprog og enheder", "Gå til", "Virker stemmen ikke?", "Langsom bilradio? Prøv disse"),
        "hr" to listOf("Osnove", "Jezik i jedinice", "Idi na", "Glas ne radi?", "Spora auto-radio jedinica? Isprobajte ovo"),
        "bs" to listOf("Osnove", "Jezik i jedinice", "Idi na", "Glas ne radi?", "Spora auto-radio jedinica? Probajte ovo"),
        "sr" to listOf("Osnove", "Jezik i jedinice", "Idi na", "Glas ne radi?", "Spora auto-radio jedinica? Probajte ovo"),
        "ms" to listOf("Asas", "Bahasa dan unit", "Pergi ke", "Suara tidak berfungsi?", "Head unit perlahan? Cuba ini"),
        "hu" to listOf("Alapok", "Nyelv és mértékegységek", "Ugrás ide", "Nem működik a hang?", "Lassú fejegység? Próbálja ki ezeket"),
        "tr" to listOf("Temel ayarlar", "Dil ve birimler", "Git", "Ses çalışmıyor mu?", "Multimedya ünitesi yavaş mı? Bunları deneyin"),
        "ar" to listOf("الأساسيات", "اللغة والوحدات", "الانتقال إلى", "الصوت لا يعمل؟", "وحدة السيارة بطيئة؟ جرّب هذه الإعدادات"),
        "he" to listOf("יסודות", "שפה ויחידות", "מעבר אל", "הקול לא עובד?", "יחידת הרכב איטית? נסו את אלה"),
        "ur" to listOf("بنیادی", "زبان اور اکائیاں", "یہاں جائیں", "آواز کام نہیں کر رہی؟", "ہیڈ یونٹ سست ہے؟ یہ آزمائیں"),
        "sv" to listOf("Grunderna", "Språk och enheter", "Gå till", "Fungerar inte rösten?", "Långsam bilstereo? Prova dessa"),
        "kn" to listOf("ಮೂಲಭೂತ", "ಭಾಷೆ ಮತ್ತು ಘಟಕಗಳು", "ಇಲ್ಲಿಗೆ ಹೋಗಿ", "ಧ್ವನಿ ಕೆಲಸ ಮಾಡುತ್ತಿಲ್ಲವೇ?", "ಹೆಡ್ ಯೂನಿಟ್ ನಿಧಾನವಾಗಿದೆಯೇ? ಇವನ್ನು ಪ್ರಯತ್ನಿಸಿ"),
        "mr" to listOf("मूलभूत", "भाषा आणि एकके", "येथे जा", "आवाज काम करत नाही?", "हेड युनिट हळू आहे? हे करून पहा"),
        "nb" to listOf("Grunnleggende", "Språk og enheter", "Gå til", "Fungerer ikke stemmen?", "Treg bilradio? Prøv disse"),
        "ru" to listOf("Основное", "Язык и единицы", "Перейти к", "Не работает голос?", "Тормозит магнитола? Попробуйте это"),
        "uk" to listOf("Основне", "Мова та одиниці", "Перейти до", "Не працює голос?", "Гальмує магнітола? Спробуйте це"),
        "vi" to listOf("Cơ bản", "Ngôn ngữ và đơn vị", "Chuyển đến", "Giọng nói không hoạt động?", "Màn hình xe chạy chậm? Thử các mục này"),
        "ml" to listOf("അടിസ്ഥാനം", "ഭാഷയും യൂണിറ്റുകളും", "ഇവിടേക്ക് പോകുക", "ശബ്ദം പ്രവർത്തിക്കുന്നില്ലേ?", "ഹെഡ് യൂണിറ്റ് മന്ദഗതിയിലാണോ? ഇവ പരീക്ഷിക്കുക"),
        "ta" to listOf("அடிப்படைகள்", "மொழி மற்றும் அலகுகள்", "இங்கே செல்லவும்", "குரல் வேலை செய்யவில்லையா?", "ஹெட் யூனிட் மெதுவாக உள்ளதா? இவற்றை முயற்சிக்கவும்"),
        "te" to listOf("ప్రాథమికాలు", "భాష మరియు యూనిట్లు", "ఇక్కడికి వెళ్లండి", "వాయిస్ పని చేయడం లేదా?", "హెడ్ యూనిట్ నెమ్మదిగా ఉందా? వీటిని ప్రయత్నించండి"),
        "ko" to listOf("기본", "언어 및 단위", "바로 가기", "음성이 안 나오나요?", "헤드유닛이 느린가요? 이 설정을 확인해 보세요"),
        "ca" to listOf("Bàsics", "Idioma i unitats", "Ves a", "La veu no funciona?", "Ràdio del cotxe lenta? Prova això")
    )

    fun rows(code: String): List<Pair<String, String>> {
        val v = t[code] ?: return emptyList()
        return keys.zip(v)
    }
}
