package com.nutq.arabictts.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.LayoutDirection
import androidx.core.view.WindowCompat
import com.nutq.arabictts.data.model.ThemePreference

private val LightColors = lightColorScheme(
    primary = EmeraldPrimary,
    onPrimary = Color.White,
    primaryContainer = EmeraldContainerLight,
    onPrimaryContainer = EmeraldDeep,
    secondary = BrassSecondary,
    onSecondary = Color.White,
    secondaryContainer = BrassContainerLight,
    onSecondaryContainer = Color(0xFF5A3B09),
    background = AlabasterBg,
    onBackground = InkText,
    surface = CardWhite,
    onSurface = InkText,
    surfaceVariant = SoftStoneSurface,
    onSurfaceVariant = MutedInk,
    outline = BorderWarm,
    outlineVariant = BorderWarm.copy(alpha = 0.65f),
    error = ErrorLight,
    onError = Color.White,
    errorContainer = ErrorContainerLight,
    onErrorContainer = Color(0xFF410002)
)

private val DarkColors = darkColorScheme(
    primary = EmeraldPrimaryDark,
    onPrimary = Color(0xFF043028),
    primaryContainer = EmeraldContainerDark,
    onPrimaryContainer = Color(0xFFA7EFE1),
    secondary = BrassSecondaryDark,
    onSecondary = Color(0xFF3E2900),
    secondaryContainer = BrassContainerDark,
    onSecondaryContainer = Color(0xFFFDE0A6),
    background = ObsidianBg,
    onBackground = MistText,
    surface = StudioCardDark,
    onSurface = MistText,
    surfaceVariant = StudioSurfaceVariantDark,
    onSurfaceVariant = MutedMist,
    outline = BorderDark,
    outlineVariant = BorderDark.copy(alpha = 0.7f),
    error = ErrorDark,
    onError = Color(0xFF690005),
    errorContainer = ErrorContainerDark,
    onErrorContainer = ErrorContainerLight
)

@Composable
fun NutqTheme(
    themePreference: ThemePreference = ThemePreference.SYSTEM,
    content: @Composable () -> Unit
) {
    val isDark = when (themePreference) {
        ThemePreference.SYSTEM -> isSystemInDarkTheme()
        ThemePreference.LIGHT -> false
        ThemePreference.DARK -> true
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                WindowCompat.getInsetsController(window, view).apply {
                    isAppearanceLightStatusBars = !isDark
                    isAppearanceLightNavigationBars = !isDark
                }
            }
        }
    }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        MaterialTheme(
            colorScheme = if (isDark) DarkColors else LightColors,
            typography = NutqTypography,
            content = content
        )
    }
}
