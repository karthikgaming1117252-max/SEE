package com.karthik.see.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.karthik.see.domain.model.ThemeMode

private val DarkColorScheme = darkColorScheme(
    primary = SeeElectricBlue,
    onPrimary = Color.White,
    primaryContainer = SeeElectricBlueSoft,
    onPrimaryContainer = SeeDarkTextPrimary,
    secondary = SeeSubtleViolet,
    onSecondary = Color.White,
    secondaryContainer = SeeSubtleVioletSoft,
    onSecondaryContainer = SeeDarkTextPrimary,
    background = SeeDarkBackground,
    onBackground = SeeDarkTextPrimary,
    surface = SeeDarkSurface,
    onSurface = SeeDarkTextPrimary,
    surfaceVariant = SeeDarkSurfaceVariant,
    onSurfaceVariant = SeeDarkTextSecondary,
    outline = SeeDarkBorder,
    outlineVariant = SeeDarkBorder.copy(alpha = 0.6f),
    error = SeeError,
    onError = Color.White
)

private val LightColorScheme = lightColorScheme(
    primary = SeeLightPrimary,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDBE7FF),
    onPrimaryContainer = SeeLightTextPrimary,
    secondary = SeeLightSecondary,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFEBE4FF),
    onSecondaryContainer = SeeLightTextPrimary,
    background = SeeLightBackground,
    onBackground = SeeLightTextPrimary,
    surface = SeeLightSurface,
    onSurface = SeeLightTextPrimary,
    surfaceVariant = SeeLightSurfaceVariant,
    onSurfaceVariant = SeeLightTextSecondary,
    outline = SeeLightBorder,
    outlineVariant = SeeLightBorder.copy(alpha = 0.6f),
    error = SeeError,
    onError = Color.White
)

@Composable
fun SeeTheme(
    themeMode: ThemeMode = ThemeMode.DARK,
    content: @Composable () -> Unit
) {
    val darkTheme = when (themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }

    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                WindowCompat.getInsetsController(window, view).apply {
                    isAppearanceLightStatusBars = !darkTheme
                    isAppearanceLightNavigationBars = !darkTheme
                }
            }
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = SeeTypography,
        shapes = SeeShapes,
        content = content
    )
}
