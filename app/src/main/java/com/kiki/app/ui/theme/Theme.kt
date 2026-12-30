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
import com.kiki.app.data.model.AccentPalette
import com.kiki.app.data.model.ThemeMode
import com.kiki.app.data.model.primaryColor
import com.kiki.app.data.model.softColor

val KikiShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp)
)

@Composable
fun KikiTheme(
    themeMode: ThemeMode = ThemeMode.LIGHT,
    accentPalette: AccentPalette = AccentPalette.ROSE,
    content: @Composable () -> Unit
) {
    val useDarkTheme = when (themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }

    val accentPrimary = accentPalette.primaryColor(useDarkTheme)
    val accentSoft = accentPalette.softColor(useDarkTheme)

    val colorScheme = if (useDarkTheme) {
        darkColorScheme(
            primary = accentPrimary,
            onPrimary = Color(0xFF1B1523),
            primaryContainer = accentSoft,
            onPrimaryContainer = CreamInkDark,
            secondary = DarkLavender,
            onSecondary = Color(0xFF1B1523),
            secondaryContainer = Color(0xFF2D2545),
            onSecondaryContainer = CreamInkDark,
            tertiary = DarkSage,
            onTertiary = Color(0xFF102A1C),
            tertiaryContainer = Color(0xFF1F382B),
            onTertiaryContainer = CreamInkDark,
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
    } else {
        lightColorScheme(
            primary = accentPrimary,
            onPrimary = Color.White,
            primaryContainer = accentSoft,
            onPrimaryContainer = CharcoalInk,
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
    }

    val baseExtended = if (useDarkTheme) DarkKikiColors else LightKikiColors
    val extendedColors = baseExtended.copy(
        blush = accentPrimary,
        blushSoft = accentSoft
    )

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
