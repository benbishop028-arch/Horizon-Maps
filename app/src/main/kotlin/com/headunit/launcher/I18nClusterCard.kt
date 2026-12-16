package com.headunit.launcher

/** The driver's display: where its turn card sits, and the same look as the main car screen (#566). */
internal object I18nClusterCard {
    private val en: List<String> = listOf("Driver's display card", "{0} · tap to move it", "Same look on the driver's display",
        "The main screen's map and colours, kept flat. Off gives Mapbox's plain driving map, lighter for the phone")

    private val t: Map<String, List<String>> get() = mapOf(
        "nl" to listOf("Infokaart op bestuurdersscherm", "{0} · tik om te verplaatsen", "Zelfde uiterlijk op bestuurdersscherm", "De kaart en kleuren van het hoofdscherm, plat. Uit geeft de eenvoudige rijkaart van Mapbox, lichter voor de telefoon"),
        "de" to listOf("Infokarte im Fahrerdisplay", "{0} · tippen zum Verschieben", "Gleiches Aussehen im Fahrerdisplay", "Karte und Farben des Hauptbildschirms, flach. Aus zeigt die einfache Fahrkarte von Mapbox, leichter für das Handy"),
        "fr" to listOf("Encadré sur l'écran conducteur", "{0} · touchez pour le déplacer", "Même aspect sur l'écran conducteur", "La carte et les couleurs de l'écran principal, à plat. Désactivé : la carte de conduite simple de Mapbox, plus légère pour le téléphone"),
        "es" to listOf("Tarjeta en la pantalla del conductor", "{0} · toque para moverla", "Mismo aspecto en la pantalla del conductor", "El mapa y los colores de la pantalla principal, en plano. Desactivado: el mapa de conducción sencillo de Mapbox, más ligero para el teléfono"),
        "esar" to listOf("Tarjeta en la pantalla del conductor", "{0} · tocá para moverla", "Mismo aspecto en la pantalla del conductor", "El mapa y los colores de la pantalla principal, en plano. Desactivado: el mapa de manejo sencillo de Mapbox, más liviano para el teléfono"),
        "esmx" to listOf("Tarjeta en la pantalla del conductor", "{0} · toca para moverla", "Mismo aspecto en la pantalla del conductor", "El mapa y los colores de la pantalla principal, en plano. Desactivado: el mapa de manejo sencillo de Mapbox, más ligero para el teléfono"),
        "it" to listOf("Scheda sul display del conducente", "{0} · tocca per spostarla", "Stesso aspetto sul display del conducente", "La mappa e i colori dello schermo principale, in piano. Disattivato: la mappa di guida semplice di Mapbox, più leggera per il telefono"),
        "pt" to listOf("Cartão no ecrã do condutor", "{0} · toque para mover", "Mesmo aspeto no ecrã do condutor", "O mapa e as cores do ecrã principal, em plano. Desligado: o mapa de condução simples da Mapbox, mais leve para o telemóvel"),
        "ptbr" to listOf("Cartão na tela do motorista", "{0} · toque para mover", "Mesma aparência na tela do motorista", "O mapa e as cores da tela principal, em plano. Desligado: o mapa de direção simples do Mapbox, mais leve para o celular"),
        "pl" to listOf("Karta na wyświetlaczu kierowcy", "{0} · dotknij, aby przesunąć", "Ten sam wygląd na wyświetlaczu kierowcy", "Mapa i kolory ekranu głównego, płasko. Wyłączone: prosta mapa jazdy Mapbox, lżejsza dla telefonu"),
        "th" to listOf("การ์ดบนจอผู้ขับ", "{0} · แตะเพื่อย้าย", "หน้าตาเหมือนกันบนจอผู้ขับ", "แผนที่และสีของจอหลัก แบบแบน ปิด: แผนที่ขับขี่แบบเรียบง่ายของ Mapbox เบากว่าสำหรับโทรศัพท์"),
        "ja" to listOf("ドライバーディスプレイのカード", "{0} · タップして移動", "ドライバーディスプレイも同じ見た目に", "メイン画面の地図と色を平面で表示。オフにすると Mapbox のシンプルな走行用地図になり、スマホの負担が軽くなります"),
        "id" to listOf("Kartu di layar pengemudi", "{0} · ketuk untuk memindahkan", "Tampilan sama di layar pengemudi", "Peta dan warna layar utama, datar. Mati: peta berkendara sederhana Mapbox, lebih ringan untuk ponsel"),
        "bg" to listOf("Карта на екрана на водача", "{0} · докосни за преместване", "Същият вид на екрана на водача", "Картата и цветовете на главния екран, плоски. Изключено: простата карта за шофиране на Mapbox, по-лека за телефона"),
        "sl" to listOf("Kartica na voznikovem zaslonu", "{0} · tapni za premik", "Enak videz na voznikovem zaslonu", "Zemljevid in barve glavnega zaslona, ploski. Izklopljeno: preprost vozni zemljevid Mapbox, lažji za telefon"),
        "ro" to listOf("Cardul de pe afișajul șoferului", "{0} · atinge pentru a-l muta", "Același aspect pe afișajul șoferului", "Harta și culorile ecranului principal, plat. Oprit: harta simplă de condus Mapbox, mai ușoară pentru telefon"),
        "eu" to listOf("Gidariaren pantailako txartela", "{0} · ukitu mugitzeko", "Itxura bera gidariaren pantailan", "Pantaila nagusiaren mapa eta koloreak, lauak. Desaktibatuta: Mapboxen gidatzeko mapa sinplea, arinagoa telefonoarentzat"),
        "zh" to listOf("駕駛顯示器上的卡片", "{0} · 輕觸以移動", "駕駛顯示器外觀相同", "主畫面的地圖和顏色，以平面顯示。關閉則顯示 Mapbox 的簡易駕駛地圖，手機負擔較輕"),
        "zhhk" to listOf("駕駛顯示屏上嘅卡", "{0} · 撳一下移動", "駕駛顯示屏外觀一樣", "主畫面嘅地圖同顏色，平面顯示。關咗就用 Mapbox 嘅簡單駕駛地圖，手機負擔輕啲"),
        "zhs" to listOf("驾驶员显示屏上的卡片", "{0} · 轻触以移动", "驾驶员显示屏外观相同", "主屏幕的地图和颜色，以平面显示。关闭则显示 Mapbox 的简易驾驶地图，手机负担较轻"),
        "el" to listOf("Κάρτα στην οθόνη οδηγού", "{0} · πάτησε για μετακίνηση", "Ίδια εμφάνιση στην οθόνη οδηγού", "Ο χάρτης και τα χρώματα της κύριας οθόνης, επίπεδα. Ανενεργό: ο απλός χάρτης οδήγησης της Mapbox, πιο ελαφρύς για το τηλέφωνο"),
        "cs" to listOf("Karta na displeji řidiče", "{0} · klepnutím posunete", "Stejný vzhled na displeji řidiče", "Mapa a barvy hlavní obrazovky, plošně. Vypnuto: jednoduchá jízdní mapa Mapbox, lehčí pro telefon"),
        "fi" to listOf("Kuljettajan näytön kortti", "{0} · siirrä napauttamalla", "Sama ulkoasu kuljettajan näytössä", "Päänäytön kartta ja värit litteänä. Pois: Mapboxin yksinkertainen ajokartta, kevyempi puhelimelle"),
        "sk" to listOf("Karta na displeji vodiča", "{0} · ťuknutím posuniete", "Rovnaký vzhľad na displeji vodiča", "Mapa a farby hlavnej obrazovky, plošne. Vypnuté: jednoduchá jazdná mapa Mapbox, ľahšia pre telefón"),
        "da" to listOf("Infokort på førerdisplayet", "{0} · tryk for at flytte det", "Samme udseende på førerdisplayet", "Hovedskærmens kort og farver, fladt. Fra giver Mapbox' enkle kørekort, lettere for telefonen"),
        "hr" to listOf("Kartica na vozačevom zaslonu", "{0} · dodirni za pomicanje", "Isti izgled na vozačevom zaslonu", "Karta i boje glavnog zaslona, ravno. Isključeno: jednostavna Mapbox karta za vožnju, lakša za mobitel"),
        "bs" to listOf("Kartica na vozačevom ekranu", "{0} · dodirni za pomjeranje", "Isti izgled na vozačevom ekranu", "Mapa i boje glavnog ekrana, ravno. Isključeno: jednostavna Mapbox mapa za vožnju, lakša za telefon"),
        "sr" to listOf("Картица на возачевом екрану", "{0} · додирни за померање", "Исти изглед на возачевом екрану", "Мапа и боје главног екрана, равно. Искључено: једноставна Mapbox мапа за вожњу, лакша за телефон"),
        "ms" to listOf("Kad pada paparan pemandu", "{0} · ketik untuk mengalihkannya", "Rupa sama pada paparan pemandu", "Peta dan warna skrin utama, rata. Mati: peta pemanduan ringkas Mapbox, lebih ringan untuk telefon"),
        "hu" to listOf("Kártya a vezetői kijelzőn", "{0} · koppints az áthelyezéshez", "Ugyanaz a megjelenés a vezetői kijelzőn", "A főképernyő térképe és színei, laposan. Ki: a Mapbox egyszerű vezetési térképe, könnyebb a telefonnak"),
        "tr" to listOf("Sürücü ekranındaki kart", "{0} · taşımak için dokunun", "Sürücü ekranında aynı görünüm", "Ana ekranın haritası ve renkleri, düz. Kapalı: Mapbox'ın sade sürüş haritası, telefon için daha hafif"),
        "ar" to listOf("البطاقة على شاشة السائق", "{0} · انقر لتحريكها", "المظهر نفسه على شاشة السائق", "خريطة الشاشة الرئيسية وألوانها، مسطّحة. الإيقاف يعرض خريطة القيادة البسيطة من Mapbox، أخف على الهاتف"),
        "he" to listOf("הכרטיס בצג הנהג", "{0} · הקש כדי להזיז", "אותו מראה בצג הנהג", "המפה והצבעים של המסך הראשי, שטוחים. כבוי: מפת הנהיגה הפשוטה של Mapbox, קלה יותר לטלפון"),
        "ur" to listOf("ڈرائیور ڈسپلے پر کارڈ", "{0} · ہٹانے کے لیے ٹیپ کریں", "ڈرائیور ڈسپلے پر ایک جیسا انداز", "مرکزی اسکرین کا نقشہ اور رنگ، ہموار۔ بند: Mapbox کا سادہ ڈرائیونگ نقشہ، فون کے لیے ہلکا"),
        "sv" to listOf("Infokort på förardisplayen", "{0} · tryck för att flytta det", "Samma utseende på förardisplayen", "Huvudskärmens karta och färger, platt. Av ger Mapbox enkla körkarta, lättare för telefonen"),
        "kn" to listOf("ಚಾಲಕ ಪ್ರದರ್ಶಕದ ಕಾರ್ಡ್", "{0} · ಸರಿಸಲು ಟ್ಯಾಪ್ ಮಾಡಿ", "ಚಾಲಕ ಪ್ರದರ್ಶಕದಲ್ಲೂ ಅದೇ ನೋಟ", "ಮುಖ್ಯ ಪರದೆಯ ನಕ್ಷೆ ಮತ್ತು ಬಣ್ಣಗಳು, ಸಮತಟ್ಟಾಗಿ. ಆಫ್: Mapbox ನ ಸರಳ ಚಾಲನಾ ನಕ್ಷೆ, ಫೋನ್‌ಗೆ ಹಗುರ"),
        "mr" to listOf("ड्रायव्हर डिस्प्लेवरील कार्ड", "{0} · हलवण्यासाठी टॅप करा", "ड्रायव्हर डिस्प्लेवर तेच स्वरूप", "मुख्य स्क्रीनचा नकाशा आणि रंग, सपाट. बंद: Mapbox चा साधा ड्रायव्हिंग नकाशा, फोनसाठी हलका"),
        "nb" to listOf("Infokort på førerdisplayet", "{0} · trykk for å flytte det", "Samme utseende på førerdisplayet", "Hovedskjermens kart og farger, flatt. Av gir Mapbox sitt enkle kjørekart, lettere for telefonen"),
        "ru" to listOf("Карточка на экране водителя", "{0} · нажмите, чтобы сдвинуть", "Тот же вид на экране водителя", "Карта и цвета главного экрана, плоско. Выкл.: простая карта для вождения Mapbox, легче для телефона"),
        "uk" to listOf("Картка на екрані водія", "{0} · торкніться, щоб посунути", "Той самий вигляд на екрані водія", "Мапа й кольори головного екрана, пласко. Вимк.: проста мапа для водіння Mapbox, легша для телефона"),
        "vi" to listOf("Thẻ trên màn hình người lái", "{0} · chạm để di chuyển", "Giao diện giống trên màn hình người lái", "Bản đồ và màu của màn hình chính, dạng phẳng. Tắt: bản đồ lái xe đơn giản của Mapbox, nhẹ hơn cho điện thoại"),
        "ml" to listOf("ഡ്രൈവർ ഡിസ്‌പ്ലേയിലെ കാർഡ്", "{0} · നീക്കാൻ ടാപ്പ് ചെയ്യുക", "ഡ്രൈവർ ഡിസ്‌പ്ലേയിലും ഒരേ രൂപം", "പ്രധാന സ്ക്രീനിന്റെ മാപ്പും നിറങ്ങളും, പരന്ന രീതിയിൽ. ഓഫ്: Mapbox-ന്റെ ലളിതമായ ഡ്രൈവിംഗ് മാപ്പ്, ഫോണിന് ഭാരം കുറവ്"),
        "ta" to listOf("ஓட்டுநர் திரையில் அட்டை", "{0} · நகர்த்த தட்டவும்", "ஓட்டுநர் திரையிலும் அதே தோற்றம்", "முதன்மைத் திரையின் வரைபடமும் நிறங்களும், தட்டையாக. அணைத்தால்: Mapbox-இன் எளிய ஓட்டுநர் வரைபடம், தொலைபேசிக்கு இலகுவானது"),
        "te" to listOf("డ్రైవర్ డిస్‌ప్లేపై కార్డ్", "{0} · జరపడానికి నొక్కండి", "డ్రైవర్ డిస్‌ప్లేపై అదే రూపం", "ప్రధాన స్క్రీన్ మ్యాప్ మరియు రంగులు, చదునుగా. ఆఫ్: Mapbox సాధారణ డ్రైవింగ్ మ్యాప్, ఫోన్‌కు తేలిక"),
        "ko" to listOf("운전자 디스플레이 카드", "{0} · 탭하여 이동", "운전자 디스플레이도 같은 모양", "메인 화면의 지도와 색상을 평면으로 표시합니다. 끄면 Mapbox의 간단한 주행 지도로, 휴대폰 부담이 적습니다"),
        "ca" to listOf("Targeta a la pantalla del conductor", "{0} · toca per moure-la", "El mateix aspecte a la pantalla del conductor", "El mapa i els colors de la pantalla principal, en pla. Desactivat: el mapa de conducció senzill de Mapbox, més lleuger per al telèfon"),
        "mk" to listOf("Картичка на екранот на возачот", "{0} · допри за поместување", "Ист изглед на екранот на возачот", "Мапата и боите на главниот екран, рамно. Исклучено: едноставната мапа за возење на Mapbox, полесна за телефонот"),
    )

    fun rows(code: String): List<Pair<String, String>> {
        val x = t[code] ?: return emptyList()
        return en.zip(x)
    }
}
