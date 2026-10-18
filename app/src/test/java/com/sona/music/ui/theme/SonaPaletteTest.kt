package com.sona.music.ui.theme

import com.sona.music.color.Hct
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * HCT 配色构建器：普通背景不得接近纯黑／纯白，容器层次要拉开；
 * AMOLED 只动底色角色、保留抬升容器。
 */
class SonaPaletteTest {

    private val seed = 0xFF3F6FD1.toInt()

    @Test
    fun lightBackgroundIsSoftTintedNotNearWhite() {
        val palette = hctPalette(seed, dark = false)
        val tone = Hct.fromInt(palette.background.toInt()).tone
        assertTrue("light bg tone $tone", tone in 93.0..98.0)
        val chroma = Hct.fromInt(palette.background.toInt()).chroma
        assertTrue("light bg should carry a soft tint, chroma=$chroma", chroma > 1.0)
    }

    @Test
    fun darkBackgroundIsSoftTintedNotNearBlack() {
        val palette = hctPalette(seed, dark = true)
        val bg = Hct.fromInt(palette.background.toInt())
        // 设计目标是 HCT tone 6 附近的柔暗灰，绝不是近纯黑（tone≈0）
        assertTrue("dark bg tone ${bg.tone}", Math.abs(bg.tone - 6.0) < 1.0)
        assertTrue("dark bg should carry a soft tint, chroma=${bg.chroma}", bg.chroma > 1.0)
    }

    @Test
    fun containerHierarchyIsOrdered() {
        val light = hctPalette(seed, dark = false)
        fun tone(argb: Long) = Hct.fromInt(argb.toInt()).tone
        assertTrue(tone(light.surfaceContainerLowest) >= tone(light.surfaceContainerLow))
        assertTrue(tone(light.surfaceContainerLow) > tone(light.surfaceContainer))
        assertTrue(tone(light.surfaceContainer) > tone(light.surfaceContainerHigh))
        assertTrue(tone(light.surfaceContainerHigh) > tone(light.surfaceContainerHighest))

        val dark = hctPalette(seed, dark = true)
        assertTrue(tone(dark.surfaceContainerLowest) <= tone(dark.surfaceContainerLow))
        assertTrue(tone(dark.surfaceContainerLow) < tone(dark.surfaceContainer))
        assertTrue(tone(dark.surfaceContainer) < tone(dark.surfaceContainerHigh))
        assertTrue(tone(dark.surfaceContainerHigh) < tone(dark.surfaceContainerHighest))
    }

    @Test
    fun amoledOverridesOnlyBaseRoles() {
        val dark = hctPalette(seed, dark = true)
        val amoled = dark.withAmoledBlack()
        assertEquals(0xFF000000L, amoled.background)
        assertEquals(0xFF000000L, amoled.surface)
        assertEquals(0xFF000000L, amoled.surfaceDim)
        assertEquals(0xFF000000L, amoled.surfaceContainerLowest)
        // 抬升容器保留层次
        assertEquals(dark.surfaceContainerLow, amoled.surfaceContainerLow)
        assertEquals(dark.surfaceContainer, amoled.surfaceContainer)
        assertEquals(dark.surfaceContainerHigh, amoled.surfaceContainerHigh)
        assertEquals(dark.surfaceContainerHighest, amoled.surfaceContainerHighest)
        assertEquals(dark.primary, amoled.primary)
    }

    @Test
    fun monochromeSeedsStillProduceReadablePairs() {
        for (argb in intArrayOf(0xFF808080.toInt(), 0xFF222222.toInt(), 0xFFFFEB3B.toInt())) {
            val palette = hctPalette(argb, dark = true)
            assertTrue(palette.primary != 0L)
            assertFalse(palette.onBackground == palette.background)
        }
    }

    @Test
    fun constrainedCoverColorKeepsHueAndClamps() {
        val source = 0xFFE91E63.toInt()
        val result = constrainedCoverColor(source, maxChroma = 22.0, tone = 87.0)
        val hct = Hct.fromInt(result.toInt())
        val sourceHct = Hct.fromInt(source)
        val hueDelta = minOf(
            Math.abs(hct.hue - sourceHct.hue),
            360.0 - Math.abs(hct.hue - sourceHct.hue),
        )
        assertTrue("hue $hueDelta", hueDelta < 2.0)
        assertTrue("chroma ${hct.chroma}", hct.chroma <= 22.6)
        assertTrue("tone ${hct.tone}", Math.abs(hct.tone - 87.0) < 0.6)
    }
}
