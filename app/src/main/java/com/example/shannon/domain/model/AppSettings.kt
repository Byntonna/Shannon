package com.example.shannon.domain.model

enum class AppThemeMode(val storageKey: String) {
    System("system"),
    Light("light"),
    Dark("dark"),
    ;

    companion object {
        fun fromStorageKey(value: String?): AppThemeMode {
            val normalized = value?.trim()?.lowercase()
            return entries.firstOrNull { it.storageKey == normalized } ?: System
        }
    }
}

enum class AppLanguage(val languageTag: String?) {
    System(null),
    English("en"),
    Russian("ru"),
    ;

    companion object {
        fun fromLanguageTag(tag: String?): AppLanguage {
            val normalized = tag?.trim()?.lowercase()?.replace('_', '-').orEmpty()
            if (normalized.isEmpty()) return System
            return when {
                normalized == "en" || normalized.startsWith("en-") -> English
                normalized == "ru" || normalized.startsWith("ru-") -> Russian
                else -> System
            }
        }
    }
}

data class AppSettings(
    val themeMode: AppThemeMode = AppThemeMode.System,
    val dynamicColor: Boolean = true,
    val language: AppLanguage = AppLanguage.System,
)
