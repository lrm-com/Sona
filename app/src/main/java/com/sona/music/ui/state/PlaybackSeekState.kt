// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 lrm-com

package com.sona.music.ui.state

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.flow.collect
import kotlin.math.abs

/** A selection is not an ExoPlayer instance. A cold/restored selection can be scrubbed silently. */
@Stable
internal class PlaybackSeekState {
    private var selectedId: String? = null
    private var request by mutableStateOf<Request?>(null)
    private data class Request(val songId: String, val positionMs: Long)

    fun select(songId: String?) {
        if (selectedId != songId) {
            selectedId = songId
            request = null
        }
    }

    fun request(songId: String, positionMs: Long, durationMs: Long) {
        select(songId)
        request = Request(songId, positionMs.coerceIn(0L, durationMs.coerceAtLeast(0L)))
    }

    fun pending(songId: String?): Long? = request?.takeIf { it.songId == songId }?.positionMs

    fun position(songId: String?, timelineSongId: String?, timelinePosition: Long): Long =
        pending(songId) ?: if (songId != null && songId == timelineSongId) timelinePosition.coerceAtLeast(0L) else 0L

    /** Don't let an old media item's clock acknowledge a new selection's pending seek. */
    fun acknowledge(songId: String?, positionMs: Long, durationMs: Long, prepared: Boolean): Boolean {
        val pending = request ?: return false
        if (!prepared || pending.songId != songId) return false
        val target = pending.positionMs.coerceAtMost(durationMs.takeIf { it > 0 } ?: Long.MAX_VALUE)
        if (abs(positionMs - target) <= 750L) {
            request = null
            return true
        }
        return false
    }

    fun clear(songId: String?) {
        if (request?.songId == songId) request = null
    }
}

/** Strict metadata fallback. Do not turn malformed/unknown durations into a fake seek range. */
internal fun metadataDurationMs(value: String): Long {
    val parts = value.trim().split(':')
    if (parts.size !in 2..3 || parts.any { it.isEmpty() || it.any { char -> !char.isDigit() } }) return 0L
    val numbers = parts.map { it.toLongOrNull() ?: return 0L }
    if (numbers.last() >= 60 || (numbers.size == 3 && numbers[1] >= 60)) return 0L
    var seconds = 0L
    for (number in numbers) {
        if (seconds > (Long.MAX_VALUE / 1000L - number) / 60L) return 0L
        seconds = seconds * 60L + number
    }
    return seconds.takeIf { it in 1..Long.MAX_VALUE / 1000L }?.times(1000L) ?: 0L
}

/** Observe clock acknowledgements without making the app/navigation root recompose every tick. */
@androidx.compose.runtime.Composable
internal fun ObservePlaybackSeek(
    state: PlaybackSeekState,
    songId: String?,
    durationMs: Long,
    prepared: Boolean,
    seekable: Boolean,
    position: androidx.compose.runtime.State<Long>,
    onUnsupported: () -> Unit,
) {
    val callback by androidx.compose.runtime.rememberUpdatedState(onUnsupported)
    androidx.compose.runtime.LaunchedEffect(state, songId, durationMs, prepared, seekable) {
        androidx.compose.runtime.snapshotFlow { state.pending(songId) to position.value }.collect { (pending, value) ->
            if (prepared && !seekable && pending != null) {
                state.clear(songId)
                callback()
            } else state.acknowledge(songId, value, durationMs, prepared)
        }
    }
}
