package com.headunit.launcher

/** The "Location is off" pop-up shown at start when the phone's location switch is off (#520). Each entry: title, message, button. */
internal object I18nLocationOff {
    private const val MSG = "Turn on your phone's location so Horizon Nav can show where you are and plan routes from here."
    private val t: Map<String, Triple<String, String, String>> get() = mapOf(
        "nl" to Triple("Locatie staat uit", "Zet de locatie van je telefoon aan, zodat Horizon Nav kan tonen waar je bent en routes vanaf hier kan plannen.", "Instellingen openen"),
        "de" to Triple("Standort ist aus", "Schalte den Standort deines Telefons ein, damit Horizon Nav zeigen kann, wo du bist, und Routen von hier planen kann.", "Einstellungen öffnen"),
        "fr" to Triple("La localisation est désactivée", "Activez la localisation de votre téléphone pour que Horizon Nav puisse afficher où vous êtes et calculer des itinéraires d'ici.", "Ouvrir les réglages"),
        "es" to Triple("La ubicación está desactivada", "Activa la ubicación del teléfono para que Horizon Nav muestre dónde estás y planifique rutas desde aquí.", "Abrir ajustes"),
        "esar" to Triple("La ubicación está desactivada", "Activá la ubicación del teléfono para que Horizon Nav muestre dónde estás y planifique rutas desde acá.", "Abrir ajustes"),
        "esmx" to Triple("La ubicación está desactivada", "Activa la ubicación del teléfono para que Horizon Nav muestre dónde estás y planifique rutas desde aquí.", "Abrir ajustes"),
        "it" to Triple("La posizione è disattivata", "Attiva la posizione del telefono così Horizon Nav può mostrare dove sei e pianificare percorsi da qui.", "Apri impostazioni"),
        "pt" to Triple("A localização está desligada", "Ligue a localização do telemóvel para o Horizon Nav mostrar onde está e planear rotas a partir daqui.", "Abrir definições"),
        "ptbr" to Triple("A localização está desligada", "Ligue a localização do celular para o Horizon Nav mostrar onde você está e planejar rotas a partir daqui.", "Abrir configurações"),
        "pl" to Triple("Lokalizacja jest wyłączona", "Włącz lokalizację w telefonie, aby Horizon Nav mógł pokazać, gdzie jesteś, i planować trasy stąd.", "Otwórz ustawienia"),
        "th" to Triple("ตำแหน่งปิดอยู่", "เปิดตำแหน่งในโทรศัพท์เพื่อให้ Horizon Nav แสดงตำแหน่งของคุณและวางแผนเส้นทางจากที่นี่", "เปิดการตั้งค่า"),
        "ja" to Triple("位置情報がオフです", "Horizon Nav が現在地を表示し、ここからのルートを計画できるように、スマートフォンの位置情報をオンにしてください。", "設定を開く"),
        "id" to Triple("Lokasi mati", "Aktifkan lokasi ponsel agar Horizon Nav dapat menampilkan posisi Anda dan merencanakan rute dari sini.", "Buka pengaturan"),
        "bg" to Triple("Местоположението е изключено", "Включете местоположението на телефона, за да може Horizon Nav да показва къде сте и да планира маршрути оттук.", "Отваряне на настройките"),
        "sl" to Triple("Lokacija je izklopljena", "Vklopite lokacijo telefona, da bo Horizon Nav lahko prikazal, kje ste, in načrtoval poti od tu.", "Odpri nastavitve"),
        "ro" to Triple("Locația este oprită", "Pornește locația telefonului ca Horizon Nav să poată arăta unde ești și să planifice rute de aici.", "Deschide setările"),
        "eu" to Triple("Kokapena desaktibatuta dago", "Aktibatu telefonoaren kokapena Horizon Nav-ek non zauden erakuts dezan eta hemendik ibilbideak plana ditzan.", "Ireki ezarpenak"),
        "zh" to Triple("位置資訊已關閉", "請開啟手機的位置資訊，讓 Horizon Nav 顯示你的位置並從這裡規劃路線。", "開啟設定"),
        "zhhk" to Triple("位置資訊已關閉", "請開啟手機嘅位置資訊，等 Horizon Nav 顯示你嘅位置同由呢度規劃路線。", "開啟設定"),
        "zhs" to Triple("位置信息已关闭", "请打开手机的位置信息，让 Horizon Nav 显示你的位置并从这里规划路线。", "打开设置"),
        "el" to Triple("Η τοποθεσία είναι απενεργοποιημένη", "Ενεργοποιήστε την τοποθεσία του τηλεφώνου για να δείχνει το Horizon Nav πού βρίσκεστε και να σχεδιάζει διαδρομές από εδώ.", "Άνοιγμα ρυθμίσεων"),
        "cs" to Triple("Poloha je vypnutá", "Zapněte v telefonu polohu, aby Horizon Nav mohl ukázat, kde jste, a plánovat trasy odsud.", "Otevřít nastavení"),
        "fi" to Triple("Sijainti on pois päältä", "Kytke puhelimen sijainti päälle, jotta Horizon Nav voi näyttää, missä olet, ja suunnitella reittejä täältä.", "Avaa asetukset"),
        "sk" to Triple("Poloha je vypnutá", "Zapnite v telefóne polohu, aby Horizon Nav mohol ukázať, kde ste, a plánovať trasy odtiaľto.", "Otvoriť nastavenia"),
        "da" to Triple("Placering er slået fra", "Slå telefonens placering til, så Horizon Nav kan vise, hvor du er, og planlægge ruter herfra.", "Åbn indstillinger"),
        "hr" to Triple("Lokacija je isključena", "Uključite lokaciju telefona kako bi Horizon Nav mogao prikazati gdje ste i planirati rute odavde.", "Otvori postavke"),
        "bs" to Triple("Lokacija je isključena", "Uključite lokaciju telefona kako bi Horizon Nav mogao prikazati gdje ste i planirati rute odavde.", "Otvori postavke"),
        "sr" to Triple("Lokacija je isključena", "Uključite lokaciju telefona da bi Horizon Nav mogao da prikaže gde ste i planira rute odavde.", "Otvori podešavanja"),
        "ms" to Triple("Lokasi dimatikan", "Hidupkan lokasi telefon supaya Horizon Nav dapat menunjukkan di mana anda berada dan merancang laluan dari sini.", "Buka tetapan"),
        "hu" to Triple("A helymeghatározás ki van kapcsolva", "Kapcsold be a telefon helyét, hogy a Horizon Nav megmutathassa, hol vagy, és innen tervezhessen útvonalakat.", "Beállítások megnyitása"),
        "tr" to Triple("Konum kapalı", "Horizon Nav'ın nerede olduğunuzu gösterebilmesi ve buradan rota planlayabilmesi için telefonunuzun konumunu açın.", "Ayarları aç"),
        "ar" to Triple("الموقع متوقف", "شغّل الموقع في هاتفك ليتمكن Horizon Nav من عرض مكانك وتخطيط المسارات من هنا.", "فتح الإعدادات"),
        "he" to Triple("המיקום כבוי", "הפעל את המיקום בטלפון כדי ש-Horizon Nav יוכל להציג איפה אתה ולתכנן מסלולים מכאן.", "פתח הגדרות"),
        "ur" to Triple("مقام بند ہے", "اپنے فون کا مقام آن کریں تاکہ Horizon Nav دکھا سکے کہ آپ کہاں ہیں اور یہاں سے راستے بنا سکے۔", "ترتیبات کھولیں"),
        "sv" to Triple("Plats är avstängd", "Slå på telefonens plats så att Horizon Nav kan visa var du är och planera rutter härifrån.", "Öppna inställningar"),
        "kn" to Triple("ಸ್ಥಳ ಆಫ್ ಆಗಿದೆ", "Horizon Nav ನೀವು ಎಲ್ಲಿದ್ದೀರಿ ಎಂದು ತೋರಿಸಲು ಮತ್ತು ಇಲ್ಲಿಂದ ಮಾರ್ಗ ಯೋಜಿಸಲು ನಿಮ್ಮ ಫೋನ್‌ನ ಸ್ಥಳವನ್ನು ಆನ್ ಮಾಡಿ.", "ಸೆಟ್ಟಿಂಗ್‌ಗಳನ್ನು ತೆರೆಯಿರಿ"),
        "mr" to Triple("स्थान बंद आहे", "Horizon Nav ला तुम्ही कुठे आहात ते दाखवता यावे आणि येथून मार्ग आखता यावेत म्हणून फोनचे स्थान चालू करा.", "सेटिंग्ज उघडा"),
        "nb" to Triple("Posisjon er slått av", "Slå på telefonens posisjon, så Horizon Nav kan vise hvor du er og planlegge ruter herfra.", "Åpne innstillinger"),
        "ru" to Triple("Геолокация выключена", "Включите геолокацию на телефоне, чтобы Horizon Nav показывал, где вы находитесь, и строил маршруты отсюда.", "Открыть настройки"),
        "uk" to Triple("Геолокацію вимкнено", "Увімкніть геолокацію на телефоні, щоб Horizon Nav показував, де ви, і будував маршрути звідси.", "Відкрити налаштування"),
        "vi" to Triple("Vị trí đang tắt", "Hãy bật vị trí trên điện thoại để Horizon Nav hiển thị nơi bạn đang ở và lập lộ trình từ đây.", "Mở cài đặt"),
        "ml" to Triple("ലൊക്കേഷൻ ഓഫാണ്", "Horizon Nav-ന് നിങ്ങൾ എവിടെയാണെന്ന് കാണിക്കാനും ഇവിടെ നിന്ന് റൂട്ട് പ്ലാൻ ചെയ്യാനും ഫോണിന്റെ ലൊക്കേഷൻ ഓണാക്കുക.", "ക്രമീകരണം തുറക്കുക"),
        "ta" to Triple("இருப்பிடம் அணைக்கப்பட்டுள்ளது", "Horizon Nav நீங்கள் எங்கே இருக்கிறீர்கள் என்பதைக் காட்டவும் இங்கிருந்து வழிகளைத் திட்டமிடவும் உங்கள் தொலைபேசியின் இருப்பிடத்தை இயக்குங்கள்.", "அமைப்புகளைத் திற"),
        "te" to Triple("లొకేషన్ ఆఫ్‌లో ఉంది", "Horizon Nav మీరు ఎక్కడ ఉన్నారో చూపడానికి మరియు ఇక్కడి నుండి మార్గాలను ప్లాన్ చేయడానికి మీ ఫోన్ లొకేషన్‌ను ఆన్ చేయండి.", "సెట్టింగ్‌లు తెరవండి"),
        "ko" to Triple("위치가 꺼져 있습니다", "Horizon Nav가 현재 위치를 표시하고 여기서부터 경로를 계획할 수 있도록 휴대전화의 위치를 켜세요.", "설정 열기"),
        "ca" to Triple("La ubicació està desactivada", "Activa la ubicació del telèfon perquè Horizon Nav pugui mostrar on ets i planificar rutes des d'aquí.", "Obre els paràmetres"),
        "mk" to Triple("Локацијата е исклучена", "Вклучете ја локацијата на телефонот за Horizon Nav да покажува каде сте и да планира патања одовде.", "Отвори поставки"),
    )

    fun rows(code: String): List<Pair<String, String>> {
        val x = t[code] ?: return emptyList()
        return listOf("Location is off" to x.first, MSG to x.second, "Open settings" to x.third)
    }
}
