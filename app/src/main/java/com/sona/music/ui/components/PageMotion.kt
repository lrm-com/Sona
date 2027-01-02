// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 lrm-com

package com.sona.music.ui.components

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import com.sona.music.ui.theme.SonaMotion
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.ui.graphics.TransformOrigin

/**
 * Material 3 page motion (m3.material.io/motion/patterns):
 *  - **Fade-through** for peer/top-level destinations (首页 ↔ 我的): the outgoing page
 *    fades out first (90ms, emphasized accelerate), then the incoming page fades in
 *    (210ms, emphasized decelerate, scale 0.92 → 1). Sequential — never a muddy
 *    double-exposure crossfade. The handoff instant briefly shows the window behind,
 *    which for these two pages is the same base background they both draw.
 *  - **Shared axis X** for hierarchical drill-in/out: both pages travel the same
 *    direction over the same distance — enter 300ms emphasized decelerate,
 *    exit 200ms emphasized accelerate.
 *
 * Durations and curves are the M3 motion tokens (short/medium durations with the
 * emphasized easing family); see also SonaUi motion springs for component motion.
 */
internal object PageMotion {
    /** cubic-bezier(0.05, 0.7, 0.1, 1) — M3 emphasized decelerate (incoming). */
    val emphasizedDecelerate = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1f)
    /** cubic-bezier(0.3, 0, 0.8, 0.15) — M3 emphasized accelerate (outgoing). */
    val emphasizedAccelerate = CubicBezierEasing(0.3f, 0f, 0.8f, 0.15f)

    const val fadeThroughExitMillis = 90
    const val fadeThroughEnterDelayMillis = 90
    const val fadeThroughEnterMillis = 210
    // shared axis 的距离/时长不再写成固定毫秒：位移与透明度分别由 spatial/effects 弹簧
    // 决定（见 theme/Motion.kt）。这两个常量保留给单元测试的"转场总时长"断言。
    const val sharedAxisEnterMillis = 300
    const val sharedAxisExitMillis = 200
    const val totalMillis = 300

    /** Opacity union of the fade-through timeline (0..1); used by tests to pin the phases. */
    fun coverageAt(millis: Int): Float {
        val outgoing = 1f - emphasizedAccelerate.transform(
            (millis.toFloat() / fadeThroughExitMillis).coerceIn(0f, 1f),
        )
        val incoming = if (millis <= fadeThroughEnterDelayMillis) 0f else emphasizedDecelerate.transform(
            ((millis - fadeThroughEnterDelayMillis).toFloat() / fadeThroughEnterMillis).coerceIn(0f, 1f),
        )
        return 1f - (1f - incoming) * (1f - outgoing)
    }
}

internal fun <T> AnimatedContentTransitionScope<T>.pageMotion(
    forwards: Boolean,
    topLevel: Boolean,
    distancePx: Int,
): ContentTransform {
    val direction = if (forwards) 1 else -1
    if (topLevel) {
        // Fade-through: the old page leaves first, the new one arrives after the handoff.
        val exit = fadeOut(
            tween(PageMotion.fadeThroughExitMillis, easing = PageMotion.emphasizedAccelerate),
        )
        val enter = fadeIn(
            tween(
                PageMotion.fadeThroughEnterMillis,
                delayMillis = PageMotion.fadeThroughEnterDelayMillis,
                easing = PageMotion.emphasizedDecelerate,
            ),
        ) + scaleIn(
            animationSpec = tween(
                PageMotion.fadeThroughEnterMillis,
                delayMillis = PageMotion.fadeThroughEnterDelayMillis,
                easing = PageMotion.emphasizedDecelerate,
            ),
            initialScale = 0.92f,
            transformOrigin = TransformOrigin.Center,
        )
        return enter togetherWith exit
    }
    // Shared axis X: both pages slide the same way by the same distance.
    //
    // ★ 第五轮改为 M3E 弹簧：位移用 spatial（收尾带一点惯性），透明度用 effects。
    //   之前是 tween + cubic-bezier，线性收尾读起来"顿"，加上位移只有 24dp，
    //   整段转场像"抖一下"而不是"翻一页"。位移距离现在由调用方给屏宽的 30%。
    // 位移与淡入淡出都回到 canvas 的曲线族（第六轮）：
    // 几何 240ms + cubic-bezier(0.32, 0.72, 0, 1)，透明度 160ms + cubic-bezier(0.2, 0, 0, 1)。
    // 弹簧留给手势驱动的位移（拖拽/下滑关闭），否则同一屏会出现两种收尾手感。
    val enter = fadeIn(SonaMotion.standardSpec(SonaMotion.stateMillis)) +
        slideInHorizontally(SonaMotion.spatialSpec(SonaMotion.geometryMillis)) { direction * distancePx }
    val exit = fadeOut(SonaMotion.standardSpec(SonaMotion.feedbackMillis)) +
        slideOutHorizontally(SonaMotion.spatialSpec(SonaMotion.stateMillis)) { -direction * distancePx }
    return enter togetherWith exit
}
