package com.headunit.launcher

/** Settings › Smoothness: the frame rate's automatic setting on a fast phone. */
internal object I18nFrames {
    fun rows(code: String): List<Pair<String, String>> {
        val t = when (code) {
            "nl" -> "Zoveel als dit apparaat gelijkmatig kan tekenen, tot 60"
            "de" -> "So viele, wie dieses Gerät gleichmäßig zeichnen kann, bis zu 60"
            "fr" -> "Autant que cet appareil peut en afficher régulièrement, jusqu'à 60"
            "es" -> "Tantos como este dispositivo pueda dibujar con fluidez, hasta 60"
            "esar" -> "Tantos como este dispositivo pueda dibujar con fluidez, hasta 60"
            "esmx" -> "Tantos como este dispositivo pueda dibujar con fluidez, hasta 60"
            "it" -> "Quanti questo dispositivo riesce a disegnare in modo regolare, fino a 60"
            "pt" -> "Tantos quantos este dispositivo consegue desenhar de forma fluida, até 60"
            "ptbr" -> "Quantos este dispositivo conseguir desenhar com fluidez, até 60"
            "pl" -> "Tyle, ile to urządzenie potrafi płynnie rysować, do 60"
            "th" -> "มากเท่าที่อุปกรณ์นี้แสดงได้อย่างราบรื่น สูงสุด 60"
            "ja" -> "この端末がなめらかに描画できる最大数（60まで）"
            "id" -> "Sebanyak yang dapat digambar perangkat ini dengan mulus, hingga 60"
            "bg" -> "Колкото това устройство може да изчертава плавно, до 60"
            "sl" -> "Kolikor jih ta naprava lahko enakomerno izriše, do 60"
            "ro" -> "Atâtea câte poate desena uniform acest dispozitiv, până la 60"
            "eu" -> "Gailu honek leun marraz ditzakeen adina, gehienez 60"
            "zh" -> "此裝置能流暢繪製的最高張數，最多 60"
            "zhhk" -> "此裝置能流暢繪製的最高張數，最多 60"
            "zhs" -> "此设备能流畅绘制的最高帧数，最多 60"
            "el" -> "Όσα μπορεί να σχεδιάσει ομαλά αυτή η συσκευή, έως 60"
            "cs" -> "Tolik, kolik toto zařízení zvládne plynule vykreslit, až 60"
            "fi" -> "Niin monta kuin tämä laite pystyy piirtämään tasaisesti, enintään 60"
            "sk" -> "Toľko, koľko toto zariadenie dokáže plynulo vykresliť, až 60"
            "da" -> "Så mange, som denne enhed kan tegne jævnt, op til 60"
            "hr" -> "Koliko ovaj uređaj može ravnomjerno iscrtati, do 60"
            "bs" -> "Koliko ovaj uređaj može ravnomjerno iscrtati, do 60"
            "sr" -> "Колико овај уређај може равномерно да исцрта, до 60"
            "ms" -> "Sebanyak yang peranti ini boleh lukis dengan lancar, sehingga 60"
            "hu" -> "Amennyit ez az eszköz egyenletesen ki tud rajzolni, legfeljebb 60"
            "tr" -> "Bu cihazın akıcı çizebildiği kadar, en fazla 60"
            "ar" -> "بقدر ما يستطيع هذا الجهاز رسمه بسلاسة، حتى 60"
            "he" -> "כמה שהמכשיר הזה יכול לצייר בצורה חלקה, עד 60"
            "ur" -> "جتنے یہ آلہ ہمواری سے دکھا سکے، زیادہ سے زیادہ 60"
            "sv" -> "Så många som enheten kan rita jämnt, upp till 60"
            "kn" -> "ಈ ಸಾಧನವು ಸರಾಗವಾಗಿ ಚಿತ್ರಿಸಬಹುದಾದಷ್ಟು, ಗರಿಷ್ಠ 60"
            "mr" -> "हे उपकरण सुरळीतपणे दाखवू शकेल तितके, कमाल 60"
            "nb" -> "Så mange som denne enheten kan tegne jevnt, opptil 60"
            "ru" -> "Сколько это устройство может плавно отрисовать, до 60"
            "uk" -> "Скільки цей пристрій може плавно відобразити, до 60"
            "vi" -> "Nhiều nhất mà thiết bị này có thể vẽ mượt mà, tối đa 60"
            "ml" -> "ഈ ഉപകരണത്തിന് സുഗമമായി വരയ്ക്കാനാകുന്നത്ര, പരമാവധി 60"
            "ta" -> "இந்தச் சாதனம் சீராக வரையக்கூடிய அளவு, அதிகபட்சம் 60"
            "te" -> "ఈ పరికరం సాఫీగా గీయగలిగినన్ని, గరిష్ఠంగా 60"
            "ko" -> "이 기기가 부드럽게 그릴 수 있는 만큼, 최대 60"
            "ca" -> "Tants com aquest dispositiu pugui dibuixar amb fluïdesa, fins a 60"
            "mk" -> "Колку што овој уред може рамномерно да исцрта, до 60"
            else -> return emptyList()
        }
        return listOf("As many as this device can draw evenly, up to 60" to t)
    }
}
