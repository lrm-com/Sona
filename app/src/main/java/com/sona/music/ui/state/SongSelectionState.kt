// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 lrm-com

package com.sona.music.ui.state

import androidx.compose.runtime.*
import com.sona.music.data.songIdentity
import com.sona.music.model.Song

@Stable
internal class SongSelectionState {
    var active by mutableStateOf(false)
        private set
    private val selected = mutableStateMapOf<String, Song>()
    private val order = mutableStateListOf<String>()
    val songs get() = order.mapNotNull { selected[it] }
    val count get() = selected.size
    fun contains(song: Song) = selected.containsKey(songIdentity(song))
    fun start(initial: Song? = null) { active = true; initial?.let { add(it) } }
    private fun add(song: Song) {
        val key = songIdentity(song)
        if (!selected.containsKey(key)) order.add(key)
        selected[key] = song
    }
    fun toggle(song: Song) { if (contains(song)) { selected.remove(songIdentity(song)); order.remove(songIdentity(song)) } else add(song) }
    fun selectAll(items: List<Song>) { items.forEach(::add) }
    fun clearSelection() { selected.clear(); order.clear() }
    fun finish() { active = false; clearSelection() }
}

internal data class SongSelectionContext(val state: SongSelectionState, val available: List<Song>, val onAdd: (List<Song>) -> Unit)
internal val LocalSongSelection = staticCompositionLocalOf<SongSelectionContext?> { null }
