package com.sona.music.color

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 锚点校验：数值直接取自 Material Color Utilities 官方测试向量
 * （dart/test/hct_test.dart：cam_red/cam_green/cam_blue/cam_black/cam_white）。
 * 若实现是 HSL 近似或 CAM16 系数错误，锚点会立刻偏掉。
 */
class HctTest {

    @Test
    fun anchorColorsMatchOfficialCamVectors() {
        val red = Hct.fromInt(0xFFFF0000.toInt())
        assertEquals(27.408, red.hue, EPS)
        assertEquals(113.357, red.chroma, EPS)
        assertEquals(53.2405, red.tone, 0.01)

        val green = Hct.fromInt(0xFF00FF00.toInt())
        assertEquals(142.139, green.hue, EPS)
        assertEquals(108.410, green.chroma, EPS)
        assertEquals(87.7347, green.tone, 0.01)

        val blue = Hct.fromInt(0xFF0000FF.toInt())
        assertEquals(282.788, blue.hue, EPS)
        assertEquals(87.230, blue.chroma, EPS)
        assertEquals(32.2977, blue.tone, 0.01)
    }

    @Test
    fun blackAndWhiteMatchOfficialCamVectors() {
        // 官方 cam_black：全 0
        val black = Hct.fromInt(0xFF000000.toInt())
        assertEquals(0.0, black.tone, 0.001)
        assertEquals(0.0, black.chroma, 0.001)
        assertEquals(0.0, black.hue, 0.001)

        // 官方 cam_white：白并非无彩度——H=209.492 C=2.869 T=100
        val white = Hct.fromInt(0xFFFFFFFF.toInt())
        assertEquals(100.0, white.tone, 0.001)
        assertEquals(2.869, white.chroma, 0.01)
        assertEquals(209.492, white.hue, 0.1)
    }

    @Test
    fun gamutMapRoundTripsExactly() {
        // 官方 gamutMap_*：求解器必须精确回到输入色。
        for (color in intArrayOf(0xFFFF0000.toInt(), 0xFF00FF00.toInt(), 0xFF0000FF.toInt(), 0xFFFFFFFF.toInt())) {
            val cam = Hct.fromInt(color)
            val roundTrip = Hct.from(cam.hue, cam.chroma, cam.tone).toInt()
            assertEquals("round trip of ${Integer.toHexString(color)}", color, roundTrip)
        }
    }

    @Test
    fun fromHctRoundTripsThroughSrgb() {
        val samples = arrayOf(
            doubleArrayOf(27.41, 113.36, 53.24),
            doubleArrayOf(142.5, 60.0, 70.0),
            doubleArrayOf(203.0, 30.0, 40.0),
            doubleArrayOf(85.0, 20.0, 85.0),
            doubleArrayOf(300.0, 45.0, 25.0),
        )
        for (hct in samples) {
            val argb = Hct.from(hct[0], hct[1], hct[2]).toInt()
            val back = Hct.fromInt(argb)
            val hueDelta = minOf(
                Math.abs(back.hue - hct[0]),
                360.0 - Math.abs(back.hue - hct[0]),
            )
            assertTrue("hue drift $hueDelta", hueDelta < 1.5 || back.chroma < 1.0)
            assertTrue(
                "chroma drift " + Math.abs(back.chroma - hct[1]),
                Math.abs(back.chroma - hct[1]) < 2.5,
            )
            assertTrue(
                "tone drift " + Math.abs(back.tone - hct[2]),
                Math.abs(back.tone - hct[2]) < 0.6,
            )
        }
    }

    @Test
    fun toneIsMonotonicForGrayRamp() {
        var previous = -1
        for (tone in 0..100 step 10) {
            val argb = Hct.from(0.0, 0.0, tone.toDouble()).toInt()
            val channel = (argb shr 16) and 255
            assertTrue("tone $tone not monotonic", channel > previous || tone == 0)
            previous = channel
        }
    }

    @Test
    fun outOfGamutChromaIsClampedNotCrashed() {
        val hct = Hct.from(27.0, 200.0, 50.0)
        assertTrue(hct.chroma <= 120.0)
        val toneClamped = Hct.from(27.0, 40.0, 250.0)
        assertTrue(toneClamped.tone <= 100.0)
    }

    companion object {
        private const val EPS = 0.05
    }
}
