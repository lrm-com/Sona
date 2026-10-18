package com.sona.music.ui.nav

import com.sona.music.model.Playlist
import com.sona.music.model.Song

/**
 * 搜索结果缓存：按「提交关键词 + 分类」缓存。
 *
 * - 成功的空结果同样缓存（切回分类不再转圈）；
 * - 被取消 / 失败的加载不写入缓存（`complete=false` 的结果不可复用）；
 * - 主动刷新（同关键词再次提交）会先失效旧缓存；
 * - 账号切换 / 退出登录整体清空，避免恢复过期数据。
 */
data class SearchCacheKey(val query: String, val category: String)

data class SearchCacheEntry(
    val songs: List<Song> = emptyList(),
    val playlists: List<Playlist> = emptyList(),
    val albums: List<Song> = emptyList(),
    val artists: List<Song> = emptyList(),
) {
    companion object {
        /** 成功的空结果：合法缓存值。 */
        val EmptySuccess = SearchCacheEntry()
    }
}

class SearchResultCache {
    private val entries = LinkedHashMap<SearchCacheKey, SearchCacheEntry>()

    fun get(key: SearchCacheKey): SearchCacheEntry? = entries[key]

    fun contains(key: SearchCacheKey): Boolean = entries.containsKey(key)

    /** 仅在完整成功（包括空结果）后调用。 */
    fun putSuccess(key: SearchCacheKey, entry: SearchCacheEntry) {
        entries[key] = entry
    }

    /** 主动刷新：让该键下次必须重新加载。 */
    fun invalidate(key: SearchCacheKey) {
        entries.remove(key)
    }

    /** 账号切换 / 退出登录：全部丢弃。 */
    fun clear() {
        entries.clear()
    }

    val size: Int get() = entries.size
}

/**
 * 搜索加载决策（纯函数）。
 *
 * @return true = 需要发起网络加载；false = 缓存命中或无需加载。
 */
object SearchLoadPolicy {
    fun shouldLoad(
        query: String,
        hasCache: Boolean,
        forceRefresh: Boolean,
        inFlight: Boolean,
    ): Boolean {
        val clean = query.trim()
        if (clean.isBlank()) return false
        if (forceRefresh) return !inFlight
        return !hasCache && !inFlight
    }

    /** 空关键词：清空展示、不加载。 */
    fun isBlankQuery(query: String): Boolean = query.trim().isBlank()

    /** 过期响应判定：响应回来时关键词/分类已变则丢弃。 */
    fun isStale(submittedKey: SearchCacheKey, currentKey: SearchCacheKey): Boolean = submittedKey != currentKey
}

/**
 * 详情集合页（歌手/专辑）重载决策（纯函数）。
 *
 * 返回已加载页面时不清空、不转圈；同一实例强制刷新时保留旧行再替换；
 * 种子变化（新页面）才整体重置。
 */
object CollectionLoadPolicy {
    data class Snapshot(
        val seedKey: String,
        val resolvedKey: String?,
        val songsLoaded: Boolean,
        val songsComplete: Boolean,
        val loading: Boolean,
    )

    /**
     * @return true = 跳过本次加载（页面已加载且无强制刷新）。
     */
    fun shouldSkipReload(snapshot: Snapshot, seedKey: String, forceRefresh: Boolean): Boolean =
        !forceRefresh &&
            snapshot.seedKey == seedKey &&
            snapshot.songsComplete &&
            !snapshot.loading &&
            snapshot.songsLoaded

    /** 返回页面时是否需要展示加载指示：仅在完全没有行数据时才转圈。 */
    fun showLoadingSpinner(songsLoaded: Boolean, loading: Boolean): Boolean = loading && !songsLoaded

    /** 被取消的部分加载视为未完成：可以恢复加载，但不得当作成功缓存。 */
    fun canPersistOffline(songsComplete: Boolean, error: String?): Boolean = songsComplete && error == null
}

/**
 * 专辑 Tab 重载决策：已完整加载的专辑列表在返回时直接复用。
 */
object AlbumLoadPolicy {
    fun shouldSkipReload(complete: Boolean, loading: Boolean, forceRefresh: Boolean): Boolean =
        complete && !loading && !forceRefresh
}
