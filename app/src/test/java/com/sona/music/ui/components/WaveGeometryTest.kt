package com.sona.music.ui.components

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WaveGeometryTest {

    @Test
    fun wavelengthIsHonored() {
        val wavelength = 26f
        val a = WaveGeometry.offset(0f, 0f, wavelength)
        val b = WaveGeometry.offset(wavelength, 0f, wavelength)
        assertEquals(a.toDouble(), b.toDouble(), 1e-4)
    }

    @Test
    fun continuousGeometryKeepsSegmentsAligned() {
        // 已播/未播共用同一条波形：同一 x 无论在哪段裁剪里取值一致。
        val width = 320f
        val samples = WaveGeometry.sampleDisplacements(width, 1.6f, 26f, 7.5f, 17)
        for (i in 0 until 17) {
            val x = width * i / 16
            assertEquals(
                WaveGeometry.displacementY(x, width, 1.6f, 26f, 7.5f).toDouble(),
                samples[i].toDouble(),
                1e-4,
            )
        }
    }

    @Test
    fun envelopeFlattensAtTrackEnds() {
        val width = 100f
        val wavelength = 26f
        assertEquals(0.0, WaveGeometry.amplitudeEnvelope(0f, width, wavelength).toDouble(), 1e-4)
        assertEquals(0.0, WaveGeometry.amplitudeEnvelope(width, width, wavelength).toDouble(), 1e-4)
        assertEquals(1.0, WaveGeometry.amplitudeEnvelope(width / 2f, width, wavelength).toDouble(), 1e-4)
    }

    @Test
    fun pausedAmplitudeTargetIsZero() {
        assertEquals(0.0, WaveGeometry.targetAmplitudeScale(false).toDouble(), 0.0)
        assertEquals(1.0, WaveGeometry.targetAmplitudeScale(true).toDouble(), 0.0)
    }

    @Test
    fun phaseWrapsAndStaysBounded() {
        val wavelength = 12f
        val advanced = WaveGeometry.advancePhase(wavelength - 0.5f, 5_000, 7f, wavelength)
        assertTrue("phase $advanced", advanced >= 0f && advanced < wavelength)
        // 暂停时不推进（deltaMs=0）
        val frozen = WaveGeometry.advancePhase(3.5f, 0, 7f, wavelength)
        assertEquals(3.5, frozen.toDouble(), 1e-4)
    }

    @Test
    fun clipRangesRespectThumbGap() {
        val (playedEnd, inactiveStart) = WaveGeometry.clipRanges(300f, 150f, 4f)
        assertEquals(146.0, playedEnd.toDouble(), 1e-4)
        assertEquals(154.0, inactiveStart.toDouble(), 1e-4)
        val (clampedStart, clampedEnd) = WaveGeometry.clipRanges(300f, -10f, 4f)
        assertEquals(0.0, clampedStart.toDouble(), 1e-4)
        assertTrue(clampedEnd >= 0f)
    }

    @Test
    fun miniWaveIsThinnerAndTighterThanFullWave() {
        assertTrue(WaveGeometry.MINI_WAVELENGTH_DP < WaveGeometry.FULL_WAVELENGTH_DP)
        assertTrue(WaveGeometry.MINI_AMPLITUDE_DP < WaveGeometry.FULL_AMPLITUDE_DP)
        assertTrue(WaveGeometry.MINI_STROKE_DP < WaveGeometry.FULL_STROKE_DP)
        // 纵向占用 = 线宽 + 2×振幅，迷你波要明显更矮。
        val fullHeight = WaveGeometry.FULL_STROKE_DP + 2 * WaveGeometry.FULL_AMPLITUDE_DP
        val miniHeight = WaveGeometry.MINI_STROKE_DP + 2 * WaveGeometry.MINI_AMPLITUDE_DP
        assertTrue(miniHeight < fullHeight)
    }
}
