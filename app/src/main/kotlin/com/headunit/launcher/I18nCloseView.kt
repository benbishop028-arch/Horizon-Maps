package com.headunit.launcher

/** The Close road view switch (karthikeyansr-lgtm, #573). */
internal object I18nCloseView {
    private val en: List<String> = listOf("Close road view",
        "Keeps the map close behind you with the lane markings showing, not just near junctions. It eases back out a little at motorway speeds so you can still see ahead")

    private val t: Map<String, List<String>> get() = mapOf(
        "nl" to listOf("Wegweergave van dichtbij", "Houdt de kaart dicht achter je met de rijstrookmarkeringen zichtbaar, niet alleen bij kruispunten. Op snelwegsnelheid zoomt hij iets uit, zodat je nog vooruit ziet"),
        "de" to listOf("Nahe Straßenansicht", "Hält die Karte nah hinter dir, mit sichtbaren Fahrstreifenmarkierungen, nicht nur an Kreuzungen. Bei Autobahntempo zoomt sie etwas heraus, damit du noch nach vorn siehst"),
        "fr" to listOf("Vue rapprochée de la route", "Garde la carte près de vous avec les marquages des voies visibles, pas seulement aux carrefours. Elle s'éloigne un peu à vitesse d'autoroute pour voir devant"),
        "es" to listOf("Vista cercana de la carretera", "Mantiene el mapa cerca detrás de usted con las marcas de los carriles visibles, no solo en los cruces. Se aleja un poco a velocidad de autopista para ver más adelante"),
        "esar" to listOf("Vista cercana de la ruta", "Mantiene el mapa cerca detrás tuyo con las marcas de los carriles visibles, no solo en los cruces. Se aleja un poco a velocidad de autopista para ver más adelante"),
        "esmx" to listOf("Vista cercana de la carretera", "Mantiene el mapa cerca detrás de ti con las marcas de los carriles visibles, no solo en los cruces. Se aleja un poco a velocidad de autopista para ver más adelante"),
        "it" to listOf("Vista ravvicinata della strada", "Tiene la mappa vicino dietro di te con le segnaletiche delle corsie visibili, non solo agli incroci. A velocità da autostrada si allontana un po' per vedere davanti"),
        "pt" to listOf("Vista próxima da estrada", "Mantém o mapa perto, atrás de si, com as marcações das faixas visíveis, e não só nos cruzamentos. A velocidade de autoestrada afasta-se um pouco para ver mais à frente"),
        "ptbr" to listOf("Visão próxima da estrada", "Mantém o mapa perto, atrás de você, com as marcações das faixas visíveis, e não só nos cruzamentos. Em velocidade de rodovia, afasta um pouco para ver mais à frente"),
        "pl" to listOf("Widok drogi z bliska", "Trzyma mapę blisko za tobą z widocznymi oznaczeniami pasów, nie tylko na skrzyżowaniach. Przy prędkości autostradowej lekko się oddala, byś widział, co przed tobą"),
        "th" to listOf("มุมมองถนนระยะใกล้", "คงแผนที่ให้ใกล้ด้านหลังคุณและเห็นเส้นแบ่งช่องจราจร ไม่ใช่เฉพาะที่ทางแยก จะถอยออกเล็กน้อยเมื่อใช้ความเร็วทางด่วนเพื่อให้เห็นข้างหน้า"),
        "ja" to listOf("近い道路ビュー", "交差点だけでなく常に、車線の区画線が見える近さで地図を保ちます。高速道路の速度では少し引いて、先が見えるようにします"),
        "id" to listOf("Tampilan jalan dekat", "Menjaga peta tetap dekat di belakang Anda dengan marka lajur terlihat, bukan hanya di persimpangan. Pada kecepatan jalan tol peta menjauh sedikit agar Anda tetap melihat ke depan"),
        "bg" to listOf("Близък изглед на пътя", "Държи картата близо зад теб с видими маркировки на лентите, не само при кръстовища. При скорост на магистрала се отдалечава малко, за да виждаш напред"),
        "sl" to listOf("Bližnji pogled na cesto", "Drži zemljevid blizu za vami z vidnimi označbami pasov, ne le pri križiščih. Pri hitrosti avtoceste se malo oddalji, da vidite naprej"),
        "ro" to listOf("Vedere apropiată a drumului", "Ține harta aproape în spatele tău, cu marcajele benzilor vizibile, nu doar la intersecții. La viteză de autostradă se depărtează puțin ca să vezi înainte"),
        "eu" to listOf("Errepidearen ikuspegi hurbila", "Mapa zure atzean gertu mantentzen du, errei-markak ikusgai, ez bakarrik bidegurutzeetan. Autobidearen abiaduran pixka bat urruntzen da aurrera ikusteko"),
        "zh" to listOf("近距離道路視圖", "讓地圖貼近你身後並顯示車道標線，不只在路口。高速行駛時會稍微拉遠，讓你看到前方"),
        "zhhk" to listOf("近距離道路視圖", "令地圖貼近你後面，顯示車道線，唔止喺路口。高速行駛時會稍為拉遠，等你睇到前面"),
        "zhs" to listOf("近距离道路视图", "让地图贴近你身后并显示车道标线，不只在路口。高速行驶时会稍微拉远，让你看到前方"),
        "el" to listOf("Κοντινή προβολή δρόμου", "Κρατά τον χάρτη κοντά πίσω σας με ορατές τις διαγραμμίσεις λωρίδων, όχι μόνο στους κόμβους. Σε ταχύτητα αυτοκινητοδρόμου απομακρύνεται λίγο για να βλέπετε μπροστά"),
        "cs" to listOf("Blízký pohled na silnici", "Drží mapu těsně za vámi s viditelným značením pruhů, nejen na křižovatkách. Při dálniční rychlosti se trochu oddálí, abyste viděli dopředu"),
        "fi" to listOf("Lähellä oleva tienäkymä", "Pitää kartan lähellä takanasi kaistamerkinnät näkyvissä, ei vain risteyksissä. Moottoritienopeudella se loitontaa hieman, jotta näet eteenpäin"),
        "sk" to listOf("Blízky pohľad na cestu", "Drží mapu tesne za vami s viditeľným značením pruhov, nielen na križovatkách. Pri diaľničnej rýchlosti sa trochu oddiali, aby ste videli dopredu"),
        "da" to listOf("Tæt vejvisning", "Holder kortet tæt bag dig med vejstriber synlige, ikke kun ved kryds. Ved motorvejsfart zoomer det lidt ud, så du kan se fremad"),
        "hr" to listOf("Blizak prikaz ceste", "Drži kartu blizu iza vas s vidljivim oznakama traka, ne samo na raskrižjima. Pri brzini autoceste malo se udalji da vidite naprijed"),
        "bs" to listOf("Blizak prikaz puta", "Drži mapu blizu iza vas s vidljivim oznakama traka, ne samo na raskrsnicama. Pri brzini autoputa malo se udalji da vidite naprijed"),
        "sr" to listOf("Приказ пута изблиза", "Држи мапу близу иза вас са видљивим ознакама трака, не само на раскрсницама. При брзини ауто-пута мало се удаљи да видите напред"),
        "ms" to listOf("Pandangan jalan dekat", "Memastikan peta dekat di belakang anda dengan penanda lorong kelihatan, bukan hanya di persimpangan. Pada kelajuan lebuh raya ia menjauh sedikit supaya anda dapat melihat ke hadapan"),
        "hu" to listOf("Közeli útnézet", "A térképet közel tartja mögötted, látható sávjelölésekkel, nem csak kereszteződéseknél. Autópálya-sebességnél kicsit kijjebb megy, hogy lásd, mi van előtted"),
        "tr" to listOf("Yakın yol görünümü", "Haritayı şeritlerin işaretleri görünecek şekilde arkanızda yakın tutar, yalnızca kavşaklarda değil. Otoyol hızında önünüzü görebilmeniz için biraz uzaklaşır"),
        "ar" to listOf("عرض الطريق القريب", "يُبقي الخريطة قريبة خلفك مع ظهور علامات المسارات، وليس عند التقاطعات فقط. عند سرعة الطرق السريعة تبتعد قليلًا لترى ما أمامك"),
        "he" to listOf("תצוגת כביש מקרוב", "שומר על המפה קרובה מאחוריך עם סימוני הנתיבים גלויים, לא רק בצמתים. במהירות כביש מהיר היא מתרחקת מעט כדי שתראה קדימה"),
        "ur" to listOf("سڑک کا قریبی منظر", "نقشہ کو آپ کے پیچھے قریب رکھتا ہے اور لین کے نشانات نظر آتے ہیں، صرف چوراہوں پر نہیں۔ موٹروے کی رفتار پر تھوڑا پیچھے ہٹ جاتا ہے تاکہ آپ آگے دیکھ سکیں"),
        "sv" to listOf("Nära vägvy", "Håller kartan nära bakom dig med filmarkeringarna synliga, inte bara vid korsningar. Vid motorvägsfart zoomar den ut lite så att du ser framåt"),
        "kn" to listOf("ಹತ್ತಿರದ ರಸ್ತೆ ನೋಟ", "ಛೇದಕಗಳಲ್ಲಿ ಮಾತ್ರವಲ್ಲದೆ ಯಾವಾಗಲೂ ಲೇನ್ ಗುರುತುಗಳು ಕಾಣುವಂತೆ ನಕ್ಷೆಯನ್ನು ನಿಮ್ಮ ಹಿಂದೆ ಹತ್ತಿರ ಇಡುತ್ತದೆ. ಹೆದ್ದಾರಿ ವೇಗದಲ್ಲಿ ಮುಂದೆ ಕಾಣಲು ಸ್ವಲ್ಪ ದೂರ ಸರಿಯುತ್ತದೆ"),
        "mr" to listOf("जवळचे रस्ता दृश्य", "फक्त चौकातच नव्हे तर नेहमी लेन खुणा दिसतील अशा प्रकारे नकाशा तुमच्या मागे जवळ ठेवते. महामार्गाच्या वेगात पुढचे दिसण्यासाठी थोडे दूर जाते"),
        "nb" to listOf("Nær veivisning", "Holder kartet tett bak deg med kjørefeltmarkeringene synlige, ikke bare i kryss. Ved motorveifart zoomer det litt ut slik at du ser fremover"),
        "ru" to listOf("Крупный вид дороги", "Держит карту близко за вами с видимой разметкой полос, а не только на перекрёстках. На скорости трассы немного отдаляется, чтобы было видно вперёд"),
        "uk" to listOf("Близький вид дороги", "Тримає мапу близько за вами з видимою розміткою смуг, а не лише на перехрестях. На швидкості траси трохи віддаляється, щоб було видно вперед"),
        "vi" to listOf("Xem đường ở gần", "Giữ bản đồ sát phía sau bạn với vạch kẻ làn đường luôn hiện, không chỉ ở ngã tư. Ở tốc độ đường cao tốc, bản đồ lùi ra một chút để bạn nhìn thấy phía trước"),
        "ml" to listOf("അടുത്ത റോഡ് കാഴ്ച", "ജങ്ഷനുകളിൽ മാത്രമല്ല, എപ്പോഴും ലെയ്ൻ അടയാളങ്ങൾ കാണുന്ന വിധം മാപ്പ് നിങ്ങളുടെ പിന്നിൽ അടുത്ത് നിർത്തുന്നു. ഹൈവേ വേഗതയിൽ മുന്നോട്ട് കാണാൻ അൽപ്പം പിന്നോട്ട് മാറും"),
        "ta" to listOf("அருகிலான சாலை காட்சி", "சந்திப்புகளில் மட்டுமல்லாமல் எப்போதும் பாதைக் குறிகள் தெரியும்படி வரைபடத்தை உங்களுக்குப் பின்னால் அருகில் வைத்திருக்கும். நெடுஞ்சாலை வேகத்தில் முன்னால் பார்க்க சற்று விலகும்"),
        "te" to listOf("దగ్గరి రోడ్డు వీక్షణ", "కూడళ్లలోనే కాకుండా ఎల్లప్పుడూ లేన్ గుర్తులు కనిపించేలా మ్యాప్‌ను మీ వెనుక దగ్గరగా ఉంచుతుంది. హైవే వేగంలో ముందు కనిపించేందుకు కొంచెం దూరం జరుగుతుంది"),
        "ko" to listOf("가까운 도로 보기", "교차로뿐 아니라 항상 차선 표시가 보이도록 지도를 가까이 유지합니다. 고속도로 속도에서는 앞이 보이도록 조금 멀어집니다"),
        "ca" to listOf("Vista propera de la carretera", "Manté el mapa a prop darrere teu amb les marques dels carrils visibles, no només als encreuaments. A velocitat d'autopista s'allunya una mica per veure més endavant"),
        "mk" to listOf("Близок поглед на патот", "Ја држи мапата близу зад вас со видливи ознаки на лентите, не само на раскрсниците. При брзина на автопат малку се оддалечува за да гледате напред"),
    )

    fun rows(code: String): List<Pair<String, String>> {
        val x = t[code] ?: return emptyList()
        return en.zip(x)
    }
}
