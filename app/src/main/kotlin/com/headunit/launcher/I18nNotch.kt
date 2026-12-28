package com.headunit.launcher

/** The words for Settings › "Keep clear of the camera when sideways" (#766). */
internal object I18nNotch {
    private val KEYS = listOf("Keep clear of the camera when sideways", "Turn off to let the buttons and cards use the edge where the camera is. It may cover part of one")

    fun rows(code: String): List<Pair<String, String>> = WORDS[code]?.let { KEYS.zip(it) }.orEmpty()

    private val WORDS = mapOf(
        "nl" to listOf("Camera vrijhouden in liggende stand", "Zet uit om knoppen en kaarten tot aan de rand met de camera te laten komen. De camera kan dan een deel ervan bedekken"),
        "de" to listOf("Im Querformat die Kamera freihalten", "Ausschalten, damit Knöpfe und Karten auch den Rand mit der Kamera nutzen. Sie kann dann einen Teil davon verdecken"),
        "fr" to listOf("Dégager la caméra en mode paysage", "Désactivez pour que les boutons et les cartes utilisent le bord où se trouve la caméra. Elle peut alors en masquer une partie"),
        "es" to listOf("Dejar libre la cámara en horizontal", "Desactívalo para que los botones y las tarjetas usen el borde donde está la cámara. Puede tapar parte de alguno"),
        "esar" to listOf("Dejar libre la cámara en horizontal", "Desactivalo para que los botones y las tarjetas usen el borde donde está la cámara. Puede tapar parte de alguno"),
        "esmx" to listOf("Dejar libre la cámara en horizontal", "Desactívalo para que los botones y las tarjetas usen el borde donde está la cámara. Puede tapar parte de alguno"),
        "it" to listOf("Lascia libera la fotocamera in orizzontale", "Disattiva per far usare a pulsanti e riquadri il bordo dove si trova la fotocamera. Potrebbe coprirne una parte"),
        "pt" to listOf("Deixar a câmara livre na horizontal", "Desligue para os botões e cartões usarem a margem onde está a câmara. Esta pode tapar parte de um deles"),
        "ptbr" to listOf("Deixar a câmera livre na horizontal", "Desative para que os botões e cartões usem a borda onde fica a câmera. Ela pode cobrir parte de um deles"),
        "pl" to listOf("Omijaj aparat w poziomie", "Wyłącz, aby przyciski i karty sięgały do krawędzi z aparatem. Może on częściowo je zasłaniać"),
        "th" to listOf("เว้นพื้นที่กล้องเมื่อใช้แนวนอน", "ปิดเพื่อให้ปุ่มและการ์ดใช้ขอบจอด้านที่มีกล้องได้ กล้องอาจบังบางส่วน"),
        "ja" to listOf("横向きではカメラを避ける", "オフにすると、ボタンやカードがカメラのある端まで使えます。一部がカメラに隠れることがあります"),
        "id" to listOf("Hindari kamera saat posisi mendatar", "Matikan agar tombol dan kartu memakai tepi tempat kamera berada. Kamera mungkin menutupi sebagiannya"),
        "bg" to listOf("Без закриване от камерата в хоризонтално положение", "Изключете, за да ползват бутоните и картите и края с камерата. Тя може да закрие част от тях"),
        "sl" to listOf("V ležečem položaju se izogni kameri", "Izklopi, da gumbi in kartice uporabijo rob s kamero. Ta lahko prekrije del katerega"),
        "ro" to listOf("Lasă camera liberă în modul peisaj", "Dezactivează ca butoanele și cardurile să folosească marginea cu camera. Aceasta poate acoperi o parte din ele"),
        "eu" to listOf("Utzi kamera libre horizontalean", "Desaktibatu botoiek eta txartelek kamera dagoen ertza erabil dezaten. Kamerak haietako baten zati bat estal dezake"),
        "zh" to listOf("橫向時避開相機鏡頭", "關閉後，按鈕和卡片可使用有鏡頭的一邊，鏡頭可能會遮住部分內容"),
        "zhhk" to listOf("橫向時避開相機鏡頭", "關閉後，按鈕和卡片可使用有鏡頭的一邊，鏡頭可能會遮住部分內容"),
        "zhs" to listOf("横屏时避开摄像头", "关闭后，按钮和卡片可使用有摄像头的一侧，摄像头可能会遮住部分内容"),
        "el" to listOf("Να μένει ελεύθερη η κάμερα σε οριζόντια θέση", "Απενεργοποιήστε το για να χρησιμοποιούν τα κουμπιά και οι κάρτες την άκρη με την κάμερα. Μπορεί να καλύψει μέρος τους"),
        "cs" to listOf("Na šířku nechat kameru volnou", "Vypněte, aby tlačítka a karty využily i okraj s kamerou. Může část z nich zakrýt"),
        "fi" to listOf("Väistä kameraa vaaka-asennossa", "Poista käytöstä, niin painikkeet ja kortit käyttävät myös kameran puoleista reunaa. Kamera voi peittää osan niistä"),
        "sk" to listOf("Na šírku nechať kameru voľnú", "Vypnite, aby tlačidlá a karty využili aj okraj s kamerou. Môže časť z nich zakryť"),
        "da" to listOf("Hold kameraet fri på tværs", "Slå fra, så knapper og kort bruger kanten med kameraet. Det kan dække en del af dem"),
        "hr" to listOf("U vodoravnom položaju zaobiđi kameru", "Isključi da gumbi i kartice koriste rub s kamerom. Ona može prekriti dio njih"),
        "bs" to listOf("U vodoravnom položaju zaobiđi kameru", "Isključi da dugmad i kartice koriste rub s kamerom. Ona može prekriti dio njih"),
        "sr" to listOf("U vodoravnom položaju zaobiđi kameru", "Isključi da dugmad i kartice koriste ivicu s kamerom. Ona može da prekrije deo njih"),
        "ms" to listOf("Elakkan kamera dalam mod melintang", "Matikan supaya butang dan kad menggunakan tepi tempat kamera berada. Kamera mungkin menutup sebahagiannya"),
        "hu" to listOf("Fekvő helyzetben a kamera maradjon szabadon", "Kapcsold ki, hogy a gombok és kártyák a kamera felőli szélt is használják. A kamera eltakarhat belőlük egy részt"),
        "tr" to listOf("Yatayken kameranın çevresini boş bırak", "Kapatırsan düğmeler ve kartlar kameranın olduğu kenarı da kullanır. Kamera bir kısmını örtebilir"),
        "ar" to listOf("إبقاء الكاميرا خالية في الوضع الأفقي", "أوقف التشغيل لتستخدم الأزرار والبطاقات الحافة التي فيها الكاميرا. قد تغطي جزءًا منها"),
        "he" to listOf("להשאיר את המצלמה פנויה כשהמסך לרוחב", "כבו כדי שהכפתורים והכרטיסים ישתמשו גם בקצה שבו המצלמה. היא עשויה להסתיר חלק מהם"),
        "ur" to listOf("آڑی حالت میں کیمرے کی جگہ خالی رکھیں", "بند کریں تاکہ بٹن اور کارڈ کیمرے والے کنارے تک جا سکیں۔ کیمرا ان کا کچھ حصہ ڈھانپ سکتا ہے"),
        "sv" to listOf("Håll kameran fri i liggande läge", "Stäng av så att knappar och kort använder kanten där kameran sitter. Den kan täcka en del av dem"),
        "kn" to listOf("ಅಡ್ಡಲಾಗಿರುವಾಗ ಕ್ಯಾಮೆರಾ ಜಾಗವನ್ನು ಬಿಡಿ", "ಬಟನ್‌ಗಳು ಮತ್ತು ಕಾರ್ಡ್‌ಗಳು ಕ್ಯಾಮೆರಾ ಇರುವ ಅಂಚನ್ನು ಬಳಸಲು ಆಫ್ ಮಾಡಿ. ಅದು ಅವುಗಳ ಕೆಲವು ಭಾಗವನ್ನು ಮರೆಮಾಡಬಹುದು"),
        "mr" to listOf("आडव्या स्थितीत कॅमेऱ्याची जागा मोकळी ठेवा", "बटणे आणि कार्डे कॅमेरा असलेल्या कडेचा वापर करू देण्यासाठी बंद करा. तो त्यांचा काही भाग झाकू शकतो"),
        "nb" to listOf("Hold kameraet fritt i liggende visning", "Slå av for å la knapper og kort bruke kanten der kameraet er. Det kan dekke en del av dem"),
        "ru" to listOf("Не заезжать на камеру в горизонтальном положении", "Отключите, чтобы кнопки и карточки занимали и край с камерой. Она может закрывать часть из них"),
        "uk" to listOf("Не заходити на камеру в горизонтальному положенні", "Вимкніть, щоб кнопки й картки займали і край із камерою. Вона може закривати частину з них"),
        "vi" to listOf("Chừa chỗ cho camera khi xoay ngang", "Tắt để các nút và thẻ dùng cả mép có camera. Camera có thể che một phần"),
        "ml" to listOf("തിരശ്ചീനമായിരിക്കുമ്പോൾ ക്യാമറയ്ക്ക് ഇടം വിടുക", "ബട്ടണുകളും കാർഡുകളും ക്യാമറയുള്ള അരിക് ഉപയോഗിക്കാൻ ഓഫാക്കുക. ക്യാമറ അവയുടെ ഒരു ഭാഗം മറച്ചേക്കാം"),
        "ta" to listOf("கிடைமட்டத்தில் கேமராவிற்கு இடம் விடு", "பொத்தான்களும் அட்டைகளும் கேமரா உள்ள ஓரத்தையும் பயன்படுத்த இதை அணைக்கவும். கேமரா அவற்றின் ஒரு பகுதியை மறைக்கலாம்"),
        "te" to listOf("అడ్డంగా ఉన్నప్పుడు కెమెరాకు చోటు వదలండి", "బటన్లు, కార్డులు కెమెరా ఉన్న అంచును వాడుకోవడానికి ఆఫ్ చేయండి. కెమెరా వాటిలో కొంత భాగాన్ని కప్పవచ్చు"),
        "ko" to listOf("가로 화면에서 카메라 영역 비우기", "끄면 버튼과 카드가 카메라가 있는 가장자리까지 사용합니다. 카메라에 일부가 가려질 수 있습니다"),
        "ca" to listOf("Deixar lliure la càmera en horitzontal", "Desactiva-ho perquè els botons i les targetes facin servir la vora on hi ha la càmera. Pot tapar-ne una part"),
        "mk" to listOf("Ослободи ја камерата во хоризонтална положба", "Исклучете за копчињата и картичките да го користат и работ со камерата. Таа може да покрие дел од нив"),
        "sq" to listOf("Lëre kamerën të lirë në pozicion horizontal", "Çaktivizoje që butonat dhe kartat të përdorin edhe anën ku është kamera. Ajo mund të mbulojë një pjesë të tyre"),
    )
}
