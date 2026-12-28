package com.headunit.launcher

/** The words of Settings > Android Auto > Round screen. */
internal object I18nRoundScreen {
    fun rows(code: String): List<Pair<String, String>> = WORDS[code]?.let {
        listOf("Round screen" to it.first, "Keeps the cards away from the edge of a round car screen, such as a Mini's" to it.second)
    }.orEmpty() + ON[code]?.let { listOf("On" to it) }.orEmpty()

    private val ON = mapOf("ta" to "ஆன்", "ko" to "켜짐", "te" to "ఆన్", "ca" to "Activat", "sq" to "Aktiv")

    private val WORDS = mapOf(
        "nl" to ("Rond scherm" to "Houdt de kaarten weg van de rand van een rond autoscherm, zoals dat van een Mini"),
        "de" to ("Rundes Display" to "Hält die Karten vom Rand eines runden Autodisplays fern, wie beim Mini"),
        "fr" to ("Écran rond" to "Garde les cartes à distance du bord d'un écran de voiture rond, comme celui d'une Mini"),
        "es" to ("Pantalla redonda" to "Mantiene las tarjetas lejos del borde de una pantalla redonda, como la de un Mini"),
        "esar" to ("Pantalla redonda" to "Mantiene las tarjetas lejos del borde de una pantalla redonda, como la de un Mini"),
        "esmx" to ("Pantalla redonda" to "Mantiene las tarjetas lejos del borde de una pantalla redonda, como la de un Mini"),
        "it" to ("Schermo rotondo" to "Tiene le schede lontane dal bordo di uno schermo rotondo, come quello di una Mini"),
        "pt" to ("Ecrã redondo" to "Mantém os cartões afastados da margem de um ecrã redondo, como o de um Mini"),
        "ptbr" to ("Tela redonda" to "Mantém os cartões longe da borda de uma tela redonda, como a de um Mini"),
        "pl" to ("Okrągły ekran" to "Trzyma karty z dala od krawędzi okrągłego ekranu, jak w Mini"),
        "th" to ("หน้าจอกลม" to "ให้การ์ดอยู่ห่างจากขอบหน้าจอรถแบบกลม เช่น ของ Mini"),
        "ja" to ("丸い画面" to "Mini のような丸い車載画面で、カードを端から離します"),
        "id" to ("Layar bundar" to "Menjauhkan kartu dari tepi layar mobil bundar, seperti pada Mini"),
        "bg" to ("Кръгъл екран" to "Държи картите далеч от ръба на кръгъл екран, като този на Mini"),
        "sl" to ("Okrogel zaslon" to "Kartice drži stran od roba okroglega zaslona, kot je v Miniju"),
        "ro" to ("Ecran rotund" to "Ține cardurile departe de marginea unui ecran rotund, ca cel de pe Mini"),
        "eu" to ("Pantaila biribila" to "Txartelak pantaila biribil baten ertzetik urrun mantentzen ditu, Mini batenaren antzekoan"),
        "zh" to ("圓形螢幕" to "讓卡片遠離圓形車用螢幕的邊緣,例如 Mini 的螢幕"),
        "zhhk" to ("圓形螢幕" to "讓卡片遠離圓形車用螢幕的邊緣,例如 Mini 的螢幕"),
        "zhs" to ("圆形屏幕" to "让卡片远离圆形车载屏幕的边缘,例如 Mini 的屏幕"),
        "el" to ("Στρογγυλή οθόνη" to "Κρατά τις κάρτες μακριά από την άκρη μιας στρογγυλής οθόνης, όπως του Mini"),
        "cs" to ("Kulatá obrazovka" to "Drží karty dál od okraje kulaté obrazovky, jako má Mini"),
        "fi" to ("Pyöreä näyttö" to "Pitää kortit irti pyöreän näytön reunasta, kuten Minissä"),
        "sk" to ("Okrúhla obrazovka" to "Drží karty ďalej od okraja okrúhlej obrazovky, akú má Mini"),
        "da" to ("Rund skærm" to "Holder kortene væk fra kanten på en rund bilskærm, som i en Mini"),
        "hr" to ("Okrugli zaslon" to "Drži kartice dalje od ruba okruglog zaslona, kao u Miniju"),
        "bs" to ("Okrugli ekran" to "Drži kartice dalje od ruba okruglog ekrana, kao u Miniju"),
        "sr" to ("Округли екран" to "Држи картице даље од ивице округлог екрана, као у Минију"),
        "ms" to ("Skrin bulat" to "Menjauhkan kad daripada tepi skrin kereta bulat, seperti pada Mini"),
        "hu" to ("Kerek kijelző" to "Távol tartja a kártyákat a kerek kijelző szélétől, amilyen a Minié"),
        "tr" to ("Yuvarlak ekran" to "Kartları, Mini'deki gibi yuvarlak bir ekranın kenarından uzak tutar"),
        "ar" to ("شاشة دائرية" to "يبقي البطاقات بعيدًا عن حافة شاشة السيارة الدائرية، مثل شاشة ميني"),
        "he" to ("מסך עגול" to "שומר את הכרטיסים הרחק משולי מסך עגול, כמו של מיני"),
        "ur" to ("گول اسکرین" to "کارڈز کو گول کار اسکرین کے کنارے سے دور رکھتا ہے، جیسے Mini کی"),
        "sv" to ("Rund skärm" to "Håller korten borta från kanten på en rund bilskärm, som i en Mini"),
        "kn" to ("ದುಂಡಗಿನ ಪರದೆ" to "Mini ಕಾರಿನಂತಹ ದುಂಡಗಿನ ಪರದೆಯ ಅಂಚಿನಿಂದ ಕಾರ್ಡ್‌ಗಳನ್ನು ದೂರವಿಡುತ್ತದೆ"),
        "mr" to ("गोल स्क्रीन" to "Mini सारख्या गोल कार स्क्रीनच्या कडेपासून कार्डे दूर ठेवते"),
        "nb" to ("Rund skjerm" to "Holder kortene unna kanten på en rund bilskjerm, som i en Mini"),
        "ru" to ("Круглый экран" to "Держит карточки подальше от края круглого экрана, как в Mini"),
        "uk" to ("Круглий екран" to "Тримає картки подалі від краю круглого екрана, як у Mini"),
        "vi" to ("Màn hình tròn" to "Giữ các thẻ cách xa mép màn hình xe hình tròn, như trên xe Mini"),
        "ml" to ("വൃത്താകൃതിയിലുള്ള സ്ക്രീൻ" to "Mini കാറിലേതുപോലുള്ള വൃത്താകൃതിയിലുള്ള സ്ക്രീനിന്റെ അരികിൽ നിന്ന് കാർഡുകൾ അകറ്റി നിർത്തുന്നു"),
        "ta" to ("வட்டத் திரை" to "Mini காரில் உள்ளது போன்ற வட்டத் திரையின் விளிம்பிலிருந்து அட்டைகளை விலக்கி வைக்கும்"),
        "te" to ("గుండ్రని స్క్రీన్" to "Mini కారులాంటి గుండ్రని స్క్రీన్ అంచు నుండి కార్డులను దూరంగా ఉంచుతుంది"),
        "ko" to ("원형 화면" to "Mini처럼 둥근 차량 화면에서 카드를 가장자리에서 떨어뜨려 놓습니다"),
        "ca" to ("Pantalla rodona" to "Manté les targetes lluny de la vora d'una pantalla rodona, com la d'un Mini"),
        "mk" to ("Кружен екран" to "Ги држи картичките подалеку од работ на кружен екран, како кај Mini"),
        "sq" to ("Ekran i rrumbullakët" to "I mban kartat larg skajit të një ekrani të rrumbullakët, si ai i një Mini"),
    )
}
