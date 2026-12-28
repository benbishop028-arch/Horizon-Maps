package com.headunit.launcher

/** What a car park or another place nearby is like, under its name ("Paid · 120 spaces"). */
internal object I18nParking {
    private val KEYS = listOf("Paid", "Multi-storey", "Underground", "Showers", "Accessible", "{0} spaces", "{0} points")

    fun rows(code: String): List<Pair<String, String>> = WORDS[code]?.let { KEYS.zip(it) }.orEmpty()

    private val WORDS = mapOf(
        "nl" to listOf("Betaald", "Parkeergarage", "Ondergronds", "Douches", "Rolstoeltoegankelijk", "{0} plaatsen", "{0} laadpunten"),
        "de" to listOf("Kostenpflichtig", "Parkhaus", "Tiefgarage", "Duschen", "Barrierefrei", "{0} Plätze", "{0} Ladepunkte"),
        "fr" to listOf("Payant", "À étages", "Souterrain", "Douches", "Accessible", "{0} places", "{0} bornes"),
        "es" to listOf("De pago", "De varias plantas", "Subterráneo", "Duchas", "Accesible", "{0} plazas", "{0} puntos de carga"),
        "esar" to listOf("Pago", "De varios pisos", "Subterráneo", "Duchas", "Accesible", "{0} lugares", "{0} puntos de carga"),
        "esmx" to listOf("De pago", "De varios niveles", "Subterráneo", "Regaderas", "Accesible", "{0} lugares", "{0} puntos de carga"),
        "it" to listOf("A pagamento", "Multipiano", "Sotterraneo", "Docce", "Accessibile", "{0} posti", "{0} punti di ricarica"),
        "pt" to listOf("Pago", "Vários pisos", "Subterrâneo", "Duches", "Acessível", "{0} lugares", "{0} pontos de carregamento"),
        "ptbr" to listOf("Pago", "Vários andares", "Subterrâneo", "Chuveiros", "Acessível", "{0} vagas", "{0} pontos de recarga"),
        "pl" to listOf("Płatny", "Wielopoziomowy", "Podziemny", "Prysznice", "Dostępny dla wózków", "Miejsca: {0}", "Punkty ładowania: {0}"),
        "th" to listOf("เสียค่าบริการ", "อาคารจอดรถ", "ใต้ดิน", "ห้องอาบน้ำ", "รองรับรถเข็น", "{0} ช่องจอด", "{0} จุดชาร์จ"),
        "ja" to listOf("有料", "立体駐車場", "地下", "シャワー", "バリアフリー", "{0}台", "充電器{0}基"),
        "id" to listOf("Berbayar", "Bertingkat", "Bawah tanah", "Pancuran", "Ramah kursi roda", "{0} tempat", "{0} titik pengisian"),
        "bg" to listOf("Платен", "Многоетажен", "Подземен", "Душове", "Достъпен", "Места: {0}", "Зарядни точки: {0}"),
        "sl" to listOf("Plačljivo", "Garažna hiša", "Podzemno", "Prhe", "Dostopno", "Mesta: {0}", "Polnilna mesta: {0}"),
        "ro" to listOf("Cu plată", "Supraetajată", "Subterană", "Dușuri", "Accesibil", "Locuri: {0}", "Puncte de încărcare: {0}"),
        "eu" to listOf("Ordainpekoa", "Solairu anitzekoa", "Lurpekoa", "Dutxak", "Irisgarria", "{0} plaza", "{0} karga-puntu"),
        "zh" to listOf("收費", "立體停車場", "地下", "淋浴間", "無障礙", "{0} 個車位", "{0} 個充電樁"),
        "zhhk" to listOf("收費", "多層停車場", "地下", "淋浴間", "無障礙", "{0} 個車位", "{0} 個充電位"),
        "zhs" to listOf("收费", "立体停车场", "地下", "淋浴间", "无障碍", "{0} 个车位", "{0} 个充电桩"),
        "el" to listOf("Με πληρωμή", "Πολυώροφο", "Υπόγειο", "Ντους", "Προσβάσιμο", "{0} θέσεις", "{0} σημεία φόρτισης"),
        "cs" to listOf("Placené", "Parkovací dům", "Podzemní", "Sprchy", "Bezbariérové", "Míst: {0}", "Nabíjecích bodů: {0}"),
        "fi" to listOf("Maksullinen", "Pysäköintitalo", "Maanalainen", "Suihkut", "Esteetön", "{0} paikkaa", "{0} latauspistettä"),
        "sk" to listOf("Platené", "Parkovací dom", "Podzemné", "Sprchy", "Bezbariérové", "Miest: {0}", "Nabíjacích bodov: {0}"),
        "da" to listOf("Betaling", "Parkeringshus", "Underjordisk", "Brusebad", "Handicapvenlig", "{0} pladser", "{0} ladepunkter"),
        "hr" to listOf("Plaća se", "Garaža na katove", "Podzemno", "Tuševi", "Pristupačno", "Mjesta: {0}", "Punjači: {0}"),
        "bs" to listOf("Plaća se", "Garaža na spratove", "Podzemno", "Tuševi", "Pristupačno", "Mjesta: {0}", "Punjači: {0}"),
        "sr" to listOf("Плаћа се", "Спратна гаража", "Подземно", "Тушеви", "Приступачно", "Места: {0}", "Пуњачи: {0}"),
        "ms" to listOf("Berbayar", "Bertingkat", "Bawah tanah", "Bilik mandi", "Mesra kerusi roda", "{0} petak", "{0} titik pengecasan"),
        "hu" to listOf("Fizetős", "Parkolóház", "Mélygarázs", "Zuhanyzó", "Akadálymentes", "{0} férőhely", "{0} töltőpont"),
        "tr" to listOf("Ücretli", "Katlı", "Yeraltı", "Duş", "Engelli erişimine uygun", "{0} yer", "{0} şarj noktası"),
        "ar" to listOf("مدفوع", "متعدد الطوابق", "تحت الأرض", "حمامات استحمام", "مناسب للكراسي المتحركة", "عدد الأماكن: {0}", "نقاط الشحن: {0}"),
        "he" to listOf("בתשלום", "חניון קומות", "תת-קרקעי", "מקלחות", "נגיש", "{0} מקומות", "{0} עמדות טעינה"),
        "ur" to listOf("ادائیگی والی", "کثیر منزلہ", "زیر زمین", "شاور", "وہیل چیئر کے لیے موزوں", "{0} جگہیں", "{0} چارجنگ پوائنٹس"),
        "sv" to listOf("Avgift", "Parkeringshus", "Underjordisk", "Duschar", "Tillgänglig", "{0} platser", "{0} laddpunkter"),
        "kn" to listOf("ಪಾವತಿಸಿದ", "ಬಹುಮಹಡಿ", "ಭೂಗತ", "ಶವರ್‌ಗಳು", "ಗಾಲಿಕುರ್ಚಿ ಸ್ನೇಹಿ", "{0} ಸ್ಥಳಗಳು", "{0} ಚಾರ್ಜಿಂಗ್ ಪಾಯಿಂಟ್‌ಗಳು"),
        "mr" to listOf("सशुल्क", "बहुमजली", "भूमिगत", "शॉवर", "व्हीलचेअरसाठी योग्य", "{0} जागा", "{0} चार्जिंग पॉइंट"),
        "nb" to listOf("Avgift", "Parkeringshus", "Under bakken", "Dusjer", "Tilgjengelig for rullestol", "{0} plasser", "{0} ladepunkter"),
        "ru" to listOf("Платно", "Многоуровневая", "Подземная", "Душевые", "Доступно для колясок", "Мест: {0}", "Зарядок: {0}"),
        "uk" to listOf("Платно", "Багаторівнева", "Підземна", "Душові", "Доступно для візків", "Місць: {0}", "Зарядок: {0}"),
        "vi" to listOf("Có thu phí", "Nhiều tầng", "Dưới lòng đất", "Phòng tắm", "Có lối cho xe lăn", "{0} chỗ", "{0} điểm sạc"),
        "ml" to listOf("പണമടയ്ക്കണം", "ബഹുനില", "ഭൂഗർഭം", "ഷവറുകൾ", "വീൽചെയർ സൗഹൃദം", "{0} ഇടങ്ങൾ", "{0} ചാർജിംഗ് പോയിന്റുകൾ"),
        "ta" to listOf("கட்டணம்", "பல அடுக்கு", "நிலத்தடி", "குளியலறைகள்", "சக்கர நாற்காலி வசதி", "{0} இடங்கள்", "{0} சார்ஜிங் புள்ளிகள்"),
        "te" to listOf("చెల్లింపు", "బహుళ అంతస్తులు", "భూగర్భం", "షవర్లు", "వీల్‌చైర్ సౌకర్యం", "{0} స్థలాలు", "{0} ఛార్జింగ్ పాయింట్లు"),
        "ko" to listOf("유료", "주차 타워", "지하", "샤워실", "휠체어 이용 가능", "주차 {0}면", "충전기 {0}기"),
        "ca" to listOf("De pagament", "De diverses plantes", "Subterrani", "Dutxes", "Accessible", "{0} places", "{0} punts de càrrega"),
        "mk" to listOf("Се плаќа", "Катна гаража", "Подземно", "Тушеви", "Пристапно", "Места: {0}", "Полначи: {0}"),
        "sq" to listOf("Me pagesë", "Me shumë kate", "Nëntokësor", "Dushe", "I aksesueshëm", "{0} vende", "{0} pika karikimi"),
    )
}
