// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 lrm-com

package com.sona.music.ui.components

import androidx.compose.runtime.Immutable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** The information card overlays the record train. Never replace this with a second row of covers. */
@Immutable
internal data class RadioLayout(
    val panelWidth: Dp,
    val panelMinimumHeight: Dp,
    val discSize: Dp,
    val currentPeek: Dp,
    val gap: Dp,
    val leadingGap: Dp,
    val panelPadding: Dp,
    val playSize: Dp,
    val dismissSize: Dp,
    val wide: Boolean,
)

internal fun radioLayout(width: Dp): RadioLayout {
    val wide = width >= 600.dp
    val panel = if (wide) (width.value * .31f).coerceIn(224f, 440f).dp
        else (width.value * .53f).coerceIn(172f, 224f).dp
    val height = if (wide) 190.dp else 173.dp
    val disc = if (wide) (width.value * .20f).coerceIn(128f, 180f).dp else (width.value * .35f).coerceIn(84f, 136f).dp
    val gap = if (wide) 12.dp else 8.dp
    // A small phone hides more of the current record, not the next record's touch target.
    // The outer stage is at least 240dp wide; smaller hosts can pan the whole composition.
    val peek = minOf(disc / 2f, width - panel - gap - 48.dp).coerceAtLeast(8.dp)
    return RadioLayout(panel, height, disc, peek, gap, gap,
        panelPadding = if (wide) (panel.value * .06f).coerceIn(16f, 28f).dp else 10.dp,
        playSize = if (wide) (panel.value * .21f).coerceIn(56f, 88f).dp else 48.dp,
        dismissSize = if (wide) (panel.value * .17f).coerceIn(48f, 72f).dp else 48.dp,
        wide = wide)
}
