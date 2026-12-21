package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.example.model.AppSettings
import com.example.model.AppThemeMode

val LocalNkColors = staticCompositionLocalOf { DarkNaukriKitColors }
val LocalReadingBaseSp = staticCompositionLocalOf { 16f }

@Composable
fun NaukriKitTheme(
    settings: AppSettings = AppSettings(),
    content: @Composable () -> Unit
) {
    val isDark = settings.theme == AppThemeMode.DARK
    val nkColors = if (isDark) DarkNaukriKitColors else LightNaukriKitColors
    val m3Scheme = if (isDark) {
        darkColorScheme(
            primary = NkOrangeStart,
            onPrimary = Color.White,
            secondary = NkBlueStart,
            onSecondary = Color.White,
            tertiary = NkGold,
            background = nkColors.bg,
            onBackground = nkColors.textPrimary,
            surface = nkColors.surface,
            onSurface = nkColors.textPrimary,
            surfaceVariant = nkColors.surfaceElevated,
            onSurfaceVariant = nkColors.textSecondary,
            outline = nkColors.border,
            error = NkRose,
            onError = Color.White
        )
    } else {
        lightColorScheme(
            primary = NkOrangeStart,
            onPrimary = Color.White,
            secondary = NkBlueStart,
            onSecondary = Color.White,
            tertiary = NkGold,
            background = nkColors.bg,
            onBackground = nkColors.textPrimary,
            surface = nkColors.surface,
            onSurface = nkColors.textPrimary,
            surfaceVariant = nkColors.surfaceElevated,
            onSurfaceVariant = nkColors.textSecondary,
            outline = nkColors.border,
            error = NkRose,
            onError = Color.White
        )
    }

    val typography = buildNaukriKitTypography(settings.fontSize.baseSp)

    CompositionLocalProvider(
        LocalNkColors provides nkColors,
        LocalReadingBaseSp provides settings.fontSize.baseSp
    ) {
        MaterialTheme(
            colorScheme = m3Scheme,
            typography = typography,
            content = content
        )
    }
}
