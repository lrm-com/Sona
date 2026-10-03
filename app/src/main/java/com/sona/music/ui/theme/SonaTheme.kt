package com.sona.music.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.graphics.toArgb
import androidx.core.view.WindowCompat
import com.sona.music.data.SeedTheme
import com.sona.music.data.SonaSettings
import com.sona.music.data.ThemeMode

@Composable
fun SonaTheme(settings: SonaSettings, content: @Composable () -> Unit) {
    val dark = when (settings.themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    val context = LocalContext.current
    val view = LocalView.current
    val colors = when {
        settings.dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val dynamic = if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
            enrichDynamicSurfaces(dynamic, dark)
        }
        else -> seedScheme(settings.seedTheme, dark)
    }
    SideEffect {
        val window = (view.context as? Activity)?.window ?: return@SideEffect
        WindowCompat.getInsetsController(window, view).apply {
            isAppearanceLightStatusBars = !dark
            isAppearanceLightNavigationBars = !dark
        }
        window.statusBarColor = Color.Transparent.toArgb()
        window.navigationBarColor = Color.Transparent.toArgb()
    }
    MaterialTheme(colorScheme = animateColorScheme(colors), typography = SonaTypography) {
        CompositionLocalProvider(
            LocalContentColor provides MaterialTheme.colorScheme.onBackground,
            content = content,
        )
    }
}

@Composable
private fun animateColorScheme(target: ColorScheme): ColorScheme {
    val spec = tween<Color>(durationMillis = 350, easing = FastOutSlowInEasing)
    @Composable
    fun color(value: Color) = animateColorAsState(value, animationSpec = spec).value
    return target.copy(
        primary = color(target.primary),
        onPrimary = color(target.onPrimary),
        primaryContainer = color(target.primaryContainer),
        onPrimaryContainer = color(target.onPrimaryContainer),
        secondary = color(target.secondary),
        onSecondary = color(target.onSecondary),
        secondaryContainer = color(target.secondaryContainer),
        onSecondaryContainer = color(target.onSecondaryContainer),
        tertiary = color(target.tertiary),
        onTertiary = color(target.onTertiary),
        tertiaryContainer = color(target.tertiaryContainer),
        onTertiaryContainer = color(target.onTertiaryContainer),
        background = color(target.background),
        onBackground = color(target.onBackground),
        surface = color(target.surface),
        onSurface = color(target.onSurface),
        surfaceVariant = color(target.surfaceVariant),
        onSurfaceVariant = color(target.onSurfaceVariant),
        outline = color(target.outline),
        outlineVariant = color(target.outlineVariant),
        surfaceDim = color(target.surfaceDim),
        surfaceBright = color(target.surfaceBright),
        surfaceContainerLowest = color(target.surfaceContainerLowest),
        surfaceContainerLow = color(target.surfaceContainerLow),
        surfaceContainer = color(target.surfaceContainer),
        surfaceContainerHigh = color(target.surfaceContainerHigh),
        surfaceContainerHighest = color(target.surfaceContainerHighest),
        surfaceTint = color(target.surfaceTint),
    )
}

private data class SeedPalette(
    val lightPrimary: Color,
    val lightPrimaryContainer: Color,
    val lightSecondary: Color,
    val lightTertiary: Color,
    val lightBackground: Color,
    val darkPrimary: Color,
    val darkPrimaryContainer: Color,
    val darkSecondary: Color,
    val darkTertiary: Color,
    val darkBackground: Color,
)

