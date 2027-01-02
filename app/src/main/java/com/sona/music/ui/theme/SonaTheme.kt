// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 lrm-com

package com.sona.music.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalRippleConfiguration
import androidx.compose.material.ripple.RippleAlpha
import androidx.compose.material3.RippleConfiguration
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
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
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.graphics.toArgb
import androidx.core.view.WindowCompat
import com.sona.music.data.SonaSettings
import com.sona.music.data.ThemeColorSource
import com.sona.music.data.ThemeMode
import com.sona.music.color.hct.Hct
import com.sona.music.color.palettes.TonalPalette

internal val LocalCoverThemeSeed = androidx.compose.runtime.staticCompositionLocalOf<Int?> { null }

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun SonaTheme(settings: SonaSettings, coverSeedColor: Int? = null, artworkSystemBars: Boolean = false, content: @Composable () -> Unit) {
    val dark = isSonaDarkTheme(settings)
    val context = LocalContext.current
    val view = LocalView.current
    val configuration = LocalConfiguration.current
    // 自定义种子色优先于预设：它是用户在"色彩方案 → 自定义"里挑的颜色。
    val activeSeed = remember(settings.customSeedArgb, settings.seedTheme) {
        settings.customSeedArgb ?: settings.seedTheme.argb.toInt()
    }
    val palette = remember(settings.themeColorSource, activeSeed, coverSeedColor, dark, context, configuration) {
        when {
            settings.themeColorSource == ThemeColorSource.MONET && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S ->
                if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
            settings.themeColorSource == ThemeColorSource.COVER && coverSeedColor != null ->
                m3ColorScheme(Color(coverSeedColor), dark)
            else -> m3ColorScheme(Color(activeSeed), dark)
        }
    }
    val colors = remember(palette, dark, settings.amoledBackground, settings.themeColorSource, coverSeedColor, activeSeed) {
        // 封面与莫奈/手动统一走同一条表面阶梯（封面只贡献种子色板：primary/容器等强调位），
        // 不再用画布覆写；手动取色仍用 chroma 0 的纯中性背景，其余 ≤3。
        globalSurfaceScheme(
            palette, dark, settings.amoledBackground,
            neutralCap = if (settings.themeColorSource == ThemeColorSource.MANUAL) 0.0 else 3.0,
        )
    }
    SideEffect {
        val window = (view.context as? Activity)?.window ?: return@SideEffect
        WindowCompat.getInsetsController(window, view).apply {
            isAppearanceLightStatusBars = !dark && !artworkSystemBars
            isAppearanceLightNavigationBars = !dark && !artworkSystemBars
        }
        window.statusBarColor = Color.Transparent.toArgb()
        window.navigationBarColor = Color.Transparent.toArgb()
    }
    // 圆角程度：**同一个值**同时喂给 SonaUi 的自定义 token 和 material3 的 Shapes。
    //
    // 这里刻意不做逐帧动画：Shapes 是 MaterialTheme 的一部分，动画期间每一帧都会换一套
    // Shapes 并让整棵树重组（90 个 Compose 文件、几十个 clip），掉帧比"圆角瞬切"更明显。
    // 半径变化的观感交给各组件自己的 animateFloatAsState/spring 去承接。
    val scaleFactor = settings.shapeScale.factor
    SideEffect { SonaUi.setShapeScale(scaleFactor) }
    // material3 组件（Button/Card/Sheet/Menu/TextField…）本来拿的是基线 Shapes，和 SonaUi
    // 的自定义圆角是两套值。把 dial 后的同一套半径传进去，dial 才会作用于所有组件。
    val shapes = remember(scaleFactor) { sonaShapes(scaleFactor) }
    MaterialExpressiveTheme(
        // ★ 这里**不做**逐角色配色动画。
        //
        // 之前是 `colorScheme = animateColorScheme(colors)`：50 个角色各自跑一条 350ms
        // 的 `animateColorAsState`。实测下来它会在"深色 → 浅色"的切换里留下**半套配色**：
        // 容器位已经换成浅色、画布和 onBackground 还停在深色，界面上就表现为
        // "选了浅色，页面仍然是黑的，但按钮底色已经是浅的"。
        // 主题切换本来就是一次性事件，瞬切比"半套配色卡住"更可接受；以后要做过渡，
        // 也用整棵内容的 crossfade，而不是把 ColorScheme 拆成 50 条动画。
        colorScheme = colors,
        // 全局动效规格：位移/尺寸走 spatial 弹簧、透明度走 effects 弹簧。
        // 组件内部（MaterialTheme.motionScheme）与页面转场（theme/Motion.kt 的顶层函数）
        // 共用这一个实例，风格只有一处可改。
        motionScheme = AppMotionScheme,
        shapes = shapes,
        typography = SonaTypography,
    ) {
        CompositionLocalProvider(
            LocalContentColor provides MaterialTheme.colorScheme.onBackground,
            LocalCoverThemeSeed provides if (settings.themeColorSource == ThemeColorSource.COVER) coverSeedColor else null,
            // 全应用统一涟漪规格（M3 state layer 基线值）。
            //
            // 之前每个 clickable 用的都是各版本 library 的默认 alpha，同一个界面里
            // 按钮、列表行、图标按钮的按压浓淡各不相同。这里只固定 alpha、颜色仍留
            // `Unspecified`（跟随 LocalContentColor），所以画在容器上的组件依旧会被
            // 内容色染色，不会变成一律 primary。
            LocalRippleConfiguration provides RippleConfiguration(
                rippleAlpha = RippleAlpha(
                    draggedAlpha = 0.16f,
                    focusedAlpha = 0.10f,
                    hoveredAlpha = 0.08f,
                    pressedAlpha = 0.10f,
                ),
            ),
            content = content,
        )
    }
}

