// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 lrm-com

package com.sona.music.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.*
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.sona.music.model.Song
import com.sona.music.model.SongArtist
import com.sona.music.data.ArtistSongSort
import com.sona.music.ui.components.*
import com.sona.music.ui.state.*
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [30, 31, 36])
class SelectionAndArtistSheetTest {
    @get:Rule val compose = createComposeRule()
    private val songs = List(3) { Song("$it", "很长的歌曲名称需要完整阅读而不是播放 $it", "艺人", "专辑", "3:00", 0, mixSongId = it + 1L) }

    @Test fun songLongPressEntersSelectionAndSelectionClicksNeverPlay() {
        val selection = SongSelectionState()
        var plays = 0
        var submitted = emptyList<Song>()
        compose.setContent { MaterialTheme {
            CompositionLocalProvider(LocalSongSelection provides SongSelectionContext(selection, songs, { submitted = it })) {
                Column(Modifier.width(320.dp)) {
                    if (selection.active) SongSelectionToolbar() else TextButton(onClick = { selection.start() }) { Text("选择歌曲") }
                    songs.forEach { song -> SongRow(song, { plays++ }) }
                }
            }
        } }
        compose.onNodeWithText(songs[0].title).performTouchInput { longClick() }
        compose.runOnIdle { assertEquals(0, plays); assertTrue(selection.active); assertEquals(1, selection.count) }
        compose.onNodeWithTag("song-selection-badge", useUnmergedTree = true).assertExists()
        compose.onNodeWithText(songs[1].title).performClick()
        compose.runOnIdle { assertEquals(2, selection.count); assertEquals(0, plays) }
        compose.onNodeWithContentDescription("选择操作").performClick()
        compose.onNodeWithText("全选已加载").performClick()
        compose.onNodeWithContentDescription("批量添加到歌单").performClick()
        compose.runOnIdle { assertEquals(3, submitted.size); assertEquals(0, plays) }
    }

    @Test fun albumTrackNumberReplacesArtwork() {
        compose.setContent { MaterialTheme {
            SongRow(songs.first(), onClick = {}, showIndex = 3, auxio = true, numberInsteadOfArtwork = true)
        } }
        compose.onNodeWithTag("song-track-number", useUnmergedTree = true).assertExists()
        compose.onNodeWithTag("song-row-artwork", useUnmergedTree = true).assertDoesNotExist()
        compose.onNodeWithText("3").assertIsDisplayed()
    }

    @Test fun thirtyArtistsAtLargeFontCanScrollToAndSelectTheLastIdentity() {
        val artists = List(30) { SongArtist(it + 1L, "艺术家 ${it + 1}") }
        var selected = 0L
        compose.setContent { MaterialTheme {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, 1.8f)) {
                Box(Modifier.size(360.dp, 540.dp)) {
                    ArtistChoiceSheet(songs.first().copy(artists = artists), { selected = it.id }, {})
                }
            }
        } }
        compose.onNodeWithTag("artist-choice-list").performScrollToNode(hasText("艺术家 30"))
        compose.onNodeWithText("艺术家 30").assertIsDisplayed().performClick()
        compose.onNodeWithText("取消").assertIsDisplayed()
        compose.runOnIdle { assertEquals(30L, selected) }
    }

    @Test fun newArtistDefaultsHotAndIntroductionIsNotAnExtraPinnedToolbar() {
        assertEquals(ArtistSongSort.HOT, PageEntry(OverlayScreen.ARTIST).artistSort)
        compose.setContent { MaterialTheme { Box(Modifier.size(360.dp, 700.dp)) {
            SongCollectionScreen(SongCollectionKind.ARTIST, songs.first(), songs, false, null,
                artistIntro = "<p>这是真实艺人简介</p>", onBack = {}, onPlaySong = {}, onMoreSong = {}, onPlayAll = {})
        } } }
        compose.onNodeWithText("这是真实艺人简介").assertIsDisplayed()
        // The sort entry moved to the bottom tools pill (PageToolsFab), covered by SongSelectionToolsFabTest.
    }
}