private fun seedScheme(seed: SeedTheme, dark: Boolean): ColorScheme {
    val palette = when (seed) {
        SeedTheme.SKY -> SeedPalette(
            lightPrimary = Color(0xFF176B91),
            lightPrimaryContainer = Color(0xFFC9E7FF),
            lightSecondary = Color(0xFF496370),
            lightTertiary = Color(0xFF77536D),
            lightBackground = Color(0xFFF5FAFE),
            darkPrimary = Color(0xFF8ED1F5),
            darkPrimaryContainer = Color(0xFF004D6B),
            darkSecondary = Color(0xFFB5CAD5),
            darkTertiary = Color(0xFFE6BAD7),
            darkBackground = Color(0xFF0A141A),
        )
        SeedTheme.MINT -> SeedPalette(
            lightPrimary = Color(0xFF08765F),
            lightPrimaryContainer = Color(0xFFA9F2D8),
            lightSecondary = Color(0xFF45675D),
            lightTertiary = Color(0xFF56682E),
            lightBackground = Color(0xFFF3FBF7),
            darkPrimary = Color(0xFF83D9BE),
            darkPrimaryContainer = Color(0xFF005141),
            darkSecondary = Color(0xFFACCFC3),
            darkTertiary = Color(0xFFBDD48E),
            darkBackground = Color(0xFF091511),
        )
        SeedTheme.ROSE -> SeedPalette(
            lightPrimary = Color(0xFFA23455),
            lightPrimaryContainer = Color(0xFFFFD9E1),
            lightSecondary = Color(0xFF76565F),
            lightTertiary = Color(0xFF80551F),
            lightBackground = Color(0xFFFFF7F8),
            darkPrimary = Color(0xFFFFB1C4),
            darkPrimaryContainer = Color(0xFF821D3E),
            darkSecondary = Color(0xFFE5BDC7),
            darkTertiary = Color(0xFFF2BE79),
            darkBackground = Color(0xFF1A0D11),
        )
        SeedTheme.VIOLET -> SeedPalette(
            lightPrimary = Color(0xFF6C49A8),
            lightPrimaryContainer = Color(0xFFEBDCFF),
            lightSecondary = Color(0xFF665A70),
            lightTertiary = Color(0xFF80515E),
            lightBackground = Color(0xFFFCF8FF),
            darkPrimary = Color(0xFFD4BBFF),
            darkPrimaryContainer = Color(0xFF53318E),
            darkSecondary = Color(0xFFD0C2DA),
            darkTertiary = Color(0xFFF2B8C6),
            darkBackground = Color(0xFF140E1A),
        )
        else -> generatedSeedPalette(Color(seed.argb))
    }
    return if (dark) darkSeedScheme(palette) else lightSeedScheme(palette)
}

private fun generatedSeedPalette(seed: Color): SeedPalette {
    val lightBackground = tone(seed, Color(0xFFFAFCFF), 0.045f)
    val darkBackground = tone(seed, Color(0xFF101418), 0.10f)
    return SeedPalette(
        lightPrimary = seed,
        lightPrimaryContainer = tone(seed, Color.White, 0.22f),
        lightSecondary = tone(seed, Color(0xFF53605B), 0.38f),
        lightTertiary = tone(seed, Color(0xFF73576B), 0.34f),
        lightBackground = lightBackground,
        darkPrimary = tone(Color.White, seed, 0.45f),
        darkPrimaryContainer = tone(seed, Color.Black, 0.38f),
        darkSecondary = tone(Color.White, seed, 0.56f),
        darkTertiary = tone(Color.White, seed, 0.62f),
        darkBackground = darkBackground,
    )
}

