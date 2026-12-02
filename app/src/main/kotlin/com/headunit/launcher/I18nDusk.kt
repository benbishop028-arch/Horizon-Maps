package com.headunit.launcher

/** The Dusk choice for day and night (GitHub #559). Each language: the 3 strings in the order of [en]. */
internal object I18nDusk {
    private val en: List<String> = listOf(
        "Dusk",
        "Always dusk",
        "Dusk keeps the map in the evening light all the time.",
    )

    private val t: Map<String, List<String>> = mapOf(
        "nl" to listOf("Schemer", "Altijd schemer", "Schemer houdt de kaart altijd in het avondlicht."),
        "de" to listOf("Dämmerung", "Immer Dämmerung", "Dämmerung zeigt die Karte immer im Abendlicht."),
        "fr" to listOf("Crépuscule", "Toujours crépuscule", "Crépuscule garde la carte dans la lumière du soir en permanence."),
        "es" to listOf("Atardecer", "Siempre atardecer", "Atardecer mantiene el mapa con la luz de la tarde todo el tiempo."),
        "esar" to listOf("Atardecer", "Siempre atardecer", "Atardecer mantiene el mapa con la luz de la tarde todo el tiempo."),
        "esmx" to listOf("Atardecer", "Siempre atardecer", "Atardecer mantiene el mapa con la luz de la tarde todo el tiempo."),
        "it" to listOf("Crepuscolo", "Sempre crepuscolo", "Crepuscolo mantiene la mappa sempre nella luce della sera."),
        "pt" to listOf("Crepúsculo", "Sempre crepúsculo", "Crepúsculo mantém o mapa sempre com a luz do fim da tarde."),
        "ptbr" to listOf("Crepúsculo", "Sempre crepúsculo", "Crepúsculo mantém o mapa sempre com a luz do fim da tarde."),
        "pl" to listOf("Zmierzch", "Zawsze zmierzch", "Zmierzch utrzymuje mapę cały czas w wieczornym świetle."),
        "th" to listOf("พลบค่ำ", "พลบค่ำตลอด", "พลบค่ำจะแสดงแผนที่ด้วยแสงยามเย็นตลอดเวลา"),
        "ja" to listOf("夕暮れ", "常に夕暮れ", "夕暮れは地図を常に夕方の光で表示します。"),
        "id" to listOf("Senja", "Selalu senja", "Senja membuat peta selalu dalam cahaya sore."),
        "bg" to listOf("Здрач", "Винаги здрач", "Здрач държи картата винаги във вечерна светлина."),
        "sl" to listOf("Mrak", "Vedno mrak", "Mrak ves čas prikazuje zemljevid v večerni svetlobi."),
        "ro" to listOf("Amurg", "Mereu amurg", "Amurg păstrează harta tot timpul în lumina de seară."),
        "eu" to listOf("Ilunabarra", "Beti ilunabarra", "Ilunabarrak mapa arratsaldeko argitan erakusten du beti."),
        "zh" to listOf("黃昏", "永遠黃昏", "黃昏會讓地圖一直保持傍晚的光線。"),
        "zhhk" to listOf("黃昏", "永遠黃昏", "黃昏會令地圖一直保持傍晚嘅光線。"),
        "zhs" to listOf("黄昏", "始终黄昏", "黄昏会让地图一直保持傍晚的光线。"),
        "el" to listOf("Σούρουπο", "Πάντα σούρουπο", "Το Σούρουπο κρατά τον χάρτη πάντα στο βραδινό φως."),
        "cs" to listOf("Soumrak", "Vždy soumrak", "Soumrak zobrazuje mapu stále ve večerním světle."),
        "fi" to listOf("Hämärä", "Aina hämärä", "Hämärä pitää kartan koko ajan iltavalossa."),
        "sk" to listOf("Súmrak", "Vždy súmrak", "Súmrak zobrazuje mapu stále vo večernom svetle."),
        "da" to listOf("Skumring", "Altid skumring", "Skumring holder kortet i aftenlys hele tiden."),
        "hr" to listOf("Sumrak", "Uvijek sumrak", "Sumrak cijelo vrijeme prikazuje kartu u večernjem svjetlu."),
        "bs" to listOf("Sumrak", "Uvijek sumrak", "Sumrak cijelo vrijeme prikazuje mapu u večernjem svjetlu."),
        "sr" to listOf("Сумрак", "Увек сумрак", "Сумрак све време приказује мапу у вечерњем светлу."),
        "ms" to listOf("Senja", "Sentiasa senja", "Senja mengekalkan peta dalam cahaya petang sepanjang masa."),
        "hu" to listOf("Szürkület", "Mindig szürkület", "A Szürkület mindig esti fényben mutatja a térképet."),
        "tr" to listOf("Alacakaranlık", "Hep alacakaranlık", "Alacakaranlık, haritayı her zaman akşam ışığında gösterir."),
        "ar" to listOf("الغسق", "الغسق دائمًا", "الغسق يُبقي الخريطة بضوء المساء طوال الوقت."),
        "he" to listOf("דמדומים", "תמיד דמדומים", "דמדומים משאיר את המפה באור ערב כל הזמן."),
        "ur" to listOf("شام", "ہمیشہ شام", "شام نقشے کو ہر وقت شام کی روشنی میں رکھتی ہے۔"),
        "sv" to listOf("Skymning", "Alltid skymning", "Skymning håller kartan i kvällsljus hela tiden."),
        "kn" to listOf("ಮುಸ್ಸಂಜೆ", "ಯಾವಾಗಲೂ ಮುಸ್ಸಂಜೆ", "ಮುಸ್ಸಂಜೆ ನಕ್ಷೆಯನ್ನು ಸದಾ ಸಂಜೆಯ ಬೆಳಕಿನಲ್ಲಿ ಇಡುತ್ತದೆ."),
        "mr" to listOf("संध्याकाळ", "नेहमी संध्याकाळ", "संध्याकाळ नकाशा नेहमी संध्याकाळच्या प्रकाशात ठेवते."),
        "nb" to listOf("Skumring", "Alltid skumring", "Skumring holder kartet i kveldslys hele tiden."),
        "ru" to listOf("Сумерки", "Всегда сумерки", "Сумерки всегда показывают карту в вечернем свете."),
        "uk" to listOf("Сутінки", "Завжди сутінки", "Сутінки завжди показують мапу у вечірньому світлі."),
        "vi" to listOf("Hoàng hôn", "Luôn hoàng hôn", "Hoàng hôn giữ bản đồ trong ánh chiều tà mọi lúc."),
        "ml" to listOf("സന്ധ്യ", "എപ്പോഴും സന്ധ്യ", "സന്ധ്യ മാപ്പിനെ എപ്പോഴും സായാഹ്ന വെളിച്ചത്തിൽ നിലനിർത്തുന്നു."),
        "ta" to listOf("அந்தி", "எப்போதும் அந்தி", "அந்தி வரைபடத்தை எப்போதும் மாலை ஒளியில் வைத்திருக்கும்."),
        "te" to listOf("సంధ్య", "ఎల్లప్పుడూ సంధ్య", "సంధ్య మ్యాప్‌ను ఎల్లప్పుడూ సాయంత్రం వెలుగులో ఉంచుతుంది."),
        "ko" to listOf("황혼", "항상 황혼", "황혼은 지도를 항상 저녁 빛으로 보여 줍니다."),
        "ca" to listOf("Capvespre", "Sempre capvespre", "Capvespre manté el mapa amb la llum del vespre tot el temps."),
        "mk" to listOf("Самрак", "Секогаш самрак", "Самрак ја прикажува картата постојано во вечерна светлина."),
    )

    fun rows(code: String): List<Pair<String, String>> {
        val x = t[code] ?: return emptyList()
        return en.zip(x)
    }
}
