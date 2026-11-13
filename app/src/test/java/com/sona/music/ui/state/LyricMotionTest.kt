package com.sona.music.ui.state

import com.sona.music.model.LyricLine
import com.sona.music.model.LyricWord
import org.junit.Assert.*
import org.junit.Test

class LyricMotionTest {
    @Test fun clockStopsOnPauseResetsOnSeekAndCannotRunFarAheadOfThePlayer() {
        val clock = LyricPlaybackClock()
        clock.update(1_000, true, 1_000_000_000)
        assertEquals(1_016L, clock.positionAt(1_016_000_000))
        assertEquals(1_180L, clock.positionAt(9_000_000_000))
        clock.update(30_000, false, 9_000_000_000)
        assertEquals(30_000L, clock.positionAt(12_000_000_000))
        clock.update(500, true, 12_000_000_000)
        assertEquals(520L, clock.positionAt(12_020_000_000))
    }

    @Test fun paragraphRangesKeepOriginalWhitespaceAndRejectMismatchedTiming() {
        val words = listOf(LyricWord("Hello", 0, 500), LyricWord("world!", 500, 1000))
        val line = LyricLine(1_000, "Hello  world!", words = words)
        assertEquals(listOf(0 to 5, 7 to 13), timedTextRanges(line).map { it.start to it.end })
        assertTrue(timedTextRanges(line.copy(text = "Different lyrics")).isEmpty())
        assertEquals(0.5f, lyricWordProgress(words[1], 1000), 0.001f)
        assertEquals(0f, longNoteEmphasis(words[0], 0.5f), 0f)
        assertTrue(longNoteEmphasis(words[1], 0.5f) > 0.99f)
        assertEquals(0f, longNoteEmphasis(words[1], 1f), 0.001f)
    }

    @Test fun browsingRemainsReadableAndTheActiveLineIsNeverBlurred() {
        val near = lyricDepth(0.1f, false, false, true, true, true)
        val far = lyricDepth(1f, false, false, true, true, true)
        assertTrue(near.alpha > far.alpha)
        assertTrue(near.scale > far.scale)
        assertTrue(far.blurStep > near.blurStep)
        assertEquals(LyricDepth(1f, 1f, 0), lyricDepth(1f, true, false, true, true, true))
        val browsingFar = lyricDepth(1f, false, true, true, true, true)
        assertTrue(browsingFar.alpha < 0.88f && browsingFar.alpha > far.alpha)
        assertTrue(browsingFar.scale < 1f && browsingFar.scale > far.scale)
        assertEquals(8, browsingFar.blurStep)
        assertEquals(0, lyricDepth(1f, false, true, true, true, false).blurStep)
        assertEquals(0, lyricDepth(0.1f, false, true, true, true, true).blurStep)
    }

    @Test fun staggeredLyricsUseVerticalPerLineSpringDelaysNotAlternatingHorizontalOffsets() {
        assertEquals(LyricStagger(0L, 0f), lyricStagger(4, 4))
        val above = lyricStagger(3, 4)
        val below = lyricStagger(5, 4)
        assertEquals(above.delayMs, below.delayMs)
        assertTrue(above.offsetDp < 0f)
        assertTrue(below.offsetDp > 0f)
        assertTrue(lyricStagger(0, 4).delayMs > above.delayMs)
        assertTrue(kotlin.math.abs(lyricStagger(0, 4).offsetDp) <= 9.5f)
    }

    @Test fun gapUsesRealWordEndAndDoesNotInventAnLrcDuration() {
        val first = LyricLine(0, "one", words = listOf(LyricWord("one", 0, 1000)))
        val next = LyricLine(10_000, "two")
        assertEquals(LyricGap(1, 8_000L), lyricGap(listOf(first, next), 2_000))
        assertEquals(8_000L, lyricGapRemaining(listOf(first, next), 2_000))
        assertNull(lyricGapRemaining(listOf(first.copy(words = emptyList()), next), 2_000))
        assertNull(lyricGapRemaining(listOf(first, next), 500))
    }
    @Test fun repeatedCompositionDoesNotReanchorAndFreshSamplesDoNotRewindTheSweep() {
        val clock = LyricPlaybackClock()
        assertTrue(clock.update(1000, true, 1_000_000_000))
        assertFalse(clock.update(1000, true, 1_050_000_000))
        assertEquals(1060L, clock.positionAt(1_060_000_000))
        clock.update(1060, true, 1_080_000_000)
        assertTrue(clock.positionAt(1_080_000_000) >= 1080)
        clock.update(500, true, 1_090_000_000)
        assertEquals(500L, clock.positionAt(1_090_000_000))
    }

    @Test fun realUnequalDurationsAndActivationOffsetsAreNotRewritten() {
        val line = LyricLine(1000, "你好", words = listOf(LyricWord("你", 200, 300), LyricWord("好", 500, 900)))
        assertEquals(1200L, lyricActivationTime(line))
        assertEquals(.5f, lyricWordProgress(line.words[0], 350), .001f)
        assertEquals(.5f, lyricWordProgress(line.words[1], 950), .001f)
        assertFalse(hasRealWordTiming(line.copy(wordsEstimated = true)))
        assertTrue(timedTextRanges(line.copy(wordsEstimated = true)).isEmpty())
        assertTrue(lyricSweepFeather(3f, 2.99f, 2f) < .01f)
    }

}