private fun lightSeedScheme(palette: SeedPalette): ColorScheme {
    val background = palette.lightBackground
    return lightColorScheme(
        primary = palette.lightPrimary,
        onPrimary = Color.White,
        primaryContainer = palette.lightPrimaryContainer,
        onPrimaryContainer = palette.lightPrimary,
        secondary = palette.lightSecondary,
        onSecondary = Color.White,
        secondaryContainer = tone(palette.lightSecondary, background, 0.15f),
        onSecondaryContainer = palette.lightSecondary,
        tertiary = palette.lightTertiary,
        onTertiary = Color.White,
        tertiaryContainer = tone(palette.lightTertiary, background, 0.15f),
        onTertiaryContainer = palette.lightTertiary,
        background = background,
        onBackground = Color(0xFF151D1A),
        surface = tone(palette.lightPrimary, background, 0.025f),
        onSurface = Color(0xFF151D1A),
        surfaceVariant = tone(palette.lightPrimary, background, 0.13f),
        onSurfaceVariant = Color(0xFF3F4945),
        outline = tone(palette.lightPrimary, Color(0xFF68736E), 0.12f),
        outlineVariant = tone(palette.lightPrimary, background, 0.22f),
        surfaceDim = tone(palette.lightPrimary, background, 0.12f),
        surfaceBright = tone(Color.White, background, 0.78f),
        surfaceContainerLowest = tone(Color.White, background, 0.82f),
        surfaceContainerLow = tone(palette.lightPrimary, background, 0.055f),
        surfaceContainer = tone(palette.lightPrimary, background, 0.085f),
        surfaceContainerHigh = tone(palette.lightPrimary, background, 0.12f),
        surfaceContainerHighest = tone(palette.lightPrimary, background, 0.17f),
        surfaceTint = palette.lightPrimary,
    )
}

private fun darkSeedScheme(palette: SeedPalette): ColorScheme {
    val background = palette.darkBackground
    return darkColorScheme(
        primary = palette.darkPrimary,
        onPrimary = Color(0xFF072019),
        primaryContainer = palette.darkPrimaryContainer,
        onPrimaryContainer = palette.darkPrimary,
        secondary = palette.darkSecondary,
        onSecondary = Color(0xFF182B25),
        secondaryContainer = tone(palette.darkSecondary, background, 0.18f),
        onSecondaryContainer = palette.darkSecondary,
        tertiary = palette.darkTertiary,
        onTertiary = Color(0xFF2A2111),
        tertiaryContainer = tone(palette.darkTertiary, background, 0.17f),
        onTertiaryContainer = palette.darkTertiary,
        background = background,
        onBackground = Color(0xFFE4EEE9),
        surface = tone(palette.darkPrimary, background, 0.025f),
        onSurface = Color(0xFFE4EEE9),
        surfaceVariant = tone(palette.darkPrimary, background, 0.17f),
        onSurfaceVariant = Color(0xFFBFCAC5),
        outline = tone(palette.darkPrimary, Color(0xFF89938F), 0.12f),
        outlineVariant = tone(palette.darkPrimary, background, 0.25f),
        surfaceDim = background,
        surfaceBright = tone(palette.darkPrimary, background, 0.19f),
        surfaceContainerLowest = tone(Color.Black, background, 0.18f),
        surfaceContainerLow = tone(palette.darkPrimary, background, 0.06f),
        surfaceContainer = tone(palette.darkPrimary, background, 0.10f),
        surfaceContainerHigh = tone(palette.darkPrimary, background, 0.14f),
        surfaceContainerHighest = tone(palette.darkPrimary, background, 0.19f),
        surfaceTint = palette.darkPrimary,
    )
}

private fun enrichDynamicSurfaces(scheme: ColorScheme, dark: Boolean): ColorScheme {
    val base = scheme.surface
    return scheme.copy(
        background = tone(scheme.primary, scheme.background, if (dark) 0.055f else 0.045f),
        surface = tone(scheme.primary, base, if (dark) 0.035f else 0.025f),
        surfaceVariant = tone(scheme.primary, base, if (dark) 0.18f else 0.13f),
        surfaceContainerLowest = tone(scheme.primary, base, if (dark) 0.025f else 0.015f),
        surfaceContainerLow = tone(scheme.primary, base, if (dark) 0.07f else 0.05f),
        surfaceContainer = tone(scheme.primary, base, if (dark) 0.11f else 0.08f),
        surfaceContainerHigh = tone(scheme.primary, base, if (dark) 0.15f else 0.12f),
        surfaceContainerHighest = tone(scheme.primary, base, if (dark) 0.20f else 0.17f),
        outlineVariant = tone(scheme.primary, scheme.outlineVariant, 0.16f),
        surfaceTint = scheme.primary,
    )
}

private fun tone(foreground: Color, background: Color, alpha: Float): Color =
    foreground.copy(alpha = alpha).compositeOver(background)
