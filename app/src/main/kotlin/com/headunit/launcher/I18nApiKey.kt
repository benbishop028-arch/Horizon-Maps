package com.headunit.launcher

/** Settings › Keys & accounts and Backup: the key named simply "API key". */
internal object I18nApiKey {
    fun rows(code: String): List<Pair<String, String>> {
        val t = when (code) {
            "nl" -> listOf("API-sleutel",
                "Nodig voor online routes, nauwkeurig adressen zoeken, live verkeer en scherpe satellietbeelden",
                "Zet je API-sleutels in het back-upbestand, zodat Herstellen ze terugzet. Het bestand is platte tekst: bewaar het veilig")
            "de" -> listOf("API-Schlüssel",
                "Nötig für Online-Routen, genaue Adresssuche, Live-Verkehr und scharfe Satellitenbilder",
                "Legt deine API-Schlüssel in die Sicherungsdatei, damit Wiederherstellen sie zurückbringt. Die Datei ist reiner Text: bewahre sie sicher auf")
            "fr" -> listOf("Clé API",
                "Nécessaire pour les itinéraires en ligne, une recherche d'adresse précise, le trafic en direct et un satellite net",
                "Met vos clés API dans le fichier de sauvegarde, pour que Restaurer les remette. Le fichier est en texte brut : gardez-le en lieu sûr")
            "es" -> listOf("Clave API",
                "Necesaria para rutas en línea, búsqueda de direcciones precisa, tráfico en directo y satélite nítido",
                "Guarda tus claves API en el archivo de copia, para que Restaurar las recupere. El archivo es texto plano: guárdalo en un lugar seguro")
            "esar" -> listOf("Clave API",
                "Necesaria para rutas en línea, búsqueda de direcciones precisa, tránsito en vivo y satélite nítido",
                "Guarda tus claves API en el archivo de copia, para que Restaurar las recupere. El archivo es texto plano: guárdalo en un lugar seguro")
            "esmx" -> listOf("Clave API",
                "Necesaria para rutas en línea, búsqueda de direcciones precisa, tráfico en vivo y satélite nítido",
                "Guarda tus claves API en el archivo de copia, para que Restaurar las recupere. El archivo es texto plano: guárdalo en un lugar seguro")
            "it" -> listOf("Chiave API",
                "Necessaria per percorsi online, ricerca indirizzi precisa, traffico in tempo reale e satellite nitido",
                "Mette le tue chiavi API nel file di backup, così Ripristina le recupera. Il file è testo semplice: conservalo al sicuro")
            "pt" -> listOf("Chave API",
                "Necessária para percursos online, pesquisa de moradas precisa, trânsito em direto e satélite nítido",
                "Coloca as suas chaves API no ficheiro de cópia, para que Restaurar as recupere. O ficheiro é texto simples: guarde-o num lugar seguro")
            "ptbr" -> listOf("Chave de API",
                "Necessária para rotas online, busca de endereços precisa, trânsito ao vivo e satélite nítido",
                "Coloca suas chaves de API no arquivo de backup, para que Restaurar as traga de volta. O arquivo é texto simples: guarde-o em um lugar seguro")
            "pl" -> listOf("Klucz API",
                "Potrzebny do tras online, dokładnego wyszukiwania adresów, ruchu na żywo i ostrych zdjęć satelitarnych",
                "Zapisuje twoje klucze API w pliku kopii, by Przywróć je odtworzyło. Plik to zwykły tekst: przechowuj go bezpiecznie")
            "th" -> listOf("คีย์ API",
                "จำเป็นสำหรับเส้นทางออนไลน์ การค้นหาที่อยู่ที่แม่นยำ การจราจรสด และภาพดาวเทียมที่คมชัด",
                "ใส่คีย์ API ของคุณในไฟล์สำรอง เพื่อให้การกู้คืนนำกลับมา ไฟล์เป็นข้อความธรรมดา: เก็บไว้ในที่ปลอดภัย")
            "ja" -> listOf("APIキー",
                "オンラインのルート、正確な住所検索、リアルタイム交通情報、鮮明な衛星写真に必要です",
                "APIキーをバックアップファイルに入れ、復元で戻せるようにします。ファイルはプレーンテキストです。安全な場所に保管してください")
            "id" -> listOf("Kunci API",
                "Diperlukan untuk rute online, pencarian alamat yang akurat, lalu lintas langsung, dan satelit yang tajam",
                "Menyimpan kunci API Anda di file cadangan, agar Pulihkan mengembalikannya. File berupa teks biasa: simpan di tempat aman")
            "bg" -> listOf("API ключ",
                "Нужен за онлайн маршрути, точно търсене на адреси, трафик на живо и ясни сателитни снимки",
                "Слага вашите API ключове във файла с резервно копие, за да ги върне Възстановяване. Файлът е обикновен текст: пазете го на сигурно място")
            "sl" -> listOf("Ključ API",
                "Potreben za spletne poti, natančno iskanje naslovov, promet v živo in ostre satelitske slike",
                "Shrani vaše ključe API v varnostno kopijo, da jih Obnovi vrne. Datoteka je navadno besedilo: hranite jo na varnem")
            "ro" -> listOf("Cheie API",
                "Necesară pentru trasee online, căutare precisă de adrese, trafic în timp real și satelit clar",
                "Pune cheile API în fișierul de rezervă, ca Restaurează să le aducă înapoi. Fișierul e text simplu: păstrați-l în siguranță")
            "eu" -> listOf("API gakoa",
                "Beharrezkoa lineako ibilbideetarako, helbide-bilaketa zehatzerako, zuzeneko trafikorako eta satelite garbirako",
                "Zure API gakoak babeskopia-fitxategian jartzen ditu, Leheneratu-k itzul ditzan. Fitxategia testu arrunta da: gorde leku seguruan")
            "zh" -> listOf("API金鑰",
                "線上路線、精準地址搜尋、即時路況和清晰衛星影像都需要它",
                "將你的 API 金鑰放進備份檔，讓「還原」帶回它們。檔案是純文字：請妥善保管")
            "zhhk" -> listOf("API金鑰",
                "網上路線、準確地址搜尋、即時路況同清晰衛星影像都需要佢",
                "將你嘅 API 金鑰放入備份檔，等「還原」帶返佢哋。檔案係純文字：請妥善保管")
            "zhs" -> listOf("API密钥",
                "在线路线、精准地址搜索、实时路况和清晰卫星影像都需要它",
                "把你的 API 密钥放进备份文件，让“恢复”把它们带回来。文件是纯文本：请妥善保管")
            "el" -> listOf("Κλειδί API",
                "Απαιτείται για διαδρομές online, ακριβή αναζήτηση διευθύνσεων, ζωντανή κίνηση και καθαρό δορυφόρο",
                "Βάζει τα κλειδιά API σας στο αρχείο αντιγράφου, ώστε η Επαναφορά να τα επιστρέφει. Το αρχείο είναι απλό κείμενο: φυλάξτε το με ασφάλεια")
            "cs" -> listOf("Klíč API",
                "Potřebný pro online trasy, přesné hledání adres, dopravu v reálném čase a ostrý satelit",
                "Uloží vaše klíče API do souboru zálohy, aby je Obnovit vrátilo. Soubor je prostý text: uchovejte ho v bezpečí")
            "fi" -> listOf("API-avain",
                "Tarvitaan verkkoreitteihin, tarkkaan osoitehakuun, reaaliaikaiseen liikenteeseen ja tarkkaan satelliittikuvaan",
                "Tallentaa API-avaimesi varmuuskopiotiedostoon, jotta Palauta tuo ne takaisin. Tiedosto on pelkkää tekstiä: säilytä se turvassa")
            "sk" -> listOf("Kľúč API",
                "Potrebný na online trasy, presné hľadanie adries, dopravu v reálnom čase a ostrý satelit",
                "Uloží vaše kľúče API do súboru zálohy, aby ich Obnoviť vrátilo. Súbor je obyčajný text: uchovajte ho v bezpečí")
            "da" -> listOf("API-nøgle",
                "Nødvendig til onlineruter, præcis adressesøgning, trafik i realtid og skarp satellit",
                "Lægger dine API-nøgler i sikkerhedskopien, så Gendan bringer dem tilbage. Filen er almindelig tekst: opbevar den sikkert")
            "hr" -> listOf("API ključ",
                "Potreban za online rute, točno pretraživanje adresa, promet uživo i oštar satelit",
                "Sprema vaše API ključeve u datoteku sigurnosne kopije, da ih Vrati vrati. Datoteka je običan tekst: čuvajte je na sigurnom")
            "bs" -> listOf("API ključ",
                "Potreban za online rute, tačnu pretragu adresa, saobraćaj uživo i oštar satelit",
                "Sprema vaše API ključeve u datoteku rezervne kopije, da ih Vrati vrati. Datoteka je običan tekst: čuvajte je na sigurnom")
            "sr" -> listOf("API ključ",
                "Потребан за онлајн руте, тачну претрагу адреса, саобраћај уживо и оштар сателит",
                "Чува ваше API кључеве у датотеци резервне копије, да их Врати врати. Датотека је обичан текст: чувајте је на сигурном")
            "ms" -> listOf("Kunci API",
                "Diperlukan untuk laluan dalam talian, carian alamat yang tepat, trafik langsung dan satelit yang jelas",
                "Meletakkan kunci API anda dalam fail sandaran, supaya Pulihkan membawanya kembali. Fail ialah teks biasa: simpan di tempat selamat")
            "hu" -> listOf("API kulcs",
                "Szükséges az online útvonalakhoz, a pontos címkereséshez, az élő forgalomhoz és az éles műholdképhez",
                "Az API-kulcsaidat a biztonsági mentésbe teszi, hogy a Visszaállítás visszahozza őket. A fájl egyszerű szöveg: tartsd biztonságos helyen")
            "tr" -> listOf("API anahtarı",
                "Çevrimiçi rotalar, doğru adres arama, canlı trafik ve net uydu görüntüsü için gerekir",
                "API anahtarlarınızı yedek dosyasına koyar, böylece Geri yükle onları geri getirir. Dosya düz metindir: güvenli bir yerde saklayın")
            "ar" -> listOf("مفتاح API",
                "مطلوب للمسارات عبر الإنترنت والبحث الدقيق عن العناوين وحركة المرور المباشرة وصور القمر الصناعي الواضحة",
                "يضع مفاتيح API في ملف النسخة الاحتياطية، لتعيدها الاستعادة. الملف نص عادي: احفظه في مكان آمن")
            "he" -> listOf("מפתח API",
                "נדרש למסלולים מקוונים, חיפוש כתובות מדויק, תנועה בזמן אמת ולוויין חד",
                "שם את מפתחות ה-API שלך בקובץ הגיבוי, כדי ששחזור יחזיר אותם. הקובץ הוא טקסט פשוט: שמור אותו במקום בטוח")
            "ur" -> listOf("API کلید",
                "آن لائن راستوں، درست پتے کی تلاش، براہِ راست ٹریفک اور صاف سیٹلائٹ کے لیے ضروری",
                "آپ کی API کلیدیں بیک اپ فائل میں رکھتا ہے، تاکہ بحالی انہیں واپس لائے۔ فائل سادہ متن ہے: اسے محفوظ جگہ رکھیں")
            "sv" -> listOf("API-nyckel",
                "Behövs för onlinerutter, exakt adressökning, trafik i realtid och skarp satellit",
                "Lägger dina API-nycklar i säkerhetskopian, så att Återställ tar tillbaka dem. Filen är vanlig text: förvara den säkert")
            "kn" -> listOf("API ಕೀ",
                "ಆನ್‌ಲೈನ್ ಮಾರ್ಗಗಳು, ನಿಖರ ವಿಳಾಸ ಹುಡುಕಾಟ, ನೇರ ಸಂಚಾರ ಮತ್ತು ಸ್ಪಷ್ಟ ಉಪಗ್ರಹ ಚಿತ್ರಗಳಿಗೆ ಬೇಕು",
                "ನಿಮ್ಮ API ಕೀಗಳನ್ನು ಬ್ಯಾಕಪ್ ಫೈಲ್‌ನಲ್ಲಿ ಇಡುತ್ತದೆ, ಮರುಸ್ಥಾಪನೆ ಅವನ್ನು ಮರಳಿ ತರಲು. ಫೈಲ್ ಸರಳ ಪಠ್ಯ: ಸುರಕ್ಷಿತವಾಗಿ ಇಡಿ")
            "mr" -> listOf("API की",
                "ऑनलाइन मार्ग, अचूक पत्ता शोध, थेट वाहतूक आणि स्पष्ट उपग्रह चित्रांसाठी आवश्यक",
                "तुमच्या API की बॅकअप फाइलमध्ये ठेवते, जेणेकरून पुनर्संचयित त्या परत आणेल. फाइल साधा मजकूर आहे: सुरक्षित ठेवा")
            "nb" -> listOf("API-nøkkel",
                "Trengs for nettruter, nøyaktig adressesøk, sanntidstrafikk og skarp satellitt",
                "Legger API-nøklene dine i sikkerhetskopien, så Gjenopprett henter dem tilbake. Filen er ren tekst: oppbevar den trygt")
            "ru" -> listOf("Ключ API",
                "Нужен для онлайн-маршрутов, точного поиска адресов, пробок в реальном времени и чёткого спутника",
                "Сохраняет ваши ключи API в файл резервной копии, чтобы «Восстановить» вернуло их. Файл — обычный текст: храните его в надёжном месте")
            "uk" -> listOf("API-ключ",
                "Потрібен для онлайн-маршрутів, точного пошуку адрес, заторів у реальному часі та чіткого супутника",
                "Зберігає ваші ключі API у файлі резервної копії, щоб «Відновити» повернуло їх. Файл — звичайний текст: зберігайте його в надійному місці")
            "vi" -> listOf("Khóa API",
                "Cần cho lộ trình trực tuyến, tìm địa chỉ chính xác, giao thông trực tiếp và ảnh vệ tinh sắc nét",
                "Đưa các khóa API của bạn vào tệp sao lưu để Khôi phục mang chúng trở lại. Tệp là văn bản thuần: hãy cất giữ an toàn")
            "ml" -> listOf("API കീ",
                "ഓൺലൈൻ റൂട്ടുകൾ, കൃത്യമായ വിലാസ തിരയൽ, തത്സമയ ട്രാഫിക്, വ്യക്തമായ ഉപഗ്രഹ ചിത്രം എന്നിവയ്ക്ക് ആവശ്യം",
                "നിങ്ങളുടെ API കീകൾ ബാക്കപ്പ് ഫയലിൽ വയ്ക്കുന്നു, പുനഃസ്ഥാപിക്കൽ അവ തിരികെ കൊണ്ടുവരാൻ. ഫയൽ സാധാരണ ടെക്സ്റ്റാണ്: സുരക്ഷിതമായി സൂക്ഷിക്കുക")
            "ta" -> listOf("API விசை",
                "ஆன்லைன் வழிகள், துல்லியமான முகவரித் தேடல், நேரலை போக்குவரத்து மற்றும் தெளிவான செயற்கைக்கோள் படத்திற்குத் தேவை",
                "உங்கள் API விசைகளை காப்புக் கோப்பில் வைக்கிறது, மீட்டமை அவற்றைத் திரும்பக் கொண்டுவர. கோப்பு எளிய உரை: பாதுகாப்பாக வைத்திருங்கள்")
            "te" -> listOf("API కీ",
                "ఆన్‌లైన్ మార్గాలు, ఖచ్చితమైన చిరునామా శోధన, ప్రత్యక్ష ట్రాఫిక్ మరియు స్పష్టమైన ఉపగ్రహ చిత్రాలకు అవసరం",
                "మీ API కీలను బ్యాకప్ ఫైల్‌లో ఉంచుతుంది, పునరుద్ధరణ వాటిని తిరిగి తెచ్చేలా. ఫైల్ సాధారణ పాఠ్యం: సురక్షితంగా ఉంచండి")
            "ko" -> listOf("API 키",
                "온라인 경로, 정확한 주소 검색, 실시간 교통정보, 선명한 위성 사진에 필요합니다",
                "API 키를 백업 파일에 넣어 복원 시 되돌립니다. 파일은 일반 텍스트이니 안전하게 보관하세요")
            "ca" -> listOf("Clau API",
                "Necessària per a rutes en línia, cerca d'adreces precisa, trànsit en directe i satèl·lit nítid",
                "Desa les teves claus API al fitxer de còpia, perquè Restaura les recuperi. El fitxer és text pla: guarda'l en un lloc segur")
            "mk" -> listOf("API клуч",
                "Потребен за онлајн рути, точно пребарување адреси, сообраќај во живо и остар сателит",
                "Ги става вашите API клучеви во резервната датотека, за Врати да ги врати. Датотеката е обичен текст: чувајте ја на безбедно")
            "sq" -> listOf("Çelësi API",
                "I nevojshëm për itinerare online, kërkim të saktë adresash, trafik live dhe satelit të qartë",
                "Vendos çelësat tuaj API në skedarin rezervë, që Rikthe t'i sjellë përsëri. Skedari është tekst i thjeshtë: ruajeni në vend të sigurt")
            else -> return emptyList()
        }
        return listOf("API key" to t[0],
            "Needed for online routes, accurate address search, live traffic and sharp satellite" to t[1],
            "Puts your API keys in the backup file, so Restore brings them back. The file is plain text: keep it somewhere safe" to t[2])
    }
}
