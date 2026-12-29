package com.headunit.launcher

/** How bright the route line is at night. */
internal object I18nRouteNight {
    private val keys = listOf("Route line at night", "Softer and Dark take the glare off a dark map, in any colour", "Bright", "Softer", "Dark")

    private val t: Map<String, List<String>> get() = mapOf(
        "nl" to listOf("Routelijn 's nachts", "Met Zachter en Donker is de routelijn minder fel op een donkere kaart, ongeacht de kleur.", "Helder", "Zachter", "Donker"),
        "de" to listOf("Routenlinie bei Nacht", "Sanfter und Dunkel nehmen der Linie auf dunkler Karte die Blendung, in jeder Farbe", "Hell", "Sanfter", "Dunkel"),
        "fr" to listOf("Ligne d'itinéraire la nuit", "Plus douce et Sombre évitent l'éblouissement sur une carte sombre, quelle que soit la couleur", "Vive", "Plus douce", "Sombre"),
        "es" to listOf("Línea de ruta de noche", "Más suave y Oscura quitan el deslumbramiento en un mapa oscuro, con cualquier color", "Brillante", "Más suave", "Oscura"),
        "esar" to listOf("Línea de ruta de noche", "Más suave y Oscura quitan el encandilamiento en un mapa oscuro, con cualquier color", "Brillante", "Más suave", "Oscura"),
        "esmx" to listOf("Línea de ruta de noche", "Más suave y Oscura quitan el deslumbramiento en un mapa oscuro, con cualquier color", "Brillante", "Más suave", "Oscura"),
        "it" to listOf("Linea del percorso di notte", "Più tenue e Scura evitano l'abbagliamento su una mappa scura, con qualsiasi colore", "Luminosa", "Più tenue", "Scura"),
        "pt" to listOf("Linha da rota à noite", "Mais suave e Escura tiram o encandeamento num mapa escuro, com qualquer cor", "Brilhante", "Mais suave", "Escura"),
        "ptbr" to listOf("Linha da rota à noite", "Mais suave e Escura tiram o ofuscamento em um mapa escuro, com qualquer cor", "Brilhante", "Mais suave", "Escura"),
        "pl" to listOf("Linia trasy w nocy", "Łagodniejsza i Ciemna nie rażą na ciemnej mapie, w każdym kolorze", "Jasna", "Łagodniejsza", "Ciemna"),
        "th" to listOf("เส้นทางตอนกลางคืน", "นุ่มขึ้นและเข้มช่วยลดแสงจ้าบนแผนที่มืด ใช้ได้กับทุกสี", "สว่าง", "นุ่มขึ้น", "เข้ม"),
        "ja" to listOf("夜のルート線", "「控えめ」と「暗い」は暗い地図でのまぶしさを抑えます。どの色でも使えます", "明るい", "控えめ", "暗い"),
        "id" to listOf("Garis rute malam hari", "Lebih lembut dan Gelap mengurangi silau di peta gelap, dengan warna apa pun", "Terang", "Lebih lembut", "Gelap"),
        "bg" to listOf("Линия на маршрута нощем", "По-мека и Тъмна премахват заслепяването върху тъмна карта, с всеки цвят", "Ярка", "По-мека", "Тъмна"),
        "sl" to listOf("Črta poti ponoči", "Mehkejša in Temna ne bleščita na temnem zemljevidu, v kateri koli barvi", "Svetla", "Mehkejša", "Temna"),
        "ro" to listOf("Linia traseului noaptea", "Mai blândă și Închisă elimină strălucirea pe o hartă întunecată, cu orice culoare", "Luminoasă", "Mai blândă", "Închisă"),
        "eu" to listOf("Ibilbidearen lerroa gauez", "Leunagoa eta Iluna aukerek distira kentzen dute mapa ilunean, edozein kolorerekin", "Distiratsua", "Leunagoa", "Iluna"),
        "zh" to listOf("夜間路線線條", "「柔和」與「深色」可減少深色地圖上的刺眼感，適用於任何顏色", "明亮", "柔和", "深色"),
        "zhhk" to listOf("夜間路線線條", "「柔和」與「深色」可減少深色地圖上的刺眼感，適用於任何顏色", "明亮", "柔和", "深色"),
        "zhs" to listOf("夜间路线线条", "“柔和”和“深色”可减少深色地图上的刺眼感，适用于任何颜色", "明亮", "柔和", "深色"),
        "el" to listOf("Γραμμή διαδρομής τη νύχτα", "Πιο απαλή και Σκούρα μειώνουν τη θάμβωση σε σκοτεινό χάρτη, με κάθε χρώμα", "Φωτεινή", "Πιο απαλή", "Σκούρα"),
        "cs" to listOf("Čára trasy v noci", "Jemnější a Tmavá neoslňují na tmavé mapě, v jakékoli barvě", "Jasná", "Jemnější", "Tmavá"),
        "fi" to listOf("Reittiviiva yöllä", "Pehmeämpi ja Tumma vähentävät häikäisyä tummalla kartalla, millä tahansa värillä", "Kirkas", "Pehmeämpi", "Tumma"),
        "sk" to listOf("Čiara trasy v noci", "Jemnejšia a Tmavá neoslňujú na tmavej mape, v každej farbe", "Jasná", "Jemnejšia", "Tmavá"),
        "da" to listOf("Rutelinje om natten", "Blødere og Mørk fjerner blændingen på et mørkt kort, i alle farver", "Lys", "Blødere", "Mørk"),
        "hr" to listOf("Linija rute noću", "Mekša i Tamna uklanjaju bliještanje na tamnoj karti, u svakoj boji", "Svijetla", "Mekša", "Tamna"),
        "bs" to listOf("Linija rute noću", "Mekša i Tamna uklanjaju bliještanje na tamnoj karti, u svakoj boji", "Svijetla", "Mekša", "Tamna"),
        "sr" to listOf("Линија руте ноћу", "Мекша и Тамна уклањају бљештање на тамној мапи, у свакој боји", "Светла", "Мекша", "Тамна"),
        "ms" to listOf("Garis laluan waktu malam", "Lebih lembut dan Gelap mengurangkan silau pada peta gelap, dengan apa-apa warna", "Terang", "Lebih lembut", "Gelap"),
        "hu" to listOf("Útvonal vonala éjjel", "A Lágyabb és a Sötét nem vakít a sötét térképen, bármelyik színnel", "Fényes", "Lágyabb", "Sötét"),
        "tr" to listOf("Gece rota çizgisi", "Daha yumuşak ve Koyu, karanlık haritada göz kamaşmasını azaltır; her renkle çalışır", "Parlak", "Daha yumuşak", "Koyu"),
        "ar" to listOf("خط المسار ليلًا", "«أهدأ» و«داكن» يزيلان الوهج على الخريطة الداكنة، مع أي لون", "ساطع", "أهدأ", "داكن"),
        "he" to listOf("קו המסלול בלילה", "רך יותר וכהה מפחיתים סנוור על מפה כהה, בכל צבע", "בהיר", "רך יותר", "כהה"),
        "ur" to listOf("رات میں راستے کی لکیر", "ہلکی اور گہری تاریک نقشے پر چمک کم کرتی ہیں، ہر رنگ کے ساتھ", "روشن", "ہلکی", "گہری"),
        "sv" to listOf("Ruttlinje på natten", "Mjukare och Mörk tar bort bländningen på en mörk karta, i alla färger", "Ljus", "Mjukare", "Mörk"),
        "kn" to listOf("ರಾತ್ರಿಯಲ್ಲಿ ಮಾರ್ಗದ ಗೆರೆ", "ಮೃದು ಮತ್ತು ಗಾಢ ಆಯ್ಕೆಗಳು ಕತ್ತಲ ನಕ್ಷೆಯಲ್ಲಿ ಹೊಳಪನ್ನು ಕಡಿಮೆ ಮಾಡುತ್ತವೆ, ಯಾವುದೇ ಬಣ್ಣದಲ್ಲಿ", "ಪ್ರಕಾಶಮಾನ", "ಮೃದು", "ಗಾಢ"),
        "mr" to listOf("रात्री मार्गाची रेषा", "सौम्य आणि गडद हे पर्याय गडद नकाशावरील चकाकी कमी करतात, कोणत्याही रंगात", "तेजस्वी", "सौम्य", "गडद"),
        "nb" to listOf("Rutelinje om natten", "Mykere og Mørk fjerner blendingen på et mørkt kart, i alle farger", "Lys", "Mykere", "Mørk"),
        "ru" to listOf("Линия маршрута ночью", "«Мягче» и «Тёмная» не слепят на тёмной карте, с любым цветом", "Яркая", "Мягче", "Тёмная"),
        "uk" to listOf("Лінія маршруту вночі", "«М'якша» і «Темна» не сліплять на темній карті, з будь-яким кольором", "Яскрава", "М'якша", "Темна"),
        "vi" to listOf("Đường tuyến ban đêm", "Dịu hơn và Tối giảm chói trên bản đồ tối, với mọi màu", "Sáng", "Dịu hơn", "Tối"),
        "ml" to listOf("രാത്രിയിലെ റൂട്ട് വര", "മൃദുവും ഇരുണ്ടതും ഇരുണ്ട മാപ്പിലെ തിളക്കം കുറയ്ക്കും, ഏത് നിറത്തിലും", "തെളിച്ചം", "മൃദു", "ഇരുണ്ടത്"),
        "ta" to listOf("இரவில் பாதைக் கோடு", "மென்மையானது, அடர்ந்தது ஆகியவை இருண்ட வரைபடத்தில் கண்கூச்சத்தைக் குறைக்கும், எந்த நிறத்திலும்", "பிரகாசமானது", "மென்மையானது", "அடர்ந்தது"),
        "te" to listOf("రాత్రి మార్గ రేఖ", "మృదువు, ముదురు ఎంపికలు చీకటి మ్యాప్‌పై మెరుపును తగ్గిస్తాయి, ఏ రంగులోనైనా", "ప్రకాశవంతం", "మృదువు", "ముదురు"),
        "ko" to listOf("야간 경로 선", "부드럽게와 어둡게는 어두운 지도에서 눈부심을 줄여 줍니다. 모든 색에 적용됩니다", "밝게", "부드럽게", "어둡게"),
        "ca" to listOf("Línia de ruta de nit", "Més suau i Fosca treuen l'enlluernament en un mapa fosc, amb qualsevol color", "Brillant", "Més suau", "Fosca"),
        "mk" to listOf("Линија на рутата ноќе", "Помека и Темна го отстрануваат блескањето на темна карта, со секоја боја", "Светла", "Помека", "Темна"),
        "sq" to listOf("Vija e rrugës natën", "Më e butë dhe E errët heqin verbimin në një hartë të errët, me çdo ngjyrë", "E ndritshme", "Më e butë", "E errët"),
    )

    fun rows(code: String): List<Pair<String, String>> = t[code]?.let { keys.zip(it) } ?: emptyList()
}
