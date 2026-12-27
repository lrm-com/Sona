// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 lrm-com

package com.sona.music

import com.sona.music.ui.screens.SearchScreen
import com.sona.music.ui.screens.SearchCategory

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import com.sona.music.model.Song
import com.sona.music.ui.state.SearchPageState
import com.sona.music.ui.state.SearchResults
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import androidx.test.ext.junit.runners.AndroidJUnit4

@RunWith(AndroidJUnit4::class)
class SearchCacheDeviceTest {
    @get:Rule val compose = createComposeRule()

    @Test fun switchingToCachedEmptyCategoryDoesNotReloadOrResetSongScroll() {
        val search = SearchPageState().apply { submit("test") }
        var requests = 0
        val tracks = List(80) { Song("$it", "Track $it", "Artist", "Album", "3:00", 0) }
        compose.setContent {
            val bucket = search.active
            val key = search.key
            LaunchedEffect(key, bucket.result.revision) {
                bucket.result.load {
                    requests++
                    if (key.category == SearchCategory.SONGS) SearchResults(songs = tracks) else SearchResults()
                }
            }
            val load = bucket.result.snapshot
            MaterialTheme {
                SearchScreen(
                    query = search.draft, submittedQuery = search.submitted, category = search.category,
                    results = load.data?.songs.orEmpty(), playlistResults = emptyList(), albumResults = emptyList(), artistResults = emptyList(),
                    isLoading = load.initialLoading, isRefreshing = load.loading && load.data != null, error = load.error,
                    listState = bucket.scroll, onQueryChange = { search.draft = it }, onSearch = search::submit,
                    onRefresh = { bucket.result.invalidate() }, onCategoryChange = { search.category = it },
                    onBack = {}, onPlaySong = {}, onMoreSong = {}, onOpenPlaylist = {}, onOpenAlbum = {}, onOpenArtist = {},
                )
            }
        }
        compose.onNodeWithTag("search-results").performTouchInput { swipeUp() }
        compose.waitForIdle()
        val songs = search.active
        val index = songs.scroll.firstVisibleItemIndex
        val offset = songs.scroll.firstVisibleItemScrollOffset
        val tabTop = compose.onNodeWithText("歌曲").fetchSemanticsNode().boundsInRoot.top
        compose.onNodeWithText("专辑").performClick()
        compose.onNodeWithText("没有搜索到专辑").assertIsDisplayed()
        compose.onNodeWithText("歌曲").performClick()
        compose.runOnIdle {
            assertEquals(index, songs.scroll.firstVisibleItemIndex)
            assertEquals(offset, songs.scroll.firstVisibleItemScrollOffset)
            assertEquals(2, requests)
        }
        assertEquals(tabTop, compose.onNodeWithText("歌曲").fetchSemanticsNode().boundsInRoot.top, 0.01f)
        compose.onNodeWithText("专辑").performClick()
        compose.onNodeWithText("没有搜索到专辑").assertIsDisplayed()
        compose.runOnIdle { assertEquals(2, requests) }
        compose.onNodeWithContentDescription("刷新当前分类").performClick()
        compose.runOnIdle { assertEquals(3, requests) }
        compose.onNode(hasSetTextAction()).performTextInput(" draft only")
        compose.runOnIdle {
            assertEquals("test", search.submitted)
            assertEquals(3, requests)
        }
    }
}
