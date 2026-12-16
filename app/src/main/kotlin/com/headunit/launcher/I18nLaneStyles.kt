package com.headunit.launcher

/** The Road picture lane style (karthikeyansr-lgtm, #575). */
internal object I18nLaneStyles {
    private val en: List<String> = listOf("Road picture",
        "The road ahead in perspective with the arrows painted on it and the lane you need lit")

    private val t: Map<String, List<String>> get() = mapOf(
        "nl" to listOf("Wegbeeld", "De weg vooruit in perspectief met de pijlen op het wegdek en de rijstrook die je nodig hebt verlicht"),
        "de" to listOf("Straßenbild", "Die Straße voraus in Perspektive, mit auf die Fahrbahn gemalten Pfeilen und der benötigten Spur beleuchtet"),
        "fr" to listOf("Vue de la route", "La route devant en perspective, avec les flèches peintes sur la chaussée et la voie à prendre allumée"),
        "es" to listOf("Imagen de la carretera", "La carretera por delante en perspectiva, con las flechas pintadas en el asfalto y el carril que necesita iluminado"),
        "esar" to listOf("Imagen de la ruta", "La ruta por delante en perspectiva, con las flechas pintadas en el asfalto y el carril que necesitás iluminado"),
        "esmx" to listOf("Imagen de la carretera", "La carretera adelante en perspectiva, con las flechas pintadas en el asfalto y el carril que necesitas iluminado"),
        "it" to listOf("Immagine della strada", "La strada davanti in prospettiva, con le frecce dipinte sull'asfalto e la corsia da usare illuminata"),
        "pt" to listOf("Imagem da estrada", "A estrada à frente em perspetiva, com as setas pintadas no asfalto e a faixa de que precisa iluminada"),
        "ptbr" to listOf("Imagem da estrada", "A estrada à frente em perspectiva, com as setas pintadas no asfalto e a faixa de que você precisa iluminada"),
        "pl" to listOf("Obraz drogi", "Droga przed tobą w perspektywie, ze strzałkami namalowanymi na jezdni i podświetlonym potrzebnym pasem"),
        "th" to listOf("ภาพถนน", "ถนนข้างหน้าแบบเห็นความลึก มีลูกศรทาบนพื้นถนนและช่องทางที่ต้องใช้สว่างขึ้น"),
        "ja" to listOf("道路ビュー", "前方の道路を遠近法で表示し、路面に描かれた矢印と進むべき車線を光らせます"),
        "id" to listOf("Gambar jalan", "Jalan di depan dalam perspektif dengan panah dilukis di jalan dan lajur yang Anda butuhkan menyala"),
        "bg" to listOf("Картина на пътя", "Пътят напред в перспектива със стрелки, изрисувани на платното, и осветената лента, която ти трябва"),
        "sl" to listOf("Slika ceste", "Cesta pred vami v perspektivi s puščicami, narisanimi na vozišču, in osvetljenim pasom, ki ga potrebujete"),
        "ro" to listOf("Imaginea drumului", "Drumul din față în perspectivă, cu săgețile pictate pe carosabil și banda de care ai nevoie luminată"),
        "eu" to listOf("Errepidearen irudia", "Aurreko errepidea perspektiban, zoruan margotutako geziekin eta behar duzun erreia argiztatuta"),
        "zh" to listOf("道路畫面", "前方道路以透視呈現，路面畫有箭頭，並點亮你需要的車道"),
        "zhhk" to listOf("道路畫面", "前面道路以透視顯示，路面畫有箭咀，並點亮你需要嘅車道"),
        "zhs" to listOf("道路画面", "前方道路以透视呈现，路面画有箭头，并点亮你需要的车道"),
        "el" to listOf("Εικόνα δρόμου", "Ο δρόμος μπροστά σε προοπτική με βέλη ζωγραφισμένα στο οδόστρωμα και φωτισμένη τη λωρίδα που χρειάζεστε"),
        "cs" to listOf("Obraz silnice", "Silnice před vámi v perspektivě se šipkami namalovanými na vozovce a rozsvíceným pruhem, který potřebujete"),
        "fi" to listOf("Tiekuva", "Edessä oleva tie perspektiivissä, nuolet maalattuina tiehen ja tarvitsemasi kaista valaistuna"),
        "sk" to listOf("Obraz cesty", "Cesta pred vami v perspektíve so šípkami namaľovanými na vozovke a rozsvieteným pruhom, ktorý potrebujete"),
        "da" to listOf("Vejbillede", "Vejen foran i perspektiv med pile malet på vejen og den bane, du skal bruge, lyst op"),
        "hr" to listOf("Slika ceste", "Cesta ispred u perspektivi sa strelicama oslikanim na kolniku i osvijetljenom trakom koja vam treba"),
        "bs" to listOf("Slika puta", "Put ispred u perspektivi sa strelicama ucrtanim na kolovozu i osvijetljenom trakom koja vam treba"),
        "sr" to listOf("Слика пута", "Пут испред у перспективи са стрелицама исцртаним на коловозу и осветљеном траком која вам треба"),
        "ms" to listOf("Gambar jalan", "Jalan di hadapan dalam perspektif dengan anak panah dilukis pada jalan dan lorong yang anda perlukan menyala"),
        "hu" to listOf("Útkép", "Az előttünk lévő út perspektívában, az úttestre festett nyilakkal és a szükséges sáv kivilágítva"),
        "tr" to listOf("Yol görüntüsü", "Öndeki yol perspektifle, yola boyanmış oklarla ve ihtiyacınız olan şerit aydınlatılmış olarak"),
        "ar" to listOf("صورة الطريق", "الطريق أمامك بمنظور مع أسهم مرسومة على الأسفلت والمسار الذي تحتاجه مضاء"),
        "he" to listOf("תמונת כביש", "הכביש שלפנים בפרספקטיבה עם חיצים מצוירים על הכביש והנתיב שאתה צריך מואר"),
        "ur" to listOf("سڑک کی تصویر", "آگے کی سڑک تناظر میں، سڑک پر بنے تیروں اور آپ کی مطلوبہ لین کے روشن ہونے کے ساتھ"),
        "sv" to listOf("Vägbild", "Vägen framför i perspektiv med pilar målade på vägen och den fil du behöver upplyst"),
        "kn" to listOf("ರಸ್ತೆ ಚಿತ್ರ", "ಮುಂದಿರುವ ರಸ್ತೆ ದೃಷ್ಟಿಕೋನದಲ್ಲಿ, ರಸ್ತೆಯ ಮೇಲೆ ಬಿಡಿಸಿದ ಬಾಣಗಳು ಮತ್ತು ನಿಮಗೆ ಬೇಕಾದ ಲೇನ್ ಬೆಳಗಿರುತ್ತದೆ"),
        "mr" to listOf("रस्त्याचे चित्र", "पुढचा रस्ता दृष्टिकोनात, रस्त्यावर रंगवलेले बाण आणि तुम्हाला हवी ती लेन उजळलेली"),
        "nb" to listOf("Veibilde", "Veien foran i perspektiv med piler malt på veien og kjørefeltet du trenger opplyst"),
        "ru" to listOf("Картина дороги", "Дорога впереди в перспективе, со стрелками, нарисованными на асфальте, и подсвеченной нужной полосой"),
        "uk" to listOf("Картина дороги", "Дорога попереду в перспективі зі стрілками, намальованими на асфальті, і підсвіченою потрібною смугою"),
        "vi" to listOf("Hình ảnh đường", "Con đường phía trước theo phối cảnh, mũi tên sơn trên mặt đường và làn bạn cần được thắp sáng"),
        "ml" to listOf("റോഡ് ചിത്രം", "മുന്നിലെ റോഡ് വീക്ഷണത്തിൽ, റോഡിൽ വരച്ച അമ്പുകളും നിങ്ങൾക്കാവശ്യമായ ലെയ്നും തെളിഞ്ഞിരിക്കും"),
        "ta" to listOf("சாலைப் படம்", "முன்னால் உள்ள சாலை முன்னோக்கில், சாலையில் வரையப்பட்ட அம்புகளுடனும் உங்களுக்குத் தேவையான பாதை ஒளிர்ந்தும்"),
        "te" to listOf("రోడ్డు చిత్రం", "ముందున్న రోడ్డు దృక్కోణంలో, రోడ్డుపై గీసిన బాణాలు మరియు మీకు కావలసిన లేన్ వెలిగి ఉంటుంది"),
        "ko" to listOf("도로 그림", "전방 도로를 원근감 있게 보여 주며, 노면에 그려진 화살표와 필요한 차선이 밝게 켜집니다"),
        "ca" to listOf("Imatge de la carretera", "La carretera al davant en perspectiva, amb les fletxes pintades a l'asfalt i el carril que necessiteu il·luminat"),
        "mk" to listOf("Слика на патот", "Патот пред вас во перспектива со стрелки насликани на коловозот и осветлена лента што ви треба"),
    )

    fun rows(code: String): List<Pair<String, String>> {
        val x = t[code] ?: return emptyList()
        return en.zip(x)
    }
}
