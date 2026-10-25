package com.sona.music.ui.components

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import com.sona.music.color.hct.Hct

/** A subdued reading canvas, not a solid swatch of the cover's most saturated color. */
internal fun detailReadingBackground(seed: Int): Color {
    val source = Hct.fromInt(seed)
    return Color(Hct.from(source.hue, source.chroma.coerceAtMost(10.0), 18.0 + source.tone * 0.1).toInt())
}

internal fun detailReadingScheme(background: Color, highlight: Color): ColorScheme {
    val base = Hct.fromInt(background.toArgb())
    fun surface(delta: Double) = Color(Hct.from(base.hue, base.chroma.coerceAtMost(10.0),
        (base.tone + delta).coerceIn(8.0, 38.0)).toInt())
    return darkColorScheme(
        primary = highlight, onPrimary = surface(-6.0), primaryContainer = surface(6.0), onPrimaryContainer = Color.White,
        secondary = highlight, onSecondary = surface(-6.0), secondaryContainer = surface(4.0), onSecondaryContainer = Color.White,
        tertiary = highlight, onTertiary = surface(-6.0), tertiaryContainer = surface(6.0), onTertiaryContainer = Color.White,
        background = background, onBackground = Color.White,
        surface = background, onSurface = Color.White, onSurfaceVariant = Color.White.copy(alpha = 0.76f),
        surfaceVariant = surface(4.0), surfaceDim = surface(-2.0), surfaceBright = surface(8.0),
        surfaceContainerLowest = surface(-2.0), surfaceContainerLow = surface(2.0), surfaceContainer = surface(4.0),
        surfaceContainerHigh = surface(6.0), surfaceContainerHighest = surface(8.0),
        // Explicit layers above replace elevation-dependent, sometimes unexpectedly colored tint.
        surfaceTint = background, outline = Color.White.copy(alpha = 0.26f), outlineVariant = Color.White.copy(alpha = 0.12f),
    )
}
