package com.headunit.launcher

/** Red-light camera warning and label. Each language: the 2 strings in the order of [en]. */
internal object I18nRedLight {
    private val en: List<String> = listOf(
        "Red-light camera ahead",
        "Red-light camera",
    )

    private val t: Map<String, List<String>> get() = mapOf(
        "nl" to listOf("Roodlichtcamera in de buurt", "Roodlichtcamera"),
        "de" to listOf("Rotlichtblitzer voraus", "Rotlichtblitzer"),
        "fr" to listOf("Radar de feu rouge à l'approche", "Radar de feu rouge"),
        "es" to listOf("Cámara de semáforo más adelante", "Cámara de semáforo"),
        "esar" to listOf("Cámara de semáforo más adelante", "Cámara de semáforo"),
        "esmx" to listOf("Cámara de semáforo más adelante", "Cámara de semáforo"),
        "it" to listOf("Telecamera semaforo più avanti", "Telecamera semaforo"),
        "pt" to listOf("Radar de semáforo à frente", "Radar de semáforo"),
        "ptbr" to listOf("Radar de semáforo à frente", "Radar de semáforo"),
        "pl" to listOf("Kamera na czerwonym świetle przed tobą", "Kamera na czerwonym świetle"),
        "th" to listOf("ข้างหน้ามีกล้องจับฝ่าไฟแดง", "กล้องจับฝ่าไฟแดง"),
        "ja" to listOf("この先、信号無視取締カメラがあります", "信号無視取締カメラ"),
        "id" to listOf("Ada kamera lampu merah di depan", "Kamera lampu merah"),
        "bg" to listOf("Внимание, камера за червен светофар", "Камера за червен светофар"),
        "sl" to listOf("Pred vami je kamera na rdeči luči", "Kamera na rdeči luči"),
        "ro" to listOf("Cameră semafor în față", "Cameră semafor"),
        "eu" to listOf("Semaforo gorriko kamera aurrean", "Semaforo gorriko kamera"),
        "zh" to listOf("前方有闖紅燈照相", "闖紅燈照相"),
        "zhhk" to listOf("前方有闖紅燈攝影機", "闖紅燈攝影機"),
        "zhs" to listOf("前方有闯红灯摄像头", "闯红灯摄像头"),
        "el" to listOf("Κάμερα κόκκινου φαναριού μπροστά", "Κάμερα κόκκινου φαναριού"),
        "cs" to listOf("Před vámi je kamera na červenou", "Kamera na červenou"),
        "fi" to listOf("Puna-valokamera edessä", "Puna-valokamera"),
        "sk" to listOf("Pred vami je kamera na červenú", "Kamera na červenú"),
        "da" to listOf("Rødlyskamera forude", "Rødlyskamera"),
        "hr" to listOf("Kamera za crveno svjetlo ispred", "Kamera za crveno svjetlo"),
        "bs" to listOf("Kamera za crveno svjetlo ispred", "Kamera za crveno svjetlo"),
        "sr" to listOf("Kamera za crveno svetlo ispred", "Kamera za crveno svetlo"),
        "ms" to listOf("Kamera lampu merah di hadapan", "Kamera lampu merah"),
        "hu" to listOf("Piros lámpás kamera előttünk", "Piros lámpás kamera"),
        "tr" to listOf("İleride kırmızı ışık kamerası var", "Kırmızı ışık kamerası"),
        "ar" to listOf("كاميرا إشارة حمراء أمامك", "كاميرا إشارة حمراء"),
        "he" to listOf("מצלמת רמזור אדום לפניך", "מצלמת רמזור אדום"),
        "ur" to listOf("آگے ریڈ لائٹ کیمرہ ہے", "ریڈ لائٹ کیمرہ"),
        "sv" to listOf("Rödljuskamera framför", "Rödljuskamera"),
        "kn" to listOf("ಮುಂದೆ ಕೆಂಪು ಸಿಗ್ನಲ್ ಕ್ಯಾಮೆರಾ ಇದೆ", "ಕೆಂಪು ಸಿಗ್ನಲ್ ಕ್ಯಾಮೆರಾ"),
        "mr" to listOf("पुढे लाल सिग्नल कॅमेरा आहे", "लाल सिग्नल कॅमेरा"),
        "nb" to listOf("Rødlyskamera foran", "Rødlyskamera"),
        "ru" to listOf("Впереди камера контроля красного света", "Камера красного света"),
        "uk" to listOf("Попереду камера червоного світла", "Камера червоного світла"),
        "vi" to listOf("Phía trước có camera đèn đỏ", "Camera đèn đỏ"),
        "ml" to listOf("മുന്നിൽ റെഡ് ലൈറ്റ് ക്യാമറ", "റെഡ് ലൈറ്റ് ക്യാമറ"),
        "ta" to listOf("முன்னால் சிவப்பு விளக்கு கண்காணிப்பு கேமரா உள்ளது", "சிவப்பு விளக்கு கண்காணிப்பு கேமரா"),
        "te" to listOf("ముందు రెడ్ లైట్ కెమెరా ఉంది", "రెడ్ లైట్ కెమెరా"),
        "ko" to listOf("전방에 신호위반 단속 카메라가 있습니다", "신호위반 단속 카메라"),
        "ca" to listOf("Càmera de semàfor més endavant", "Càmera de semàfor"),
        "mk" to listOf("Камера за црвено светло напред", "Камера за црвено светло"),
    )

    fun rows(code: String): List<Pair<String, String>> {
        val x = t[code] ?: return emptyList()
        return en.zip(x)
    }
}
