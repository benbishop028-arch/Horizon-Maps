package com.headunit.launcher

/** The switch that shows the MapLibre map on the main screen while you drive. Each language: the 2 strings of [en]. */
internal object I18nMapLibreDrive {
    private val en: List<String> = listOf(
        "Drive on the MapLibre map (test)",
        "Shows the MapLibre map on the main screen, with your route, arrow and destination. Off again when the app restarts",
    )

    private val t: Map<String, List<String>> get() = mapOf(
        "nl" to listOf("Rijden op de MapLibre-kaart (test)", "Toont de MapLibre-kaart op het hoofdscherm, met je route, pijl en bestemming. Weer uit als de app opnieuw start"),
        "de" to listOf("Mit der MapLibre-Karte fahren (Test)", "Zeigt die MapLibre-Karte auf dem Hauptbildschirm, mit Route, Pfeil und Ziel. Nach einem Neustart der App wieder aus"),
        "fr" to listOf("Conduire sur la carte MapLibre (test)", "Affiche la carte MapLibre sur l'écran principal, avec votre itinéraire, votre flèche et votre destination. Désactivé au redémarrage de l'app"),
        "es" to listOf("Conducir con el mapa MapLibre (prueba)", "Muestra el mapa MapLibre en la pantalla principal, con tu ruta, tu flecha y tu destino. Se desactiva al reiniciar la app"),
        "esar" to listOf("Manejar con el mapa MapLibre (prueba)", "Muestra el mapa MapLibre en la pantalla principal, con tu ruta, tu flecha y tu destino. Se desactiva al reiniciar la app"),
        "esmx" to listOf("Manejar con el mapa MapLibre (prueba)", "Muestra el mapa MapLibre en la pantalla principal, con tu ruta, tu flecha y tu destino. Se desactiva al reiniciar la app"),
        "it" to listOf("Guida sulla mappa MapLibre (test)", "Mostra la mappa MapLibre nella schermata principale, con percorso, freccia e destinazione. Si disattiva al riavvio dell'app"),
        "pt" to listOf("Conduzir no mapa MapLibre (teste)", "Mostra o mapa MapLibre no ecrã principal, com o seu percurso, seta e destino. Desliga-se quando a app reinicia"),
        "ptbr" to listOf("Dirigir no mapa MapLibre (teste)", "Mostra o mapa MapLibre na tela principal, com sua rota, seta e destino. Desliga quando o app reinicia"),
        "pl" to listOf("Jazda na mapie MapLibre (test)", "Pokazuje mapę MapLibre na ekranie głównym, z trasą, strzałką i celem. Wyłącza się po ponownym uruchomieniu aplikacji"),
        "th" to listOf("ขับด้วยแผนที่ MapLibre (ทดสอบ)", "แสดงแผนที่ MapLibre บนหน้าจอหลัก พร้อมเส้นทาง ลูกศร และจุดหมาย ปิดอีกครั้งเมื่อแอปเริ่มใหม่"),
        "ja" to listOf("MapLibre の地図で走行（テスト）", "メイン画面に MapLibre の地図を表示し、ルート、矢印、目的地も表示します。アプリを再起動するとオフに戻ります"),
        "id" to listOf("Berkendara di peta MapLibre (uji)", "Menampilkan peta MapLibre di layar utama, dengan rute, panah, dan tujuan Anda. Mati lagi saat aplikasi dimulai ulang"),
        "bg" to listOf("Шофиране с картата MapLibre (тест)", "Показва картата MapLibre на основния екран, с маршрута, стрелката и дестинацията. Изключва се отново при рестарт на приложението"),
        "sl" to listOf("Vožnja na zemljevidu MapLibre (preizkus)", "Prikaže zemljevid MapLibre na glavnem zaslonu, s potjo, puščico in ciljem. Ob ponovnem zagonu aplikacije se spet izklopi"),
        "ro" to listOf("Condu pe harta MapLibre (test)", "Afișează harta MapLibre pe ecranul principal, cu traseul, săgeata și destinația. Se oprește din nou la repornirea aplicației"),
        "eu" to listOf("Gidatu MapLibre maparekin (proba)", "MapLibre mapa pantaila nagusian erakusten du, zure ibilbidea, gezia eta helmuga barne. Aplikazioa berrabiaraztean desaktibatzen da"),
        "zh" to listOf("使用 MapLibre 地圖駕駛（測試）", "在主畫面顯示 MapLibre 地圖，並顯示你的路線、箭頭和目的地。應用程式重新啟動後會再次關閉"),
        "zhhk" to listOf("使用 MapLibre 地圖駕駛（測試）", "在主畫面顯示 MapLibre 地圖，並顯示你的路線、箭咀和目的地。程式重新啟動後會再次關閉"),
        "zhs" to listOf("使用 MapLibre 地图驾驶（测试）", "在主屏幕显示 MapLibre 地图，并显示你的路线、箭头和目的地。应用重新启动后会再次关闭"),
        "el" to listOf("Οδήγηση με τον χάρτη MapLibre (δοκιμή)", "Εμφανίζει τον χάρτη MapLibre στην κύρια οθόνη, με τη διαδρομή, το βέλος και τον προορισμό σας. Απενεργοποιείται ξανά με την επανεκκίνηση της εφαρμογής"),
        "cs" to listOf("Jízda na mapě MapLibre (test)", "Zobrazí mapu MapLibre na hlavní obrazovce s trasou, šipkou a cílem. Po restartu aplikace se znovu vypne"),
        "fi" to listOf("Aja MapLibre-kartalla (testi)", "Näyttää MapLibre-kartan päänäytöllä reittisi, nuolesi ja määränpääsi kanssa. Poistuu käytöstä, kun sovellus käynnistyy uudelleen"),
        "sk" to listOf("Jazda na mape MapLibre (test)", "Zobrazí mapu MapLibre na hlavnej obrazovke s trasou, šípkou a cieľom. Po reštarte aplikácie sa znova vypne"),
        "da" to listOf("Kør på MapLibre-kortet (test)", "Viser MapLibre-kortet på hovedskærmen med din rute, pil og destination. Slås fra igen, når appen genstarter"),
        "hr" to listOf("Vožnja na karti MapLibre (test)", "Prikazuje kartu MapLibre na glavnom zaslonu, s rutom, strelicom i odredištem. Ponovno se isključuje kad se aplikacija ponovno pokrene"),
        "bs" to listOf("Vožnja na mapi MapLibre (test)", "Prikazuje mapu MapLibre na glavnom ekranu, s rutom, strelicom i odredištem. Ponovo se isključuje kad se aplikacija ponovo pokrene"),
        "sr" to listOf("Вожња на мапи MapLibre (тест)", "Приказује мапу MapLibre на главном екрану, са рутом, стрелицом и одредиштем. Поново се искључује када се апликација поново покрене"),
        "ms" to listOf("Memandu pada peta MapLibre (ujian)", "Menunjukkan peta MapLibre pada skrin utama, dengan laluan, anak panah dan destinasi anda. Mati semula apabila apl dimulakan semula"),
        "hu" to listOf("Vezetés a MapLibre térképen (teszt)", "A MapLibre térképet mutatja a főképernyőn, az útvonallal, a nyíllal és a céllal. Az alkalmazás újraindításakor újra kikapcsol"),
        "tr" to listOf("MapLibre haritasıyla sür (test)", "MapLibre haritasını ana ekranda rotanız, okunuz ve varış noktanızla gösterir. Uygulama yeniden başladığında tekrar kapanır"),
        "ar" to listOf("القيادة على خريطة MapLibre (تجربة)", "تعرض خريطة MapLibre على الشاشة الرئيسية مع مسارك وسهمك ووجهتك. تتوقف مجددًا عند إعادة تشغيل التطبيق"),
        "he" to listOf("נהיגה על מפת MapLibre (ניסיון)", "מציג את מפת MapLibre במסך הראשי, עם המסלול, החץ והיעד שלך. נכבה שוב כשהאפליקציה מופעלת מחדש"),
        "ur" to listOf("MapLibre نقشے پر ڈرائیو (آزمائش)", "مرکزی اسکرین پر MapLibre نقشہ آپ کے راستے، تیر اور منزل کے ساتھ دکھاتا ہے۔ ایپ دوبارہ شروع ہونے پر پھر بند ہو جاتا ہے"),
        "sv" to listOf("Kör på MapLibre-kartan (test)", "Visar MapLibre-kartan på huvudskärmen med din rutt, pil och destination. Stängs av igen när appen startas om"),
        "kn" to listOf("MapLibre ನಕ್ಷೆಯಲ್ಲಿ ಚಾಲನೆ (ಪರೀಕ್ಷೆ)", "ಮುಖ್ಯ ಪರದೆಯಲ್ಲಿ MapLibre ನಕ್ಷೆಯನ್ನು ನಿಮ್ಮ ಮಾರ್ಗ, ಬಾಣ ಮತ್ತು ಗಮ್ಯಸ್ಥಾನದೊಂದಿಗೆ ತೋರಿಸುತ್ತದೆ. ಆ್ಯಪ್ ಮರುಪ್ರಾರಂಭವಾದಾಗ ಮತ್ತೆ ಆಫ್ ಆಗುತ್ತದೆ"),
        "mr" to listOf("MapLibre नकाशावर ड्राइव्ह (चाचणी)", "मुख्य स्क्रीनवर MapLibre नकाशा तुमचा मार्ग, बाण आणि गंतव्यासह दाखवतो. ॲप पुन्हा सुरू झाल्यावर पुन्हा बंद होतो"),
        "nb" to listOf("Kjør på MapLibre-kartet (test)", "Viser MapLibre-kartet på hovedskjermen med ruten, pilen og målet ditt. Slås av igjen når appen starter på nytt"),
        "ru" to listOf("Ехать по карте MapLibre (тест)", "Показывает карту MapLibre на главном экране с вашим маршрутом, стрелкой и пунктом назначения. Снова выключается после перезапуска приложения"),
        "uk" to listOf("Їхати мапою MapLibre (тест)", "Показує мапу MapLibre на головному екрані з вашим маршрутом, стрілкою та пунктом призначення. Знову вимикається після перезапуску застосунку"),
        "vi" to listOf("Lái xe trên bản đồ MapLibre (thử nghiệm)", "Hiển thị bản đồ MapLibre trên màn hình chính, kèm tuyến đường, mũi tên và điểm đến của bạn. Tắt lại khi ứng dụng khởi động lại"),
        "ml" to listOf("MapLibre മാപ്പിൽ ഡ്രൈവ് (പരീക്ഷണം)", "പ്രധാന സ്ക്രീനിൽ MapLibre മാപ്പ് നിങ്ങളുടെ റൂട്ട്, അമ്പ്, ലക്ഷ്യസ്ഥാനം എന്നിവയോടെ കാണിക്കുന്നു. ആപ്പ് വീണ്ടും തുടങ്ങുമ്പോൾ വീണ്ടും ഓഫാകും"),
        "ta" to listOf("MapLibre வரைபடத்தில் ஓட்டு (சோதனை)", "முதன்மைத் திரையில் MapLibre வரைபடத்தை உங்கள் வழி, அம்பு, சேருமிடத்துடன் காட்டுகிறது. ஆப் மீண்டும் தொடங்கும்போது மீண்டும் அணையும்"),
        "te" to listOf("MapLibre మ్యాప్‌పై డ్రైవ్ (పరీక్ష)", "ప్రధాన స్క్రీన్‌పై MapLibre మ్యాప్‌ను మీ మార్గం, బాణం, గమ్యంతో చూపిస్తుంది. యాప్ మళ్లీ ప్రారంభమైనప్పుడు మళ్లీ ఆఫ్ అవుతుంది"),
        "ko" to listOf("MapLibre 지도로 주행(테스트)", "메인 화면에 MapLibre 지도를 경로, 화살표, 목적지와 함께 표시합니다. 앱을 다시 시작하면 다시 꺼집니다"),
        "ca" to listOf("Conduir amb el mapa MapLibre (prova)", "Mostra el mapa MapLibre a la pantalla principal, amb la ruta, la fletxa i la destinació. Es desactiva quan l'app es reinicia"),
        "mk" to listOf("Возење на картата MapLibre (тест)", "Ја прикажува картата MapLibre на главниот екран, со вашата рута, стрелка и дестинација. Повторно се исклучува кога апликацијата ќе се рестартира"),
    )

    fun rows(code: String): List<Pair<String, String>> {
        val x = t[code] ?: return emptyList()
        return en.zip(x)
    }
}
