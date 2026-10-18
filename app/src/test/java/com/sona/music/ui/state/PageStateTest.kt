package com.sona.music.ui.state

import com.sona.music.data.ArtistSongSort
import com.sona.music.model.Song
import com.sona.music.ui.screens.AlbumView
import com.sona.music.ui.screens.CollectionTab
import com.sona.music.ui.screens.SearchCategory
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [30, 31, 36])
class PageStateTest {
    private val seed = Song("a", "Song", "Artist", "Album", "3:00", 0)

    @Test fun sameRouteHasIndependentInstancesAndBackKeepsDataAndChoices() = runTest {
        val stack = PageBackStack()
        val first = PageEntry(OverlayScreen.ARTIST, seedSong = seed)
        stack.push(first)
        first.filter = "kept"
        first.collectionTab = CollectionTab.ALBUMS
        first.albumView = AlbumView.LIST
        first.artistSort = ArtistSongSort.HOT
        first.songs.load { listOf(seed) }
        val second = PageEntry(OverlayScreen.ARTIST, seedSong = seed)
        stack.push(second)
        assertNotEquals(first.id, second.id)
        assertEquals("", second.filter)
        stack.back()
        assertSame(first, stack.current)
        assertEquals("kept", stack.current.filter)
        assertEquals(CollectionTab.ALBUMS, stack.current.collectionTab)
        assertEquals(AlbumView.LIST, stack.current.albumView)
        assertEquals(ArtistSongSort.HOT, stack.current.artistSort)
        assertEquals(listOf(seed), stack.current.songs.snapshot.data)
        assertTrue(stack.current.songs.snapshot.complete)
    }

    @Test fun playerReturnMarkerBelongsOnlyToTheEntryOpenedFromThePlayer() {
        val stack = PageBackStack()
        val parent = stack.current
        parent.filter = "keep underlying page"
        val album = PageEntry(OverlayScreen.ALBUM, seedSong = seed, returnToPlayer = true)
        stack.push(album)
        stack.push(PageEntry(OverlayScreen.ARTIST, seedSong = seed))
        assertFalse(stack.back()) // artist -> album must not reopen the player yet
        assertSame(album, stack.current)
        assertTrue(stack.back()) // album -> retained player above its original page
        assertSame(parent, stack.current)
        assertEquals("keep underlying page", stack.current.filter)
        assertFalse(stack.back()) // the marker is consumed with the popped entry
    }

    @Test fun accountResetCannotReopenAnOldPlayerReturnDestination() {
        val stack = PageBackStack()
        stack.push(PageEntry(OverlayScreen.ALBUM, seedSong = seed, returnToPlayer = true))
        stack.reset(OverlayScreen.MINE)
        assertFalse(stack.back())
        assertEquals(OverlayScreen.NONE, stack.current.screen)
    }

    @Test fun lyricsOnlyResetFollowingForADifferentTrack() {
        val lyrics = PlayerLyricsState(androidx.compose.foundation.lazy.LazyListState())
        lyrics.trackChanged("first")
        lyrics.followPlayback = false
        lyrics.trackChanged("first") // returning to the player must keep manual scroll grace
        assertFalse(lyrics.followPlayback)
        lyrics.trackChanged("second")
        assertTrue(lyrics.followPlayback)
    }

    @Test fun searchKeysUseSubmittedNotDraftTextAndEachCategoryKeepsItsBucket() = runTest {
        val state = SearchPageState()
        state.submit("  artist  ")
        val songs = state.active
        songs.result.load { SearchResults() } // deliberately successful empty result
        state.draft = "not submitted"
        assertSame(songs, state.active)
        state.category = SearchCategory.ALBUMS
        val albums = state.active
        assertNotSame(songs, albums)
        assertNotSame(songs.scroll, albums.scroll)
        albums.result.load { SearchResults(songs = listOf(seed)) }
        state.category = SearchCategory.SONGS
        assertSame(songs, state.active)
        assertTrue(state.active.result.snapshot.complete)
        state.submit("different")
        assertNotSame(songs, state.active)
        state.submit("artist")
        assertSame(songs, state.active)
    }

    @Test fun searchLruKeepsRecentEmptySuccessAndInvalidatesEvictedRequests() = runTest {
        val state = SearchPageState()
        fun key(index: Int) = SearchKey("query-$index", SearchCategory.SONGS)
        val recent = state.bucket(key(0))
        recent.result.load { SearchResults() }
        val evicted = state.bucket(key(1))
        val oldToken = evicted.result.begin()!!
        for (index in 2..39) state.bucket(key(index))
        assertSame(recent, state.bucket(key(0))) // touch it before exceeding the 40-bucket limit
        state.bucket(key(40))
        evicted.result.succeed(oldToken, SearchResults(songs = listOf(seed)))
        assertNull(evicted.result.snapshot.data)
        assertSame(recent, state.bucket(key(0)))
        assertTrue(recent.result.snapshot.complete)
        assertNotSame(evicted, state.bucket(key(1)))
    }

    @Test fun accountResetInvalidatesAllEntriesAndTheirPendingTokens() = runTest {
        val stack = PageBackStack()
        val artist = PageEntry(OverlayScreen.ARTIST, seedSong = seed)
        val search = PageEntry(OverlayScreen.SEARCH)
        stack.push(artist)
        artist.songs.load { listOf(seed) }
        stack.push(search)
        search.search.submit("artist")
        val bucket = search.search.active
        val token = bucket.result.begin()!!
        stack.reset(OverlayScreen.MINE)
        bucket.result.succeed(token, SearchResults(songs = listOf(seed)))
        assertNull(bucket.result.snapshot.data)
        assertNull(artist.songs.snapshot.data)
        assertFalse(stack.contains(artist))
        stack.back()
        assertEquals(OverlayScreen.NONE, stack.current.screen)
    }
}
