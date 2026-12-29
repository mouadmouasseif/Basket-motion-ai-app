package com.example.core.common

import android.content.Context
import android.content.res.Configuration
import androidx.compose.ui.unit.LayoutDirection
import java.util.Locale

enum class AppLanguage(
    val code: String,
    val label: String,
    val layoutDirection: LayoutDirection
) {
    ENGLISH("en", "English", LayoutDirection.Ltr),
    FRENCH("fr", "Français", LayoutDirection.Ltr),
    ARABIC("ar", "العربية", LayoutDirection.Rtl);

    companion object {
        fun fromCode(code: String?): AppLanguage =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: ENGLISH
    }
}

fun Context.createLocalizedContext(language: AppLanguage): Context {
    val locale = Locale.forLanguageTag(language.code)
    Locale.setDefault(locale)
    val config = Configuration(resources.configuration)
    config.setLocale(locale)
    config.setLayoutDirection(locale)
    return createConfigurationContext(config)
}