@Composable
internal fun animateColorScheme(target: ColorScheme, durationMillis: Int = 350): ColorScheme {
    val spec = tween<Color>(durationMillis = durationMillis, easing = FastOutSlowInEasing)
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
        // Roles that used to pop instantly on a theme switch: fixed families (expressive
        // components), the error family and inverse surfaces (snackbars/tooltips).
        primaryFixed = color(target.primaryFixed),
        primaryFixedDim = color(target.primaryFixedDim),
        onPrimaryFixed = color(target.onPrimaryFixed),
        onPrimaryFixedVariant = color(target.onPrimaryFixedVariant),
        secondaryFixed = color(target.secondaryFixed),
        secondaryFixedDim = color(target.secondaryFixedDim),
        onSecondaryFixed = color(target.onSecondaryFixed),
        onSecondaryFixedVariant = color(target.onSecondaryFixedVariant),
        tertiaryFixed = color(target.tertiaryFixed),
        tertiaryFixedDim = color(target.tertiaryFixedDim),
        onTertiaryFixed = color(target.onTertiaryFixed),
        onTertiaryFixedVariant = color(target.onTertiaryFixedVariant),
        error = color(target.error),
        onError = color(target.onError),
        errorContainer = color(target.errorContainer),
        onErrorContainer = color(target.onErrorContainer),
        inverseSurface = color(target.inverseSurface),
        inverseOnSurface = color(target.inverseOnSurface),
        inversePrimary = color(target.inversePrimary),
    )
}

/** 当前是否处于暗色主题，播放页等局部换肤处需要与全局一致的判断。 */
@Composable
fun isSonaDarkTheme(settings: SonaSettings): Boolean = when (settings.themeMode) {
    ThemeMode.SYSTEM -> isSystemInDarkTheme()
    ThemeMode.LIGHT -> false
    ThemeMode.DARK -> true
}

/**
 * Keep the source palette's accents (including real system Monet), but give ALL large
 * surfaces a coherent low-chroma family. Mixing a primary container into only the canvas
 * left colourful cards on black in AMOLED, and saturated backgrounds in normal mode.
 * Artwork themes intentionally do not call this global-only function.
 */
