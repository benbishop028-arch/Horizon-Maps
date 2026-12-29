package com.headunit.launcher

/** Hand-written (not made by tr/genlang.py, so a regenerate won't lose them): the 3D Belisha beacons switch (#605). */
internal object I18nBeacons3d {
    private const val TITLE = "3D Belisha beacons"
    private const val SUB = "Off shows the flat beacon pictures instead"

    private val t: Map<String, Pair<String, String>> get() = mapOf(
        "nl" to ("3D-knipperbollen bij zebrapaden" to "Uit: toont platte afbeeldingen in plaats van 3D-knipperbollen (Groot-Brittannië en Ierland)."),
        "de" to ("3D-Blinkleuchten" to "Aus zeigt stattdessen die flachen Bilder"),
        "fr" to ("Feux clignotants en 3D" to "Désactivé, les images plates s'affichent à la place"),
        "es" to ("Balizas en 3D" to "Desactivado muestra las imágenes planas en su lugar"),
        "esar" to ("Balizas en 3D" to "Desactivado muestra las imágenes planas en su lugar"),
        "esmx" to ("Balizas en 3D" to "Desactivado muestra las imágenes planas en su lugar"),
        "it" to ("Lampeggianti in 3D" to "Disattivato mostra invece le immagini piatte"),
        "pt" to ("Balizas em 3D" to "Desligado mostra as imagens planas em vez disso"),
        "ptbr" to ("Balizas em 3D" to "Desligado mostra as imagens planas no lugar"),
        "pl" to ("Lampy przy zebrach w 3D" to "Wyłączone pokazuje zamiast tego płaskie obrazki"),
        "th" to ("ไฟกะพริบทางม้าลายแบบ 3 มิติ" to "ปิดเพื่อแสดงภาพแบบแบนแทน"),
        "ja" to ("3D の横断歩道点滅灯" to "オフにすると平面の画像を表示します"),
        "id" to ("Lampu suar 3D" to "Mati menampilkan gambar datar sebagai gantinya"),
        "bg" to ("3D мигащи светлини" to "Изключено показва плоските изображения вместо тях"),
        "sl" to ("3D utripajoče luči" to "Izklopljeno namesto tega prikaže ploske slike"),
        "ro" to ("Lumini intermitente 3D" to "Dezactivat afișează în schimb imaginile plate"),
        "eu" to ("3D argi keinukariak" to "Desaktibatuta, irudi lauak erakusten ditu horren ordez"),
        "zh" to ("3D 斑馬線閃燈" to "關閉時改為顯示平面圖示"),
        "zhhk" to ("3D 斑馬線閃燈" to "關閉時改為顯示平面圖示"),
        "zhs" to ("3D 斑马线闪灯" to "关闭时改为显示平面图标"),
        "el" to ("Φανάρια διάβασης σε 3D" to "Όταν είναι ανενεργό, εμφανίζονται οι επίπεδες εικόνες"),
        "cs" to ("3D blikající světla" to "Vypnuto místo toho ukáže ploché obrázky"),
        "fi" to ("3D-vilkkuvalot" to "Pois päältä näyttää sen sijaan litteät kuvat"),
        "sk" to ("3D blikajúce svetlá" to "Vypnuté namiesto toho zobrazí ploché obrázky"),
        "da" to ("3D-blinklygter" to "Fra viser de flade billeder i stedet"),
        "hr" to ("3D svjetla kod zebri" to "Isključeno umjesto toga prikazuje ravne slike"),
        "bs" to ("3D svjetla kod zebri" to "Isključeno umjesto toga prikazuje ravne slike"),
        "sr" to ("3D svetla kod zebri" to "Isključeno umesto toga prikazuje ravne slike"),
        "ms" to ("Lampu suar 3D" to "Mati menunjukkan gambar rata sebagai gantinya"),
        "hu" to ("3D villogó lámpák" to "Kikapcsolva helyette a lapos képek látszanak"),
        "tr" to ("3D yanıp sönen ışıklar" to "Kapalıyken onun yerine düz resimler gösterilir"),
        "ar" to ("أضواء المعابر ثلاثية الأبعاد" to "عند الإيقاف تظهر الصور المسطحة بدلاً منها"),
        "he" to ("פנסי מעבר בתלת-ממד" to "כבוי מציג במקום זאת את התמונות השטוחות"),
        "ur" to ("3D چمکتی بتیاں" to "بند ہونے پر اس کی جگہ سادہ تصویریں دکھاتا ہے"),
        "sv" to ("Blinkande ljus i 3D" to "Av visar de platta bilderna i stället"),
        "kn" to ("3D ಮಿನುಗುವ ದೀಪಗಳು" to "ಆಫ್ ಮಾಡಿದರೆ ಬದಲಿಗೆ ಚಪ್ಪಟೆ ಚಿತ್ರಗಳನ್ನು ತೋರಿಸುತ್ತದೆ"),
        "mr" to ("3D लुकलुकणारे दिवे" to "बंद केल्यास त्याऐवजी सपाट चित्रे दाखवते"),
        "nb" to ("Blinklys i 3D" to "Av viser de flate bildene i stedet"),
        "ru" to ("Мигающие огни в 3D" to "Если выключено, вместо них показываются плоские картинки"),
        "uk" to ("Блимаючі вогні в 3D" to "Якщо вимкнено, замість них показуються пласкі зображення"),
        "vi" to ("Đèn nháy 3D" to "Tắt sẽ hiện hình phẳng thay thế"),
        "ml" to ("3D മിന്നുന്ന വിളക്കുകൾ" to "ഓഫ് ആണെങ്കിൽ പകരം പരന്ന ചിത്രങ്ങൾ കാണിക്കും"),
        "ta" to ("3D மின்னும் விளக்குகள்" to "அணைத்தால் அதற்குப் பதிலாக தட்டையான படங்களைக் காட்டும்"),
        "te" to ("3D మెరిసే దీపాలు" to "ఆఫ్ చేస్తే బదులుగా చదునైన చిత్రాలను చూపుతుంది"),
        "ko" to ("3D 점멸등" to "끄면 대신 평면 그림을 표시합니다"),
        "ca" to ("Balises en 3D" to "Desactivat mostra les imatges planes en lloc seu"),
    )

    fun rows(code: String): List<Pair<String, String>> = t[code]?.let { (a, b) -> listOf(TITLE to a, SUB to b) } ?: emptyList()
}
