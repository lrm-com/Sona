// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 lrm-com

package com.sona.music.ui.components

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import com.sona.music.color.hct.Hct

/** Neutral charcoal canvas lets the artwork and a restrained accent carry the page identity. */
internal fun detailReadingBackground(seed: Int): Color {
    val source = Hct.fromInt(seed)
    return Color(Hct.from(source.hue, source.chroma.coerceAtMost(5.0), 18.0).toInt())
}

internal fun detailReadingScheme(background: Color, highlight: Color): ColorScheme {
    val neutral = Hct.fromInt(background.toArgb())
    val accentSource = Hct.fromInt(highlight.toArgb())
    val accent = Color(Hct.from(
        accentSource.hue,
        accentSource.chroma.coerceAtMost(44.0),
        72.0,
    ).toInt())
    val accentContainer = Color(Hct.from(
        accentSource.hue,
        accentSource.chroma.coerceAtMost(26.0),
        28.0,
    ).toInt())
    fun neutralSurface(tone: Double) = Color(Hct.from(
        neutral.hue,
        neutral.chroma.coerceAtMost(4.0),
        tone,
    ).toInt())

    return darkColorScheme(
        primary = accent,
        onPrimary = neutralSurface(12.0),
        primaryContainer = accentContainer,
        onPrimaryContainer = Color.White,
        secondary = accent,
        onSecondary = neutralSurface(12.0),
        secondaryContainer = accentContainer,
        onSecondaryContainer = Color.White,
        tertiary = accent,
        onTertiary = neutralSurface(12.0),
        tertiaryContainer = accentContainer,
        onTertiaryContainer = Color.White,
        background = background,
        onBackground = Color(0xFFF7F5F2),
        surface = background,
        onSurface = Color(0xFFF7F5F2),
        onSurfaceVariant = Color(0xFFC4C0C2),
        surfaceVariant = neutralSurface(22.0),
        surfaceDim = neutralSurface(14.0),
        surfaceBright = neutralSurface(28.0),
        surfaceContainerLowest = neutralSurface(15.0),
        surfaceContainerLow = neutralSurface(20.0),
        surfaceContainer = neutralSurface(22.0),
        surfaceContainerHigh = neutralSurface(24.0),
        surfaceContainerHighest = neutralSurface(27.0),
        surfaceTint = background,
        outline = Color.White.copy(alpha = 0.26f),
        outlineVariant = Color.White.copy(alpha = 0.12f),
    )
}
