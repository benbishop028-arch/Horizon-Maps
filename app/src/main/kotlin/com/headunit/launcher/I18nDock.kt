package com.headunit.launcher

/** Hand-written: the Horizon app theme, and Groceries among the find buttons. */
internal object I18nDock {
    private val keys = listOf(
        "Horizon: rounded cards and one small dock of buttons",
        "Groceries",
        "Groceries nearby"
    )

    private val t: Map<String, List<String>> get() = mapOf(
        "nl" to listOf("Horizon: afgeronde panelen en een compacte knoppenbalk", "Boodschappen", "Supermarkten in de buurt"),
        "de" to listOf("Horizon: runde Karten und ein kleines Dock mit Tasten", "Einkauf", "Supermärkte in der Nähe"),
        "fr" to listOf("Horizon : cartes arrondies et un petit dock de boutons", "Courses", "Supermarchés à proximité"),
        "es" to listOf("Horizon: tarjetas redondeadas y un pequeño dock de botones", "Supermercado", "Supermercados cerca"),
        "esar" to listOf("Horizon: tarjetas redondeadas y un pequeño dock de botones", "Supermercado", "Supermercados cerca"),
        "esmx" to listOf("Horizon: tarjetas redondeadas y un pequeño dock de botones", "Supermercado", "Supermercados cerca"),
        "it" to listOf("Horizon: schede arrotondate e un piccolo dock di pulsanti", "Spesa", "Supermercati vicini"),
        "pt" to listOf("Horizon: cartões arredondados e um pequeno dock de botões", "Compras", "Supermercados por perto"),
        "ptbr" to listOf("Horizon: cartões arredondados e um pequeno dock de botões", "Mercado", "Mercados por perto"),
        "pl" to listOf("Horizon: zaokrąglone karty i jeden mały dok z przyciskami", "Zakupy", "Sklepy spożywcze w pobliżu"),
        "th" to listOf("Horizon: การ์ดมุมโค้งและแถบปุ่มเล็กหนึ่งแถบ", "ของชำ", "ร้านของชำใกล้เคียง"),
        "ja" to listOf("Horizon：丸みのあるカードと小さなボタンのドック", "スーパー", "近くのスーパー"),
        "id" to listOf("Horizon: kartu membulat dan satu dok tombol kecil", "Belanja", "Toko bahan makanan terdekat"),
        "bg" to listOf("Horizon: заоблени карти и един малък док с бутони", "Хранителни стоки", "Супермаркети наблизо"),
        "sl" to listOf("Horizon: zaobljene kartice in en majhen dok z gumbi", "Živila", "Trgovine z živili v bližini"),
        "ro" to listOf("Horizon: carduri rotunjite și un mic dock de butoane", "Alimente", "Supermarketuri în apropiere"),
        "eu" to listOf("Horizon: karta biribilduak eta botoien dock txiki bat", "Janariak", "Supermerkatuak gertu"),
        "zh" to listOf("Horizon：圓角卡片與一個小型按鈕列", "超市", "附近的超市"),
        "zhhk" to listOf("Horizon：圓角卡片與一個小型按鈕列", "超市", "附近的超市"),
        "zhs" to listOf("Horizon：圆角卡片和一个小按钮栏", "超市", "附近的超市"),
        "el" to listOf("Horizon: στρογγυλεμένες κάρτες και μία μικρή μπάρα κουμπιών", "Τρόφιμα", "Σούπερ μάρκετ κοντά"),
        "cs" to listOf("Horizon: zaoblené karty a jeden malý dok s tlačítky", "Potraviny", "Potraviny v okolí"),
        "fi" to listOf("Horizon: pyöristetyt kortit ja yksi pieni painiketelakka", "Ruokakaupat", "Ruokakaupat lähellä"),
        "sk" to listOf("Horizon: zaoblené karty a jeden malý dok s tlačidlami", "Potraviny", "Potraviny v okolí"),
        "da" to listOf("Horizon: afrundede kort og én lille dok med knapper", "Dagligvarer", "Supermarkeder i nærheden"),
        "hr" to listOf("Horizon: zaobljene kartice i jedna mala traka s gumbima", "Namirnice", "Trgovine namirnicama u blizini"),
        "ms" to listOf("Horizon: kad membulat dan satu dok butang kecil", "Barangan runcit", "Pasar raya berdekatan"),
        "hu" to listOf("Horizon: lekerekített kártyák és egy kis gombdokk", "Élelmiszer", "Élelmiszerboltok a közelben"),
        "tr" to listOf("Horizon: yuvarlatılmış kartlar ve küçük bir düğme doku", "Market", "Yakındaki marketler"),
        "sr" to listOf("Horizon: zaobljene kartice i jedna mala traka sa dugmadima", "Namirnice", "Prodavnice namirnica u blizini"),
        "mk" to listOf("Horizon: заоблени картички и една мала лента со копчиња", "Намирници", "Супермаркети во близина"),
        "ar" to listOf("Horizon: بطاقات مستديرة وشريط أزرار صغير واحد", "بقالة", "متاجر بقالة قريبة"),
        "he" to listOf("Horizon: כרטיסים מעוגלים וסרגל כפתורים קטן אחד", "מכולת", "סופרמרקטים בקרבת מקום"),
        "ur" to listOf("Horizon: گول کارڈز اور بٹنوں کا ایک چھوٹا ڈاک", "گروسری", "قریبی گروسری اسٹورز"),
        "sv" to listOf("Horizon: rundade kort och en liten docka med knappar", "Livsmedel", "Mataffärer i närheten"),
        "bs" to listOf("Horizon: zaobljene kartice i jedna mala traka s dugmadima", "Namirnice", "Prodavnice namirnica u blizini"),
        "kn" to listOf("Horizon: ದುಂಡಾದ ಕಾರ್ಡ್‌ಗಳು ಮತ್ತು ಬಟನ್‌ಗಳ ಒಂದು ಸಣ್ಣ ಡಾಕ್", "ದಿನಸಿ", "ಹತ್ತಿರದ ದಿನಸಿ ಅಂಗಡಿಗಳು"),
        "mr" to listOf("Horizon: गोलाकार कार्डे आणि बटणांचा एक छोटा डॉक", "किराणा", "जवळची किराणा दुकाने"),
        "nb" to listOf("Horizon: avrundede kort og én liten dokk med knapper", "Dagligvarer", "Dagligvarebutikker i nærheten"),
        "ru" to listOf("Horizon: скруглённые карточки и одна небольшая панель кнопок", "Продукты", "Продуктовые магазины рядом"),
        "uk" to listOf("Horizon: заокруглені картки й одна невелика панель кнопок", "Продукти", "Продуктові магазини поруч"),
        "vi" to listOf("Horizon: thẻ bo tròn và một thanh nút nhỏ", "Tạp hóa", "Siêu thị gần đây"),
        "ml" to listOf("Horizon: വൃത്താകൃതിയിലുള്ള കാർഡുകളും ബട്ടണുകളുടെ ഒരു ചെറിയ ഡോക്കും", "പലചരക്ക്", "അടുത്തുള്ള പലചരക്ക് കടകൾ"),
        "ta" to listOf("Horizon: வட்டமான அட்டைகள் மற்றும் பொத்தான்களின் ஒரு சிறிய டாக்", "மளிகை", "அருகிலுள்ள மளிகைக் கடைகள்"),
        "ko" to listOf("Horizon: 둥근 카드와 작은 버튼 독 하나", "식료품", "주변 식료품점"),
        "ca" to listOf("Horizon: targetes arrodonides i un petit dock de botons", "Queviures", "Supermercats a prop"),
        "sq" to listOf("Horizon: karta të rrumbullakosura dhe një dok i vogël me butona", "Ushqimore", "Supermarkete afër"),
        "te" to listOf("Horizon: గుండ్రని కార్డులు మరియు బటన్ల ఒక చిన్న డాక్", "కిరాణా", "సమీపంలోని కిరాణా దుకాణాలు")
    )

    fun rows(code: String): List<Pair<String, String>> = t[code]?.let { keys.zip(it) } ?: emptyList()
}
