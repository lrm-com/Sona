// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 lrm-com

package com.sona.music.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.dp
import com.sona.music.model.LyricLine
import com.sona.music.model.LyricWord
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [30, 31, 36])
class TimedLyricsLayoutTest {
    @get:Rule val compose = createComposeRule()

    @Test fun timedHighlightIsOneAccessibleParagraphAndDoesNotReflowEnglishWrapping() {
        val position = mutableLongStateOf(0)
        val line = LyricLine(0, "Hello  beautiful world!", words = listOf(
            LyricWord("Hello", 0, 800), LyricWord("beautiful", 800, 1800), LyricWord("world!", 2600, 1400)))
        compose.setContent {
            MaterialTheme { Box(Modifier.width(180.dp)) {
                TimedLyricParagraph(line, { position.longValue }, Color.White.copy(alpha = .34f), Color.White, 24, 600, false, true)
            } }
        }
        compose.onAllNodesWithText(line.text).assertCountEquals(1)
        val before = compose.onNodeWithText(line.text).fetchSemanticsNode().boundsInRoot
        assertTrue(before.height > with(compose.density) { 32.dp.toPx() })
        compose.runOnIdle { position.longValue = 1600 }
        compose.waitForIdle()
        assertEquals(before, compose.onNodeWithText(line.text).fetchSemanticsNode().boundsInRoot)
        compose.runOnIdle { position.longValue = 3900 }
        assertEquals(before, compose.onNodeWithText(line.text).fetchSemanticsNode().boundsInRoot)
    }

    @Test fun featheredViewportDoesNotDuplicateSemanticsOrInterceptInput() {
        var calls = 0
        compose.setContent {
            MaterialTheme { Box(Modifier.size(240.dp, 180.dp).softEdges()) {
                TextButton(onClick = { calls++ }) { Text("真实按钮") }
            } }
        }
        compose.onAllNodesWithText("真实按钮").assertCountEquals(1)
        compose.onNodeWithText("真实按钮").performClick()
        compose.runOnIdle { assertEquals(1, calls) }
    }
}
