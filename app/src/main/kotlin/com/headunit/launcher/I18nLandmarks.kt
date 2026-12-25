package com.headunit.launcher

/** The MapLibre test map's credit line for the 3D landmark models. Each language: the 1 string of [en]. */
internal object I18nLandmarks {
    private val en: List<String> = listOf(
        "Landmark models by Codriver (CC BY 4.0). Map data © OpenStreetMap contributors",
    )

    private val t: Map<String, List<String>> get() = mapOf(
        "nl" to listOf("Modellen van bezienswaardigheden door Codriver (CC BY 4.0). Kaartgegevens © OpenStreetMap-bijdragers"),
        "de" to listOf("Modelle der Wahrzeichen von Codriver (CC BY 4.0). Kartendaten © OpenStreetMap-Mitwirkende"),
        "fr" to listOf("Modèles de monuments par Codriver (CC BY 4.0). Données cartographiques © contributeurs d'OpenStreetMap"),
        "es" to listOf("Modelos de monumentos de Codriver (CC BY 4.0). Datos del mapa © colaboradores de OpenStreetMap"),
        "it" to listOf("Modelli dei monumenti di Codriver (CC BY 4.0). Dati della mappa © collaboratori di OpenStreetMap"),
        "pt" to listOf("Modelos de monumentos da Codriver (CC BY 4.0). Dados do mapa © colaboradores do OpenStreetMap"),
        "ptbr" to listOf("Modelos de monumentos da Codriver (CC BY 4.0). Dados do mapa © colaboradores do OpenStreetMap"),
        "pl" to listOf("Modele zabytków: Codriver (CC BY 4.0). Dane mapy © współtwórcy OpenStreetMap"),
        "th" to listOf("โมเดลสถานที่สำคัญโดย Codriver (CC BY 4.0) ข้อมูลแผนที่ © ผู้ร่วมสร้าง OpenStreetMap"),
        "ja" to listOf("ランドマークのモデル: Codriver (CC BY 4.0)。地図データ © OpenStreetMap contributors"),
        "id" to listOf("Model landmark oleh Codriver (CC BY 4.0). Data peta © kontributor OpenStreetMap"),
        "bg" to listOf("Модели на забележителности от Codriver (CC BY 4.0). Картови данни © сътрудниците на OpenStreetMap"),
        "sl" to listOf("Modeli znamenitosti: Codriver (CC BY 4.0). Podatki zemljevida © sodelavci OpenStreetMap"),
        "ro" to listOf("Modele de obiective de Codriver (CC BY 4.0). Date cartografice © contribuitorii OpenStreetMap"),
        "eu" to listOf("Mugarrien ereduak: Codriver (CC BY 4.0). Maparen datuak © OpenStreetMapen laguntzaileak"),
        "zh" to listOf("地標模型：Codriver（CC BY 4.0）。地圖資料 © OpenStreetMap 貢獻者"),
        "zhhk" to listOf("地標模型：Codriver（CC BY 4.0）。地圖資料 © OpenStreetMap 貢獻者"),
        "zhs" to listOf("地标模型：Codriver（CC BY 4.0）。地图数据 © OpenStreetMap 贡献者"),
        "el" to listOf("Μοντέλα αξιοθέατων από τη Codriver (CC BY 4.0). Δεδομένα χάρτη © συνεισφέροντες του OpenStreetMap"),
        "cs" to listOf("Modely památek: Codriver (CC BY 4.0). Mapová data © přispěvatelé OpenStreetMap"),
        "fi" to listOf("Nähtävyysmallit: Codriver (CC BY 4.0). Karttatiedot © OpenStreetMapin tekijät"),
        "sk" to listOf("Modely pamiatok: Codriver (CC BY 4.0). Mapové údaje © prispievatelia OpenStreetMap"),
        "da" to listOf("Modeller af seværdigheder af Codriver (CC BY 4.0). Kortdata © OpenStreetMap-bidragydere"),
        "hr" to listOf("Modeli znamenitosti: Codriver (CC BY 4.0). Podaci karte © suradnici OpenStreetMapa"),
        "bs" to listOf("Modeli znamenitosti: Codriver (CC BY 4.0). Podaci karte © saradnici OpenStreetMapa"),
        "sr" to listOf("Modeli znamenitosti: Codriver (CC BY 4.0). Podaci karte © saradnici OpenStreetMapa"),
        "ms" to listOf("Model mercu tanda oleh Codriver (CC BY 4.0). Data peta © penyumbang OpenStreetMap"),
        "hu" to listOf("Nevezetességek modelljei: Codriver (CC BY 4.0). Térképadatok © az OpenStreetMap közreműködői"),
        "tr" to listOf("Simge yapı modelleri: Codriver (CC BY 4.0). Harita verileri © OpenStreetMap katkıda bulunanlar"),
        "ar" to listOf("نماذج المعالم من Codriver (CC BY 4.0). بيانات الخريطة © مساهمو OpenStreetMap"),
        "he" to listOf("דגמי ציוני הדרך מאת Codriver ‏(CC BY 4.0). נתוני המפה © תורמי OpenStreetMap"),
        "ur" to listOf("نشانیوں کے ماڈلز Codriver کی طرف سے (CC BY 4.0)۔ نقشے کا ڈیٹا © OpenStreetMap کے معاونین"),
        "sv" to listOf("Modeller av sevärdheter av Codriver (CC BY 4.0). Kartdata © OpenStreetMap-bidragsgivare"),
        "kn" to listOf("ಹೆಗ್ಗುರುತು ಮಾದರಿಗಳು: Codriver (CC BY 4.0). ನಕ್ಷೆ ಡೇಟಾ © OpenStreetMap ಕೊಡುಗೆದಾರರು"),
        "mr" to listOf("खुणांचे मॉडेल: Codriver (CC BY 4.0). नकाशा डेटा © OpenStreetMap योगदानकर्ते"),
        "nb" to listOf("Modeller av severdigheter av Codriver (CC BY 4.0). Kartdata © OpenStreetMap-bidragsytere"),
        "ru" to listOf("Модели достопримечательностей: Codriver (CC BY 4.0). Данные карты © участники OpenStreetMap"),
        "uk" to listOf("Моделі пам'яток: Codriver (CC BY 4.0). Дані мапи © учасники OpenStreetMap"),
        "vi" to listOf("Mô hình địa danh của Codriver (CC BY 4.0). Dữ liệu bản đồ © những người đóng góp OpenStreetMap"),
        "ml" to listOf("ലാൻഡ്മാർക്ക് മോഡലുകൾ: Codriver (CC BY 4.0). മാപ്പ് ഡാറ്റ © OpenStreetMap സംഭാവകർ"),
        "ta" to listOf("அடையாளச் சின்ன மாதிரிகள்: Codriver (CC BY 4.0). வரைபடத் தரவு © OpenStreetMap பங்களிப்பாளர்கள்"),
        "te" to listOf("ల్యాండ్‌మార్క్ మోడళ్లు: Codriver (CC BY 4.0). మ్యాప్ డేటా © OpenStreetMap కంట్రిబ్యూటర్లు"),
        "ko" to listOf("랜드마크 모델: Codriver (CC BY 4.0). 지도 데이터 © OpenStreetMap 기여자"),
        "ca" to listOf("Models de monuments de Codriver (CC BY 4.0). Dades del mapa © col·laboradors d'OpenStreetMap"),
        "mk" to listOf("Модели на знаменитости од Codriver (CC BY 4.0). Податоци за картата © соработници на OpenStreetMap"),
        "sq" to listOf("Modelet e pikave të referimit nga Codriver (CC BY 4.0). Të dhënat e hartës © kontribuuesit e OpenStreetMap"),
        "esar" to listOf("Modelos de monumentos de Codriver (CC BY 4.0). Datos del mapa © colaboradores de OpenStreetMap"),
        "esmx" to listOf("Modelos de monumentos de Codriver (CC BY 4.0). Datos del mapa © colaboradores de OpenStreetMap"),
    )

    fun rows(code: String): List<Pair<String, String>> = t[code]?.let { en.zip(it) } ?: emptyList()
}