internal fun coverSurfaceScheme(palette: ColorScheme, seed: Int, dark: Boolean, amoled: Boolean): ColorScheme {
    val base = globalSurfaceScheme(palette, dark, amoled)
    if (dark && amoled) return base
    val hct = Hct.fromInt(seed)
    val surface = TonalPalette.fromHueAndChroma(hct.hue, hct.chroma.coerceAtMost(16.0))
    fun tone(value: Int) = Color(surface.tone(value))
    val canvas = tone(if (dark) 14 else 96)
    return base.copy(
        background = canvas, surface = canvas, surfaceTint = canvas,
        surfaceDim = tone(if (dark) 12 else 88), surfaceBright = tone(if (dark) 28 else 98),
        surfaceContainerLowest = tone(if (dark) 10 else 99), surfaceContainerLow = tone(if (dark) 17 else 97),
        surfaceContainer = tone(if (dark) 20 else 94), surfaceContainerHigh = tone(if (dark) 23 else 92),
        surfaceContainerHighest = tone(if (dark) 26 else 90), surfaceVariant = tone(if (dark) 26 else 90),
    )
}

internal fun globalSurfaceScheme(
    palette: ColorScheme,
    dark: Boolean,
    amoled: Boolean,
    neutralCap: Double = 3.0,
): ColorScheme {
    val oled = dark && amoled
    // M3 baseline neutral family (ColorLightTokens/ColorDarkTokens): the canvas ladder is
    // rebuilt from the seed hue at near-neutral chroma, while onSurfaceVariant/outline/
    // outlineVariant come from a separate neutral-variant family (chroma <= 16) so borders
    // read as "neutral-variant" rather than flat gray. Manual theming passes neutralCap=0
    // so its canvas is truly neutral (see SonaTheme).
    val source = Hct.fromInt(palette.surface.toArgb())
    val surfaces = TonalPalette.fromHueAndChroma(source.hue, if (oled) 0.0 else source.chroma.coerceAtMost(neutralCap))
    val variantSource = Hct.fromInt(palette.surfaceVariant.toArgb())
    val variant = TonalPalette.fromHueAndChroma(variantSource.hue, if (oled) 0.0 else variantSource.chroma.coerceAtMost(16.0))
    fun tone(value: Int) = Color(surfaces.tone(value))
    fun variantTone(value: Int) = Color(variant.tone(value))
    // Accent containers keep their authored chroma — M3 tonal buttons, chips and avatars
    // are meant to be tinted. Only the AMOLED pure-black canvas flattens them; cover and
    // Monet palettes pass through untouched (this is why "other MD3 apps show tinted
    // containers and Sona didn't" — the old chroma<=8 crush hit every path).
    fun container(color: Color): Color = if (oled) tone(18) else color
    val canvas = if (oled) Color.Black else tone(if (dark) 6 else 98)
    return palette.copy(
        background = canvas,
        surface = canvas,
        onBackground = tone(if (dark) 90 else 10),
        onSurface = tone(if (dark) 90 else 10),
        onSurfaceVariant = variantTone(if (dark) 80 else 30),
        surfaceDim = if (oled) Color.Black else tone(if (dark) 6 else 87),
        surfaceBright = tone(if (oled) 22 else if (dark) 24 else 98),
        surfaceContainerLowest = if (oled) Color.Black else tone(if (dark) 4 else 100),
        surfaceContainerLow = tone(if (oled) 6 else if (dark) 10 else 96),
        surfaceContainer = tone(if (oled) 10 else if (dark) 12 else 94),
        surfaceContainerHigh = tone(if (oled) 14 else if (dark) 17 else 92),
        surfaceContainerHighest = tone(if (oled) 18 else if (dark) 22 else 90),
        surfaceVariant = if (oled) tone(18) else variantTone(if (dark) 30 else 90),
        primaryContainer = container(palette.primaryContainer),
        secondaryContainer = container(palette.secondaryContainer),
        tertiaryContainer = container(palette.tertiaryContainer),
        outline = variantTone(if (dark) 60 else 50),
        outlineVariant = if (oled) tone(28) else variantTone(if (dark) 30 else 80),
        // M3: surfaceTint is the primary family (never transparent — M3 multiplies it
        // over surfaces and a transparent tint renders as a black overlay). AMOLED keeps
        // the black canvas tint so surfaceTint == surface, which the theme tests require.
        surfaceTint = if (oled) Color.Black else palette.primary,
    )
}

