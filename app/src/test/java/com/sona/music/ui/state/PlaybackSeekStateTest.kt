// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 lrm-com

package com.sona.music.ui.state

import org.junit.Assert.*
import org.junit.Test

class PlaybackSeekStateTest {
    @Test fun coldSelectionKeepsTheLatestSeekUntilTheSamePreparedSongAcknowledgesIt() {
        val state = PlaybackSeekState()
        state.select("restored")
        state.request("restored", 30_000, 180_000)
        state.request("restored", 90_000, 180_000)
        assertEquals(90_000L, state.position("restored", null, 0))
        assertFalse(state.acknowledge("other", 90_000, 180_000, true))
        assertFalse(state.acknowledge("restored", 90_000, 180_000, false))
        assertEquals(90_000L, state.pending("restored"))
        assertTrue(state.acknowledge("restored", 90_030, 180_000, true))
        assertNull(state.pending("restored"))
        assertEquals(90_050L, state.position("restored", "restored", 90_050))
    }

    @Test fun changingSongNeverReusesOldDurationOrPendingPosition() {
        val state = PlaybackSeekState()
        state.request("one", 999_000, 180_000)
        assertEquals(180_000L, state.pending("one"))
        state.select("two")
        assertNull(state.pending("one"))
        assertEquals(0L, state.position("two", "one", 50_000))
        state.request("two", -50, 120_000)
        assertEquals(0L, state.pending("two"))
    }

    @Test fun metadataIsAnHonestFallbackNotAFakeOneMillisecondRange() {
        assertEquals(269_000L, metadataDurationMs("04:29"))
        assertEquals(3_661_000L, metadataDurationMs("1:01:01"))
        listOf("", "未知", "--:--", "00:00", "4:89", "1:90:10", "-3:20", "1:two:03", "999999999999999999:01").forEach {
            assertEquals(it, 0L, metadataDurationMs(it))
        }
    }
}
