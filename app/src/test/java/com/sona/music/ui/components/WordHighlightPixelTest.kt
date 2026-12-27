// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 lrm-com

package com.sona.music.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.text.drawText
import com.sona.music.ui.state.timedTextRanges
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.dp
import com.sona.music.model.LyricLine
import com.sona.music.model.LyricWord
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.math.ceil
import kotlin.math.floor

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [30, 31, 36])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class WordHighlightPixelTest {
    @get:Rule val compose = createComposeRule()

    @Test fun unequalRealWordDurationsUseFullBrightnessThroughoutTheSweepNotOnlyAtCompletion() {
        val position = mutableLongStateOf(0)
        val line = LyricLine(0, "HH", words = listOf(LyricWord("H", 0, 300), LyricWord("H", 300, 900)))
        compose.setContent { MaterialTheme { Box(Modifier.width(220.dp).background(Color.Black).testTag("painted-lyrics")) {
            // This must match production's translucent base, not opaque Color.Gray.
            TimedLyricParagraph(line, { position.longValue }, Color.White.copy(alpha = .34f), Color.White, 40, 600, false, false)
        } } }
        val layouts = mutableListOf<TextLayoutResult>()
        compose.onNodeWithText("HH").performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(layouts) }
        val layout = layouts.single()
        fun peak(rect: Rect): Float {
            val bitmap = android.graphics.Bitmap.createBitmap(layout.size.width, layout.size.height, android.graphics.Bitmap.Config.ARGB_8888).asImageBitmap()
            compose.runOnIdle {
                CanvasDrawScope().draw(compose.density, LayoutDirection.Ltr, Canvas(bitmap), Size(layout.size.width.toFloat(), layout.size.height.toFloat())) {
                    drawRect(Color.Black)
                    drawText(layout, color = Color.White.copy(alpha = .34f))
                    drawTimedLyricHighlight(layout, layoutTimedWords(layout, timedTextRanges(line)), position.longValue, Color.White, false)
                }
            }
            val pixels = bitmap.toPixelMap()
            var peak = 0f
            for (y in floor(rect.top).toInt().coerceAtLeast(0) until ceil(rect.bottom).toInt().coerceAtMost(pixels.height))
                for (x in floor(rect.left).toInt().coerceAtLeast(0) until ceil(rect.right).toInt().coerceAtMost(pixels.width))
                    peak = maxOf(peak, pixels[x, y].red)
            return peak
        }
        val first = layout.getBoundingBox(0)
        assertTrue(peak(first) < .55f)
        compose.runOnIdle { position.longValue = 150 }
        assertTrue("First real word at 50% must already contain opaque highlighted ink", peak(first.copy(right = first.center.x - 1)) > .9f)
        val second = layout.getBoundingBox(1)
        compose.runOnIdle { position.longValue = 750 }
        assertTrue("Second, longer word at its own 50%", peak(second.copy(right = second.center.x - 1)) > .9f)
        assertTrue("Unpainted half must remain the base, not jump ahead", peak(second.copy(left = second.center.x + 3)) < .6f)
        compose.runOnIdle { position.longValue = 1200 }
        assertTrue(peak(second.copy(left = second.center.x + 3)) > .9f)
    }
}
