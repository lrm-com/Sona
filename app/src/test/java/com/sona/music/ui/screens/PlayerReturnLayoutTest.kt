package com.sona.music.ui.screens

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.dp
import com.sona.music.data.SonaSettings
import com.sona.music.model.Song
import com.sona.music.ui.state.*
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Production PlayerScreen/state, offline callbacks; not a live MainActivity/network test. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [30, 31, 36])
class PlayerReturnLayoutTest {
    @get:Rule val compose = createComposeRule()

    @Test fun albumAndNestedArtistBackRestoreInfoTabScrollWithoutPlaybackCalls() {
        val song = Song("one", "返回状态测试", "测试歌手", "返回的专辑", "3:00", 0,
            albumId = 7, releaseDate = "2026", albumDescription = "专辑简介。".repeat(100))
        val stack = PageBackStack()
        val parent = stack.current
        parent.filter = "underlying filter"
        lateinit var ui: PlayerUiState
        lateinit var sheet: PlayerSheetState
        lateinit var scope: CoroutineScope
        var playbackCalls = 0
        compose.setContent {
            ui = rememberPlayerUiState()
            sheet = rememberPlayerSheetState(700f, 1f)
            scope = rememberCoroutineScope()
            MaterialTheme {
                Box(Modifier.size(360.dp, 640.dp)) {
                    if (sheet.visible) {
                        PlayerScreen(
                            uiState = ui, song = song, isPlaying = false,
                            positionMs = 10_000, durationMs = 180_000, lyrics = emptyList(),
                            lyricsLoading = false, lyricsError = null, playbackSourceLabel = "offline",
                            settings = SonaSettings(wavyProgress = false), audioInfo = null,
                            sleepTimerRemainingMs = null, sleepTimerTotalMs = null,
                            sleepWaitingForTrackEnd = false, sleepFinishCurrent = false,
                            onUpdateSettings = {}, onTogglePlaying = { playbackCalls++ },
                            onSeek = { playbackCalls++ }, onPrevious = { playbackCalls++ }, onNext = { playbackCalls++ },
                            onClose = { sheet.hideImmediately() }, onQueue = {}, onCyclePlaybackMode = {},
                            onSelectAudioQuality = {}, onSelectAudioEffect = {}, onOpenArtist = {}, onOpenArtistName = {},
                            onOpenAlbum = {
                                stack.push(PageEntry(OverlayScreen.ALBUM, seedSong = song, returnToPlayer = sheet.visible))
                                sheet.hideImmediately()
                            },
                            onStartSleepTimer = { _, _ -> }, onCancelSleepTimer = {}, onOpenSongActions = {},
                        )
                    } else {
                        Column {
                            Text(stack.current.screen.name)
                            TextButton(onClick = { stack.push(PageEntry(OverlayScreen.ARTIST, seedSong = song)) }) { Text("nested artist") }
                            TextButton(onClick = { if (stack.back()) sheet.open() }) { Text("back") }
                        }
                    }
                }
            }
        }
        compose.runOnIdle {
            sheet.open()
            scope.launch { ui.pager.scrollToPage(0) }
        }
        compose.waitForIdle()
        // Bring the real album action into the viewport before injecting a physical tap.
        // A fixed 80px scroll leaves this card off-screen on the small Robolectric display.
        val albumAction = compose.onNodeWithText(song.album).performScrollTo().assertIsDisplayed()
        val albumBounds = albumAction.fetchSemanticsNode().boundsInRoot
        var offset = 0
        compose.runOnIdle { offset = ui.infoScroll.value; assertTrue(offset > 0) }
        albumAction.performClick()
        compose.onNodeWithText("ALBUM").assertIsDisplayed()
        compose.onNodeWithText("nested artist").performClick()
        compose.onNodeWithText("back").performClick()
        compose.runOnIdle { assertFalse(sheet.visible); assertEquals(OverlayScreen.ALBUM, stack.current.screen) }
        compose.onNodeWithText("back").performClick()
        val returnedBounds = compose.onNodeWithText(song.album).assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        assertEquals(albumBounds.top, returnedBounds.top, 1f)
        compose.runOnIdle {
            assertTrue(sheet.visible)
            assertEquals(0, ui.pager.currentPage)
            assertEquals(offset, ui.infoScroll.value)
            assertSame(parent, stack.current)
            assertEquals("underlying filter", stack.current.filter)
            assertEquals(0, playbackCalls)
        }
    }
}
