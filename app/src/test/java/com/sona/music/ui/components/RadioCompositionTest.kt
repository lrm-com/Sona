// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 lrm-com

package com.sona.music.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.sona.music.data.*
import com.sona.music.model.Song
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [30, 31, 36], qualifiers = "w360dp-h800dp-mdpi")
class RadioCompositionTest {
    @get:Rule val compose = createComposeRule()
    private val tracks = List(4) { index -> RadioTrack(RadioRecommendation(
        Song("$index", "曲目 $index", "艺术家", "专辑", "3:00", 0, hash = "hash$index")), index.toLong(), 1, RadioMode.NICHE) }

    @Test fun phoneHasOneHorizontalStageAndAClickableCandidateBesideTheOverlaidPanel() {
        var selected: String? = null
        var plays = 0
        val state = mutableStateOf(RadioState(accountId = 7, mode = RadioMode.NICHE, current = tracks[0],
            active = true, buffer = tracks.drop(1)))
        compose.setContent { MaterialTheme(colorScheme = darkColorScheme()) { Box(Modifier.size(360.dp, 700.dp)) {
            PersonalRadioCard(state.value, false, {}, { plays++ }, {}, { selected = it.key }, {}, {})
        } } }
        val panel = compose.onNodeWithTag("radio-info-panel").fetchSemanticsNode().boundsInRoot
        val stage = compose.onNodeWithTag("radio-stage").fetchSemanticsNode().boundsInRoot
        val current = compose.onNodeWithTag("radio-current-disc", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
        val candidate = compose.onNodeWithContentDescription("播放待播歌曲：曲目 1").fetchSemanticsNode().boundsInRoot
        assertTrue("Phone radio should be compact: $panel", panel.height <= with(compose.density) { 216.dp.toPx() } + 1f)
        assertEquals("Record stage should reach the screen edge", with(compose.density) { 360.dp.toPx() }, stage.right, 1f)
        assertEquals(stage.top, panel.top, 1f)
        assertEquals(stage.bottom, panel.bottom, 1f)
        assertEquals(panel.center.y, current.center.y, 1f)
        assertEquals(current.center.y, candidate.center.y, 1f)
        assertTrue("Current record peeks out, rather than sitting inside/below the card", current.left >= panel.right - 1f)
        assertTrue("At least 48dp of a pending record must be reachable on a phone", candidate.width >= with(compose.density) { 48.dp.toPx() } - 1f)
        assertTrue(candidate.top >= panel.top && candidate.bottom <= panel.bottom)
        // Blank panel edge must not accidentally select a record drawn behind it.
        compose.onNodeWithTag("radio-info-panel").performTouchInput { click(Offset(width - 2f, height * .5f)) }
        compose.runOnIdle { assertNull(selected); assertEquals(0, plays) }
        compose.onNodeWithContentDescription("播放待播歌曲：曲目 1").performClick()
        compose.runOnIdle {
            assertEquals(tracks[1].key, selected)
            state.value = state.value.copy(current = tracks[1], buffer = tracks.drop(2))
        }
        compose.waitForIdle()
        assertEquals(panel, compose.onNodeWithTag("radio-info-panel").fetchSemanticsNode().boundsInRoot)
        assertEquals(stage, compose.onNodeWithTag("radio-stage").fetchSemanticsNode().boundsInRoot)
    }

    @Test fun draggingToCandidateSelectsIt() {
        var selected: String? = null
        compose.setContent { MaterialTheme {
            Box(Modifier.size(360.dp, 700.dp)) {
                PersonalRadioCard(RadioState(accountId = 7, current = tracks[0], active = true,
                    buffer = tracks.drop(1)), false, {}, {}, {}, { selected = it.key }, {}, {})
            }
        } }
        compose.onNodeWithTag("radio-candidates").performTouchInput { swipeLeft() }
        compose.waitUntil(5_000) { selected != null }
        assertTrue(selected in tracks.drop(1).map { it.key })
    }

    @Test fun largeTypeKeepsControlsInsideTheSameHorizontalPanel() {
        compose.setContent { MaterialTheme(colorScheme = darkColorScheme()) {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, 2f)) {
                Box(Modifier.size(360.dp, 780.dp)) {
                    PersonalRadioCard(RadioState(accountId = 7, mode = RadioMode.NICHE,
                        preview = tracks[0], buffer = tracks), false, {}, {}, {}, {}, {}, {})
                }
            }
        } }
        val panel = compose.onNodeWithTag("radio-info-panel").fetchSemanticsNode().boundsInRoot
        for (tag in listOf("radio-mode-tabs", "radio-title", "radio-track-caption", "radio-play", "radio-dislike")) {
            val rect = compose.onNodeWithTag(tag, useUnmergedTree = true).assertIsDisplayed().fetchSemanticsNode().boundsInRoot
            assertTrue("$tag must fit in panel: $rect / $panel", rect.left >= panel.left && rect.right <= panel.right + 1f && rect.bottom <= panel.bottom + 1f)
        }
        compose.onNodeWithTag("radio-candidates").performScrollToNode(hasContentDescription("播放待播歌曲：曲目 2"))
        compose.onNodeWithContentDescription("播放待播歌曲：曲目 2").assertIsDisplayed()
    }
}
