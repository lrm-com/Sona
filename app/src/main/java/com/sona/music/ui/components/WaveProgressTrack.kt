package com.sona.music.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * 波浪进度轨道。
 *
 * 一条连续波形按 [splitBoundaryPx]（默认按 [playedFraction]）裁成已播/未播两段，
 * 相位处处一致，叠加在滑块真实轨道上不会错位。暂停时振幅渐收为 0（直线），
 * 相位保持，占位高度不变。
 */
@Composable
fun WaveProgressTrack(
    playedFraction: Float,
    isPlaying: Boolean,
    modifier: Modifier = Modifier,
    wavy: Boolean = LocalWavyProgress.current,
    thickness: Dp = WaveGeometry.FULL_STROKE_DP.dp,
    amplitude: Dp = WaveGeometry.FULL_AMPLITUDE_DP.dp,
    wavelength: Dp = WaveGeometry.FULL_WAVELENGTH_DP.dp,
    speedDpPerSecond: Float = WaveGeometry.FULL_SPEED_DP_PER_SECOND,
    activeColor: Color = MaterialTheme.colorScheme.primary,
    trackColor: Color = MaterialTheme.colorScheme.secondaryContainer,
    gapSize: Dp = 0.dp,
    splitBoundaryPx: Float? = null,
) {
    val currentIsPlaying by rememberUpdatedState(isPlaying)
    val density = LocalDensity.current
    val wavelengthPx = with(density) { wavelength.toPx() }
    val speedPxPerSecond = with(density) { speedDpPerSecond.dp.toPx() }
    var phasePx by remember { mutableFloatStateOf(0f) }
    // 播放↔暂停：振幅过渡（Auxio 风格），相位冻结，布局不跳。
    val amplitudeScale by animateFloatAsState(
        targetValue = WaveGeometry.targetAmplitudeScale(isPlaying),
        animationSpec = tween(durationMillis = WaveGeometry.AMPLITUDE_ANIM_MS),
        label = "waveAmplitude",
    )
    LaunchedEffect(Unit) {
        var lastNanos = 0L
        while (true) {
            androidx.compose.runtime.withFrameNanos { now ->
                if (lastNanos != 0L && currentIsPlaying) {
                    val deltaMs = (now - lastNanos) / 1_000_000L
                    phasePx = WaveGeometry.advancePhase(phasePx, deltaMs, speedPxPerSecond, wavelengthPx)
                }
                lastNanos = now
            }
        }
    }
    Canvas(modifier) {
        val thicknessPx = thickness.toPx()
        val amplitudePx = amplitude.toPx() * amplitudeScale
        val gapPx = gapSize.toPx()
        val boundary = splitBoundaryPx ?: (size.width * playedFraction.coerceIn(0f, 1f))
        val (playedEnd, inactiveStart) = WaveGeometry.clipRanges(size.width, boundary, gapPx)
        val centerY = size.height / 2f
        if (!wavy || wavelengthPx <= 0f) {
            drawFlatTrack(playedEnd, inactiveStart, thicknessPx, centerY, activeColor, trackColor)
        } else {
            val path = buildWavePath(size.width, centerY, amplitudePx, wavelengthPx, phasePx)
            if (inactiveStart < size.width) {
                clipRect(left = inactiveStart, right = size.width) {
                    drawPath(path, color = trackColor, style = Stroke(width = thicknessPx, cap = StrokeCap.Round))
                }
            }
            if (playedEnd > 0f) {
                clipRect(left = 0f, right = playedEnd) {
                    drawPath(path, color = activeColor, style = Stroke(width = thicknessPx, cap = StrokeCap.Round))
                }
            }
        }
    }
}

private fun DrawScope.buildWavePath(
    widthPx: Float,
    centerY: Float,
    amplitudePx: Float,
    wavelengthPx: Float,
    phasePx: Float,
): Path {
    val path = Path()
    val stepPx = 2f.coerceAtMost(widthPx / 4f).coerceAtLeast(0.5f)
    var x = 0f
    var first = true
    while (x <= widthPx + stepPx / 2f) {
        val clampedX = x.coerceAtMost(widthPx)
        val y = centerY + WaveGeometry.displacementY(clampedX, widthPx, amplitudePx, wavelengthPx, phasePx)
        if (first) {
            path.moveTo(clampedX, y)
            first = false
        } else {
            path.lineTo(clampedX, y)
        }
        x += stepPx
    }
    return path
}

private fun DrawScope.drawFlatTrack(
    playedEnd: Float,
    inactiveStart: Float,
    thicknessPx: Float,
    centerY: Float,
    activeColor: Color,
    trackColor: Color,
) {
    if (inactiveStart < size.width) {
        drawRoundRect(
            color = trackColor,
            topLeft = Offset(inactiveStart, centerY - thicknessPx / 2f),
            size = androidx.compose.ui.geometry.Size(size.width - inactiveStart, thicknessPx),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(thicknessPx / 2f),
        )
    }
    if (playedEnd > 0f) {
        drawRoundRect(
            color = activeColor,
            topLeft = Offset(0f, centerY - thicknessPx / 2f),
            size = androidx.compose.ui.geometry.Size(playedEnd, thicknessPx),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(thicknessPx / 2f),
        )
    }
}
