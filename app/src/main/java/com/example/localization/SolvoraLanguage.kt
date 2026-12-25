package com.example.localization

import androidx.compose.ui.unit.LayoutDirection

/**
 * Scalable Language Pack descriptor.
 * Built-in languages: English, Swahili, French, Spanish, Arabic (RTL).
 * Additional languages can be registered dynamically via admin platform_config/global.
 */
data class SolvoraLanguage(
    val code: String,
    val nativeName: String,
    val englishName: String,
    val badge: String,
    val isRtl: Boolean = false,
    val isCustom: Boolean = false
)

object LanguageRegistry {
    val builtIn: List<SolvoraLanguage> = listOf(
        SolvoraLanguage("en", "English", "English", "EN", isRtl = false),
        SolvoraLanguage("sw", "Kiswahili", "Swahili", "SW", isRtl = false),
        SolvoraLanguage("fr", "Français", "French", "FR", isRtl = false),
        SolvoraLanguage("es", "Español", "Spanish", "ES", isRtl = false),
        SolvoraLanguage("ar", "العربية", "Arabic", "AR", isRtl = true)
    )

    /**
     * Parses admin-configured custom language entries in CSV format: "pt:Português:Portuguese,hi:हिन्दी:Hindi:ltr,ur:اردو:Urdu:rtl"
     */
    fun allLanguages(customCsv: String = ""): List<SolvoraLanguage> {
        val extras = customCsv.split(",")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .mapNotNull { entry ->
                val parts = entry.split(":").map { it.trim() }
                if (parts.size >= 2 && parts[0].length in 2..12) {
                    val code = parts[0].lowercase()
                    if (builtIn.any { it.code == code }) return@mapNotNull null
                    val native = parts[1]
                    val english = parts.getOrElse(2) { native }
                    val rtl = parts.getOrElse(3) { "ltr" }.equals("rtl", ignoreCase = true)
                    SolvoraLanguage(
                        code = code,
                        nativeName = native,
                        englishName = english,
                        badge = code.take(2).uppercase(),
                        isRtl = rtl,
                        isCustom = true
                    )
                } else null
            }
        return builtIn + extras
    }

    fun resolve(code: String, customCsv: String = ""): SolvoraLanguage {
        return allLanguages(customCsv).firstOrNull { it.code.equals(code, ignoreCase = true) }
            ?: builtIn.first()
    }

    fun layoutDirection(code: String, customCsv: String = ""): LayoutDirection {
        return if (resolve(code, customCsv).isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
    }
}
