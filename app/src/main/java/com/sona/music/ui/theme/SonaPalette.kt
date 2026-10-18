package com.sona.music.ui.theme

import com.sona.music.color.Hct
import com.sona.music.color.TonalPalette

/**
 * 基于 HCT（Material Color Utilities）的配色构建器。
 *
 * 全部输入/输出为 ARGB [Long]，不依赖 Compose，可单元测试。
 * - 颜色统一从 **真实 HCT**（CAM16 + Helmholtz–Kohlrausch）推导，绝不用 HSL 近似；
 * - 普通模式下背景/容器带柔和色调与清晰层次，避免近纯黑/纯白；
 * - AMOLED 纯黑只覆盖底层背景角色，抬升容器保留层次。
 */
data class Palette(
    val background: Long,
    val onBackground: Long,
    val surface: Long,
    val surfaceDim: Long,
    val surfaceContainerLowest: Long,
    val surfaceContainerLow: Long,
    val surfaceContainer: Long,
    val surfaceContainerHigh: Long,
    val surfaceContainerHighest: Long,
    val primary: Long,
    val secondary: Long,
    val tertiary: Long,
    val error: Long,
    val outline: Long,
    val outlineVariant: Long,
)

private fun argbLong(argb: Int): Long = argb.toLong() and 0xFFFFFFFFL

private fun argbOf(hct: Hct): Long = argbLong(hct.toInt())

fun hctPalette(source: Int, dark: Boolean): Palette {
    val tonal = TonalPalette.fromInt(source)
    val hue = tonal.hue
    // 柔和容器色调：低彩度但可感知（约 1.5–2.5 chroma），避免大面积灰白/灰黑。
    val containerTint = TonalPalette.fromHueAndChroma(hue, 2.2)
    val bgTint = TonalPalette.fromHueAndChroma(hue, 1.6)
    return if (dark) {
        Palette(
            background = argbLong(bgTint.tone(6)),
            onBackground = argbLong(bgTint.tone(92)),
            surface = argbLong(bgTint.tone(6)),
            surfaceDim = argbLong(bgTint.tone(4)),
            surfaceContainerLowest = argbLong(bgTint.tone(3)),
            surfaceContainerLow = argbLong(containerTint.tone(12)),
            surfaceContainer = argbLong(containerTint.tone(15)),
            surfaceContainerHigh = argbLong(containerTint.tone(19)),
            surfaceContainerHighest = argbLong(containerTint.tone(24)),
            primary = argbLong(tonal.tone(80)),
            secondary = argbLong(tonal.tone(70)),
            tertiary = argbLong(tonal.tone(86)),
            error = argbOf(Hct.from(25.0, 84.0, 80.0)),
            outline = argbLong(tonal.tone(55)),
            outlineVariant = argbLong(tonal.tone(32)),
        )
    } else {
        Palette(
            background = argbLong(bgTint.tone(96)),
            onBackground = argbLong(bgTint.tone(10)),
            surface = argbLong(bgTint.tone(96)),
            surfaceDim = argbLong(bgTint.tone(91)),
            surfaceContainerLowest = argbLong(Hct.from(hue, 0.0, 100.0).toInt()),
            surfaceContainerLow = argbLong(containerTint.tone(98)),
            surfaceContainer = argbLong(containerTint.tone(94)),
            surfaceContainerHigh = argbLong(containerTint.tone(91)),
            surfaceContainerHighest = argbLong(containerTint.tone(88)),
            primary = argbLong(tonal.tone(40)),
            secondary = argbLong(tonal.tone(50)),
            tertiary = argbLong(tonal.tone(36)),
            error = argbOf(Hct.from(25.0, 84.0, 40.0)),
            outline = argbLong(tonal.tone(55)),
            outlineVariant = argbLong(tonal.tone(82)),
        )
    }
}

/** AMOLED 纯黑：只覆盖底层背景/表面，抬升容器保持原层次。 */
fun Palette.withAmoledBlack(): Palette {
    return copy(
        background = 0xFF000000L,
        surface = 0xFF000000L,
        surfaceDim = 0xFF000000L,
        surfaceContainerLowest = 0xFF000000L,
    )
}

/**
 * 详情页封面色：压到低彩度高明度的柔和色调，保证其上深色文字可读。
 * 输入为种子色 ARGB Int，输出 ARGB Long。
 */
fun constrainedCoverColor(source: Int, maxChroma: Double = 22.0, tone: Double = 87.0): Long {
    val hct = Hct.fromInt(source)
    return argbOf(Hct.from(hct.hue, maxChroma.coerceAtMost(hct.chroma), tone))
}
