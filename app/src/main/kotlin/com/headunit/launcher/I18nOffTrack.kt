package com.headunit.launcher

/** Words for leaving a GPX track (#885). */
internal object I18nOffTrack {
    private val en = listOf("If you leave the track", "Find a new route", "Show the way back", "Off the track", "{0} to the nearest point")

    private val t: Map<String, List<String>> get() = mapOf(
        "nl" to listOf("Als je de track verlaat", "Zoek een nieuwe route", "Toon de weg terug", "Van de track af", "{0} naar het dichtstbijzijnde punt"),
        "de" to listOf("Wenn du den Track verlässt", "Neue Route suchen", "Den Weg zurück zeigen", "Neben dem Track", "{0} bis zum nächsten Punkt"),
        "fr" to listOf("Si vous quittez la trace", "Chercher un nouvel itinéraire", "Montrer le chemin du retour", "Hors de la trace", "{0} jusqu'au point le plus proche"),
        "es" to listOf("Si te sales del track", "Buscar otra ruta", "Mostrar cómo volver", "Fuera del track", "{0} hasta el punto más cercano"),
        "esar" to listOf("Si te salís del track", "Buscar otra ruta", "Mostrar cómo volver", "Fuera del track", "{0} hasta el punto más cercano"),
        "esmx" to listOf("Si te sales del track", "Buscar otra ruta", "Mostrar cómo volver", "Fuera del track", "{0} hasta el punto más cercano"),
        "it" to listOf("Se esci dalla traccia", "Cerca un nuovo percorso", "Mostra come tornare", "Fuori dalla traccia", "{0} al punto più vicino"),
        "pt" to listOf("Se sair do trilho", "Procurar nova rota", "Mostrar o caminho de volta", "Fora do trilho", "{0} até ao ponto mais próximo"),
        "ptbr" to listOf("Se você sair da trilha", "Buscar uma nova rota", "Mostrar o caminho de volta", "Fora da trilha", "{0} até o ponto mais próximo"),
        "pl" to listOf("Gdy zjedziesz ze śladu", "Znajdź nową trasę", "Pokaż drogę powrotną", "Poza śladem", "{0} do najbliższego punktu"),
        "th" to listOf("ถ้าคุณออกนอกแทร็ก", "หาเส้นทางใหม่", "แสดงทางกลับ", "ออกนอกแทร็ก", "{0} ถึงจุดที่ใกล้ที่สุด"),
        "ja" to listOf("トラックを外れたとき", "新しいルートを探す", "戻る道を表示", "トラックから外れました", "最寄りの地点まで {0}"),
        "id" to listOf("Jika Anda keluar dari trek", "Cari rute baru", "Tampilkan jalan kembali", "Di luar trek", "{0} ke titik terdekat"),
        "bg" to listOf("Ако напуснете трака", "Намери нов маршрут", "Покажи пътя обратно", "Извън трака", "{0} до най-близката точка"),
        "sl" to listOf("Če zapustite sled", "Poišči novo pot", "Pokaži pot nazaj", "Izven sledi", "{0} do najbližje točke"),
        "ro" to listOf("Dacă ieșiți de pe traseul GPX", "Caută o rută nouă", "Arată drumul înapoi", "În afara traseului", "{0} până la cel mai apropiat punct"),
        "eu" to listOf("Trackatik ateratzen bazara", "Bilatu ibilbide berria", "Erakutsi itzultzeko bidea", "Trackatik kanpo", "{0} puntu hurbilenera"),
        "zh" to listOf("偏離軌跡時", "尋找新路線", "顯示返回的路", "已偏離軌跡", "距最近點 {0}"),
        "zhhk" to listOf("偏離軌跡時", "搵新路線", "顯示返回嘅路", "已偏離軌跡", "距離最近點 {0}"),
        "zhs" to listOf("偏离轨迹时", "寻找新路线", "显示返回的路", "已偏离轨迹", "距最近点 {0}"),
        "el" to listOf("Αν βγείτε από το ίχνος", "Εύρεση νέας διαδρομής", "Εμφάνιση του δρόμου επιστροφής", "Εκτός ίχνους", "{0} ως το πλησιέστερο σημείο"),
        "cs" to listOf("Když opustíte trasu GPX", "Najít novou trasu", "Ukázat cestu zpět", "Mimo trasu GPX", "{0} k nejbližšímu bodu"),
        "fi" to listOf("Jos poistut jäljeltä", "Etsi uusi reitti", "Näytä tie takaisin", "Poissa jäljeltä", "{0} lähimpään pisteeseen"),
        "sk" to listOf("Keď opustíte trasu GPX", "Nájsť novú trasu", "Ukázať cestu späť", "Mimo trasy GPX", "{0} k najbližšiemu bodu"),
        "da" to listOf("Hvis du forlader sporet", "Find en ny rute", "Vis vejen tilbage", "Væk fra sporet", "{0} til det nærmeste punkt"),
        "hr" to listOf("Ako napustite trag", "Pronađi novu rutu", "Pokaži put natrag", "Izvan traga", "{0} do najbliže točke"),
        "bs" to listOf("Ako napustite trag", "Pronađi novu rutu", "Pokaži put nazad", "Izvan traga", "{0} do najbliže tačke"),
        "sr" to listOf("Ако напустите траг", "Пронађи нову руту", "Прикажи пут назад", "Ван трага", "{0} до најближе тачке"),
        "ms" to listOf("Jika anda keluar dari trek", "Cari laluan baharu", "Tunjukkan jalan kembali", "Di luar trek", "{0} ke titik terdekat"),
        "hu" to listOf("Ha letérsz a nyomvonalról", "Új útvonal keresése", "A visszaút mutatása", "Letértél a nyomvonalról", "{0} a legközelebbi pontig"),
        "tr" to listOf("İzden ayrılırsanız", "Yeni rota bul", "Dönüş yolunu göster", "İzin dışında", "En yakın noktaya {0}"),
        "ar" to listOf("إذا خرجت عن المسار المسجّل", "البحث عن طريق جديد", "إظهار طريق العودة", "خارج المسار المسجّل", "{0} إلى أقرب نقطة"),
        "he" to listOf("אם יוצאים מהמסלול המוקלט", "חיפוש מסלול חדש", "הצגת הדרך חזרה", "מחוץ למסלול המוקלט", "{0} לנקודה הקרובה ביותר"),
        "ur" to listOf("اگر آپ ٹریک سے ہٹ جائیں", "نیا راستہ تلاش کریں", "واپسی کا راستہ دکھائیں", "ٹریک سے باہر", "قریب ترین مقام تک {0}"),
        "sv" to listOf("Om du lämnar spåret", "Hitta en ny rutt", "Visa vägen tillbaka", "Utanför spåret", "{0} till närmaste punkt"),
        "kn" to listOf("ನೀವು ಟ್ರ್ಯಾಕ್ ಬಿಟ್ಟರೆ", "ಹೊಸ ಮಾರ್ಗ ಹುಡುಕಿ", "ಹಿಂತಿರುಗುವ ದಾರಿ ತೋರಿಸಿ", "ಟ್ರ್ಯಾಕ್‌ನಿಂದ ಹೊರಗೆ", "ಹತ್ತಿರದ ಬಿಂದುವಿಗೆ {0}"),
        "mr" to listOf("तुम्ही ट्रॅक सोडल्यास", "नवीन मार्ग शोधा", "परतीचा मार्ग दाखवा", "ट्रॅकच्या बाहेर", "सर्वात जवळच्या बिंदूपर्यंत {0}"),
        "nb" to listOf("Hvis du forlater sporet", "Finn en ny rute", "Vis veien tilbake", "Utenfor sporet", "{0} til nærmeste punkt"),
        "ru" to listOf("Если вы сошли с трека", "Найти новый маршрут", "Показать путь назад", "Вне трека", "{0} до ближайшей точки"),
        "uk" to listOf("Якщо ви зійшли з треку", "Знайти новий маршрут", "Показати шлях назад", "Поза треком", "{0} до найближчої точки"),
        "vi" to listOf("Nếu bạn rời khỏi vệt đường", "Tìm tuyến đường mới", "Hiện đường quay lại", "Ngoài vệt đường", "{0} đến điểm gần nhất"),
        "ml" to listOf("നിങ്ങൾ ട്രാക്ക് വിട്ടാൽ", "പുതിയ വഴി കണ്ടെത്തുക", "തിരികെയുള്ള വഴി കാണിക്കുക", "ട്രാക്കിന് പുറത്ത്", "ഏറ്റവും അടുത്ത സ്ഥാനത്തേക്ക് {0}"),
        "ta" to listOf("நீங்கள் தடத்தை விட்டு விலகினால்", "புதிய வழியைக் கண்டறி", "திரும்பும் வழியைக் காட்டு", "தடத்திற்கு வெளியே", "அருகிலுள்ள புள்ளிக்கு {0}"),
        "te" to listOf("మీరు ట్రాక్ వదిలితే", "కొత్త మార్గాన్ని కనుగొనండి", "తిరిగి వెళ్లే దారి చూపించు", "ట్రాక్ బయట", "సమీప బిందువుకు {0}"),
        "ko" to listOf("트랙을 벗어나면", "새 경로 찾기", "돌아가는 길 표시", "트랙을 벗어남", "가장 가까운 지점까지 {0}"),
        "ca" to listOf("Si surts del track", "Cerca una ruta nova", "Mostra el camí de tornada", "Fora del track", "{0} fins al punt més proper"),
        "mk" to listOf("Ако ја напуштите трагата", "Најди нова рута", "Покажи го патот назад", "Надвор од трагата", "{0} до најблиската точка"),
        "sq" to listOf("Nëse del nga gjurma", "Gjej një rrugë të re", "Trego rrugën e kthimit", "Jashtë gjurmës", "{0} deri te pika më e afërt"),
    )

    fun rows(code: String): List<Pair<String, String>> = t[code]?.let { en.zip(it) } ?: emptyList()
}
