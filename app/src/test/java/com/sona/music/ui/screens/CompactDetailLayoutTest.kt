// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 lrm-com

package com.sona.music.ui.screens

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.dp
import com.sona.music.model.Playlist
import com.sona.music.model.PlaylistKind
import com.sona.music.model.Song
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [30, 31, 36])
class CompactDetailLayoutTest {
    @get:Rule val compose = createComposeRule()
    private val songs = List(60) { Song("$it", "歌曲 $it", "艺术家", "专辑", "3:00", 0) }

    @Test fun artistSearchIsOnDemandAndClosingItClearsTheFilterWithoutPinningAnotherRow() {
        val query = mutableStateOf("")
        compose.setContent {
            MaterialTheme { Box(Modifier.size(360.dp, 700.dp)) {
                SongCollectionScreen(SongCollectionKind.ARTIST, songs.first(), songs, false, null,
                    searchQuery = query.value, onSearchQueryChange = { query.value = it },
                    onBack = {}, onPlaySong = {}, onMoreSong = {}, onPlayAll = {})
            } }
        }
        compose.onAllNodes(hasSetTextAction()).assertCountEquals(0)
        compose.onNodeWithContentDescription("页内搜索").performClick()
        compose.onNodeWithTag("detail-search-input").performTextInput("保留关键词")
        compose.onNodeWithContentDescription("收起页内搜索").performClick()
        compose.onAllNodes(hasSetTextAction()).assertCountEquals(0)
        // 定稿 plan item 2：收起页内搜索必须清空 query（与 PlaylistDetailScreen 对齐），
        // 否则关闭的搜索壳背后留着隐藏过滤。
        compose.runOnIdle { assertEquals("", query.value) }
        repeat(3) { compose.onNodeWithTag("detail-list").performTouchInput { swipeUp() } }
        val bar = compose.onNodeWithTag("detail-top-bar").fetchSemanticsNode().boundsInRoot
        val body = compose.onNodeWithTag("detail-list").fetchSemanticsNode().boundsInRoot
        val categoryHeight = with(compose.density) { 48.dp.toPx() }
        assertEquals("Only the category row remains between title and list", categoryHeight, body.top - bar.bottom, 2f)
        compose.onNodeWithContentDescription("页内搜索").performClick()
        // 空 query 时 trailing 清除钮不渲染（DetailSearchPage: if (query.isNotEmpty())），
        // 比直接读文本更贴近产品行为，也避开此 Compose 版本缺失的 hasEditableText。
        compose.onNodeWithContentDescription("清除页内搜索").assertDoesNotExist()
    }

    @Test fun artistIntroductionIsSharedAboveBothTabs() {
        val tab = mutableStateOf(CollectionTab.SONGS)
        compose.setContent {
            MaterialTheme { Box(Modifier.size(360.dp, 700.dp)) {
                SongCollectionScreen(SongCollectionKind.ARTIST, songs.first(), songs, false, null,
                    tab = tab.value, onTabChange = { tab.value = it }, artistIntro = "艺术家介绍内容",
                    onBack = {}, onPlaySong = {}, onMoreSong = {}, onPlayAll = {})
            } }
        }
        val intro = compose.onNodeWithText("艺术家简介").assertExists().fetchSemanticsNode().boundsInRoot
        val tabs = compose.onNodeWithText("歌曲").fetchSemanticsNode().boundsInRoot
        assertTrue("Artist introduction should precede the tabs", intro.bottom <= tabs.top)
        compose.runOnIdle { tab.value = CollectionTab.ALBUMS }
        compose.onNodeWithText("艺术家简介").assertExists()
        val albumIntro = compose.onNodeWithText("艺术家简介").fetchSemanticsNode().boundsInRoot
        assertEquals(intro, albumIntro)
    }

    @Test fun artistAlbumGridUsesTwoColumnsOnPhone() {
        val albums = (0..1).map { songs[it].copy(title = "专辑封面 $it") }
        compose.setContent {
            MaterialTheme { Box(Modifier.size(360.dp, 700.dp)) {
                SongCollectionScreen(SongCollectionKind.ARTIST, songs.first(), songs, false, null,
                    tab = CollectionTab.ALBUMS, albums = albums, albumView = AlbumView.GRID,
                    onBack = {}, onPlaySong = {}, onMoreSong = {}, onPlayAll = {})
            } }
        }
        val first = compose.onNodeWithText("专辑封面 0").assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        val second = compose.onNodeWithText("专辑封面 1").assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        assertEquals(first.top, second.top, 2f)
        assertTrue(second.left > first.left)
        assertEquals(1, albumGridColumnCount(240f))
        assertEquals(2, albumGridColumnCount(320f))
        assertTrue(albumGridColumnCount(800f) > 2)
    }

    @Test fun expandedBiographyIsMeasuredAtItsFullHeight() {
        val intro = (1..80).joinToString("\n") { "第 $it 段艺术家完整介绍内容。" }
        compose.setContent {
            MaterialTheme { Box(Modifier.size(360.dp, 700.dp)) {
                SongCollectionScreen(SongCollectionKind.ARTIST, songs.first(), songs, false, null,
                    artistIntro = intro, onBack = {}, onPlaySong = {}, onMoreSong = {}, onPlayAll = {})
            } }
        }
        compose.onNodeWithText("展开").performClick()
        val layouts = mutableListOf<androidx.compose.ui.text.TextLayoutResult>()
        compose.onNodeWithText(intro).performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.GetTextLayoutResult) { it(layouts) }
        assertTrue(layouts.isNotEmpty())
        assertFalse("Expanded biography must not be height-ellipsized", layouts.single().hasVisualOverflow)
        assertTrue("All lines must be laid out", layouts.single().lineCount >= 80)
    }

    @Test fun playlistCollectionUpdatesInPlaceAndHasNoCollapsedStar() {
        val collected = mutableStateOf(false)
        var writes = 0
        compose.setContent {
            MaterialTheme { Box(Modifier.size(360.dp, 700.dp)) {
                PlaylistDetailScreen(Playlist("public", "歌单", "", 60, PlaylistKind.CREATED, 0), songs,
                    false, null, sortLabel = "添加时间", onRetry = {}, onBack = {}, onPlaySong = {}, onMoreSong = {},
                    onPlayAll = {}, onOpenSort = {}, collectionVisible = true, collected = collected.value,
                    onCollection = { collected.value = !collected.value; writes++ })
            } }
        }
        // 收藏操作只在封面显示。
        compose.onNodeWithContentDescription("收藏歌单").performClick()
        compose.onNodeWithContentDescription("已收藏").assertIsDisplayed()
        repeat(3) { compose.onNodeWithTag("detail-list").performTouchInput { swipeUp() } }
        val bar = compose.onNodeWithTag("detail-top-bar").fetchSemanticsNode().boundsInRoot
        val body = compose.onNodeWithTag("detail-list").fetchSemanticsNode().boundsInRoot
        assertEquals("No pinned search/column row", bar.bottom, body.top, 2f)
        compose.onNodeWithContentDescription("已收藏").assertDoesNotExist()
        compose.runOnIdle { assertEquals(1, writes); assertTrue(collected.value) }
    }
}
