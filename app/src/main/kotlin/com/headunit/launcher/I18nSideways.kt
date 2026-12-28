package com.headunit.launcher

/** The note on Settings › Layout & buttons › Card positions while the screen is upright. */
internal object I18nSideways {
    private const val KEY = "Turn card, trip card and speed position can be changed when the screen is sideways"

    fun rows(code: String): List<Pair<String, String>> = WORDS[code]?.let { listOf(KEY to it) }.orEmpty()

    private val WORDS = mapOf(
        "nl" to "De plaats van de afslagkaart, ritkaart en snelheid kan worden gewijzigd als het scherm liggend is",
        "de" to "Die Position von Abbiegekarte, Fahrtkarte und Tempo kann im Querformat geändert werden",
        "fr" to "La position de la carte de virage, de la carte de trajet et de la vitesse se change en mode paysage",
        "es" to "La posición de la tarjeta de giro, la del viaje y la velocidad se puede cambiar con la pantalla en horizontal",
        "esar" to "La posición de la tarjeta de giro, la del viaje y la velocidad se puede cambiar con la pantalla en horizontal",
        "esmx" to "La posición de la tarjeta de giro, la del viaje y la velocidad se puede cambiar con la pantalla en horizontal",
        "it" to "La posizione della scheda di svolta, della scheda viaggio e della velocità si può cambiare con lo schermo in orizzontale",
        "pt" to "A posição do cartão de viragem, do cartão de viagem e da velocidade pode ser alterada com o ecrã na horizontal",
        "ptbr" to "A posição do cartão de curva, do cartão da viagem e da velocidade pode ser alterada com a tela na horizontal",
        "pl" to "Położenie karty skrętu, karty podróży i prędkości można zmienić, gdy ekran jest poziomo",
        "th" to "ย้ายตำแหน่งการ์ดเลี้ยว การ์ดการเดินทาง และความเร็วได้เมื่อวางจอแนวนอน",
        "ja" to "画面が横向きのときは、右左折カード、到着カード、速度の位置を変更できます",
        "id" to "Posisi kartu belokan, kartu perjalanan, dan kecepatan dapat diubah saat layar mendatar",
        "bg" to "Мястото на картата за завой, картата за пътуването и скоростта се променя при хоризонтален екран",
        "sl" to "Položaj kartice za zavoj, kartice poti in hitrosti lahko spremenite, ko je zaslon ležeč",
        "ro" to "Poziția cardului de viraj, a cardului de călătorie și a vitezei se poate schimba cu ecranul pe orizontală",
        "eu" to "Biraketa-txartelaren, bidaia-txartelaren eta abiaduraren kokapena pantaila horizontalean dagoenean alda daiteke",
        "zh" to "螢幕橫放時，可以變更轉彎卡片、行程卡片和車速的位置",
        "zhhk" to "螢幕橫放時，可以更改轉彎卡、行程卡和車速的位置",
        "zhs" to "屏幕横放时，可以更改转弯卡片、行程卡片和车速的位置",
        "el" to "Η θέση της κάρτας στροφής, της κάρτας διαδρομής και της ταχύτητας αλλάζει όταν η οθόνη είναι οριζόντια",
        "cs" to "Polohu karty odbočky, karty cesty a rychlosti lze změnit, když je obrazovka na šířku",
        "fi" to "Käännöskortin, matkakortin ja nopeuden paikkaa voi muuttaa, kun näyttö on vaakasuunnassa",
        "sk" to "Polohu karty odbočenia, karty cesty a rýchlosti možno zmeniť, keď je obrazovka na šírku",
        "da" to "Placeringen af svingkortet, turkortet og hastigheden kan ændres, når skærmen ligger ned",
        "hr" to "Položaj kartice skretanja, kartice putovanja i brzine može se mijenjati kad je zaslon vodoravno",
        "bs" to "Položaj kartice skretanja, kartice putovanja i brzine može se mijenjati kada je ekran vodoravno",
        "sr" to "Položaj kartice skretanja, kartice putovanja i brzine može se menjati kada je ekran vodoravno",
        "ms" to "Kedudukan kad belokan, kad perjalanan dan kelajuan boleh ditukar apabila skrin melintang",
        "hu" to "A kanyarkártya, az útkártya és a sebesség helye fekvő képernyőn módosítható",
        "tr" to "Dönüş kartı, yolculuk kartı ve hız konumu ekran yatayken değiştirilebilir",
        "ar" to "يمكن تغيير موضع بطاقة الانعطاف وبطاقة الرحلة والسرعة عندما تكون الشاشة أفقية",
        "he" to "אפשר לשנות את מיקום כרטיס הפנייה, כרטיס הנסיעה והמהירות כשהמסך לרוחב",
        "ur" to "اسکرین آڑی ہونے پر موڑ کارڈ، سفر کارڈ اور رفتار کی جگہ بدلی جا سکتی ہے",
        "sv" to "Placeringen av svängkortet, resekortet och hastigheten kan ändras när skärmen är liggande",
        "kn" to "ಪರದೆ ಅಡ್ಡಲಾಗಿರುವಾಗ ತಿರುವು ಕಾರ್ಡ್, ಪ್ರಯಾಣ ಕಾರ್ಡ್ ಮತ್ತು ವೇಗದ ಸ್ಥಾನವನ್ನು ಬದಲಾಯಿಸಬಹುದು",
        "mr" to "स्क्रीन आडवी असताना वळण कार्ड, प्रवास कार्ड आणि वेगाची जागा बदलता येते",
        "nb" to "Plasseringen av svingkortet, turkortet og farten kan endres når skjermen ligger",
        "ru" to "Расположение карточки поворота, карточки поездки и скорости можно менять в горизонтальной ориентации",
        "uk" to "Розташування картки повороту, картки поїздки та швидкості можна змінити, коли екран горизонтально",
        "vi" to "Có thể đổi vị trí thẻ rẽ, thẻ chuyến đi và tốc độ khi màn hình nằm ngang",
        "ml" to "സ്ക്രീൻ വിലങ്ങനെയായിരിക്കുമ്പോൾ തിരിവ് കാർഡ്, യാത്രാ കാർഡ്, വേഗത എന്നിവയുടെ സ്ഥാനം മാറ്റാം",
        "ta" to "திரை கிடைமட்டமாக இருக்கும்போது திருப்ப அட்டை, பயண அட்டை, வேகம் ஆகியவற்றின் இடத்தை மாற்றலாம்",
        "te" to "స్క్రీన్ అడ్డంగా ఉన్నప్పుడు మలుపు కార్డ్, ప్రయాణ కార్డ్, వేగం స్థానాన్ని మార్చవచ్చు",
        "ko" to "화면이 가로일 때 회전 카드, 주행 카드, 속도의 위치를 바꿀 수 있습니다",
        "ca" to "La posició de la targeta de gir, la del viatge i la velocitat es pot canviar amb la pantalla en horitzontal",
        "mk" to "Местото на картичката за свртување, картичката за патувањето и брзината може да се смени кога екранот е хоризонтален",
        "sq" to "Vendi i kartës së kthesës, kartës së udhëtimit dhe shpejtësisë mund të ndryshohet kur ekrani është horizontal",
    )
}
