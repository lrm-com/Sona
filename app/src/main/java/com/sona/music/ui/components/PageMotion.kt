// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 lrm-com

package com.sona.music.ui.components

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.unit.IntOffset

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
    val enter = fadeIn(tween(PageMotion.sharedAxisEnterMillis, easing = PageMotion.emphasizedDecelerate)) +
        slideInHorizontally(
            tween<IntOffset>(PageMotion.sharedAxisEnterMillis, easing = PageMotion.emphasizedDecelerate),
        ) { direction * distancePx }
    val exit = fadeOut(tween(PageMotion.sharedAxisExitMillis, easing = PageMotion.emphasizedAccelerate)) +
        slideOutHorizontally(
            tween<IntOffset>(PageMotion.sharedAxisExitMillis, easing = PageMotion.emphasizedAccelerate),
        ) { -direction * distancePx }
    return enter togetherWith exit
}
