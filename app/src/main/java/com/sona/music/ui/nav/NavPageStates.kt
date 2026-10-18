package com.sona.music.ui.nav

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.sona.music.data.ArtistSongSort
import com.sona.music.data.KugouArtistDetail
import com.sona.music.model.Playlist
import com.sona.music.model.Song
import com.sona.music.ui.screens.AlbumView
import com.sona.music.ui.screens.CollectionTab
import com.sona.music.ui.screens.RecommendKind
import com.sona.music.ui.screens.SearchCategory

/**
 * 按导航页面实例持有的状态：数据、Tab/筛选/排序/展示模式和滚动位置。
 *
 * 导航返回时直接复用同一实例——已加载的数据不清空、不转圈；
 * 每个列表（歌曲 / 专辑网格 / 专辑列表）各自持有 LazyListState。
 */
class CollectionPageState {
    var seedSong: Song? = null
    var kind: String = "ARTIST"
    var resolvedArtist by mutableStateOf<Song?>(null)
    var artistDetail by mutableStateOf<KugouArtistDetail?>(null)
    var songs by mutableStateOf<List<Song>>(emptyList())
    var songsLoaded by mutableStateOf(false)
    var songsComplete by mutableStateOf(false)
    var loading by mutableStateOf(false)
    var loadingMore by mutableStateOf(false)
    var hasMore by mutableStateOf(false)
    var error by mutableStateOf<String?>(null)
    var tab by mutableStateOf(CollectionTab.SONGS)
    var albumView by mutableStateOf(AlbumView.GRID)
    var searchQuery by mutableStateOf("")
    var sortName by mutableStateOf(ArtistSongSort.NEW.name)
    var albums by mutableStateOf<List<Song>>(emptyList())
    var albumsComplete by mutableStateOf(false)
    var albumsLoading by mutableStateOf(false)
    var albumsError by mutableStateOf<String?>(null)
    var reloadKey by mutableStateOf(0)
    /** 完成加载时的 reloadKey：返回页面时据此跳过重载。 */
    var loadedGeneration by mutableStateOf(-1)
    /** 共享头部折叠偏移（px）：歌曲/专辑 Tab 共用，切换时头部不跳。 */
    var headerCollapsePx by mutableStateOf(0f)

    val songsListState = LazyListState()
    val albumsGridListState = LazyListState()
    val albumsListListState = LazyListState()

    fun seedKey(): String = seedSong?.let { "${it.id}:${it.artistId}:${it.albumId}:${it.artist}:${it.album}" }.orEmpty()
}

/** 歌单页实例：列表数据、筛选与滚动位置。 */
class PlaylistPageState(val playlist: Playlist) {
    var songs by mutableStateOf<List<Song>>(emptyList())
    var songsLoaded by mutableStateOf(false)
    var songsComplete by mutableStateOf(false)
    var loading by mutableStateOf(false)
    var loadingMore by mutableStateOf(false)
    var hasMore by mutableStateOf(false)
    var error by mutableStateOf<String?>(null)
    var searchQuery by mutableStateOf("")
    var reloadKey by mutableStateOf(0)
    var loadedGeneration by mutableStateOf(-1)
    val listState = LazyListState()
}

/** 推荐页实例（每日推荐 / 私人 FM）。 */
class RecommendPageState(val kind: RecommendKind) {
    var songs by mutableStateOf<List<Song>>(emptyList())
    var songsLoaded by mutableStateOf(false)
    var loading by mutableStateOf(false)
    var error by mutableStateOf<String?>(null)
    var reloadKey by mutableStateOf(0)
    var loadedGeneration by mutableStateOf(-1)
}

/**
 * 搜索页实例：提交关键词 + 当前分类 + 各分类独立滚动位置。
 * 展示数据来自 [SearchResultCache]（进程内按关键词+分类缓存，含空结果）。
 */
class SearchPageState {
    var query by mutableStateOf("")
    var category by mutableStateOf(SearchCategory.SONGS)
    var loading by mutableStateOf(false)
    var error by mutableStateOf<String?>(null)
    var displayedKey by mutableStateOf<SearchCacheKey?>(null)
    var displayed by mutableStateOf(SearchCacheEntry.EmptySuccess)
    /** 正在请求的键：响应回来时与此不符则视为过期丢弃。 */
    var inFlightKey by mutableStateOf<SearchCacheKey?>(null)
    var forceRefreshKey by mutableStateOf(0)

    val listStates: Map<SearchCategory, LazyListState> =
        SearchCategory.entries.associateWith { LazyListState() }

    fun cacheKey(): SearchCacheKey = SearchCacheKey(query.trim(), category.name)

    /** 切换分类/改关键词时先展示缓存（若有），返回 true 表示缓存命中无需加载。 */
    fun showFromCache(cache: SearchResultCache): Boolean {
        val key = cacheKey()
        val hit = cache.get(key)
        return if (hit != null) {
            displayed = hit
            displayedKey = key
            error = null
            loading = false
            true
        } else {
            false
        }
    }
}
