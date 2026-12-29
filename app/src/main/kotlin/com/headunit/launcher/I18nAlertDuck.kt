package com.headunit.launcher

/** Settings › Sound & voice › Lower the music for alerts. */
internal object I18nAlertDuck {
    private val en = listOf(
        "Lower the music for alerts",
        "Off plays the beeps and spoken alerts (such as speed cameras and speed limits) over your music without turning it down. Spoken directions still lower the music",
        "Off plays the beeps and spoken alerts over your music without turning it down",
    )
    private val t = mapOf(
        "nl" to listOf(
            "Muziek zachter zetten voor meldingen",
            "Uit speelt de piepjes en gesproken meldingen (zoals flitsers en snelheidslimieten) over je muziek zonder die zachter te zetten. Gesproken aanwijzingen zetten de muziek nog steeds zachter",
            "Uit speelt de piepjes en gesproken meldingen over je muziek zonder die zachter te zetten",
        ),
        "de" to listOf(
            "Musik für Hinweise leiser stellen",
            "Aus spielt die Töne und gesprochenen Hinweise (z. B. Blitzer und Tempolimits) über der Musik, ohne sie leiser zu stellen. Sprachansagen stellen die Musik weiterhin leiser",
            "Aus spielt die Töne und gesprochenen Hinweise über der Musik, ohne sie leiser zu stellen",
        ),
        "fr" to listOf(
            "Baisser la musique pour les alertes",
            "Désactivé joue les bips et les alertes vocales (comme les radars et limitations) par-dessus la musique sans la baisser. Le guidage vocal baisse toujours la musique",
            "Désactivé joue les bips et les alertes vocales par-dessus la musique sans la baisser",
        ),
        "es" to listOf(
            "Bajar la música para las alertas",
            "Desactivado reproduce los pitidos y avisos por voz (como radares y límites de velocidad) sobre la música sin bajarla. Las indicaciones por voz siguen bajando la música",
            "Desactivado reproduce los pitidos y avisos por voz sobre la música sin bajarla",
        ),
        "esar" to listOf(
            "Bajar la música para las alertas",
            "Desactivado reproduce los pitidos y avisos por voz (como radares y límites de velocidad) sobre la música sin bajarla. Las indicaciones por voz siguen bajando la música",
            "Desactivado reproduce los pitidos y avisos por voz sobre la música sin bajarla",
        ),
        "esmx" to listOf(
            "Bajar la música para las alertas",
            "Desactivado reproduce los pitidos y avisos por voz (como radares y límites de velocidad) sobre la música sin bajarla. Las indicaciones por voz siguen bajando la música",
            "Desactivado reproduce los pitidos y avisos por voz sobre la música sin bajarla",
        ),
        "it" to listOf(
            "Abbassa la musica per gli avvisi",
            "Disattivato riproduce i segnali acustici e gli avvisi vocali (come autovelox e limiti di velocità) sopra la musica senza abbassarla. Le indicazioni vocali abbassano comunque la musica",
            "Disattivato riproduce i segnali acustici e gli avvisi vocali sopra la musica senza abbassarla",
        ),
        "pt" to listOf(
            "Baixar a música para alertas",
            "Desligado reproduz os sinais e alertas de voz (como radares e limites de velocidade) por cima da música sem a baixar. As indicações de voz continuam a baixar a música",
            "Desligado reproduz os sinais e alertas de voz por cima da música sem a baixar",
        ),
        "ptbr" to listOf(
            "Abaixar a música para alertas",
            "Desativado reproduz os bipes e alertas por voz (como radares e limites de velocidade) por cima da música sem abaixá-la. As instruções por voz continuam abaixando a música",
            "Desativado reproduz os bipes e alertas por voz por cima da música sem abaixá-la",
        ),
        "pl" to listOf(
            "Ścisz muzykę dla alertów",
            "Wyłączone odtwarza sygnały i komunikaty głosowe (np. fotoradary i ograniczenia prędkości) na tle muzyki bez jej ściszania. Wskazówki głosowe nadal ściszają muzykę",
            "Wyłączone odtwarza sygnały i komunikaty głosowe na tle muzyki bez jej ściszania",
        ),
        "th" to listOf(
            "ลดเสียงเพลงเมื่อมีเสียงแจ้งเตือน",
            "เมื่อปิด จะเล่นเสียงบี๊บและเสียงแจ้งเตือน (เช่น กล้องจับความเร็วและจำกัดความเร็ว) ทับเพลงโดยไม่ลดเสียงเพลง เสียงนำทางยังคงลดเสียงเพลงตามปกติ",
            "เมื่อปิด จะเล่นเสียงบี๊บและเสียงแจ้งเตือนทับเพลงโดยไม่ลดเสียงเพลง",
        ),
        "ja" to listOf(
            "警告時に音楽の音量を下げる",
            "オフにすると、ビープ音や音声の警告（速度違反カメラや制限速度など）を音楽の音量を下げずに重ねて再生します。ルート案内では引き続き音楽の音量を下げます",
            "オフにすると、ビープ音や音声の警告を音楽の音量を下げずに再生します",
        ),
        "id" to listOf(
            "Kecilkan musik untuk peringatan",
            "Nonaktif memutar bunyi bip dan peringatan suara (seperti kamera kecepatan dan batas kecepatan) di atas musik tanpa mengecilkannya. Petunjuk suara tetap mengecilkan musik",
            "Nonaktif memutar bunyi bip dan peringatan suara di atas musik tanpa mengecilkannya",
        ),
        "bg" to listOf(
            "Намаляване на музиката за сигнали",
            "Изключено възпроизвежда звуковите и гласовите сигнали (като камери и ограничения на скоростта) върху музиката, без да я намалява. Гласовите указания все още намаляват музиката",
            "Изключено възпроизвежда звуковите и гласовите сигнали върху музиката, без да я намалява",
        ),
        "sl" to listOf(
            "Znižaj glasbo ob opozorilih",
            "Izklopljeno predvaja piske in glasovna opozorila (kot so radarji in omejitve hitrosti) prek glasbe, ne da bi jo znižalo. Glasovna navodila še vedno znižajo glasbo",
            "Izklopljeno predvaja piske in glasovna opozorila prek glasbe, ne da bi jo znižalo",
        ),
        "ro" to listOf(
            "Redu muzica pentru alerte",
            "Dezactivat redă bipurile și alertele vocale (precum radarele și limitele de viteză) peste muzică fără să o reducă. Indicațiile vocale reduc în continuare muzica",
            "Dezactivat redă bipurile și alertele vocale peste muzică fără să o reducă",
        ),
        "eu" to listOf(
            "Jaitsi musika alertetarako",
            "Desaktibatuta, bipak eta ahots-alertak (radarrak eta abiadura-mugak, adibidez) musikaren gainean erreproduzitzen dira hura jaitsi gabe. Ahots-argibideek musika jaisten jarraitzen dute",
            "Desaktibatuta, bipak eta ahots-alertak musikaren gainean erreproduzitzen dira hura jaitsi gabe",
        ),
        "zh" to listOf(
            "提示音與警示時降低音樂音量",
            "關閉後，提示音和語音警示（如測速照相與速限）會直接疊在音樂上播放，不會降低音樂音量。語音導航仍會降低音樂音量",
            "關閉後，提示音和語音警示會直接播放，不會降低音樂音量",
        ),
        "zhhk" to listOf(
            "提示音與警示時降低音樂音量",
            "關閉後，提示音和語音警示（如測速照相與速限）會直接疊在音樂上播放，不會降低音樂音量。語音導航仍會降低音樂音量",
            "關閉後，提示音和語音警示會直接播放，不會降低音樂音量",
        ),
        "zhs" to listOf(
            "提示音和警示时降低音乐音量",
            "关闭后，提示音和语音警示（如测速摄像头和限速）会直接叠加在音乐上播放，不会降低音乐音量。语音导航仍会降低音乐音量",
            "关闭后，提示音和语音警示会直接播放，不会降低音乐音量",
        ),
        "el" to listOf(
            "Χαμήλωμα μουσικής για ειδοποιήσεις",
            "Απενεργοποιημένο: οι ήχοι και οι φωνητικές ειδοποιήσεις (όπως κάμερες και όρια ταχύτητας) παίζουν πάνω από τη μουσική χωρίς να τη χαμηλώνουν. Οι φωνητικές οδηγίες εξακολουθούν να χαμηλώνουν τη μουσική",
            "Απενεργοποιημένο: οι ήχοι και οι φωνητικές ειδοποιήσεις παίζουν πάνω από τη μουσική χωρίς να τη χαμηλώνουν",
        ),
        "cs" to listOf(
            "Ztišit hudbu pro upozornění",
            "Vypnuto přehrává pípnutí a hlasová upozornění (jako radary a rychlostní limity) přes hudbu bez jejího ztišení. Hlasová navigace hudbu stále ztišuje",
            "Vypnuto přehrává pípnutí a hlasová upozornění přes hudbu bez jejího ztišení",
        ),
        "fi" to listOf(
            "Hiljennä musiikkia varoitusten ajaksi",
            "Pois päältä toistaa äänimerkit ja puhutut varoitukset (kuten nopeuskamerat ja rajoitukset) musiikin päällä hiljentämättä sitä. Puhutut opasteet hiljentävät musiikkia edelleen",
            "Pois päältä toistaa äänimerkit ja puhutut varoitukset musiikin päällä hiljentämättä sitä",
        ),
        "sk" to listOf(
            "Stíšiť hudbu pre upozornenia",
            "Vypnuté prehráva pípnutia a hlasové upozornenia (ako radary a rýchlostné limity) cez hudbu bez jej stíšenia. Hlasové pokyny hudbu naďalej stišujú",
            "Vypnuté prehráva pípnutia a hlasové upozornenia cez hudbu bez jej stíšenia",
        ),
        "da" to listOf(
            "Sænk musikken ved advarsler",
            "Fra afspiller bip og talte advarsler (som fartkameraer og fartgrænser) oven på musikken uden at sænke den. Talte vejvisninger sænker stadig musikken",
            "Fra afspiller bip og talte advarsler oven på musikken uden at sænke den",
        ),
        "hr" to listOf(
            "Stišaj glazbu za upozorenja",
            "Isključeno reproducira zvučne signale i glasovna upozorenja (kao kamere i ograničenja brzine) preko glazbe bez stišavanja. Glasovne upute i dalje stišavaju glazbu",
            "Isključeno reproducira zvučne signale i glasovna upozorenja preko glazbe bez stišavanja",
        ),
        "bs" to listOf(
            "Stišaj muziku za upozorenja",
            "Isključeno reprodukuje zvučne signale i glasovna upozorenja (kao kamere i ograničenja brzine) preko muzike bez stišavanja. Glasovne upute i dalje stišavaju muziku",
            "Isključeno reprodukuje zvučne signale i glasovna upozorenja preko muzike bez stišavanja",
        ),
        "sr" to listOf(
            "Stišaj muziku za upozorenja",
            "Isključeno reprodukuje zvučne signale i glasovna upozorenja (kao kamere i ograničenja brzine) preko muzike bez stišavanja. Glasovna uputstva i dalje stišavaju muziku",
            "Isključeno reprodukuje zvučne signale i glasovna upozorenja preko muzike bez stišavanja",
        ),
        "ms" to listOf(
            "Perlahankan muzik untuk amaran",
            "Dimatikan memainkan bunyi bip dan amaran suara (seperti kamera laju dan had laju) di atas muzik tanpa memperlahankannya. Arahan suara masih memperlahankan muzik",
            "Dimatikan memainkan bunyi bip dan amaran suara di atas muzik tanpa memperlahankannya",
        ),
        "hu" to listOf(
            "Zene lehalkítása figyelmeztetéseknél",
            "Kikapcsolva a csipogások és a hangos figyelmeztetések (például traffipaxok és sebességkorlátok) a zene lehalkítása nélkül szólalnak meg. A hangos útmutatás továbbra is lehalkítja a zenét",
            "Kikapcsolva a csipogások és a hangos figyelmeztetések a zene lehalkítása nélkül szólalnak meg",
        ),
        "tr" to listOf(
            "Uyarılar için müziği kıs",
            "Kapalıyken bip sesleri ve sesli uyarılar (hız kameraları ve hız sınırları gibi) müziği kısmadan müziğin üzerine çalar. Sesli yönlendirmeler müziği kısmaya devam eder",
            "Kapalıyken bip sesleri ve sesli uyarılar müziği kısmadan çalar",
        ),
        "ar" to listOf(
            "خفض الموسيقى عند التنبيهات",
            "عند الإيقاف، تُشغّل الصافرات والتنبيهات الصوتية (مثل كاميرات السرعة وحدود السرعة) فوق الموسيقى دون خفضها. تظل الإرشادات الصوتية تخفض الموسيقى",
            "عند الإيقاف، تُشغّل الصافرات والتنبيهات الصوتية فوق الموسيقى دون خفضها",
        ),
        "he" to listOf(
            "הנמך את המוזיקה להתרעות",
            "כבוי משמיע את הצפצופים וההתרעות הקוליות (כמו מצלמות מהירות והגבלות מהירות) מעל המוזיקה בלי להנמיך אותה. הוראות הניווט הקוליות עדיין מנמיכות את המוזיקה",
            "כבוי משמיע את הצפצופים וההתרעות הקוליות מעל המוזיקה בלי להנמיך אותה",
        ),
        "ur" to listOf(
            "الرٹس کے لیے موسیقی دھیمی کریں",
            "بند ہونے پر بیپ اور صوتی الرٹس (جیسے اسپیڈ کیمرے اور رفتار کی حد) موسیقی کو دھیما کیے بغیر چلتے ہیں۔ صوتی رہنمائی پھر بھی موسیقی دھیمی کرتی ہے",
            "بند ہونے پر بیپ اور صوتی الرٹس موسیقی کو دھیما کیے بغیر چلتے ہیں",
        ),
        "sv" to listOf(
            "Sänk musiken för varningar",
            "Av spelar pip och talade varningar (som fartkameror och hastighetsgränser) över musiken utan att sänka den. Talade anvisningar sänker fortfarande musiken",
            "Av spelar pip och talade varningar över musiken utan att sänka den",
        ),
        "kn" to listOf(
            "ಎಚ್ಚರಿಕೆಗಳಿಗೆ ಸಂಗೀತ ಕಡಿಮೆ ಮಾಡಿ",
            "ಆಫ್ ಮಾಡಿದಾಗ ಬೀಪ್‌ಗಳು ಮತ್ತು ಧ್ವನಿ ಎಚ್ಚರಿಕೆಗಳು (ವೇಗದ ಕ್ಯಾಮೆರಾಗಳು ಮತ್ತು ವೇಗದ ಮಿತಿಗಳಂತಹವು) ಸಂಗೀತವನ್ನು ಕಡಿಮೆ ಮಾಡದೆ ಕೇಳಿಸುತ್ತವೆ. ಮಾರ್ಗದರ್ಶನದ ಧ್ವನಿ ಇನ್ನೂ ಸಂಗೀತವನ್ನು ಕಡಿಮೆ ಮಾಡುತ್ತದೆ",
            "ಆಫ್ ಮಾಡಿದಾಗ ಬೀಪ್‌ಗಳು ಮತ್ತು ಧ್ವನಿ ಎಚ್ಚರಿಕೆಗಳು ಸಂಗೀತವನ್ನು ಕಡಿಮೆ ಮಾಡದೆ ಕೇಳಿಸುತ್ತವೆ",
        ),
        "mr" to listOf(
            "इशाऱ्यांसाठी संगीत कमी करा",
            "बंद असल्यास बीप आणि बोललेले इशारे (जसे वेग कॅमेरे आणि वेगमर्यादा) संगीत कमी न करता त्यावर वाजतात. बोललेल्या सूचना अजूनही संगीत कमी करतात",
            "बंद असल्यास बीप आणि बोललेले इशारे संगीत कमी न करता त्यावर वाजतात",
        ),
        "nb" to listOf(
            "Senk musikken for varsler",
            "Av spiller pip og talte varsler (som fotobokser og fartsgrenser) over musikken uten å senke den. Talte veivisninger senker fortsatt musikken",
            "Av spiller pip og talte varsler over musikken uten å senke den",
        ),
        "ru" to listOf(
            "Приглушать музыку для предупреждений",
            "Если выключено, сигналы и голосовые предупреждения (например, о камерах и ограничениях скорости) звучат поверх музыки без её приглушения. Голосовые подсказки по-прежнему приглушают музыку",
            "Если выключено, сигналы и голосовые предупреждения звучат поверх музыки без приглушения",
        ),
        "uk" to listOf(
            "Приглушувати музику для попереджень",
            "Якщо вимкнено, сигнали та голосові попередження (як-от камери й обмеження швидкості) лунають поверх музики без її приглушення. Голосові підказки й надалі приглушують музику",
            "Якщо вимкнено, сигнали та голосові попередження лунають поверх музики без приглушення",
        ),
        "vi" to listOf(
            "Giảm nhạc khi có cảnh báo",
            "Tắt sẽ phát tiếng bíp và cảnh báo giọng nói (như camera tốc độ và giới hạn tốc độ) đè lên nhạc mà không giảm âm lượng nhạc. Chỉ dẫn giọng nói vẫn giảm nhạc",
            "Tắt sẽ phát tiếng bíp và cảnh báo giọng nói đè lên nhạc mà không giảm âm lượng nhạc",
        ),
        "ml" to listOf(
            "അറിയിപ്പുകൾക്കായി സംഗീതം കുറയ്ക്കുക",
            "ഓഫാക്കിയാൽ ബീപ്പുകളും ശബ്ദ മുന്നറിയിപ്പുകളും (സ്പീഡ് ക്യാമറകളും വേഗപരിധികളും പോലുള്ളവ) സംഗീതം കുറയ്ക്കാതെ തന്നെ കേൾക്കും. വഴികാട്ടി ശബ്ദം സംഗീതം കുറയ്ക്കുന്നത് തുടരും",
            "ഓഫാക്കിയാൽ ബീപ്പുകളും ശബ്ദ മുന്നറിയിപ്പുകളും സംഗീതം കുറയ്ക്കാതെ തന്നെ കേൾക്കും",
        ),
        "ta" to listOf(
            "எச்சரிக்கைகளுக்கு இசையைக் குறை",
            "நிறுத்தினால், பீப் மற்றும் குரல் எச்சரிக்கைகள் (வேகக் கேமராக்கள், வேக வரம்புகள் போன்றவை) இசையைக் குறைக்காமல் ஒலிக்கும். குரல் வழிகாட்டல்கள் தொடர்ந்து இசையைக் குறைக்கும்",
            "நிறுத்தினால், பீப் மற்றும் குரல் எச்சரிக்கைகள் இசையைக் குறைக்காமல் ஒலிக்கும்",
        ),
        "te" to listOf(
            "హెచ్చరికలకు సంగీతాన్ని తగ్గించండి",
            "ఆఫ్ చేస్తే బీప్‌లు మరియు వాయిస్ హెచ్చరికలు (స్పీడ్ కెమెరాలు, వేగ పరిమితులు వంటివి) సంగీతాన్ని తగ్గించకుండానే వినిపిస్తాయి. వాయిస్ సూచనలు ఇంకా సంగీతాన్ని తగ్గిస్తాయి",
            "ఆఫ్ చేస్తే బీప్‌లు మరియు వాయిస్ హెచ్చరికలు సంగీతాన్ని తగ్గించకుండానే వినిపిస్తాయి",
        ),
        "ko" to listOf(
            "알림 시 음악 볼륨 낮추기",
            "끄면 경고음과 음성 알림(과속 단속 카메라, 제한 속도 등)을 음악 볼륨을 낮추지 않고 재생합니다. 음성 길 안내는 계속 음악 볼륨을 낮춥니다",
            "끄면 경고음과 음성 알림을 음악 볼륨을 낮추지 않고 재생합니다",
        ),
        "ca" to listOf(
            "Abaixa la música per a les alertes",
            "Desactivat reprodueix els xiulets i els avisos de veu (com radars i límits de velocitat) sobre la música sense abaixar-la. Les indicacions de veu continuen abaixant la música",
            "Desactivat reprodueix els xiulets i els avisos de veu sobre la música sense abaixar-la",
        ),
        "mk" to listOf(
            "Намали ја музиката за известувања",
            "Исклучено ги пушта звучните сигнали и гласовните известувања (како камери и ограничувања на брзина) преку музиката без да ја намали. Гласовните упатства сè уште ја намалуваат музиката",
            "Исклучено ги пушта звучните сигнали и гласовните известувања преку музиката без да ја намали",
        ),
        "sq" to listOf(
            "Ul muzikën për njoftimet",
            "Joaktiv i luan bipet dhe njoftimet zanore (si kamerat e shpejtësisë dhe kufijtë e shpejtësisë) mbi muzikë pa e ulur atë. Udhëzimet zanore vazhdojnë ta ulin muzikën",
            "Joaktiv i luan bipet dhe njoftimet zanore mbi muzikë pa e ulur atë",
        ),
    )

    fun rows(code: String): List<Pair<String, String>> = t[code]?.let { en.zip(it) } ?: emptyList()
}
