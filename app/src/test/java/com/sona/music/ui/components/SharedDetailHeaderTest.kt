// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 lrm-com

package com.sona.music.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.dp
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [30, 31, 36])
class SharedDetailHeaderTest {
    @get:Rule val compose = createComposeRule()

    @Test fun emptyTabSharesHeaderWhileThreeListsKeepIndependentOffsets() {
        val header = SharedHeaderState()
        val selected = mutableIntStateOf(0)
        val lists = List(3) { LazyListState() }
        compose.setContent {
            MaterialTheme {
                Box(Modifier.size(width = 360.dp, height = 640.dp)) {
                    SharedDetailHeaderLayout(
                        state = header,
                        header = { height, _ -> Box(Modifier.fillMaxWidth().height(height)) },
                        chrome = {
                            Row {
                                listOf("songs", "grid", "rows").forEachIndexed { index, label ->
                                    TextButton(onClick = { selected.intValue = index }) { Text(label) }
                                }
                            }
                        },
                        topBar = { },
                    ) {
                        key(selected.intValue) {
                        LazyColumn(state = lists[selected.intValue], modifier = Modifier.fillMaxSize().testTag("body")) {
                            // The middle (grid) tab is intentionally empty.
                            items(if (selected.intValue == 1) 0 else 60) {
                                Text("row $it", Modifier.height(48.dp))
                            }
                        }
                        }
                    }
                }
            }
        }
        compose.onNodeWithTag("body").performTouchInput { swipeUp() }
        compose.onNodeWithTag("body").performTouchInput { swipeUp() }
        compose.waitForIdle()
        var fraction = 0f
        var index = 0
        var offset = 0
        compose.runOnIdle {
            fraction = header.fraction
            assertTrue(fraction > 0f)
            index = lists[0].firstVisibleItemIndex
            offset = lists[0].firstVisibleItemScrollOffset
        }
        compose.onNodeWithText("grid").performClick()
        compose.runOnIdle { assertEquals(fraction, header.fraction, 0.001f) }
        compose.onNodeWithText("rows").performClick()
        compose.onNodeWithTag("body").performTouchInput { swipeUp() }
        compose.onNodeWithText("songs").performClick()
        compose.runOnIdle {
            assertEquals(index, lists[0].firstVisibleItemIndex)
            assertEquals(offset, lists[0].firstVisibleItemScrollOffset)
        }
        compose.onNodeWithText("grid").performClick()
        compose.onNodeWithTag("body").performTouchInput { swipeDown() }
        compose.runOnIdle { assertTrue("An empty list can expand the shared cover", header.fraction < fraction) }
    }
}
