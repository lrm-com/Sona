// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 lrm-com

package com.sona.music.ui.components

import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.CircularWavyProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.foundation.layout.height
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

val LocalWavyProgress = compositionLocalOf { true }

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun SonaCircularProgressIndicator(
    modifier: Modifier = Modifier,
    strokeWidth: Dp = 4.dp,
    progress: (() -> Float)? = null,
) {
    if (LocalWavyProgress.current) {
        if (progress != null) {
            CircularWavyProgressIndicator(
                progress = progress,
                modifier = modifier,
                trackColor = Color.Transparent,
            )
        } else {
            CircularWavyProgressIndicator(modifier = modifier)
        }
    } else {
        if (progress != null) {
            CircularProgressIndicator(
                progress = progress,
                modifier = modifier,
                strokeWidth = strokeWidth,
                trackColor = Color.Transparent,
            )
        } else {
            CircularProgressIndicator(modifier = modifier, strokeWidth = strokeWidth)
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun SonaLinearProgressIndicator(
    progress: () -> Float,
    modifier: Modifier = Modifier,
    wavy: Boolean = LocalWavyProgress.current,
    thickness: Dp = 5.dp,
    gapSize: Dp = 4.dp,
    color: Color = MaterialTheme.colorScheme.primary,
    trackColor: Color = MaterialTheme.colorScheme.secondaryContainer,
) {
    val lineModifier = modifier.height(if (wavy) thickness + 10.dp else thickness)
    if (wavy) {
        val strokeWidth = with(LocalDensity.current) { thickness.toPx() }
        LinearWavyProgressIndicator(
            progress = progress,
            modifier = lineModifier,
            color = color,
            trackColor = trackColor,
            stroke = Stroke(width = strokeWidth, cap = StrokeCap.Round),
            trackStroke = Stroke(width = strokeWidth, cap = StrokeCap.Round),
            gapSize = gapSize,
            stopSize = 0.dp,
        )
    } else {
        LinearProgressIndicator(
            progress = progress,
            modifier = lineModifier,
            color = color,
            trackColor = trackColor,
            strokeCap = StrokeCap.Round,
            gapSize = gapSize,
            drawStopIndicator = {},
        )
    }
}
