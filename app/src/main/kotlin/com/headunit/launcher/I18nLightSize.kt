package com.headunit.launcher

/** Settings > On your route > Traffic light size (#496). Each entry: the title, then the line under it. */
internal object I18nLightSize {
    private val t: Map<String, Pair<String, String>> get() = mapOf(
        "nl" to ("Grootte verkeerslichtpictogrammen" to "Kleinere of grotere verkeerslichticonen op de kaart"),
        "de" to ("Größe der Ampeln" to "Kleinere oder größere Ampel-Symbole auf der Karte"),
        "fr" to ("Taille des feux de circulation" to "Icônes de feux plus petites ou plus grandes sur la carte"),
        "es" to ("Tamaño de los semáforos" to "Iconos de semáforo más pequeños o más grandes en el mapa"),
        "esar" to ("Tamaño de los semáforos" to "Iconos de semáforo más chicos o más grandes en el mapa"),
        "esmx" to ("Tamaño de los semáforos" to "Iconos de semáforo más pequeños o más grandes en el mapa"),
        "it" to ("Dimensione dei semafori" to "Icone dei semafori più piccole o più grandi sulla mappa"),
        "pt" to ("Tamanho dos semáforos" to "Ícones de semáforo mais pequenos ou maiores no mapa"),
        "ptbr" to ("Tamanho dos semáforos" to "Ícones de semáforo menores ou maiores no mapa"),
        "pl" to ("Rozmiar sygnalizatorów" to "Mniejsze lub większe ikony świateł na mapie"),
        "th" to ("ขนาดสัญญาณไฟจราจร" to "ไอคอนสัญญาณไฟจราจรเล็กลงหรือใหญ่ขึ้นบนแผนที่"),
        "ja" to ("信号機のサイズ" to "地図上の信号機アイコンを小さく、または大きくします"),
        "id" to ("Ukuran lampu lalu lintas" to "Ikon lampu lalu lintas lebih kecil atau lebih besar di peta"),
        "bg" to ("Размер на светофарите" to "По-малки или по-големи икони на светофарите на картата"),
        "sl" to ("Velikost semaforjev" to "Manjše ali večje ikone semaforjev na zemljevidu"),
        "ro" to ("Dimensiunea semafoarelor" to "Pictograme de semafor mai mici sau mai mari pe hartă"),
        "eu" to ("Semaforoen tamaina" to "Semaforoen ikono txikiagoak edo handiagoak mapan"),
        "zh" to ("紅綠燈大小" to "地圖上紅綠燈圖示調小或調大"),
        "zhhk" to ("交通燈大小" to "地圖上交通燈圖示縮小或放大"),
        "zhs" to ("红绿灯大小" to "地图上红绿灯图标调小或调大"),
        "el" to ("Μέγεθος φαναριών" to "Μικρότερα ή μεγαλύτερα εικονίδια φαναριών στον χάρτη"),
        "cs" to ("Velikost semaforů" to "Menší nebo větší ikony semaforů na mapě"),
        "fi" to ("Liikennevalojen koko" to "Pienemmät tai suuremmat liikennevalokuvakkeet kartalla"),
        "sk" to ("Veľkosť semaforov" to "Menšie alebo väčšie ikony semaforov na mape"),
        "da" to ("Størrelse på lyskryds" to "Mindre eller større lyskryds-ikoner på kortet"),
        "hr" to ("Veličina semafora" to "Manje ili veće ikone semafora na karti"),
        "bs" to ("Veličina semafora" to "Manje ili veće ikone semafora na karti"),
        "sr" to ("Veličina semafora" to "Manje ili veće ikone semafora na mapi"),
        "ms" to ("Saiz lampu isyarat" to "Ikon lampu isyarat lebih kecil atau lebih besar pada peta"),
        "hu" to ("Közlekedési lámpák mérete" to "Kisebb vagy nagyobb lámpaikonok a térképen"),
        "tr" to ("Trafik ışığı boyutu" to "Haritada daha küçük veya daha büyük trafik ışığı simgeleri"),
        "ar" to ("حجم إشارات المرور" to "رموز إشارات مرور أصغر أو أكبر على الخريطة"),
        "he" to ("גודל הרמזורים" to "סמלי רמזור קטנים או גדולים יותר במפה"),
        "ur" to ("ٹریفک لائٹ کا سائز" to "نقشے پر ٹریفک لائٹ کے چھوٹے یا بڑے آئیکن"),
        "sv" to ("Storlek på trafikljus" to "Mindre eller större trafikljusikoner på kartan"),
        "kn" to ("ಟ್ರಾಫಿಕ್ ಲೈಟ್ ಗಾತ್ರ" to "ನಕ್ಷೆಯಲ್ಲಿ ಟ್ರಾಫಿಕ್ ಲೈಟ್ ಐಕಾನ್‌ಗಳನ್ನು ಚಿಕ್ಕದಾಗಿ ಅಥವಾ ದೊಡ್ಡದಾಗಿ ಮಾಡಿ"),
        "mr" to ("ट्रॅफिक लाइटचा आकार" to "नकाशावर ट्रॅफिक लाइट चिन्हे लहान किंवा मोठी करा"),
        "nb" to ("Størrelse på trafikklys" to "Mindre eller større trafikklysikoner på kartet"),
        "ru" to ("Размер светофоров" to "Меньшие или большие значки светофоров на карте"),
        "uk" to ("Розмір світлофорів" to "Менші або більші значки світлофорів на карті"),
        "vi" to ("Kích thước đèn giao thông" to "Biểu tượng đèn giao thông nhỏ hơn hoặc lớn hơn trên bản đồ"),
        "ml" to ("ട്രാഫിക് ലൈറ്റ് വലുപ്പം" to "മാപ്പിൽ ട്രാഫിക് ലൈറ്റ് ഐക്കണുകൾ ചെറുതോ വലുതോ ആക്കുക"),
        "ta" to ("போக்குவரத்து விளக்கின் அளவு" to "வரைபடத்தில் போக்குவரத்து விளக்கு ஐகான்களைச் சிறிதாக அல்லது பெரிதாக்கவும்"),
        "te" to ("ట్రాఫిక్ లైట్ పరిమాణం" to "మ్యాప్‌లో ట్రాఫిక్ లైట్ చిహ్నాలను చిన్నగా లేదా పెద్దగా చేయండి"),
        "ko" to ("신호등 크기" to "지도의 신호등 아이콘을 더 작게 또는 더 크게"),
        "ca" to ("Mida dels semàfors" to "Icones de semàfor més petites o més grans al mapa"),
        "mk" to ("Големина на семафорите" to "Помали или поголеми икони за семафори на мапата"),
    )

    fun rows(code: String): List<Pair<String, String>> {
        val x = t[code] ?: return emptyList()
        return listOf("Traffic light size" to x.first, "Smaller or bigger traffic light icons on the map" to x.second)
    }
}
