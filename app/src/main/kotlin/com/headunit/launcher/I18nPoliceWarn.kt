package com.headunit.launcher

/** The switch for warnings about police directing traffic (desko1973, #569). */
internal object I18nPoliceWarn {
    private val en: List<String> = listOf("Police warnings",
        "Turn off to stop the warning line and voice for police directing traffic. They stay on the map",
        "The warning line and voice for police directing traffic")

    private val t: Map<String, List<String>> get() = mapOf(
        "nl" to listOf("Politiewaarschuwingen", "Zet uit om de waarschuwingsregel en stem voor verkeersregeling door de politie te stoppen. Ze blijven op de kaart", "De waarschuwingsregel en stem voor verkeersregeling door de politie"),
        "de" to listOf("Polizeiwarnungen", "Ausschalten, um Warnzeile und Ansage für Verkehrsregelung durch die Polizei zu stoppen. Sie bleiben auf der Karte", "Warnzeile und Ansage für Verkehrsregelung durch die Polizei"),
        "fr" to listOf("Alertes police", "Désactivez pour arrêter la ligne d'alerte et la voix pour la circulation réglée par la police. Elles restent sur la carte", "La ligne d'alerte et la voix pour la circulation réglée par la police"),
        "es" to listOf("Avisos de policía", "Desactívelo para quitar la línea de aviso y la voz del tráfico dirigido por la policía. Siguen en el mapa", "La línea de aviso y la voz del tráfico dirigido por la policía"),
        "esar" to listOf("Avisos de policía", "Desactivalo para quitar la línea de aviso y la voz del tránsito dirigido por la policía. Siguen en el mapa", "La línea de aviso y la voz del tránsito dirigido por la policía"),
        "esmx" to listOf("Avisos de policía", "Desactívalo para quitar la línea de aviso y la voz del tráfico dirigido por la policía. Siguen en el mapa", "La línea de aviso y la voz del tráfico dirigido por la policía"),
        "it" to listOf("Avvisi polizia", "Disattiva per fermare la riga di avviso e la voce per il traffico regolato dalla polizia. Restano sulla mappa", "La riga di avviso e la voce per il traffico regolato dalla polizia"),
        "pt" to listOf("Avisos de polícia", "Desligue para parar a linha de aviso e a voz do trânsito controlado pela polícia. Continuam no mapa", "A linha de aviso e a voz do trânsito controlado pela polícia"),
        "ptbr" to listOf("Avisos de polícia", "Desligue para parar a linha de aviso e a voz do trânsito controlado pela polícia. Continuam no mapa", "A linha de aviso e a voz do trânsito controlado pela polícia"),
        "pl" to listOf("Ostrzeżenia o policji", "Wyłącz, aby zatrzymać linię ostrzeżenia i głos dla ruchu sterowanego przez policję. Zostają na mapie", "Linia ostrzeżenia i głos dla ruchu sterowanego przez policję"),
        "th" to listOf("การเตือนตำรวจ", "ปิดเพื่อหยุดแถบเตือนและเสียงสำหรับตำรวจอำนวยการจราจร ยังคงแสดงบนแผนที่", "แถบเตือนและเสียงสำหรับตำรวจอำนวยการจราจร"),
        "ja" to listOf("警察の警告", "オフにすると、警察による交通整理の警告表示と音声が止まります。地図には表示されたままです", "警察による交通整理の警告表示と音声"),
        "id" to listOf("Peringatan polisi", "Matikan untuk menghentikan baris peringatan dan suara untuk polisi yang mengatur lalu lintas. Tetap ada di peta", "Baris peringatan dan suara untuk polisi yang mengatur lalu lintas"),
        "bg" to listOf("Предупреждения за полиция", "Изключи, за да спреш реда с предупреждение и гласа за регулиране от полиция. Остават на картата", "Редът с предупреждение и гласът за регулиране от полиция"),
        "sl" to listOf("Opozorila o policiji", "Izklopi, da ustaviš opozorilno vrstico in glas za promet, ki ga ureja policija. Ostanejo na zemljevidu", "Opozorilna vrstica in glas za promet, ki ga ureja policija"),
        "ro" to listOf("Avertizări poliție", "Oprește pentru a opri linia de avertizare și vocea pentru trafic dirijat de poliție. Rămân pe hartă", "Linia de avertizare și vocea pentru trafic dirijat de poliție"),
        "eu" to listOf("Poliziaren abisuak", "Desaktibatu poliziak zuzendutako trafikoaren abisu-lerroa eta ahotsa gelditzeko. Mapan jarraitzen dute", "Poliziak zuzendutako trafikoaren abisu-lerroa eta ahotsa"),
        "zh" to listOf("警察警示", "關閉後，警察指揮交通不再顯示警示列及語音。地圖上仍會顯示", "警察指揮交通的警示列及語音"),
        "zhhk" to listOf("警察提示", "關咗就唔會再有警察指揮交通嘅提示列同語音。地圖上仍然會顯示", "警察指揮交通嘅提示列同語音"),
        "zhs" to listOf("警察提醒", "关闭后，警察指挥交通不再显示提醒栏和语音。地图上仍会显示", "警察指挥交通的提醒栏和语音"),
        "el" to listOf("Ειδοποιήσεις αστυνομίας", "Απενεργοποίησε για να σταματήσουν η γραμμή ειδοποίησης και η φωνή για τροχονόμους της αστυνομίας. Μένουν στον χάρτη", "Η γραμμή ειδοποίησης και η φωνή για τροχονόμους της αστυνομίας"),
        "cs" to listOf("Varování před policií", "Vypnutím zastavíte varovný řádek a hlas pro provoz řízený policií. Na mapě zůstanou", "Varovný řádek a hlas pro provoz řízený policií"),
        "fi" to listOf("Poliisivaroitukset", "Poista käytöstä, niin poliisin ohjaamasta liikenteestä ei tule varoitusriviä eikä puhetta. Ne näkyvät yhä kartalla", "Varoitusrivi ja puhe poliisin ohjaamasta liikenteestä"),
        "sk" to listOf("Upozornenia na políciu", "Vypnutím zastavíte varovný riadok a hlas pre premávku riadenú políciou. Na mape zostanú", "Varovný riadok a hlas pre premávku riadenú políciou"),
        "da" to listOf("Politiadvarsler", "Slå fra for at stoppe advarselslinjen og stemmen for politi, der dirigerer trafikken. De bliver på kortet", "Advarselslinjen og stemmen for politi, der dirigerer trafikken"),
        "hr" to listOf("Upozorenja na policiju", "Isključi da zaustaviš traku upozorenja i glas za promet koji regulira policija. Ostaju na karti", "Traka upozorenja i glas za promet koji regulira policija"),
        "bs" to listOf("Upozorenja na policiju", "Isključi da zaustaviš traku upozorenja i glas za saobraćaj koji reguliše policija. Ostaju na mapi", "Traka upozorenja i glas za saobraćaj koji reguliše policija"),
        "sr" to listOf("Упозорења на полицију", "Искључи да зауставиш траку упозорења и глас за саобраћај који регулише полиција. Остају на мапи", "Трака упозорења и глас за саобраћај који регулише полиција"),
        "ms" to listOf("Amaran polis", "Matikan untuk menghentikan baris amaran dan suara bagi polis yang mengawal lalu lintas. Ia kekal di peta", "Baris amaran dan suara bagi polis yang mengawal lalu lintas"),
        "hu" to listOf("Rendőrségi figyelmeztetések", "Kapcsold ki, hogy a rendőri forgalomirányításnál ne legyen figyelmeztető sor és hang. A térképen megmaradnak", "Figyelmeztető sor és hang rendőri forgalomirányításnál"),
        "tr" to listOf("Polis uyarıları", "Polisin trafiği yönlendirdiği yerler için uyarı satırını ve sesi durdurmak için kapatın. Haritada kalırlar", "Polisin trafiği yönlendirdiği yerler için uyarı satırı ve ses"),
        "ar" to listOf("تنبيهات الشرطة", "أوقفه لإيقاف سطر التنبيه والصوت عند تنظيم الشرطة للمرور. تبقى ظاهرة على الخريطة", "سطر التنبيه والصوت عند تنظيم الشرطة للمرور"),
        "he" to listOf("אזהרות משטרה", "כבה כדי לעצור את שורת האזהרה והקול כשמשטרה מכוונת תנועה. הן נשארות במפה", "שורת האזהרה והקול כשמשטרה מכוונת תנועה"),
        "ur" to listOf("پولیس انتباہات", "پولیس کے ٹریفک کنٹرول کے لیے انتباہی لائن اور آواز روکنے کے لیے بند کریں۔ یہ نقشے پر رہیں گے", "پولیس کے ٹریفک کنٹرول کے لیے انتباہی لائن اور آواز"),
        "sv" to listOf("Polisvarningar", "Stäng av för att stoppa varningsraden och rösten för polis som dirigerar trafiken. De finns kvar på kartan", "Varningsraden och rösten för polis som dirigerar trafiken"),
        "kn" to listOf("ಪೊಲೀಸ್ ಎಚ್ಚರಿಕೆಗಳು", "ಪೊಲೀಸರು ಸಂಚಾರ ನಿಯಂತ್ರಿಸುವಾಗ ಎಚ್ಚರಿಕೆ ಸಾಲು ಮತ್ತು ಧ್ವನಿ ನಿಲ್ಲಿಸಲು ಆಫ್ ಮಾಡಿ. ಅವು ನಕ್ಷೆಯಲ್ಲಿ ಉಳಿಯುತ್ತವೆ", "ಪೊಲೀಸರು ಸಂಚಾರ ನಿಯಂತ್ರಿಸುವಾಗ ಎಚ್ಚರಿಕೆ ಸಾಲು ಮತ್ತು ಧ್ವನಿ"),
        "mr" to listOf("पोलीस इशारे", "पोलीस वाहतूक नियंत्रित करत असताना इशारा ओळ आणि आवाज थांबवण्यासाठी बंद करा. ते नकाशावर राहतात", "पोलीस वाहतूक नियंत्रित करत असताना इशारा ओळ आणि आवाज"),
        "nb" to listOf("Politivarsler", "Slå av for å stoppe varsellinjen og stemmen for politi som dirigerer trafikken. De blir værende på kartet", "Varsellinjen og stemmen for politi som dirigerer trafikken"),
        "ru" to listOf("Предупреждения о полиции", "Выключите, чтобы убрать строку предупреждения и голос о регулировании движения полицией. На карте они останутся", "Строка предупреждения и голос о регулировании движения полицией"),
        "uk" to listOf("Попередження про поліцію", "Вимкніть, щоб прибрати рядок попередження й голос про регулювання руху поліцією. На мапі вони лишаться", "Рядок попередження й голос про регулювання руху поліцією"),
        "vi" to listOf("Cảnh báo cảnh sát", "Tắt để ngừng dòng cảnh báo và giọng nói khi cảnh sát điều khiển giao thông. Vẫn hiện trên bản đồ", "Dòng cảnh báo và giọng nói khi cảnh sát điều khiển giao thông"),
        "ml" to listOf("പോലീസ് മുന്നറിയിപ്പുകൾ", "പോലീസ് ഗതാഗതം നിയന്ത്രിക്കുമ്പോഴുള്ള മുന്നറിയിപ്പ് വരിയും ശബ്ദവും നിർത്താൻ ഓഫാക്കുക. അവ മാപ്പിൽ തുടരും", "പോലീസ് ഗതാഗതം നിയന്ത്രിക്കുമ്പോഴുള്ള മുന്നറിയിപ്പ് വരിയും ശബ്ദവും"),
        "ta" to listOf("காவல்துறை எச்சரிக்கைகள்", "காவல்துறை போக்குவரத்தை ஒழுங்குபடுத்தும்போது எச்சரிக்கை வரியையும் குரலையும் நிறுத்த அணைக்கவும். அவை வரைபடத்தில் இருக்கும்", "காவல்துறை போக்குவரத்தை ஒழுங்குபடுத்தும்போது எச்சரிக்கை வரியும் குரலும்"),
        "te" to listOf("పోలీసు హెచ్చరికలు", "పోలీసులు ట్రాఫిక్ నియంత్రిస్తున్నప్పుడు హెచ్చరిక పంక్తి మరియు వాయిస్ ఆపడానికి ఆఫ్ చేయండి. అవి మ్యాప్‌లో ఉంటాయి", "పోలీసులు ట్రాఫిక్ నియంత్రిస్తున్నప్పుడు హెచ్చరిక పంక్తి మరియు వాయిస్"),
        "ko" to listOf("경찰 경고", "끄면 경찰이 교통을 통제하는 곳의 경고 줄과 음성이 멈춥니다. 지도에는 계속 표시됩니다", "경찰이 교통을 통제하는 곳의 경고 줄과 음성"),
        "ca" to listOf("Avisos de policia", "Desactiveu-ho per aturar la línia d'avís i la veu del trànsit dirigit per la policia. Continuen al mapa", "La línia d'avís i la veu del trànsit dirigit per la policia"),
        "mk" to listOf("Предупредувања за полиција", "Исклучи за да ги запреш редот за предупредување и гласот за сообраќај што го регулира полиција. Остануваат на мапата", "Редот за предупредување и гласот за сообраќај што го регулира полиција"),
    )

    fun rows(code: String): List<Pair<String, String>> {
        val x = t[code] ?: return emptyList()
        return en.zip(x)
    }
}
