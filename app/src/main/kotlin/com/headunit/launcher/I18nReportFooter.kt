package com.headunit.launcher

/** Hand-written: the reports footer in Settings, now pointing at the orange Report button on the map (it used to say map options). */
internal object I18nReportFooter {
    private const val A = "Make a report with the orange Report button on the map. Reports fade after a few hours."
    private const val B = "Make a report with the orange Report button on the map. Reports stay on this unit and fade after a few hours."

    private val t: Map<String, Pair<String, String>> get() = mapOf(
        "nl" to ("Meld iets met de oranje meldknop op de kaart. Meldingen verdwijnen na een paar uur." to "Meld iets met de oranje meldknop op de kaart. Meldingen blijven op dit apparaat en verdwijnen na een paar uur."),
        "de" to ("Melde etwas mit der orangefarbenen Melden-Taste auf der Karte. Meldungen verschwinden nach ein paar Stunden." to "Melde etwas mit der orangefarbenen Melden-Taste auf der Karte. Meldungen bleiben auf diesem Gerät und verschwinden nach ein paar Stunden."),
        "fr" to ("Signalez avec le bouton orange Signaler sur la carte. Les signalements disparaissent après quelques heures." to "Signalez avec le bouton orange Signaler sur la carte. Les signalements restent sur cet appareil et disparaissent après quelques heures."),
        "es" to ("Avisa con el botón naranja de avisar en el mapa. Los avisos desaparecen tras unas horas." to "Avisa con el botón naranja de avisar en el mapa. Los avisos se quedan en este dispositivo y desaparecen tras unas horas."),
        "esar" to ("Avisá con el botón naranja de avisar en el mapa. Los avisos desaparecen tras unas horas." to "Avisá con el botón naranja de avisar en el mapa. Los avisos se quedan en este dispositivo y desaparecen tras unas horas."),
        "esmx" to ("Reporta con el botón naranja de reportar en el mapa. Los reportes desaparecen después de unas horas." to "Reporta con el botón naranja de reportar en el mapa. Los reportes se quedan en este dispositivo y desaparecen después de unas horas."),
        "it" to ("Segnala con il pulsante arancione Segnala sulla mappa. Le segnalazioni scompaiono dopo qualche ora." to "Segnala con il pulsante arancione Segnala sulla mappa. Le segnalazioni restano su questo dispositivo e scompaiono dopo qualche ora."),
        "pt" to ("Reporte com o botão laranja de reportar no mapa. Os reportes desaparecem após algumas horas." to "Reporte com o botão laranja de reportar no mapa. Os reportes ficam neste aparelho e desaparecem após algumas horas."),
        "ptbr" to ("Faça um alerta com o botão laranja de alertar no mapa. Os alertas somem depois de algumas horas." to "Faça um alerta com o botão laranja de alertar no mapa. Os alertas ficam neste aparelho e somem depois de algumas horas."),
        "pl" to ("Zgłoś coś pomarańczowym przyciskiem zgłoszeń na mapie. Zgłoszenia znikają po kilku godzinach." to "Zgłoś coś pomarańczowym przyciskiem zgłoszeń na mapie. Zgłoszenia zostają na tym urządzeniu i znikają po kilku godzinach."),
        "th" to ("แจ้งเหตุด้วยปุ่มแจ้งเหตุสีส้มบนแผนที่ รายงานจะหายไปหลังจากไม่กี่ชั่วโมง" to "แจ้งเหตุด้วยปุ่มแจ้งเหตุสีส้มบนแผนที่ รายงานจะอยู่ในเครื่องนี้และหายไปหลังจากไม่กี่ชั่วโมง"),
        "ja" to ("地図上のオレンジ色の報告ボタンで報告できます。報告は数時間後に消えます。" to "地図上のオレンジ色の報告ボタンで報告できます。報告はこの端末に保存され、数時間後に消えます。"),
        "id" to ("Buat laporan dengan tombol Lapor oranye di peta. Laporan hilang setelah beberapa jam." to "Buat laporan dengan tombol Lapor oranye di peta. Laporan tetap di perangkat ini dan hilang setelah beberapa jam."),
        "bg" to ("Подайте сигнал с оранжевия бутон за сигнал на картата. Сигналите изчезват след няколко часа." to "Подайте сигнал с оранжевия бутон за сигнал на картата. Сигналите остават на това устройство и изчезват след няколко часа."),
        "sl" to ("Prijavo oddate z oranžnim gumbom za prijavo na zemljevidu. Prijave izginejo po nekaj urah." to "Prijavo oddate z oranžnim gumbom za prijavo na zemljevidu. Prijave ostanejo v tej napravi in izginejo po nekaj urah."),
        "ro" to ("Faceți un raport cu butonul portocaliu de raportare de pe hartă. Rapoartele dispar după câteva ore." to "Faceți un raport cu butonul portocaliu de raportare de pe hartă. Rapoartele rămân pe această unitate și dispar după câteva ore."),
        "eu" to ("Egin jakinarazpena mapako jakinarazteko botoi laranjarekin. Jakinarazpenak ordu batzuen buruan desagertzen dira." to "Egin jakinarazpena mapako jakinarazteko botoi laranjarekin. Jakinarazpenak gailu honetan geratzen dira eta ordu batzuen buruan desagertzen dira."),
        "zh" to ("用地圖上的橘色回報按鈕回報。回報會在幾小時後消失。" to "用地圖上的橘色回報按鈕回報。回報只存在這台裝置上，幾小時後消失。"),
        "zhhk" to ("用地圖上嘅橙色報告掣報告。報告會喺幾個鐘後消失。" to "用地圖上嘅橙色報告掣報告。報告只會留喺呢部機，幾個鐘後消失。"),
        "zhs" to ("用地图上的橙色报告按钮报告。报告会在几小时后消失。" to "用地图上的橙色报告按钮报告。报告只保存在这台设备上，几小时后消失。"),
        "el" to ("Κάντε αναφορά με το πορτοκαλί κουμπί αναφοράς στον χάρτη. Οι αναφορές σβήνουν μετά από λίγες ώρες." to "Κάντε αναφορά με το πορτοκαλί κουμπί αναφοράς στον χάρτη. Οι αναφορές μένουν σε αυτή τη συσκευή και σβήνουν μετά από λίγες ώρες."),
        "cs" to ("Hlášení vytvoříte oranžovým tlačítkem hlášení na mapě. Hlášení po několika hodinách zmizí." to "Hlášení vytvoříte oranžovým tlačítkem hlášení na mapě. Hlášení zůstávají v této jednotce a po několika hodinách zmizí."),
        "fi" to ("Tee ilmoitus kartan oranssilla ilmoituspainikkeella. Ilmoitukset häviävät muutaman tunnin kuluttua." to "Tee ilmoitus kartan oranssilla ilmoituspainikkeella. Ilmoitukset pysyvät tässä laitteessa ja häviävät muutaman tunnin kuluttua."),
        "sk" to ("Hlásenie vytvoríte oranžovým tlačidlom hlásenia na mape. Hlásenia po niekoľkých hodinách zmiznú." to "Hlásenie vytvoríte oranžovým tlačidlom hlásenia na mape. Hlásenia zostávajú v tomto zariadení a po niekoľkých hodinách zmiznú."),
        "da" to ("Lav en rapport med den orange rapportknap på kortet. Rapporter forsvinder efter et par timer." to "Lav en rapport med den orange rapportknap på kortet. Rapporter bliver på denne enhed og forsvinder efter et par timer."),
        "hr" to ("Prijavu napravite narančastim gumbom za prijavu na karti. Prijave nestaju nakon nekoliko sati." to "Prijavu napravite narančastim gumbom za prijavu na karti. Prijave ostaju na ovom uređaju i nestaju nakon nekoliko sati."),
        "bs" to ("Prijavu napravite narandžastim dugmetom za prijavu na mapi. Prijave nestaju nakon nekoliko sati." to "Prijavu napravite narandžastim dugmetom za prijavu na mapi. Prijave ostaju na ovom uređaju i nestaju nakon nekoliko sati."),
        "sr" to ("Prijavu napravite narandžastim dugmetom za prijavu na mapi. Prijave nestaju posle nekoliko sati." to "Prijavu napravite narandžastim dugmetom za prijavu na mapi. Prijave ostaju na ovom uređaju i nestaju posle nekoliko sati."),
        "ms" to ("Buat laporan dengan butang Lapor oren pada peta. Laporan hilang selepas beberapa jam." to "Buat laporan dengan butang Lapor oren pada peta. Laporan kekal pada peranti ini dan hilang selepas beberapa jam."),
        "hu" to ("Bejelentést a térkép narancssárga bejelentés gombjával tehet. A bejelentések néhány óra után eltűnnek." to "Bejelentést a térkép narancssárga bejelentés gombjával tehet. A bejelentések ezen az egységen maradnak, és néhány óra után eltűnnek."),
        "tr" to ("Haritadaki turuncu Bildir düğmesiyle bildirimde bulunun. Bildirimler birkaç saat sonra kaybolur." to "Haritadaki turuncu Bildir düğmesiyle bildirimde bulunun. Bildirimler bu cihazda kalır ve birkaç saat sonra kaybolur."),
        "ar" to ("أبلغ باستخدام زر الإبلاغ البرتقالي على الخريطة. تختفي البلاغات بعد بضع ساعات." to "أبلغ باستخدام زر الإبلاغ البرتقالي على الخريطة. تبقى البلاغات على هذا الجهاز وتختفي بعد بضع ساعات."),
        "he" to ("דווחו בעזרת כפתור הדיווח הכתום במפה. הדיווחים נעלמים אחרי כמה שעות." to "דווחו בעזרת כפתור הדיווח הכתום במפה. הדיווחים נשארים במכשיר הזה ונעלמים אחרי כמה שעות."),
        "ur" to ("نقشے پر نارنجی رپورٹ بٹن سے رپورٹ کریں۔ رپورٹیں چند گھنٹوں بعد ختم ہو جاتی ہیں۔" to "نقشے پر نارنجی رپورٹ بٹن سے رپورٹ کریں۔ رپورٹیں اسی آلے پر رہتی ہیں اور چند گھنٹوں بعد ختم ہو جاتی ہیں۔"),
        "sv" to ("Rapportera med den orange rapportknappen på kartan. Rapporter försvinner efter några timmar." to "Rapportera med den orange rapportknappen på kartan. Rapporter stannar på den här enheten och försvinner efter några timmar."),
        "kn" to ("ನಕ್ಷೆಯಲ್ಲಿನ ಕಿತ್ತಳೆ ವರದಿ ಬಟನ್‌ನಿಂದ ವರದಿ ಮಾಡಿ. ವರದಿಗಳು ಕೆಲವು ಗಂಟೆಗಳ ನಂತರ ಮಾಯವಾಗುತ್ತವೆ." to "ನಕ್ಷೆಯಲ್ಲಿನ ಕಿತ್ತಳೆ ವರದಿ ಬಟನ್‌ನಿಂದ ವರದಿ ಮಾಡಿ. ವರದಿಗಳು ಈ ಯೂನಿಟ್‌ನಲ್ಲೇ ಇರುತ್ತವೆ ಮತ್ತು ಕೆಲವು ಗಂಟೆಗಳ ನಂತರ ಮಾಯವಾಗುತ್ತವೆ."),
        "mr" to ("नकाशावरील नारिंगी रिपोर्ट बटणाने रिपोर्ट करा. रिपोर्ट काही तासांनंतर नाहीसे होतात." to "नकाशावरील नारिंगी रिपोर्ट बटणाने रिपोर्ट करा. रिपोर्ट याच उपकरणावर राहतात आणि काही तासांनंतर नाहीसे होतात."),
        "nb" to ("Meld fra med den oransje meldeknappen på kartet. Meldinger forsvinner etter noen timer." to "Meld fra med den oransje meldeknappen på kartet. Meldinger blir på denne enheten og forsvinner etter noen timer."),
        "ru" to ("Сообщить можно оранжевой кнопкой сообщений на карте. Сообщения исчезают через несколько часов." to "Сообщить можно оранжевой кнопкой сообщений на карте. Сообщения хранятся на этом устройстве и исчезают через несколько часов."),
        "uk" to ("Повідомити можна помаранчевою кнопкою повідомлень на мапі. Повідомлення зникають за кілька годин." to "Повідомити можна помаранчевою кнопкою повідомлень на мапі. Повідомлення зберігаються на цьому пристрої та зникають за кілька годин."),
        "vi" to ("Báo cáo bằng nút Báo cáo màu cam trên bản đồ. Báo cáo sẽ biến mất sau vài giờ." to "Báo cáo bằng nút Báo cáo màu cam trên bản đồ. Báo cáo chỉ lưu trên thiết bị này và biến mất sau vài giờ."),
        "ml" to ("മാപ്പിലെ ഓറഞ്ച് റിപ്പോർട്ട് ബട്ടൺ ഉപയോഗിച്ച് റിപ്പോർട്ട് ചെയ്യുക. റിപ്പോർട്ടുകൾ കുറച്ച് മണിക്കൂറുകൾക്ക് ശേഷം മായും." to "മാപ്പിലെ ഓറഞ്ച് റിപ്പോർട്ട് ബട്ടൺ ഉപയോഗിച്ച് റിപ്പോർട്ട് ചെയ്യുക. റിപ്പോർട്ടുകൾ ഈ ഉപകരണത്തിൽ തന്നെ നിൽക്കും, കുറച്ച് മണിക്കൂറുകൾക്ക് ശേഷം മായും."),
        "ta" to ("வரைபடத்தில் உள்ள ஆரஞ்சு புகார் பொத்தானால் புகாரளிக்கவும். புகார்கள் சில மணி நேரத்தில் மறையும்." to "வரைபடத்தில் உள்ள ஆரஞ்சு புகார் பொத்தானால் புகாரளிக்கவும். புகார்கள் இந்தச் சாதனத்திலேயே இருக்கும், சில மணி நேரத்தில் மறையும்."),
        "te" to ("మ్యాప్‌లోని నారింజ రిపోర్ట్ బటన్‌తో రిపోర్ట్ చేయండి. రిపోర్ట్‌లు కొన్ని గంటల తర్వాత మాయమవుతాయి." to "మ్యాప్‌లోని నారింజ రిపోర్ట్ బటన్‌తో రిపోర్ట్ చేయండి. రిపోర్ట్‌లు ఈ పరికరంలోనే ఉంటాయి, కొన్ని గంటల తర్వాత మాయమవుతాయి."),
        "ko" to ("지도의 주황색 제보 버튼으로 제보하세요. 제보는 몇 시간 후 사라집니다." to "지도의 주황색 제보 버튼으로 제보하세요. 제보는 이 기기에만 저장되며 몇 시간 후 사라집니다."),
        "ca" to ("Avisa amb el botó taronja d'avisar del mapa. Els avisos desapareixen al cap d'unes hores." to "Avisa amb el botó taronja d'avisar del mapa. Els avisos es queden en aquest dispositiu i desapareixen al cap d'unes hores."),
    )

    fun rows(code: String): List<Pair<String, String>> = t[code]?.let { listOf(A to it.first, B to it.second) } ?: emptyList()
}
