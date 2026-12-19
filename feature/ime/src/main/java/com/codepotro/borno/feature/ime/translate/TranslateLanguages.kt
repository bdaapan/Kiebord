package com.codepotro.borno.feature.ime.translate

/** অনুবাদের একটা ভাষা: কোড (ML Kit ও Google API-র কোডের মতোই), বাংলা নাম, ইংরেজি নাম */
data class TranslateLang(val code: String, val nameBn: String, val nameEn: String)

/** সমর্থিত ১৬টি ভাষা */
object TranslateLanguages {

    val all: List<TranslateLang> = listOf(
        TranslateLang("bn", "বাংলা", "Bangla"),
        TranslateLang("en", "ইংরেজি", "English"),
        TranslateLang("hi", "হিন্দি", "Hindi"),
        TranslateLang("ur", "উর্দু", "Urdu"),
        TranslateLang("ar", "আরবি", "Arabic"),
        TranslateLang("es", "স্প্যানিশ", "Spanish"),
        TranslateLang("fr", "ফরাসি", "French"),
        TranslateLang("zh", "চীনা", "Chinese"),
        TranslateLang("fa", "ফার্সি", "Persian"),
        TranslateLang("tr", "তুর্কি", "Turkish"),
        TranslateLang("ms", "মালয়", "Malay"),
        TranslateLang("de", "জার্মান", "German"),
        TranslateLang("fi", "ফিনিস", "Finnish"),
        TranslateLang("ru", "রুশ", "Russian"),
        TranslateLang("it", "ইতালিয়ান", "Italian"),
        TranslateLang("pl", "পোলিশ", "Polish")
    )

    fun isValid(code: String): Boolean = all.any { it.code == code }

    fun nameBn(code: String): String = all.firstOrNull { it.code == code }?.nameBn ?: code

    fun nameEn(code: String): String = all.firstOrNull { it.code == code }?.nameEn ?: code

    /** Google Cloud Translation-এর কোড (চীনার জন্য zh-CN) */
    fun googleCode(code: String): String = if (code == "zh") "zh-CN" else code
}
