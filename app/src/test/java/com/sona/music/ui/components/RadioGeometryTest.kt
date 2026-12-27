// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 lrm-com

package com.sona.music.ui.components

import androidx.compose.ui.unit.dp
import org.junit.Assert.*
import org.junit.Test

class RadioGeometryTest {
    @Test fun compactPhonesReserveAnExposedCandidateInsteadOfStackingCoversUnderThePanel() {
        for (width in listOf(240, 256, 280, 288, 328, 379, 400)) {
            val geometry = radioLayout(width.dp)
            assertTrue(geometry.panelWidth >= 172.dp)
            assertTrue(geometry.currentPeek > 0.dp)
            assertTrue(geometry.currentPeek < geometry.discSize)
            assertTrue("$width dp", width.dp - geometry.panelWidth - geometry.currentPeek - geometry.leadingGap >= 48.dp - .1.dp)
            assertTrue(geometry.playSize >= 48.dp)
            assertTrue(geometry.dismissSize >= 48.dp)
        }
    }

    @Test fun phonesKeepLargeRecordsWithAVisibleCandidate() {
        val phone = radioLayout(328.dp)
        assertTrue(phone.discSize >= 110.dp)
        assertTrue(phone.discSize <= 125.dp)
        assertEquals(phone.discSize.value / 2f, phone.currentPeek.value, .1f)
        assertTrue(328.dp - phone.panelWidth - phone.currentPeek - phone.gap >= 48.dp)
        assertTrue(phone.panelMinimumHeight < 230.dp)
        for (width in listOf(704, 808, 1024, 1440)) {
            val geometry = radioLayout(width.dp)
            assertTrue(geometry.wide)
            assertTrue(geometry.panelMinimumHeight <= 200.dp)
            assertEquals(geometry.discSize.value / 2f, geometry.currentPeek.value, .1f)
        }
    }
}
