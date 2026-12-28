package com.headunit.launcher

/** The words for a trip saved for Android Auto (#607). */
internal object I18nSavedTrip {
    private val KEYS = listOf("Save for Android Auto", "Saved for Android Auto", "Saved on your phone")

    fun rows(code: String): List<Pair<String, String>> = WORDS[code]?.let { KEYS.zip(it) }.orEmpty()

    private val WORDS = mapOf(
        "nl" to listOf("Bewaren voor Android Auto", "Bewaard voor Android Auto", "Bewaard op je telefoon"),
        "de" to listOf("Für Android Auto speichern", "Für Android Auto gespeichert", "Auf deinem Handy gespeichert"),
        "fr" to listOf("Garder pour Android Auto", "Gardé pour Android Auto", "Enregistré sur votre téléphone"),
        "es" to listOf("Guardar para Android Auto", "Guardado para Android Auto", "Guardado en tu teléfono"),
        "esar" to listOf("Guardar para Android Auto", "Guardado para Android Auto", "Guardado en tu teléfono"),
        "esmx" to listOf("Guardar para Android Auto", "Guardado para Android Auto", "Guardado en tu teléfono"),
        "it" to listOf("Salva per Android Auto", "Salvato per Android Auto", "Salvato sul telefono"),
        "pt" to listOf("Guardar para o Android Auto", "Guardado para o Android Auto", "Guardado no seu telemóvel"),
        "ptbr" to listOf("Salvar para o Android Auto", "Salvo para o Android Auto", "Salvo no seu celular"),
        "pl" to listOf("Zapisz dla Android Auto", "Zapisano dla Android Auto", "Zapisano w telefonie"),
        "th" to listOf("บันทึกไว้สำหรับ Android Auto", "บันทึกไว้สำหรับ Android Auto แล้ว", "บันทึกไว้ในโทรศัพท์ของคุณ"),
        "ja" to listOf("Android Auto 用に保存", "Android Auto 用に保存済み", "スマートフォンに保存済み"),
        "id" to listOf("Simpan untuk Android Auto", "Disimpan untuk Android Auto", "Disimpan di ponsel Anda"),
        "bg" to listOf("Запазване за Android Auto", "Запазено за Android Auto", "Запазено на телефона ви"),
        "sl" to listOf("Shrani za Android Auto", "Shranjeno za Android Auto", "Shranjeno v telefonu"),
        "ro" to listOf("Salvează pentru Android Auto", "Salvat pentru Android Auto", "Salvat pe telefonul tău"),
        "eu" to listOf("Gorde Android Autorako", "Android Autorako gordeta", "Telefonoan gordeta"),
        "zh" to listOf("儲存供 Android Auto 使用", "已儲存供 Android Auto 使用", "已儲存在你的手機"),
        "zhhk" to listOf("儲存供 Android Auto 使用", "已儲存供 Android Auto 使用", "已儲存在你的手機"),
        "zhs" to listOf("保存供 Android Auto 使用", "已保存供 Android Auto 使用", "已保存在你的手机"),
        "el" to listOf("Αποθήκευση για το Android Auto", "Αποθηκεύτηκε για το Android Auto", "Αποθηκευμένο στο τηλέφωνό σας"),
        "cs" to listOf("Uložit pro Android Auto", "Uloženo pro Android Auto", "Uloženo v telefonu"),
        "fi" to listOf("Tallenna Android Autoa varten", "Tallennettu Android Autoa varten", "Tallennettu puhelimeesi"),
        "sk" to listOf("Uložiť pre Android Auto", "Uložené pre Android Auto", "Uložené v telefóne"),
        "da" to listOf("Gem til Android Auto", "Gemt til Android Auto", "Gemt på din telefon"),
        "hr" to listOf("Spremi za Android Auto", "Spremljeno za Android Auto", "Spremljeno na telefonu"),
        "bs" to listOf("Sačuvaj za Android Auto", "Sačuvano za Android Auto", "Sačuvano na telefonu"),
        "sr" to listOf("Сачувај за Android Auto", "Сачувано за Android Auto", "Сачувано на телефону"),
        "ms" to listOf("Simpan untuk Android Auto", "Disimpan untuk Android Auto", "Disimpan pada telefon anda"),
        "hu" to listOf("Mentés az Android Autóhoz", "Elmentve az Android Autóhoz", "Elmentve a telefonján"),
        "tr" to listOf("Android Auto için kaydet", "Android Auto için kaydedildi", "Telefonunuza kaydedildi"),
        "ar" to listOf("حفظ لـ Android Auto", "محفوظ لـ Android Auto", "محفوظ على هاتفك"),
        "he" to listOf("שמירה עבור Android Auto", "נשמר עבור Android Auto", "נשמר בטלפון שלך"),
        "ur" to listOf("Android Auto کے لیے محفوظ کریں", "Android Auto کے لیے محفوظ ہے", "آپ کے فون پر محفوظ ہے"),
        "sv" to listOf("Spara till Android Auto", "Sparad till Android Auto", "Sparad på din telefon"),
        "kn" to listOf("Android Auto ಗಾಗಿ ಉಳಿಸಿ", "Android Auto ಗಾಗಿ ಉಳಿಸಲಾಗಿದೆ", "ನಿಮ್ಮ ಫೋನ್‌ನಲ್ಲಿ ಉಳಿಸಲಾಗಿದೆ"),
        "mr" to listOf("Android Auto साठी जतन करा", "Android Auto साठी जतन केले", "तुमच्या फोनवर जतन केले"),
        "nb" to listOf("Lagre til Android Auto", "Lagret til Android Auto", "Lagret på telefonen din"),
        "ru" to listOf("Сохранить для Android Auto", "Сохранено для Android Auto", "Сохранено на телефоне"),
        "uk" to listOf("Зберегти для Android Auto", "Збережено для Android Auto", "Збережено на телефоні"),
        "vi" to listOf("Lưu cho Android Auto", "Đã lưu cho Android Auto", "Đã lưu trên điện thoại của bạn"),
        "ml" to listOf("Android Auto-യ്ക്കായി സേവ് ചെയ്യുക", "Android Auto-യ്ക്കായി സേവ് ചെയ്തു", "നിങ്ങളുടെ ഫോണിൽ സേവ് ചെയ്തു"),
        "ta" to listOf("Android Auto-க்காகச் சேமி", "Android Auto-க்காகச் சேமிக்கப்பட்டது", "உங்கள் மொபைலில் சேமிக்கப்பட்டது"),
        "te" to listOf("Android Auto కోసం సేవ్ చేయండి", "Android Auto కోసం సేవ్ చేయబడింది", "మీ ఫోన్‌లో సేవ్ చేయబడింది"),
        "ko" to listOf("Android Auto용으로 저장", "Android Auto용으로 저장됨", "휴대전화에 저장됨"),
        "ca" to listOf("Desa per a Android Auto", "Desat per a Android Auto", "Desat al telèfon"),
        "mk" to listOf("Зачувај за Android Auto", "Зачувано за Android Auto", "Зачувано на вашиот телефон"),
        "sq" to listOf("Ruaj për Android Auto", "U ruajt për Android Auto", "Ruajtur në telefonin tuaj"),
    )
}
