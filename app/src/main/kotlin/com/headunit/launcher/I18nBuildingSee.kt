package com.headunit.launcher

/** Settings › Light & 3D: the "3D buildings see-through" slider. Each language: the 4 strings of [en]. */
internal object I18nBuildingSee {
    private val en: List<String> = listOf(
        "3D buildings see-through",
        "How solid the 3D buildings are, all the time. Solid is how they look now.",
        "Solid",
        "Very see-through",
    )

    private val t: Map<String, List<String>> get() = mapOf(
        "nl" to listOf("Transparantie van 3D-gebouwen", "Bepaal hoe doorzichtig de 3D-gebouwen zijn. Massief is de standaardweergave.", "Massief", "Zeer transparant"),
        "de" to listOf("3D-Gebäude durchsichtig", "Wie massiv die 3D-Gebäude immer sind. Massiv ist, wie sie jetzt aussehen.", "Massiv", "Sehr durchsichtig"),
        "fr" to listOf("Bâtiments 3D transparents", "L'opacité des bâtiments 3D, en permanence. Opaque correspond à leur aspect actuel.", "Opaque", "Très transparent"),
        "es" to listOf("Edificios 3D transparentes", "Lo sólidos que son siempre los edificios 3D. Sólido es como se ven ahora.", "Sólido", "Muy transparente"),
        "esar" to listOf("Edificios 3D transparentes", "Qué tan sólidos son siempre los edificios 3D. Sólido es como se ven ahora.", "Sólido", "Muy transparente"),
        "esmx" to listOf("Edificios 3D transparentes", "Qué tan sólidos son siempre los edificios 3D. Sólido es como se ven ahora.", "Sólido", "Muy transparente"),
        "it" to listOf("Edifici 3D trasparenti", "Quanto sono solidi gli edifici 3D, sempre. Solido è il loro aspetto attuale.", "Solido", "Molto trasparente"),
        "pt" to listOf("Edifícios 3D transparentes", "Quão sólidos são sempre os edifícios 3D. Sólido é o aspeto atual.", "Sólido", "Muito transparente"),
        "ptbr" to listOf("Prédios 3D transparentes", "Quão sólidos os prédios 3D ficam o tempo todo. Sólido é como eles estão agora.", "Sólido", "Muito transparente"),
        "pl" to listOf("Przezroczystość budynków 3D", "Jak pełne są zawsze budynki 3D. Pełne to ich obecny wygląd.", "Pełne", "Bardzo przezroczyste"),
        "th" to listOf("อาคาร 3 มิติแบบโปร่งแสง", "ความทึบของอาคาร 3 มิติตลอดเวลา ทึบคือแบบที่เห็นอยู่ตอนนี้", "ทึบ", "โปร่งแสงมาก"),
        "ja" to listOf("3D建物の透明度", "3D建物を常にどれだけ不透明にするか。不透明は現在の見た目です。", "不透明", "とても透明"),
        "id" to listOf("Gedung 3D tembus pandang", "Seberapa padat gedung 3D setiap saat. Padat adalah tampilan saat ini.", "Padat", "Sangat tembus pandang"),
        "bg" to listOf("Прозрачност на 3D сградите", "Колко плътни са 3D сградите през цялото време. Плътни е сегашният им вид.", "Плътни", "Много прозрачни"),
        "sl" to listOf("Prosojnost 3D-stavb", "Kako polne so 3D-stavbe ves čas. Polne je njihov sedanji videz.", "Polne", "Zelo prosojne"),
        "ro" to listOf("Clădiri 3D transparente", "Cât de solide sunt mereu clădirile 3D. Solid este aspectul lor actual.", "Solid", "Foarte transparent"),
        "eu" to listOf("3D eraikin gardenak", "3D eraikinak beti zenbateraino diren trinkoak. Trinkoa da orain duten itxura.", "Trinkoa", "Oso gardena"),
        "zh" to listOf("3D 建築物透明度", "3D 建築物平時有多不透明。不透明就是現在的樣子。", "不透明", "非常透明"),
        "zhhk" to listOf("3D 建築物透明度", "3D 建築物平時有幾不透明。不透明就係而家嘅樣。", "不透明", "非常透明"),
        "zhs" to listOf("3D 建筑物透明度", "3D 建筑物平时有多不透明。不透明就是现在的样子。", "不透明", "非常透明"),
        "el" to listOf("Διαφάνεια τρισδιάστατων κτιρίων", "Πόσο συμπαγή είναι πάντα τα τρισδιάστατα κτίρια. Συμπαγή είναι η τωρινή τους εμφάνιση.", "Συμπαγή", "Πολύ διάφανα"),
        "cs" to listOf("Průhlednost 3D budov", "Jak plné jsou 3D budovy po celou dobu. Plné je jejich současný vzhled.", "Plné", "Velmi průhledné"),
        "fi" to listOf("3D-rakennusten läpinäkyvyys", "Kuinka kiinteitä 3D-rakennukset ovat aina. Kiinteä on niiden nykyinen ulkoasu.", "Kiinteä", "Hyvin läpinäkyvä"),
        "sk" to listOf("Priehľadnosť 3D budov", "Aké plné sú 3D budovy po celý čas. Plné je ich súčasný vzhľad.", "Plné", "Veľmi priehľadné"),
        "da" to listOf("Gennemsigtige 3D-bygninger", "Hvor massive 3D-bygningerne altid er. Massiv er, som de ser ud nu.", "Massiv", "Meget gennemsigtig"),
        "hr" to listOf("Prozirnost 3D zgrada", "Koliko su 3D zgrade čvrste cijelo vrijeme. Čvrste je njihov sadašnji izgled.", "Čvrste", "Vrlo prozirne"),
        "bs" to listOf("Providnost 3D zgrada", "Koliko su 3D zgrade čvrste sve vrijeme. Čvrste je njihov sadašnji izgled.", "Čvrste", "Veoma providne"),
        "sr" to listOf("Провидност 3D зграда", "Колико су 3D зграде чврсте све време. Чврсте је њихов садашњи изглед.", "Чврсте", "Веома провидне"),
        "mk" to listOf("Проѕирност на 3D зградите", "Колку се цврсти 3D зградите цело време. Цврсти е нивниот сегашен изглед.", "Цврсти", "Многу проѕирни"),
        "sq" to listOf("Tejdukshmëria e ndërtesave 3D", "Sa të ngurta janë gjithmonë ndërtesat 3D. Të ngurta është pamja e tyre e tanishme.", "Të ngurta", "Shumë të tejdukshme"),
        "ms" to listOf("Bangunan 3D lut sinar", "Sejauh mana pejal bangunan 3D sepanjang masa. Pejal ialah rupanya sekarang.", "Pejal", "Sangat lut sinar"),
        "hu" to listOf("3D épületek átlátszósága", "Mennyire tömörek mindig a 3D épületek. A tömör a mostani kinézetük.", "Tömör", "Nagyon átlátszó"),
        "tr" to listOf("3B binaların saydamlığı", "3B binaların her zaman ne kadar katı göründüğü. Katı, şu anki görünümleridir.", "Katı", "Çok saydam"),
        "ar" to listOf("شفافية المباني ثلاثية الأبعاد", "مدى صلابة المباني ثلاثية الأبعاد طوال الوقت. صلبة هو شكلها الحالي.", "صلبة", "شفافة جدًا"),
        "he" to listOf("שקיפות בנייני תלת־ממד", "עד כמה בנייני התלת־ממד אטומים כל הזמן. אטום הוא המראה הנוכחי שלהם.", "אטום", "שקוף מאוד"),
        "ur" to listOf("3D عمارتوں کی شفافیت", "3D عمارتیں ہر وقت کتنی ٹھوس ہوں۔ ٹھوس ان کی موجودہ شکل ہے۔", "ٹھوس", "بہت شفاف"),
        "sv" to listOf("Genomskinliga 3D-byggnader", "Hur massiva 3D-byggnaderna alltid är. Massiv är hur de ser ut nu.", "Massiv", "Mycket genomskinlig"),
        "nb" to listOf("Gjennomsiktige 3D-bygninger", "Hvor massive 3D-bygningene alltid er. Massiv er slik de ser ut nå.", "Massiv", "Svært gjennomsiktig"),
        "kn" to listOf("3D ಕಟ್ಟಡಗಳ ಪಾರದರ್ಶಕತೆ", "3D ಕಟ್ಟಡಗಳು ಸದಾ ಎಷ್ಟು ಘನವಾಗಿರಬೇಕು. ಘನ ಎಂದರೆ ಈಗಿನ ನೋಟ.", "ಘನ", "ತುಂಬಾ ಪಾರದರ್ಶಕ"),
        "mr" to listOf("3D इमारतींची पारदर्शकता", "3D इमारती नेहमी किती भरीव दिसाव्यात. भरीव म्हणजे सध्याचे रूप.", "भरीव", "खूप पारदर्शक"),
        "ru" to listOf("Прозрачность 3D-зданий", "Насколько плотными всегда выглядят 3D-здания. Плотные — это их нынешний вид.", "Плотные", "Очень прозрачные"),
        "uk" to listOf("Прозорість 3D-будівель", "Наскільки щільними завжди є 3D-будівлі. Щільні — це їхній теперішній вигляд.", "Щільні", "Дуже прозорі"),
        "vi" to listOf("Độ trong suốt của tòa nhà 3D", "Tòa nhà 3D đặc đến mức nào mọi lúc. Đặc là trông như hiện nay.", "Đặc", "Rất trong suốt"),
        "ml" to listOf("3D കെട്ടിടങ്ങളുടെ സുതാര്യത", "3D കെട്ടിടങ്ങൾ എപ്പോഴും എത്ര ഖരമായിരിക്കണം. ഖരം എന്നത് ഇപ്പോഴത്തെ രൂപം.", "ഖരം", "വളരെ സുതാര്യം"),
        "ta" to listOf("3D கட்டடங்களின் ஒளிபுகும் தன்மை", "3D கட்டடங்கள் எப்போதும் எவ்வளவு திடமாக இருக்க வேண்டும். திடம் என்பது இப்போதைய தோற்றம்.", "திடம்", "மிகவும் ஒளிபுகும்"),
        "te" to listOf("3D భవనాల పారదర్శకత", "3D భవనాలు ఎల్లప్పుడూ ఎంత దృఢంగా ఉండాలి. దృఢం అంటే ఇప్పటి రూపం.", "దృఢం", "చాలా పారదర్శకం"),
        "ko" to listOf("3D 건물 투명도", "3D 건물이 항상 얼마나 불투명하게 보일지 정합니다. 불투명은 지금 모습입니다.", "불투명", "매우 투명"),
        "ca" to listOf("Edificis 3D transparents", "Com de sòlids són sempre els edificis 3D. Sòlid és com es veuen ara.", "Sòlid", "Molt transparent"),
    )

    fun rows(code: String): List<Pair<String, String>> {
        val x = t[code] ?: return emptyList()
        return en.zip(x)
    }
}
