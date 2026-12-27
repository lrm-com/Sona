// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 lrm-com

package com.sona.music.ui.components

import com.sona.music.ui.state.shouldDismissPlayer
import com.sona.music.ui.state.shouldFinishOpening
import org.junit.Assert.*
import org.junit.Test
import kotlin.math.abs

class PlaybackGeometryTest {
    @Test fun thickerWavesFitTheCompactSlotWithoutClipping() {
        assertEquals(4f, PlaybackWaveMetrics.fullStroke.value, 0f)
        assertEquals(3f, PlaybackWaveMetrics.miniStroke.value, 0f)
        assertTrue(PlaybackWaveMetrics.miniHeight >= PlaybackWaveMetrics.miniAmplitude * 2 + PlaybackWaveMetrics.miniStroke)
        assertEquals(8f, PlaybackWaveMetrics.miniHeight.value, 0f)
        for (stroke in listOf(3f, 4f)) {
            val geometry = playbackTrackGeometry(300f, 0.5f, 5f, stroke)
            assertEquals(150f, geometry.thumbCenter, 0f)
            assertEquals(145f, geometry.activeEnd + stroke / 2, 0f)
        }
    }

    @Test fun nativeTrackWidthIsNotReducedByTheThumbAgain() {
        val middle = playbackTrackGeometry(300f, 0.5f, 5f, 2f)
        assertEquals(150f, middle.thumbCenter, 0f)
        assertEquals(144f, middle.activeEnd, 0f)
        assertEquals(156f, middle.inactiveStart, 0f)
        assertEquals(0f, playbackTrackGeometry(300f, 0f, 5f, 2f).thumbCenter, 0f)
        assertEquals(300f, playbackTrackGeometry(300f, 1f, 5f, 2f).thumbCenter, 0f)
    }

    @Test fun geometryHandlesTinyTracksAndOutOfRangeProgress() {
        for (width in listOf(0f, 1f, 2f, 20f, 320f)) {
            for (fraction in listOf(-1f, 0f, 0.1f, 0.5f, 1f, 2f)) {
                val g = playbackTrackGeometry(width, fraction, 5f, 2.5f)
                assertTrue(g.start in 0f..width)
                assertTrue(g.end in g.start..width)
                assertTrue(g.activeEnd in 0f..width)
                assertTrue(g.inactiveStart in 0f..width)
            }
        }
    }

    @Test fun waveTapersExactlyToBaselineAndPausedGeometryDoesNotMove() {
        for (phase in listOf(0f, 0.25f, 0.7f)) {
            assertEquals(0f, playbackWaveY(1f, 1f, 130f, 40f, 3f, phase), 0.001f)
            assertEquals(0f, playbackWaveY(130f, 1f, 130f, 40f, 3f, phase), 0.001f)
            for (x in 1..130) {
                assertTrue(abs(playbackWaveY(x.toFloat(), 1f, 130f, 40f, 3f, phase)) <= 3f)
                assertEquals(0f, playbackWaveY(x.toFloat(), 1f, 130f, 40f, 0f, phase), 0f)
            }
        }
    }

    @Test fun dismissUsesDistanceAndDensityNormalizedVelocity() {
        assertFalse(shouldDismissPlayer(30f, 1000f, 0f, 1f))
        assertTrue(shouldDismissPlayer(240f, 1000f, 0f, 1f))
        assertTrue(shouldDismissPlayer(20f, 1000f, 1200f, 1f))
        assertTrue(shouldDismissPlayer(60f, 3000f, 1200f, 3f))
        assertFalse(shouldDismissPlayer(1f, 1000f, 2000f, 1f))
        assertFalse(shouldDismissPlayer(300f, 1000f, -1200f, 1f))
        assertFalse(shouldDismissPlayer(0f, 1000f, 2000f, 1f))
        assertTrue(shouldFinishOpening(600f, 1000f, 0f))
        assertTrue(shouldFinishOpening(950f, 1000f, -1200f))
        assertFalse(shouldFinishOpening(950f, 1000f, 0f))
    }

    @Test fun keepAwakeOnlyWhilePreferenceAndForegroundAndResumed() {
        assertTrue(shouldKeepPlayerScreenOn(true, true, true))
        assertFalse(shouldKeepPlayerScreenOn(false, true, true))
        assertFalse(shouldKeepPlayerScreenOn(true, false, true))
        assertFalse(shouldKeepPlayerScreenOn(true, true, false))
    }

    @Test fun sharedHeaderConsumesOnlyItsRangeEvenForEmptyLists() {
        val state = SharedHeaderState()
        assertEquals(-120f, state.scroll(-120f, 300f), 0f)
        assertEquals(0.4f, state.fraction, 0.001f)
        assertEquals(-180f, state.scroll(-500f, 300f), 0f)
        assertEquals(1f, state.fraction, 0f)
        assertEquals(0f, state.scroll(-20f, 300f), 0f)
        assertEquals(100f, state.scroll(100f, 300f), 0f)
        assertEquals(200f, state.scroll(500f, 300f), 0f)
        assertEquals(0f, state.fraction, 0f)
    }
}
