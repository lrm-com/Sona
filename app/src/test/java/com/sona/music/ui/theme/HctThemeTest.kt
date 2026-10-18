package com.sona.music.ui.theme

import androidx.compose.material3.darkColorScheme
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

    @Test fun amoledAffectsOnlyDarkGlobalLowestLayersNotRaisedContainersOrSourcePalette() {
        val palette = darkColorScheme(primary = Color.Red, secondary = Color.Green, surfaceContainerHigh = Color(0xFF334455))
        val normal = globalSurfaceScheme(palette, true, false)
        val amoled = globalSurfaceScheme(palette, true, true)
        assertEquals(Color.Black, amoled.background)
        assertEquals(Color.Black, amoled.surface)
        assertEquals(palette.primary, amoled.primary)
        assertEquals(palette.secondary, amoled.secondary)
        assertEquals(palette.surfaceContainerHigh, amoled.surfaceContainerHigh)
        assertEquals(normal.surfaceContainer, amoled.surfaceContainer)
        assertEquals(globalSurfaceScheme(palette, false, false).background, globalSurfaceScheme(palette, false, true).background)
    }

    private fun contrast(a: Color, b: Color): Double {
        val aY = ColorUtils.xyzFromArgb(a.toArgb())[1] / 100.0
        val bY = ColorUtils.xyzFromArgb(b.toArgb())[1] / 100.0
        return (maxOf(aY, bY) + 0.05) / (minOf(aY, bY) + 0.05)
    }
}
