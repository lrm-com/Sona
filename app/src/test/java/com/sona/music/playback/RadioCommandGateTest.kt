// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 lrm-com

package com.sona.music.playback

import com.sona.music.data.RadioMode
import org.junit.Assert.*
import org.junit.Test

class RadioCommandGateTest {
    @Test fun feedbackCommandsRequireAnIssuedUnexpiredSameAccountTicketAndCannotReplay() {
        var time = 1000L
        val gate = RadioCommandGate { time }
        assertNull(gate.consume("external-intent", 7))
        val first = gate.issue(7, "dislike", RadioMode.NICHE, "candidate")
        assertEquals("dislike", gate.consume(first, 7)?.action)
        assertNull(gate.consume(first, 7))
        val switched = gate.issue(7, "play", null, null)
        assertNull(gate.consume(switched, 8))
        val expired = gate.issue(7, "play", null, null)
        time += 30_001
        assertNull(gate.consume(expired, 7))
    }
}