/** Real CAM16/HCT tones, using Google's Apache-2.0 Material Color Utilities solver.
 *
 * Color-role policy for the whole app:
 * - **Full-theme roles** — primary/secondary/tertiary (+ containers) and the fixed
 *   families (`…Fixed`, `…FixedDim`, `on…Fixed`, `on…FixedVariant`) drive every control
 *   that expresses selection/playback/emphasis: buttons, the tools FAB/pill, checkboxes,
 *   progress, chips. Fixed families are derived from the seed's own palettes at tones
 *   90/80/10/30 and stay identical in light and dark — the same contract as
 *   `MaterialDynamicColors` — so expressive components follow a user seed/cover color
 *   instead of silently keeping the default-blue token values.
 * - **Tonal roles** — [globalSurfaceScheme] rebuilds all large surfaces for EVERY source
 *   (manual / Monet / cover) from a low-chroma neutral family (neutral capped at chroma 3,
 *   the outline family at 16) so cards, sheets and lists read as one layer family no
 *   matter how saturated the seed is; a cover only contributes its accent palette.
 *   Accent containers keep their authored chroma: a tonal button or chip is supposed to
 *   be tinted (AMOLED's black canvas is the one exception).
 * - **Plain white/black** — anything drawn directly on artwork (immersive cover headers,
 *   the top bar's white→onSurface lerp, player artwork themes, the reading palette)
 *   prioritises contrast against imagery over theme tinting.
 * - **Error family stays at the M3 baseline and is never seeded** — error must remain
 *   recognisably red across every theme, the same choice Material You makes for dynamic
 *   color; only the error container's tonal role participates in surface rebuilding.
 */
internal fun m3ColorScheme(seed: Color, dark: Boolean): ColorScheme {
    val hct = Hct.fromInt(seed.toArgb())
    // An achromatic/missing cover must not invent a saturated blue (or the user's manual color).
    val neutralSeed = hct.chroma < 5.0
    // M3/m3e chroma bands: primary follows the seed inside the 36–60 expressive window,
    // secondary and tertiary sit at the baseline low/medium chroma (16 / 24) instead of
    // fixed 20 / 28 so accents track the spec's relative weights.
    val primary = TonalPalette.fromHueAndChroma(hct.hue, if (neutralSeed) hct.chroma else hct.chroma.coerceIn(36.0, 60.0))
    val secondary = TonalPalette.fromHueAndChroma(hct.hue, if (neutralSeed) hct.chroma else 16.0)
    val tertiary = TonalPalette.fromHueAndChroma(hct.hue + 60.0, if (neutralSeed) hct.chroma else 24.0)
    val neutral = TonalPalette.fromHueAndChroma(hct.hue, if (neutralSeed) hct.chroma else 10.0)
    val variant = TonalPalette.fromHueAndChroma(hct.hue, if (neutralSeed) hct.chroma else 16.0)
    fun TonalPalette.color(level: Int) = Color(tone(level))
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
            // Fixed roles are mode-invariant by contract (MaterialDynamicColors: 90/80/10/30).
            primaryFixed = primary.color(90), primaryFixedDim = primary.color(80),
            onPrimaryFixed = primary.color(10), onPrimaryFixedVariant = primary.color(30),
            secondaryFixed = secondary.color(90), secondaryFixedDim = secondary.color(80),
            onSecondaryFixed = secondary.color(10), onSecondaryFixedVariant = secondary.color(30),
            tertiaryFixed = tertiary.color(90), tertiaryFixedDim = tertiary.color(80),
            onTertiaryFixed = tertiary.color(10), onTertiaryFixedVariant = tertiary.color(30),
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
            // Same fixed tones as the dark branch — the "fixed" contract is mode-invariant.
            primaryFixed = primary.color(90), primaryFixedDim = primary.color(80),
            onPrimaryFixed = primary.color(10), onPrimaryFixedVariant = primary.color(30),
            secondaryFixed = secondary.color(90), secondaryFixedDim = secondary.color(80),
            onSecondaryFixed = secondary.color(10), onSecondaryFixedVariant = secondary.color(30),
            tertiaryFixed = tertiary.color(90), tertiaryFixedDim = tertiary.color(80),
            onTertiaryFixed = tertiary.color(10), onTertiaryFixedVariant = tertiary.color(30),
        )
    }
}
