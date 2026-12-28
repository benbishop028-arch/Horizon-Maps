package com.headunit.launcher

/** The words for Settings › Android Auto › "Keep the Report button showing" (#768). */
internal object I18nReportKeep {
    private val KEYS = listOf("Keep the Report button showing", "On Android Auto, Report stays up when the other buttons fade. Needs a recent version of Android Auto")

    fun rows(code: String): List<Pair<String, String>> = WORDS[code]?.let { KEYS.zip(it) }.orEmpty()

    private val WORDS = mapOf(
        "nl" to listOf("Meldknop in beeld houden", "Op Android Auto blijft Melden zichtbaar als de andere knoppen verdwijnen. Vereist een recente versie van Android Auto"),
        "de" to listOf("Melden-Taste sichtbar lassen", "Bei Android Auto bleibt Melden sichtbar, wenn die anderen Tasten ausgeblendet werden. Erfordert eine aktuelle Version von Android Auto"),
        "fr" to listOf("Garder le bouton Signaler affiché", "Sur Android Auto, Signaler reste affiché quand les autres boutons disparaissent. Nécessite une version récente d'Android Auto"),
        "es" to listOf("Mantener visible el botón Avisar", "En Android Auto, Avisar se queda en pantalla cuando los demás botones se ocultan. Requiere una versión reciente de Android Auto"),
        "esar" to listOf("Mantener visible el botón Avisar", "En Android Auto, Avisar queda en pantalla cuando los demás botones se ocultan. Requiere una versión reciente de Android Auto"),
        "esmx" to listOf("Mantener visible el botón Avisar", "En Android Auto, Avisar se queda en pantalla cuando los demás botones se ocultan. Requiere una versión reciente de Android Auto"),
        "it" to listOf("Tieni visibile il pulsante Segnala", "Su Android Auto, Segnala resta visibile quando gli altri pulsanti scompaiono. Richiede una versione recente di Android Auto"),
        "pt" to listOf("Manter o botão Reportar visível", "No Android Auto, Reportar fica no ecrã quando os outros botões desaparecem. Requer uma versão recente do Android Auto"),
        "ptbr" to listOf("Manter o botão Reportar visível", "No Android Auto, Reportar continua na tela quando os outros botões somem. Requer uma versão recente do Android Auto"),
        "pl" to listOf("Zostaw przycisk zgłaszania na ekranie", "W Android Auto przycisk zgłaszania zostaje, gdy inne przyciski znikają. Wymaga nowszej wersji Android Auto"),
        "th" to listOf("แสดงปุ่มแจ้งค้างไว้", "บน Android Auto ปุ่มแจ้งจะยังแสดงอยู่เมื่อปุ่มอื่นจางหายไป ต้องใช้ Android Auto เวอร์ชันใหม่"),
        "ja" to listOf("報告ボタンを表示したままにする", "Android Auto で他のボタンが消えても、報告ボタンは残ります。新しいバージョンの Android Auto が必要です"),
        "id" to listOf("Tetap tampilkan tombol Laporkan", "Di Android Auto, Laporkan tetap tampil saat tombol lain memudar. Memerlukan Android Auto versi terbaru"),
        "bg" to listOf("Бутонът за сигнал да остава на екрана", "В Android Auto бутонът за сигнал остава, когато другите бутони изчезнат. Изисква нова версия на Android Auto"),
        "sl" to listOf("Gumb za prijavo naj ostane viden", "V Android Auto gumb za prijavo ostane, ko drugi gumbi izginejo. Potrebna je novejša različica Android Auto"),
        "ro" to listOf("Păstrează vizibil butonul Raportează", "Pe Android Auto, Raportează rămâne pe ecran când celelalte butoane dispar. Necesită o versiune recentă de Android Auto"),
        "eu" to listOf("Mantendu ikusgai Jakinarazi botoia", "Android Auton, Jakinarazi botoia pantailan geratzen da beste botoiak desagertzean. Android Autoren bertsio berri bat behar du"),
        "zh" to listOf("讓回報按鈕保持顯示", "在 Android Auto 上，其他按鈕淡出時，回報按鈕仍會顯示。需要較新版本的 Android Auto"),
        "zhhk" to listOf("讓回報按鈕保持顯示", "在 Android Auto 上，其他按鈕淡出時，回報按鈕仍會顯示。需要較新版本的 Android Auto"),
        "zhs" to listOf("让上报按钮保持显示", "在 Android Auto 上，其他按钮淡出时，上报按钮仍会显示。需要较新版本的 Android Auto"),
        "el" to listOf("Να μένει ορατό το κουμπί Αναφορά", "Στο Android Auto, η Αναφορά μένει στην οθόνη όταν τα άλλα κουμπιά εξαφανίζονται. Απαιτεί πρόσφατη έκδοση του Android Auto"),
        "cs" to listOf("Ponechat tlačítko Nahlásit na obrazovce", "V Android Auto zůstane tlačítko Nahlásit, když ostatní tlačítka zmizí. Vyžaduje novější verzi Android Auto"),
        "fi" to listOf("Pidä ilmoituspainike näkyvissä", "Android Autossa ilmoituspainike pysyy näkyvissä, kun muut painikkeet häipyvät. Vaatii uudehkon Android Auto -version"),
        "sk" to listOf("Ponechať tlačidlo Nahlásiť na obrazovke", "V Android Auto zostane tlačidlo Nahlásiť, keď ostatné tlačidlá zmiznú. Vyžaduje novšiu verziu Android Auto"),
        "da" to listOf("Behold knappen Rapportér på skærmen", "I Android Auto bliver Rapportér stående, når de andre knapper forsvinder. Kræver en nyere version af Android Auto"),
        "hr" to listOf("Gumb Prijavi neka ostane vidljiv", "Na Android Autu gumb Prijavi ostaje kad drugi gumbi nestanu. Potrebna je novija verzija Android Auta"),
        "bs" to listOf("Dugme Prijavi neka ostane vidljivo", "Na Android Autu dugme Prijavi ostaje kad druga dugmad nestanu. Potrebna je novija verzija Android Auta"),
        "sr" to listOf("Dugme Prijavi neka ostane vidljivo", "Na Android Auto dugme Prijavi ostaje kada druga dugmad nestanu. Potrebna je novija verzija Android Auto"),
        "ms" to listOf("Kekalkan butang Laporkan di skrin", "Di Android Auto, Laporkan kekal apabila butang lain pudar. Memerlukan versi Android Auto yang terkini"),
        "hu" to listOf("A Bejelentés gomb maradjon látható", "Android Autóban a Bejelentés gomb látható marad, amikor a többi gomb eltűnik. Újabb Android Auto-verzió kell hozzá"),
        "tr" to listOf("Bildir düğmesi ekranda kalsın", "Android Auto'da diğer düğmeler kaybolduğunda Bildir ekranda kalır. Android Auto'nun yeni bir sürümü gerekir"),
        "ar" to listOf("إبقاء زر الإبلاغ ظاهرًا", "في Android Auto يبقى زر الإبلاغ ظاهرًا عند اختفاء الأزرار الأخرى. يتطلب إصدارًا حديثًا من Android Auto"),
        "he" to listOf("להשאיר את לחצן הדיווח על המסך", "ב-Android Auto לחצן הדיווח נשאר כשהלחצנים האחרים נעלמים. נדרשת גרסה עדכנית של Android Auto"),
        "ur" to listOf("رپورٹ بٹن دکھائی دیتا رہے", "Android Auto پر دوسرے بٹن غائب ہونے پر بھی رپورٹ بٹن موجود رہتا ہے۔ Android Auto کا نیا ورژن درکار ہے"),
        "sv" to listOf("Behåll knappen Rapportera synlig", "I Android Auto ligger Rapportera kvar när de andra knapparna tonar bort. Kräver en nyare version av Android Auto"),
        "kn" to listOf("ವರದಿ ಮಾಡಿ ಬಟನ್ ಕಾಣುತ್ತಲೇ ಇರಲಿ", "Android Auto ನಲ್ಲಿ ಇತರ ಬಟನ್‌ಗಳು ಮಾಯವಾದಾಗಲೂ ವರದಿ ಮಾಡಿ ಬಟನ್ ಉಳಿಯುತ್ತದೆ. Android Auto ನ ಇತ್ತೀಚಿನ ಆವೃತ್ತಿ ಬೇಕು"),
        "mr" to listOf("नोंदवा बटण दिसत ठेवा", "Android Auto वर इतर बटणे नाहीशी झाली तरी नोंदवा बटण दिसत राहते. Android Auto ची अलीकडील आवृत्ती आवश्यक आहे"),
        "nb" to listOf("Behold Meld fra-knappen synlig", "I Android Auto blir Meld fra stående når de andre knappene forsvinner. Krever en nyere versjon av Android Auto"),
        "ru" to listOf("Не скрывать кнопку «Сообщить»", "В Android Auto кнопка «Сообщить» остаётся, когда остальные кнопки исчезают. Нужна свежая версия Android Auto"),
        "uk" to listOf("Не ховати кнопку «Повідомити»", "В Android Auto кнопка «Повідомити» залишається, коли інші кнопки зникають. Потрібна нова версія Android Auto"),
        "vi" to listOf("Luôn hiện nút Báo cáo", "Trên Android Auto, nút Báo cáo vẫn hiện khi các nút khác mờ đi. Cần Android Auto phiên bản mới"),
        "ml" to listOf("റിപ്പോർട്ട് ബട്ടൺ എപ്പോഴും കാണിക്കുക", "Android Auto-ൽ മറ്റ് ബട്ടണുകൾ മറയുമ്പോഴും റിപ്പോർട്ട് ബട്ടൺ നിലനിൽക്കും. Android Auto-യുടെ പുതിയ പതിപ്പ് ആവശ്യമാണ്"),
        "ta" to listOf("புகார் பொத்தானை எப்போதும் காட்டு", "Android Auto-இல் மற்ற பொத்தான்கள் மறைந்தாலும் புகார் பொத்தான் இருக்கும். Android Auto-இன் சமீபத்திய பதிப்பு தேவை"),
        "te" to listOf("నివేదించండి బటన్ కనిపిస్తూనే ఉండాలి", "Android Auto లో ఇతర బటన్లు మాయమైనా నివేదించండి బటన్ ఉంటుంది. Android Auto కొత్త వెర్షన్ అవసరం"),
        "ko" to listOf("제보 버튼 계속 표시", "Android Auto에서 다른 버튼이 사라져도 제보 버튼은 남습니다. 최신 버전의 Android Auto가 필요합니다"),
        "ca" to listOf("Mantén visible el botó Informa", "A Android Auto, Informa es queda a la pantalla quan els altres botons s'amaguen. Cal una versió recent d'Android Auto"),
        "mk" to listOf("Копчето за пријава да остане видливо", "Во Android Auto копчето за пријава останува кога другите копчиња исчезнуваат. Потребна е понова верзија на Android Auto"),
        "sq" to listOf("Mbaje të dukshëm butonin Raporto", "Në Android Auto, Raporto qëndron në ekran kur butonat e tjerë zhduken. Kërkon një version të ri të Android Auto"),
    )
}
