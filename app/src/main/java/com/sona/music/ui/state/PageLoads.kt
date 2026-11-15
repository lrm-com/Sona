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
                val seed = if (page.screen == OverlayScreen.ARTIST) artist else page.seedSong
                val sort = page.artistSort
                if (seed != null && networkOnline) page.songs.load { publish ->
                    loadPagedSongs(if (page.screen == OverlayScreen.ARTIST) 100 else 30, publish) { number, size ->
                        if (page.screen == OverlayScreen.ARTIST) client.loadArtistSongPage(seed, number, size, sort)
                        else client.loadAlbumSongPage(seed, number, size)
                    }
                }
            }
            OverlayScreen.RECOMMEND -> if (userId != null && networkOnline) page.songs.load {
                when (page.recommendKind) {
                    RecommendKind.DAILY -> client.recommendSongs()
                    RecommendKind.PERSONAL_FM -> client.personalFmSongs()
                }
            }
            else -> Unit
        }
    }
    DisposableEffect(page.id, page.collectionTab) {
        onDispose { page.albums.cancelActive() }
    }
    LaunchedEffect(page.id, accountEpoch, artist, page.collectionTab, page.albums.revision, networkOnline) {
        if (page.screen != OverlayScreen.ARTIST || page.collectionTab != CollectionTab.ALBUMS || artist == null || !networkOnline) {
            return@LaunchedEffect
        }
        page.albums.load { publish ->
            val all = mutableListOf<Song>()
            val seen = mutableSetOf<String>()
            var number = 1
            do {
                val result = client.loadArtistAlbumPage(artist, number++)
                currentCoroutineContext().ensureActive()
                val added = result.songs.filter { seen.add(it.albumId.takeIf { id -> id > 0 }?.toString() ?: it.id) }
                all += added
                publish(all.toList())
                check(!result.hasMore || added.isNotEmpty()) { "专辑分页没有返回新增内容，列表尚未加载完整" }
            } while (result.hasMore)
            all.toList()
        }
    }
    val search = page.search
    val bucket = if (page.screen == OverlayScreen.SEARCH) search.active else null
    DisposableEffect(page.id, bucket) {
        onDispose { bucket?.result?.cancelActive() }
    }
    LaunchedEffect(page.id, accountEpoch, search.key, bucket?.result?.revision, networkOnline) {
        if (bucket == null || search.submitted.isBlank() || !networkOnline) return@LaunchedEffect
        // Capture the submitted key, never read changing draft/category after a suspension.
        val key = search.key
        bucket.result.load {
            when (key.category) {
                SearchCategory.SONGS -> SearchResults(songs = client.searchSongs(key.submittedQuery))
                SearchCategory.ALBUMS -> SearchResults(songs = client.searchAlbumResults(key.submittedQuery))
                SearchCategory.ARTISTS -> SearchResults(songs = client.searchArtistResults(key.submittedQuery))
                SearchCategory.PLAYLISTS -> SearchResults(playlists = client.searchPlaylistResults(key.submittedQuery))
            }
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
