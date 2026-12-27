package com.headunit.launcher

/** Learning how fast you usually drive. */
internal object I18nPace {
    private val keys = listOf("Learn my usual pace", "Arrival times adjust to how fast you usually drive. Kept on this device; turning it off forgets it")

    private val t: Map<String, List<String>> get() = mapOf(
        "nl" to listOf("Mijn gebruikelijke tempo leren", "Aankomsttijden passen zich aan aan hoe snel je meestal rijdt. Blijft op dit apparaat; uitzetten wist het"),
        "de" to listOf("Mein übliches Tempo lernen", "Ankunftszeiten richten sich danach, wie schnell du meist fährst. Bleibt auf diesem Gerät; Ausschalten löscht es"),
        "fr" to listOf("Apprendre mon allure habituelle", "Les heures d'arrivée s'adaptent à votre vitesse habituelle. Reste sur cet appareil ; désactiver l'efface"),
        "es" to listOf("Aprender mi ritmo habitual", "Las horas de llegada se adaptan a lo rápido que sueles conducir. Se queda en este dispositivo; al desactivarlo se borra"),
        "esar" to listOf("Aprender mi ritmo habitual", "Las horas de llegada se adaptan a lo rápido que solés manejar. Queda en este dispositivo; al desactivarlo se borra"),
        "esmx" to listOf("Aprender mi ritmo habitual", "Las horas de llegada se adaptan a lo rápido que sueles manejar. Se queda en este dispositivo; al desactivarlo se borra"),
        "it" to listOf("Impara il mio ritmo abituale", "Gli orari di arrivo si adattano a quanto vai veloce di solito. Resta su questo dispositivo; disattivando si cancella"),
        "pt" to listOf("Aprender o meu ritmo habitual", "As horas de chegada adaptam-se à velocidade a que costuma conduzir. Fica neste dispositivo; desligar apaga tudo"),
        "ptbr" to listOf("Aprender meu ritmo habitual", "Os horários de chegada se adaptam à velocidade em que você costuma dirigir. Fica neste aparelho; desligar apaga tudo"),
        "pl" to listOf("Ucz się mojego zwykłego tempa", "Czasy przyjazdu dopasowują się do tego, jak szybko zwykle jeździsz. Zostaje na tym urządzeniu; wyłączenie to usuwa"),
        "th" to listOf("เรียนรู้ความเร็วปกติของฉัน", "เวลาถึงจะปรับตามความเร็วที่คุณขับเป็นปกติ เก็บไว้ในอุปกรณ์นี้เท่านั้น ปิดแล้วจะลบทิ้ง"),
        "ja" to listOf("いつものペースを学習", "到着時刻をふだんの運転の速さに合わせます。この端末だけに保存され、オフにすると消去されます"),
        "id" to listOf("Pelajari kecepatan biasa saya", "Waktu tiba menyesuaikan kecepatan Anda biasanya berkendara. Disimpan di perangkat ini; mematikannya akan menghapusnya"),
        "bg" to listOf("Научавай обичайното ми темпо", "Часовете на пристигане се нагаждат към това колко бързо карате обикновено. Остава на това устройство; изключването го изтрива"),
        "sl" to listOf("Nauči se mojega običajnega tempa", "Časi prihoda se prilagodijo temu, kako hitro običajno vozite. Ostane v tej napravi; izklop to izbriše"),
        "ro" to listOf("Învață ritmul meu obișnuit", "Orele de sosire se adaptează la cât de repede conduci de obicei. Rămâne pe acest dispozitiv; oprirea șterge tot"),
        "eu" to listOf("Ikasi nire ohiko erritmoa", "Iristeko orduak normalean gidatzen duzun abiadurara egokitzen dira. Gailu honetan geratzen da; desaktibatzean ezabatzen da"),
        "zh" to listOf("學習我平常的車速", "抵達時間會配合您平常的駕駛速度。只存在此裝置上，關閉即刪除"),
        "zhhk" to listOf("學習我平時的車速", "到達時間會配合你平時的駕駛速度。只儲存在此裝置，關閉即刪除"),
        "zhs" to listOf("学习我平常的车速", "到达时间会配合您平常的驾驶速度。只保存在此设备上，关闭即删除"),
        "el" to listOf("Μάθε τον συνηθισμένο μου ρυθμό", "Οι ώρες άφιξης προσαρμόζονται στο πόσο γρήγορα οδηγείτε συνήθως. Μένει σε αυτή τη συσκευή· η απενεργοποίηση το διαγράφει"),
        "cs" to listOf("Učit se moje obvyklé tempo", "Časy příjezdu se přizpůsobí tomu, jak rychle obvykle jezdíte. Zůstává v tomto zařízení; vypnutím se smaže"),
        "fi" to listOf("Opi tavallinen ajotahtini", "Saapumisajat mukautuvat siihen, miten nopeasti yleensä ajat. Pysyy tällä laitteella; poiskytkentä poistaa tiedon"),
        "sk" to listOf("Učiť sa moje zvyčajné tempo", "Časy príchodu sa prispôsobia tomu, ako rýchlo zvyčajne jazdíte. Zostáva v tomto zariadení; vypnutím sa vymaže"),
        "da" to listOf("Lær mit sædvanlige tempo", "Ankomsttider tilpasses, hvor hurtigt du plejer at køre. Bliver på denne enhed; slår du det fra, slettes det"),
        "hr" to listOf("Uči moj uobičajeni tempo", "Vremena dolaska prilagođavaju se tome koliko brzo obično vozite. Ostaje na ovom uređaju; isključivanjem se briše"),
        "bs" to listOf("Uči moj uobičajeni tempo", "Vremena dolaska prilagođavaju se tome koliko brzo obično vozite. Ostaje na ovom uređaju; isključivanjem se briše"),
        "sr" to listOf("Uči moj uobičajeni tempo", "Vremena dolaska prilagođavaju se tome koliko brzo obično vozite. Ostaje na ovom uređaju; isključivanjem se briše"),
        "ms" to listOf("Pelajari kelajuan biasa saya", "Masa tiba menyesuaikan dengan kelajuan pemanduan biasa anda. Kekal pada peranti ini; mematikannya akan memadamnya"),
        "hu" to listOf("Szokásos tempóm megtanulása", "Az érkezési idők igazodnak ahhoz, milyen gyorsan szokott vezetni. Ezen az eszközön marad; kikapcsoláskor törlődik"),
        "tr" to listOf("Olağan hızımı öğren", "Varış süreleri genelde ne kadar hızlı sürdüğünüze göre ayarlanır. Bu cihazda kalır; kapatınca silinir"),
        "ar" to listOf("تعلّم وتيرتي المعتادة", "تتكيف أوقات الوصول مع سرعة قيادتك المعتادة. تبقى على هذا الجهاز، وإيقافها يمحوها"),
        "he" to listOf("למידת הקצב הרגיל שלי", "זמני ההגעה מותאמים למהירות שבה אתם נוהגים בדרך כלל. נשאר במכשיר הזה; כיבוי מוחק את זה"),
        "ur" to listOf("میری معمول کی رفتار سیکھیں", "پہنچنے کے اوقات آپ کی معمول کی ڈرائیونگ رفتار کے مطابق ہوتے ہیں۔ اسی آلے پر رہتا ہے؛ بند کرنے سے مٹ جاتا ہے"),
        "sv" to listOf("Lär dig min vanliga takt", "Ankomsttider anpassas efter hur fort du brukar köra. Stannar på den här enheten; raderas när du stänger av"),
        "kn" to listOf("ನನ್ನ ಸಾಮಾನ್ಯ ವೇಗವನ್ನು ಕಲಿಯಿರಿ", "ನೀವು ಸಾಮಾನ್ಯವಾಗಿ ಓಡಿಸುವ ವೇಗಕ್ಕೆ ತಲುಪುವ ಸಮಯ ಹೊಂದಿಕೊಳ್ಳುತ್ತದೆ. ಈ ಸಾಧನದಲ್ಲೇ ಇರುತ್ತದೆ; ಆಫ್ ಮಾಡಿದರೆ ಅಳಿಸಲಾಗುತ್ತದೆ"),
        "mr" to listOf("माझा नेहमीचा वेग शिका", "तुम्ही सहसा किती वेगाने गाडी चालवता त्यानुसार पोहोचण्याच्या वेळा जुळतात. याच डिव्हाइसवर राहते; बंद केल्यास पुसले जाते"),
        "nb" to listOf("Lær mitt vanlige tempo", "Ankomsttider tilpasses hvor fort du vanligvis kjører. Blir på denne enheten; slettes når du slår av"),
        "ru" to listOf("Запоминать мой обычный темп", "Время прибытия подстраивается под то, как быстро вы обычно ездите. Хранится на этом устройстве; при отключении удаляется"),
        "uk" to listOf("Запам'ятовувати мій звичний темп", "Час прибуття підлаштовується під те, як швидко ви зазвичай їздите. Зберігається на цьому пристрої; після вимкнення видаляється"),
        "vi" to listOf("Học tốc độ thường ngày của tôi", "Giờ đến được điều chỉnh theo tốc độ bạn thường lái. Chỉ lưu trên thiết bị này; tắt đi sẽ xóa"),
        "ml" to listOf("എന്റെ പതിവ് വേഗം പഠിക്കുക", "നിങ്ങൾ സാധാരണ ഓടിക്കുന്ന വേഗത്തിനനുസരിച്ച് എത്തുന്ന സമയം ക്രമീകരിക്കും. ഈ ഉപകരണത്തിൽ മാത്രം; ഓഫാക്കിയാൽ മായ്ക്കപ്പെടും"),
        "ta" to listOf("எனது வழக்கமான வேகத்தைக் கற்றுக்கொள்", "நீங்கள் வழக்கமாக ஓட்டும் வேகத்திற்கேற்ப வந்தடையும் நேரம் மாறும். இந்தச் சாதனத்திலேயே இருக்கும்; அணைத்தால் அழிக்கப்படும்"),
        "te" to listOf("నా సాధారణ వేగాన్ని నేర్చుకోండి", "మీరు సాధారణంగా నడిపే వేగానికి తగ్గట్టు చేరుకునే సమయాలు మారతాయి. ఈ పరికరంలోనే ఉంటుంది; ఆఫ్ చేస్తే తొలగించబడుతుంది"),
        "ko" to listOf("내 평소 속도 학습", "도착 시간이 평소 운전 속도에 맞춰집니다. 이 기기에만 저장되며 끄면 삭제됩니다"),
        "ca" to listOf("Aprèn el meu ritme habitual", "Les hores d'arribada s'adapten a com de ràpid condueixes normalment. Es queda en aquest dispositiu; en desactivar-ho s'esborra"),
        "mk" to listOf("Учи го моето вообичаено темпо", "Времињата на пристигнување се прилагодуваат на тоа колку брзо обично возите. Останува на овој уред; со исклучување се брише"),
        "sq" to listOf("Mëso ritmin tim të zakonshëm", "Oraret e mbërritjes përshtaten me sa shpejt ngisni zakonisht. Mbetet në këtë pajisje; çaktivizimi e fshin"),
    )

    fun rows(code: String): List<Pair<String, String>> = t[code]?.let { keys.zip(it) } ?: emptyList()
}
