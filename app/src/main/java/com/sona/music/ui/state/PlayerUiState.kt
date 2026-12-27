// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 lrm-com

package com.sona.music.ui.state

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue

/** Owned above the conditional sheet: navigating to album/artist must not recreate these. */
@Stable
class PlayerUiState internal constructor(
    val pager: PagerState,
    val infoScroll: ScrollState,
    val lyrics: PlayerLyricsState,
)

@Stable
class PlayerLyricsState internal constructor(val list: LazyListState) {
    var followPlayback by mutableStateOf(true)
    private var trackId: String? = null

    fun trackChanged(id: String) {
        if (trackId != id) {
            trackId = id
            followPlayback = true
        }
    }
}

@Composable
internal fun rememberPlayerLyricsState(): PlayerLyricsState {
    val list = rememberLazyListState()
    return remember(list) { PlayerLyricsState(list) }
}

@Composable
fun rememberPlayerUiState(): PlayerUiState {
    val pager = rememberPagerState(initialPage = 1, pageCount = { 3 })
    val info = rememberScrollState()
    val lyrics = rememberPlayerLyricsState()
    return remember(pager, info, lyrics) { PlayerUiState(pager, info, lyrics) }
}
