// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 lrm-com

package com.sona.music

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.sona.music.model.Song
import com.sona.music.ui.screens.*
import com.sona.music.ui.state.OverlayScreen
import com.sona.music.ui.state.PageBackStack
import com.sona.music.ui.state.PageEntry
import com.sona.music.ui.theme.SonaTypography
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.RuleChain
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ArtistReturnDeviceTest {
    private val compose = createAndroidComposeRule<ComponentActivity>()
    @get:Rule val rules: RuleChain = RuleChain.outerRule(compose).around(DeviceFailureCapture())

    private data class Anchor(val title: String, val top: Float)

    private fun visibleAnchor(prefix: String): Anchor {
        val bounds = compose.onNodeWithTag("detail-list").fetchSemanticsNode().boundsInRoot
        val pattern = Regex("$prefix \\d{3}")
        val nodes = compose.onAllNodes(SemanticsMatcher("numbered $prefix") { node ->
            node.config.getOrNull(SemanticsProperties.Text)?.any { pattern.matches(it.text) } == true
        }, useUnmergedTree = true).fetchSemanticsNodes()
        val first = nodes.filter {
            val rect = it.boundsInRoot
            rect.top >= bounds.top + 1f && rect.bottom <= bounds.bottom - 1f && rect.height > 0f
        }.minWithOrNull(compareBy({ it.boundsInRoot.top }, { it.boundsInRoot.left }))
        assertNotNull("A complete $prefix row must be visible in $bounds", first)
        val title = first!!.config[SemanticsProperties.Text].first { pattern.matches(it.text) }.text
        return Anchor(title, first.boundsInRoot.top)
    }

    private fun assertAnchor(anchor: Anchor) {
        val restored = compose.onNodeWithText(anchor.title, useUnmergedTree = true).assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        assertEquals("Restored row must keep its pixel offset", anchor.top, restored.top, 1f)
    }

    private fun tab(label: String) = compose.onNode(hasText(label) and hasClickAction())

    @Test fun actualArtistScreenRetainsThreeScrollModesAndSharedHeaderAcrossAlbumNavigation() {
        configureDeviceWindow(compose.activity)
        val cover = deviceTestCover()
        val seed = Song("artist-seed", "界面回归曲目", "测试歌手", "测试专辑", "3:00", 0, artworkUrl = cover)
        val tracks = List(120) { seed.copy(id = "song-$it", title = "歌曲 %03d".format(it)) }
        // Album endpoints map the album name to both title and album. Don't accidentally
        // reuse the seed track title for every card, then search for nonexistent labels.
        val albums = List(60) { seed.copy(id = "album-$it", albumId = it + 1L,
            title = "专辑 %03d".format(it), album = "专辑 %03d".format(it)) }
        val artist = PageEntry(OverlayScreen.ARTIST, seedSong = seed)
        // 产品默认已是平铺行列表；本测试的锚点顺序仍按“先网格、后行列表”编排。
        artist.albumView = AlbumView.GRID
        val navigation = PageBackStack().apply { push(artist) }
        val requests = mutableMapOf<Long, Int>()
        compose.setContent {
            val holder = rememberSaveableStateHolder()
            val page = navigation.current
            LaunchedEffect(page.id, page.songs.revision, page.albums.revision) {
                page.songs.load {
                    requests[page.id] = (requests[page.id] ?: 0) + 1
                    tracks
                }
                if (page.screen == OverlayScreen.ARTIST) page.albums.load {
                    requests[page.id] = (requests[page.id] ?: 0) + 1
                    albums
                }
            }
            MaterialTheme(colorScheme = darkColorScheme(), typography = SonaTypography) {
                Box(Modifier.fillMaxSize()) {
                    holder.SaveableStateProvider(page.id) {
                        SongCollectionScreen(
                            kind = if (page.screen == OverlayScreen.ARTIST) SongCollectionKind.ARTIST else SongCollectionKind.ALBUM,
                            seedSong = page.seedSong!!, songs = page.songs.snapshot.data.orEmpty(),
                            isLoading = page.songs.snapshot.initialLoading, error = page.songs.snapshot.error,
                            tab = page.collectionTab, onTabChange = { page.collectionTab = it },
                            albums = page.albums.snapshot.data.orEmpty(), albumCount = albums.size,
                            albumView = page.albumView, onAlbumViewChange = { page.albumView = it },
                            headerArtworkUrl = cover, onBack = navigation::back,
                            onOpenAlbum = { navigation.push(PageEntry(OverlayScreen.ALBUM, seedSong = it)) },
                            onPlaySong = {}, onMoreSong = {}, onPlayAll = {},
                        )
                    }
                }
            }
        }
        repeat(4) { compose.onNodeWithTag("detail-list").performTouchInput { swipeUp(durationMillis = 500) } }
        val songAnchor = visibleAnchor("歌曲")
        val tabTop = tab("歌曲").fetchSemanticsNode().boundsInRoot.top
        tab("专辑").performClick()
        assertEquals(tabTop, tab("歌曲").fetchSemanticsNode().boundsInRoot.top, 1f)
        compose.onNodeWithTag("detail-list").performTouchInput { swipeUp(durationMillis = 500) }
        val gridAnchor = visibleAnchor("专辑")
        // 视图切换钮已按定稿移入 SonaApp 的 PageToolsFab；本测试只挂 SongCollectionScreen，
        // 因此直接驱动 albumView 状态（与 FAB 的 onExtra 写入同一状态）。
        compose.runOnIdle { artist.albumView = AlbumView.LIST }
        compose.onNodeWithTag("detail-list").performTouchInput { swipeUp(durationMillis = 500) }
        val rowAnchor = visibleAnchor("专辑")
        compose.runOnIdle { artist.albumView = AlbumView.GRID }
        assertAnchor(gridAnchor)
        val artistRequests = requests[artist.id]
        captureDeviceScreen("artist-album-grid")
        compose.onNodeWithText(gridAnchor.title).performClick()
        compose.onNodeWithContentDescription("返回").assertIsDisplayed().performClick()
        compose.runOnIdle {
            assertSame(artist, navigation.current)
            assertEquals(CollectionTab.ALBUMS, artist.collectionTab)
            assertEquals(AlbumView.GRID, artist.albumView)
            assertEquals(artistRequests, requests[artist.id])
            assertTrue(artist.songs.snapshot.complete)
        }
        assertAnchor(gridAnchor)
        assertEquals(tabTop, tab("歌曲").fetchSemanticsNode().boundsInRoot.top, 1f)
        compose.runOnIdle { artist.albumView = AlbumView.LIST }
        assertAnchor(rowAnchor)
        tab("歌曲").performClick()
        assertAnchor(songAnchor)
        captureDeviceScreen("artist-returned-song-position")
    }
}
