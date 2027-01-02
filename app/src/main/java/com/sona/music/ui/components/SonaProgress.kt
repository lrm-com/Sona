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
    if (progress == null) {
        // 不确定态 = M3E 的**会变形的块**（见 SonaLoadingIndicator）：
        // 无论"波浪"开关如何，缩略加载位都不该是 M3 古典圆环 —— 那是这套 UI 里最不 M3E 的细节。
        SonaLoadingIndicator(modifier = modifier)
    } else if (LocalWavyProgress.current) {
        CircularWavyProgressIndicator(
            progress = progress,
            modifier = modifier,
            trackColor = Color.Transparent,
        )
    } else {
        CircularProgressIndicator(
            progress = progress,
            modifier = modifier,
            strokeWidth = strokeWidth,
            trackColor = Color.Transparent,
        )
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
