package com.headunit.launcher

/** Where the phone's battery goes on the car screen, and its size (#856). */
internal object I18nPhoneBatteryPlace {
    private val en = listOf("Phone battery position", "Phone battery size", "By the speed", "Small")

    private val t: Map<String, List<String>> = mapOf(
        "nl" to listOf("Plek van telefoonaccu", "Grootte van telefoonaccu", "Bij de snelheid", "Klein"),
        "de" to listOf("Position des Handyakkus", "Größe des Handyakkus", "Beim Tempo", "Klein"),
        "fr" to listOf("Position de la batterie du téléphone", "Taille de la batterie du téléphone", "Près de la vitesse", "Petit"),
        "es" to listOf("Posición de la batería del teléfono", "Tamaño de la batería del teléfono", "Junto a la velocidad", "Pequeño"),
        "esar" to listOf("Posición de la batería del teléfono", "Tamaño de la batería del teléfono", "Junto a la velocidad", "Chico"),
        "esmx" to listOf("Posición de la batería del celular", "Tamaño de la batería del celular", "Junto a la velocidad", "Chico"),
        "it" to listOf("Posizione batteria del telefono", "Dimensione batteria del telefono", "Accanto alla velocità", "Piccola"),
        "pt" to listOf("Posição da bateria do telemóvel", "Tamanho da bateria do telemóvel", "Junto à velocidade", "Pequeno"),
        "ptbr" to listOf("Posição da bateria do celular", "Tamanho da bateria do celular", "Junto à velocidade", "Pequeno"),
        "pl" to listOf("Położenie baterii telefonu", "Rozmiar baterii telefonu", "Przy prędkości", "Mały"),
        "th" to listOf("ตำแหน่งแบตเตอรี่โทรศัพท์", "ขนาดแบตเตอรี่โทรศัพท์", "ข้างความเร็ว", "เล็ก"),
        "ja" to listOf("スマホ電池の位置", "スマホ電池の大きさ", "速度の横", "小"),
        "id" to listOf("Posisi baterai ponsel", "Ukuran baterai ponsel", "Di dekat kecepatan", "Kecil"),
        "bg" to listOf("Място на батерията на телефона", "Размер на батерията на телефона", "До скоростта", "Малък"),
        "sl" to listOf("Položaj baterije telefona", "Velikost baterije telefona", "Ob hitrosti", "Majhno"),
        "ro" to listOf("Poziția bateriei telefonului", "Mărimea bateriei telefonului", "Lângă viteză", "Mic"),
        "eu" to listOf("Telefonoaren bateriaren tokia", "Telefonoaren bateriaren tamaina", "Abiaduraren ondoan", "Txikia"),
        "zh" to listOf("手機電量位置", "手機電量大小", "速度旁", "小"),
        "zhhk" to listOf("手機電量位置", "手機電量大小", "車速旁", "小"),
        "zhs" to listOf("手机电量位置", "手机电量大小", "速度旁", "小"),
        "el" to listOf("Θέση μπαταρίας τηλεφώνου", "Μέγεθος μπαταρίας τηλεφώνου", "Δίπλα στην ταχύτητα", "Μικρό"),
        "cs" to listOf("Umístění baterie telefonu", "Velikost baterie telefonu", "U rychlosti", "Malé"),
        "fi" to listOf("Puhelimen akun paikka", "Puhelimen akun koko", "Nopeuden vieressä", "Pieni"),
        "sk" to listOf("Umiestnenie batérie telefónu", "Veľkosť batérie telefónu", "Pri rýchlosti", "Malé"),
        "da" to listOf("Placering af telefonbatteri", "Størrelse på telefonbatteri", "Ved farten", "Lille"),
        "hr" to listOf("Položaj baterije telefona", "Veličina baterije telefona", "Uz brzinu", "Malo"),
        "bs" to listOf("Položaj baterije telefona", "Veličina baterije telefona", "Uz brzinu", "Malo"),
        "sr" to listOf("Položaj baterije telefona", "Veličina baterije telefona", "Pored brzine", "Malo"),
        "ms" to listOf("Kedudukan bateri telefon", "Saiz bateri telefon", "Di sebelah kelajuan", "Kecil"),
        "hu" to listOf("A telefonakkumulátor helye", "A telefonakkumulátor mérete", "A sebesség mellett", "Kicsi"),
        "tr" to listOf("Telefon pili konumu", "Telefon pili boyutu", "Hızın yanında", "Küçük"),
        "ar" to listOf("موضع بطارية الهاتف", "حجم بطارية الهاتف", "بجانب السرعة", "صغير"),
        "he" to listOf("מיקום סוללת הטלפון", "גודל סוללת הטלפון", "ליד המהירות", "קטן"),
        "ur" to listOf("فون بیٹری کی جگہ", "فون بیٹری کا سائز", "رفتار کے ساتھ", "چھوٹا"),
        "sv" to listOf("Plats för telefonbatteri", "Storlek på telefonbatteri", "Vid hastigheten", "Liten"),
        "kn" to listOf("ಫೋನ್ ಬ್ಯಾಟರಿ ಸ್ಥಾನ", "ಫೋನ್ ಬ್ಯಾಟರಿ ಗಾತ್ರ", "ವೇಗದ ಪಕ್ಕದಲ್ಲಿ", "ಚಿಕ್ಕದು"),
        "mr" to listOf("फोन बॅटरीची जागा", "फोन बॅटरीचा आकार", "वेगाजवळ", "लहान"),
        "nb" to listOf("Plassering av telefonbatteri", "Størrelse på telefonbatteri", "Ved farten", "Liten"),
        "ru" to listOf("Место заряда телефона", "Размер заряда телефона", "У скорости", "Маленький"),
        "uk" to listOf("Місце заряду телефона", "Розмір заряду телефона", "Біля швидкості", "Малий"),
        "vi" to listOf("Vị trí pin điện thoại", "Cỡ pin điện thoại", "Cạnh tốc độ", "Nhỏ"),
        "ml" to listOf("ഫോൺ ബാറ്ററിയുടെ സ്ഥാനം", "ഫോൺ ബാറ്ററിയുടെ വലുപ്പം", "വേഗതയ്ക്കരികിൽ", "ചെറുത്"),
        "ta" to listOf("தொலைபேசி பேட்டரி இடம்", "தொலைபேசி பேட்டரி அளவு", "வேகத்தின் அருகில்", "சிறியது"),
        "te" to listOf("ఫోన్ బ్యాటరీ స్థానం", "ఫోన్ బ్యాటరీ పరిమాణం", "వేగం పక్కన", "చిన్నది"),
        "ko" to listOf("휴대전화 배터리 위치", "휴대전화 배터리 크기", "속도 옆", "작게"),
        "ca" to listOf("Posició de la bateria del telèfon", "Mida de la bateria del telèfon", "Al costat de la velocitat", "Petit"),
        "mk" to listOf("Место на батеријата на телефонот", "Големина на батеријата на телефонот", "До брзината", "Мало"),
        "sq" to listOf("Pozicioni i baterisë së telefonit", "Madhësia e baterisë së telefonit", "Pranë shpejtësisë", "E vogël"),
    )

    fun rows(code: String): List<Pair<String, String>> = t[code]?.let { en.zip(it) } ?: emptyList()
}
