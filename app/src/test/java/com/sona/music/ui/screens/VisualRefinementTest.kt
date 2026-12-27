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
import com.sona.music.data.SonaSettings
import com.sona.music.model.LyricLine
import com.sona.music.model.Song
import com.sona.music.ui.components.QueueSheet
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [30, 31, 36])
class VisualRefinementTest {
    @get:Rule val compose = createComposeRule()
    private val song = Song("track", "列表中的歌曲", "测试歌手", "不应出现在歌曲列的专辑", "3:00", 0)

    @Test fun artistSongsRemoveAlbumColumnButKeepTheAlbumTabAndItsItems() {
        val tab = mutableStateOf(CollectionTab.SONGS)
        val album = song.copy(id = "album", title = "保留的专辑入口", album = "保留的专辑入口")
        compose.setContent {
            MaterialTheme {
                Box(Modifier.size(360.dp, 700.dp)) {
                    SongCollectionScreen(
                        kind = SongCollectionKind.ARTIST, seedSong = song,
                        songs = listOf(song), isLoading = false, error = null,
                        tab = tab.value, onTabChange = { tab.value = it },
                        albums = listOf(album), albumCount = 1,
                        onBack = {}, onPlaySong = {}, onMoreSong = {}, onPlayAll = {},
                    )
                }
            }
        }
        compose.onNodeWithText(song.title).assertIsDisplayed()
        compose.onAllNodesWithText(song.album, substring = true, useUnmergedTree = true).assertCountEquals(0)
        // Exactly the tab; there is no second "专辑" column heading in the songs view.
        compose.onAllNodesWithText("专辑", useUnmergedTree = true).assertCountEquals(1)
        compose.onNodeWithText("专辑").performClick()
        compose.onNodeWithText(album.title).assertIsDisplayed()
    }

    @Test fun lyricRowsAreDenserWithoutShrinkingTheirTouchTargets() {
        compose.setContent {
            MaterialTheme {
                Box(Modifier.size(320.dp, 480.dp)) {
                    LyricsPage(
                        settings = SonaSettings(lyricFontSize = 24, lyricBlur = false),
                        lyrics = List(12) { LyricLine(it * 1000L, "第${it + 1}句歌词") },
                        positionMs = 0, isLoading = false, error = null,
                        controlsVisible = true, topInset = 0.dp, bottomInset = 0.dp,
                        onOpenSettings = {}, onUpdateSettings = {}, onSeek = {},
                    )
                }
            }
        }
        val first = compose.onNodeWithText("第1句歌词").fetchSemanticsNode().boundsInRoot
        val second = compose.onNodeWithText("第2句歌词").fetchSemanticsNode().boundsInRoot
        val minimum = with(compose.density) { 48.dp.toPx() }
        val maximumPitch = with(compose.density) { 56.dp.toPx() }
        assertTrue("Lyric click target: $first", first.height >= minimum - 1f)
        assertTrue("Dense row pitch: $first / $second", second.top - first.top <= maximumPitch + 1f)
        assertTrue(second.top >= first.bottom)
        compose.onNodeWithText("歌词 · 酷狗").assertIsDisplayed()
    }

    @Test fun emptyQueueDoesNotClaimThereIsACurrentFirstSong() {
        compose.setContent {
            MaterialTheme {
                QueueSheet(emptyList(), song, false, {}, onSelect = {}, onMove = { _, _ -> },
                    onClear = {}, onDismiss = {})
            }
        }
        compose.onNodeWithText("暂无歌曲").assertIsDisplayed()
        compose.onNodeWithText("当前第 1 首", substring = true).assertDoesNotExist()
    }

    @Test fun duplicateSongsInQueueDoNotUseDuplicateLazyListKeys() {
        compose.setContent {
            MaterialTheme {
                QueueSheet(listOf(song, song.copy(title = "重复曲目")), song, false, {},
                    onSelect = {}, onMove = { _, _ -> }, onClear = {}, onDismiss = {})
            }
        }
        compose.onNodeWithText(song.title).assertIsDisplayed()
        compose.onNodeWithText("重复曲目").assertIsDisplayed()
    }

    @Test fun queueShuffleIsARealAccessibleToggle() {
        val shuffle = mutableStateOf(false)
        var calls = 0
        compose.setContent {
            MaterialTheme {
                QueueSheet(listOf(song), song, shuffle.value, { calls++; shuffle.value = !shuffle.value },
                    onSelect = {}, onMove = { _, _ -> }, onClear = {}, onDismiss = {})
            }
        }
        val toggle = compose.onNodeWithContentDescription("随机播放")
        toggle.assertIsOff().performClick().assertIsOn()
        toggle.performClick().assertIsOff()
        compose.runOnIdle { assertEquals(2, calls) }
    }
}
