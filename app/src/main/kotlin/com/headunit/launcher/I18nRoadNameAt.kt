package com.headunit.launcher

/** Where the road name goes while driving (marcpapi-dotcom, #582). */
internal object I18nRoadNameAt {
    private val en: List<String> = listOf("Where the road name goes", "Under the arrow", "At the bottom", "A steady pill at the bottom of the screen")

    private val t: Map<String, List<String>> get() = mapOf(
        "nl" to listOf("Waar de straatnaam staat", "Onder de pijl", "Onderaan", "Een vast label onderaan het scherm"),
        "de" to listOf("Wo der Straßenname steht", "Unter dem Pfeil", "Unten", "Ein festes Feld unten am Bildschirm"),
        "fr" to listOf("Emplacement du nom de la rue", "Sous la flèche", "En bas", "Une étiquette fixe en bas de l'écran"),
        "es" to listOf("Dónde va el nombre de la calle", "Bajo la flecha", "Abajo", "Una etiqueta fija en la parte inferior de la pantalla"),
        "esar" to listOf("Dónde va el nombre de la calle", "Debajo de la flecha", "Abajo", "Una etiqueta fija en la parte de abajo de la pantalla"),
        "esmx" to listOf("Dónde va el nombre de la calle", "Debajo de la flecha", "Abajo", "Una etiqueta fija en la parte de abajo de la pantalla"),
        "it" to listOf("Dove va il nome della strada", "Sotto la freccia", "In basso", "Un'etichetta fissa in fondo allo schermo"),
        "pt" to listOf("Onde fica o nome da rua", "Sob a seta", "Em baixo", "Uma etiqueta fixa no fundo do ecrã"),
        "ptbr" to listOf("Onde fica o nome da rua", "Abaixo da seta", "Embaixo", "Uma etiqueta fixa na parte de baixo da tela"),
        "pl" to listOf("Gdzie jest nazwa ulicy", "Pod strzałką", "Na dole", "Stała etykieta na dole ekranu"),
        "th" to listOf("ตำแหน่งชื่อถนน", "ใต้ลูกศร", "ด้านล่าง", "ป้ายคงที่ที่ด้านล่างของหน้าจอ"),
        "ja" to listOf("道路名の位置", "矢印の下", "画面下", "画面の下に固定表示"),
        "id" to listOf("Letak nama jalan", "Di bawah panah", "Di bawah layar", "Label tetap di bagian bawah layar"),
        "bg" to listOf("Къде е името на пътя", "Под стрелката", "Долу", "Неподвижен етикет в долната част на екрана"),
        "sl" to listOf("Kje je ime ceste", "Pod puščico", "Spodaj", "Stalna oznaka na dnu zaslona"),
        "ro" to listOf("Unde apare numele drumului", "Sub săgeată", "Jos", "O etichetă fixă în partea de jos a ecranului"),
        "eu" to listOf("Kalearen izena non agertzen den", "Geziaren azpian", "Behean", "Etiketa finko bat pantailaren behealdean"),
        "zh" to listOf("道路名稱位置", "箭頭下方", "底部", "固定顯示在畫面底部"),
        "zhhk" to listOf("道路名稱位置", "箭咀下面", "底部", "固定顯示喺畫面底部"),
        "zhs" to listOf("道路名称位置", "箭头下方", "底部", "固定显示在屏幕底部"),
        "el" to listOf("Πού εμφανίζεται το όνομα του δρόμου", "Κάτω από το βέλος", "Κάτω", "Σταθερή ετικέτα στο κάτω μέρος της οθόνης"),
        "cs" to listOf("Kde je název silnice", "Pod šipkou", "Dole", "Pevný štítek ve spodní části obrazovky"),
        "fi" to listOf("Tien nimen paikka", "Nuolen alla", "Alhaalla", "Kiinteä nimilappu näytön alareunassa"),
        "sk" to listOf("Kde je názov cesty", "Pod šípkou", "Dole", "Pevný štítok v spodnej časti obrazovky"),
        "da" to listOf("Hvor vejnavnet står", "Under pilen", "Nederst", "En fast etiket nederst på skærmen"),
        "hr" to listOf("Gdje je naziv ceste", "Ispod strelice", "Dolje", "Stalna oznaka na dnu zaslona"),
        "bs" to listOf("Gdje je naziv puta", "Ispod strelice", "Dolje", "Stalna oznaka na dnu ekrana"),
        "sr" to listOf("Где је назив пута", "Испод стрелице", "Доле", "Стална ознака на дну екрана"),
        "ms" to listOf("Kedudukan nama jalan", "Di bawah anak panah", "Di bawah", "Label tetap di bahagian bawah skrin"),
        "hu" to listOf("Hol legyen az útnév", "A nyíl alatt", "Lent", "Rögzített címke a képernyő alján"),
        "tr" to listOf("Yol adının yeri", "Okun altında", "Altta", "Ekranın altında sabit bir etiket"),
        "ar" to listOf("مكان اسم الطريق", "تحت السهم", "في الأسفل", "شارة ثابتة أسفل الشاشة"),
        "he" to listOf("היכן מופיע שם הכביש", "מתחת לחץ", "למטה", "תווית קבועה בתחתית המסך"),
        "ur" to listOf("سڑک کا نام کہاں ہو", "تیر کے نیچے", "نیچے", "اسکرین کے نیچے ایک مستقل لیبل"),
        "sv" to listOf("Var vägnamnet visas", "Under pilen", "Längst ner", "En fast etikett längst ner på skärmen"),
        "kn" to listOf("ರಸ್ತೆಯ ಹೆಸರು ಎಲ್ಲಿ", "ಬಾಣದ ಕೆಳಗೆ", "ಕೆಳಭಾಗದಲ್ಲಿ", "ಪರದೆಯ ಕೆಳಭಾಗದಲ್ಲಿ ಸ್ಥಿರ ಲೇಬಲ್"),
        "mr" to listOf("रस्त्याचे नाव कुठे", "बाणाखाली", "तळाशी", "स्क्रीनच्या तळाशी स्थिर लेबल"),
        "nb" to listOf("Hvor veinavnet står", "Under pilen", "Nederst", "En fast etikett nederst på skjermen"),
        "ru" to listOf("Где название дороги", "Под стрелкой", "Внизу", "Неподвижная метка внизу экрана"),
        "uk" to listOf("Де назва дороги", "Під стрілкою", "Унизу", "Нерухома мітка внизу екрана"),
        "vi" to listOf("Vị trí tên đường", "Dưới mũi tên", "Ở dưới cùng", "Nhãn cố định ở cuối màn hình"),
        "ml" to listOf("റോഡിന്റെ പേര് എവിടെ", "അമ്പടയാളത്തിന് താഴെ", "താഴെ", "സ്ക്രീനിന്റെ താഴെ സ്ഥിരമായ ലേബൽ"),
        "ta" to listOf("சாலைப் பெயர் இருக்கும் இடம்", "அம்புக்குறியின் கீழ்", "கீழே", "திரையின் கீழே நிலையான லேபிள்"),
        "te" to listOf("రోడ్డు పేరు ఎక్కడ", "బాణం కింద", "కింద", "స్క్రీన్ దిగువన స్థిరమైన లేబుల్"),
        "ko" to listOf("도로 이름 위치", "화살표 아래", "아래쪽", "화면 아래에 고정된 표시"),
        "ca" to listOf("On va el nom del carrer", "Sota la fletxa", "A baix", "Una etiqueta fixa a la part de baix de la pantalla"),
        "mk" to listOf("Каде е името на патот", "Под стрелката", "Долу", "Фиксна ознака на дното од екранот"),
    )

    fun rows(code: String): List<Pair<String, String>> {
        val x = t[code] ?: return emptyList()
        return en.zip(x)
    }
}
