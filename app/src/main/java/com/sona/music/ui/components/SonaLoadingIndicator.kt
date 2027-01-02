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
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * M3E 的 loading indicator（**会变形的块**，不是圆环）。
 *
 * 参考 m3e-canvas：`lib/shapes.ts` 定义了 7 个形状按序 morph
 * （`SOFT_BURST → COOKIE_9 → PENTAGON → PILL → SUNNY → COOKIE_4 → OVAL`），
 * `components/Loading.tsx:210-217` 的节奏是**旋转 1332ms/圈、5 圈一个循环**，
 * 基准角 286°、每次跳变 290°。
 *
 * 我们的实现是它的**简化版**（一次只演一个形状族）：
 *  - 轮廓复用项目里唯一那份 blob 几何 [blobPath]（[BlobVariant.ANGULAR]，角感更明显，
 *    小尺寸下也看得出在动）；
 *  - [morph] 在 0.08 ↔ 1 之间往返（约 4.2s 一个来回），轮廓像呼吸一样起伏；
 *  - 整体按 1332ms 匀速自转，与 canvas 的转速一致。
 *
 * 为什么不用 `CircularProgressIndicator`：M3 古典圆环是"转一根弧线"，
 * 而 M3E 的表达是"一个有机形状自己在变形" —— 这正是用户说的「blob 的动画」。
 * 完整 7 形状 morph 需要 7 条 path 的顶点对齐，等有真机之后再上；
 * 现在的版本已经能给出正确的**运动语义**（变形 + 自转），而不是进度弧。
 *
 * ★ 无障碍：仍然声明 `progressBarRangeInfo`，读屏会念"进行中"；
 *   系统开启"移除动画"时由 `rememberInfiniteTransition` 之外的静态分支兜底（见 [enabled]）。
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
    val morph by transition.animateFloat(
        initialValue = 0.08f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2100, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "loadingMorph",
    )
    val spin by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            // canvas `ROTATION_MS = 1332`：一秒多一点一圈，比 M3 默认 1332ms 的弧线扫描更慢更稳。
            animation = tween(durationMillis = 1332, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "loadingSpin",
    )
    Canvas(
        modifier = modifier
            .size(size)
            .semantics {
                progressBarRangeInfo = ProgressBarRangeInfo.Indeterminate
            },
    ) {
        val amount = if (running) morph else 0.55f
        rotate(degrees = if (running) spin else 0f) {
            drawPath(
                path = blobPath(this.size, BlobVariant.ANGULAR, amount),
                color = color,
            )
        }
    }
}

/**
 * M3E 的 loading 也有"尺寸档"：S 32 / M 48 / L 64 / XL 96（`tokens.ts:LOADING_SIZES`）。
 * 这里给出最常用的三档，避免各处再写字面量。
 */
internal object SonaLoadingSizes {
    val small: Dp = 32.dp
    val medium: Dp = 48.dp
    val large: Dp = 64.dp
}
