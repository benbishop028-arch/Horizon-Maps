package com.headunit.launcher

/** The words for starting a route from another place (#637). */
internal object I18nStartFrom {
    private val KEYS = listOf("Start from", "Type an address or place")

    fun rows(code: String): List<Pair<String, String>> = WORDS[code]?.let { KEYS.zip(it) }.orEmpty()

    private val WORDS = mapOf(
        "nl" to listOf("Vertrekken vanaf", "Typ een adres of plaats"),
        "de" to listOf("Starten von", "Adresse oder Ort eingeben"),
        "fr" to listOf("Partir de", "Saisissez une adresse ou un lieu"),
        "es" to listOf("Salir desde", "Escribe una dirección o un lugar"),
        "esar" to listOf("Salir desde", "Escribí una dirección o un lugar"),
        "esmx" to listOf("Salir desde", "Escribe una dirección o un lugar"),
        "it" to listOf("Parti da", "Scrivi un indirizzo o un luogo"),
        "pt" to listOf("Partir de", "Escreva uma morada ou um local"),
        "ptbr" to listOf("Partir de", "Digite um endereço ou lugar"),
        "pl" to listOf("Wyrusz z", "Wpisz adres lub miejsce"),
        "th" to listOf("เริ่มจาก", "พิมพ์ที่อยู่หรือสถานที่"),
        "ja" to listOf("出発地", "住所または場所を入力"),
        "id" to listOf("Mulai dari", "Ketik alamat atau tempat"),
        "bg" to listOf("Тръгване от", "Въведете адрес или място"),
        "sl" to listOf("Začni od", "Vnesite naslov ali kraj"),
        "ro" to listOf("Pornire din", "Scrie o adresă sau un loc"),
        "eu" to listOf("Hasi hemendik", "Idatzi helbide edo leku bat"),
        "zh" to listOf("出發地", "輸入地址或地點"),
        "zhhk" to listOf("出發地", "輸入地址或地點"),
        "zhs" to listOf("出发地", "输入地址或地点"),
        "el" to listOf("Εκκίνηση από", "Πληκτρολογήστε διεύθυνση ή μέρος"),
        "cs" to listOf("Vyrazit z", "Zadejte adresu nebo místo"),
        "fi" to listOf("Lähtöpaikka", "Kirjoita osoite tai paikka"),
        "sk" to listOf("Vyraziť z", "Zadajte adresu alebo miesto"),
        "da" to listOf("Start fra", "Skriv en adresse eller et sted"),
        "hr" to listOf("Kreni od", "Upišite adresu ili mjesto"),
        "bs" to listOf("Kreni od", "Upišite adresu ili mjesto"),
        "sr" to listOf("Крени од", "Унесите адресу или место"),
        "ms" to listOf("Mula dari", "Taip alamat atau tempat"),
        "hu" to listOf("Indulás innen", "Írjon be egy címet vagy helyet"),
        "tr" to listOf("Şuradan başla", "Bir adres veya yer yazın"),
        "ar" to listOf("الانطلاق من", "اكتب عنوانًا أو مكانًا"),
        "he" to listOf("יציאה מ", "הקלידו כתובת או מקום"),
        "ur" to listOf("یہاں سے شروع کریں", "پتہ یا جگہ لکھیں"),
        "sv" to listOf("Starta från", "Skriv en adress eller plats"),
        "kn" to listOf("ಇಲ್ಲಿಂದ ಪ್ರಾರಂಭಿಸಿ", "ವಿಳಾಸ ಅಥವಾ ಸ್ಥಳವನ್ನು ಟೈಪ್ ಮಾಡಿ"),
        "mr" to listOf("येथून सुरू करा", "पत्ता किंवा ठिकाण टाइप करा"),
        "nb" to listOf("Start fra", "Skriv en adresse eller et sted"),
        "ru" to listOf("Откуда", "Введите адрес или место"),
        "uk" to listOf("Звідки", "Введіть адресу або місце"),
        "vi" to listOf("Xuất phát từ", "Nhập địa chỉ hoặc địa điểm"),
        "ml" to listOf("ഇവിടെ നിന്ന് തുടങ്ങുക", "വിലാസമോ സ്ഥലമോ ടൈപ്പ് ചെയ്യുക"),
        "ta" to listOf("இங்கிருந்து தொடங்கு", "முகவரி அல்லது இடத்தைத் தட்டச்சு செய்யவும்"),
        "te" to listOf("ఇక్కడి నుండి ప్రారంభించండి", "చిరునామా లేదా స్థలాన్ని టైప్ చేయండి"),
        "ko" to listOf("출발지", "주소 또는 장소 입력"),
        "ca" to listOf("Surt des de", "Escriu una adreça o un lloc"),
        "mk" to listOf("Тргни од", "Внесете адреса или место"),
        "sq" to listOf("Nisu nga", "Shkruani një adresë ose vend"),
    )
}
