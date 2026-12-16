package com.headunit.launcher

/** The switch that keeps the full turn card however far off the turn is (desko1973, #574). */
internal object I18nTurnFullFar {
    private val en: List<String> = listOf("Full turn card when the turn is far off",
        "Off: one slim line while the turn is still far off, so more map shows")

    private val t: Map<String, List<String>> get() = mapOf(
        "nl" to listOf("Volledige afslagkaart als de afslag nog ver is", "Uit: één smalle regel zolang de afslag nog ver is, zodat er meer kaart te zien is"),
        "de" to listOf("Volle Abbiegekarte, auch wenn das Abbiegen noch weit ist", "Aus: eine schmale Zeile, solange das Abbiegen noch weit ist, damit mehr Karte zu sehen ist"),
        "fr" to listOf("Encadré de direction complet quand la manœuvre est loin", "Désactivé : une seule ligne fine tant que la manœuvre est loin, pour voir plus de carte"),
        "es" to listOf("Tarjeta de giro completa cuando el giro está lejos", "Desactivado: una sola línea fina mientras el giro está lejos, para ver más mapa"),
        "esar" to listOf("Tarjeta de giro completa cuando el giro está lejos", "Desactivado: una sola línea fina mientras el giro está lejos, para ver más mapa"),
        "esmx" to listOf("Tarjeta de giro completa cuando el giro está lejos", "Desactivado: una sola línea delgada mientras el giro está lejos, para ver más mapa"),
        "it" to listOf("Scheda di svolta completa quando la svolta è lontana", "Disattivato: una sola riga sottile finché la svolta è lontana, per vedere più mappa"),
        "pt" to listOf("Cartão de viragem completo quando a viragem está longe", "Desligado: uma só linha fina enquanto a viragem está longe, para ver mais mapa"),
        "ptbr" to listOf("Cartão de conversão completo quando a conversão está longe", "Desligado: uma só linha fina enquanto a conversão está longe, para ver mais mapa"),
        "pl" to listOf("Pełna karta skrętu, gdy skręt jest daleko", "Wyłączone: jedna wąska linia, dopóki skręt jest daleko, by widać było więcej mapy"),
        "th" to listOf("การ์ดเลี้ยวแบบเต็มเมื่อจุดเลี้ยวยังอยู่ไกล", "ปิด: แถบบางบรรทัดเดียวขณะที่จุดเลี้ยวยังอยู่ไกล เพื่อให้เห็นแผนที่มากขึ้น"),
        "ja" to listOf("曲がる地点が遠くてもフルの案内カード", "オフ：曲がる地点が遠いうちは細い1行にして、地図を広く表示します"),
        "id" to listOf("Kartu belokan penuh saat belokan masih jauh", "Mati: satu baris tipis selama belokan masih jauh, agar peta terlihat lebih banyak"),
        "bg" to listOf("Пълна карта за завоя, когато завоят е далеч", "Изключено: един тесен ред, докато завоят е далеч, за да се вижда повече карта"),
        "sl" to listOf("Polna kartica zavoja, ko je zavoj še daleč", "Izklopljeno: ena ozka vrstica, dokler je zavoj še daleč, da se vidi več zemljevida"),
        "ro" to listOf("Card de viraj complet când virajul e departe", "Oprit: un singur rând subțire cât timp virajul e departe, ca să se vadă mai multă hartă"),
        "eu" to listOf("Biraketa-txartel osoa biraketa urrun dagoenean", "Desaktibatuta: lerro mehe bakarra biraketa urrun dagoen bitartean, mapa gehiago ikusteko"),
        "zh" to listOf("轉彎點還遠時也顯示完整轉彎卡", "關閉：轉彎點還遠時只顯示一條細列，可看到更多地圖"),
        "zhhk" to listOf("轉彎位仲遠嗰陣都顯示完整轉彎卡", "關咗：轉彎位仲遠嗰陣只顯示一條幼行，睇到多啲地圖"),
        "zhs" to listOf("转弯点还远时也显示完整转弯卡", "关闭：转弯点还远时只显示一条细栏，可看到更多地图"),
        "el" to listOf("Πλήρης κάρτα στροφής όταν η στροφή είναι μακριά", "Ανενεργό: μία λεπτή γραμμή όσο η στροφή είναι μακριά, για να φαίνεται περισσότερος χάρτης"),
        "cs" to listOf("Plná karta odbočení, když je odbočka daleko", "Vypnuto: jeden úzký řádek, dokud je odbočka daleko, aby bylo vidět víc mapy"),
        "fi" to listOf("Täysi käännöskortti, kun käännös on vielä kaukana", "Pois: yksi kapea rivi, kun käännös on vielä kaukana, jotta karttaa näkyy enemmän"),
        "sk" to listOf("Plná karta odbočenia, keď je odbočka ďaleko", "Vypnuté: jeden úzky riadok, kým je odbočka ďaleko, aby bolo vidno viac mapy"),
        "da" to listOf("Fuldt svingkort, når svinget er langt væk", "Fra: én smal linje, mens svinget er langt væk, så der ses mere kort"),
        "hr" to listOf("Puna kartica skretanja kad je skretanje daleko", "Isključeno: jedan uski redak dok je skretanje daleko, da se vidi više karte"),
        "bs" to listOf("Puna kartica skretanja kad je skretanje daleko", "Isključeno: jedan uski red dok je skretanje daleko, da se vidi više mape"),
        "sr" to listOf("Пуна картица скретања када је скретање далеко", "Искључено: један уски ред док је скретање далеко, да се види више мапе"),
        "ms" to listOf("Kad belokan penuh apabila belokan masih jauh", "Mati: satu baris nipis selagi belokan masih jauh, supaya lebih banyak peta kelihatan"),
        "hu" to listOf("Teljes kanyarkártya, amikor a kanyar még messze van", "Ki: egy keskeny sor, amíg a kanyar messze van, így több térkép látszik"),
        "tr" to listOf("Dönüş uzaktayken de tam dönüş kartı", "Kapalı: dönüş uzaktayken tek ince satır, böylece haritanın daha çoğu görünür"),
        "ar" to listOf("بطاقة الانعطاف الكاملة عندما يكون الانعطاف بعيدًا", "متوقف: سطر رفيع واحد ما دام الانعطاف بعيدًا، ليظهر جزء أكبر من الخريطة"),
        "he" to listOf("כרטיס פנייה מלא כשהפנייה עוד רחוקה", "כבוי: שורה דקה אחת כל עוד הפנייה רחוקה, כדי שיראו יותר מפה"),
        "ur" to listOf("موڑ دور ہو تب بھی پورا موڑ کارڈ", "بند: جب تک موڑ دور ہو ایک پتلی لائن، تاکہ زیادہ نقشہ نظر آئے"),
        "sv" to listOf("Fullt svängkort när svängen är långt bort", "Av: en smal rad medan svängen är långt bort, så att mer karta syns"),
        "kn" to listOf("ತಿರುವು ದೂರದಲ್ಲಿದ್ದಾಗಲೂ ಪೂರ್ಣ ತಿರುವು ಕಾರ್ಡ್", "ಆಫ್: ತಿರುವು ದೂರದಲ್ಲಿರುವವರೆಗೆ ಒಂದು ತೆಳು ಸಾಲು, ಹೆಚ್ಚು ನಕ್ಷೆ ಕಾಣುವಂತೆ"),
        "mr" to listOf("वळण दूर असतानाही पूर्ण वळण कार्ड", "बंद: वळण दूर असेपर्यंत एकच पातळ ओळ, म्हणजे नकाशा जास्त दिसतो"),
        "nb" to listOf("Fullt svingkort når svingen er langt unna", "Av: én smal linje mens svingen er langt unna, så mer av kartet vises"),
        "ru" to listOf("Полная карточка поворота, когда поворот ещё далеко", "Выкл.: одна узкая строка, пока поворот далеко, чтобы было видно больше карты"),
        "uk" to listOf("Повна картка повороту, коли поворот ще далеко", "Вимк.: один вузький рядок, поки поворот далеко, щоб було видно більше мапи"),
        "vi" to listOf("Thẻ rẽ đầy đủ khi chỗ rẽ còn xa", "Tắt: một dòng mảnh khi chỗ rẽ còn xa, để thấy nhiều bản đồ hơn"),
        "ml" to listOf("തിരിവ് ദൂരെയായിരിക്കുമ്പോഴും പൂർണ്ണ തിരിവ് കാർഡ്", "ഓഫ്: തിരിവ് ദൂരെയുള്ളപ്പോൾ ഒരു നേർത്ത വരി മാത്രം, കൂടുതൽ മാപ്പ് കാണാൻ"),
        "ta" to listOf("திருப்பம் தொலைவில் இருக்கும்போதும் முழு திருப்ப அட்டை", "அணை: திருப்பம் தொலைவில் இருக்கும் வரை ஒரு மெல்லிய வரி, அதிக வரைபடம் தெரிய"),
        "te" to listOf("మలుపు దూరంగా ఉన్నప్పుడూ పూర్తి మలుపు కార్డ్", "ఆఫ్: మలుపు దూరంగా ఉన్నంతవరకు ఒక సన్నని పంక్తి, ఎక్కువ మ్యాప్ కనిపించేలా"),
        "ko" to listOf("회전 지점이 멀어도 전체 회전 카드", "끄기: 회전 지점이 먼 동안에는 가는 한 줄로 표시해 지도를 더 넓게 보여 줍니다"),
        "ca" to listOf("Targeta de gir completa quan el gir és lluny", "Desactivat: una sola línia fina mentre el gir és lluny, per veure més mapa"),
        "mk" to listOf("Целосна картичка за вртење кога вртењето е далеку", "Исклучено: еден тесен ред додека вртењето е далеку, за да се гледа повеќе мапа"),
    )

    fun rows(code: String): List<Pair<String, String>> {
        val x = t[code] ?: return emptyList()
        return en.zip(x)
    }
}
