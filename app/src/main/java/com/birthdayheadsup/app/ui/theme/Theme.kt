package com.birthdayheadsup.app.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.birthdayheadsup.app.data.model.AccentColor
import com.birthdayheadsup.app.data.model.ThemeMode

private val lightSchemeCache: Map<AccentColor, ColorScheme> = AccentColor.entries.associateWith { accent ->
    val p = AccentPalettes.getValue(accent)
    lightColorScheme(
        primary = p.lightPrimary,
        onPrimary = Color.White,
        primaryContainer = p.lightContainer,
        onPrimaryContainer = p.lightOnContainer,
        secondary = p.lightSecondary,
        onSecondary = Color.White,
        secondaryContainer = p.lightSecondaryContainer,
        onSecondaryContainer = p.lightOnSecondaryContainer,
        tertiary = GoldTertiary,
        onTertiary = Color.White,
        tertiaryContainer = GoldContainerLight,
        onTertiaryContainer = Color(0xFF78350F),
        background = LightBackground,
        onBackground = LightOnSurface,
        surface = LightSurface,
        onSurface = LightOnSurface,
        surfaceVariant = LightSurfaceVariant,
        onSurfaceVariant = LightOnSurfaceVariant,
        surfaceContainerLowest = Color.White,
        surfaceContainerLow = LightSurfaceContainer,
        surfaceContainer = LightSurfaceVariant,
        surfaceContainerHigh = Color(0xFFECEDF3),
        outline = LightOutline,
        outlineVariant = Color(0xFFF1F2F6),
        error = Color(0xFFDC2626),
        onError = Color.White
    )
}

private val darkSchemeCache: Map<AccentColor, ColorScheme> = AccentColor.entries.associateWith { accent ->
    val p = AccentPalettes.getValue(accent)
    darkColorScheme(
        primary = p.darkPrimary,
        onPrimary = p.darkOnPrimary,
        primaryContainer = p.darkContainer,
        onPrimaryContainer = p.darkOnContainer,
        secondary = p.darkSecondary,
        onSecondary = p.darkOnSecondary,
        secondaryContainer = p.darkSecondaryContainer,
        onSecondaryContainer = p.darkOnSecondaryContainer,
        tertiary = GoldTertiaryDark,
        onTertiary = Color(0xFF451A03),
        tertiaryContainer = GoldContainerDark,
        onTertiaryContainer = Color(0xFFFEF3C7),
        background = DarkBackground,
        onBackground = DarkOnSurface,
        surface = DarkSurface,
        onSurface = DarkOnSurface,
        surfaceVariant = DarkSurfaceVariant,
        onSurfaceVariant = DarkOnSurfaceVariant,
        surfaceContainerLowest = Color(0xFF0A0B0F),
        surfaceContainerLow = DarkSurface,
        surfaceContainer = DarkSurfaceContainer,
        surfaceContainerHigh = DarkSurfaceVariant,
        outline = DarkOutline,
        outlineVariant = Color(0xFF242736),
        error = Color(0xFFF87171),
        onError = Color(0xFF450A0A)
    )
}

fun lightColorsFor(accent: AccentColor): ColorScheme = lightSchemeCache.getValue(accent)
fun darkColorsFor(accent: AccentColor): ColorScheme = darkSchemeCache.getValue(accent)

val LightColors: ColorScheme = lightColorsFor(AccentColor.DEFAULT)
val DarkColors: ColorScheme = darkColorsFor(AccentColor.DEFAULT)

@Composable
fun BirthdayHeadsUpTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    accentColor: AccentColor = AccentColor.DEFAULT,
    content: @Composable () -> Unit
) {
    val darkTheme = when (themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val colors = if (darkTheme) darkColorsFor(accentColor) else lightColorsFor(accentColor)

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = !darkTheme
                controller.isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    MaterialTheme(
        colorScheme = colors,
        typography = AppTypography,
        content = content
    )
}
