// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 lrm-com

package com.sona.music.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * 开屏 / 欢迎页共用的动效曲线。全部按 M3 Expressive 的语义取值：
 * - 大位移/入场用 emphasized decelerate，退场用 emphasized accelerate；
 * - 元素按 [staggerMillis] 交错入场，而不是一起弹；
 * - 循环呼吸/进度环用线性节奏，避免每次重启的顿挫。
 */
internal object LaunchMotion {
    /** m3 emphasized decelerate：入场 cubic-bezier(0.05, 0.7, 0.1, 1)。 */
    val emphasizedDecelerate = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1f)

    /** m3 emphasized accelerate：退场 cubic-bezier(0.3, 0, 0.8, 0.15)。 */
    val emphasizedAccelerate = CubicBezierEasing(0.3f, 0f, 0.8f, 0.15f)

    const val introMillis = 520
    const val staggerMillis = 70L

}

/** 交错入场：第 [index] 个元素延迟 `index * staggerMillis`，返回 0..1 的进度。 */
@Composable
internal fun rememberStaggeredEntry(
    index: Int,
    enabled: Boolean = true,
    durationMillis: Int = 420,
    staggerMillis: Long = LaunchMotion.staggerMillis,
): Float {
    val progress = remember { Animatable(if (enabled) 0f else 1f) }
    LaunchedEffect(enabled) {
        if (enabled) {
            if (index > 0) delay(index * staggerMillis)
            progress.animateTo(1f, tween(durationMillis, easing = LaunchMotion.emphasizedDecelerate))
        } else {
            progress.snapTo(1f)
        }
    }
    return progress.value
}
/**
 * Sona 标志：圆角底板 + 三根圆头声波竖条（中间一根用主色强调）。
 * 纯画布绘制，不依赖位图，任何尺寸/密度下都清晰，并且跟随主题 accent。
 */
@Composable
internal fun SonaMark(size: Dp, modifier: Modifier = Modifier, active: Boolean = false) {
    val accent = MaterialTheme.colorScheme.primary
    val container = MaterialTheme.colorScheme.primaryContainer
    val onContainer = MaterialTheme.colorScheme.onPrimaryContainer
    androidx.compose.foundation.layout.Box(modifier.size(size)) {
        OrganicBlob(active = active, color = container, modifier = Modifier.fillMaxSize())
        Canvas(Modifier.fillMaxSize()) {
        val w = this.size.width
        val h = this.size.height
        val barWidth = w * 0.13f
        val gap = w * 0.1f
        val centerX = w / 2f
        val heights = listOf(0.34f, 0.62f, 0.44f)
        heights.forEachIndexed { index, ratio ->
            val barHeight = h * ratio
            val left = centerX + (index - 1) * (barWidth + gap) - barWidth / 2f
            drawRoundRect(
                color = if (index == 1) accent else onContainer,
                topLeft = Offset(left, h / 2f - barHeight / 2f),
                size = Size(barWidth, barHeight),
                cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f),
            )
        }
    }
}
}
