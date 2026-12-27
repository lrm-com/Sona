// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 lrm-com

package com.sona.music.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Test

class LyricFilterTest {
    private fun line(text: String) = LyricLine(timeMs = 0L, text = text)

    @Test fun emptyRuleKeepsAllLines() {
        val lines = listOf(line("作词：某人"), line("翻译：水印"), line("晴天"))
        assertSame(lines, filterLyricLines(lines, ""))
        assertSame(lines, filterLyricLines(lines, "   "))
    }

    @Test fun matchingLinesAreHidden() {
        val lines = listOf(line("作词：某人"), line("翻译：水印"), line("晴天"), line("[ar:周杰伦]"))
        val filtered = filterLyricLines(lines, "翻译|\\[")
        assertEquals(listOf("作词：某人", "晴天"), filtered.map { it.text })
    }

    @Test fun invalidRegexFallsBackToOriginal() {
        val lines = listOf(line("晴天"), line("翻译：水印"))
        assertSame(lines, filterLyricLines(lines, "("))
    }

    @Test fun matchIsSubstringNotFullMatch() {
        val lines = listOf(line("罗马音：qing tian"), line("晴天"))
        val filtered = filterLyricLines(lines, "罗马音")
        assertEquals(listOf("晴天"), filtered.map { it.text })
    }
}
