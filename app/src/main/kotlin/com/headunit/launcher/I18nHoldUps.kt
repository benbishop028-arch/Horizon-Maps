package com.headunit.launcher

/** The words for how early hold-ups are warned about and how long they are (#771). */
internal object I18nHoldUps {
    private val KEYS = listOf("How early to warn", "Roadworks, traffic and accidents. You're warned again just before each one, and closed roads always warn early", ", {0} long", "{0} for the next {1}")

    fun rows(code: String): List<Pair<String, String>> = WORDS[code]?.let { KEYS.zip(it) }.orEmpty()

    private val WORDS = mapOf(
        "nl" to listOf("Waarschuwen vanaf", "Kies op welke afstand je een waarschuwing krijgt voor wegwerkzaamheden, files en ongevallen. Vlak ervoor krijg je een tweede melding. Bij een wegafsluiting word je altijd ruim van tevoren gewaarschuwd.", ", {0} lang", "{0}, nog {1}"),
        "de" to listOf("Wie früh gewarnt wird", "Baustellen, Staus und Unfälle. Kurz davor wirst du noch einmal gewarnt, vor gesperrten Straßen immer früh", ", {0} lang", "{0} auf den nächsten {1}"),
        "fr" to listOf("Distance d'avertissement", "Travaux, bouchons et accidents. Un second avertissement vient juste avant, et les routes fermées sont toujours annoncées tôt", ", sur {0}", "{0} sur les prochains {1}"),
        "es" to listOf("Con cuánta antelación avisar", "Obras, tráfico y accidentes. Se avisa otra vez justo antes, y las carreteras cortadas siempre se avisan pronto", ", {0} de largo", "{0} durante los próximos {1}"),
        "it" to listOf("Con quanto anticipo avvisare", "Lavori, traffico e incidenti. Un secondo avviso arriva poco prima, e le strade chiuse sono sempre segnalate in anticipo", ", per {0}", "{0} per i prossimi {1}"),
        "pt" to listOf("Com que antecedência avisar", "Obras, trânsito e acidentes. Há um segundo aviso mesmo antes, e as estradas cortadas são sempre avisadas cedo", ", durante {0}", "{0} durante os próximos {1}"),
        "ptbr" to listOf("Com que antecedência avisar", "Obras, trânsito e acidentes. Há um segundo aviso logo antes, e vias fechadas são sempre avisadas cedo", ", por {0}", "{0} pelos próximos {1}"),
        "pl" to listOf("Jak wcześnie ostrzegać", "Roboty drogowe, korki i wypadki. Tuż przed każdym jest drugie ostrzeżenie, a o zamkniętych drogach zawsze wcześnie", ", długość {0}", "{0}, jeszcze {1}"),
        "th" to listOf("เตือนล่วงหน้าแค่ไหน", "งานก่อสร้าง รถติด และอุบัติเหตุ จะเตือนอีกครั้งก่อนถึงจุดนั้น ส่วนถนนปิดจะเตือนล่วงหน้าเสมอ", " ยาว {0}", "{0} ต่อเนื่องอีก {1}"),
        "ja" to listOf("警告の早さ", "工事、渋滞、事故が対象です。直前にもう一度お知らせし、通行止めは常に早めにお知らせします", "、長さ{0}", "{0}、この先{1}続きます"),
        "id" to listOf("Seberapa awal memperingatkan", "Pekerjaan jalan, kemacetan, dan kecelakaan. Anda diperingatkan lagi tepat sebelumnya, dan jalan yang ditutup selalu diperingatkan lebih awal", ", sepanjang {0}", "{0} sepanjang {1} ke depan"),
        "bg" to listOf("Колко рано да предупреждава", "Ремонти, задръствания и катастрофи. Има второ предупреждение точно преди тях, а за затворени пътища винаги е рано", ", дължина {0}", "{0}, още {1}"),
        "sl" to listOf("Kako zgodaj opozoriti", "Dela na cesti, zastoji in nesreče. Tik pred vsakim sledi še eno opozorilo, zaprte ceste pa so vedno napovedane zgodaj", ", dolžina {0}", "{0}, še {1}"),
        "ro" to listOf("Cât de devreme să avertizeze", "Lucrări, trafic și accidente. Ești avertizat din nou chiar înainte, iar drumurile închise sunt anunțate mereu din timp", ", pe {0}", "{0}, încă {1}"),
        "eu" to listOf("Zein aurretiaz ohartarazi", "Obrak, trafikoa eta istripuak. Iritsi baino lehentxeago berriro ohartaraziko zaitu, eta itxitako errepideez beti garaiz", ", {0} luze", "{0}, beste {1}"),
        "zh" to listOf("提前多遠警告", "道路施工、塞車與事故。快到時會再提醒一次，封閉道路一律提早警告", "，長 {0}", "{0}，還有 {1}"),
        "zhhk" to listOf("提前多遠警告", "道路工程、塞車與意外。快到時會再提醒一次，封閉道路一律提早警告", "，長 {0}", "{0}，還有 {1}"),
        "zhs" to listOf("提前多远警告", "道路施工、拥堵和事故。快到时会再提醒一次，封闭道路始终提前警告", "，长 {0}", "{0}，还有 {1}"),
        "el" to listOf("Πόσο νωρίς να προειδοποιεί", "Έργα, κίνηση και ατυχήματα. Προειδοποιεί ξανά λίγο πριν από το καθένα, και για κλειστούς δρόμους πάντα νωρίς", ", μήκος {0}", "{0} για τα επόμενα {1}"),
        "cs" to listOf("Jak brzy varovat", "Práce na silnici, kolony a nehody. Těsně před každou přijde druhé varování a na uzavřené silnice upozorní vždy brzy", ", délka {0}", "{0}, ještě {1}"),
        "fi" to listOf("Kuinka ajoissa varoitetaan", "Tietyöt, ruuhkat ja onnettomuudet. Varoitus toistetaan juuri ennen kohdetta, ja suljetuista teistä varoitetaan aina ajoissa", ", pituus {0}", "{0}, vielä {1}"),
        "sk" to listOf("Ako skoro varovať", "Práce na ceste, kolóny a nehody. Tesne pred každou príde druhé varovanie a na uzavreté cesty upozorní vždy skoro", ", dĺžka {0}", "{0}, ešte {1}"),
        "da" to listOf("Hvor tidligt der advares", "Vejarbejde, kø og ulykker. Du advares igen lige før, og lukkede veje varsles altid tidligt", ", {0} langt", "{0} de næste {1}"),
        "hr" to listOf("Koliko rano upozoriti", "Radovi na cesti, gužve i nesreće. Neposredno prije svake slijedi još jedno upozorenje, a za zatvorene ceste uvijek rano", ", duljina {0}", "{0}, još {1}"),
        "bs" to listOf("Koliko rano upozoriti", "Radovi na putu, gužve i nesreće. Neposredno prije svake slijedi još jedno upozorenje, a za zatvorene puteve uvijek rano", ", dužina {0}", "{0}, još {1}"),
        "sr" to listOf("Колико рано да упозори", "Радови на путу, гужве и незгоде. Непосредно пре сваке следи још једно упозорење, а за затворене путеве увек рано", ", дужина {0}", "{0}, још {1}"),
        "ms" to listOf("Seawal mana memberi amaran", "Kerja jalan, kesesakan dan kemalangan. Anda diberi amaran sekali lagi sejurus sebelumnya, dan jalan tutup sentiasa diberi amaran awal", ", sepanjang {0}", "{0} sepanjang {1} di hadapan"),
        "hu" to listOf("Milyen korán figyelmeztessen", "Útépítés, dugó és baleset. Közvetlenül előtte újra szól, a lezárt utakra pedig mindig korán figyelmeztet", ", hossza {0}", "{0}, még {1}"),
        "tr" to listOf("Ne kadar önceden uyarılsın", "Yol çalışması, trafik ve kazalar. Hemen öncesinde bir kez daha uyarılırsınız, kapalı yollar her zaman erken bildirilir", ", uzunluğu {0}", "{0}, {1} daha sürüyor"),
        "ar" to listOf("مدى التبكير في التنبيه", "أعمال الطرق والازدحام والحوادث. يصلك تنبيه ثانٍ قبلها مباشرة، والطرق المغلقة يُنبَّه إليها مبكرًا دائمًا", "، بطول {0}", "{0} لمسافة {1} القادمة"),
        "he" to listOf("כמה מוקדם להתריע", "עבודות בכביש, פקקים ותאונות. מתקבלת התראה נוספת ממש לפני, ועל כבישים סגורים תמיד מתריעים מוקדם", ", באורך {0}", "{0}, עוד {1}"),
        "ur" to listOf("کتنا پہلے خبردار کریں", "سڑک کا کام، ٹریفک اور حادثات۔ عین پہلے دوبارہ خبردار کیا جاتا ہے، اور بند سڑکوں کے لیے ہمیشہ جلدی", "، لمبائی {0}", "{0}، مزید {1}"),
        "sv" to listOf("Hur tidigt det varnas", "Vägarbeten, köer och olyckor. Du varnas igen strax innan, och avstängda vägar varnas det alltid tidigt för", ", {0} långt", "{0} de närmaste {1}"),
        "kn" to listOf("ಎಷ್ಟು ಮುಂಚೆ ಎಚ್ಚರಿಸಬೇಕು", "ರಸ್ತೆ ಕಾಮಗಾರಿ, ಟ್ರಾಫಿಕ್ ಮತ್ತು ಅಪಘಾತಗಳು. ಪ್ರತಿಯೊಂದಕ್ಕೂ ಸ್ವಲ್ಪ ಮೊದಲು ಮತ್ತೆ ಎಚ್ಚರಿಸಲಾಗುತ್ತದೆ, ಮುಚ್ಚಿದ ರಸ್ತೆಗಳಿಗೆ ಯಾವಾಗಲೂ ಮುಂಚೆಯೇ", ", {0} ಉದ್ದ", "{0}, ಇನ್ನೂ {1}"),
        "mr" to listOf("किती आधी सूचना द्यावी", "रस्त्याची कामे, वाहतूक कोंडी आणि अपघात. प्रत्येकाच्या अगदी आधी पुन्हा सूचना मिळते, आणि बंद रस्त्यांची सूचना नेहमी लवकर मिळते", ", {0} लांब", "{0}, अजून {1}"),
        "nb" to listOf("Hvor tidlig det varsles", "Veiarbeid, kø og ulykker. Du varsles igjen rett før, og stengte veier varsles alltid tidlig", ", {0} langt", "{0} de neste {1}"),
        "ru" to listOf("Насколько заранее предупреждать", "Дорожные работы, пробки и аварии. Перед самым местом будет второе предупреждение, а о закрытых дорогах всегда сообщается заранее", ", длина {0}", "{0}, ещё {1}"),
        "uk" to listOf("Наскільки завчасно попереджати", "Дорожні роботи, затори та аварії. Перед самим місцем буде друге попередження, а про закриті дороги завжди завчасно", ", довжина {0}", "{0}, ще {1}"),
        "vi" to listOf("Cảnh báo sớm bao nhiêu", "Công trường, kẹt xe và tai nạn. Bạn được cảnh báo lần nữa ngay trước đó, còn đường cấm luôn được báo sớm", ", dài {0}", "{0} trong {1} tới"),
        "ml" to listOf("എത്ര നേരത്തെ മുന്നറിയിപ്പ് നൽകണം", "റോഡ് പണി, ഗതാഗതക്കുരുക്ക്, അപകടങ്ങൾ. ഓരോന്നിനും തൊട്ടുമുമ്പ് വീണ്ടും മുന്നറിയിപ്പ് നൽകും, അടച്ച റോഡുകൾക്ക് എപ്പോഴും നേരത്തെ", ", {0} നീളം", "{0}, ഇനി {1} കൂടി"),
        "ta" to listOf("எவ்வளவு முன்னதாக எச்சரிக்க வேண்டும்", "சாலைப் பணிகள், நெரிசல், விபத்துகள். ஒவ்வொன்றுக்கும் சற்று முன் மீண்டும் எச்சரிக்கப்படும், மூடப்பட்ட சாலைகளுக்கு எப்போதும் முன்னதாகவே", ", {0} நீளம்", "{0}, இன்னும் {1}"),
        "te" to listOf("ఎంత ముందుగా హెచ్చరించాలి", "రోడ్డు పనులు, ట్రాఫిక్ మరియు ప్రమాదాలు. ప్రతిదానికి కొద్దిగా ముందు మళ్లీ హెచ్చరిస్తుంది, మూసిన రోడ్లకు ఎప్పుడూ ముందుగానే", ", {0} పొడవు", "{0}, ఇంకా {1}"),
        "ko" to listOf("얼마나 일찍 알릴지", "도로 공사, 정체, 사고가 해당됩니다. 바로 앞에서 한 번 더 알리고, 통제된 도로는 항상 일찍 알립니다", ", 길이 {0}", "{0}, 앞으로 {1} 계속"),
        "ca" to listOf("Amb quanta antelació avisar", "Obres, trànsit i accidents. Se t'avisa un altre cop just abans, i les carreteres tallades sempre s'avisen aviat", ", {0} de llarg", "{0} durant els pròxims {1}"),
        "mk" to listOf("Колку рано да предупредува", "Работи на патот, метеж и незгоди. Непосредно пред секоја има уште едно предупредување, а за затворени патишта секогаш рано", ", должина {0}", "{0}, уште {1}"),
        "sq" to listOf("Sa herët të paralajmërojë", "Punime në rrugë, trafik dhe aksidente. Paralajmërohesh sërish pak para secilit, dhe për rrugët e mbyllura gjithmonë herët", ", gjatësia {0}", "{0} për {1} e ardhshme"),
        "esar" to listOf("Con cuánta anticipación avisar", "Obras, tránsito y accidentes. Se avisa otra vez justo antes, y las calles cortadas siempre se avisan pronto", ", {0} de largo", "{0} durante los próximos {1}"),
        "esmx" to listOf("Con cuánta anticipación avisar", "Obras, tránsito y accidentes. Se avisa otra vez justo antes, y las calles cortadas siempre se avisan pronto", ", {0} de largo", "{0} durante los próximos {1}"),
    )
}
