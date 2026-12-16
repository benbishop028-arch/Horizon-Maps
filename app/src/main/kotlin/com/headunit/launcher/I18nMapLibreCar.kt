package com.headunit.launcher

/** The switch that shows the MapLibre map on the Android Auto screen. Each language: the 2 strings of [en]. */
internal object I18nMapLibreCar {
    private val en: List<String> = listOf(
        "MapLibre map on the car screen (test)",
        "Shows the MapLibre map on Android Auto in place of Mapbox's. Off again when the app restarts",
    )

    private val t: Map<String, List<String>> get() = mapOf(
        "nl" to listOf("MapLibre-kaart op het autoscherm (test)", "Toont de MapLibre-kaart op Android Auto in plaats van die van Mapbox. Weer uit als de app opnieuw start"),
        "de" to listOf("MapLibre-Karte auf dem Autobildschirm (Test)", "Zeigt die MapLibre-Karte in Android Auto statt der von Mapbox. Nach einem Neustart der App wieder aus"),
        "fr" to listOf("Carte MapLibre sur l'écran de la voiture (test)", "Affiche la carte MapLibre dans Android Auto à la place de celle de Mapbox. Désactivé au redémarrage de l'app"),
        "es" to listOf("Mapa MapLibre en la pantalla del coche (prueba)", "Muestra el mapa MapLibre en Android Auto en lugar del de Mapbox. Se desactiva al reiniciar la app"),
        "esar" to listOf("Mapa MapLibre en la pantalla del auto (prueba)", "Muestra el mapa MapLibre en Android Auto en lugar del de Mapbox. Se desactiva al reiniciar la app"),
        "esmx" to listOf("Mapa MapLibre en la pantalla del auto (prueba)", "Muestra el mapa MapLibre en Android Auto en lugar del de Mapbox. Se desactiva al reiniciar la app"),
        "it" to listOf("Mappa MapLibre sullo schermo dell'auto (test)", "Mostra la mappa MapLibre in Android Auto al posto di quella di Mapbox. Si disattiva al riavvio dell'app"),
        "pt" to listOf("Mapa MapLibre no ecrã do carro (teste)", "Mostra o mapa MapLibre no Android Auto em vez do da Mapbox. Desliga-se quando a app reinicia"),
        "ptbr" to listOf("Mapa MapLibre na tela do carro (teste)", "Mostra o mapa MapLibre no Android Auto no lugar do da Mapbox. Desliga quando o app reinicia"),
        "pl" to listOf("Mapa MapLibre na ekranie samochodu (test)", "Pokazuje mapę MapLibre w Android Auto zamiast mapy Mapbox. Wyłącza się po ponownym uruchomieniu aplikacji"),
        "th" to listOf("แผนที่ MapLibre บนหน้าจอรถ (ทดสอบ)", "แสดงแผนที่ MapLibre บน Android Auto แทนแผนที่ของ Mapbox ปิดอีกครั้งเมื่อแอปเริ่มใหม่"),
        "ja" to listOf("車の画面に MapLibre の地図（テスト）", "Android Auto で Mapbox の地図の代わりに MapLibre の地図を表示します。アプリを再起動するとオフに戻ります"),
        "id" to listOf("Peta MapLibre di layar mobil (uji)", "Menampilkan peta MapLibre di Android Auto sebagai ganti peta Mapbox. Mati lagi saat aplikasi dimulai ulang"),
        "bg" to listOf("Карта MapLibre на екрана в колата (тест)", "Показва картата MapLibre в Android Auto вместо тази на Mapbox. Изключва се отново при рестарт на приложението"),
        "sl" to listOf("Zemljevid MapLibre na zaslonu avtomobila (preizkus)", "V Android Auto prikaže zemljevid MapLibre namesto Mapboxovega. Ob ponovnem zagonu aplikacije se spet izklopi"),
        "ro" to listOf("Harta MapLibre pe ecranul mașinii (test)", "Afișează harta MapLibre în Android Auto în locul celei Mapbox. Se oprește din nou la repornirea aplicației"),
        "eu" to listOf("MapLibre mapa autoaren pantailan (proba)", "MapLibre mapa erakusten du Android Auton, Mapboxena ordez. Aplikazioa berrabiaraztean desaktibatzen da"),
        "zh" to listOf("在車輛螢幕上使用 MapLibre 地圖（測試）", "在 Android Auto 上以 MapLibre 地圖取代 Mapbox 地圖。應用程式重新啟動後會再次關閉"),
        "zhhk" to listOf("在汽車螢幕上使用 MapLibre 地圖（測試）", "在 Android Auto 上以 MapLibre 地圖取代 Mapbox 地圖。程式重新啟動後會再次關閉"),
        "zhs" to listOf("在车机屏幕上使用 MapLibre 地图（测试）", "在 Android Auto 上用 MapLibre 地图代替 Mapbox 地图。应用重新启动后会再次关闭"),
        "el" to listOf("Χάρτης MapLibre στην οθόνη του αυτοκινήτου (δοκιμή)", "Εμφανίζει τον χάρτη MapLibre στο Android Auto αντί για τον χάρτη της Mapbox. Απενεργοποιείται ξανά με την επανεκκίνηση της εφαρμογής"),
        "cs" to listOf("Mapa MapLibre na obrazovce auta (test)", "Zobrazí v Android Auto mapu MapLibre místo mapy Mapbox. Po restartu aplikace se znovu vypne"),
        "fi" to listOf("MapLibre-kartta auton näytöllä (testi)", "Näyttää Android Autossa MapLibre-kartan Mapboxin kartan sijaan. Poistuu käytöstä, kun sovellus käynnistyy uudelleen"),
        "sk" to listOf("Mapa MapLibre na obrazovke auta (test)", "Zobrazí v Android Auto mapu MapLibre namiesto mapy Mapbox. Po reštarte aplikácie sa znova vypne"),
        "da" to listOf("MapLibre-kort på bilens skærm (test)", "Viser MapLibre-kortet i Android Auto i stedet for Mapbox' kort. Slås fra igen, når appen genstarter"),
        "hr" to listOf("Karta MapLibre na zaslonu automobila (test)", "Prikazuje kartu MapLibre u Android Autu umjesto karte Mapbox. Ponovno se isključuje kad se aplikacija ponovno pokrene"),
        "bs" to listOf("Mapa MapLibre na ekranu automobila (test)", "Prikazuje mapu MapLibre u Android Autu umjesto mape Mapbox. Ponovo se isključuje kad se aplikacija ponovo pokrene"),
        "sr" to listOf("Мапа MapLibre на екрану аутомобила (тест)", "Приказује мапу MapLibre у Android Auto уместо мапе Mapbox. Поново се искључује када се апликација поново покрене"),
        "ms" to listOf("Peta MapLibre pada skrin kereta (ujian)", "Menunjukkan peta MapLibre pada Android Auto menggantikan peta Mapbox. Mati semula apabila apl dimulakan semula"),
        "hu" to listOf("MapLibre térkép az autó képernyőjén (teszt)", "Az Android Autóban a Mapbox térképe helyett a MapLibre térképet mutatja. Az alkalmazás újraindításakor újra kikapcsol"),
        "tr" to listOf("Araç ekranında MapLibre haritası (test)", "Android Auto'da Mapbox haritası yerine MapLibre haritasını gösterir. Uygulama yeniden başlayınca tekrar kapanır"),
        "ar" to listOf("خريطة MapLibre على شاشة السيارة (تجربة)", "تعرض خريطة MapLibre في Android Auto بدلًا من خريطة Mapbox. تُطفأ مجددًا عند إعادة تشغيل التطبيق"),
        "he" to listOf("מפת MapLibre במסך הרכב (ניסיון)", "מציג את מפת MapLibre ב-Android Auto במקום המפה של Mapbox. נכבה שוב כשהאפליקציה מופעלת מחדש"),
        "ur" to listOf("کار کی اسکرین پر MapLibre نقشہ (آزمائش)", "Android Auto پر Mapbox کے نقشے کی جگہ MapLibre نقشہ دکھاتا ہے۔ ایپ دوبارہ شروع ہونے پر پھر بند ہو جاتا ہے"),
        "sv" to listOf("MapLibre-karta på bilens skärm (test)", "Visar MapLibre-kartan i Android Auto i stället för Mapbox karta. Stängs av igen när appen startas om"),
        "kn" to listOf("ಕಾರಿನ ಪರದೆಯಲ್ಲಿ MapLibre ನಕ್ಷೆ (ಪರೀಕ್ಷೆ)", "Android Auto ನಲ್ಲಿ Mapbox ನಕ್ಷೆಯ ಬದಲು MapLibre ನಕ್ಷೆಯನ್ನು ತೋರಿಸುತ್ತದೆ. ಆಪ್ ಮರುಪ್ರಾರಂಭವಾದಾಗ ಮತ್ತೆ ಆಫ್ ಆಗುತ್ತದೆ"),
        "mr" to listOf("कारच्या स्क्रीनवर MapLibre नकाशा (चाचणी)", "Android Auto वर Mapbox च्या नकाशाऐवजी MapLibre नकाशा दाखवते. ॲप पुन्हा सुरू झाल्यावर पुन्हा बंद होते"),
        "nb" to listOf("MapLibre-kart på bilskjermen (test)", "Viser MapLibre-kartet i Android Auto i stedet for Mapbox sitt kart. Slås av igjen når appen starter på nytt"),
        "ru" to listOf("Карта MapLibre на экране автомобиля (тест)", "Показывает карту MapLibre в Android Auto вместо карты Mapbox. Снова выключается после перезапуска приложения"),
        "uk" to listOf("Мапа MapLibre на екрані авто (тест)", "Показує мапу MapLibre в Android Auto замість мапи Mapbox. Знову вимикається після перезапуску застосунку"),
        "vi" to listOf("Bản đồ MapLibre trên màn hình xe (thử nghiệm)", "Hiển thị bản đồ MapLibre trên Android Auto thay cho bản đồ của Mapbox. Tắt lại khi ứng dụng khởi động lại"),
        "ml" to listOf("കാറിന്റെ സ്ക്രീനിൽ MapLibre മാപ്പ് (പരീക്ഷണം)", "Android Auto-യിൽ Mapbox മാപ്പിന് പകരം MapLibre മാപ്പ് കാണിക്കുന്നു. ആപ്പ് വീണ്ടും തുടങ്ങുമ്പോൾ വീണ്ടും ഓഫാകും"),
        "ta" to listOf("காரின் திரையில் MapLibre வரைபடம் (சோதனை)", "Android Auto-வில் Mapbox வரைபடத்துக்குப் பதிலாக MapLibre வரைபடத்தைக் காட்டுகிறது. ஆப் மீண்டும் தொடங்கும்போது மீண்டும் அணையும்"),
        "te" to listOf("కారు స్క్రీన్‌పై MapLibre మ్యాప్ (పరీక్ష)", "Android Autoలో Mapbox మ్యాప్‌కు బదులుగా MapLibre మ్యాప్‌ను చూపిస్తుంది. యాప్ మళ్లీ ప్రారంభమైనప్పుడు మళ్లీ ఆఫ్ అవుతుంది"),
        "ko" to listOf("차량 화면에 MapLibre 지도(테스트)", "Android Auto에서 Mapbox 지도 대신 MapLibre 지도를 표시합니다. 앱을 다시 시작하면 다시 꺼집니다"),
        "ca" to listOf("Mapa MapLibre a la pantalla del cotxe (prova)", "Mostra el mapa MapLibre a Android Auto en lloc del de Mapbox. Es desactiva en reiniciar l'aplicació"),
        "mk" to listOf("Карта MapLibre на екранот во автомобилот (тест)", "Ја прикажува картата MapLibre во Android Auto наместо картата на Mapbox. Повторно се исклучува кога апликацијата ќе се рестартира"),
    )

    fun rows(code: String): List<Pair<String, String>> {
        val x = t[code] ?: return emptyList()
        return en.zip(x)
    }
}
