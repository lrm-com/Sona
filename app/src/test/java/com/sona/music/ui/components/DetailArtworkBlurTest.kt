// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 lrm-com

package com.sona.music.ui.components

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DetailArtworkBlurTest {
    @Test
    fun solidCoverKeepsItsColorIncludingEdges() {
        val color = 0xFF865241.toInt()
        val input = IntArray(7 * 5) { color }
        assertArrayEquals(input, blurDetailPixels(input, 7, 5, 5))
    }

    @Test
    fun blurReallyRemovesHighFrequencyDetail() {
        val input = IntArray(9 * 9) { if (it % 2 == 0) 0xFFFFFFFF.toInt() else 0xFF000000.toInt() }
        val result = blurDetailPixels(input, 9, 9, 3)
        assertTrue((result[4 * 9 + 4] and 255) in 100..155)
        assertTrue(result.all { (it ushr 24) == 255 })
    }

    @Test
    fun singlePixelAndNarrowCoversAreSafe() {
        assertArrayEquals(intArrayOf(0xFF123456.toInt()), blurDetailPixels(intArrayOf(0xFF123456.toInt()), 1, 1, 5))
        assertEquals(6, blurDetailPixels(IntArray(6) { 0xFF123456.toInt() }, 1, 6, 5).size)
    }

    @Test
    fun zeroRadiusLeavesOpaqueImageUnchanged() {
        val pixels = intArrayOf(0xFF123456.toInt(), 0xFFABCDEF.toInt())
        assertArrayEquals(pixels, blurDetailPixels(pixels, 2, 1, 0))
    }
}
