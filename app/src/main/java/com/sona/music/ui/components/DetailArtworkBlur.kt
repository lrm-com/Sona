// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 lrm-com

package com.sona.music.ui.components

/** Edge-clamped, opaque RGB blur. The tiny working bitmap bounds CPU and memory cost. */
internal fun blurDetailPixels(input: IntArray, width: Int, height: Int, radius: Int): IntArray {
    require(width > 0 && height > 0 && input.size == width * height && radius >= 0)
    fun pass(source: IntArray, horizontal: Boolean): IntArray {
        val output = IntArray(source.size)
        val length = if (horizontal) width else height
        val lines = if (horizontal) height else width
        val count = radius * 2 + 1
        for (line in 0 until lines) {
            fun index(position: Int): Int = if (horizontal) line * width + position else position * width + line
            var red = 0
            var green = 0
            var blue = 0
            fun add(position: Int, sign: Int) {
                val color = source[index(position.coerceIn(0, length - 1))]
                red += ((color ushr 16) and 255) * sign
                green += ((color ushr 8) and 255) * sign
                blue += (color and 255) * sign
            }
            for (offset in -radius..radius) add(offset, 1)
            for (position in 0 until length) {
                output[index(position)] = (0xFF shl 24) or ((red / count) shl 16) or
                    ((green / count) shl 8) or (blue / count)
                add(position - radius, -1)
                add(position + radius + 1, 1)
            }
        }
        return output
    }
    return pass(pass(input, true), false)
}
