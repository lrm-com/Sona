// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 lrm-com

package com.sona.music.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.withInfiniteAnimationFrameNanos
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.progressSemantics
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.isActive
import kotlin.math.PI
import kotlin.math.sin
import com.sona.music.ui.theme.SonaUi
import com.sona.music.ui.theme.SonaMotion

/** Stroke weight is independent of amplitude and touch/layout height. */
internal object PlaybackWaveMetrics {
    val fullStroke = 4.dp
    val miniStroke = 3.dp
    val miniAmplitude = 1.25.dp
    val miniHeight = 8.dp
}

internal data class PlaybackTrackGeometry(
    val start: Float,
    val end: Float,
    val thumbCenter: Float,
    val activeEnd: Float,
    val inactiveStart: Float,
)

/** Width is the *measured track slot*, not Slider width. M3 already excludes its thumb width. */
internal fun playbackTrackGeometry(width: Float, fraction: Float, gap: Float, stroke: Float): PlaybackTrackGeometry {
    val safeWidth = width.coerceAtLeast(0f)
    val halfStroke = (stroke / 2f).coerceIn(0f, safeWidth / 2f)
    val center = safeWidth * fraction.coerceIn(0f, 1f)
    return PlaybackTrackGeometry(
        start = halfStroke,
        end = safeWidth - halfStroke,
        thumbCenter = center,
        activeEnd = (center - gap - halfStroke).coerceIn(0f, safeWidth - halfStroke),
        inactiveStart = (center + gap + halfStroke).coerceIn(halfStroke, safeWidth),
    )
}

/** Original sine geometry with a smooth endpoint envelope; no Auxio/GPL implementation. */
internal fun playbackWaveY(x: Float, start: Float, end: Float, wavelength: Float, amplitude: Float, phase: Float): Float {
    if (end <= start || wavelength <= 0f) return 0f
    val ramp = minOf((x - start) / (wavelength * 0.35f), (end - x) / (wavelength * 0.35f)).coerceIn(0f, 1f)
    val envelope = ramp * ramp * (3f - 2f * ramp)
    return sin((2.0 * PI * ((x - start) / wavelength - phase))).toFloat() * amplitude * envelope
}

/**
 * The native Slider still owns input, thumb placement, focus and accessibility. This draws
 * just its measured track, or the mini-player's small progress slot. Pause only animates
 * amplitude, never the measured height. Full size: 40dp wavelength / 3dp amplitude / 20dp/s.
 */
@Composable
internal fun PlaybackWaveTrack(
    fraction: Float,
    playing: Boolean,
    wavy: Boolean,
    modifier: Modifier = Modifier,
    mini: Boolean = false,
    thumbGapDp: Float = 0f,
    color: Color = MaterialTheme.colorScheme.primary,
    trackColor: Color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.22f),
) {
    val amplitudeFraction by animateFloatAsState(
        targetValue = if (playing && wavy) 1f else 0f,
        animationSpec = tween(SonaUi.motionSettleMillis, easing = SonaMotion.standard),
        label = "playbackWaveAmplitude",
    )
    var phase by remember { mutableFloatStateOf(0f) }
    val wavelengthDp = if (mini) 24f else 40f
    val speedDp = if (mini) 12f else 20f
    LaunchedEffect(playing, wavy) {
        if (!playing || !wavy) return@LaunchedEffect
        var previous = withInfiniteAnimationFrameNanos { it }
        while (isActive) {
            withInfiniteAnimationFrameNanos { now ->
                val seconds = ((now - previous) / 1_000_000_000f).coerceAtMost(0.05f)
                phase = (phase + seconds * speedDp / wavelengthDp) % 1f
                previous = now
            }
        }
    }
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    Canvas(modifier) {
        val stroke = (if (mini) PlaybackWaveMetrics.miniStroke else PlaybackWaveMetrics.fullStroke).toPx()
        val geometry = playbackTrackGeometry(size.width, fraction, thumbGapDp.dp.toPx(), stroke)
        val centerY = size.height / 2f
        scale(scaleX = if (rtl) -1f else 1f, scaleY = 1f) {
            if (geometry.inactiveStart < geometry.end) {
                drawLine(trackColor, Offset(geometry.inactiveStart, centerY), Offset(geometry.end, centerY), stroke, StrokeCap.Round)
            }
            if (geometry.activeEnd > geometry.start) {
                val path = Path()
                val amplitude = (if (mini) PlaybackWaveMetrics.miniAmplitude else 3.dp).toPx() * amplitudeFraction * (fraction / 0.03f).coerceIn(0f, 1f)
                val wavelength = wavelengthDp.dp.toPx()
                path.moveTo(geometry.start, centerY)
                var x = geometry.start
                val step = 1.dp.toPx().coerceAtLeast(1f)
                while (x < geometry.activeEnd) {
                    path.lineTo(x, centerY + playbackWaveY(x, geometry.start, geometry.activeEnd, wavelength, amplitude, phase))
                    x += step
                }
                path.lineTo(geometry.activeEnd, centerY)
                drawPath(path, color, style = Stroke(width = stroke, cap = StrokeCap.Round))
            }
        }
    }
}

@Composable
internal fun MiniPlaybackProgress(progress: Float, playing: Boolean, wavy: Boolean) {
    PlaybackWaveTrack(
        fraction = progress,
        playing = playing,
        wavy = wavy,
        mini = true,
        modifier = Modifier.fillMaxWidth().height(PlaybackWaveMetrics.miniHeight).testTag("mini-progress").progressSemantics(progress.coerceIn(0f, 1f)),
    )
}
