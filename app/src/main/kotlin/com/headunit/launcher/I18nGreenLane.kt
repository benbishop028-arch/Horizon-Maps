package com.headunit.launcher

/** Settings › Turn card & lanes › Lanes shown as › Lit lane. */
internal object I18nGreenLane {
    fun rows(code: String): List<Pair<String, String>> {
        val t = when (code) {
            "nl" -> "De routelijn schuift naar de rijstrook die je nodig hebt en wordt daar groen"
            "de" -> "Die Routenlinie wechselt auf die benötigte Spur und wird dort grün"
            "fr" -> "La ligne de l'itinéraire passe dans la voie à prendre et y devient verte"
            "es" -> "La línea de la ruta se mueve al carril que necesitas y ahí se vuelve verde"
            "esar" -> "La línea de la ruta pasa al carril que necesitás y ahí se vuelve verde"
            "esmx" -> "La línea de la ruta pasa al carril que necesitas y ahí se vuelve verde"
            "it" -> "La linea del percorso si sposta nella corsia da usare e lì diventa verde"
            "pt" -> "A linha do percurso passa para a faixa de que precisa e fica verde nesse troço"
            "ptbr" -> "A linha da rota passa para a faixa que você precisa e fica verde ali"
            "pl" -> "Linia trasy przechodzi na właściwy pas i tam zmienia kolor na zielony"
            "th" -> "เส้นทางจะย้ายเข้าช่องที่ต้องใช้และเปลี่ยนเป็นสีเขียวตรงนั้น"
            "ja" -> "ルート線が走るべき車線に移り、そこで緑色になります"
            "id" -> "Garis rute berpindah ke lajur yang Anda perlukan dan menjadi hijau di sana"
            "bg" -> "Линията на маршрута минава в нужната лента и там става зелена"
            "sl" -> "Črta poti se premakne na pas, ki ga potrebujete, in tam postane zelena"
            "ro" -> "Linia traseului se mută pe banda de care ai nevoie și devine verde acolo"
            "eu" -> "Ibilbide-lerroa behar duzun erreira mugitzen da eta han berde bihurtzen da"
            "zh", "zhhk" -> "路線會移到你需要的車道，並在該處變成綠色"
            "zhs" -> "路线会移到您需要的车道，并在那里变成绿色"
            "el" -> "Η γραμμή διαδρομής περνά στη λωρίδα που χρειάζεστε και εκεί γίνεται πράσινη"
            "cs" -> "Čára trasy se přesune do pruhu, který potřebujete, a tam zezelená"
            "fi" -> "Reittiviiva siirtyy tarvitsemallesi kaistalle ja muuttuu siinä vihreäksi"
            "sk" -> "Čiara trasy sa presunie do pruhu, ktorý potrebujete, a tam zozelenie"
            "da" -> "Rutelinjen flytter ind i den vognbane, du skal bruge, og bliver grøn dér"
            "hr", "bs" -> "Linija rute prelazi u trak koji trebate i tamo postaje zelena"
            "sr" -> "Linija rute prelazi u traku koja vam treba i tamo postaje zelena"
            "ms" -> "Garisan laluan beralih ke lorong yang anda perlukan dan menjadi hijau di situ"
            "hu" -> "Az útvonal vonala átkerül a szükséges sávba, és ott zöldre vált"
            "tr" -> "Rota çizgisi gereken şeride geçer ve orada yeşile döner"
            "ar" -> "ينتقل خط المسار إلى الحارة التي تحتاجها ويصبح أخضر هناك"
            "he" -> "קו המסלול עובר לנתיב הדרוש ונעשה בו ירוק"
            "ur" -> "راستے کی لکیر آپ کی مطلوبہ لین میں چلی جاتی ہے اور وہاں سبز ہو جاتی ہے"
            "sv" -> "Ruttlinjen flyttar in i körfältet du behöver och blir grön där"
            "kn" -> "ಮಾರ್ಗದ ಗೆರೆ ನಿಮಗೆ ಬೇಕಾದ ಲೇನ್‌ಗೆ ಸರಿದು ಅಲ್ಲಿ ಹಸಿರಾಗುತ್ತದೆ"
            "mr" -> "मार्गरेषा तुम्हाला हव्या असलेल्या लेनमध्ये सरकते आणि तिथे हिरवी होते"
            "nb" -> "Rutelinjen flytter seg inn i feltet du trenger og blir grønn der"
            "ru" -> "Линия маршрута переходит в нужную полосу и становится там зелёной"
            "uk" -> "Лінія маршруту переходить у потрібну смугу й стає там зеленою"
            "vi" -> "Đường tuyến chuyển vào làn bạn cần và đổi sang màu xanh lá ở đó"
            "ml" -> "റൂട്ട് ലൈൻ നിങ്ങൾക്ക് വേണ്ട ലെയ്നിലേക്ക് മാറി അവിടെ പച്ചയാകുന്നു"
            "ta" -> "வழித்தடக் கோடு உங்களுக்குத் தேவையான பாதைக்கு நகர்ந்து அங்கே பச்சையாகும்"
            "te" -> "మార్గం గీత మీకు కావలసిన లేన్‌లోకి మారి అక్కడ ఆకుపచ్చగా మారుతుంది"
            "ko" -> "경로 선이 필요한 차로로 이동해 그곳에서 초록색으로 바뀝니다"
            "ca" -> "La línia de la ruta passa al carril que necessites i allà es torna verda"
            "mk" -> "Линијата на рутата преминува во лентата што ви треба и таму станува зелена"
            else -> return emptyList()
        }
        return listOf("The route line moves into the lane you need and turns green there" to t)
    }
}
