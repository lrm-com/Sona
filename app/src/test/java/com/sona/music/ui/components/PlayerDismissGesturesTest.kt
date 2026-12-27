// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 lrm-com

package com.sona.music.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.dp
import com.sona.music.ui.screens.PlayerProgressSlider
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [30, 31, 36])
class PlayerDismissGesturesTest {
    @get:Rule val compose = createComposeRule()

    @Test fun listScrollsFirstThenHandsOffAtTopAndModalDisablesDismissal() {
        val list = LazyListState(20, 0)
        val offset = mutableFloatStateOf(0f)
        val enabled = mutableStateOf(true)
        val progress = mutableFloatStateOf(0.5f)
        var finishes = 0
        var clicks = 0
        compose.setContent {
            val connection = rememberPlayerDismissConnection(
                enabled.value, { offset.floatValue },
                { delta ->
                    val old = offset.floatValue
                    offset.floatValue = (old + delta).coerceAtLeast(0f)
                    offset.floatValue - old
                },
                { finishes++ },
            )
            MaterialTheme {
                Column(Modifier.size(width = 320.dp, height = 560.dp).nestedScroll(connection)) {
                    TextButton(onClick = { clicks++ }) { Text("action") }
                    LazyColumn(state = list, modifier = Modifier.weight(1f).testTag("scroll")) {
                        items(80) { Text("row $it", Modifier.height(48.dp).fillMaxWidth()) }
                    }
                    PlayerProgressSlider(progress.floatValue, true, true, false, { progress.floatValue = it }, {})
                }
            }
        }
        compose.onNodeWithTag("scroll").performTouchInput { swipeDown() }
        compose.runOnIdle {
            assertEquals("A scrolled list must not dismiss", 0f, offset.floatValue, 0f)
            list.requestScrollToItem(0)
        }
        compose.onNodeWithText("action").performClick()
        compose.onNode(SemanticsMatcher.keyIsDefined(SemanticsProperties.ProgressBarRangeInfo))
            .performTouchInput { swipe(centerLeft, centerRight, 400) }
        compose.runOnIdle {
            assertEquals(1, clicks)
            assertTrue(progress.floatValue > 0.9f)
            assertEquals(0f, offset.floatValue, 0f)
        }
        compose.onNodeWithTag("scroll").performTouchInput { swipeDown() }
        compose.runOnIdle {
            assertTrue("Remaining downward drag should move the sheet", offset.floatValue > 0f)
            assertEquals(1, finishes)
            offset.floatValue = 0f
            enabled.value = false // e.g. the quality/lyric settings modal is open
        }
        compose.onNodeWithTag("scroll").performTouchInput { swipeDown() }
        compose.runOnIdle { assertEquals(0f, offset.floatValue, 0f); assertEquals(1, finishes) }
    }
}
