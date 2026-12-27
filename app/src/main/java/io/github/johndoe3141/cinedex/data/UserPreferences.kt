package io.github.johndoe3141.cinedex.data

import android.app.LocaleManager
import android.content.Context
import android.os.Build
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.Locale

/**
 * User-selectable appearance modes for CineDex.
 */
enum class ThemeMode(
    val label: String,
    val description: String
) {
    SYSTEM("System", "Match your Android device theme automatically"),
    LIGHT("Light", "Always use the light color scheme"),
    DARK("Dark", "Always use the dark color scheme")
}

/**
 * A selectable option for Language or Region pickers.
 * An empty code ("") represents automatic detection from Android's system Locale.
 */
data class LocaleOption(
    val code: String,
    val label: String
)

/**
 * Immutable snapshot of all user settings persisted on-device.
 */
data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val languageOverride: String = "", // "" = auto-detect from Android system language
    val regionOverride: String = "",   // "" = auto-detect from Android system country
    val includeAdult: Boolean = false
) {
    /** Effective TMDB language tag (e.g. "en-US", "fr-CA", "ja-JP"). */
    val resolvedLanguage: String
        get() = languageOverride.ifBlank { detectSystemTmdbLanguage() }

    /** Effective ISO 3166-1 alpha-2 region code (e.g. "US", "CA", "GB"). */
    val resolvedRegion: String
        get() = regionOverride.ifBlank { detectSystemRegionCode() }

    val languageDisplayLabel: String
        get() = if (languageOverride.isBlank()) {
            "System Default ($resolvedLanguage)"
        } else {
            SupportedLanguages.firstOrNull { it.code == languageOverride }?.label
                ?: formatLanguageTag(languageOverride)
        }

    val regionDisplayLabel: String
        get() = if (regionOverride.isBlank()) {
            "System Default ($resolvedRegion)"
        } else {
            SupportedRegions.firstOrNull { it.code == regionOverride }?.label
                ?: formatRegionCode(regionOverride)
        }

    companion object {
        fun formatLanguageTag(tag: String): String {
            val display = Locale.forLanguageTag(tag).getDisplayName(Locale.getDefault())
                .takeIf { it.isNotBlank() && !it.equals(tag, ignoreCase = true) }
                ?.replaceFirstChar { it.titlecase(Locale.getDefault()) }
            return if (display != null) "$display ($tag)" else tag
        }

        fun formatRegionCode(code: String): String {
            val upper = code.uppercase(Locale.US)
            val display = Locale.Builder().setRegion(upper).build().getDisplayCountry(Locale.getDefault())
                .takeIf { it.isNotBlank() && !it.equals(upper, ignoreCase = true) }
            return if (display != null) "$display ($upper)" else upper
        }

        /**
         * Reads the true OS-wide system Locale using Android 13+'s LocaleManager.systemLocales,
         * which is unaffected by per-app language overrides.
         * Safely falls back to Locale.getDefault() on older APIs or JVM unit tests.
         */
        private fun trueSystemLocale(context: Context? = null): Locale {
            if (context != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                runCatching {
                    val locales = context.getSystemService(LocaleManager::class.java)?.systemLocales
                    if (locales != null && !locales.isEmpty) {
                        locales[0]?.let { return it }
                    }
                }
            }
            return Locale.getDefault()
        }

        fun detectSystemTmdbLanguage(context: Context? = null): String {
            val locale = trueSystemLocale(context)
            val lang = locale.language.ifBlank { "en" }
            val country = locale.country
            return if (country.isNotBlank()) "$lang-$country" else lang
        }

        fun detectSystemRegionCode(context: Context? = null): String {
            return trueSystemLocale(context).country
                .uppercase(Locale.US)
                .takeIf { it.length == 2 }
                ?: "US"
        }

        val SupportedLanguages = listOf(
            LocaleOption("", "System Default"),
            LocaleOption("en-US", "English (US)"),
            LocaleOption("en-GB", "English (UK)"),
            LocaleOption("es-ES", "Spanish (Spain)"),
            LocaleOption("es-MX", "Spanish (Mexico)"),
            LocaleOption("fr-FR", "French (France)"),
            LocaleOption("fr-CA", "French (Canada)"),
            LocaleOption("de-DE", "German"),
            LocaleOption("it-IT", "Italian"),
            LocaleOption("pt-BR", "Portuguese (Brazil)"),
            LocaleOption("ja-JP", "Japanese"),
            LocaleOption("ko-KR", "Korean"),
            LocaleOption("zh-CN", "Chinese (Simplified)")
        )

        val SupportedRegions = listOf(
            LocaleOption("", "System Default"),
            LocaleOption("US", "United States (US)"),
            LocaleOption("CA", "Canada (CA)"),
            LocaleOption("GB", "United Kingdom (GB)"),
            LocaleOption("AU", "Australia (AU)"),
            LocaleOption("DE", "Germany (DE)"),
            LocaleOption("FR", "France (FR)"),
            LocaleOption("ES", "Spain (ES)"),
            LocaleOption("IT", "Italy (IT)"),
            LocaleOption("MX", "Mexico (MX)"),
            LocaleOption("BR", "Brazil (BR)"),
            LocaleOption("JP", "Japan (JP)"),
            LocaleOption("KR", "South Korea (KR)"),
            LocaleOption("IN", "India (IN)")
        )
    }
}

/**
 * Stores lightweight app settings locally using Android's SharedPreferences
 * and exposes them reactively via StateFlow so the UI and API layer update immediately.
 */
class UserPreferences(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences(
        PREFS_NAME,
        Context.MODE_PRIVATE
    )

    private val _settings = MutableStateFlow(loadSavedSettings())
    val settings: StateFlow<AppSettings> = _settings.asStateFlow()

    val currentSettings: AppSettings
        get() = _settings.value

    fun setThemeMode(mode: ThemeMode) {
        prefs.edit().putString(KEY_THEME_MODE, mode.name).apply()
        _settings.update { it.copy(themeMode = mode) }
    }

    fun setLanguageOverride(languageCode: String) {
        prefs.edit().putString(KEY_LANGUAGE, languageCode).apply()
        _settings.update { it.copy(languageOverride = languageCode) }
    }

    fun setRegionOverride(regionCode: String) {
        prefs.edit().putString(KEY_REGION, regionCode).apply()
        _settings.update { it.copy(regionOverride = regionCode) }
    }

    fun setIncludeAdult(includeAdult: Boolean) {
        prefs.edit().putBoolean(KEY_INCLUDE_ADULT, includeAdult).apply()
        _settings.update { it.copy(includeAdult = includeAdult) }
    }

    private fun loadSavedSettings(): AppSettings {
        val savedTheme = prefs.getString(KEY_THEME_MODE, null)
            ?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() }
            ?: ThemeMode.SYSTEM

        return AppSettings(
            themeMode = savedTheme,
            languageOverride = prefs.getString(KEY_LANGUAGE, "").orEmpty(),
            regionOverride = prefs.getString(KEY_REGION, "").orEmpty(),
            includeAdult = prefs.getBoolean(KEY_INCLUDE_ADULT, false)
        )
    }

    companion object {
        private const val PREFS_NAME = "cinedex_user_prefs"
        private const val KEY_THEME_MODE = "theme_mode"
        private const val KEY_LANGUAGE = "language_override"
        private const val KEY_REGION = "region_override"
        private const val KEY_INCLUDE_ADULT = "include_adult"
    }
}
