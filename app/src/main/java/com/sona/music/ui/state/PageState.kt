// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 lrm-com

package com.sona.music.ui.state

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.sona.music.data.ArtistSongSort
import com.sona.music.data.KugouArtistDetail
import com.sona.music.data.KugouRank
import com.sona.music.model.Playlist
import com.sona.music.model.Song
import com.sona.music.ui.screens.AlbumView
import com.sona.music.ui.screens.CollectionTab
import com.sona.music.ui.screens.RecommendKind
import com.sona.music.ui.screens.SearchCategory
import java.util.concurrent.atomic.AtomicLong

internal enum class OverlayScreen { NONE, MINE, SETTINGS, ABOUT, CACHE, LOGIN, PLAYLIST, SEARCH, ARTIST, ALBUM, HISTORY, RECOMMEND, CHARTS, CHART }
internal enum class PlaylistSort { ADDED_DATE, NAME, ARTIST, ALBUM, DURATION }
internal enum class SortDirection { ASC, DESC }

/** Identity is a navigation instance, not a route/artist/playlist ID. No process-death stack. */
internal class PageEntry(
    val screen: OverlayScreen,
    val playlist: Playlist? = null,
    val seedSong: Song? = null,
    val recommendKind: RecommendKind = RecommendKind.DAILY,
    val rank: KugouRank? = null,
) {
    val id = nextId.incrementAndGet()
    val songs = RetainedLoad<List<Song>>()
    val charts = RetainedLoad<List<KugouRank>>()
    val albums = RetainedLoad<List<Song>>()
    val artist = RetainedLoad<Song>()
    val artistDetail = RetainedLoad<KugouArtistDetail?>()
    val playlistDetails = RetainedLoad<Playlist>()
    val search = SearchPageState()
    val selection = SongSelectionState()
    var filter by mutableStateOf("")
    var collectionTab by mutableStateOf(CollectionTab.SONGS)
    // 平铺信息行是默认形态（工具栏可随时切回封面网格）。
    var albumView by mutableStateOf(AlbumView.LIST)
    var artistSort by mutableStateOf(ArtistSongSort.HOT)
    var playlistSort by mutableStateOf(PlaylistSort.ADDED_DATE)
    var sortDirection by mutableStateOf(SortDirection.DESC)

    fun retry() {
        if (artist.snapshot.data == null) artist.invalidate()
        if (artistDetail.snapshot.data == null) artistDetail.invalidate()
        if (playlistDetails.snapshot.data == null) playlistDetails.invalidate()
        if (charts.snapshot.data == null) charts.invalidate()
        if (screen == OverlayScreen.ARTIST && collectionTab == CollectionTab.ALBUMS) albums.invalidate()
        else songs.invalidate()
    }

    fun refresh() {
        songs.invalidate()
        albums.invalidate()
        artistDetail.invalidate()
        playlistDetails.invalidate()
        charts.invalidate()
        if (artist.snapshot.data == null) artist.invalidate()
    }

    fun cancelRequests() {
        songs.cancelActive()
        albums.cancelActive()
        artist.cancelActive()
        artistDetail.cancelActive()
        playlistDetails.cancelActive()
        charts.cancelActive()
        search.cancelRequests()
    }

    fun invalidate() {
        selection.finish()
        songs.invalidate(clear = true)
        albums.invalidate(clear = true)
        artist.invalidate(clear = true)
        artistDetail.invalidate(clear = true)
        playlistDetails.invalidate(clear = true)
        charts.invalidate(clear = true)
        search.clear()
    }

    companion object { private val nextId = AtomicLong() }
}

internal class PageBackStack {
    private var root = PageEntry(OverlayScreen.NONE)
    val history = mutableStateListOf<PageEntry>()
    var current by mutableStateOf(root)
        private set
    val entries: List<PageEntry> get() = (history + current).distinctBy { it.id }

    fun push(entry: PageEntry): PageEntry? {
        val evicted = if (history.size >= 80) history.removeAt(0) else null
        history.add(current)
        current = entry
        return evicted
    }

    fun back() {
        if (history.isEmpty()) {
            current = root
            return
        }
        current = history.removeAt(history.lastIndex)
    }

    /** Drop all account-bound data, including pending request tokens and the home return entry. */
    fun reset(screen: OverlayScreen) {
        entries.forEach(PageEntry::invalidate)
        root.invalidate()
        root = PageEntry(OverlayScreen.NONE)
        history.clear()
        if (screen != OverlayScreen.NONE) history.add(root)
        current = if (screen == OverlayScreen.NONE) root else PageEntry(screen)
    }

    fun contains(entry: PageEntry) = entry === current || entry in history
}

internal data class SearchKey(val submittedQuery: String, val category: SearchCategory)
internal data class SearchResults(val songs: List<Song> = emptyList(), val playlists: List<Playlist> = emptyList())

internal class SearchBucket {
    val result = RetainedLoad<SearchResults>()
    // Kept with the exact key, not with the changing visible LazyColumn.
    val scroll = LazyListState()
}

internal class SearchPageState {
    var draft by mutableStateOf("")
    var submitted by mutableStateOf("")
        private set
    var category by mutableStateOf(SearchCategory.SONGS)
    private val buckets = LinkedHashMap<SearchKey, SearchBucket>(16, 0.75f, true)
    val key get() = SearchKey(submitted, category)
    val active: SearchBucket get() = bucket(key)

    fun submit(query: String) {
        draft = query.trim()
        submitted = draft
    }

    fun bucket(key: SearchKey): SearchBucket = buckets.getOrPut(key) {
        if (buckets.size >= 40) {
            val oldest = buckets.entries.iterator()
            oldest.next().value.result.invalidate(clear = true)
            oldest.remove()
        }
        SearchBucket()
    }

    fun cancelRequests() { buckets.values.forEach { it.result.cancelActive() } }

    fun clear() {
        buckets.values.forEach { it.result.invalidate(clear = true) }
        buckets.clear()
        draft = ""
        submitted = ""
    }
}
