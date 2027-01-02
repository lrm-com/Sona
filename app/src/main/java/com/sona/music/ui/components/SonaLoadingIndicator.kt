// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 lrm-com

package com.sona.music.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.pow
import kotlin.math.sign
import kotlin.math.sin

/**
 * M3E 的 loading indicator：**会变成七种形状的块**，不是圆环。
 *
 * 规范来源：m3e-canvas `lib/shapes.ts` —— 按序 morph
 * `SOFT_BURST → COOKIE_9 → PENTAGON → PILL → SUNNY → COOKIE_4 → OVAL`，
 * `components/Loading.tsx` 的节奏是 **旋转 1332ms/圈、5 圈一个完整周期**（6660ms），
 * 基准角 286°。
 *
 * 实现取舍（重要）：
 *  - 官方那 7 段 SVG path 各有 ~180 个采样点，直接搬过来要带 2500 多个浮点数；
 *    这里改为**参数化生成**：每个形状都能用「极坐标半径随角度变化」表达
 *    （星形/多边形/超椭圆都是星状域，胶囊用横向拉伸的椭圆近似），
 *    于是 7 个形状共享同一套 [SAMPLES] 个角度采样点，morph 就是**逐点线性插值**，
 *    天然不会出现扭转或自交；
 *  - 想还原官方逐点 path 时，只要替换 [shapePointAt] 即可，绘制与节拍不用动。
 *
 * ★ 无障碍：声明 `progressBarRangeInfo`，读屏念"进行中"；
 *   系统关闭动画（`rememberPlayerMotionEnabled()` 为 false）时停在固定形状、不旋转。
 */
@Composable
fun SonaLoadingIndicator(
    modifier: Modifier = Modifier,
    size: Dp = 32.dp,
    color: Color = LocalContentColor.current,
    enabled: Boolean = true,
) {
    val motion = rememberPlayerMotionEnabled()
    val running = enabled && motion
    val transition = rememberInfiniteTransition(label = "sonaLoading")

    // 6660ms = 1332ms × 5：一个周期内把 7 个形状走完，同时自转 5 圈。
    val cycle by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = ROTATION_MS * ROTATIONS_PER_CYCLE, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "loadingCycle",
    )
    val spin by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = ROTATION_MS, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "loadingSpin",
    )

    Canvas(
        modifier = modifier
            .size(size)
            .semantics { progressBarRangeInfo = ProgressBarRangeInfo.Indeterminate },
    ) {
        val position = if (running) cycle * SHAPE_COUNT else 1.6f
        val degrees = if (running) spin + BASE_ROTATION else BASE_ROTATION
        val index = floor(position).toInt() % SHAPE_COUNT
        val next = (index + 1) % SHAPE_COUNT
        val fraction = position - floor(position)
        rotate(degrees = degrees) {
            // 注意：这里必须写 this.size —— 外层有个同名的 `size: Dp` 参数会把它遮蔽掉。
            drawPath(morphPath(this.size, index, next, fraction), color)
        }
    }
}

/** M3E 的 loading 尺寸档：S 32 / M 48 / L 64（`tokens.ts:LOADING_SIZES`）。 */
internal object SonaLoadingSizes {
    val small: Dp = 32.dp
    val medium: Dp = 48.dp
    val large: Dp = 64.dp
}

private const val SHAPE_COUNT = 7
private const val SAMPLES = 120
private const val ROTATION_MS = 1332
private const val ROTATIONS_PER_CYCLE = 5
private const val BASE_ROTATION = 286f

/** 单位圆内的第 [index] 个形状、第 [i] 个采样点（[-1,1] 坐标系）。 */
private fun shapePointAt(index: Int, angle: Float): Pair<Float, Float> {
    val c = cos(angle)
    val s = sin(angle)
    return when (index) {
        // 0 SOFT_BURST：12 齿的柔和爆发形
        0 -> radial(angle, 0.90f + 0.10f * cos(12f * angle))
        // 1 COOKIE_9：9 瓣饼干
        1 -> radial(angle, 0.93f + 0.07f * cos(9f * angle + 0.35f))
        // 2 PENTAGON：正五边形，带一点圆角
        2 -> {
            val sector = (2.0 * PI / 5.0).toFloat()
            val phi = ((angle + PI.toFloat() / 2f) % sector + sector) % sector - sector / 2f
            radial(angle, (cos(sector / 2f) / cos(phi)).coerceIn(0.72f, 1f) * 0.98f)
        }
        // 3 PILL：横向拉伸的胶囊
        3 -> {
            val n = 2f
            superEllipse(c, s, exponent = n, ax = 1f, ay = 0.62f)
        }
        // 4 SUNNY：8 道圆头光芒
        4 -> radial(angle, 0.84f + 0.16f * cos(8f * angle))
        // 5 COOKIE_4：四方圆润的饼干（超椭圆）
        5 -> superEllipse(c, s, exponent = 3.2f, ax = 0.96f, ay = 0.96f)
        // 6 OVAL：正椭圆
        else -> superEllipse(c, s, exponent = 2f, ax = 1f, ay = 0.86f)
    }
}

private fun radial(angle: Float, r: Float): Pair<Float, Float> =
    (cos(angle) * r).toFloat() to (sin(angle) * r).toFloat()

/** 超椭圆 |x/a|^n + |y/b|^n = 1 的参数化形式。 */
private fun superEllipse(c: Float, s: Float, exponent: Float, ax: Float, ay: Float): Pair<Float, Float> {
    val e = 2f / exponent
    val x = sign(c) * abs(c).pow(e) * ax
    val y = sign(s) * abs(s).pow(e) * ay
    return x.toFloat() to y.toFloat()
}

/**
 * 把第 [index] → [next] 个形状按 [fraction] 插值成一条可绘制的闭合路径。
 *
 * 逐点插值成立的前提是**所有形状共享同一组角度采样**（[SAMPLES]），
 * 这也是不使用官方逐点 path 反序列化的原因：那 7 条 path 的点序并不一一对应。
 */
private fun morphPath(size: androidx.compose.ui.geometry.Size, index: Int, next: Int, fraction: Float): Path {
    val cx = size.width / 2f
    val cy = size.height / 2f
    val r = minOf(cx, cy)
    val path = Path()
    for (i in 0..SAMPLES) {
        val angle = i * (TWO_PI / SAMPLES)
        val (x0, y0) = shapePointAt(index, angle)
        val (x1, y1) = shapePointAt(next, angle)
        val x = cx + (x0 + (x1 - x0) * fraction) * r
        val y = cy + (y0 + (y1 - y0) * fraction) * r
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    return path
}

private const val TWO_PI = (2.0 * PI).toFloat()
