package com.sona.music.ui.components

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.ui.unit.IntOffset

/** Enter immediately; retain the outgoing page until the incoming page is already visible. */
internal object PageMotion {
    const val enterMillis = 220
    const val exitDelayMillis = 80
    const val exitMillis = 140
    val easing = CubicBezierEasing(0.2f, 0f, 0f, 1f)

    fun coverageAt(millis: Int): Float {
        val incoming = easing.transform((millis.toFloat() / enterMillis).coerceIn(0f, 1f))
        val outgoing = 1f - easing.transform(((millis - exitDelayMillis).toFloat() / exitMillis).coerceIn(0f, 1f))
        return 1f - (1f - incoming) * (1f - outgoing)
    }
}

internal fun <T> AnimatedContentTransitionScope<T>.pageMotion(
    forwards: Boolean,
    topLevel: Boolean,
    distancePx: Int,
): ContentTransform {
    val enter = fadeIn(tween(PageMotion.enterMillis, easing = PageMotion.easing))
    val exit = fadeOut(tween(PageMotion.exitMillis, delayMillis = PageMotion.exitDelayMillis, easing = PageMotion.easing))
    if (topLevel) return enter togetherWith exit
    val direction = if (forwards) 1 else -1
    return (enter + slideInHorizontally(tween<IntOffset>(PageMotion.enterMillis, easing = PageMotion.easing)) {
        direction * distancePx
    }) togetherWith (exit + slideOutHorizontally(tween<IntOffset>(PageMotion.enterMillis, easing = PageMotion.easing)) {
        -direction * distancePx / 2
    })
}
