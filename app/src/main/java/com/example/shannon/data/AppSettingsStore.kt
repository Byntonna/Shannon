package com.example.shannon.data

import android.content.Context
import com.example.shannon.domain.model.AppLanguage
import com.example.shannon.domain.model.AppSettings
import com.example.shannon.domain.model.AppThemeMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

private const val KeyThemeMode = "theme_mode"
private const val KeyDynamicColor = "dynamic_color"

class AppSettingsStore(
    private val appContext: Context,
) {
    private val prefs = appContext.getSharedPreferences(SettingsPrefsName, Context.MODE_PRIVATE)

    private val _settings = MutableStateFlow(readInitialSettings())
    val settings: StateFlow<AppSettings> = _settings.asStateFlow()

    fun setThemeMode(mode: AppThemeMode) {
        prefs.edit().putString(KeyThemeMode, mode.storageKey).apply()
        _settings.update { it.copy(themeMode = mode) }
    }

    fun setDynamicColor(enabled: Boolean) {
        prefs.edit().putBoolean(KeyDynamicColor, enabled).apply()
        _settings.update { it.copy(dynamicColor = enabled) }
    }

    fun setLanguage(language: AppLanguage, hostContext: Context = appContext) {
        _settings.update { it.copy(language = language) }
        AppLocaleManager.applyLanguage(hostContext, language)
    }

    fun syncLanguageFromSystem() {
        val currentLanguage = AppLocaleManager.readLanguage(appContext)
        _settings.update { current ->
            if (current.language == currentLanguage) current else current.copy(language = currentLanguage)
        }
    }

    private fun readInitialSettings(): AppSettings {
        val themeMode = AppThemeMode.fromStorageKey(prefs.getString(KeyThemeMode, null))
        val dynamicColor = prefs.getBoolean(KeyDynamicColor, true)
        val language = AppLocaleManager.readLanguage(appContext)
        return AppSettings(
            themeMode = themeMode,
            dynamicColor = dynamicColor,
            language = language,
        )
    }
}
