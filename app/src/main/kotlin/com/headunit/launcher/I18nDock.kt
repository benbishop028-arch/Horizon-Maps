package com.headunit.launcher

/** Hand-written: the Horizon app theme, and Groceries among the find buttons. */
internal object I18nDock {
    private val keys = listOf(
        "Horizon: rounded cards and one small dock of buttons. Android Auto keeps its own look",
        "Groceries",
        "Groceries nearby"
    )

    private val t: Map<String, List<String>> get() = mapOf(
        "nl" to listOf("Horizon: ronde kaarten en één klein dock met knoppen. Android Auto houdt zijn eigen uiterlijk", "Boodschappen", "Supermarkten in de buurt"),
        "de" to listOf("Horizon: runde Karten und ein kleines Dock mit Tasten. Android Auto behält sein Aussehen", "Einkauf", "Supermärkte in der Nähe"),
        "fr" to listOf("Horizon : cartes arrondies et un petit dock de boutons. Android Auto garde son apparence", "Courses", "Supermarchés à proximité"),
        "es" to listOf("Horizon: tarjetas redondeadas y un pequeño dock de botones. Android Auto conserva su aspecto", "Supermercado", "Supermercados cerca"),
        "esar" to listOf("Horizon: tarjetas redondeadas y un pequeño dock de botones. Android Auto conserva su aspecto", "Supermercado", "Supermercados cerca"),
        "esmx" to listOf("Horizon: tarjetas redondeadas y un pequeño dock de botones. Android Auto conserva su aspecto", "Supermercado", "Supermercados cerca"),
        "it" to listOf("Horizon: schede arrotondate e un piccolo dock di pulsanti. Android Auto mantiene il suo aspetto", "Spesa", "Supermercati vicini"),
        "pt" to listOf("Horizon: cartões arredondados e um pequeno dock de botões. O Android Auto mantém o seu aspeto", "Compras", "Supermercados por perto"),
        "ptbr" to listOf("Horizon: cartões arredondados e um pequeno dock de botões. O Android Auto mantém sua aparência", "Mercado", "Mercados por perto"),
        "pl" to listOf("Horizon: zaokrąglone karty i jeden mały dok z przyciskami. Android Auto zachowuje swój wygląd", "Zakupy", "Sklepy spożywcze w pobliżu"),
        "th" to listOf("Horizon: การ์ดมุมโค้งและแถบปุ่มเล็กหนึ่งแถบ Android Auto คงรูปแบบเดิม", "ของชำ", "ร้านของชำใกล้เคียง"),
        "ja" to listOf("Horizon：丸みのあるカードと小さなボタンのドック。Android Autoの見た目は変わりません", "スーパー", "近くのスーパー"),
        "id" to listOf("Horizon: kartu membulat dan satu dok tombol kecil. Android Auto tetap dengan tampilannya", "Belanja", "Toko bahan makanan terdekat"),
        "bg" to listOf("Horizon: заоблени карти и един малък док с бутони. Android Auto запазва своя вид", "Хранителни стоки", "Супермаркети наблизо"),
        "sl" to listOf("Horizon: zaobljene kartice in en majhen dok z gumbi. Android Auto ohrani svoj videz", "Živila", "Trgovine z živili v bližini"),
        "ro" to listOf("Horizon: carduri rotunjite și un mic dock de butoane. Android Auto își păstrează aspectul", "Alimente", "Supermarketuri în apropiere"),
        "eu" to listOf("Horizon: karta biribilduak eta botoien dock txiki bat. Android Autok bere itxurari eusten dio", "Janariak", "Supermerkatuak gertu"),
        "zh" to listOf("Horizon：圓角卡片與一個小型按鈕列。Android Auto 維持原有外觀", "超市", "附近的超市"),
        "zhhk" to listOf("Horizon：圓角卡片與一個小型按鈕列。Android Auto 維持原有外觀", "超市", "附近的超市"),
        "zhs" to listOf("Horizon：圆角卡片和一个小按钮栏。Android Auto 保持原有外观", "超市", "附近的超市"),
        "el" to listOf("Horizon: στρογγυλεμένες κάρτες και μία μικρή μπάρα κουμπιών. Το Android Auto διατηρεί την εμφάνισή του", "Τρόφιμα", "Σούπερ μάρκετ κοντά"),
        "cs" to listOf("Horizon: zaoblené karty a jeden malý dok s tlačítky. Android Auto si ponechá svůj vzhled", "Potraviny", "Potraviny v okolí"),
        "fi" to listOf("Horizon: pyöristetyt kortit ja yksi pieni painiketelakka. Android Auto säilyttää ulkoasunsa", "Ruokakaupat", "Ruokakaupat lähellä"),
        "sk" to listOf("Horizon: zaoblené karty a jeden malý dok s tlačidlami. Android Auto si ponechá svoj vzhľad", "Potraviny", "Potraviny v okolí"),
        "da" to listOf("Horizon: afrundede kort og én lille dok med knapper. Android Auto beholder sit udseende", "Dagligvarer", "Supermarkeder i nærheden"),
        "hr" to listOf("Horizon: zaobljene kartice i jedna mala traka s gumbima. Android Auto zadržava svoj izgled", "Namirnice", "Trgovine namirnicama u blizini"),
        "ms" to listOf("Horizon: kad membulat dan satu dok butang kecil. Android Auto mengekalkan rupanya", "Barangan runcit", "Pasar raya berdekatan"),
        "hu" to listOf("Horizon: lekerekített kártyák és egy kis gombdokk. Az Android Auto megtartja a megjelenését", "Élelmiszer", "Élelmiszerboltok a közelben"),
        "tr" to listOf("Horizon: yuvarlatılmış kartlar ve küçük bir düğme doku. Android Auto kendi görünümünü korur", "Market", "Yakındaki marketler"),
        "sr" to listOf("Horizon: zaobljene kartice i jedna mala traka sa dugmadima. Android Auto zadržava svoj izgled", "Namirnice", "Prodavnice namirnica u blizini"),
        "mk" to listOf("Horizon: заоблени картички и една мала лента со копчиња. Android Auto го задржува својот изглед", "Намирници", "Супермаркети во близина"),
        "ar" to listOf("Horizon: بطاقات مستديرة وشريط أزرار صغير واحد. يحتفظ Android Auto بمظهره", "بقالة", "متاجر بقالة قريبة"),
        "he" to listOf("Horizon: כרטיסים מעוגלים וסרגל כפתורים קטן אחד. Android Auto שומר על המראה שלו", "מכולת", "סופרמרקטים בקרבת מקום"),
        "ur" to listOf("Horizon: گول کارڈز اور بٹنوں کا ایک چھوٹا ڈاک۔ Android Auto کی اپنی شکل برقرار رہتی ہے", "گروسری", "قریبی گروسری اسٹورز"),
        "sv" to listOf("Horizon: rundade kort och en liten docka med knappar. Android Auto behåller sitt utseende", "Livsmedel", "Mataffärer i närheten"),
        "bs" to listOf("Horizon: zaobljene kartice i jedna mala traka s dugmadima. Android Auto zadržava svoj izgled", "Namirnice", "Prodavnice namirnica u blizini"),
        "kn" to listOf("Horizon: ದುಂಡಾದ ಕಾರ್ಡ್‌ಗಳು ಮತ್ತು ಬಟನ್‌ಗಳ ಒಂದು ಸಣ್ಣ ಡಾಕ್. Android Auto ತನ್ನ ನೋಟವನ್ನು ಉಳಿಸಿಕೊಳ್ಳುತ್ತದೆ", "ದಿನಸಿ", "ಹತ್ತಿರದ ದಿನಸಿ ಅಂಗಡಿಗಳು"),
        "mr" to listOf("Horizon: गोलाकार कार्डे आणि बटणांचा एक छोटा डॉक. Android Auto चे स्वरूप तसेच राहते", "किराणा", "जवळची किराणा दुकाने"),
        "nb" to listOf("Horizon: avrundede kort og én liten dokk med knapper. Android Auto beholder sitt utseende", "Dagligvarer", "Dagligvarebutikker i nærheten"),
        "ru" to listOf("Horizon: скруглённые карточки и одна небольшая панель кнопок. Android Auto сохраняет свой вид", "Продукты", "Продуктовые магазины рядом"),
        "uk" to listOf("Horizon: заокруглені картки й одна невелика панель кнопок. Android Auto зберігає свій вигляд", "Продукти", "Продуктові магазини поруч"),
        "vi" to listOf("Horizon: thẻ bo tròn và một thanh nút nhỏ. Android Auto giữ nguyên giao diện", "Tạp hóa", "Siêu thị gần đây"),
        "ml" to listOf("Horizon: വൃത്താകൃതിയിലുള്ള കാർഡുകളും ബട്ടണുകളുടെ ഒരു ചെറിയ ഡോക്കും. Android Auto അതിന്റെ രൂപം നിലനിർത്തുന്നു", "പലചരക്ക്", "അടുത്തുള്ള പലചരക്ക് കടകൾ"),
        "ta" to listOf("Horizon: வட்டமான அட்டைகள் மற்றும் பொத்தான்களின் ஒரு சிறிய டாக். Android Auto அதன் தோற்றத்தை வைத்திருக்கும்", "மளிகை", "அருகிலுள்ள மளிகைக் கடைகள்"),
        "ko" to listOf("Horizon: 둥근 카드와 작은 버튼 독 하나. Android Auto는 기존 모습을 유지합니다", "식료품", "주변 식료품점"),
        "ca" to listOf("Horizon: targetes arrodonides i un petit dock de botons. Android Auto conserva el seu aspecte", "Queviures", "Supermercats a prop"),
        "sq" to listOf("Horizon: karta të rrumbullakosura dhe një dok i vogël me butona. Android Auto ruan pamjen e vet", "Ushqimore", "Supermarkete afër"),
        "te" to listOf("Horizon: గుండ్రని కార్డులు మరియు బటన్ల ఒక చిన్న డాక్. Android Auto తన రూపాన్ని నిలుపుకుంటుంది", "కిరాణా", "సమీపంలోని కిరాణా దుకాణాలు")
    )

    fun rows(code: String): List<Pair<String, String>> = t[code]?.let { keys.zip(it) } ?: emptyList()
}
