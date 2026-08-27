package com.example.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.material3.Typography
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat

val defaultTypography = Typography()
val sansSerifTypography = Typography(
    displayLarge = defaultTypography.displayLarge.copy(fontFamily = FontFamily.SansSerif),
    displayMedium = defaultTypography.displayMedium.copy(fontFamily = FontFamily.SansSerif),
    displaySmall = defaultTypography.displaySmall.copy(fontFamily = FontFamily.SansSerif),
    headlineLarge = defaultTypography.headlineLarge.copy(fontFamily = FontFamily.SansSerif),
    headlineMedium = defaultTypography.headlineMedium.copy(fontFamily = FontFamily.SansSerif),
    headlineSmall = defaultTypography.headlineSmall.copy(fontFamily = FontFamily.SansSerif),
    titleLarge = defaultTypography.titleLarge.copy(fontFamily = FontFamily.SansSerif),
    titleMedium = defaultTypography.titleMedium.copy(fontFamily = FontFamily.SansSerif),
    titleSmall = defaultTypography.titleSmall.copy(fontFamily = FontFamily.SansSerif),
    bodyLarge = defaultTypography.bodyLarge.copy(fontFamily = FontFamily.SansSerif),
    bodyMedium = defaultTypography.bodyMedium.copy(fontFamily = FontFamily.SansSerif),
    bodySmall = defaultTypography.bodySmall.copy(fontFamily = FontFamily.SansSerif),
    labelLarge = defaultTypography.labelLarge.copy(fontFamily = FontFamily.SansSerif),
    labelMedium = defaultTypography.labelMedium.copy(fontFamily = FontFamily.SansSerif),
    labelSmall = defaultTypography.labelSmall.copy(fontFamily = FontFamily.SansSerif)
)

@Composable
fun ImgMakeTheme(
    themeName: String,
    content: @Composable () -> Unit
) {
    val colorScheme = when (themeName) {
        "DOS Blue" -> darkColorScheme(
            primary = Color.White,
            background = DosBlueBackground,
            surface = DosBlueSurface,
            onPrimary = DosBluePrimary,
            onBackground = Color.White,
            onSurface = Color.White
        )
        "Terminal Green" -> darkColorScheme(
            primary = TerminalGreenPrimary,
            background = TerminalGreenBackground,
            surface = TerminalGreenSurface,
            onPrimary = Color.Black,
            onBackground = TerminalGreenPrimary,
            onSurface = TerminalGreenPrimary
        )
        "Amber" -> darkColorScheme(
            primary = AmberPrimary,
            background = AmberBackground,
            surface = AmberSurface,
            onPrimary = Color.Black,
            onBackground = AmberPrimary,
            onSurface = AmberPrimary
        )
        "Purple" -> darkColorScheme(
            primary = Color.White,
            background = PurpleBackground,
            surface = PurpleSurface,
            onPrimary = PurplePrimary,
            onBackground = Color.White,
            onSurface = Color.White
        )
        "Light" -> lightColorScheme(
            primary = LightPrimary,
            background = LightBackground,
            surface = LightSurface,
            onPrimary = Color.White,
            onBackground = Color.Black,
            onSurface = Color.Black
        )
        else -> lightColorScheme( // Classic Gray
            primary = GrayPrimary,
            background = GrayBackground,
            surface = GraySurface,
            onPrimary = Color.White,
            onBackground = Color.Black,
            onSurface = Color.Black
        )
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            window.statusBarColor = colorScheme.primary.toArgb()
            WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = themeName == "Light" || themeName == "Classic Gray"
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = sansSerifTypography,
        content = content
    )
}
