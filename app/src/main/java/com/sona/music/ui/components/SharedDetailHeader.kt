// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 lrm-com

package com.sona.music.ui.components

import androidx.compose.animation.core.AnimationState
import androidx.compose.animation.core.animateTo
import com.sona.music.ui.theme.SonaUi
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.rememberScrollableState
import androidx.compose.foundation.gestures.scrollable
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.material3.MaterialTheme
import kotlin.math.abs
import kotlin.math.roundToInt

/** Positive offset = collapsed. There is no tab/list identity in this state. */
internal fun consumeHeaderScroll(offset: Float, deltaY: Float, limit: Float): Pair<Float, Float> {
    val next = (offset - deltaY).coerceIn(0f, limit.coerceAtLeast(0f))
    return next to (offset - next)
}

@Stable
internal class SharedHeaderState(initialFraction: Float = 0f) {
    var fraction by mutableFloatStateOf(initialFraction.coerceIn(0f, 1f))
        private set

    fun scroll(deltaY: Float, limit: Float): Float {
        if (limit <= 0f) return 0f
        val (offset, consumed) = consumeHeaderScroll(fraction * limit, deltaY, limit)
        fraction = offset / limit
        return consumed
    }

    fun expand() { fraction = 0f }

    companion object {
        val Saver = Saver<SharedHeaderState, Float>(save = { it.fraction }, restore = { SharedHeaderState(it) })
    }
}

@Composable
internal fun rememberSharedHeaderState() = rememberSaveable(saver = SharedHeaderState.Saver) { SharedHeaderState() }

/**
 * One physical cover and one offset above three independent lazy lists. Chrome is NOT a
 * series of stickyHeaders: it is a single measured column between cover and list. Thus
 * only the compact category row is pinned. Search lives in the top bar; lists retain
 * independent offsets without pinning extra search/column/tool rows.
 */
@Composable
internal fun SharedDetailHeaderLayout(
    state: SharedHeaderState,
    header: @Composable (height: Dp, progress: Float) -> Unit,
    chrome: @Composable () -> Unit,
    topBar: @Composable (progress: Float) -> Unit,
    aboveChrome: @Composable () -> Unit = {},
    content: @Composable () -> Unit,
) {
    BoxWithConstraints(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).clipToBounds()) {
        val density = LocalDensity.current
        val topBarHeight = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 56.dp
        val headerHeight = minOf(440.dp, maxHeight * 0.58f).coerceAtLeast(topBarHeight + 64.dp)
        var aboveChromeHeight by remember { mutableIntStateOf(0) }
        val limit = (with(density) { (headerHeight - topBarHeight).toPx() } + aboveChromeHeight).coerceAtLeast(0f)
        val connection = remember(state, limit) {
            object : NestedScrollConnection {
                override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset =
                    if (available.y < 0f) Offset(0f, state.scroll(available.y, limit)) else Offset.Zero

                override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset =
                    if (available.y > 0f) Offset(0f, state.scroll(available.y, limit)) else Offset.Zero

                private suspend fun fling(velocity: Float): Float {
                    var last = 0f
                    var remaining = 0f
                    // Spring settle instead of a bare exponential decay: the header eases into
                    // place with an elastic finish (M3 Expressive spatial spring). The target
                    // keeps the decay's energy-proportional travel (friction 1 stops after
                    // ≈ |velocity| px) clamped to the room left, so a gentle flick still only
                    // nudges the header; the bound check below clamps at fully
                    // expanded/collapsed, so overshoot can never leave the header.
                    val capacity = (if (velocity < 0f) limit - state.fraction * limit else state.fraction * limit)
                        .coerceAtLeast(0f)
                    val distance = minOf(capacity, abs(velocity))
                    val target = if (velocity < 0f) -distance else distance
                    AnimationState(initialValue = 0f, initialVelocity = velocity).animateTo(
                        targetValue = target,
                        animationSpec = SonaUi.expressiveSpatialSpring,
                    ) {
                        val delta = value - last
                        last = value
                        if (abs(delta - state.scroll(delta, limit)) > 0.5f) {
                            remaining = this.velocity
                            cancelAnimation()
                        }
                    }
                    return velocity - remaining
                }

                override suspend fun onPreFling(available: Velocity): Velocity =
                    if (available.y < 0f && state.fraction < 1f) Velocity(0f, fling(available.y)) else Velocity.Zero

                override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity =
                    if (available.y > 0f && state.fraction > 0f) Velocity(0f, fling(available.y)) else Velocity.Zero
            }
        }
        val offset = state.fraction * limit
        Box(Modifier.fillMaxSize().nestedScroll(connection)) {
            Column(
                Modifier.offset { IntOffset(0, -offset.roundToInt()) }
                    // Intro is part of the scrollable header, not a viewport-height text box.
                    // Measure it at natural height so expanded biographies are not ellipsized.
                    .wrapContentHeight(align = Alignment.Top, unbounded = true)
                    .scrollable(rememberScrollableState { state.scroll(it, limit) }, Orientation.Vertical),
            ) {
                header(headerHeight, state.fraction)
                Box(Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.background)
                    .onSizeChanged { aboveChromeHeight = it.height }) { aboveChrome() }
            }
            Column(Modifier.fillMaxSize()) {
                Spacer(Modifier.height((headerHeight + with(density) { aboveChromeHeight.toDp() - offset.toDp() }).coerceAtLeast(0.dp)))
                chrome()
                Box(Modifier.weight(1f).fillMaxWidth()) { content() }
            }
            topBar(state.fraction)
        }
    }
}
