package com.sona.music.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp

/** Shared layout and surface tokens; artwork uses a proportional radius at every size. */
internal object SonaUi {
    val pageGutter = 16.dp
    val sectionGap = 12.dp
    val cardRadius = 16.dp
    val cardShape = RoundedCornerShape(cardRadius)
    val artworkShape = RoundedCornerShape(percent = 12)
}
