package com.example.shannon.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

@Immutable
data class ShannonExtendedColors(
    val positive: Color,
    val positiveContainer: Color,
    val onPositiveContainer: Color,
    val warning: Color,
    val warningContainer: Color,
    val onWarningContainer: Color,
    val negative: Color,
    val negativeContainer: Color,
    val onNegativeContainer: Color,
    val neutral: Color,
    val neutralContainer: Color,
    val onNeutralContainer: Color,
)

private val LightShannonColors = ShannonExtendedColors(
    positive = StatusPositiveLight,
    positiveContainer = StatusPositiveContainerLight,
    onPositiveContainer = StatusOnPositiveContainerLight,
    warning = StatusWarningLight,
    warningContainer = StatusWarningContainerLight,
    onWarningContainer = StatusOnWarningContainerLight,
    negative = StatusNegativeLight,
    negativeContainer = StatusNegativeContainerLight,
    onNegativeContainer = StatusOnNegativeContainerLight,
    neutral = StatusNeutralLight,
    neutralContainer = StatusNeutralContainerLight,
    onNeutralContainer = StatusOnNeutralContainerLight,
)

private val DarkShannonColors = ShannonExtendedColors(
    positive = StatusPositiveDark,
    positiveContainer = StatusPositiveContainerDark,
    onPositiveContainer = StatusOnPositiveContainerDark,
    warning = StatusWarningDark,
    warningContainer = StatusWarningContainerDark,
    onWarningContainer = StatusOnWarningContainerDark,
    negative = StatusNegativeDark,
    negativeContainer = StatusNegativeContainerDark,
    onNegativeContainer = StatusOnNegativeContainerDark,
    neutral = StatusNeutralDark,
    neutralContainer = StatusNeutralContainerDark,
    onNeutralContainer = StatusOnNeutralContainerDark,
)

val LocalShannonColors = staticCompositionLocalOf { LightShannonColors }

val MaterialTheme.shannonColors: ShannonExtendedColors
    @Composable
    @ReadOnlyComposable
    get() = LocalShannonColors.current

private val DarkColorScheme = darkColorScheme(
    primary = SlateBlue80,
    onPrimary = SlateBlueOn80,
    primaryContainer = SlateBlueContainer80,
    onPrimaryContainer = SlateBlueOnContainer80,
    secondary = SlateGrey80,
    onSecondary = SlateGreyOn80,
    secondaryContainer = SlateGreyContainer80,
    onSecondaryContainer = SlateGreyOnContainer80,
    tertiary = SlateTint80,
    onTertiary = SlateTintOn80,
)

private val LightColorScheme = lightColorScheme(
    primary = SlateBlue40,
    onPrimary = SlateBlueOn40,
    primaryContainer = SlateBlueContainer40,
    onPrimaryContainer = SlateBlueOnContainer40,
    secondary = SlateGrey40,
    onSecondary = SlateGreyOn40,
    secondaryContainer = SlateGreyContainer40,
    onSecondaryContainer = SlateGreyOnContainer40,
    tertiary = SlateTint40,
    onTertiary = SlateTintOn40,
)

@Composable
fun ShannonTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit,
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }

        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }
    val extendedColors = if (darkTheme) DarkShannonColors else LightShannonColors

    CompositionLocalProvider(LocalShannonColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            content = content,
        )
    }
}
