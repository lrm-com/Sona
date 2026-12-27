// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 lrm-com

package com.sona.music.ui.state

import org.junit.Assert.assertTrue
import org.junit.Test

class LyricWaveGeometryTest {
    @Test fun heldAndNewRowsStayOrderedAtEveryProgress() {
        for (progress in 0..100) {
            val rows = listOf(Triple(0, 60, 40f * (1f - progress / 100f)),
                Triple(64, 110, 5f), Triple(178, 80, null), Triple(262, 70, null))
            val tops = nonOverlappingLyricTops(rows)
            rows.zipWithNext().forEachIndexed { i, (first, _) ->
                assertTrue(tops[i] + first.second <= tops[i + 1])
            }
        }
    }
}
