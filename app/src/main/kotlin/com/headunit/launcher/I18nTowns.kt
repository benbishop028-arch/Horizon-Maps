package com.headunit.launcher

/** Hand-written (not made by tr/genlang.py, so a regenerate won't lose them): the town under the road name (#513). */
internal object I18nTowns {
    private val keys = listOf("Town or district after the road name", "Shows where the street is, for streets that run through more than one town")

    private val t: Map<String, List<String>> get() = mapOf(
        "nl" to listOf("Plaats of wijk na de straatnaam", "Toont waar de straat ligt, voor straten die door meer dan één plaats lopen"),
        "de" to listOf("Ort oder Stadtteil nach dem Straßennamen", "Zeigt, wo die Straße liegt, bei Straßen, die durch mehrere Orte führen"),
        "fr" to listOf("Ville ou quartier après le nom de la rue", "Indique où se trouve la rue, pour les rues qui traversent plusieurs villes"),
        "es" to listOf("Localidad o distrito después del nombre de la calle", "Muestra dónde está la calle, para calles que atraviesan más de una localidad"),
        "esar" to listOf("Localidad o barrio después del nombre de la calle", "Muestra dónde está la calle, para calles que pasan por más de una localidad"),
        "esmx" to listOf("Ciudad o colonia después del nombre de la calle", "Muestra dónde está la calle, para calles que cruzan más de una ciudad"),
        "it" to listOf("Città o quartiere dopo il nome della strada", "Mostra dove si trova la strada, per le strade che attraversano più città"),
        "pt" to listOf("Localidade ou freguesia a seguir ao nome da rua", "Mostra onde fica a rua, para ruas que passam por mais de uma localidade"),
        "ptbr" to listOf("Cidade ou bairro depois do nome da rua", "Mostra onde fica a rua, para ruas que passam por mais de uma cidade"),
        "pl" to listOf("Miejscowość lub dzielnica po nazwie ulicy", "Pokazuje, gdzie jest ulica, dla ulic biegnących przez więcej niż jedną miejscowość"),
        "th" to listOf("เมืองหรือเขตหลังชื่อถนน", "แสดงว่าถนนอยู่ที่ใด สำหรับถนนที่ผ่านมากกว่าหนึ่งเมือง"),
        "ja" to listOf("道路名の後に市区町村を表示", "複数の市区町村を通る道路で、その場所を表示します"),
        "id" to listOf("Kota atau kecamatan setelah nama jalan", "Menampilkan lokasi jalan, untuk jalan yang melewati lebih dari satu kota"),
        "bg" to listOf("Град или район след името на улицата", "Показва къде е улицата, за улици, минаващи през повече от един град"),
        "sl" to listOf("Kraj ali okrožje za imenom ceste", "Prikaže, kje je cesta, za ceste, ki potekajo skozi več krajev"),
        "ro" to listOf("Localitate sau district după numele străzii", "Arată unde se află strada, pentru străzile care trec prin mai multe localități"),
        "eu" to listOf("Herria edo auzoa kalearen izenaren ondoren", "Kalea non dagoen erakusten du, herri bat baino gehiagotatik igarotzen diren kaleetarako"),
        "zh" to listOf("路名後顯示城鎮或區域", "顯示道路所在位置，適用於穿越多個城鎮的道路"),
        "zhhk" to listOf("路名後顯示市鎮或地區", "顯示道路所在位置，適用於貫穿多個市鎮的道路"),
        "zhs" to listOf("路名后显示城镇或区域", "显示道路所在位置，适用于穿过多个城镇的道路"),
        "el" to listOf("Πόλη ή περιοχή μετά το όνομα του δρόμου", "Δείχνει πού βρίσκεται ο δρόμος, για δρόμους που περνούν από περισσότερες από μία πόλεις"),
        "cs" to listOf("Obec nebo čtvrť za názvem silnice", "Ukazuje, kde ulice leží, u ulic vedoucích více obcemi"),
        "fi" to listOf("Kaupunki tai kaupunginosa tienimen jälkeen", "Näyttää, missä katu on, kaduille jotka kulkevat useamman kunnan läpi"),
        "sk" to listOf("Obec alebo štvrť za názvom cesty", "Ukazuje, kde ulica leží, pri uliciach vedúcich viacerými obcami"),
        "da" to listOf("By eller bydel efter vejnavnet", "Viser hvor vejen ligger, for veje der går gennem mere end én by"),
        "hr" to listOf("Grad ili četvrt iza naziva ceste", "Prikazuje gdje se ulica nalazi, za ulice koje prolaze kroz više gradova"),
        "bs" to listOf("Grad ili dio grada iza naziva ceste", "Prikazuje gdje se ulica nalazi, za ulice koje prolaze kroz više gradova"),
        "sr" to listOf("Grad ili deo grada iza naziva ulice", "Prikazuje gde se ulica nalazi, za ulice koje prolaze kroz više gradova"),
        "ms" to listOf("Bandar atau daerah selepas nama jalan", "Menunjukkan lokasi jalan, untuk jalan yang melalui lebih daripada satu bandar"),
        "hu" to listOf("Település vagy kerület az útnév után", "Megmutatja, hol van az utca, több településen áthaladó utcáknál"),
        "tr" to listOf("Yol adından sonra ilçe veya semt", "Birden fazla ilçeden geçen yollar için yolun nerede olduğunu gösterir"),
        "ar" to listOf("المدينة أو الحي بعد اسم الطريق", "يعرض موقع الشارع، للشوارع التي تمر عبر أكثر من مدينة"),
        "he" to listOf("עיר או שכונה אחרי שם הכביש", "מציג היכן הרחוב נמצא, עבור רחובות שעוברים ביותר מעיר אחת"),
        "ur" to listOf("سڑک کے نام کے بعد شہر یا علاقہ", "ایک سے زیادہ شہروں سے گزرنے والی سڑکوں کے لیے دکھاتا ہے کہ سڑک کہاں ہے"),
        "sv" to listOf("Ort eller stadsdel efter vägnamnet", "Visar var gatan ligger, för gator som går genom mer än en ort"),
        "kn" to listOf("ರಸ್ತೆ ಹೆಸರಿನ ನಂತರ ಪಟ್ಟಣ ಅಥವಾ ಪ್ರದೇಶ", "ಒಂದಕ್ಕಿಂತ ಹೆಚ್ಚು ಪಟ್ಟಣಗಳ ಮೂಲಕ ಹಾದುಹೋಗುವ ರಸ್ತೆಗಳಿಗೆ ರಸ್ತೆ ಎಲ್ಲಿದೆ ಎಂದು ತೋರಿಸುತ್ತದೆ"),
        "mr" to listOf("रस्त्याच्या नावानंतर शहर किंवा विभाग", "एकापेक्षा जास्त शहरांतून जाणाऱ्या रस्त्यांसाठी रस्ता कुठे आहे ते दाखवते"),
        "nb" to listOf("By eller bydel etter veinavnet", "Viser hvor veien ligger, for veier som går gjennom mer enn én by"),
        "ru" to listOf("Город или район после названия дороги", "Показывает, где находится улица, для улиц, проходящих через несколько городов"),
        "uk" to listOf("Місто чи район після назви дороги", "Показує, де розташована вулиця, для вулиць, що проходять через кілька міст"),
        "vi" to listOf("Thị trấn hoặc quận sau tên đường", "Hiển thị vị trí của con đường, với những đường đi qua nhiều thị trấn"),
        "ml" to listOf("റോഡിന്റെ പേരിന് ശേഷം പട്ടണം അല്ലെങ്കിൽ പ്രദേശം", "ഒന്നിൽ കൂടുതൽ പട്ടണങ്ങളിലൂടെ പോകുന്ന റോഡുകൾക്ക് റോഡ് എവിടെയാണെന്ന് കാണിക്കുന്നു"),
        "ta" to listOf("சாலைப் பெயருக்குப் பின் நகரம் அல்லது மாவட்டம்", "ஒன்றுக்கு மேற்பட்ட நகரங்கள் வழியாகச் செல்லும் சாலைகளுக்கு சாலை எங்கே உள்ளது என்பதைக் காட்டும்"),
        "te" to listOf("రోడ్డు పేరు తర్వాత పట్టణం లేదా ప్రాంతం", "ఒకటి కంటే ఎక్కువ పట్టణాల గుండా వెళ్లే రోడ్లకు రోడ్డు ఎక్కడ ఉందో చూపిస్తుంది"),
        "ko" to listOf("도로명 뒤에 시·구 표시", "둘 이상의 도시를 지나는 도로에서 도로의 위치를 보여줍니다"),
        "ca" to listOf("Població o districte després del nom del carrer", "Mostra on és el carrer, per a carrers que passen per més d'una població"),
        "mk" to listOf("Град или населба по името на патот", "Покажува каде е улицата, за улици што поминуваат низ повеќе градови"),
        "sq" to listOf("Qyteti ose lagjja pas emrit të rrugës", "Tregon ku ndodhet rruga, për rrugët që kalojnë nëpër më shumë se një qytet"),
    )

    fun rows(code: String): List<Pair<String, String>> = t[code]?.let { keys.zip(it) } ?: emptyList()
}
