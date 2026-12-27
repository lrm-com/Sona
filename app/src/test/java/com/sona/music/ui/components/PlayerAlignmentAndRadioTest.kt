// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 lrm-com

package com.sona.music.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.dp
import com.sona.music.data.*
import com.sona.music.model.Song
import com.sona.music.ui.screens.PlayerProgressSlider
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [30, 31, 36])
class PlayerAlignmentAndRadioTest {
    @get:Rule val compose = createComposeRule()

    @Test fun nativeTrackEndpointsMatchTheTextColumnNotTheExpandedTouchRectangle() {
        compose.setContent { MaterialTheme { Column(Modifier.width(360.dp).padding(horizontal = 16.dp)) {
            Text("歌曲 / 艺术家", Modifier.fillMaxWidth().testTag("reference-column"))
            PlayerProgressSlider(.5f, true, false, false, {}, {})
        } } }
        val text = compose.onNodeWithTag("reference-column").fetchSemanticsNode().boundsInRoot
        val track = compose.onNodeWithTag("player-progress-track", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
        assertEquals(text.left, track.left, 1f)
        assertEquals(text.right, track.right, 1f)
    }

    @Test fun radioModesAndCandidateSelectionUseRealItemsEvenWithoutArtwork() {
        fun track(index: Long) = RadioTrack(RadioRecommendation(Song("$index", "候选 $index", "艺人", "", "3:00", 0, hash = "h$index")), index, 1, RadioMode.HEART)
        val items = List(4) { track(it + 1L) }
        val state = mutableStateOf(RadioState(accountId = 7, preview = items[0], buffer = items))
        var selected: String? = null
        var mode: RadioMode? = null
        var played = 0
        compose.setContent { MaterialTheme { Box(Modifier.size(360.dp, 760.dp)) {
            PersonalRadioCard(state.value, false, { mode = it }, { played++ }, {}, { selected = it.key }, {}, {})
        } } }
        compose.onNodeWithText("小众").performClick()
        compose.runOnIdle { assertEquals(RadioMode.NICHE, mode); assertEquals(0, played) }
        compose.onNodeWithContentDescription("播放待播歌曲：候选 2").performClick()
        compose.runOnIdle { assertEquals(items[1].key, selected) }
        compose.onNodeWithContentDescription("播放电台").performClick()
        compose.runOnIdle { assertEquals(1, played); state.value = state.value.copy(loading = true) }
        compose.onNodeWithContentDescription("播放电台").assertIsNotEnabled()
    }
}
