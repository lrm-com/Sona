// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 lrm-com

package com.sona.music.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import kotlinx.coroutines.delay

/**
 * M3 Expressive 的有机形状（blob）与其配套的 Morphing。
 *
 * 四条对称的三次贝塞尔在圆与柔和的有机形之间插值：[morph] = 0 是正圆，
 * 1 是完全展开的团块。所有用到 blob 的地方共用 [organicBlobPath] 这一份几何，
 * 避免"启动页一个形状、播放按钮另一个形状"。
 */
internal fun organicBlobPath(size: Size, morph: Float): Path {
    val w = size.width
    val h = size.height
    val t = morph.coerceIn(0f, 1f)
    return Path().apply {
        moveTo(w * .5f, h * (.04f + .03f * t))
        cubicTo(w * (.75f + .06f * t), h * (.04f - .02f * t), w * (.96f + .02f * t), h * (.25f + .05f * t), w * .96f, h * .5f)
        cubicTo(w * (.96f - .04f * t), h * (.75f + .05f * t), w * (.75f + .02f * t), h * (.96f - .04f * t), w * .5f, h * .96f)
        cubicTo(w * (.25f - .05f * t), h * (.96f + .01f * t), w * (.04f + .03f * t), h * (.75f - .04f * t), w * .04f, h * .5f)
        cubicTo(w * (.04f + .05f * t), h * (.25f - .04f * t), w * (.25f - .02f * t), h * (.04f + .04f * t), w * .5f, h * (.04f + .03f * t))
        close()
    }
}

/** 把 blob 几何包装成 [Shape]，这样 clip / Surface / Card 都能吃到形变。 */
internal class OrganicBlobShape(private val morph: Float) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline =
        Outline.Generic(organicBlobPath(size, morph))
}

/** 四条贝塞尔描边版 blob（不填充），用于骨架与空态的"呼吸"轮廓。 */
@Composable
internal fun OrganicBlob(active: Boolean, color: Color, modifier: Modifier = Modifier) {
    val motion = rememberPlayerMotionEnabled()
    val amount by animateFloatAsState(
        targetValue = if (active) 1f else 0f,
        animationSpec = if (motion) spring(dampingRatio = 0.85f, stiffness = 300f) else snap(),
        label = "organicShapeMorph",
    )
    Canvas(modifier) { drawPath(organicBlobPath(size, amount), color) }
}

/**
 * 按压时的形状响应：按下圆 → 有机形，松手弹回。
 *
 * 必须传入控件自己正在用的 [interaction]（通常由 Button/FAB 的 `interactionSource`
 * 参数提供），否则拿不到按压状态。系统关闭动画或省电模式下直接返回原 Modifier，
 * 不做任何形变。
 */
@Composable
internal fun Modifier.pressMorph(
    interaction: MutableInteractionSource,
    strength: Float = 0.34f,
): Modifier {
    val motion = rememberPlayerMotionEnabled()
    if (!motion) return this
    val pressed by interaction.collectIsPressedAsState()
    val amount by animateFloatAsState(
        targetValue = if (pressed) strength else 0f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 620f),
        label = "pressMorph",
    )
    if (amount <= 0.01f) return this
    return clip(OrganicBlobShape(amount))
}

/**
 * 缓慢的 0→1→0 呼吸量，用于空态插图。
 *
 * 不用 `rememberInfiniteTransition`：那个在省电模式与"移除动画"下仍会逐帧推进。
 * 这里由协程按周期翻转目标值，[enabled] 为 false 时停在中点不动。
 */
@Composable
internal fun rememberBreatheAmount(periodMillis: Int = 4200, enabled: Boolean = true): Float {
    val motion = rememberPlayerMotionEnabled()
    var target by remember { mutableStateOf(false) }
    LaunchedEffect(motion, enabled, periodMillis) {
        if (!motion || !enabled) return@LaunchedEffect
        while (true) {
            delay((periodMillis / 2).toLong())
            target = !target
        }
    }
    val value by animateFloatAsState(
        targetValue = if (motion && enabled && target) 1f else 0f,
        animationSpec = tween(durationMillis = if (motion && enabled) periodMillis / 2 else 0),
        label = "breathe",
    )
    return value
}

/** 静态有机圆角：给骨架这类"数量多、不能逐帧动"的占位块用，零动画开销。 */
internal fun organicSkeletonShape(morph: Float = 0.28f): Shape = OrganicBlobShape(morph)
