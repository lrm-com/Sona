// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 lrm-com

package com.sona.music.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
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
            // M3 tints elevated surfaces with surfaceTint (primary family since the batch-6
            // color audit), so 12dp nudges tone slightly — it must never re-color the surface.
            val surfaceTone = Hct.fromInt(colors.surface.toArgb()).tone
            val elevatedTone = Hct.fromInt(colors.surfaceColorAtElevation(12.dp).toArgb()).tone
            assertTrue("Elevation tint re-colored ${seed.name}: $surfaceTone -> $elevatedTone",
                kotlin.math.abs(elevatedTone - surfaceTone) < 20.0)
            assertEquals(source.primary, colors.primary)
            assertEquals(source.secondary, colors.secondary)
            assertEquals(source.tertiary, colors.tertiary)
            // M3 baseline canvas: light 98 / dark 6 (ColorLight/DarkTokens).
            assertEquals(if (dark) 6.0 else 98.0, Hct.fromInt(colors.background.toArgb()).tone, 0.6)
            assertTrue(Hct.fromInt(colors.background.toArgb()).chroma < 4.0)
            // The neutral surface ladder stays near-gray...
            listOf(
                colors.background, colors.surface, colors.surfaceDim, colors.surfaceBright,
                colors.surfaceContainerLowest, colors.surfaceContainerLow,
                colors.surfaceContainer, colors.surfaceContainerHigh, colors.surfaceContainerHighest,
            ).forEach {
                assertTrue("Strong tint for ${seed.name}: $it", Hct.fromInt(it.toArgb()).chroma < 9.5)
            }
            // ...the outline/variant family keeps neutral-variant chroma (M3 allows it)...
            listOf(colors.surfaceVariant, colors.outline, colors.outlineVariant).forEach {
                assertTrue("Outline family out of range for ${seed.name}: $it", Hct.fromInt(it.toArgb()).chroma < 20.0)
            }
            // ...and accent containers are intentionally tinted (tonal buttons/chips).
            if (Hct.fromInt(Color(seed.argb).toArgb()).chroma >= 5.0) {
                val container = Hct.fromInt(colors.primaryContainer.toArgb())
                assertTrue("Tonal button lost its tint for ${seed.name}: chroma=${container.chroma}", container.chroma >= 10.0)
                val seedHue = Hct.fromInt(Color(seed.argb).toArgb()).hue
                val hueDelta = kotlin.math.abs(container.hue - seedHue)
                assertTrue("Tonal button drifted from the seed for ${seed.name}", kotlin.math.min(hueDelta, 360.0 - hueDelta) < 10.0)
            }
            assertTrue(contrast(colors.onSurface, colors.surfaceContainerHighest) > 7.0)
        }
    }

    @Test fun fixedRolesDeriveFromTheSeedAndNeverFlipBetweenModes() {
        for (seed in listOf(Color(0xFF0B6BA8), Color(0xFFC2185B), Color(0xFF777777))) {
            val light = m3ColorScheme(seed, false)
            val dark = m3ColorScheme(seed, true)
            for (scheme in listOf(light, dark)) {
                // MaterialDynamicColors contract: fixed roles stay at tones 90/80/10/30.
                assertEquals(90.0, Hct.fromInt(scheme.primaryFixed.toArgb()).tone, 0.6)
                assertEquals(80.0, Hct.fromInt(scheme.primaryFixedDim.toArgb()).tone, 0.6)
                assertEquals(10.0, Hct.fromInt(scheme.onPrimaryFixed.toArgb()).tone, 0.6)
                assertEquals(30.0, Hct.fromInt(scheme.onPrimaryFixedVariant.toArgb()).tone, 0.6)
                assertEquals(90.0, Hct.fromInt(scheme.secondaryFixed.toArgb()).tone, 0.6)
                assertEquals(80.0, Hct.fromInt(scheme.secondaryFixedDim.toArgb()).tone, 0.6)
                assertEquals(90.0, Hct.fromInt(scheme.tertiaryFixed.toArgb()).tone, 0.6)
                assertEquals(10.0, Hct.fromInt(scheme.onTertiaryFixed.toArgb()).tone, 0.6)
            }
            // Fixed means fixed: identical values in light and dark, from the same seed.
            assertEquals(light.primaryFixed, dark.primaryFixed)
            assertEquals(light.primaryFixedDim, dark.primaryFixedDim)
            assertEquals(light.onPrimaryFixed, dark.onPrimaryFixed)
            assertEquals(light.secondaryFixed, dark.secondaryFixed)
            assertEquals(light.tertiaryFixed, dark.tertiaryFixed)
            // The seed actually reaches the fixed family (not the default blue tokens).
            // Hue comparison only for chromatic seeds: near-gray hues are unstable.
            if (Hct.fromInt(seed.toArgb()).chroma >= 5.0) {
                assertEquals(
                    Hct.fromInt(seed.toArgb()).hue,
                    Hct.fromInt(light.primaryFixed.toArgb()).hue,
                    8.0,
                )
            }
        }
    }

    @Test fun errorFamilyStaysAtTheM3BaselineForRecognition() {
        val seed = Color(0xFF0B6BA8)
        assertEquals(lightColorScheme().error, m3ColorScheme(seed, false).error)
        assertEquals(lightColorScheme().errorContainer, m3ColorScheme(seed, false).errorContainer)
        assertEquals(darkColorScheme().error, m3ColorScheme(seed, true).error)
        assertEquals(darkColorScheme().onError, m3ColorScheme(seed, true).onError)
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
