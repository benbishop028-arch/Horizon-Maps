package com.headunit.launcher

/** The words of Settings > Android Auto > Trip card size. */
internal object I18nTripSize {
    fun rows(code: String): List<Pair<String, String>> = WORDS[code]?.let {
        listOf("Trip card size" to it.first, "The arrival time's card on its own. Follows Card size until you change it" to it.second)
    }.orEmpty()

    private val WORDS = mapOf(
        "nl" to ("Grootte van de ritkaart" to "De kaart met de aankomsttijd, apart. Volgt Kaartgrootte tot je hem wijzigt"),
        "de" to ("Größe der Fahrtkarte" to "Die Karte mit der Ankunftszeit, für sich. Folgt der Kartengröße, bis du sie änderst"),
        "fr" to ("Taille de la carte de trajet" to "La carte de l'heure d'arrivée, à part. Suit la taille des cartes jusqu'à ce que vous la changiez"),
        "es" to ("Tamaño de la tarjeta de viaje" to "La tarjeta de la hora de llegada, por separado. Sigue el tamaño de las tarjetas hasta que lo cambies"),
        "esar" to ("Tamaño de la tarjeta de viaje" to "La tarjeta de la hora de llegada, por separado. Sigue el tamaño de las tarjetas hasta que lo cambies"),
        "esmx" to ("Tamaño de la tarjeta de viaje" to "La tarjeta de la hora de llegada, por separado. Sigue el tamaño de las tarjetas hasta que lo cambies"),
        "it" to ("Dimensione della scheda viaggio" to "La scheda con l'ora di arrivo, da sola. Segue la dimensione delle schede finché non la cambi"),
        "pt" to ("Tamanho do cartão da viagem" to "O cartão da hora de chegada, à parte. Segue o tamanho dos cartões até o alterar"),
        "ptbr" to ("Tamanho do cartão da viagem" to "O cartão da hora de chegada, à parte. Segue o tamanho dos cartões até você mudar"),
        "pl" to ("Rozmiar karty podróży" to "Karta z godziną przyjazdu, osobno. Taki sam jak rozmiar kart, dopóki go nie zmienisz"),
        "th" to ("ขนาดการ์ดการเดินทาง" to "การ์ดเวลาถึงแยกต่างหาก ใช้ตามขนาดการ์ดจนกว่าคุณจะเปลี่ยน"),
        "ja" to ("ルートカードのサイズ" to "到着時刻のカードだけのサイズ。変更するまではカードのサイズに合わせます"),
        "id" to ("Ukuran kartu perjalanan" to "Kartu waktu tiba, tersendiri. Mengikuti ukuran kartu sampai Anda mengubahnya"),
        "bg" to ("Размер на картата за пътуването" to "Картата с часа на пристигане, отделно. Следва размера на картите, докато не го промените"),
        "sl" to ("Velikost kartice poti" to "Kartica s časom prihoda, posebej. Sledi velikosti kartic, dokler je ne spremenite"),
        "ro" to ("Dimensiunea cardului călătoriei" to "Cardul cu ora sosirii, separat. Urmează dimensiunea cardurilor până o schimbi"),
        "eu" to ("Bidaiaren txartelaren tamaina" to "Iriste-orduaren txartela, bereizita. Txartelen tamainari jarraitzen dio aldatu arte"),
        "zh" to ("行程卡片大小" to "單獨調整顯示抵達時間的卡片。更改之前會跟隨卡片大小"),
        "zhhk" to ("行程卡片大小" to "單獨調整顯示到達時間的卡片。更改之前會跟隨卡片大小"),
        "zhs" to ("行程卡片大小" to "单独调整显示到达时间的卡片。更改之前会跟随卡片大小"),
        "el" to ("Μέγεθος κάρτας διαδρομής" to "Η κάρτα με την ώρα άφιξης, ξεχωριστά. Ακολουθεί το μέγεθος καρτών μέχρι να το αλλάξετε"),
        "cs" to ("Velikost karty cesty" to "Karta s časem příjezdu, zvlášť. Řídí se velikostí karet, dokud ji nezměníte"),
        "fi" to ("Matkakortin koko" to "Saapumisajan kortti erikseen. Seuraa korttien kokoa, kunnes muutat sitä"),
        "sk" to ("Veľkosť karty cesty" to "Karta s časom príchodu, zvlášť. Riadi sa veľkosťou kariet, kým ju nezmeníte"),
        "da" to ("Størrelse på turkortet" to "Kortet med ankomsttiden for sig. Følger kortstørrelsen, indtil du ændrer den"),
        "hr" to ("Veličina kartice putovanja" to "Kartica s vremenom dolaska, zasebno. Prati veličinu kartica dok je ne promijenite"),
        "bs" to ("Veličina kartice putovanja" to "Kartica s vremenom dolaska, zasebno. Prati veličinu kartica dok je ne promijenite"),
        "sr" to ("Величина картице путовања" to "Картица с временом доласка, засебно. Прати величину картица док је не промените"),
        "ms" to ("Saiz kad perjalanan" to "Kad waktu tiba, secara berasingan. Mengikut saiz kad sehingga anda mengubahnya"),
        "hu" to ("Az útkártya mérete" to "Az érkezési idő kártyája külön. A kártyaméretet követi, amíg meg nem változtatja"),
        "tr" to ("Yolculuk kartı boyutu" to "Varış saati kartı, ayrı olarak. Siz değiştirene kadar kart boyutunu izler"),
        "ar" to ("حجم بطاقة الرحلة" to "بطاقة وقت الوصول وحدها. تتبع حجم البطاقات إلى أن تغيّره"),
        "he" to ("גודל כרטיס הנסיעה" to "הכרטיס עם שעת ההגעה, בנפרד. עוקב אחר גודל הכרטיסים עד שתשנו אותו"),
        "ur" to ("سفر کارڈ کا سائز" to "پہنچنے کے وقت والا کارڈ، الگ سے۔ جب تک آپ نہ بدلیں، کارڈ کے سائز کے مطابق رہتا ہے"),
        "sv" to ("Resekortets storlek" to "Kortet med ankomsttiden för sig. Följer kortstorleken tills du ändrar den"),
        "kn" to ("ಪ್ರಯಾಣ ಕಾರ್ಡ್ ಗಾತ್ರ" to "ತಲುಪುವ ಸಮಯದ ಕಾರ್ಡ್ ಪ್ರತ್ಯೇಕವಾಗಿ. ನೀವು ಬದಲಾಯಿಸುವವರೆಗೆ ಕಾರ್ಡ್ ಗಾತ್ರವನ್ನು ಅನುಸರಿಸುತ್ತದೆ"),
        "mr" to ("प्रवास कार्डचा आकार" to "पोहोचण्याच्या वेळेचे कार्ड, स्वतंत्रपणे. तुम्ही बदलेपर्यंत कार्डच्या आकारानुसार राहते"),
        "nb" to ("Størrelse på turkortet" to "Kortet med ankomsttiden for seg. Følger kortstørrelsen til du endrer den"),
        "ru" to ("Размер карточки поездки" to "Карточка со временем прибытия, отдельно. Следует размеру карточек, пока вы его не измените"),
        "uk" to ("Розмір картки поїздки" to "Картка з часом прибуття, окремо. Відповідає розміру карток, доки ви його не зміните"),
        "vi" to ("Cỡ thẻ chuyến đi" to "Riêng thẻ giờ đến. Theo cỡ thẻ cho đến khi bạn thay đổi"),
        "ml" to ("യാത്രാ കാർഡിന്റെ വലുപ്പം" to "എത്തുന്ന സമയത്തിന്റെ കാർഡ് മാത്രം. നിങ്ങൾ മാറ്റുന്നതുവരെ കാർഡ് വലുപ്പം പിന്തുടരുന്നു"),
        "ta" to ("பயண அட்டையின் அளவு" to "வந்து சேரும் நேரத்தின் அட்டை தனியாக. நீங்கள் மாற்றும் வரை அட்டை அளவைப் பின்பற்றும்"),
        "te" to ("ప్రయాణ కార్డ్ పరిమాణం" to "చేరుకునే సమయం కార్డ్ విడిగా. మీరు మార్చే వరకు కార్డ్ పరిమాణాన్ని అనుసరిస్తుంది"),
        "ko" to ("이동 카드 크기" to "도착 시간 카드만 따로 조절합니다. 변경하기 전에는 카드 크기를 따릅니다"),
        "ca" to ("Mida de la targeta del viatge" to "La targeta de l'hora d'arribada, a part. Segueix la mida de les targetes fins que la canviïs"),
        "mk" to ("Големина на картичката за патувањето" to "Картичката со времето на пристигнување, одделно. Ја следи големината на картичките додека не ја смените"),
        "sq" to ("Madhësia e kartës së udhëtimit" to "Karta me orën e mbërritjes, më vete. Ndjek madhësinë e kartave derisa ta ndryshoni"),
    )
}
