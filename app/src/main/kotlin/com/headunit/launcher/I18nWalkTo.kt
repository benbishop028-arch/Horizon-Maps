package com.headunit.launcher

/**
 * Hand-written (not made by tr/genlang.py, so a regenerate won't lose them): the walk mode (on foot from a car park to where you were
 * going, and back to your car). Order: Walk to {0}, Walking to {0}, You've reached {0}, You've reached your car.
 */
internal object I18nWalkTo {
    private val keys = listOf("Walk to {0}", "Walking to {0}", "You've reached {0}", "You've reached your car")

    private val t: Map<String, List<String>> get() = mapOf(
        "nl" to listOf("Loop naar {0}", "Lopen naar {0}", "Je bent bij {0}", "Je bent bij je auto"),
        "de" to listOf("Zu Fuß zu {0}", "Zu Fuß zu {0}", "Du bist bei {0}", "Du bist bei deinem Auto"),
        "fr" to listOf("À pied vers {0}", "À pied vers {0}", "Vous êtes arrivé à {0}", "Vous êtes à votre voiture"),
        "es" to listOf("Ir a pie a {0}", "Caminando a {0}", "Has llegado a {0}", "Has llegado a tu coche"),
        "esar" to listOf("Ir a pie a {0}", "Caminando a {0}", "Llegaste a {0}", "Llegaste a tu auto"),
        "esmx" to listOf("Ir a pie a {0}", "Caminando a {0}", "Llegaste a {0}", "Llegaste a tu auto"),
        "it" to listOf("A piedi a {0}", "A piedi verso {0}", "Sei arrivato a {0}", "Sei alla tua auto"),
        "pt" to listOf("A pé até {0}", "A pé até {0}", "Chegou a {0}", "Chegou ao seu carro"),
        "ptbr" to listOf("A pé até {0}", "Caminhando até {0}", "Você chegou a {0}", "Você chegou ao seu carro"),
        "pl" to listOf("Idź pieszo do {0}", "Pieszo do {0}", "Jesteś na miejscu: {0}", "Jesteś przy samochodzie"),
        "th" to listOf("เดินไป {0}", "กำลังเดินไป {0}", "ถึง {0} แล้ว", "ถึงรถของคุณแล้ว"),
        "ja" to listOf("{0}まで徒歩", "{0}まで徒歩で移動中", "{0}に到着しました", "車に到着しました"),
        "id" to listOf("Jalan kaki ke {0}", "Berjalan ke {0}", "Anda sudah sampai di {0}", "Anda sudah sampai di mobil"),
        "bg" to listOf("Пеша до {0}", "Пеша към {0}", "Стигнахте до {0}", "Стигнахте до колата си"),
        "sl" to listOf("Peš do {0}", "Peš do {0}", "Prispeli ste do {0}", "Prispeli ste do avtomobila"),
        "ro" to listOf("Mergi pe jos la {0}", "Pe jos spre {0}", "Ai ajuns la {0}", "Ai ajuns la mașină"),
        "eu" to listOf("Oinez {0}ra", "Oinez {0}ra", "{0}ra iritsi zara", "Autora iritsi zara"),
        "zh" to listOf("步行前往 {0}", "正在步行前往 {0}", "已到達 {0}", "已回到你的車"),
        "zhhk" to listOf("步行前往 {0}", "正在步行前往 {0}", "已到達 {0}", "已回到你的車"),
        "zhs" to listOf("步行前往 {0}", "正在步行前往 {0}", "已到达 {0}", "已回到你的车"),
        "el" to listOf("Περπάτημα προς {0}", "Περπατάτε προς {0}", "Φτάσατε: {0}", "Φτάσατε στο αυτοκίνητό σας"),
        "cs" to listOf("Pěšky k {0}", "Pěšky k {0}", "Jste u cíle: {0}", "Jste u svého auta"),
        "fi" to listOf("Kävele kohteeseen {0}", "Kävellen kohteeseen {0}", "Olet perillä: {0}", "Olet autollasi"),
        "sk" to listOf("Pešo k {0}", "Pešo k {0}", "Ste na mieste: {0}", "Ste pri svojom aute"),
        "da" to listOf("Gå til {0}", "Går til {0}", "Du er ved {0}", "Du er ved din bil"),
        "hr" to listOf("Pješice do {0}", "Pješice do {0}", "Stigli ste: {0}", "Stigli ste do automobila"),
        "bs" to listOf("Pješice do {0}", "Pješice do {0}", "Stigli ste: {0}", "Stigli ste do automobila"),
        "sr" to listOf("Pješke do {0}", "Pješke do {0}", "Stigli ste: {0}", "Stigli ste do automobila"),
        "ms" to listOf("Berjalan ke {0}", "Berjalan ke {0}", "Anda telah sampai di {0}", "Anda telah sampai di kereta anda"),
        "hu" to listOf("Séta ide: {0}", "Gyalog ide: {0}", "Megérkeztél: {0}", "Az autódnál vagy"),
        "tr" to listOf("{0} konumuna yürü", "{0} konumuna yürünüyor", "{0} konumuna vardınız", "Aracınıza vardınız"),
        "ar" to listOf("المشي إلى {0}", "تمشي إلى {0}", "وصلت إلى {0}", "وصلت إلى سيارتك"),
        "he" to listOf("ללכת ברגל אל {0}", "הולכים ברגל אל {0}", "הגעת אל {0}", "הגעת לרכב שלך"),
        "ur" to listOf("{0} تک پیدل چلیں", "{0} کی طرف پیدل", "آپ {0} پہنچ گئے", "آپ اپنی گاڑی تک پہنچ گئے"),
        "sv" to listOf("Gå till {0}", "Går till {0}", "Du är framme vid {0}", "Du är vid din bil"),
        "kn" to listOf("{0} ಗೆ ನಡೆದು ಹೋಗಿ", "{0} ಗೆ ನಡೆಯುತ್ತಿದ್ದೀರಿ", "{0} ತಲುಪಿದ್ದೀರಿ", "ನಿಮ್ಮ ಕಾರನ್ನು ತಲುಪಿದ್ದೀರಿ"),
        "mr" to listOf("{0} पर्यंत चालत जा", "{0} कडे चालत", "तुम्ही {0} येथे पोहोचलात", "तुम्ही तुमच्या गाडीजवळ पोहोचलात"),
        "nb" to listOf("Gå til {0}", "Går til {0}", "Du er fremme ved {0}", "Du er ved bilen din"),
        "ru" to listOf("Пешком до {0}", "Пешком до {0}", "Вы на месте: {0}", "Вы у своей машины"),
        "uk" to listOf("Пішки до {0}", "Пішки до {0}", "Ви на місці: {0}", "Ви біля свого авто"),
        "vi" to listOf("Đi bộ đến {0}", "Đang đi bộ đến {0}", "Bạn đã đến {0}", "Bạn đã đến xe của mình"),
        "ml" to listOf("{0} ലേക്ക് നടക്കുക", "{0} ലേക്ക് നടക്കുന്നു", "{0} എത്തി", "നിങ്ങളുടെ കാറിനടുത്ത് എത്തി"),
        "ta" to listOf("{0} க்கு நடந்து செல்லவும்", "{0} க்கு நடக்கிறீர்கள்", "{0} அடைந்துவிட்டீர்கள்", "உங்கள் காரை அடைந்துவிட்டீர்கள்"),
        "te" to listOf("{0} కి నడవండి", "{0} కి నడుస్తున్నారు", "{0} చేరుకున్నారు", "మీ కారు వద్దకు చేరుకున్నారు"),
        "ko" to listOf("{0}까지 도보", "{0}까지 걷는 중", "{0}에 도착했습니다", "차에 도착했습니다"),
        "ca" to listOf("A peu fins a {0}", "A peu cap a {0}", "Has arribat a {0}", "Has arribat al cotxe"),
        "mk" to listOf("Пешки до {0}", "Пешки кон {0}", "Стигнавте до {0}", "Стигнавте до вашиот автомобил"),
    )

    fun rows(code: String): List<Pair<String, String>> {
        val v = t[code] ?: return emptyList()
        return keys.zip(v)
    }
}
