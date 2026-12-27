// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 lrm-com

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

    @Test fun amllCascadeDelaysWalkTopDownAndDecayBelowFocus() {
        // AMLL index.ts: 50ms per visible line top→bottom, ×1/1.05 after the focus line.
        val delays = lyricStaggerCascadeDelays(listOf(3, 4, 5, 6, 7), activeIndex = 5)
        assertEquals(0L, delays[3])
        assertEquals(50L, delays[4])
        assertEquals(100L, delays[5])
        assertEquals(150L, delays[6])
        assertEquals(197L, delays[7]) // 150 + 50/1.05 = 197.6
        // Above the focus the step stays a constant 50ms (no decay).
        val above = lyricStaggerCascadeDelays(listOf(0, 1, 2), activeIndex = 2)
        assertEquals(0L, above[0])
        assertEquals(50L, above[1])
        assertEquals(100L, above[2])
    }

    @Test fun amllCascadeHandlesEmptyAndSingleLine() {
        assertTrue(lyricStaggerCascadeDelays(emptyList(), activeIndex = 0).isEmpty())
        assertEquals(0L, lyricStaggerCascadeDelays(listOf(0), activeIndex = 0)[0])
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

    @Test fun intervalSpringPolicyMapsGapsOntoAmlLStiffnessBandWithConstantRatio() {
        // Short gaps snap (220), long gaps glide (170), and the band is clamped.
        val fast = intervalSpringPolicy(100L)
        val slow = intervalSpringPolicy(800L)
        val mid = intervalSpringPolicy(450L)
        assertEquals(220f, fast.first, 0.01f)
        assertEquals(170f, slow.first, 0.01f)
        // Clamped ends: 0 snaps at the 100ms floor (220), 5000 glides at the 800ms cap (170).
        assertEquals(220f, intervalSpringPolicy(0L).first, 0.01f)
        assertEquals(170f, intervalSpringPolicy(5_000L).first, 0.01f)
        assertTrue("midpoint between the band ends", mid.first in 170f..220f)
        assertTrue(mid.first < fast.first && mid.first > slow.first)
        // damping = sqrt(k) * 2.2 ⇒ Compose dampingRatio is 1.1 everywhere.
        listOf(fast, slow, mid).forEach { (_, ratio) -> assertEquals(1.1f, ratio, 0.001f) }
    }

}
