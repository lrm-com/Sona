// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 lrm-com

package com.sona.music.ui.state

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import com.sona.music.data.KugouDirectClient
import com.sona.music.data.OfflineContentRepository
import com.sona.music.data.PagedSongLoader
import com.sona.music.model.Song
import com.sona.music.ui.screens.CollectionTab
import com.sona.music.ui.screens.RecommendKind
import com.sona.music.ui.screens.SearchCategory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext

/** Only the active navigation instance owns effects; its results outlive its composition. */
@Composable
internal fun PageLoadEffects(
    page: PageEntry,
    accountEpoch: Int,
    userId: Long?,
    client: KugouDirectClient,
    offline: OfflineContentRepository,
    networkOnline: Boolean,
) {
    // Dispose tokens synchronously. A blocking HTTP call can finish cancellation much later;
    // a quick Back must already be allowed to restart that request, not see LOADING forever.
    DisposableEffect(page.id, accountEpoch) {
        onDispose { page.cancelRequests() }
    }
    LaunchedEffect(page.id, accountEpoch, page.playlistDetails.revision, networkOnline) {
        if (page.screen == OverlayScreen.PLAYLIST && networkOnline) {
            page.playlistDetails.load { client.playlistCollectionMetadata(requireNotNull(page.playlist)) }
        }
    }
    LaunchedEffect(page.id, accountEpoch, page.charts.revision, networkOnline) {
        if (page.screen != OverlayScreen.CHARTS) return@LaunchedEffect
        // 榜单列表暂无离线缓存：离线时直接失败，交给错误态重试。
        page.charts.load {
            if (!networkOnline) error("设备离线，榜单暂不可用")
            client.loadRankLists()
        }
    }
    LaunchedEffect(page.id, accountEpoch, page.artist.revision, networkOnline) {
        if (page.screen == OverlayScreen.ARTIST && networkOnline) {
            page.artist.load { client.resolveArtist(requireNotNull(page.seedSong)) }
        }
    }
    val artist = page.artist.snapshot.data
    LaunchedEffect(page.id, accountEpoch, artist, page.artistDetail.revision, networkOnline) {
        if (page.screen == OverlayScreen.ARTIST && artist != null && networkOnline) {
            page.artistDetail.load {
                if (page.artistDetail.revision > 0) client.refreshArtistDetail(artist.artistId)
                else client.loadArtistDetail(artist.artistId)
            }
        }
    }
    LaunchedEffect(page.id, accountEpoch, artist, page.artistSort, page.songs.revision, networkOnline) {
        when (page.screen) {
            OverlayScreen.PLAYLIST -> {
                val playlist = requireNotNull(page.playlist)
                page.songs.load { publish ->
                    val cached = if (page.songs.snapshot.data == null) {
                        withContext(Dispatchers.IO) { offline.loadPlaylistSongs(userId, playlist) }
                    } else page.songs.snapshot.data
                    cached?.let(publish)
                    if (!networkOnline) return@load cached ?: error("设备离线，歌单内容尚未缓存")
                    val songs = loadPagedSongs(200, publish) { number, size ->
                        client.loadPlaylistSongPage(playlist, number, size)
                    }
                    currentCoroutineContext().ensureActive()
                    withContext(Dispatchers.IO) { offline.savePlaylistSongs(userId, playlist, songs) }
                    songs
                }
            }
            OverlayScreen.ARTIST, OverlayScreen.ALBUM -> {
                val identitySong = page.seedSong
                val sort = page.artistSort
                // The artist songs endpoint needs the resolved id, and a FAILED load never
                // restarts on its own (RetainedLoad.begin only accepts IDLE/CANCELLED) — wait
                // for the resolver instead of failing on the first frame. The effect keys on
                // `artist`, so it reruns the moment resolution lands. Offline still proceeds:
                // the cache path returns before it ever needs the artist.
                if (page.screen == OverlayScreen.ARTIST && artist == null && networkOnline) return@LaunchedEffect
                if (identitySong != null) {
                    val identity = if (page.screen == OverlayScreen.ARTIST)
                        "artist:${identitySong.artistId.takeIf { it > 0 } ?: identitySong.id}:$sort"
                    else "album:${identitySong.albumId.takeIf { it > 0 } ?: identitySong.id}"
                    page.songs.load { publish ->
                        val cached = withContext(Dispatchers.IO) { offline.loadPageSongs(identity) }
                        cached?.let(publish)
                        if (!networkOnline) return@load cached ?: error("设备离线，此列表尚未缓存")
                        val songs = if (page.screen == OverlayScreen.ARTIST) {
                            val artistSeed = artist ?: error("艺术家信息尚未解析")
                            loadPagedSongs(100, publish) { number, size -> client.loadArtistSongPage(artistSeed, number, size, sort) }
                        } else {
                            loadPagedSongs(30, publish) { number, size -> client.loadAlbumSongPage(identitySong, number, size) }
                        }
                        withContext(Dispatchers.IO) { offline.savePageSongs(identity, songs) }
                        songs
                    }
                }
            }
            OverlayScreen.CHART -> {
                val rank = requireNotNull(page.rank)
                val identity = "rank:${rank.rankId}"
                page.songs.load { publish ->
                    val cached = withContext(Dispatchers.IO) { offline.loadPageSongs(identity) }
                    cached?.let(publish)
                    if (!networkOnline) return@load cached ?: error("设备离线，榜单内容尚未缓存")
                    val songs = loadPagedSongs(30, publish) { number, size ->
                        client.loadRankSongPage(rank.rankId, number, size)
                    }
                    withContext(Dispatchers.IO) { offline.savePageSongs(identity, songs) }
                    songs
                }
            }
            OverlayScreen.RECOMMEND -> if (userId != null) {
                val identity = "recommend:$userId:${page.recommendKind}"
                page.songs.load { publish ->
                    val cached = withContext(Dispatchers.IO) { offline.loadPageSongs(identity) }
                    cached?.let(publish)
                    if (!networkOnline) return@load cached ?: error("设备离线，推荐内容尚未缓存")
                    val songs = when (page.recommendKind) {
                        RecommendKind.DAILY -> client.recommendSongs()
                        RecommendKind.PERSONAL_FM -> client.personalFmSongs()
                    }
                    withContext(Dispatchers.IO) { offline.savePageSongs(identity, songs) }
                    songs
                }
            }
            else -> Unit
        }
    }
    DisposableEffect(page.id, page.collectionTab) {
        onDispose { page.albums.cancelActive() }
    }
    LaunchedEffect(page.id, accountEpoch, artist, page.collectionTab, page.albums.revision, networkOnline) {
        if (page.screen != OverlayScreen.ARTIST || page.collectionTab != CollectionTab.ALBUMS) return@LaunchedEffect
        val seedSong = page.seedSong ?: return@LaunchedEffect
        // Same wait-for-resolver gate as the songs load above.
        if (artist == null && networkOnline) return@LaunchedEffect
        val artistCacheKey = "artist_albums:${seedSong.artistId.takeIf { it > 0 } ?: seedSong.id}"
        page.albums.load { publish ->
            val cached = withContext(Dispatchers.IO) { offline.loadPageSongs(artistCacheKey) }
            cached?.let(publish)
            if (!networkOnline) return@load cached ?: error("设备离线，艺术家专辑尚未缓存")
            val resolvedArtist = artist ?: error("艺术家信息尚未解析")
            val all = mutableListOf<Song>()
            val seen = mutableSetOf<String>()
            var number = 1
            do {
                val result = client.loadArtistAlbumPage(resolvedArtist, number++)
                currentCoroutineContext().ensureActive()
                val added = result.songs.filter { seen.add(it.albumId.takeIf { id -> id > 0 }?.toString() ?: it.id) }
                all += added
                publish(all.toList())
                check(!result.hasMore || added.isNotEmpty()) { "专辑分页没有返回新增内容，列表尚未加载完整" }
            } while (result.hasMore)
            withContext(Dispatchers.IO) { offline.savePageSongs(artistCacheKey, all) }
            all.toList()
        }
    }
    val search = page.search
    val bucket = if (page.screen == OverlayScreen.SEARCH) search.active else null
    DisposableEffect(page.id, bucket) {
        onDispose { bucket?.result?.cancelActive() }
    }
    LaunchedEffect(page.id, accountEpoch, search.key, bucket?.result?.revision, networkOnline) {
        if (bucket == null || search.submitted.isBlank()) return@LaunchedEffect
        // Capture the submitted key, never read changing draft/category after a suspension.
        val key = search.key
        val cacheKey = "${key.category}:${key.submittedQuery.trim().lowercase()}"
        bucket.result.load {
            val cached = withContext(Dispatchers.IO) { offline.loadSearchContent(cacheKey) }
            if (!networkOnline) return@load cached?.let { SearchResults(it.songs, it.playlists) }
                ?: error("设备离线，搜索结果尚未缓存")
            val result = when (key.category) {
                SearchCategory.SONGS -> SearchResults(songs = client.searchSongs(key.submittedQuery))
                SearchCategory.ALBUMS -> SearchResults(songs = client.searchAlbumResults(key.submittedQuery))
                SearchCategory.ARTISTS -> SearchResults(songs = client.searchArtistResults(key.submittedQuery))
                SearchCategory.PLAYLISTS -> SearchResults(playlists = client.searchPlaylistResults(key.submittedQuery))
            }
            withContext(Dispatchers.IO) { offline.saveSearchContent(cacheKey, result.songs, result.playlists) }
            result
        }
    }
}

private suspend fun loadPagedSongs(
    size: Int,
    publish: (List<Song>) -> Unit,
    fetch: suspend (Int, Int) -> KugouDirectClient.SongPage,
): List<Song> {
    var result = emptyList<Song>()
    val loader = PagedSongLoader(
        fetchPage = fetch,
        pageSize = size,
        onPageLoaded = { songs, phase, _ ->
            if (phase != PagedSongLoader.Phase.FAILED) {
                result = songs
                publish(songs)
            }
        },
    )
    loader.run()
    currentCoroutineContext().ensureActive()
    check(loader.completed) { loader.lastError?.message ?: "列表尚未加载完整，请重试" }
    return result
}
