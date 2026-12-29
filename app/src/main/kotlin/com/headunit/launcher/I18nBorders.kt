package com.headunit.launcher

/** "Welcome to Texas". Where a language changes a name after "to", it says "Welcome: Texas" instead. */
internal object I18nBorders {
    private val keys = listOf("Welcome to {0}", "Emergency {0}", "Welcome to a new state or country", "A message when you cross into another state, region or country. Said out loud too while navigating")

    private val t: Map<String, List<String>> get() = mapOf(
        "nl" to listOf("Welkom in {0}", "Noodnummer {0}", "Melding bij een nieuwe regio of nieuw land", "Een bericht als je een andere staat, regio of een ander land binnenrijdt. Tijdens navigatie ook uitgesproken"),
        "de" to listOf("Willkommen: {0}", "Notruf {0}", "Willkommen in neuer Region oder neuem Land", "Eine Meldung, wenn du in ein anderes Bundesland, eine andere Region oder ein anderes Land fährst. Bei aktiver Navigation auch gesprochen"),
        "fr" to listOf("Bienvenue : {0}", "Urgences {0}", "Bienvenue dans une nouvelle région ou un nouveau pays", "Un message quand vous entrez dans un autre État, une autre région ou un autre pays. Annoncé aussi à voix haute pendant la navigation"),
        "es" to listOf("Bienvenido a {0}", "Emergencias {0}", "Bienvenida a una nueva región o país", "Un mensaje al entrar en otro estado, región o país. También en voz alta durante la navegación"),
        "esar" to listOf("Bienvenido a {0}", "Emergencias {0}", "Bienvenida a una nueva región o país", "Un mensaje al entrar en otra provincia, región o país. También en voz alta durante la navegación"),
        "esmx" to listOf("Bienvenido a {0}", "Emergencias {0}", "Bienvenida a un nuevo estado o país", "Un mensaje al entrar en otro estado, región o país. También en voz alta durante la navegación"),
        "it" to listOf("Benvenuto: {0}", "Emergenza {0}", "Benvenuto in una nuova regione o paese", "Un messaggio quando entri in un altro stato, regione o paese. Anche a voce durante la navigazione"),
        "pt" to listOf("Bem-vindo: {0}", "Emergência {0}", "Boas-vindas a uma nova região ou país", "Uma mensagem ao entrar noutro estado, região ou país. Também em voz alta durante a navegação"),
        "ptbr" to listOf("Bem-vindo: {0}", "Emergência {0}", "Boas-vindas a um novo estado ou país", "Uma mensagem ao entrar em outro estado, região ou país. Também em voz alta durante a navegação"),
        "pl" to listOf("Witamy: {0}", "Numer alarmowy {0}", "Powitanie w nowym regionie lub kraju", "Komunikat po wjeździe do innego stanu, regionu lub kraju. Podczas nawigacji także głosowo"),
        "th" to listOf("ยินดีต้อนรับสู่ {0}", "ฉุกเฉิน {0}", "ข้อความต้อนรับสู่ภูมิภาคหรือประเทศใหม่", "ข้อความเมื่อคุณเข้าสู่รัฐ จังหวัด หรือประเทศอื่น และพูดออกเสียงขณะนำทาง"),
        "ja" to listOf("{0}へようこそ", "緊急 {0}", "新しい地域や国に入ったときのメッセージ", "別の州・地域・国に入るとメッセージを表示します。ナビ中は音声でもお知らせします"),
        "id" to listOf("Selamat datang di {0}", "Darurat {0}", "Selamat datang di wilayah atau negara baru", "Pesan saat Anda memasuki negara bagian, wilayah, atau negara lain. Juga diucapkan saat navigasi"),
        "bg" to listOf("Добре дошли: {0}", "Спешен номер {0}", "Добре дошли в нова област или държава", "Съобщение, когато влезете в друг щат, област или държава. По време на навигация и гласово"),
        "sl" to listOf("Dobrodošli: {0}", "Klic v sili {0}", "Dobrodošlica v novi regiji ali državi", "Sporočilo, ko vstopite v drugo zvezno državo, regijo ali državo. Med navigacijo tudi glasovno"),
        "ro" to listOf("Bun venit: {0}", "Urgențe {0}", "Bun venit într-o regiune sau țară nouă", "Un mesaj când intri în alt stat, regiune sau țară. Rostit și cu voce tare în timpul navigării"),
        "eu" to listOf("Ongi etorri: {0}", "Larrialdiak {0}", "Ongietorria eskualde edo herrialde berri batera", "Mezu bat beste estatu, eskualde edo herrialde batera sartzean. Nabigatzean ozen ere esaten da"),
        "zh" to listOf("歡迎來到{0}", "緊急電話 {0}", "進入新地區或國家時顯示歡迎訊息", "進入另一個州、地區或國家時顯示訊息，導航時也會語音播報"),
        "zhhk" to listOf("歡迎來到{0}", "緊急電話 {0}", "進入新地區或國家時顯示歡迎訊息", "進入另一個州、地區或國家時顯示訊息，導航時亦會語音播報"),
        "zhs" to listOf("欢迎来到{0}", "紧急电话 {0}", "进入新地区或国家时显示欢迎信息", "进入另一个州、地区或国家时显示信息，导航时也会语音播报"),
        "el" to listOf("Καλώς ήρθατε: {0}", "Έκτακτη ανάγκη {0}", "Καλωσόρισμα σε νέα περιοχή ή χώρα", "Μήνυμα όταν μπαίνετε σε άλλη πολιτεία, περιφέρεια ή χώρα. Και με φωνή κατά την πλοήγηση"),
        "cs" to listOf("Vítejte: {0}", "Tísňová linka {0}", "Uvítání v novém regionu nebo zemi", "Zpráva při vjezdu do jiného státu, regionu nebo země. Při navigaci i hlasem"),
        "fi" to listOf("Tervetuloa: {0}", "Hätänumero {0}", "Tervetuloa uudelle alueelle tai uuteen maahan", "Viesti, kun saavut toiseen osavaltioon, alueelle tai maahan. Navigoitaessa myös ääneen"),
        "sk" to listOf("Vitajte: {0}", "Tiesňová linka {0}", "Privítanie v novom regióne alebo krajine", "Správa pri vstupe do iného štátu, regiónu alebo krajiny. Pri navigácii aj hlasom"),
        "da" to listOf("Velkommen til {0}", "Nødnummer {0}", "Velkommen til en ny region eller et nyt land", "En besked, når du kører ind i en anden stat, region eller et andet land. Siges også højt under navigation"),
        "hr" to listOf("Dobro došli: {0}", "Hitni broj {0}", "Dobrodošlica u novoj regiji ili državi", "Poruka kad uđete u drugu saveznu državu, regiju ili zemlju. Tijekom navigacije i glasom"),
        "bs" to listOf("Dobro došli: {0}", "Hitni broj {0}", "Dobrodošlica u novoj regiji ili državi", "Poruka kada uđete u drugu saveznu državu, regiju ili zemlju. Tokom navigacije i glasom"),
        "sr" to listOf("Добро дошли: {0}", "Хитни број {0}", "Добродошлица у новом региону или држави", "Порука када уђете у другу савезну државу, регион или земљу. Током навигације и гласом"),
        "ms" to listOf("Selamat datang ke {0}", "Kecemasan {0}", "Selamat datang ke wilayah atau negara baharu", "Mesej apabila anda memasuki negeri, wilayah atau negara lain. Juga disebut semasa navigasi"),
        "hu" to listOf("Üdvözöljük: {0}", "Segélyhívó {0}", "Üdvözlés új régióban vagy országban", "Üzenet, amikor másik államba, régióba vagy országba lépsz. Navigálás közben hangosan is"),
        "tr" to listOf("Hoş geldiniz: {0}", "Acil {0}", "Yeni bölge veya ülkeye hoş geldiniz", "Başka bir eyalete, bölgeye veya ülkeye girdiğinizde bir mesaj. Navigasyon sırasında sesli de söylenir"),
        "ar" to listOf("مرحبًا بك في {0}", "الطوارئ {0}", "الترحيب عند دخول منطقة أو بلد جديد", "رسالة عند دخولك ولاية أو منطقة أو بلدًا آخر، وتُقال بصوت عالٍ أثناء الملاحة"),
        "he" to listOf("ברוכים הבאים: {0}", "חירום {0}", "ברכה בכניסה לאזור או למדינה חדשה", "הודעה כשנכנסים למדינה או לאזור אחר. נאמרת גם בקול בזמן ניווט"),
        "ur" to listOf("{0} میں خوش آمدید", "ہنگامی {0}", "نئے علاقے یا ملک میں خوش آمدید", "جب آپ کسی اور ریاست، علاقے یا ملک میں داخل ہوں تو پیغام۔ نیویگیشن کے دوران آواز میں بھی"),
        "sv" to listOf("Välkommen till {0}", "Nödnummer {0}", "Välkommen till en ny region eller ett nytt land", "Ett meddelande när du kör in i en annan delstat, region eller ett annat land. Sägs även högt under navigering"),
        "kn" to listOf("{0}ಗೆ ಸ್ವಾಗತ", "ತುರ್ತು {0}", "ಹೊಸ ರಾಜ್ಯ ಅಥವಾ ದೇಶಕ್ಕೆ ಸ್ವಾಗತ", "ನೀವು ಬೇರೆ ರಾಜ್ಯ, ಪ್ರದೇಶ ಅಥವಾ ದೇಶವನ್ನು ಪ್ರವೇಶಿಸಿದಾಗ ಸಂದೇಶ. ನ್ಯಾವಿಗೇಷನ್ ವೇಳೆ ಧ್ವನಿಯಲ್ಲೂ ಹೇಳಲಾಗುತ್ತದೆ"),
        "mr" to listOf("{0} मध्ये स्वागत", "आपत्कालीन {0}", "नवीन राज्य किंवा देशात स्वागत", "तुम्ही दुसऱ्या राज्यात, प्रदेशात किंवा देशात प्रवेश करता तेव्हा संदेश. नेव्हिगेशन दरम्यान आवाजातही"),
        "nb" to listOf("Velkommen til {0}", "Nødnummer {0}", "Velkommen til en ny region eller et nytt land", "En melding når du kjører inn i en annen stat, region eller et annet land. Sies også høyt under navigering"),
        "ru" to listOf("Добро пожаловать: {0}", "Экстренный номер {0}", "Приветствие в новом регионе или стране", "Сообщение при въезде в другой штат, регион или страну. Во время навигации — и голосом"),
        "uk" to listOf("Ласкаво просимо: {0}", "Екстрений номер {0}", "Привітання в новому регіоні чи країні", "Повідомлення під час в'їзду до іншого штату, регіону чи країни. Під час навігації — і голосом"),
        "vi" to listOf("Chào mừng đến {0}", "Khẩn cấp {0}", "Chào mừng đến vùng hoặc quốc gia mới", "Thông báo khi bạn vào bang, vùng hoặc quốc gia khác. Cũng được đọc to khi đang dẫn đường"),
        "ml" to listOf("{0}-ലേക്ക് സ്വാഗതം", "അടിയന്തരം {0}", "പുതിയ സംസ്ഥാനത്തേക്കോ രാജ്യത്തേക്കോ സ്വാഗതം", "നിങ്ങൾ മറ്റൊരു സംസ്ഥാനത്തോ പ്രദേശത്തോ രാജ്യത്തോ പ്രവേശിക്കുമ്പോൾ ഒരു സന്ദേശം. നാവിഗേഷൻ സമയത്ത് ശബ്ദത്തിലും പറയും"),
        "ta" to listOf("{0} உங்களை வரவேற்கிறது", "அவசரம் {0}", "புதிய மாநிலம் அல்லது நாட்டிற்கு வரவேற்பு", "நீங்கள் வேறு மாநிலம், பகுதி அல்லது நாட்டிற்குள் நுழையும்போது ஒரு செய்தி. வழிகாட்டலின் போது குரலிலும் சொல்லப்படும்"),
        "te" to listOf("{0}కు స్వాగతం", "అత్యవసరం {0}", "కొత్త రాష్ట్రం లేదా దేశానికి స్వాగతం", "మీరు మరో రాష్ట్రం, ప్రాంతం లేదా దేశంలోకి ప్రవేశించినప్పుడు సందేశం. నావిగేషన్ సమయంలో వాయిస్‌లో కూడా చెబుతుంది"),
        "ko" to listOf("{0}에 오신 것을 환영합니다", "긴급 {0}", "새 지역 또는 국가 환영 메시지", "다른 주, 지역 또는 국가에 들어가면 메시지를 표시합니다. 내비게이션 중에는 음성으로도 안내합니다"),
        "ca" to listOf("Us donem la benvinguda a {0}", "Emergències {0}", "Benvinguda a una nova regió o país", "Un missatge en entrar en un altre estat, regió o país. També en veu alta durant la navegació"),
        "mk" to listOf("Добредојдовте: {0}", "Итен број {0}", "Добредојде во нов регион или држава", "Порака кога влегувате во друга сојузна држава, регион или земја. За време на навигација и гласовно"),
        "sq" to listOf("Mirë se vini: {0}", "Emergjenca {0}", "Mirëseardhje në një rajon ose vend të ri", "Një mesazh kur hyni në një shtet, rajon ose vend tjetër. Thuhet edhe me zë gjatë navigimit"),
    )

    fun rows(code: String): List<Pair<String, String>> = t[code]?.let { keys.zip(it) } ?: emptyList()
}
