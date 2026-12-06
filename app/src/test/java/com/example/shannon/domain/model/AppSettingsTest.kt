package com.example.shannon.domain.model

import org.junit.Assert.assertEquals
import org.junit.Test

class AppSettingsTest {

    @Test
    fun `theme mode parses stored keys case-insensitively with system fallback`() {
        assertEquals(AppThemeMode.System, AppThemeMode.fromStorageKey("system"))
        assertEquals(AppThemeMode.Light, AppThemeMode.fromStorageKey("light"))
        assertEquals(AppThemeMode.Dark, AppThemeMode.fromStorageKey(" DARK "))
        assertEquals(AppThemeMode.System, AppThemeMode.fromStorageKey("amoled"))
        assertEquals(AppThemeMode.System, AppThemeMode.fromStorageKey(null))
    }

    @Test
    fun `language parses BCP-47 tags and regional variants with system fallback`() {
        assertEquals(AppLanguage.English, AppLanguage.fromLanguageTag("en"))
        assertEquals(AppLanguage.English, AppLanguage.fromLanguageTag("en-US"))
        assertEquals(AppLanguage.English, AppLanguage.fromLanguageTag("EN_gb"))
        assertEquals(AppLanguage.Russian, AppLanguage.fromLanguageTag("ru"))
        assertEquals(AppLanguage.Russian, AppLanguage.fromLanguageTag("ru-RU"))
        assertEquals(AppLanguage.System, AppLanguage.fromLanguageTag(""))
        assertEquals(AppLanguage.System, AppLanguage.fromLanguageTag(null))
        assertEquals(AppLanguage.System, AppLanguage.fromLanguageTag("de-DE"))
    }
}
