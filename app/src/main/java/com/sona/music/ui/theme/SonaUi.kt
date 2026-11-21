package com.sona.music.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp

/** Shared Material 3 Expressive layout, shape and motion tokens. */
internal object SonaUi {
    val pageGutter = 16.dp
    val sectionGap = 12.dp
    val compactGap = 8.dp
    val cardRadius = 20.dp
    val cardShape = RoundedCornerShape(cardRadius)
    val controlShape = RoundedCornerShape(16.dp)
    val sheetShape = RoundedCornerShape(28.dp)
    val expressiveShape = RoundedCornerShape(32.dp)
    val artworkShape = RoundedCornerShape(percent = 12)

    const val motionShortMillis = 160
    const val motionStandardMillis = 240
    const val motionEmphasizedMillis = 360
    const val staggerStepMillis = 28
}
