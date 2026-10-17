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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.graphics.toArgb
import androidx.core.view.WindowCompat
import com.sona.music.data.SeedTheme
import com.sona.music.data.SonaSettings
import com.sona.music.data.ThemeColorSource
import com.sona.music.data.ThemeMode
import kotlin.math.abs
import kotlin.math.pow

@Composable
fun SonaTheme(settings: SonaSettings, coverSeedColor: Int? = null, content: @Composable () -> Unit) {
    val dark = isSonaDarkTheme(settings)
    val context = LocalContext.current
    val view = LocalView.current
    val colors = when {
        settings.themeColorSource == ThemeColorSource.MONET &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        settings.themeColorSource == ThemeColorSource.COVER && coverSeedColor != null -> {
            m3ColorScheme(Color(coverSeedColor), dark)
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
 * 由单个种子色生成一整套 Material 3 配色。
 *
 * 与 coriander_player 的 `ColorScheme.fromImageProvider` 思路一致：不是只取一个主色，
 * 而是让 primary/secondary/tertiary/neutral 全部由种子色派生，亮暗各一套。
 * 播放页用它把整页换成"当前封面"的配色（见 PlayerBackdrop）。
 */
internal fun m3ColorScheme(seed: Color, dark: Boolean): ColorScheme {
    val hsl = rgbToHsl(seed.red, seed.green, seed.blue)
    val hue = hsl[0]
    val chroma = hsl[1].coerceIn(0.36f, 0.90f)
    val secondaryChroma = (chroma * 0.36f).coerceAtLeast(0.12f)
    val tertiaryChroma = (chroma * 0.55f).coerceAtLeast(0.16f)
    val neutralChroma = (chroma * 0.07f).coerceIn(0.018f, 0.055f)
    val neutralVariantChroma = (chroma * 0.10f).coerceIn(0.025f, 0.075f)
    val tertiaryHue = hue + 60f

    fun tone(t: Float, c: Float) = hslToColor(hue, c, toneToLightness(t))
    fun tertiaryTone(t: Float) = hslToColor(tertiaryHue, tertiaryChroma, toneToLightness(t))
    fun neutral(t: Float) = hslToColor(hue, neutralChroma, toneToLightness(t))
    fun neutralVariant(t: Float) = hslToColor(hue, neutralVariantChroma, toneToLightness(t))

    return if (!dark) {
        lightColorScheme(
            primary = tone(40f, chroma),
            onPrimary = Color.White,
            primaryContainer = tone(90f, chroma * 0.45f),
            onPrimaryContainer = tone(10f, chroma),
            secondary = tone(40f, secondaryChroma),
            onSecondary = Color.White,
            secondaryContainer = tone(90f, secondaryChroma * 0.6f),
            onSecondaryContainer = tone(10f, secondaryChroma),
            tertiary = tertiaryTone(40f),
            onTertiary = Color.White,
            tertiaryContainer = tertiaryTone(90f),
            onTertiaryContainer = tertiaryTone(10f),
            background = neutral(99f),
            onBackground = neutralVariant(10f),
            surface = neutral(99f),
            onSurface = neutralVariant(10f),
            surfaceVariant = neutralVariant(90f),
            onSurfaceVariant = neutralVariant(30f),
            outline = neutralVariant(50f),
            outlineVariant = neutralVariant(80f),
            surfaceDim = neutral(87f),
            surfaceBright = neutral(98f),
            surfaceContainerLowest = neutral(100f),
            surfaceContainerLow = neutral(96f),
            surfaceContainer = neutral(94f),
            surfaceContainerHigh = neutral(92f),
            surfaceContainerHighest = neutral(90f),
            surfaceTint = tone(40f, chroma),
        )
    } else {
        darkColorScheme(
            primary = tone(80f, chroma),
            onPrimary = tone(20f, chroma),
            primaryContainer = tone(30f, chroma),
            onPrimaryContainer = tone(90f, chroma * 0.45f),
            secondary = tone(80f, secondaryChroma),
            onSecondary = tone(20f, secondaryChroma),
            secondaryContainer = tone(30f, secondaryChroma),
            onSecondaryContainer = tone(90f, secondaryChroma * 0.6f),
            tertiary = tertiaryTone(80f),
            onTertiary = tertiaryTone(20f),
            tertiaryContainer = tertiaryTone(30f),
            onTertiaryContainer = tertiaryTone(90f),
            background = neutral(6f),
            onBackground = neutralVariant(90f),
            surface = neutral(10f),
            onSurface = neutralVariant(90f),
            surfaceVariant = neutralVariant(22f),
            onSurfaceVariant = neutralVariant(80f),
            outline = neutralVariant(60f),
            outlineVariant = neutralVariant(30f),
            surfaceDim = neutral(6f),
            surfaceBright = neutral(24f),
            surfaceContainerLowest = neutral(4f),
            surfaceContainerLow = neutral(10f),
            surfaceContainer = neutral(12f),
            surfaceContainerHigh = neutral(17f),
            surfaceContainerHighest = neutral(22f),
            surfaceTint = tone(80f, chroma),
        )
    }
}

/** M3 tone(0..100) → HSL 亮度，1.15 次幂近似 HCT tone 曲线。 */
private fun toneToLightness(tone: Float): Float =
    (tone.coerceIn(0f, 100f) / 100f).pow(1.15f)

private fun rgbToHsl(r: Float, g: Float, b: Float): FloatArray {
    val max = maxOf(r, g, b)
    val min = minOf(r, g, b)
    val lightness = (max + min) / 2f
    val delta = max - min
    if (delta <= 0f) return floatArrayOf(0f, 0f, lightness)
    val saturation = delta / (1f - abs(2f * lightness - 1f)).coerceAtLeast(0.0001f)
    val hue = when (max) {
        r -> ((g - b) / delta) % 6f
        g -> (b - r) / delta + 2f
        else -> (r - g) / delta + 4f
    } * 60f
    return floatArrayOf((hue + 360f) % 360f, saturation.coerceIn(0f, 1f), lightness)
}

private fun hslToColor(hue: Float, saturation: Float, lightness: Float): Color {
    val h = ((hue % 360f) + 360f) % 360f
    val s = saturation.coerceIn(0f, 1f)
    val l = lightness.coerceIn(0f, 1f)
    val c = (1f - abs(2f * l - 1f)) * s
    val x = c * (1f - abs((h / 60f) % 2f - 1f))
    val m = l - c / 2f
    val (r, g, b) = when {
        h < 60f -> Triple(c, x, 0f)
        h < 120f -> Triple(x, c, 0f)
        h < 180f -> Triple(0f, c, x)
        h < 240f -> Triple(0f, x, c)
        h < 300f -> Triple(x, 0f, c)
        else -> Triple(c, 0f, x)
    }
    return Color((r + m).coerceIn(0f, 1f), (g + m).coerceIn(0f, 1f), (b + m).coerceIn(0f, 1f))
}
