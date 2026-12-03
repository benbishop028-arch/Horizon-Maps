package com.headunit.launcher

/** The Road picture and Modern lane styles (karthikeyansr-lgtm, #575). */
internal object I18nLaneStyles {
    private val en: List<String> = listOf("Road picture", "Modern",
        "The road ahead in perspective with the arrows painted on it and the lane you need lit",
        "A slim glass bar of rounded lanes; the lanes you can take light up")

    private val t: Map<String, List<String>> = mapOf(
        "nl" to listOf("Wegbeeld", "Modern", "De weg vooruit in perspectief met de pijlen op het wegdek en de rijstrook die je nodig hebt verlicht", "Een smalle glazen balk met afgeronde rijstroken; de rijstroken die je kunt nemen lichten op"),
        "de" to listOf("Straßenbild", "Modern", "Die Straße voraus in Perspektive, mit auf die Fahrbahn gemalten Pfeilen und der benötigten Spur beleuchtet", "Eine schmale Glasleiste mit abgerundeten Spuren; die Spuren, die du nehmen kannst, leuchten"),
        "fr" to listOf("Vue de la route", "Moderne", "La route devant en perspective, avec les flèches peintes sur la chaussée et la voie à prendre allumée", "Une fine barre de verre aux voies arrondies ; les voies utilisables s'allument"),
        "es" to listOf("Imagen de la carretera", "Moderno", "La carretera por delante en perspectiva, con las flechas pintadas en el asfalto y el carril que necesita iluminado", "Una barra de cristal fina con carriles redondeados; los carriles que puede tomar se iluminan"),
        "esar" to listOf("Imagen de la ruta", "Moderno", "La ruta por delante en perspectiva, con las flechas pintadas en el asfalto y el carril que necesitás iluminado", "Una barra de vidrio fina con carriles redondeados; los carriles que podés tomar se iluminan"),
        "esmx" to listOf("Imagen de la carretera", "Moderno", "La carretera adelante en perspectiva, con las flechas pintadas en el asfalto y el carril que necesitas iluminado", "Una barra de cristal delgada con carriles redondeados; los carriles que puedes tomar se iluminan"),
        "it" to listOf("Immagine della strada", "Moderno", "La strada davanti in prospettiva, con le frecce dipinte sull'asfalto e la corsia da usare illuminata", "Una barra di vetro sottile con corsie arrotondate; le corsie che puoi prendere si illuminano"),
        "pt" to listOf("Imagem da estrada", "Moderno", "A estrada à frente em perspetiva, com as setas pintadas no asfalto e a faixa de que precisa iluminada", "Uma barra de vidro fina com faixas arredondadas; as faixas que pode usar acendem-se"),
        "ptbr" to listOf("Imagem da estrada", "Moderno", "A estrada à frente em perspectiva, com as setas pintadas no asfalto e a faixa de que você precisa iluminada", "Uma barra de vidro fina com faixas arredondadas; as faixas que você pode usar se acendem"),
        "pl" to listOf("Obraz drogi", "Nowoczesny", "Droga przed tobą w perspektywie, ze strzałkami namalowanymi na jezdni i podświetlonym potrzebnym pasem", "Wąski szklany pasek z zaokrąglonymi pasami; pasy, z których możesz skorzystać, się podświetlają"),
        "th" to listOf("ภาพถนน", "ทันสมัย", "ถนนข้างหน้าแบบเห็นความลึก มีลูกศรทาบนพื้นถนนและช่องทางที่ต้องใช้สว่างขึ้น", "แถบกระจกบางพร้อมช่องทางมนๆ ช่องทางที่ไปได้จะสว่างขึ้น"),
        "ja" to listOf("道路ビュー", "モダン", "前方の道路を遠近法で表示し、路面に描かれた矢印と進むべき車線を光らせます", "丸みのある車線を並べた細いガラス調のバー。進める車線が光ります"),
        "id" to listOf("Gambar jalan", "Modern", "Jalan di depan dalam perspektif dengan panah dilukis di jalan dan lajur yang Anda butuhkan menyala", "Bilah kaca tipis dengan lajur bulat; lajur yang bisa Anda ambil menyala"),
        "bg" to listOf("Картина на пътя", "Модерен", "Пътят напред в перспектива със стрелки, изрисувани на платното, и осветената лента, която ти трябва", "Тясна стъклена лента със заоблени ленти; лентите, които можеш да ползваш, светват"),
        "sl" to listOf("Slika ceste", "Sodoben", "Cesta pred vami v perspektivi s puščicami, narisanimi na vozišču, in osvetljenim pasom, ki ga potrebujete", "Ozek steklen trak z zaobljenimi pasovi; pasovi, ki jih lahko uporabite, zasvetijo"),
        "ro" to listOf("Imaginea drumului", "Modern", "Drumul din față în perspectivă, cu săgețile pictate pe carosabil și banda de care ai nevoie luminată", "O bară subțire de sticlă cu benzi rotunjite; benzile pe care le poți lua se aprind"),
        "eu" to listOf("Errepidearen irudia", "Modernoa", "Aurreko errepidea perspektiban, zoruan margotutako geziekin eta behar duzun erreia argiztatuta", "Beirazko barra mehea erreia biribilduekin; har ditzakezun erreiak argitzen dira"),
        "zh" to listOf("道路畫面", "現代", "前方道路以透視呈現，路面畫有箭頭，並點亮你需要的車道", "細長的玻璃質感條，車道呈圓角；可行駛的車道會亮起"),
        "zhhk" to listOf("道路畫面", "現代", "前面道路以透視顯示，路面畫有箭咀，並點亮你需要嘅車道", "幼身玻璃質感條，車道圓角；可以行嘅車道會亮"),
        "zhs" to listOf("道路画面", "现代", "前方道路以透视呈现，路面画有箭头，并点亮你需要的车道", "细长的玻璃质感条，车道呈圆角；可行驶的车道会亮起"),
        "el" to listOf("Εικόνα δρόμου", "Μοντέρνο", "Ο δρόμος μπροστά σε προοπτική με βέλη ζωγραφισμένα στο οδόστρωμα και φωτισμένη τη λωρίδα που χρειάζεστε", "Μια λεπτή γυάλινη μπάρα με στρογγυλεμένες λωρίδες· οι λωρίδες που μπορείτε να πάρετε φωτίζονται"),
        "cs" to listOf("Obraz silnice", "Moderní", "Silnice před vámi v perspektivě se šipkami namalovanými na vozovce a rozsvíceným pruhem, který potřebujete", "Úzký skleněný pruh se zaoblenými pruhy; pruhy, které můžete použít, se rozsvítí"),
        "fi" to listOf("Tiekuva", "Moderni", "Edessä oleva tie perspektiivissä, nuolet maalattuina tiehen ja tarvitsemasi kaista valaistuna", "Kapea lasimainen palkki pyöristetyillä kaistoilla; kaistat, joita voit käyttää, syttyvät"),
        "sk" to listOf("Obraz cesty", "Moderný", "Cesta pred vami v perspektíve so šípkami namaľovanými na vozovke a rozsvieteným pruhom, ktorý potrebujete", "Úzky sklenený pruh so zaoblenými pruhmi; pruhy, ktoré môžete použiť, sa rozsvietia"),
        "da" to listOf("Vejbillede", "Moderne", "Vejen foran i perspektiv med pile malet på vejen og den bane, du skal bruge, lyst op", "En smal glasbjælke med afrundede baner; de baner, du kan bruge, lyser op"),
        "hr" to listOf("Slika ceste", "Moderno", "Cesta ispred u perspektivi sa strelicama oslikanim na kolniku i osvijetljenom trakom koja vam treba", "Uska staklena traka sa zaobljenim trakama; trake koje možete koristiti svijetle"),
        "bs" to listOf("Slika puta", "Moderno", "Put ispred u perspektivi sa strelicama ucrtanim na kolovozu i osvijetljenom trakom koja vam treba", "Uska staklena traka sa zaobljenim trakama; trake koje možete koristiti svijetle"),
        "sr" to listOf("Слика пута", "Модерно", "Пут испред у перспективи са стрелицама исцртаним на коловозу и осветљеном траком која вам треба", "Уска стаклена трака са заобљеним тракама; траке које можете користити светле"),
        "ms" to listOf("Gambar jalan", "Moden", "Jalan di hadapan dalam perspektif dengan anak panah dilukis pada jalan dan lorong yang anda perlukan menyala", "Bar kaca nipis dengan lorong bulat; lorong yang boleh anda ambil menyala"),
        "hu" to listOf("Útkép", "Modern", "Az előttünk lévő út perspektívában, az úttestre festett nyilakkal és a szükséges sáv kivilágítva", "Keskeny üvegsáv lekerekített sávokkal; a használható sávok kivilágosodnak"),
        "tr" to listOf("Yol görüntüsü", "Modern", "Öndeki yol perspektifle, yola boyanmış oklarla ve ihtiyacınız olan şerit aydınlatılmış olarak", "Yuvarlak şeritlerden oluşan ince bir cam çubuk; kullanabileceğiniz şeritler yanar"),
        "ar" to listOf("صورة الطريق", "عصري", "الطريق أمامك بمنظور مع أسهم مرسومة على الأسفلت والمسار الذي تحتاجه مضاء", "شريط زجاجي رفيع بمسارات مستديرة؛ المسارات التي يمكنك سلوكها تضيء"),
        "he" to listOf("תמונת כביש", "מודרני", "הכביש שלפנים בפרספקטיבה עם חיצים מצוירים על הכביש והנתיב שאתה צריך מואר", "פס זכוכית דק עם נתיבים מעוגלים; הנתיבים שאפשר לנסוע בהם נדלקים"),
        "ur" to listOf("سڑک کی تصویر", "جدید", "آگے کی سڑک تناظر میں، سڑک پر بنے تیروں اور آپ کی مطلوبہ لین کے روشن ہونے کے ساتھ", "گول لینز کے ساتھ ایک پتلی شیشے کی پٹی؛ جو لینز آپ لے سکتے ہیں وہ روشن ہو جاتی ہیں"),
        "sv" to listOf("Vägbild", "Modern", "Vägen framför i perspektiv med pilar målade på vägen och den fil du behöver upplyst", "Ett smalt glasband med rundade filer; de filer du kan ta lyser upp"),
        "kn" to listOf("ರಸ್ತೆ ಚಿತ್ರ", "ಆಧುನಿಕ", "ಮುಂದಿರುವ ರಸ್ತೆ ದೃಷ್ಟಿಕೋನದಲ್ಲಿ, ರಸ್ತೆಯ ಮೇಲೆ ಬಿಡಿಸಿದ ಬಾಣಗಳು ಮತ್ತು ನಿಮಗೆ ಬೇಕಾದ ಲೇನ್ ಬೆಳಗಿರುತ್ತದೆ", "ದುಂಡಾದ ಲೇನ್‌ಗಳ ತೆಳು ಗಾಜಿನ ಪಟ್ಟಿ; ನೀವು ತೆಗೆದುಕೊಳ್ಳಬಹುದಾದ ಲೇನ್‌ಗಳು ಬೆಳಗುತ್ತವೆ"),
        "mr" to listOf("रस्त्याचे चित्र", "आधुनिक", "पुढचा रस्ता दृष्टिकोनात, रस्त्यावर रंगवलेले बाण आणि तुम्हाला हवी ती लेन उजळलेली", "गोलाकार लेन असलेली पातळ काचेची पट्टी; तुम्ही घेऊ शकता त्या लेन उजळतात"),
        "nb" to listOf("Veibilde", "Moderne", "Veien foran i perspektiv med piler malt på veien og kjørefeltet du trenger opplyst", "En smal glasslinje med avrundede kjørefelt; feltene du kan bruke lyser opp"),
        "ru" to listOf("Картина дороги", "Современный", "Дорога впереди в перспективе, со стрелками, нарисованными на асфальте, и подсвеченной нужной полосой", "Тонкая стеклянная полоса со скруглёнными полосами; доступные вам полосы загораются"),
        "uk" to listOf("Картина дороги", "Сучасний", "Дорога попереду в перспективі зі стрілками, намальованими на асфальті, і підсвіченою потрібною смугою", "Тонка скляна смужка із заокругленими смугами; доступні вам смуги підсвічуються"),
        "vi" to listOf("Hình ảnh đường", "Hiện đại", "Con đường phía trước theo phối cảnh, mũi tên sơn trên mặt đường và làn bạn cần được thắp sáng", "Thanh kính mỏng với các làn bo tròn; những làn bạn có thể đi sẽ sáng lên"),
        "ml" to listOf("റോഡ് ചിത്രം", "ആധുനികം", "മുന്നിലെ റോഡ് വീക്ഷണത്തിൽ, റോഡിൽ വരച്ച അമ്പുകളും നിങ്ങൾക്കാവശ്യമായ ലെയ്നും തെളിഞ്ഞിരിക്കും", "വൃത്താകൃതിയിലുള്ള ലെയ്നുകളുള്ള നേർത്ത ഗ്ലാസ് ബാർ; നിങ്ങൾക്ക് എടുക്കാവുന്ന ലെയ്നുകൾ തെളിയും"),
        "ta" to listOf("சாலைப் படம்", "நவீனம்", "முன்னால் உள்ள சாலை முன்னோக்கில், சாலையில் வரையப்பட்ட அம்புகளுடனும் உங்களுக்குத் தேவையான பாதை ஒளிர்ந்தும்", "வட்டமான பாதைகளுடன் மெல்லிய கண்ணாடிப் பட்டை; நீங்கள் எடுக்கக்கூடிய பாதைகள் ஒளிரும்"),
        "te" to listOf("రోడ్డు చిత్రం", "ఆధునిక", "ముందున్న రోడ్డు దృక్కోణంలో, రోడ్డుపై గీసిన బాణాలు మరియు మీకు కావలసిన లేన్ వెలిగి ఉంటుంది", "గుండ్రని లేన్‌లతో సన్నని గాజు బార్; మీరు తీసుకోగల లేన్‌లు వెలుగుతాయి"),
        "ko" to listOf("도로 그림", "모던", "전방 도로를 원근감 있게 보여 주며, 노면에 그려진 화살표와 필요한 차선이 밝게 켜집니다", "둥근 차선이 있는 얇은 유리 막대. 갈 수 있는 차선이 켜집니다"),
        "ca" to listOf("Imatge de la carretera", "Modern", "La carretera al davant en perspectiva, amb les fletxes pintades a l'asfalt i el carril que necessiteu il·luminat", "Una barra de vidre fina amb carrils arrodonits; els carrils que podeu agafar s'il·luminen"),
        "mk" to listOf("Слика на патот", "Модерно", "Патот пред вас во перспектива со стрелки насликани на коловозот и осветлена лента што ви треба", "Тесна стаклена лента со заоблени ленти; лентите што можете да ги користите светат"),
    )

    fun rows(code: String): List<Pair<String, String>> {
        val x = t[code] ?: return emptyList()
        return en.zip(x)
    }
}
