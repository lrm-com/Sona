package com.sona.music.ui.nav

import com.sona.music.model.Song
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NavModelsTest {

    private fun song(id: String) = Song(
        id = id,
        title = "t$id",
        artist = "a",
        album = "b",
        duration = "03:00",
        accent = 0xFF336699L,
    )

    @Test
    fun cacheKeysCombineQueryAndCategory() {
        val cache = SearchResultCache()
        val songsKey = SearchCacheKey("周杰伦", "SONGS")
        val albumsKey = SearchCacheKey("周杰伦", "ALBUMS")
        cache.putSuccess(songsKey, SearchCacheEntry(songs = listOf(song("1"))))
        assertNotNull(cache.get(songsKey))
        assertNull(cache.get(albumsKey))
        assertTrue(cache.contains(songsKey))
        assertFalse(cache.contains(albumsKey))
    }

    @Test
    fun emptySuccessIsCached() {
        val cache = SearchResultCache()
        val key = SearchCacheKey("不存在的关键词xyz", "SONGS")
        cache.putSuccess(key, SearchCacheEntry.EmptySuccess)
        val hit = cache.get(key)
        assertNotNull(hit)
        assertTrue(hit!!.songs.isEmpty())
    }

    @Test
    fun invalidateForcesReloadWhileClearDropsEverything() {
        val cache = SearchResultCache()
        val key = SearchCacheKey("q", "SONGS")
        cache.putSuccess(key, SearchCacheEntry.EmptySuccess)
        cache.invalidate(key)
        assertNull(cache.get(key))
        cache.putSuccess(key, SearchCacheEntry.EmptySuccess)
        cache.putSuccess(SearchCacheKey("other", "SONGS"), SearchCacheEntry.EmptySuccess)
        cache.clear()
        assertEquals(0, cache.size)
    }

    @Test
    fun shouldLoadRespectsCacheAndBlankQuery() {
        assertFalse(SearchLoadPolicy.shouldLoad("  ", hasCache = false, forceRefresh = false, inFlight = false))
        assertFalse(SearchLoadPolicy.shouldLoad("abc", hasCache = true, forceRefresh = false, inFlight = false))
        assertTrue(SearchLoadPolicy.shouldLoad("abc", hasCache = false, forceRefresh = false, inFlight = false))
        // 主动刷新：即使有缓存也要重新加载；已在加载则不叠加
        assertTrue(SearchLoadPolicy.shouldLoad("abc", hasCache = true, forceRefresh = true, inFlight = false))
        assertFalse(SearchLoadPolicy.shouldLoad("abc", hasCache = true, forceRefresh = true, inFlight = true))
    }

    @Test
    fun staleResponsesAreDetected() {
        val submitted = SearchCacheKey("abc", "SONGS")
        assertTrue(SearchLoadPolicy.isStale(submitted, SearchCacheKey("abcd", "SONGS")))
        assertTrue(SearchLoadPolicy.isStale(submitted, SearchCacheKey("abc", "ALBUMS")))
        assertFalse(SearchLoadPolicy.isStale(submitted, SearchCacheKey("abc", "SONGS")))
    }

    @Test
    fun collectionSkipReloadOnlyWhenFullyLoaded() {
        val seed = "1:2:3:a:b"
        fun snapshot(
            loaded: Boolean = true,
            complete: Boolean = true,
            loading: Boolean = false,
            seedKey: String = seed,
        ) = CollectionLoadPolicy.Snapshot(seedKey, null, loaded, complete, loading)

        assertTrue(CollectionLoadPolicy.shouldSkipReload(snapshot(), seed, forceRefresh = false))
        // 强制刷新 → 不跳过
        assertFalse(CollectionLoadPolicy.shouldSkipReload(snapshot(), seed, forceRefresh = true))
        // 取消的部分加载（complete=false）→ 返回时继续加载
        assertFalse(CollectionLoadPolicy.shouldSkipReload(snapshot(complete = false), seed, forceRefresh = false))
        // 种子不同（另一个页面实例）→ 不跳过
        assertFalse(CollectionLoadPolicy.shouldSkipReload(snapshot(seedKey = "other"), seed, forceRefresh = false))
        // 加载中 → 不再叠加
        assertFalse(CollectionLoadPolicy.shouldSkipReload(snapshot(loading = true), seed, forceRefresh = false))
    }

    @Test
    fun loadingSpinnerOnlyWhenNoRows() {
        assertFalse(CollectionLoadPolicy.showLoadingSpinner(songsLoaded = true, loading = true))
        assertTrue(CollectionLoadPolicy.showLoadingSpinner(songsLoaded = false, loading = true))
        assertFalse(CollectionLoadPolicy.showLoadingSpinner(songsLoaded = false, loading = false))
    }

    @Test
    fun cancelledOrFailedLoadsAreNotPersistable() {
        assertFalse(CollectionLoadPolicy.canPersistOffline(songsComplete = false, error = null))
        assertFalse(CollectionLoadPolicy.canPersistOffline(songsComplete = true, error = "boom"))
        assertTrue(CollectionLoadPolicy.canPersistOffline(songsComplete = true, error = null))
    }

    @Test
    fun albumSkipReloadRequiresComplete() {
        assertTrue(AlbumLoadPolicy.shouldSkipReload(complete = true, loading = false, forceRefresh = false))
        assertFalse(AlbumLoadPolicy.shouldSkipReload(complete = false, loading = false, forceRefresh = false))
        assertFalse(AlbumLoadPolicy.shouldSkipReload(complete = true, loading = true, forceRefresh = false))
        assertFalse(AlbumLoadPolicy.shouldSkipReload(complete = true, loading = false, forceRefresh = true))
    }
}
