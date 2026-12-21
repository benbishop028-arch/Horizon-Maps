package com.headunit.launcher

/**
 * Settings › 3D › Tap to highlight: the line under it (lit-up buildings were the old Mapbox map's; tapping a shop or place still
 * shows it). Each language: the 1 string of [en].
 */
internal object I18nTapPlaces {
    private val en: List<String> = listOf(
        "Tap a shop or place on the map to see what it is and go there",
    )

    private val t: Map<String, List<String>> get() = mapOf(
        "nl" to listOf("Tik op een winkel of plek op de kaart om te zien wat het is en erheen te gaan"),
        "de" to listOf("Tippe auf ein Geschäft oder einen Ort auf der Karte, um zu sehen, was es ist, und dorthin zu fahren"),
        "fr" to listOf("Touchez un commerce ou un lieu sur la carte pour voir ce que c'est et vous y rendre"),
        "es" to listOf("Toca una tienda o un lugar en el mapa para ver qué es e ir allí"),
        "esar" to listOf("Tocá un negocio o un lugar en el mapa para ver qué es e ir ahí"),
        "esmx" to listOf("Toca una tienda o un lugar en el mapa para ver qué es e ir ahí"),
        "it" to listOf("Tocca un negozio o un luogo sulla mappa per vedere cos'è e andarci"),
        "pt" to listOf("Toque numa loja ou num local no mapa para ver o que é e ir até lá"),
        "ptbr" to listOf("Toque em uma loja ou local no mapa para ver o que é e ir até lá"),
        "pl" to listOf("Dotknij sklepu lub miejsca na mapie, aby zobaczyć, co to jest, i tam pojechać"),
        "th" to listOf("แตะร้านค้าหรือสถานที่บนแผนที่เพื่อดูว่าคืออะไรและไปที่นั่น"),
        "ja" to listOf("地図上のお店や場所をタップすると、何かを確認してそこへ向かえます"),
        "id" to listOf("Ketuk toko atau tempat di peta untuk melihat apa itu dan pergi ke sana"),
        "bg" to listOf("Докоснете магазин или място на картата, за да видите какво е и да отидете там"),
        "sl" to listOf("Tapnite trgovino ali kraj na zemljevidu, da vidite, kaj je, in se odpeljete tja"),
        "ro" to listOf("Atinge un magazin sau un loc pe hartă ca să vezi ce este și să mergi acolo"),
        "eu" to listOf("Ukitu mapako denda edo leku bat zer den ikusteko eta hara joateko"),
        "zh" to listOf("轻触地图上的商店或地点，查看它是什么并前往"),
        "zhhk" to listOf("輕觸地圖上的商店或地點，查看它是甚麼並前往"),
        "zhs" to listOf("轻触地图上的商店或地点，查看它是什么并前往"),
        "el" to listOf("Πατήστε ένα κατάστημα ή μέρος στον χάρτη για να δείτε τι είναι και να πάτε εκεί"),
        "cs" to listOf("Klepněte na obchod nebo místo na mapě, uvidíte, co to je, a můžete tam jet"),
        "fi" to listOf("Napauta kauppaa tai paikkaa kartalla nähdäksesi, mikä se on, ja mennäksesi sinne"),
        "sk" to listOf("Ťuknite na obchod alebo miesto na mape, uvidíte, čo to je, a môžete tam ísť"),
        "da" to listOf("Tryk på en butik eller et sted på kortet for at se, hvad det er, og køre derhen"),
        "hr" to listOf("Dodirnite trgovinu ili mjesto na karti da vidite što je i krenete onamo"),
        "ms" to listOf("Ketik kedai atau tempat pada peta untuk melihat apa itu dan pergi ke sana"),
        "hu" to listOf("Koppints egy üzletre vagy helyre a térképen, hogy lásd, mi az, és odamehess"),
        "tr" to listOf("Ne olduğunu görmek ve oraya gitmek için haritada bir mağazaya veya yere dokunun"),
        "sr" to listOf("Додирните продавницу или место на мапи да видите шта је и кренете тамо"),
        "mk" to listOf("Допрете продавница или место на картата за да видите што е и да отидете таму"),
        "ar" to listOf("المس متجرًا أو مكانًا على الخريطة لترى ما هو وتذهب إليه"),
        "he" to listOf("הקישו על חנות או מקום במפה כדי לראות מה זה ולנסוע לשם"),
        "ur" to listOf("نقشے پر کسی دکان یا جگہ کو چھوئیں تاکہ دیکھیں کہ وہ کیا ہے اور وہاں جائیں"),
        "sv" to listOf("Tryck på en butik eller plats på kartan för att se vad det är och åka dit"),
        "bs" to listOf("Dodirnite prodavnicu ili mjesto na mapi da vidite šta je i krenete tamo"),
        "kn" to listOf("ಅದು ಏನೆಂದು ನೋಡಲು ಮತ್ತು ಅಲ್ಲಿಗೆ ಹೋಗಲು ನಕ್ಷೆಯಲ್ಲಿನ ಅಂಗಡಿ ಅಥವಾ ಸ್ಥಳವನ್ನು ಟ್ಯಾಪ್ ಮಾಡಿ"),
        "mr" to listOf("ते काय आहे ते पाहण्यासाठी आणि तिथे जाण्यासाठी नकाशावरील दुकान किंवा ठिकाणावर टॅप करा"),
        "nb" to listOf("Trykk på en butikk eller et sted på kartet for å se hva det er og kjøre dit"),
        "ru" to listOf("Нажмите на магазин или место на карте, чтобы увидеть, что это, и поехать туда"),
        "uk" to listOf("Торкніться магазину чи місця на карті, щоб побачити, що це, і поїхати туди"),
        "vi" to listOf("Chạm vào cửa hàng hoặc địa điểm trên bản đồ để xem đó là gì và đi đến đó"),
        "ml" to listOf("അത് എന്താണെന്ന് കാണാനും അവിടേക്ക് പോകാനും മാപ്പിലെ കടയിലോ സ്ഥലത്തോ ടാപ്പ് ചെയ്യുക"),
        "ta" to listOf("அது என்ன என்று பார்க்கவும் அங்கு செல்லவும் வரைபடத்தில் உள்ள கடை அல்லது இடத்தைத் தட்டவும்"),
        "ko" to listOf("지도에서 가게나 장소를 탭하면 무엇인지 보고 그곳으로 갈 수 있어요"),
        "ca" to listOf("Toca una botiga o un lloc del mapa per veure què és i anar-hi"),
        "sq" to listOf("Prek një dyqan ose vend në hartë për të parë çfarë është dhe për të shkuar atje"),
        "te" to listOf("అది ఏమిటో చూడటానికి మరియు అక్కడికి వెళ్లడానికి మ్యాప్‌లోని దుకాణం లేదా స్థలాన్ని నొక్కండి"),
    )

    fun rows(code: String): List<Pair<String, String>> = t[code]?.let { en.zip(it) } ?: emptyList()
}
