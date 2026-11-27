package com.example.ui.theme

import android.app.Activity
import android.content.Context
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.core.view.WindowCompat

private const val SAN_FRANCISCO_ASSET_FOLDER = "fonts"
private const val SAN_FRANCISCO_ASSET_FILE = "SanFranciscoDisplay-Regular.ttf"

/**
 * Loads SanFranciscoDisplay-Regular.ttf from app/src/main/assets/fonts/ if present,
 * falling back cleanly to FontFamily.SansSerif until the user adds the .ttf file.
 */
fun resolveAppFontFamily(context: Context): FontFamily {
    val hasCustomFont = runCatching {
        context.assets.list(SAN_FRANCISCO_ASSET_FOLDER)
            ?.contains(SAN_FRANCISCO_ASSET_FILE) == true
    }.getOrDefault(false)

    return if (hasCustomFont) {
        runCatching {
            FontFamily(
                Font(
                    path = "$SAN_FRANCISCO_ASSET_FOLDER/$SAN_FRANCISCO_ASSET_FILE",
                    assetManager = context.assets,
                    weight = FontWeight.Normal
                )
            )
        }.getOrDefault(FontFamily.SansSerif)
    } else {
        FontFamily.SansSerif
    }
}

fun buildAppTypography(fontFamily: FontFamily): Typography {
    val base = Typography()
    return Typography(
        displayLarge = base.displayLarge.copy(fontFamily = fontFamily),
        displayMedium = base.displayMedium.copy(fontFamily = fontFamily),
        displaySmall = base.displaySmall.copy(fontFamily = fontFamily),
        headlineLarge = base.headlineLarge.copy(fontFamily = fontFamily),
        headlineMedium = base.headlineMedium.copy(fontFamily = fontFamily),
        headlineSmall = base.headlineSmall.copy(fontFamily = fontFamily),
        titleLarge = base.titleLarge.copy(fontFamily = fontFamily),
        titleMedium = base.titleMedium.copy(fontFamily = fontFamily),
        titleSmall = base.titleSmall.copy(fontFamily = fontFamily),
        bodyLarge = base.bodyLarge.copy(fontFamily = fontFamily),
        bodyMedium = base.bodyMedium.copy(fontFamily = fontFamily),
        bodySmall = base.bodySmall.copy(fontFamily = fontFamily),
        labelLarge = base.labelLarge.copy(fontFamily = fontFamily),
        labelMedium = base.labelMedium.copy(fontFamily = fontFamily),
        labelSmall = base.labelSmall.copy(fontFamily = fontFamily)
    )
}

@Composable
fun ImgMakeTheme(
    themeName: String,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val appFontFamily = remember(context) { resolveAppFontFamily(context) }
    val appTypography = remember(appFontFamily) { buildAppTypography(appFontFamily) }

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
            WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars =
                themeName == "Light" || themeName == "Classic Gray"
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = appTypography,
        content = content
    )
}
