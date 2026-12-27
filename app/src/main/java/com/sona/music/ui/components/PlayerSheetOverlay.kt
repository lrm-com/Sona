// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 lrm-com

package com.sona.music.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import kotlin.math.abs

/**
 * One gesture surface for the whole player: the sheet and the mini player are a single
 * drag target, so a vertical drag ANYWHERE that no child consumed (header, cover page,
 * buttons, or a scrollable already at its top) interrupts an open/close animation under
 * the finger. Children keep priority — [positionChange] reports zero for changes a pager,
 * slider or scrollable already consumed, and horizontal-dominant movement never starts a
 * sheet drag. Kept separate from navigation so device tests exercise the same overlay.
 */
@Composable
internal fun PlayerSheetOverlay(
    offsetPx: () -> Float,
    sheetAlpha: () -> Float = { 1f },
    onDragStart: () -> Unit = {},
    onDrag: (Float) -> Float = { 0f },
    onDragEnd: (Float) -> Unit = {},
    content: @Composable () -> Unit,
) {
    Box(
        Modifier.fillMaxSize().pointerInput(Unit) {
            awaitPointerEventScope {
                while (true) {
                    // Final pass: children (scrollables, pagers) already consumed what they
                    // wanted, so positionChange() below is exactly what is left for us.
                    val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Final)
                    val velocityTracker = VelocityTracker()
                    velocityTracker.addPosition(down.uptimeMillis, down.position)
                    var dragging = false
                    var ended = false
                    var accumX = 0f
                    var accumY = 0f
                    var up = false
                    var endVelocity = 0f
                    try {
                        while (!up) {
                            val event = awaitPointerEvent(PointerEventPass.Final)
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            velocityTracker.addPosition(change.uptimeMillis, change.position)
                            if (change.changedToUpIgnoreConsumed()) {
                                up = true
                                endVelocity = velocityTracker.calculateVelocity().y
                            }
                            val delta = change.positionChange()
                            accumX += delta.x
                            accumY += delta.y
                            if (!dragging) {
                                val slop = viewConfiguration.touchSlop
                                if (change.pressed && abs(accumY) > slop && abs(accumY) > abs(accumX)) {
                                    dragging = true
                                    onDragStart()
                                }
                            } else if (!up && delta.y != 0f &&
                                System.nanoTime() - PlayerSheetDragBus.lastNestedDragNanos > 16_000_000L
                            ) {
                                // Same event a scrollable-at-top already forwarded to the
                                // nested dismiss connection — one source moves the sheet.
                                onDrag(delta.y)
                            }
                        }
                    } finally {
                        // Pointer cancellation must settle the sheet too, or a mid-animation
                        // grab would freeze offset forever.
                        if (dragging && !ended) {
                            ended = true
                            onDragEnd(endVelocity)
                        }
                    }
                }
            }
        },
    ) {
        Box(
            Modifier.fillMaxSize()
                .graphicsLayer { translationY = offsetPx(); alpha = sheetAlpha() }
                .semantics { paneTitle = "正在播放" },
        ) { content() }
    }
}
