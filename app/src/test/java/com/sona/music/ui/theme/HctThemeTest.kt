package com.sona.music.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.surfaceColorAtElevation
import androidx.compose.ui.unit.dp
import com.sona.music.data.SeedTheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import com.sona.music.color.hct.Hct
import com.sona.music.color.utils.ColorUtils
import org.junit.Assert.*
import org.junit.Test

class HctThemeTest {
    @Test fun solverUsesPerceptualLstarRatherThanHslLightness() {
        val blue = Hct.fromInt(0xFF0000FF.toInt())
        assertEquals(32.30, blue.tone, 0.02)
        assertEquals(282.79, blue.hue, 0.05)
        for (hue in listOf(10.0, 100.0, 200.0, 300.0)) {
            for (tone in listOf(10.0, 30.0, 60.0, 90.0)) {
                assertEquals(tone, Hct.fromInt(Hct.from(hue, 48.0, tone).toInt()).tone, 0.6)
            }
        }
    }

    @Test fun manualAndCoverPalettesHaveRealTonesAndReadableCanvas() {
        for (seed in listOf(Color(0xFF0B6BA8), Color(0xFFC2185B), Color(0xFF777777))) {
            for (dark in listOf(false, true)) {
                val scheme = m3ColorScheme(seed, dark)
                assertEquals(if (dark) 80.0 else 40.0, Hct.fromInt(scheme.primary.toArgb()).tone, 0.6)
                val global = globalSurfaceScheme(scheme, dark, amoled = false)
                assertTrue(contrast(global.onBackground, global.background) > 7.0)
                assertNotEquals(Color.Black, global.background)
                assertNotEquals(Color.White, global.background)
                assertNotEquals(global.surfaceContainerLow, global.surfaceContainerHigh)
            }
        }
    }

    @Test fun coverSurfacesUseSameSeedHueAndAmoledStillRemainsBlack() {
        val seed = Color(0xFF179B52)
        val palette = m3ColorScheme(seed, true)
        val cover = coverSurfaceScheme(palette, seed.toArgb(), true, false)
        assertEquals(palette.primary, cover.primary)
        val expectedHue = Hct.fromInt(seed.toArgb()).hue
        val actualHue = Hct.fromInt(cover.background.toArgb()).hue
        assertTrue(kotlin.math.abs(expectedHue - actualHue) < 8.0)
        assertEquals(Color.Black, coverSurfaceScheme(palette, seed.toArgb(), true, true).background)
        assertTrue(contrast(cover.onBackground, cover.background) > 7.0)
    }

    @Test fun amoledUnifiesRaisedSurfacesWithoutLosingAccentsOrLayering() {
        val palette = darkColorScheme(primary = Color.Red, secondary = Color.Green, surfaceContainerHigh = Color(0xFF334455))
        val amoled = globalSurfaceScheme(palette, true, true)
        assertEquals(Color.Black, amoled.background)
        assertEquals(Color.Black, amoled.surface)
        assertEquals(Color.Black, amoled.surfaceContainerLowest)
        assertEquals(palette.primary, amoled.primary)
        assertEquals(palette.secondary, amoled.secondary)
        assertEquals(palette.tertiary, amoled.tertiary)
        assertEquals(amoled.surface, amoled.surfaceTint)
        assertEquals(amoled.surface, amoled.surfaceColorAtElevation(12.dp))
        allSurfaces(amoled).forEach { color ->
            assertEquals(color.red, color.green, 0.005f)
            assertEquals(color.green, color.blue, 0.005f)
        }
        val levels = listOf(amoled.surfaceContainerLowest, amoled.surfaceContainerLow,
            amoled.surfaceContainer, amoled.surfaceContainerHigh, amoled.surfaceContainerHighest)
            .map { Hct.fromInt(it.toArgb()).tone }
        levels.zipWithNext().forEach { (low, high) -> assertTrue(high > low) }
        assertEquals(globalSurfaceScheme(palette, false, false).background, globalSurfaceScheme(palette, false, true).background)
    }

    @Test fun normalSurfacesStaySoftForEverySeedAndBothModes() {
        for (seed in SeedTheme.entries) for (dark in listOf(false, true)) {
            val source = m3ColorScheme(Color(seed.argb), dark)
            val colors = globalSurfaceScheme(source, dark, false)
            assertEquals(colors.surface, colors.surfaceColorAtElevation(12.dp))
            assertEquals(source.primary, colors.primary)
            assertEquals(source.secondary, colors.secondary)
            assertEquals(source.tertiary, colors.tertiary)
            assertEquals(if (dark) 14.0 else 96.0, Hct.fromInt(colors.background.toArgb()).tone, 0.6)
            assertTrue(Hct.fromInt(colors.background.toArgb()).chroma < 4.0)
            allSurfaces(colors).forEach {
                assertTrue("Strong tint for ${seed.name}: $it", Hct.fromInt(it.toArgb()).chroma < 9.5)
            }
            assertTrue(contrast(colors.onSurface, colors.surfaceContainerHighest) > 7.0)
        }
    }

    private fun allSurfaces(c: ColorScheme) = listOf(c.background, c.surface, c.surfaceDim,
        c.surfaceBright, c.surfaceVariant, c.surfaceContainerLowest, c.surfaceContainerLow,
        c.surfaceContainer, c.surfaceContainerHigh, c.surfaceContainerHighest,
        c.primaryContainer, c.secondaryContainer, c.tertiaryContainer)

    private fun contrast(a: Color, b: Color): Double {
        val aY = ColorUtils.xyzFromArgb(a.toArgb())[1] / 100.0
        val bY = ColorUtils.xyzFromArgb(b.toArgb())[1] / 100.0
        return (maxOf(aY, bY) + 0.05) / (minOf(aY, bY) + 0.05)
    }
}
