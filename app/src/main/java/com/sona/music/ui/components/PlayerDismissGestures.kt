// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 lrm-com

package com.sona.music.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.unit.Velocity

/**
 * One-frame marker for "the nested dismiss connection just moved the sheet". The overlay's
 * full-screen drag detector runs in the Final pointer pass — after a scrollable at its top
 * has already forwarded the same delta here — so it must skip that event or the sheet would
 * move twice for one gesture.
 */
internal object PlayerSheetDragBus {
    @Volatile
    var lastNestedDragNanos: Long = 0L
}

/**
 * Scrollable info/lyrics children spend downward input first. Only their unconsumed drag
 * (at the top) reaches the sheet. Upward motion retracts an already-dragged sheet first.
 * Programmatic lyric following/flings cannot start dismissal. Horizontal input is untouched.
 */
@Composable
internal fun rememberPlayerDismissConnection(
    enabled: Boolean,
    offset: () -> Float,
    onDrag: (Float) -> Float,
    onFinish: (Float) -> Unit,
): NestedScrollConnection {
    val enabledNow by rememberUpdatedState(enabled)
    val offsetNow by rememberUpdatedState(offset)
    val dragNow by rememberUpdatedState(onDrag)
    val finishNow by rememberUpdatedState(onFinish)
    return remember {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (!enabledNow || source != NestedScrollSource.UserInput || offsetNow() <= 0f || available.y == 0f) return Offset.Zero
                PlayerSheetDragBus.lastNestedDragNanos = System.nanoTime()
                return Offset(0f, dragNow(available.y))
            }

            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                if (!enabledNow || source != NestedScrollSource.UserInput || available.y <= 0f) return Offset.Zero
                PlayerSheetDragBus.lastNestedDragNanos = System.nanoTime()
                return Offset(0f, dragNow(available.y))
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                if (!enabledNow || offsetNow() <= 0f) return Velocity.Zero
                finishNow(available.y)
                return Velocity(0f, available.y)
            }
        }
    }
}
