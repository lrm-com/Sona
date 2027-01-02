// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 lrm-com

package com.sona.music.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import com.sona.music.ui.theme.SonaMotion

/**
 * M3 Expressive 的有机形状（organic shape / blob）与其 Morphing。
 *
 * 设计约束（这一条比实现重要）：
 * - 有机形状是**插画与装饰**语言，不是可点控件的轮廓。主操作按钮（播放/暂停）、
 *   FAB、列表行、头像都保持规整形状，否则会读成"渲染坏了"。
 * - 一幅插画里各块轮廓必须不同，所以形状由 [BlobVariant] 决定，而不是复用同一条 path。
 * - 所有 blob 共用 [blobPath] 这一份几何，禁止各自手搓贝塞尔。
 */
internal enum class BlobVariant(
    /** 瓣数：越多越"花"。 */
    val lobes: Int,
    /** 起伏幅度：0 是正圆，0.1 已经相当不规则。 */
    val amplitude: Float,
    /** 相位：同瓣数的两块靠相位错开，避免看起来是复制粘贴。 */
    val phase: Float,
) {
    /** 多瓣柔和：空态插画里的主团块。 */
    LOBED(lobes = 7, amplitude = 0.052f, phase = 0f),

    /** 轻起伏，接近圆：次级团块。 */
    SOFT(lobes = 5, amplitude = 0.030f, phase = 0.9f),

    /** 角感更强：小块装饰。 */
    ANGULAR(lobes = 6, amplitude = 0.082f, phase = 2.1f),

    /** 不规则椭圆：最小块的点缀。 */
    PEBBLE(lobes = 3, amplitude = 0.055f, phase = 3.4f),
}

/**
 * 生成一条有机轮廓。[morph] 0 → 正圆，1 → 该变体的完整起伏。
 *
 * 用 72 段折线逼近：在 28–152dp 的尺寸上肉眼看不出折角，
 * 却避免了为每个变体手写四段贝塞尔、且能任意调瓣数。
 */
internal fun blobPath(size: Size, variant: BlobVariant, morph: Float): Path {
    val t = morph.coerceIn(0f, 1f)
    val cx = size.width / 2f
    val cy = size.height / 2f
    val rx = size.width / 2f
    val ry = size.height / 2f
    val steps = 72
    // 全部按 Float 算：kotlin.math 的 sin/cos 有 Float 重载，混进一个 Double 就会让整串
    // 表达式升级成 Double，进而在 sin(Float) 上炸掉（上一版就是这么编不过的）。
    val twoPi = (2.0 * PI).toFloat()
    val path = Path()
    for (i in 0..steps) {
        val angle = i * twoPi / steps
        val wobble = 1f + variant.amplitude * t * sin(variant.lobes * angle + variant.phase)
        val x = cx + cos(angle) * rx * wobble
        val y = cy + sin(angle) * ry * wobble
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    return path
}

/** 把 blob 几何包装成 [Shape]，这样 clip / Surface / Card 都能吃到形变。 */
internal class OrganicBlobShape(
    private val morph: Float,
    private val variant: BlobVariant = BlobVariant.SOFT,
) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline =
        Outline.Generic(blobPath(size, variant, morph))
}

/** 会形变的单块团块：开屏标志、以及需要"呼吸"的装饰。 */
@Composable
internal fun OrganicBlob(
    active: Boolean,
    color: Color,
    modifier: Modifier = Modifier,
    variant: BlobVariant = BlobVariant.LOBED,
    strength: Float = 1f,
) {
    val motion = rememberPlayerMotionEnabled()
    val amount by animateFloatAsState(
        targetValue = if (active) 1f else 0f,
        animationSpec = if (motion) spring(dampingRatio = 0.85f, stiffness = 300f) else snap(),
        label = "organicShapeMorph",
    )
    // 激活后不再"定住"：轮廓以 0.86 ↔ 1 的幅度缓慢呼吸（约 5.2s 一个来回）。
    // 之前 active 只把 morph 从 0 拉到 1 就停住，看上去像一张静态插画。
    val breathe = rememberBreatheAmount(periodMillis = 5200, enabled = active)
    val morph = amount * strength * (0.86f + 0.14f * breathe)
    Canvas(modifier) { drawPath(blobPath(size, variant, morph), color) }
}

/**
 * 缓慢的 0→1→0 呼吸量。
 *
 * 不用 `rememberInfiniteTransition`：那个在省电模式与"移除动画"下仍会逐帧推进。
 * 这里由协程按周期翻转目标值，条件不满足时停住不动。
 */
@Composable
internal fun rememberBreatheAmount(periodMillis: Int = 6400, enabled: Boolean = true): Float {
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
        animationSpec = tween(durationMillis = if (motion && enabled) periodMillis / 2 else 0, easing = SonaMotion.standard),
        label = "breathe",
    )
    return value
}

/**
 * 播放页播放按钮**不再**做形状形变（见文件头的约束）。这里保留一个占位说明，
 * 避免以后有人又把 blob 加回主操作按钮：需要强调时用颜色/尺寸，不要用轮廓。
 */
internal fun organicSkeletonShape(morph: Float = 0.26f): Shape =
    OrganicBlobShape(morph, BlobVariant.SOFT)
