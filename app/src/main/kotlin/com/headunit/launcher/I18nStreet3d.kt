package com.headunit.launcher

/** Settings › 3D street furniture: the traffic lights and cameras switch (the street lamps have their own). */
internal object I18nStreet3d {
    fun rows(code: String): List<Pair<String, String>> {
        val t = when (code) {
            "nl" -> "3D-verkeerslichten en flitsers"
            "de" -> "3D-Ampeln und Blitzer"
            "fr" -> "Feux et radars en 3D"
            "es" -> "Semáforos y radares en 3D"
            "esar" -> "Semáforos y radares en 3D"
            "esmx" -> "Semáforos y radares en 3D"
            "it" -> "Semafori e autovelox 3D"
            "pt" -> "Semáforos e radares 3D"
            "ptbr" -> "Semáforos e radares 3D"
            "pl" -> "Światła i fotoradary 3D"
            "th" -> "สัญญาณไฟและกล้อง 3D"
            "ja" -> "3Dの信号機とカメラ"
            "id" -> "Lampu lalu lintas dan kamera 3D"
            "bg" -> "3D светофари и камери"
            "sl" -> "3D-semaforji in radarji"
            "ro" -> "Semafoare și radare 3D"
            "eu" -> "3D semaforoak eta radarrak"
            "zh" -> "3D紅綠燈與測速照相"
            "zhhk" -> "3D交通燈及攝影機"
            "zhs" -> "3D红绿灯和摄像头"
            "el" -> "Φανάρια και κάμερες 3D"
            "cs" -> "3D semafory a radary"
            "fi" -> "3D-liikennevalot ja kamerat"
            "sk" -> "3D semafory a radary"
            "da" -> "3D-lyskryds og kameraer"
            "hr" -> "3D semafori i radari"
            "bs" -> "3D semafori i radari"
            "sr" -> "3D semafori i radari"
            "ms" -> "Lampu isyarat dan kamera 3D"
            "hu" -> "3D közlekedési lámpák és kamerák"
            "tr" -> "3B trafik ışıkları ve kameralar"
            "ar" -> "إشارات مرور وكاميرات ثلاثية الأبعاد"
            "he" -> "רמזורים ומצלמות בתלת-ממד"
            "ur" -> "3D ٹریفک لائٹس اور کیمرے"
            "sv" -> "Trafikljus och kameror i 3D"
            "kn" -> "3D ಟ್ರಾಫಿಕ್ ಸಿಗ್ನಲ್‌ಗಳು ಮತ್ತು ಕ್ಯಾಮೆರಾಗಳು"
            "mr" -> "3D ट्रॅफिक सिग्नल आणि कॅमेरे"
            "nb" -> "3D-trafikklys og kameraer"
            "ru" -> "3D-светофоры и камеры"
            "uk" -> "3D-світлофори й камери"
            "vi" -> "Đèn giao thông và camera 3D"
            "ml" -> "3D ട്രാഫിക് ലൈറ്റുകളും ക്യാമറകളും"
            "ta" -> "3D போக்குவரத்து விளக்குகள் மற்றும் கேமராக்கள்"
            "te" -> "3D ట్రాఫిక్ లైట్లు మరియు కెమెరాలు"
            "ko" -> "3D 신호등과 카메라"
            "ca" -> "Semàfors i radars en 3D"
            "mk" -> "3D семафори и камери"
            else -> return emptyList()
        }
        return listOf("3D traffic lights and cameras" to t)
    }
}
