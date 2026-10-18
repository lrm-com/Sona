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

@Composable
fun SonaTheme(settings: SonaSettings, coverSeedColor: Int? = null, content: @Composable () -> Unit) {
    val dark = isSonaDarkTheme(settings)
    val context = LocalContext.current
    val view = LocalView.current
    // 系统莫奈保留系统调色板来源；手动/封面走 HCT 生成。
    val colors = when {
        settings.themeColorSource == ThemeColorSource.MONET &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val monet = if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
            if (dark && settings.amoledBlack) monet.withAmoledBlack() else monet
        }
        settings.themeColorSource == ThemeColorSource.COVER && coverSeedColor != null -> {
            hctColorScheme(Color(coverSeedColor), dark, amoled = dark && settings.amoledBlack)
        }
        else -> seedScheme(settings.seedTheme, dark, amoled = dark && settings.amoledBlack)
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

private fun seedScheme(seed: SeedTheme, dark: Boolean, amoled: Boolean = false): ColorScheme =
    hctColorScheme(Color(seed.argb), dark, amoled)

/** 当前是否处于暗色主题，播放页等局部换肤处需要与全局一致的判断。 */
@Composable
fun isSonaDarkTheme(settings: SonaSettings): Boolean = when (settings.themeMode) {
    ThemeMode.SYSTEM -> isSystemInDarkTheme()
    ThemeMode.LIGHT -> false
    ThemeMode.DARK -> true
}

/**
 * 由单个种子色生成一整套 Material 3 配色（真正 HCT，不是 HSL 近似）。
 *
 * 播放页用它把整页换成"当前封面"的配色（见 PlayerBackdrop）。注意：
 * 详情页/播放页是独立封面主题，不传 [amoled]，AMOLED 只作用于全局主题。
 */
internal fun hctColorScheme(seed: Color, dark: Boolean, amoled: Boolean = false): ColorScheme {
    var palette = hctPalette(seed.toArgb() or (0xFF shl 24), dark)
    if (amoled && dark) palette = palette.withAmoledBlack()
    return palette.toColorScheme(dark)
}

/** AMOLED 纯黑覆盖（莫奈等现成配色也适用）：底色纯黑，抬升容器保留层次。 */
internal fun ColorScheme.withAmoledBlack(): ColorScheme {
    val black = Color(0xFF000000)
    return copy(
        background = black,
        surface = black,
        surfaceDim = black,
        surfaceContainerLowest = black,
    )
}

internal fun SonaPalette.toColorScheme(dark: Boolean): ColorScheme {
    fun c(argb: Long) = Color(argb.toInt())
    return if (!dark) {
        lightColorScheme(
            primary = c(primary),
            onPrimary = c(onPrimary),
            primaryContainer = c(primaryContainer),
            onPrimaryContainer = c(onPrimaryContainer),
            secondary = c(secondary),
            onSecondary = c(onSecondary),
            secondaryContainer = c(secondaryContainer),
            onSecondaryContainer = c(onSecondaryContainer),
            tertiary = c(tertiary),
            onTertiary = c(onTertiary),
            tertiaryContainer = c(tertiaryContainer),
            onTertiaryContainer = c(onTertiaryContainer),
            background = c(background),
            onBackground = c(onBackground),
            surface = c(surface),
            onSurface = c(onSurface),
            surfaceVariant = c(surfaceVariant),
            onSurfaceVariant = c(onSurfaceVariant),
            outline = c(outline),
            outlineVariant = c(outlineVariant),
            surfaceDim = c(surfaceDim),
            surfaceBright = c(surfaceBright),
            surfaceContainerLowest = c(surfaceContainerLowest),
            surfaceContainerLow = c(surfaceContainerLow),
            surfaceContainer = c(surfaceContainer),
            surfaceContainerHigh = c(surfaceContainerHigh),
            surfaceContainerHighest = c(surfaceContainerHighest),
            surfaceTint = c(surfaceTint),
        )
    } else {
        darkColorScheme(
            primary = c(primary),
            onPrimary = c(onPrimary),
            primaryContainer = c(primaryContainer),
            onPrimaryContainer = c(onPrimaryContainer),
            secondary = c(secondary),
            onSecondary = c(onSecondary),
            secondaryContainer = c(secondaryContainer),
            onSecondaryContainer = c(onSecondaryContainer),
            tertiary = c(tertiary),
            onTertiary = c(onTertiary),
            tertiaryContainer = c(tertiaryContainer),
            onTertiaryContainer = c(onTertiaryContainer),
            background = c(background),
            onBackground = c(onBackground),
            surface = c(surface),
            onSurface = c(onSurface),
            surfaceVariant = c(surfaceVariant),
            onSurfaceVariant = c(onSurfaceVariant),
            outline = c(outline),
            outlineVariant = c(outlineVariant),
            surfaceDim = c(surfaceDim),
            surfaceBright = c(surfaceBright),
            surfaceContainerLowest = c(surfaceContainerLowest),
            surfaceContainerLow = c(surfaceContainerLow),
            surfaceContainer = c(surfaceContainer),
            surfaceContainerHigh = c(surfaceContainerHigh),
            surfaceContainerHighest = c(surfaceContainerHighest),
            surfaceTint = c(surfaceTint),
        )
    }
}
