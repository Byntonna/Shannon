package com.example.shannon.data

import android.app.Activity
import android.app.LocaleManager
import android.content.Context
import android.content.res.Configuration
import android.os.Build
import android.os.LocaleList
import com.example.shannon.domain.model.AppLanguage
import java.util.Locale

internal const val SettingsPrefsName = "shannon_settings"
private const val KeyAppLanguage = "app_language"

object AppLocaleManager {
    fun readLanguage(context: Context): AppLanguage {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val locales = context.getSystemService(LocaleManager::class.java)?.applicationLocales
            if (locales == null || locales.isEmpty) {
                return AppLanguage.System
            }
            return AppLanguage.fromLanguageTag(locales[0]?.toLanguageTag())
        }
        val storedTag = context.getSharedPreferences(SettingsPrefsName, Context.MODE_PRIVATE)
            .getString(KeyAppLanguage, null)
        return AppLanguage.fromLanguageTag(storedTag)
    }

    fun applyLanguage(context: Context, language: AppLanguage) {
        val prefs = context.getSharedPreferences(SettingsPrefsName, Context.MODE_PRIVATE)
        prefs.edit().apply {
            val tag = language.languageTag
            if (tag == null) {
                remove(KeyAppLanguage)
            } else {
                putString(KeyAppLanguage, tag)
            }
        }.apply()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val localeList = language.languageTag?.let(LocaleList::forLanguageTags)
                ?: LocaleList.getEmptyLocaleList()
            context.getSystemService(LocaleManager::class.java)?.applicationLocales = localeList
        } else if (context is Activity) {
            context.recreate()
        }
    }

    fun wrapBaseContext(base: Context): Context {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            return base
        }
        val storedTag = base.getSharedPreferences(SettingsPrefsName, Context.MODE_PRIVATE)
            .getString(KeyAppLanguage, null)
            ?.trim()
            .orEmpty()
        if (storedTag.isEmpty()) {
            return base
        }
        val locale = Locale.forLanguageTag(storedTag)
        val config = Configuration(base.resources.configuration)
        config.setLocale(locale)
        return base.createConfigurationContext(config)
    }
}
