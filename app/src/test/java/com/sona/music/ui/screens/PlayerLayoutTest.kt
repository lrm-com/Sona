package com.sona.music.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.sona.music.data.SonaSettings
import com.sona.music.model.LyricLine
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [30, 31, 36])
class PlayerLayoutTest {
    @get:Rule val compose = createComposeRule()

    @Test fun seekKeepsNativeSemanticsDraggingAndPauseHeight() {
        val value = mutableFloatStateOf(0.25f)
        val playing = mutableStateOf(false)
        var finished = 0
        compose.setContent {
            MaterialTheme {
                Box(Modifier.width(320.dp)) {
                    PlayerProgressSlider(value.floatValue, true, true, playing.value,
                        { value.floatValue = it }, { finished++ })
                }
            }
        }
        val slider = compose.onNode(SemanticsMatcher.keyIsDefined(SemanticsProperties.ProgressBarRangeInfo))
        val before = slider.fetchSemanticsNode().boundsInRoot.height
        slider.performSemanticsAction(SemanticsActions.SetProgress) { it(0.75f) }
        compose.runOnIdle { assertEquals(0.75f, value.floatValue, 0.001f); assertEquals(1, finished); playing.value = true }
        compose.waitForIdle()
        assertEquals(before, slider.fetchSemanticsNode().boundsInRoot.height, 0.001f)
        slider.performTouchInput { swipe(centerLeft, centerRight, durationMillis = 400) }
        compose.runOnIdle { assertTrue(value.floatValue > 0.9f); assertTrue(finished >= 2); playing.value = false }
        compose.waitForIdle()
        assertEquals(before, slider.fetchSemanticsNode().boundsInRoot.height, 0.001f)
    }

    @Test fun rtlSeekUsesTheNativeMirroredTrack() {
        val value = mutableFloatStateOf(0.5f)
        var finished = 0
        compose.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                MaterialTheme {
                    Box(Modifier.width(320.dp).testTag("slider-layout")) {
                        PlayerProgressSlider(value.floatValue, true, true, false, { value.floatValue = it }, { finished++ })
                    }
                }
            }
        }
        // M3 expands the semantic rectangle by 10dp at each side for TalkBack, not for
        // physical touch. Use the measured layout bounds, not that virtual rectangle.
        val slider = compose.onNodeWithTag("slider-layout")
        val layoutBounds = slider.fetchSemanticsNode().boundsInRoot
        val semanticsBounds = compose.onNode(SemanticsMatcher.keyIsDefined(SemanticsProperties.ProgressBarRangeInfo))
            .fetchSemanticsNode().boundsInRoot
        val diagnostic = "layout=$layoutBounds, semantics=$semanticsBounds"
        slider.performTouchInput { click(centerLeft.copy(x = width * 0.025f)) }
        compose.runOnIdle {
            assertTrue("RTL left tap: value=${value.floatValue}, finished=$finished, $diagnostic", value.floatValue > 0.9f)
            assertEquals(1, finished)
        }
        slider.performTouchInput { click(centerRight.copy(x = width * 0.975f)) }
        compose.runOnIdle {
            assertTrue("RTL right tap: value=${value.floatValue}, finished=$finished, $diagnostic", value.floatValue < 0.1f)
            assertEquals(2, finished)
        }
        slider.performTouchInput { swipe(centerRight.copy(x = width * 0.975f), centerLeft.copy(x = width * 0.025f), 400) }
        compose.runOnIdle { assertTrue(value.floatValue > 0.9f); assertEquals(3, finished) }
    }

    @Test fun sourceAndBothTogglesFitSmallViewportWithLargeSystemFont() {
        var clicks = 0
        compose.setContent {
            val base = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(base.density, fontScale = 2f)) {
                MaterialTheme {
                    Box(Modifier.width(240.dp)) {
                        LyricSourceRow(true, true, true, true, { clicks++ }, { clicks++ }, { clicks++ })
                    }
                }
            }
        }
        val source = compose.onNodeWithText("歌词 · 酷狗")
        val translate = compose.onNodeWithContentDescription("翻译歌词")
        source.assertIsDisplayed().performClick()
        translate.assertIsDisplayed().performClick()
        compose.onNodeWithText("音").assertIsDisplayed().performClick()
        compose.runOnIdle { assertEquals(3, clicks) }
        assertTrue(source.fetchSemanticsNode().boundsInRoot.right <= translate.fetchSemanticsNode().boundsInRoot.left)
        val minimumTouchHeight = with(compose.density) { 48.dp.toPx() }
        assertTrue(source.fetchSemanticsNode().boundsInRoot.height >= minimumTouchHeight)
    }

    @Test fun bigCenteredLyricsNeverCoverSourceOrMeasuredControls() {
        compose.setContent {
            MaterialTheme {
                Column(Modifier.size(width = 320.dp, height = 400.dp)) {
                    Box(Modifier.weight(1f)) {
                        LyricsPage(
                            settings = SonaSettings(lyricFontSize = 40, lyricCentered = true, lyricBlur = false),
                            lyrics = List(30) { LyricLine(it * 1000L, "长句歌词会自然换行，仍可上下滚动", "Translation", "Romanization") },
                            positionMs = 0L, isLoading = false, error = null,
                            controlsVisible = true, topInset = 0.dp, bottomInset = 0.dp,
                            onOpenSettings = {}, onUpdateSettings = {}, onSeek = {},
                        )
                    }
                    Box(Modifier.fillMaxWidth().height(64.dp).testTag("controls"))
                }
            }
        }
        val source = compose.onNodeWithText("歌词 · 酷狗").assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        val controls = compose.onNodeWithTag("controls").fetchSemanticsNode().boundsInRoot
        assertTrue(source.bottom <= controls.top)
        assertTrue(source.top >= 0f)
    }
}
