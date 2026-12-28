package com.headunit.launcher

/** Settings › Your arrow & route line › Route glow. */
internal object I18nRouteGlow {
    fun rows(code: String): List<Pair<String, String>> {
        val t = when (code) {
            "nl" -> "Gloed rond de routelijn" to "Een zachte gloed om de routelijn. Uit is lichter werk voor een trage head-unit"
            "de" -> "Leuchten der Route" to "Ein sanftes Leuchten um die Routenlinie. Aus entlastet ein langsames Autoradio"
            "fr" -> "Halo de l'itinéraire" to "Un léger halo autour de l'itinéraire. Désactivé, c'est plus léger pour un autoradio lent"
            "es", "esar", "esmx" -> "Brillo de la ruta" to "Un brillo suave alrededor de la ruta. Desactivado, exige menos a una pantalla lenta"
            "it" -> "Bagliore del percorso" to "Un bagliore tenue attorno al percorso. Disattivato alleggerisce un'autoradio lenta"
            "pt" -> "Brilho do percurso" to "Um brilho suave à volta do percurso. Desligado, é mais leve para um autorrádio lento"
            "ptbr" -> "Brilho da rota" to "Um brilho suave em volta da rota. Desligado, é mais leve para uma central lenta"
            "pl" -> "Poświata trasy" to "Delikatna poświata wokół linii trasy. Wyłączenie odciąża wolne radio"
            "th" -> "แสงเรืองของเส้นทาง" to "แสงเรืองนุ่มรอบเส้นทาง ปิดไว้จะเบาเครื่องกว่าสำหรับจอรถที่ช้า"
            "ja" -> "ルートの光彩" to "ルート線のまわりのやわらかな光。オフにすると遅いヘッドユニットの負担が減ります"
            "id" -> "Cahaya rute" to "Cahaya lembut di sekitar garis rute. Jika mati, lebih ringan untuk head unit yang lambat"
            "bg" -> "Сияние на маршрута" to "Меко сияние около линията на маршрута. Изключено натоварва по-малко бавно устройство"
            "sl" -> "Sij poti" to "Mehak sij okoli črte poti. Izklopljeno manj obremeni počasno enoto"
            "ro" -> "Strălucirea traseului" to "O strălucire slabă în jurul traseului. Oprit solicită mai puțin o unitate lentă"
            "eu" -> "Ibilbidearen distira" to "Distira leuna ibilbidearen lerroaren inguruan. Itzalita, arinagoa da gailu motel batentzat"
            "zh", "zhhk" -> "路線光暈" to "路線周圍的柔和光暈。關閉可減輕較慢車機的負擔"
            "zhs" -> "路线光晕" to "路线周围的柔和光晕。关闭可减轻较慢车机的负担"
            "el" -> "Λάμψη διαδρομής" to "Απαλή λάμψη γύρω από τη γραμμή της διαδρομής. Ανενεργό επιβαρύνει λιγότερο μια αργή συσκευή"
            "cs" -> "Záře trasy" to "Jemná záře kolem čáry trasy. Vypnutí odlehčí pomalé jednotce"
            "fi" -> "Reitin hehku" to "Pehmeä hehku reittiviivan ympärillä. Pois päältä kuormittaa hidasta laitetta vähemmän"
            "sk" -> "Žiara trasy" to "Jemná žiara okolo čiary trasy. Vypnutie odľahčí pomalú jednotku"
            "da" -> "Rutens glød" to "En blød glød om rutelinjen. Slået fra er det lettere for en langsom enhed"
            "hr", "bs" -> "Sjaj rute" to "Blagi sjaj oko linije rute. Isključeno manje opterećuje spor uređaj"
            "sr" -> "Сјај руте" to "Благи сјај око линије руте. Искључено мање оптерећује спор уређај"
            "ms" -> "Cahaya laluan" to "Cahaya lembut di sekeliling garis laluan. Jika dimatikan, lebih ringan untuk unit yang perlahan"
            "hu" -> "Útvonal fénye" to "Lágy fény az útvonal vonala körül. Kikapcsolva kevésbé terheli a lassú fejegységet"
            "tr" -> "Rota parıltısı" to "Rota çizgisinin çevresinde yumuşak bir parıltı. Kapalıyken yavaş bir üniteyi daha az yorar"
            "ar" -> "توهج المسار" to "توهج خفيف حول خط المسار. إيقافه أخف على الشاشة البطيئة"
            "he" -> "זוהר המסלול" to "זוהר עדין סביב קו המסלול. כיבוי מקל על יחידה איטית"
            "ur" -> "راستے کی چمک" to "راستے کی لکیر کے گرد ہلکی چمک۔ بند ہو تو سست ہیڈ یونٹ پر بوجھ کم ہوتا ہے"
            "sv" -> "Ruttens glöd" to "Ett mjukt sken runt ruttlinjen. Av är lättare för en långsam enhet"
            "kn" -> "ಮಾರ್ಗದ ಹೊಳಪು" to "ಮಾರ್ಗದ ರೇಖೆಯ ಸುತ್ತ ಮೃದುವಾದ ಹೊಳಪು. ಆಫ್ ಮಾಡಿದರೆ ನಿಧಾನ ಸಾಧನಕ್ಕೆ ಹೊರೆ ಕಡಿಮೆ"
            "mr" -> "मार्गाची चमक" to "मार्गाच्या रेषेभोवती मऊ चमक. बंद केल्यास संथ हेड युनिटवर भार कमी होतो"
            "nb" -> "Rutens glød" to "En myk glød rundt rutelinjen. Av er lettere for en treg enhet"
            "ru" -> "Свечение маршрута" to "Мягкое свечение вокруг линии маршрута. Если выключить, медленной магнитоле будет легче"
            "uk" -> "Сяйво маршруту" to "М'яке сяйво навколо лінії маршруту. Якщо вимкнути, повільній магнітолі буде легше"
            "vi" -> "Ánh sáng tuyến đường" to "Ánh sáng dịu quanh đường tuyến. Tắt sẽ nhẹ hơn cho màn hình xe chậm"
            "ml" -> "റൂട്ടിന്റെ തിളക്കം" to "റൂട്ട് വരയ്ക്ക് ചുറ്റും മൃദുവായ തിളക്കം. ഓഫാക്കിയാൽ വേഗം കുറഞ്ഞ യൂണിറ്റിന് ഭാരം കുറയും"
            "ta" -> "வழியின் ஒளிர்வு" to "வழிக் கோட்டைச் சுற்றி மென்மையான ஒளிர்வு. அணைத்தால் மெதுவான சாதனத்திற்குச் சுமை குறையும்"
            "te" -> "మార్గం మెరుపు" to "మార్గం గీత చుట్టూ మృదువైన మెరుపు. ఆఫ్ చేస్తే నెమ్మదైన యూనిట్‌కు భారం తగ్గుతుంది"
            "ko" -> "경로 광채" to "경로 선 주위의 부드러운 빛. 끄면 느린 헤드유닛의 부담이 줄어듭니다"
            "ca" -> "Brillantor de la ruta" to "Una brillantor suau al voltant de la ruta. Desactivat, és més lleuger per a una pantalla lenta"
            "mk" -> "Сјај на рутата" to "Благ сјај околу линијата на рутата. Исклучено помалку оптоварува бавен уред"
            else -> return emptyList()
        }
        return listOf("Route glow" to t.first, "A soft glow round the route line. Off is lighter work for a slow head unit" to t.second)
    }
}
