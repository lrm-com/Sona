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
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.graphics.toArgb
import androidx.core.view.WindowCompat
import com.sona.music.data.SeedTheme
import com.sona.music.data.SonaSettings
import com.sona.music.data.ThemeColorSource
import com.sona.music.data.ThemeMode
import androidx.compose.ui.graphics.lerp
import com.sona.music.color.hct.Hct
import com.sona.music.color.palettes.TonalPalette

@Composable
fun SonaTheme(settings: SonaSettings, coverSeedColor: Int? = null, artworkSystemBars: Boolean = false, content: @Composable () -> Unit) {
    val dark = isSonaDarkTheme(settings)
    val context = LocalContext.current
    val view = LocalView.current
    val palette = when {
        settings.themeColorSource == ThemeColorSource.MONET &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        settings.themeColorSource == ThemeColorSource.COVER && coverSeedColor != null -> {
            remember(coverSeedColor, dark) { m3ColorScheme(Color(coverSeedColor), dark) }
        }
        else -> remember(settings.seedTheme, dark) { seedScheme(settings.seedTheme, dark) }
    }
    val colors = globalSurfaceScheme(palette, dark, settings.amoledBackground)
    SideEffect {
        val window = (view.context as? Activity)?.window ?: return@SideEffect
        WindowCompat.getInsetsController(window, view).apply {
            isAppearanceLightStatusBars = !dark && !artworkSystemBars
            isAppearanceLightNavigationBars = !dark && !artworkSystemBars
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

private fun seedScheme(seed: SeedTheme, dark: Boolean): ColorScheme =
    m3ColorScheme(Color(seed.argb), dark)

/** 当前是否处于暗色主题，播放页等局部换肤处需要与全局一致的判断。 */
@Composable
fun isSonaDarkTheme(settings: SonaSettings): Boolean = when (settings.themeMode) {
    ThemeMode.SYSTEM -> isSystemInDarkTheme()
    ThemeMode.LIGHT -> false
    ThemeMode.DARK -> true
}

/**
 * Global surfaces retain the palette's source (including the actual system Monet palette).
 * Tinted, raised surfaces are deliberately distinct from the page canvas. AMOLED only
 * replaces the global lowest layers; page-scoped artwork themes never call this function.
 */
internal fun globalSurfaceScheme(palette: ColorScheme, dark: Boolean, amoled: Boolean): ColorScheme {
    val canvas = if (dark) {
        lerp(palette.surfaceContainer, palette.secondaryContainer, 0.10f)
    } else {
        lerp(palette.surfaceContainerLow, palette.primaryContainer, 0.12f)
    }
    return palette.copy(
        background = if (dark && amoled) Color.Black else canvas,
        surface = if (dark && amoled) Color.Black else canvas,
        surfaceDim = if (dark && amoled) Color.Black else palette.surfaceDim,
        surfaceContainerLowest = if (dark && amoled) Color.Black else palette.surfaceContainerLowest,
    )
}

/** Real CAM16/HCT tones, using Google's Apache-2.0 Material Color Utilities solver. */
internal fun m3ColorScheme(seed: Color, dark: Boolean): ColorScheme {
    val hct = Hct.fromInt(seed.toArgb())
    // An achromatic/missing cover must not invent a saturated blue (or the user's manual color).
    val neutralSeed = hct.chroma < 5.0
    val primary = TonalPalette.fromHueAndChroma(hct.hue, if (neutralSeed) hct.chroma else hct.chroma.coerceIn(40.0, 72.0))
    val secondary = TonalPalette.fromHueAndChroma(hct.hue, if (neutralSeed) hct.chroma else 20.0)
    val tertiary = TonalPalette.fromHueAndChroma(hct.hue + 60.0, if (neutralSeed) hct.chroma else 28.0)
    val neutral = TonalPalette.fromHueAndChroma(hct.hue, if (neutralSeed) hct.chroma else 10.0)
    val variant = TonalPalette.fromHueAndChroma(hct.hue, if (neutralSeed) hct.chroma else 16.0)
    fun TonalPalette.color(tone: Int) = Color(tone(tone))
    return if (dark) {
        darkColorScheme(
            primary = primary.color(80), onPrimary = primary.color(20),
            primaryContainer = primary.color(30), onPrimaryContainer = primary.color(90),
            secondary = secondary.color(80), onSecondary = secondary.color(20),
            secondaryContainer = secondary.color(30), onSecondaryContainer = secondary.color(90),
            tertiary = tertiary.color(80), onTertiary = tertiary.color(20),
            tertiaryContainer = tertiary.color(30), onTertiaryContainer = tertiary.color(90),
            background = neutral.color(12), onBackground = neutral.color(92),
            surface = neutral.color(12), onSurface = neutral.color(92),
            surfaceVariant = variant.color(26), onSurfaceVariant = variant.color(82),
            outline = variant.color(60), outlineVariant = variant.color(35),
            surfaceDim = neutral.color(10), surfaceBright = neutral.color(28),
            surfaceContainerLowest = neutral.color(8), surfaceContainerLow = neutral.color(14),
            surfaceContainer = neutral.color(18), surfaceContainerHigh = neutral.color(22),
            surfaceContainerHighest = neutral.color(26), surfaceTint = primary.color(80),
            inverseSurface = neutral.color(90), inverseOnSurface = neutral.color(20),
            inversePrimary = primary.color(40),
        )
    } else {
        lightColorScheme(
            primary = primary.color(40), onPrimary = primary.color(100),
            primaryContainer = primary.color(90), onPrimaryContainer = primary.color(10),
            secondary = secondary.color(40), onSecondary = secondary.color(100),
            secondaryContainer = secondary.color(90), onSecondaryContainer = secondary.color(10),
            tertiary = tertiary.color(40), onTertiary = tertiary.color(100),
            tertiaryContainer = tertiary.color(90), onTertiaryContainer = tertiary.color(10),
            background = neutral.color(95), onBackground = neutral.color(10),
            surface = neutral.color(95), onSurface = neutral.color(10),
            surfaceVariant = variant.color(88), onSurfaceVariant = variant.color(30),
            outline = variant.color(50), outlineVariant = variant.color(78),
            surfaceDim = neutral.color(86), surfaceBright = neutral.color(98),
            surfaceContainerLowest = neutral.color(98), surfaceContainerLow = neutral.color(95),
            surfaceContainer = neutral.color(92), surfaceContainerHigh = neutral.color(89),
            surfaceContainerHighest = neutral.color(86), surfaceTint = primary.color(40),
            inverseSurface = neutral.color(20), inverseOnSurface = neutral.color(95),
            inversePrimary = primary.color(80),
        )
    }
}
