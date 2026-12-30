package com.kiki.app.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.kiki.app.data.model.ThemeMode

private val LightColorScheme = lightColorScheme(
    primary = BlushPinkDeep,
    onPrimary = Color.White,
    primaryContainer = BlushPinkSoft,
    onPrimaryContainer = Color(0xFF4A192C),
    secondary = LavenderDeep,
    onSecondary = Color.White,
    secondaryContainer = LavenderSoft,
    onSecondaryContainer = Color(0xFF2B1E5C),
    tertiary = SageGreenDeep,
    onTertiary = Color.White,
    tertiaryContainer = SageGreenSoft,
    onTertiaryContainer = Color(0xFF1B432C),
    background = CreamBackground,
    onBackground = CharcoalInk,
    surface = CreamSurface,
    onSurface = CharcoalInk,
    surfaceVariant = CreamSurfaceVariant,
    onSurfaceVariant = MutedPlumInk,
    outline = SoftOutlineLight,
    error = Color(0xFFD14F69),
    onError = Color.White
)

private val DarkColorScheme = darkColorScheme(
    primary = DarkBlush,
    onPrimary = Color(0xFF3E1023),
    primaryContainer = Color(0xFF4A2537),
    onPrimaryContainer = Color(0xFFFFDCE9),
    secondary = DarkLavender,
    onSecondary = Color(0xFF24184A),
    secondaryContainer = Color(0xFF33294F),
    onSecondaryContainer = Color(0xFFECE6FF),
    tertiary = DarkSage,
    onTertiary = Color(0xFF103320),
    tertiaryContainer = Color(0xFF223C2F),
    onTertiaryContainer = Color(0xFFDCF5E5),
    background = DarkPlumBackground,
    onBackground = CreamInkDark,
    surface = DarkPlumSurface,
    onSurface = CreamInkDark,
    surfaceVariant = DarkPlumSurfaceVariant,
    onSurfaceVariant = MutedLavenderInkDark,
    outline = SoftOutlineDark,
    error = Color(0xFFF28CA0),
    onError = Color(0xFF490E1D)
)

val KikiShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp)
)

@Composable
fun KikiTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit
) {
    val useDarkTheme = when (themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }

    val colorScheme = if (useDarkTheme) DarkColorScheme else LightColorScheme
    val extendedColors = if (useDarkTheme) DarkKikiColors else LightKikiColors

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                window.statusBarColor = colorScheme.background.toArgb()
                window.navigationBarColor = colorScheme.surface.toArgb()
                WindowCompat.getInsetsController(window, view).apply {
                    isAppearanceLightStatusBars = !useDarkTheme
                    isAppearanceLightNavigationBars = !useDarkTheme
                }
            }
        }
    }

    CompositionLocalProvider(LocalKikiColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = KikiTypography,
            shapes = KikiShapes,
            content = content
        )
    }
}
