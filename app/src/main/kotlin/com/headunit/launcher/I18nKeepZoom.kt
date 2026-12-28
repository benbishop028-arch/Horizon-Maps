package com.headunit.launcher

/** Settings > Map style > Keep my zoom while driving (mrumruf, #623). Each language: the 2 strings in the order of [en]. */
internal object I18nKeepZoom {
    private val en: List<String> = listOf(
        "Keep my zoom while driving",
        "Off: the map zooms by itself and goes back after a few seconds. On: the zoom you choose with pinch, + or − stays until you change it. Re-centre only centres the car",
    )

    private val t: Map<String, List<String>> get() = mapOf(
        "nl" to listOf("Mijn zoom behouden tijdens het rijden", "Uit: de kaart zoomt zelf en gaat na een paar seconden terug. Aan: de zoom die je kiest met knijpen, + of − blijft staan tot je hem wijzigt. Opnieuw centreren zet alleen de auto weer in het midden"),
        "de" to listOf("Meinen Zoom beim Fahren beibehalten", "Aus: Die Karte zoomt selbst und springt nach einigen Sekunden zurück. An: Der Zoom, den Sie mit Zwei-Finger-Geste, + oder − wählen, bleibt, bis Sie ihn ändern. „Zentrieren“ setzt nur das Auto wieder in die Mitte"),
        "fr" to listOf("Garder mon zoom en conduisant", "Désactivé : la carte zoome toute seule et revient après quelques secondes. Activé : le zoom choisi par pincement, + ou − reste jusqu'à ce que vous le changiez. Recentrer ne fait que recentrer la voiture"),
        "es" to listOf("Mantener mi zoom al conducir", "Desactivado: el mapa hace zoom solo y vuelve tras unos segundos. Activado: el zoom que elija con el gesto de pellizco, + o − se mantiene hasta que lo cambie. Recentrar solo centra el coche"),
        "esar" to listOf("Mantener mi zoom al conducir", "Desactivado: el mapa hace zoom solo y vuelve tras unos segundos. Activado: el zoom que elija con el gesto de pellizco, + o − se mantiene hasta que lo cambie. Recentrar solo centra el auto"),
        "esmx" to listOf("Mantener mi zoom al conducir", "Desactivado: el mapa hace zoom solo y vuelve tras unos segundos. Activado: el zoom que elija con el gesto de pellizco, + o − se mantiene hasta que lo cambie. Recentrar solo centra el auto"),
        "it" to listOf("Mantieni il mio zoom alla guida", "Disattivato: la mappa fa zoom da sola e torna indietro dopo qualche secondo. Attivato: lo zoom scelto con il pizzico, + o − resta finché non lo cambi. Ricentra riporta solo l'auto al centro"),
        "pt" to listOf("Manter o meu zoom ao conduzir", "Desligado: o mapa faz zoom sozinho e volta atrás após alguns segundos. Ligado: o zoom que escolher com o gesto de pinça, + ou − mantém-se até o alterar. Recentrar apenas centra o carro"),
        "ptbr" to listOf("Manter meu zoom ao dirigir", "Desligado: o mapa dá zoom sozinho e volta depois de alguns segundos. Ligado: o zoom que você escolher com o gesto de pinça, + ou − fica até você mudar. Recentralizar só centraliza o carro"),
        "pl" to listOf("Zachowaj moje powiększenie podczas jazdy", "Wyłączone: mapa sama zmienia powiększenie i wraca po kilku sekundach. Włączone: powiększenie wybrane szczypnięciem, + lub − zostaje, dopóki go nie zmienisz. Wyśrodkuj tylko ustawia samochód na środku"),
        "th" to listOf("คงการซูมของฉันขณะขับรถ", "ปิด: แผนที่ซูมเองและกลับมาหลังไม่กี่วินาที เปิด: ระดับซูมที่คุณเลือกด้วยการถ่างนิ้ว, + หรือ − จะคงอยู่จนกว่าคุณจะเปลี่ยน การกลับมาตรงกลางจะจัดรถให้อยู่กลางแผนที่เท่านั้น"),
        "ja" to listOf("運転中もズームを維持", "オフ：地図は自動でズームし、数秒後に戻ります。オン：ピンチ、＋、−で選んだズームは、変更するまで保たれます。現在地に戻るは車を中央に戻すだけです"),
        "id" to listOf("Pertahankan zoom saya saat mengemudi", "Mati: peta zoom sendiri dan kembali setelah beberapa detik. Hidup: zoom yang Anda pilih dengan cubit, + atau − tetap sampai Anda mengubahnya. Pusatkan ulang hanya memusatkan mobil"),
        "bg" to listOf("Запази мащаба ми при шофиране", "Изключено: картата се мащабира сама и се връща след няколко секунди. Включено: мащабът, който изберете с щипване, + или −, остава, докато не го смените. Центрирането само връща колата в средата"),
        "sl" to listOf("Ohrani moje povečavo med vožnjo", "Izklopljeno: zemljevid sam spreminja povečavo in se po nekaj sekundah vrne. Vklopljeno: povečava, ki jo izberete s ščipanjem, + ali −, ostane, dokler je ne spremenite. Znova na sredino samo postavi avto na sredino"),
        "ro" to listOf("Păstrează zoomul meu în timpul condusului", "Dezactivat: harta face zoom singură și revine după câteva secunde. Activat: zoomul ales cu ciupirea, + sau − rămâne până îl schimbi. Recentrarea doar centrează mașina"),
        "eu" to listOf("Mantendu nire zooma gidatzen ari naizen bitartean", "Itzalita: mapak berak egiten du zooma eta segundo gutxi barru itzultzen da. Piztuta: ziztadaz, + edo − bidez aukeratutako zooma aldatu arte mantentzen da. Birzentratzeak autoa erdian jartzen du soilik"),
        "zh" to listOf("駕駛時保持我的縮放", "關閉：地圖會自動縮放，並在幾秒後恢復。開啟：你用雙指縮放、＋或－選擇的縮放會保持到你更改為止。重新置中只會將車輛移回中央"),
        "zhhk" to listOf("駕駛時保持我的縮放", "關閉：地圖會自動縮放，並在幾秒後恢復。開啟：你用雙指縮放、＋或－選擇的縮放會保持到你更改為止。重新置中只會將車輛移回中央"),
        "zhs" to listOf("驾驶时保持我的缩放", "关闭：地图会自动缩放，并在几秒后恢复。开启：你用双指捏合、＋或－选择的缩放会保持到你更改为止。重新居中只会将车辆移回中央"),
        "el" to listOf("Διατήρηση του ζουμ μου κατά την οδήγηση", "Ανενεργό: ο χάρτης κάνει ζουμ μόνος του και επιστρέφει μετά από λίγα δευτερόλεπτα. Ενεργό: το ζουμ που επιλέγετε με τσίμπημα, + ή − μένει μέχρι να το αλλάξετε. Η επανακέντρωση κεντράρει μόνο το αυτοκίνητο"),
        "cs" to listOf("Zachovat mé přiblížení při jízdě", "Vypnuto: mapa se přibližuje sama a po několika sekundách se vrátí. Zapnuto: přiblížení zvolené štípnutím, + nebo − zůstane, dokud ho nezměníte. Vycentrovat pouze vrátí auto doprostřed"),
        "fi" to listOf("Pidä zoomaukseni ajon aikana", "Pois: kartta zoomaa itse ja palaa muutaman sekunnin kuluttua. Päällä: nipistämällä, + tai − valitsemasi zoomaus pysyy, kunnes muutat sitä. Keskitä uudelleen vain keskittää auton"),
        "sk" to listOf("Zachovať moje priblíženie počas jazdy", "Vypnuté: mapa sa približuje sama a po niekoľkých sekundách sa vráti. Zapnuté: priblíženie zvolené štipnutím, + alebo − zostane, kým ho nezmeníte. Vycentrovať iba vráti auto do stredu"),
        "da" to listOf("Behold min zoom under kørsel", "Fra: kortet zoomer selv og går tilbage efter få sekunder. Til: den zoom, du vælger med knib, + eller −, bliver, til du ændrer den. Centrer igen centrerer kun bilen"),
        "hr" to listOf("Zadrži moje zumiranje tijekom vožnje", "Isključeno: karta sama zumira i vraća se nakon nekoliko sekundi. Uključeno: zumiranje koje odaberete stiskanjem, + ili − ostaje dok ga ne promijenite. Ponovno centriranje samo vraća auto na sredinu"),
        "bs" to listOf("Zadrži moje zumiranje tokom vožnje", "Isključeno: karta sama zumira i vraća se nakon nekoliko sekundi. Uključeno: zumiranje koje odaberete štipanjem, + ili − ostaje dok ga ne promijenite. Ponovno centriranje samo vraća auto na sredinu"),
        "sr" to listOf("Задржи моје зумирање током вожње", "Искључено: мапа сама зумира и враћа се након неколико секунди. Укључено: зумирање које изаберете штипањем, + или − остаје док га не промените. Поновно центрирање само враћа аутомобил на средину"),
        "ms" to listOf("Kekalkan zum saya semasa memandu", "Mati: peta zum sendiri dan kembali selepas beberapa saat. Hidup: zum yang anda pilih dengan cubit, + atau − kekal sehingga anda mengubahnya. Pusatkan semula hanya memusatkan kereta"),
        "hu" to listOf("Tartsa meg a nagyításomat vezetés közben", "Ki: a térkép magától nagyít, és néhány másodperc után visszaáll. Be: a csippentéssel, + vagy − gombbal választott nagyítás megmarad, amíg meg nem változtatja. Az újraközpontosítás csak az autót állítja középre"),
        "tr" to listOf("Sürüş sırasında yakınlaştırmamı koru", "Kapalı: harita kendi yakınlaşır ve birkaç saniye sonra geri döner. Açık: kıstırma, + veya − ile seçtiğiniz yakınlaştırma siz değiştirene kadar kalır. Yeniden ortala yalnızca aracı ortalar"),
        "ar" to listOf("الاحتفاظ بتكبيري أثناء القيادة", "إيقاف: تكبّر الخريطة تلقائيًا وتعود بعد ثوانٍ. تشغيل: يبقى التكبير الذي تختاره بالقرص أو + أو − حتى تغيّره. إعادة التمركز تضع السيارة في المنتصف فقط"),
        "he" to listOf("שמור על הזום שלי בזמן נהיגה", "כבוי: המפה מתקרבת בעצמה וחוזרת אחרי כמה שניות. פועל: הזום שבחרתם בצביטה, ב־+ או ב־− נשאר עד שתשנו אותו. מרכוז מחדש רק ממרכז את הרכב"),
        "ur" to listOf("ڈرائیونگ کے دوران میرا زوم برقرار رکھیں", "بند: نقشہ خود زوم کرتا ہے اور چند سیکنڈ بعد واپس آ جاتا ہے۔ آن: چٹکی، + یا − سے منتخب کیا گیا زوم آپ کے بدلنے تک رہتا ہے۔ دوبارہ مرکز میں لانا صرف گاڑی کو مرکز میں لاتا ہے"),
        "sv" to listOf("Behåll min zoom under körning", "Av: kartan zoomar själv och går tillbaka efter några sekunder. På: zoomen du väljer med nypning, + eller − ligger kvar tills du ändrar den. Centrera igen centrerar bara bilen"),
        "kn" to listOf("ಚಾಲನೆ ಮಾಡುವಾಗ ನನ್ನ ಜೂಮ್ ಉಳಿಸಿ", "ಆಫ್: ನಕ್ಷೆ ತಾನೇ ಜೂಮ್ ಆಗಿ ಕೆಲವು ಸೆಕೆಂಡುಗಳ ನಂತರ ಹಿಂತಿರುಗುತ್ತದೆ. ಆನ್: ಪಿಂಚ್, + ಅಥವಾ − ಮೂಲಕ ನೀವು ಆರಿಸಿದ ಜೂಮ್ ನೀವು ಬದಲಾಯಿಸುವವರೆಗೆ ಉಳಿಯುತ್ತದೆ. ಮರುಕೇಂದ್ರ ಕಾರನ್ನು ಮಾತ್ರ ಮಧ್ಯಕ್ಕೆ ತರುತ್ತದೆ"),
        "mr" to listOf("गाडी चालवताना माझा झूम कायम ठेवा", "बंद: नकाशा स्वतःच झूम करतो आणि काही सेकंदांनी परत येतो. चालू: पिंच, + किंवा − ने निवडलेला झूम तुम्ही बदलेपर्यंत राहतो. पुन्हा मध्यभागी आणणे फक्त गाडीला मध्यभागी आणते"),
        "nb" to listOf("Behold zoomen min under kjøring", "Av: kartet zoomer selv og går tilbake etter noen sekunder. På: zoomen du velger med klyp, + eller − blir stående til du endrer den. Sentrer på nytt sentrerer bare bilen"),
        "ru" to listOf("Сохранять мой масштаб при движении", "Выкл.: карта сама меняет масштаб и возвращается через несколько секунд. Вкл.: масштаб, выбранный щипком, + или −, сохраняется, пока вы его не измените. «К моему положению» только возвращает машину в центр"),
        "uk" to listOf("Зберігати мій масштаб під час руху", "Вимк.: карта сама змінює масштаб і повертається за кілька секунд. Увімк.: масштаб, обраний щипком, + або −, зберігається, доки ви його не зміните. «До мого місця» лише повертає авто в центр"),
        "vi" to listOf("Giữ mức thu phóng của tôi khi lái xe", "Tắt: bản đồ tự thu phóng và quay lại sau vài giây. Bật: mức thu phóng bạn chọn bằng chụm ngón tay, + hoặc − được giữ cho đến khi bạn thay đổi. Căn giữa lại chỉ đưa xe về giữa"),
        "ml" to listOf("ഡ്രൈവ് ചെയ്യുമ്പോൾ എന്റെ സൂം നിലനിർത്തുക", "ഓഫ്: മാപ്പ് സ്വയം സൂം ചെയ്ത് കുറച്ച് സെക്കൻഡുകൾക്ക് ശേഷം തിരികെ വരും. ഓൺ: പിഞ്ച്, + അല്ലെങ്കിൽ − ഉപയോഗിച്ച് തിരഞ്ഞെടുത്ത സൂം നിങ്ങൾ മാറ്റുന്നതുവരെ നിലനിൽക്കും. റീ-സെന്റർ കാറിനെ മാത്രം മധ്യത്തിലാക്കുന്നു"),
        "ta" to listOf("ஓட்டும்போது என் ஜூமை வைத்திரு", "அணை: வரைபடம் தானாக ஜூம் செய்து சில விநாடிகளில் திரும்பும். இயக்கு: கிள்ளுதல், + அல்லது − மூலம் நீங்கள் தேர்ந்தெடுத்த ஜூம் நீங்கள் மாற்றும் வரை இருக்கும். மீண்டும் மையப்படுத்து காரை மட்டும் நடுவில் கொண்டுவரும்"),
        "te" to listOf("డ్రైవింగ్ సమయంలో నా జూమ్‌ను ఉంచు", "ఆఫ్: మ్యాప్ తానే జూమ్ చేసి కొన్ని సెకన్ల తర్వాత తిరిగి వస్తుంది. ఆన్: పించ్, + లేదా − తో మీరు ఎంచుకున్న జూమ్ మీరు మార్చే వరకు ఉంటుంది. రీ-సెంటర్ కారును మాత్రమే మధ్యలోకి తెస్తుంది"),
        "ko" to listOf("운전 중 내 확대 수준 유지", "끔: 지도가 스스로 확대/축소하고 몇 초 후 돌아옵니다. 켬: 핀치, + 또는 −로 고른 확대 수준이 바꿀 때까지 유지됩니다. 다시 가운데로는 차량만 가운데로 옮깁니다"),
        "ca" to listOf("Mantén el meu zoom mentre condueixo", "Desactivat: el mapa fa zoom sol i torna enrere al cap d'uns segons. Activat: el zoom que triïs amb el pessic, + o − es manté fins que el canviïs. Recentrar només centra el cotxe"),
        "mk" to listOf("Задржи го мојот зум додека возам", "Исклучено: мапата сама зумира и се враќа по неколку секунди. Вклучено: зумот што го избирате со штипнување, + или − останува додека не го смените. Повторното центрирање само го враќа автомобилот на средина"),
        "sq" to listOf("Mbaj zmadhimin tim gjatë drejtimit", "Joaktiv: harta zmadhon vetë dhe kthehet pas pak sekondash. Aktiv: zmadhimi që zgjidhni me kapje, + ose − qëndron derisa ta ndryshoni. Ri-qendërzimi vetëm e vendos makinën në mes"),
    )

    fun rows(code: String): List<Pair<String, String>> {
        val x = t[code] ?: return emptyList()
        return en.zip(x)
    }
}
