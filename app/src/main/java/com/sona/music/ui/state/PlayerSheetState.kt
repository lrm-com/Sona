// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 lrm-com

package com.sona.music.ui.state

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.spring
import androidx.compose.runtime.*
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/** Distances are pixels; velocity is normalized to dp/s so density does not change intent. */
internal fun shouldDismissPlayer(offset: Float, height: Float, velocityDp: Float, density: Float): Boolean {
    if (height <= 0f || offset <= 0f) return false
    if (velocityDp < -900f) return false
    return offset >= height * 0.23f || (offset >= 16f * density && velocityDp >= 1_100f)
}

internal fun shouldFinishOpening(offset: Float, height: Float, velocityDp: Float): Boolean {
    if (velocityDp > 900f) return false
    return velocityDp < -900f || offset < height * 0.72f
}

@Stable
internal class PlayerSheetState(private val scope: CoroutineScope, height: Float, density: Float) {
    var visible by mutableStateOf(false)
        private set
    var closing by mutableStateOf(false)
        private set
    var offsetPx by mutableFloatStateOf(height)
        private set
    private var heightPx = height
    private var densityScale = density
    private var animation: Job? = null
    private var dragging = false
    // Keep the foreground mini player mounted for the entire interrupted open gesture.
    var openingDrag by mutableStateOf(false)
        private set

    fun updateBounds(height: Float, density: Float) {
        if (heightPx != height) {
            val fraction = if (heightPx > 0f) offsetPx / heightPx else 0f
            heightPx = height
            offsetPx = fraction * height
        }
        densityScale = density
    }

    fun prepareOpen() {
        openingDrag = false
        dragging = false
        animation?.cancel()
        if (!visible) offsetPx = heightPx
        closing = false
        visible = true
    }

    fun animateOpen() {
        if (visible && !closing) settle(dismiss = false)
    }

    fun open() {
        prepareOpen()
        animateOpen()
    }

    fun beginOpenDrag() {
        openingDrag = closing || openingDrag
        dragging = true
        animation?.cancel()
        if (!visible) offsetPx = heightPx
        visible = true
        closing = false
    }

    /** Synchronous drag updates: no launch-per-pixel race and no animation lag under the finger. */
    fun dragBy(deltaY: Float): Float {
        if (!visible) return 0f
        animation?.cancel()
        dragging = true
        closing = false
        val previous = offsetPx
        offsetPx = (previous + deltaY).coerceIn(0f, heightPx)
        return offsetPx - previous
    }

    fun finishOpening(velocityPx: Float) {
        if (!dragging) return
        openingDrag = false
        dragging = false
        settle(!shouldFinishOpening(offsetPx, heightPx, velocityPx / densityScale))
    }
    fun finishDismissDrag(velocityPx: Float) {
        if (!dragging) return
        dragging = false
        settle(shouldDismissPlayer(offsetPx, heightPx, velocityPx / densityScale, densityScale), velocityPx)
    }
    fun cancelDrag() {
        if (!dragging) return
        openingDrag = false
        dragging = false
        settle(dismiss = false)
    }
    fun close() {
        openingDrag = false
        dragging = false
        settle(dismiss = true)
    }

    fun hideImmediately() {
        openingDrag = false
        dragging = false
        animation?.cancel()
        visible = false
        closing = false
        offsetPx = heightPx
    }

    private fun settle(dismiss: Boolean, velocity: Float = 0f) {
        animation?.cancel()
        closing = dismiss
        animation = scope.launch {
            animate(
                initialValue = offsetPx,
                targetValue = if (dismiss) heightPx else 0f,
                initialVelocity = velocity,
                animationSpec = spring(stiffness = Spring.StiffnessMediumLow, dampingRatio = Spring.DampingRatioNoBouncy),
            ) { value, _ -> offsetPx = value.coerceIn(0f, heightPx) }
            // Completion, not a fixed delay: interrupted animations cannot hide a reopened sheet.
            if (dismiss) visible = false
            closing = false
        }
    }
}

@Composable
internal fun rememberPlayerSheetState(height: Float, density: Float): PlayerSheetState {
    val scope = rememberCoroutineScope()
    val state = remember(scope) { PlayerSheetState(scope, height, density) }
    SideEffect { state.updateBounds(height, density) }
    return state
}
