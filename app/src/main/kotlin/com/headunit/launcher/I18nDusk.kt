package com.headunit.launcher

/** The Dusk choice for day and night (GitHub #559). Each language: the 5 strings in the order of [en]. */
internal object I18nDusk {
    private val en: List<String> = listOf(
        "Dusk",
        "Always dusk",
        "Dusk keeps the map in the evening light all the time.",
        "Night looks like dusk",
        "At night the map keeps the softer evening light instead of going fully dark",
    )

    private val t: Map<String, List<String>> get() = mapOf(
        "nl" to listOf("Schemer", "Altijd schemer", "Schemer houdt de kaart altijd in het zachte avondlicht.", "Schemerlicht in de nacht", "'s Nachts houdt de kaart het zachtere avondlicht in plaats van helemaal donker te worden"),
        "de" to listOf("Dämmerung", "Immer Dämmerung", "Dämmerung zeigt die Karte immer im Abendlicht.", "Nacht wie Dämmerung", "Nachts behält die Karte das weichere Abendlicht, statt ganz dunkel zu werden"),
        "fr" to listOf("Crépuscule", "Toujours crépuscule", "Crépuscule garde la carte dans la lumière du soir en permanence.", "Nuit comme le crépuscule", "La nuit, la carte garde la lumière plus douce du soir au lieu de devenir complètement sombre"),
        "es" to listOf("Atardecer", "Siempre atardecer", "Atardecer mantiene el mapa con la luz de la tarde todo el tiempo.", "Noche como atardecer", "De noche el mapa mantiene la luz más suave de la tarde en lugar de oscurecerse del todo"),
        "esar" to listOf("Atardecer", "Siempre atardecer", "Atardecer mantiene el mapa con la luz de la tarde todo el tiempo.", "Noche como atardecer", "De noche el mapa mantiene la luz más suave de la tarde en lugar de oscurecerse del todo"),
        "esmx" to listOf("Atardecer", "Siempre atardecer", "Atardecer mantiene el mapa con la luz de la tarde todo el tiempo.", "Noche como atardecer", "De noche el mapa mantiene la luz más suave de la tarde en lugar de oscurecerse por completo"),
        "it" to listOf("Crepuscolo", "Sempre crepuscolo", "Crepuscolo mantiene la mappa sempre nella luce della sera.", "Notte come il crepuscolo", "Di notte la mappa mantiene la luce più morbida della sera invece di diventare del tutto scura"),
        "pt" to listOf("Crepúsculo", "Sempre crepúsculo", "Crepúsculo mantém o mapa sempre com a luz do fim da tarde.", "Noite como crepúsculo", "À noite o mapa mantém a luz mais suave do fim da tarde em vez de ficar totalmente escuro"),
        "ptbr" to listOf("Crepúsculo", "Sempre crepúsculo", "Crepúsculo mantém o mapa sempre com a luz do fim da tarde.", "Noite como crepúsculo", "À noite o mapa mantém a luz mais suave do fim da tarde em vez de ficar totalmente escuro"),
        "pl" to listOf("Zmierzch", "Zawsze zmierzch", "Zmierzch utrzymuje mapę cały czas w wieczornym świetle.", "Noc jak zmierzch", "W nocy mapa zachowuje łagodniejsze wieczorne światło zamiast robić się całkiem ciemna"),
        "th" to listOf("พลบค่ำ", "พลบค่ำตลอด", "พลบค่ำจะแสดงแผนที่ด้วยแสงยามเย็นตลอดเวลา", "กลางคืนเหมือนพลบค่ำ", "ตอนกลางคืนแผนที่จะใช้แสงยามเย็นที่นุ่มกว่าแทนการมืดสนิท"),
        "ja" to listOf("夕暮れ", "常に夕暮れ", "夕暮れは地図を常に夕方の光で表示します。", "夜も夕暮れの見た目に", "夜は真っ暗にせず、やわらかな夕方の光のまま地図を表示します"),
        "id" to listOf("Senja", "Selalu senja", "Senja membuat peta selalu dalam cahaya sore.", "Malam seperti senja", "Pada malam hari peta tetap memakai cahaya sore yang lebih lembut, bukan gelap sepenuhnya"),
        "bg" to listOf("Здрач", "Винаги здрач", "Здрач държи картата винаги във вечерна светлина.", "Нощта като здрач", "През нощта картата запазва по-меката вечерна светлина, вместо да стане напълно тъмна"),
        "sl" to listOf("Mrak", "Vedno mrak", "Mrak ves čas prikazuje zemljevid v večerni svetlobi.", "Noč kot mrak", "Ponoči zemljevid ohrani mehkejšo večerno svetlobo, namesto da bi povsem potemnel"),
        "ro" to listOf("Amurg", "Mereu amurg", "Amurg păstrează harta tot timpul în lumina de seară.", "Noaptea ca amurgul", "Noaptea harta păstrează lumina mai blândă de seară în loc să se întunece complet"),
        "eu" to listOf("Ilunabarra", "Beti ilunabarra", "Ilunabarrak mapa arratsaldeko argitan erakusten du beti.", "Gaua ilunabarra bezala", "Gauez mapak arratsaldeko argi leunagoa mantentzen du, guztiz ilundu beharrean"),
        "zh" to listOf("黃昏", "永遠黃昏", "黃昏會讓地圖一直保持傍晚的光線。", "夜間如黃昏", "夜間地圖保持較柔和的傍晚光線，而不會完全變暗"),
        "zhhk" to listOf("黃昏", "永遠黃昏", "黃昏會令地圖一直保持傍晚嘅光線。", "夜晚似黃昏", "夜晚地圖保持較柔和嘅傍晚光線，唔會完全變暗"),
        "zhs" to listOf("黄昏", "始终黄昏", "黄昏会让地图一直保持傍晚的光线。", "夜间如黄昏", "夜间地图保持较柔和的傍晚光线，而不会完全变暗"),
        "el" to listOf("Σούρουπο", "Πάντα σούρουπο", "Το Σούρουπο κρατά τον χάρτη πάντα στο βραδινό φως.", "Η νύχτα σαν σούρουπο", "Τη νύχτα ο χάρτης κρατά το πιο απαλό βραδινό φως αντί να σκοτεινιάζει εντελώς"),
        "cs" to listOf("Soumrak", "Vždy soumrak", "Soumrak zobrazuje mapu stále ve večerním světle.", "Noc jako soumrak", "V noci si mapa ponechá jemnější večerní světlo, místo aby úplně ztmavla"),
        "fi" to listOf("Hämärä", "Aina hämärä", "Hämärä pitää kartan koko ajan iltavalossa.", "Yö kuin hämärä", "Yöllä kartta pitää pehmeämmän iltavalon sen sijaan, että muuttuisi täysin tummaksi"),
        "sk" to listOf("Súmrak", "Vždy súmrak", "Súmrak zobrazuje mapu stále vo večernom svetle.", "Noc ako súmrak", "V noci si mapa ponechá jemnejšie večerné svetlo namiesto úplného stmavnutia"),
        "da" to listOf("Skumring", "Altid skumring", "Skumring holder kortet i aftenlys hele tiden.", "Nat som skumring", "Om natten beholder kortet det blødere aftenlys i stedet for at blive helt mørkt"),
        "hr" to listOf("Sumrak", "Uvijek sumrak", "Sumrak cijelo vrijeme prikazuje kartu u večernjem svjetlu.", "Noć kao sumrak", "Noću karta zadržava mekše večernje svjetlo umjesto da potpuno potamni"),
        "bs" to listOf("Sumrak", "Uvijek sumrak", "Sumrak cijelo vrijeme prikazuje mapu u večernjem svjetlu.", "Noć kao sumrak", "Noću mapa zadržava mekše večernje svjetlo umjesto da potpuno potamni"),
        "sr" to listOf("Сумрак", "Увек сумрак", "Сумрак све време приказује мапу у вечерњем светлу.", "Ноћ као сумрак", "Ноћу мапа задржава блаже вечерње светло уместо да потпуно потамни"),
        "ms" to listOf("Senja", "Sentiasa senja", "Senja mengekalkan peta dalam cahaya petang sepanjang masa.", "Malam seperti senja", "Pada waktu malam peta mengekalkan cahaya petang yang lebih lembut dan tidak menjadi gelap sepenuhnya"),
        "hu" to listOf("Szürkület", "Mindig szürkület", "A Szürkület mindig esti fényben mutatja a térképet.", "Éjjel is szürkület", "Éjjel a térkép a lágyabb esti fényben marad, ahelyett hogy teljesen elsötétülne"),
        "tr" to listOf("Alacakaranlık", "Hep alacakaranlık", "Alacakaranlık, haritayı her zaman akşam ışığında gösterir.", "Gece alacakaranlık gibi", "Gece harita tamamen kararmak yerine daha yumuşak akşam ışığını korur"),
        "ar" to listOf("الغسق", "الغسق دائمًا", "الغسق يُبقي الخريطة بضوء المساء طوال الوقت.", "الليل مثل الغسق", "في الليل تحتفظ الخريطة بضوء المساء الألطف بدلًا من أن تصبح مظلمة تمامًا"),
        "he" to listOf("דמדומים", "תמיד דמדומים", "דמדומים משאיר את המפה באור ערב כל הזמן.", "לילה כמו דמדומים", "בלילה המפה שומרת על אור הערב הרך במקום להחשיך לגמרי"),
        "ur" to listOf("شام", "ہمیشہ شام", "شام نقشے کو ہر وقت شام کی روشنی میں رکھتی ہے۔", "رات شام جیسی", "رات کو نقشہ پوری طرح اندھیرا ہونے کے بجائے شام کی نرم روشنی میں رہتا ہے"),
        "sv" to listOf("Skymning", "Alltid skymning", "Skymning håller kartan i kvällsljus hela tiden.", "Natt som skymning", "På natten behåller kartan det mjukare kvällsljuset i stället för att bli helt mörk"),
        "kn" to listOf("ಮುಸ್ಸಂಜೆ", "ಯಾವಾಗಲೂ ಮುಸ್ಸಂಜೆ", "ಮುಸ್ಸಂಜೆ ನಕ್ಷೆಯನ್ನು ಸದಾ ಸಂಜೆಯ ಬೆಳಕಿನಲ್ಲಿ ಇಡುತ್ತದೆ.", "ರಾತ್ರಿ ಮುಸ್ಸಂಜೆಯಂತೆ", "ರಾತ್ರಿಯಲ್ಲಿ ನಕ್ಷೆ ಸಂಪೂರ್ಣ ಕತ್ತಲಾಗುವ ಬದಲು ಮೃದುವಾದ ಸಂಜೆಯ ಬೆಳಕಿನಲ್ಲಿ ಇರುತ್ತದೆ"),
        "mr" to listOf("संध्याकाळ", "नेहमी संध्याकाळ", "संध्याकाळ नकाशा नेहमी संध्याकाळच्या प्रकाशात ठेवते.", "रात्र संध्याकाळसारखी", "रात्री नकाशा पूर्ण अंधारात जाण्याऐवजी संध्याकाळच्या मऊ प्रकाशात राहतो"),
        "nb" to listOf("Skumring", "Alltid skumring", "Skumring holder kartet i kveldslys hele tiden.", "Natt som skumring", "Om natten beholder kartet det mykere kveldslyset i stedet for å bli helt mørkt"),
        "ru" to listOf("Сумерки", "Всегда сумерки", "Сумерки всегда показывают карту в вечернем свете.", "Ночь как сумерки", "Ночью карта сохраняет мягкий вечерний свет вместо того, чтобы стать совсем тёмной"),
        "uk" to listOf("Сутінки", "Завжди сутінки", "Сутінки завжди показують мапу у вечірньому світлі.", "Ніч як сутінки", "Уночі мапа зберігає м'якше вечірнє світло замість того, щоб стати зовсім темною"),
        "vi" to listOf("Hoàng hôn", "Luôn hoàng hôn", "Hoàng hôn giữ bản đồ trong ánh chiều tà mọi lúc.", "Ban đêm như hoàng hôn", "Ban đêm bản đồ giữ ánh chiều dịu hơn thay vì tối hẳn"),
        "ml" to listOf("സന്ധ്യ", "എപ്പോഴും സന്ധ്യ", "സന്ധ്യ മാപ്പിനെ എപ്പോഴും സായാഹ്ന വെളിച്ചത്തിൽ നിലനിർത്തുന്നു.", "രാത്രി സന്ധ്യ പോലെ", "രാത്രിയിൽ മാപ്പ് പൂർണ്ണമായി ഇരുളുന്നതിന് പകരം മൃദുവായ സായാഹ്ന വെളിച്ചത്തിൽ തുടരും"),
        "ta" to listOf("அந்தி", "எப்போதும் அந்தி", "அந்தி வரைபடத்தை எப்போதும் மாலை ஒளியில் வைத்திருக்கும்.", "இரவு அந்தி போல", "இரவில் வரைபடம் முழுமையாக இருளாமல் மென்மையான மாலை ஒளியில் இருக்கும்"),
        "te" to listOf("సంధ్య", "ఎల్లప్పుడూ సంధ్య", "సంధ్య మ్యాప్‌ను ఎల్లప్పుడూ సాయంత్రం వెలుగులో ఉంచుతుంది.", "రాత్రి సంధ్యలా", "రాత్రి మ్యాప్ పూర్తిగా చీకటి కాకుండా మృదువైన సాయంత్రం వెలుగులో ఉంటుంది"),
        "ko" to listOf("황혼", "항상 황혼", "황혼은 지도를 항상 저녁 빛으로 보여 줍니다.", "밤에도 황혼처럼", "밤에는 지도가 완전히 어두워지는 대신 부드러운 저녁 빛을 유지합니다"),
        "ca" to listOf("Capvespre", "Sempre capvespre", "Capvespre manté el mapa amb la llum del vespre tot el temps.", "Nit com el capvespre", "De nit el mapa manté la llum més suau del vespre en lloc de fer-se del tot fosc"),
        "mk" to listOf("Самрак", "Секогаш самрак", "Самрак ја прикажува картата постојано во вечерна светлина.", "Ноќ како самрак", "Ноќе картата ја задржува помеката вечерна светлина наместо целосно да потемни"),
    )

    fun rows(code: String): List<Pair<String, String>> {
        val x = t[code] ?: return emptyList()
        return en.zip(x)
    }
}
