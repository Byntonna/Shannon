package com.example.shannon

import android.content.Context
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.shannon.data.AppLocaleManager
import com.example.shannon.domain.model.AppThemeMode
import com.example.shannon.presentation.NetworkDiagnosticsRoute
import com.example.shannon.ui.theme.ShannonTheme

class MainActivity : ComponentActivity() {
    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(AppLocaleManager.wrapBaseContext(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val settingsStore = (application as ShannonApplication).appContainer.appSettingsStore
        setContent {
            val settings by settingsStore.settings.collectAsStateWithLifecycle()
            val darkTheme = when (settings.themeMode) {
                AppThemeMode.System -> isSystemInDarkTheme()
                AppThemeMode.Light -> false
                AppThemeMode.Dark -> true
            }

            DisposableEffect(darkTheme) {
                enableEdgeToEdge(
                    statusBarStyle = SystemBarStyle.auto(
                        Color.TRANSPARENT,
                        Color.TRANSPARENT,
                    ) { darkTheme },
                    navigationBarStyle = SystemBarStyle.auto(
                        Color.TRANSPARENT,
                        Color.TRANSPARENT,
                    ) { darkTheme },
                )
                onDispose {}
            }

            ShannonTheme(
                darkTheme = darkTheme,
                dynamicColor = settings.dynamicColor,
            ) {
                NetworkDiagnosticsRoute(
                    applicationContext = applicationContext,
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        (application as ShannonApplication).appContainer.appSettingsStore.syncLanguageFromSystem()
    }
}
