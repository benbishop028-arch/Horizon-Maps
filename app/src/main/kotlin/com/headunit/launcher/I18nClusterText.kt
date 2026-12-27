package com.headunit.launcher

/**
 * Hand-written (not made by tr/genlang.py, so a regenerate won't lose them): the driver's display text size (#451).
 * Order: the setting, its largest choice, the arrow's size.
 */
internal object I18nClusterText {
    private val keys = listOf(
        "Driver's display text size",
        "Largest",
        "Driver's display arrow size"
    )

    private val t: Map<String, List<String>> get() = mapOf(
        "nl" to listOf("Tekstgrootte op het display van de bestuurder", "Grootst", "Pijlgrootte op het display van de bestuurder"),
        "de" to listOf("Textgröße im Fahrerdisplay", "Am größten", "Pfeilgröße im Fahrerdisplay"),
        "fr" to listOf("Taille du texte sur l'écran conducteur", "Le plus grand", "Taille de la flèche sur l'écran conducteur"),
        "es" to listOf("Tamaño del texto en la pantalla del conductor", "El más grande", "Tamaño de la flecha en la pantalla del conductor"),
        "esar" to listOf("Tamaño del texto en la pantalla del conductor", "El más grande", "Tamaño de la flecha en la pantalla del conductor"),
        "esmx" to listOf("Tamaño del texto en la pantalla del conductor", "El más grande", "Tamaño de la flecha en la pantalla del conductor"),
        "it" to listOf("Dimensione del testo sul display del guidatore", "Massima", "Dimensione della freccia sul display del guidatore"),
        "pt" to listOf("Tamanho do texto no ecrã do condutor", "Maior", "Tamanho da seta no ecrã do condutor"),
        "ptbr" to listOf("Tamanho do texto na tela do motorista", "Maior", "Tamanho da seta na tela do motorista"),
        "pl" to listOf("Rozmiar tekstu na wyświetlaczu kierowcy", "Największy", "Rozmiar strzałki na wyświetlaczu kierowcy"),
        "th" to listOf("ขนาดตัวอักษรบนหน้าจอคนขับ", "ใหญ่ที่สุด", "ขนาดลูกศรบนหน้าจอคนขับ"),
        "ja" to listOf("ドライバーディスプレイの文字サイズ", "最大", "ドライバーディスプレイの矢印サイズ"),
        "id" to listOf("Ukuran teks di layar pengemudi", "Terbesar", "Ukuran panah di layar pengemudi"),
        "bg" to listOf("Размер на текста на дисплея на водача", "Най-голям", "Размер на стрелката на дисплея на водача"),
        "sl" to listOf("Velikost besedila na zaslonu voznika", "Največja", "Velikost puščice na zaslonu voznika"),
        "ro" to listOf("Dimensiunea textului pe afișajul șoferului", "Cea mai mare", "Dimensiunea săgeții pe afișajul șoferului"),
        "eu" to listOf("Gidariaren pantailako testu-tamaina", "Handiena", "Gidariaren pantailako gezi-tamaina"),
        "zh" to listOf("駕駛顯示器文字大小", "最大", "駕駛顯示器箭頭大小"),
        "zhhk" to listOf("駕駛顯示屏文字大小", "最大", "駕駛顯示屏箭嘴大小"),
        "zhs" to listOf("驾驶员显示屏文字大小", "最大", "驾驶员显示屏箭头大小"),
        "el" to listOf("Μέγεθος κειμένου στην οθόνη του οδηγού", "Μέγιστο", "Μέγεθος βέλους στην οθόνη του οδηγού"),
        "cs" to listOf("Velikost textu na displeji řidiče", "Největší", "Velikost šipky na displeji řidiče"),
        "fi" to listOf("Kuljettajan näytön tekstin koko", "Suurin", "Kuljettajan näytön nuolen koko"),
        "sk" to listOf("Veľkosť textu na displeji vodiča", "Najväčšia", "Veľkosť šípky na displeji vodiča"),
        "da" to listOf("Tekststørrelse på førerens display", "Størst", "Pilens størrelse på førerens display"),
        "hr" to listOf("Veličina teksta na zaslonu vozača", "Najveća", "Veličina strelice na zaslonu vozača"),
        "bs" to listOf("Veličina teksta na ekranu vozača", "Najveća", "Veličina strelice na ekranu vozača"),
        "sr" to listOf("Veličina teksta na ekranu vozača", "Najveća", "Veličina strelice na ekranu vozača"),
        "ms" to listOf("Saiz teks pada paparan pemandu", "Terbesar", "Saiz anak panah pada paparan pemandu"),
        "hu" to listOf("Szövegméret a sofőr kijelzőjén", "Legnagyobb", "Nyílméret a sofőr kijelzőjén"),
        "tr" to listOf("Sürücü ekranında yazı boyutu", "En büyük", "Sürücü ekranında ok boyutu"),
        "ar" to listOf("حجم النص على شاشة السائق", "الأكبر", "حجم السهم على شاشة السائق"),
        "he" to listOf("גודל הטקסט במסך הנהג", "הגדול ביותר", "גודל החץ במסך הנהג"),
        "ur" to listOf("ڈرائیور ڈسپلے پر متن کا سائز", "سب سے بڑا", "ڈرائیور ڈسپلے پر تیر کا سائز"),
        "sv" to listOf("Textstorlek på förarens display", "Störst", "Pilens storlek på förarens display"),
        "kn" to listOf("ಚಾಲಕರ ಪ್ರದರ್ಶನದಲ್ಲಿ ಪಠ್ಯದ ಗಾತ್ರ", "ಅತಿ ದೊಡ್ಡದು", "ಚಾಲಕರ ಪ್ರದರ್ಶನದಲ್ಲಿ ಬಾಣದ ಗಾತ್ರ"),
        "mr" to listOf("ड्रायव्हर डिस्प्लेवरील मजकुराचा आकार", "सर्वात मोठा", "ड्रायव्हर डिस्प्लेवरील बाणाचा आकार"),
        "nb" to listOf("Tekststørrelse på førerens display", "Størst", "Pilens størrelse på førerens display"),
        "ru" to listOf("Размер текста на дисплее водителя", "Самый большой", "Размер стрелки на дисплее водителя"),
        "uk" to listOf("Розмір тексту на дисплеї водія", "Найбільший", "Розмір стрілки на дисплеї водія"),
        "vi" to listOf("Cỡ chữ trên màn hình người lái", "Lớn nhất", "Cỡ mũi tên trên màn hình người lái"),
        "ml" to listOf("ഡ്രൈവർ ഡിസ്പ്ലേയിലെ വാചകത്തിന്റെ വലിപ്പം", "ഏറ്റവും വലുത്", "ഡ്രൈവർ ഡിസ്പ്ലേയിലെ അമ്പടയാളത്തിന്റെ വലിപ്പം"),
        "ta" to listOf("ஓட்டுநர் காட்சியில் எழுத்தின் அளவு", "மிகப் பெரியது", "ஓட்டுநர் காட்சியில் அம்பின் அளவு"),
        "te" to listOf("డ్రైవర్ డిస్‌ప్లేలో అక్షరాల పరిమాణం", "అతి పెద్దది", "డ్రైవర్ డిస్‌ప్లేలో బాణం పరిమాణం"),
        "ko" to listOf("운전자 디스플레이 글자 크기", "가장 크게", "운전자 디스플레이 화살표 크기"),
        "ca" to listOf("Mida del text a la pantalla del conductor", "La més gran", "Mida de la fletxa a la pantalla del conductor"),
        "mk" to listOf("Големина на текстот на екранот на возачот", "Најголемо", "Големина на стрелката на екранот на возачот"),
        "sq" to listOf("Madhësia e tekstit në ekranin e shoferit", "Më i madhi", "Madhësia e shigjetës në ekranin e shoferit")
    )

    fun rows(code: String): List<Pair<String, String>> = t[code]?.let { keys.zip(it) } ?: emptyList()
}
