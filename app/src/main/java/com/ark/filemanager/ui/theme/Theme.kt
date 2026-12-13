package com.ark.filemanager.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

// ─── Dark Color Scheme ─────────────────────────────────────────────────────────
private val ArkDarkColorScheme = darkColorScheme(
    primary             = ArkViolet,
    onPrimary           = Color.White,
    primaryContainer    = Color(0xFF2A1B6B),
    onPrimaryContainer  = ArkVioletLight,
    secondary           = ArkTeal,
    onSecondary         = Color(0xFF00251E),
    secondaryContainer  = Color(0xFF003829),
    onSecondaryContainer = ArkTealLight,
    tertiary            = ArkRose,
    onTertiary          = Color.White,
    background          = Dark1,
    onBackground        = TextPrimary,
    surface             = Dark2,
    onSurface           = TextPrimary,
    surfaceVariant      = Dark3,
    onSurfaceVariant    = TextSecondary,
    outline             = DarkBorder,
    outlineVariant      = DarkDivider,
    error               = ArkRose,
    onError             = Color.White,
    errorContainer      = Color(0xFF4A0020),
    onErrorContainer    = Color(0xFFFFB3CC),
    inverseSurface      = TextPrimary,
    inverseOnSurface    = Dark1,
    inversePrimary      = ArkVioletDark,
    scrim               = Color(0x80000000),
    surfaceTint         = ArkViolet,
)

// ─── Light Color Scheme ────────────────────────────────────────────────────────
private val ArkLightColorScheme = lightColorScheme(
    primary             = ArkVioletDark,
    onPrimary           = Color.White,
    primaryContainer    = Color(0xFFEBE4FF),
    onPrimaryContainer  = ArkVioletDark,
    secondary           = Color(0xFF007A62),
    onSecondary         = Color.White,
    secondaryContainer  = Color(0xFFB3F5E5),
    onSecondaryContainer = Color(0xFF003829),
    background          = Light1,
    onBackground        = Color(0xFF1A1830),
    surface             = Light0,
    onSurface           = Color(0xFF1A1830),
    surfaceVariant      = Light2,
    onSurfaceVariant    = Color(0xFF4A4860),
    outline             = LightBorder,
    outlineVariant      = LightDivider,
    error               = Color(0xFFD0004A),
    onError             = Color.White,
)

// ─── Theme Composable ──────────────────────────────────────────────────────────
@Composable
fun ArkTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> ArkDarkColorScheme
        else      -> ArkLightColorScheme
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            // Edge-to-edge: transparent system bars
            window.statusBarColor = Color.Transparent.toArgb()
            window.navigationBarColor = Color.Transparent.toArgb()
            WindowCompat.setDecorFitsSystemWindows(window, false)
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !darkTheme
                isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography  = ArkTypography,
        shapes      = ArkShapes,
        content     = content
    )
}
