package com.headunit.launcher

/** The voice speaking a different language from the screens (#672). */
internal object I18nVoiceLanguage {
    private val en = listOf("Voice language", "Same as the app", "Spoken directions and warnings. Your phone needs that voice installed")

    private val t: Map<String, List<String>> = mapOf(
        "nl" to listOf("Taal van de stem", "Zelfde als de app", "Gesproken aanwijzingen en waarschuwingen. Je telefoon heeft die stem nodig"),
        "de" to listOf("Sprache der Stimme", "Wie die App", "Ansagen und Warnungen. Die Stimme muss auf dem Handy installiert sein"),
        "fr" to listOf("Langue de la voix", "Comme l'application", "Indications et alertes vocales. Cette voix doit être installée sur le téléphone"),
        "es" to listOf("Idioma de la voz", "Igual que la app", "Indicaciones y avisos hablados. Tu teléfono necesita tener esa voz instalada"),
        "esar" to listOf("Idioma de la voz", "Igual que la app", "Indicaciones y alertas habladas. Tu teléfono necesita tener esa voz instalada"),
        "esmx" to listOf("Idioma de la voz", "Igual que la app", "Indicaciones y alertas habladas. Tu celular necesita tener esa voz instalada"),
        "it" to listOf("Lingua della voce", "Come l'app", "Indicazioni e avvisi vocali. La voce deve essere installata sul telefono"),
        "pt" to listOf("Idioma da voz", "Igual à aplicação", "Indicações e avisos falados. O telemóvel precisa de ter essa voz instalada"),
        "ptbr" to listOf("Idioma da voz", "Igual ao app", "Instruções e alertas falados. O celular precisa ter essa voz instalada"),
        "pl" to listOf("Język głosu", "Taki jak w aplikacji", "Mówione wskazówki i ostrzeżenia. Ten głos musi być zainstalowany w telefonie"),
        "th" to listOf("ภาษาของเสียง", "เหมือนกับแอป", "คำแนะนำและคำเตือนแบบเสียง โทรศัพท์ต้องติดตั้งเสียงนั้นไว้"),
        "ja" to listOf("音声の言語", "アプリと同じ", "音声案内と警告の言語です。端末にその音声が必要です"),
        "id" to listOf("Bahasa suara", "Sama dengan aplikasi", "Petunjuk dan peringatan suara. Ponsel perlu memiliki suara tersebut"),
        "bg" to listOf("Език на гласа", "Както приложението", "Гласови указания и предупреждения. Този глас трябва да е инсталиран в телефона"),
        "sl" to listOf("Jezik glasu", "Enak kot aplikacija", "Govorjena navodila in opozorila. Ta glas mora biti nameščen v telefonu"),
        "ro" to listOf("Limba vocii", "La fel ca aplicația", "Indicații și avertismente vocale. Vocea trebuie să fie instalată pe telefon"),
        "eu" to listOf("Ahotsaren hizkuntza", "Aplikazioaren bera", "Ahozko jarraibideak eta abisuak. Ahots hori telefonoan instalatuta egon behar da"),
        "zh" to listOf("語音語言", "與應用程式相同", "語音指示與警告。手機需安裝該語音"),
        "zhhk" to listOf("語音語言", "與應用程式相同", "語音指示及警告。手機需安裝該語音"),
        "zhs" to listOf("语音语言", "与应用相同", "语音指引和警告。手机需安装该语音"),
        "el" to listOf("Γλώσσα φωνής", "Ίδια με της εφαρμογής", "Φωνητικές οδηγίες και προειδοποιήσεις. Η φωνή πρέπει να είναι εγκατεστημένη στο τηλέφωνο"),
        "cs" to listOf("Jazyk hlasu", "Stejný jako aplikace", "Hlasové pokyny a varování. Telefon musí mít tento hlas nainstalovaný"),
        "fi" to listOf("Äänen kieli", "Sama kuin sovelluksessa", "Puhutut ohjeet ja varoitukset. Puhelimessa täytyy olla kyseinen ääni"),
        "sk" to listOf("Jazyk hlasu", "Rovnaký ako aplikácia", "Hlasové pokyny a upozornenia. Telefón musí mať tento hlas nainštalovaný"),
        "da" to listOf("Stemmens sprog", "Samme som appen", "Talte anvisninger og advarsler. Telefonen skal have den stemme installeret"),
        "hr" to listOf("Jezik glasa", "Isti kao aplikacija", "Govorne upute i upozorenja. Taj glas mora biti instaliran na telefonu"),
        "bs" to listOf("Jezik glasa", "Isti kao aplikacija", "Govorne upute i upozorenja. Taj glas mora biti instaliran na telefonu"),
        "sr" to listOf("Jezik glasa", "Isti kao aplikacija", "Glasovna uputstva i upozorenja. Taj glas mora biti instaliran na telefonu"),
        "ms" to listOf("Bahasa suara", "Sama seperti aplikasi", "Arahan dan amaran bersuara. Telefon perlu mempunyai suara itu"),
        "hu" to listOf("A hang nyelve", "Az alkalmazáséval azonos", "Szóbeli útmutatás és figyelmeztetések. Ennek a hangnak telepítve kell lennie a telefonon"),
        "tr" to listOf("Ses dili", "Uygulamayla aynı", "Sesli yol tarifi ve uyarılar. Telefonda o sesin yüklü olması gerekir"),
        "ar" to listOf("لغة الصوت", "مثل لغة التطبيق", "الإرشادات والتحذيرات المنطوقة. يجب تثبيت هذا الصوت على هاتفك"),
        "he" to listOf("שפת הקול", "כמו האפליקציה", "הנחיות ואזהרות קוליות. הקול הזה צריך להיות מותקן בטלפון"),
        "ur" to listOf("آواز کی زبان", "ایپ جیسی", "بولی جانے والی ہدایات اور انتباہات۔ فون میں وہ آواز نصب ہونی چاہیے"),
        "sv" to listOf("Röstens språk", "Samma som appen", "Talade anvisningar och varningar. Telefonen behöver ha den rösten installerad"),
        "kn" to listOf("ಧ್ವನಿಯ ಭಾಷೆ", "ಆ್ಯಪ್‌ನಂತೆಯೇ", "ಮಾತಿನ ನಿರ್ದೇಶನಗಳು ಮತ್ತು ಎಚ್ಚರಿಕೆಗಳು. ನಿಮ್ಮ ಫೋನ್‌ನಲ್ಲಿ ಆ ಧ್ವನಿ ಇರಬೇಕು"),
        "mr" to listOf("आवाजाची भाषा", "अ‍ॅपप्रमाणेच", "बोललेल्या सूचना आणि इशारे. फोनमध्ये तो आवाज असणे आवश्यक आहे"),
        "nb" to listOf("Stemmens språk", "Samme som appen", "Talte anvisninger og advarsler. Telefonen må ha den stemmen installert"),
        "ru" to listOf("Язык голоса", "Как в приложении", "Голосовые подсказки и предупреждения. Этот голос должен быть установлен на телефоне"),
        "uk" to listOf("Мова голосу", "Як у застосунку", "Голосові підказки та попередження. Цей голос має бути встановлений на телефоні"),
        "vi" to listOf("Ngôn ngữ giọng nói", "Giống ứng dụng", "Chỉ dẫn và cảnh báo bằng giọng nói. Điện thoại cần cài giọng đó"),
        "ml" to listOf("ശബ്ദത്തിന്റെ ഭാഷ", "ആപ്പിന്റേത് തന്നെ", "സംസാരിക്കുന്ന നിർദ്ദേശങ്ങളും മുന്നറിയിപ്പുകളും. ഫോണിൽ ആ ശബ്ദം ഇൻസ്റ്റാൾ ചെയ്തിരിക്കണം"),
        "ta" to listOf("குரல் மொழி", "ஆப்பைப் போலவே", "பேசும் வழிகாட்டலும் எச்சரிக்கைகளும். தொலைபேசியில் அந்தக் குரல் நிறுவப்பட்டிருக்க வேண்டும்"),
        "te" to listOf("వాయిస్ భాష", "యాప్‌లాగే", "మాట్లాడే సూచనలు, హెచ్చరికలు. మీ ఫోన్‌లో ఆ వాయిస్ ఇన్‌స్టాల్ అయి ఉండాలి"),
        "ko" to listOf("음성 언어", "앱과 동일", "음성 안내와 경고에 적용됩니다. 휴대전화에 해당 음성이 설치되어 있어야 합니다"),
        "ca" to listOf("Idioma de la veu", "Igual que l'aplicació", "Indicacions i avisos parlats. El telèfon ha de tenir aquesta veu instal·lada"),
        "mk" to listOf("Јазик на гласот", "Како апликацијата", "Гласовни упатства и предупредувања. Телефонот треба да го има тој глас"),
        "sq" to listOf("Gjuha e zërit", "Njësoj si aplikacioni", "Udhëzime dhe paralajmërime me zë. Telefoni duhet ta ketë atë zë të instaluar"),
    )

    fun rows(code: String): List<Pair<String, String>> = t[code]?.let { en.zip(it) } ?: emptyList()
}
