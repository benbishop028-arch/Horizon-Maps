package com.headunit.launcher

/** Settings › 3D & light: sloped roofs on houses. */
internal object I18nRoofs {
    fun rows(code: String): List<Pair<String, String>> {
        val (name, sub) = when (code) {
            "nl" -> "Schuine daken" to "Huizen in de buurt krijgen schuine daken in plaats van platte"
            "de" -> "Schräge Dächer" to "Häuser in deiner Nähe haben schräge statt flache Dächer"
            "fr" -> "Toits en pente" to "Les maisons proches ont un toit en pente au lieu d'un toit plat"
            "es" -> "Tejados inclinados" to "Las casas cercanas tienen tejados inclinados en lugar de planos"
            "esar" -> "Techos inclinados" to "Las casas cercanas tienen techos inclinados en lugar de planos"
            "esmx" -> "Techos inclinados" to "Las casas cercanas tienen techos inclinados en lugar de planos"
            "it" -> "Tetti spioventi" to "Le case vicine hanno tetti spioventi invece che piatti"
            "pt" -> "Telhados inclinados" to "As casas próximas têm telhados inclinados em vez de planos"
            "ptbr" -> "Telhados inclinados" to "As casas próximas têm telhados inclinados em vez de planos"
            "pl" -> "Spadziste dachy" to "Domy w pobliżu mają spadziste dachy zamiast płaskich"
            "th" -> "หลังคาลาดเอียง" to "บ้านที่อยู่ใกล้คุณมีหลังคาลาดเอียงแทนหลังคาแบน"
            "ja" -> "傾斜屋根" to "近くの住宅の屋根を平らではなく傾斜屋根で表示します"
            "id" -> "Atap miring" to "Rumah di dekat Anda beratap miring, bukan datar"
            "bg" -> "Скатни покриви" to "Къщите наблизо са със скатни покриви вместо плоски"
            "sl" -> "Poševne strehe" to "Hiše v bližini imajo poševne strehe namesto ravnih"
            "ro" -> "Acoperișuri înclinate" to "Casele din apropiere au acoperișuri înclinate în loc de plate"
            "eu" -> "Teilatu inklinatuak" to "Inguruko etxeek teilatu inklinatuak dituzte, lauen ordez"
            "zh" -> "斜屋頂" to "附近的房屋顯示斜屋頂，而不是平屋頂"
            "zhhk" -> "斜屋頂" to "附近的房屋顯示斜屋頂，而不是平屋頂"
            "zhs" -> "斜屋顶" to "附近的房屋显示斜屋顶，而不是平屋顶"
            "el" -> "Κεκλιμένες στέγες" to "Τα κοντινά σπίτια έχουν κεκλιμένες στέγες αντί για επίπεδες"
            "cs" -> "Šikmé střechy" to "Domy v okolí mají šikmé střechy místo plochých"
            "fi" -> "Harjakatot" to "Lähellä olevilla taloilla on harjakatto tasakaton sijaan"
            "sk" -> "Šikmé strechy" to "Domy v okolí majú šikmé strechy namiesto plochých"
            "da" -> "Skrå tage" to "Huse i nærheden har skrå tage i stedet for flade"
            "hr" -> "Kosi krovovi" to "Kuće u blizini imaju kose krovove umjesto ravnih"
            "bs" -> "Kosi krovovi" to "Kuće u blizini imaju kose krovove umjesto ravnih"
            "sr" -> "Коси кровови" to "Куће у близини имају косе кровове уместо равних"
            "ms" -> "Bumbung condong" to "Rumah berdekatan anda berbumbung condong, bukan rata"
            "hu" -> "Ferde tetők" to "A közeli házaknak lapos helyett ferde tetejük van"
            "tr" -> "Eğimli çatılar" to "Yakınınızdaki evler düz yerine eğimli çatılı görünür"
            "ar" -> "أسقف مائلة" to "تظهر المنازل القريبة منك بأسقف مائلة بدلًا من المسطحة"
            "he" -> "גגות משופעים" to "לבתים בקרבתך יש גגות משופעים במקום שטוחים"
            "ur" -> "ڈھلوان چھتیں" to "آپ کے قریب کے گھروں کی چھتیں ہموار کے بجائے ڈھلوان ہوتی ہیں"
            "sv" -> "Sluttande tak" to "Hus nära dig har sluttande tak i stället för platta"
            "kn" -> "ಇಳಿಜಾರು ಛಾವಣಿಗಳು" to "ನಿಮ್ಮ ಹತ್ತಿರದ ಮನೆಗಳಿಗೆ ಸಮತಟ್ಟಾದ ಬದಲು ಇಳಿಜಾರು ಛಾವಣಿಗಳಿರುತ್ತವೆ"
            "mr" -> "उतरती छपरे" to "तुमच्या जवळच्या घरांना सपाट ऐवजी उतरती छपरे असतात"
            "nb" -> "Skråtak" to "Hus i nærheten har skråtak i stedet for flate tak"
            "ru" -> "Скатные крыши" to "У домов рядом с вами скатные крыши вместо плоских"
            "uk" -> "Похилі дахи" to "Будинки поруч мають похилі дахи замість плоских"
            "vi" -> "Mái dốc" to "Nhà ở gần bạn có mái dốc thay vì mái bằng"
            "ml" -> "ചരിഞ്ഞ മേൽക്കൂരകൾ" to "അടുത്തുള്ള വീടുകൾക്ക് പരന്നതിനു പകരം ചരിഞ്ഞ മേൽക്കൂരകൾ"
            "ta" -> "சாய்வான கூரைகள்" to "அருகிலுள்ள வீடுகளுக்குத் தட்டையான கூரைக்குப் பதிலாக சாய்வான கூரைகள்"
            "te" -> "వాలు పైకప్పులు" to "మీ సమీపంలోని ఇళ్లకు చదునైన వాటికి బదులుగా వాలు పైకప్పులు ఉంటాయి"
            "ko" -> "경사 지붕" to "가까운 주택의 지붕을 평지붕 대신 경사 지붕으로 표시합니다"
            "ca" -> "Teulades inclinades" to "Les cases properes tenen teulades inclinades en lloc de planes"
            "mk" -> "Коси покриви" to "Куќите во близина имаат коси покриви наместо рамни"
            "sq" -> "Çati të pjerrëta" to "Shtëpitë pranë jush kanë çati të pjerrëta në vend të atyre të sheshta"
            else -> return emptyList()
        }
        return listOf("Sloped roofs" to name, "Houses near you have sloped roofs instead of flat ones" to sub)
    }
}
