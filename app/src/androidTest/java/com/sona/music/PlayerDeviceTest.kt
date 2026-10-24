package com.sona.music

import android.view.View
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.sona.music.data.SonaSettings
import com.sona.music.model.LyricLine
import com.sona.music.model.Song
import com.sona.music.ui.components.DetailArtworkTheme
import com.sona.music.ui.components.LocalDetailArtwork
import com.sona.music.ui.components.PlayerSheetOverlay
import com.sona.music.ui.screens.PlayerScreen
import com.sona.music.ui.state.PlayerSheetState
import com.sona.music.ui.state.rememberPlayerSheetState
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.RuleChain
import org.junit.runner.RunWith

/** Production player + production overlay on an actual Android Activity, with offline media. */
@RunWith(AndroidJUnit4::class)
class PlayerDeviceTest {
    private val compose = createAndroidComposeRule<ComponentActivity>()
    @get:Rule val rules: RuleChain = RuleChain.outerRule(compose).around(DeviceFailureCapture())

    private class Fixture {
        lateinit var sheet: PlayerSheetState
        lateinit var view: View
        val underlying = LazyListState(20, 17)
        var settings by mutableStateOf(SonaSettings(keepScreenOn = true, lyricBlur = false))
        var playing by mutableStateOf(true)
        var position by mutableLongStateOf(30_000L)
        var ready by mutableStateOf(false)
        var toggles = 0
        var seeks = 0
        var underlyingClicks = 0
    }

    private fun mount(compact: Boolean = false): Fixture {
        configureDeviceWindow(compose.activity)
        val fixture = Fixture()
        if (compact) fixture.settings = fixture.settings.copy(lyricFontSize = 40, lyricCentered = true)
        val song = Song("device-track", "界面回归曲目", "测试艺人", "本地测试专辑", "3:00", 0,
            artworkUrl = deviceTestCover())
        val lyrics = List(80) { LyricLine(it * 3_000L, "第 $it 行，长句歌词自然换行", "Translation $it", "Romanization $it") }
        compose.setContent {
            val density = LocalDensity.current
            val scale = if (compact) Density(density.density, fontScale = 1.8f) else density
            CompositionLocalProvider(LocalDensity provides scale) {
                // Preload the same real cover pipeline before opening, so captures are not placeholders.
                DetailArtworkTheme(song.artworkUrl) {
                    val ready = LocalDetailArtwork.current.image != null
                    SideEffect { fixture.ready = ready }
                    MaterialTheme(colorScheme = darkColorScheme()) {
                        Box(Modifier.fillMaxSize().background(Color(0xFF1D2028)), contentAlignment = Alignment.TopCenter) {
                            var height by remember { mutableFloatStateOf(1f) }
                            val bounds = if (compact) Modifier.size(320.dp, 568.dp) else Modifier.fillMaxSize()
                            fixture.sheet = rememberPlayerSheetState(height, density.density)
                            fixture.view = LocalView.current
                            Box(bounds.onSizeChanged { height = it.height.toFloat() }.testTag("device-root")) {
                                Column(Modifier.fillMaxSize().then(
                                    if (fixture.sheet.visible) Modifier.clearAndSetSemantics { } else Modifier,
                                ).statusBarsPadding().navigationBarsPadding()) {
                                    LazyColumn(state = fixture.underlying, modifier = Modifier.weight(1f)) {
                                        items(100) { index ->
                                            Text("Underlying row $index", Modifier.fillMaxWidth().height(48.dp)
                                                .clickable { fixture.underlyingClicks++ })
                                        }
                                    }
                                    TextButton(onClick = fixture.sheet::open, modifier = Modifier.fillMaxWidth()) { Text("Open player") }
                                }
                                if (fixture.sheet.visible) {
                                    PlayerSheetOverlay(offsetPx = { fixture.sheet.offsetPx }) {
                                        PlayerScreen(
                                            song = song, isPlaying = fixture.playing, positionMs = fixture.position,
                                            durationMs = 180_000L, lyrics = lyrics, lyricsLoading = false, lyricsError = null,
                                            playbackSourceLabel = "离线界面测试", settings = fixture.settings, audioInfo = null,
                                            sleepTimerRemainingMs = null, sleepTimerTotalMs = null,
                                            sleepWaitingForTrackEnd = false, sleepFinishCurrent = false,
                                            onUpdateSettings = { fixture.settings = it(fixture.settings) },
                                            onTogglePlaying = { fixture.toggles++; fixture.playing = !fixture.playing },
                                            onSeek = { fixture.seeks++; fixture.position = it }, onPrevious = {}, onNext = {},
                                            onClose = fixture.sheet::close, onQueue = {}, onCyclePlaybackMode = {},
                                            onSelectAudioQuality = {}, onSelectAudioEffect = {}, onOpenArtist = {},
                                            onOpenArtistName = {}, onOpenAlbum = {}, onStartSleepTimer = { _, _ -> },
                                            onCancelSleepTimer = {}, onOpenSongActions = {}, foreground = !fixture.sheet.closing,
                                            sheetOffset = { fixture.sheet.offsetPx }, onSheetDrag = fixture.sheet::dragBy,
                                            onSheetDragEnd = fixture.sheet::finishDismissDrag,
                                            onSheetDragCancel = fixture.sheet::cancelDrag,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        compose.waitUntil(15_000) { fixture.ready }
        compose.onNodeWithText("Open player").performClick()
        compose.waitForIdle()
        compose.runOnIdle { assertTrue(fixture.sheet.visible); assertEquals(0f, fixture.sheet.offsetPx, 0.5f) }
        return fixture
    }

    @Test fun followsFingerThenDismissesWithoutPausingOrMovingUnderlyingPage() {
        val fixture = mount()
        val index = fixture.underlying.firstVisibleItemIndex
        val offset = fixture.underlying.firstVisibleItemScrollOffset
        captureDeviceScreen("player-cover")
        val drag = compose.onNodeWithTag("device-root").fetchSemanticsNode().boundsInRoot.height * 0.34f
        val header = compose.onNodeWithTag("player-header")
        header.performTouchInput {
            down(Offset(width * 0.7f, height * 0.65f))
            moveBy(Offset(0f, drag), delayMillis = 300)
        }
        compose.runOnIdle {
            assertTrue("Sheet must follow before finger-up", fixture.sheet.offsetPx > drag * 0.65f)
            assertTrue(fixture.sheet.visible)
            assertTrue(fixture.playing)
        }
        captureDeviceScreen("player-dragging")
        header.performTouchInput { up() }
        compose.waitForIdle()
        compose.runOnIdle {
            assertFalse(fixture.sheet.visible)
            assertTrue(fixture.playing)
            assertEquals(0, fixture.toggles)
            assertEquals(index, fixture.underlying.firstVisibleItemIndex)
            assertEquals(offset, fixture.underlying.firstVisibleItemScrollOffset)
            assertFalse(fixture.view.keepScreenOn)
        }
    }

    @Test fun shortDragReboundsAndRevealedGapDoesNotPassInputThrough() {
        val fixture = mount()
        val small = with(compose.density) { 40.dp.toPx() }
        val header = compose.onNodeWithTag("player-header")
        header.performTouchInput {
            down(Offset(width * 0.7f, height * 0.65f))
            moveBy(Offset(0f, small), delayMillis = 400)
            advanceEventTime(250)
            up()
        }
        compose.runOnIdle { assertTrue(fixture.sheet.visible); assertEquals(0f, fixture.sheet.offsetPx, 0.5f) }
        val gap = with(compose.density) { 140.dp.toPx() }
        compose.runOnIdle { fixture.sheet.dragBy(gap) }
        compose.onNodeWithTag("device-root").performTouchInput {
            click(Offset(width * 0.4f, gap * 0.6f))
        }
        compose.runOnIdle {
            assertEquals("Taps through the gap must not select an underlying row", 0, fixture.underlyingClicks)
            fixture.sheet.cancelDrag()
        }
        compose.runOnIdle { assertTrue(fixture.sheet.visible); assertEquals(0f, fixture.sheet.offsetPx, 0.5f) }
    }

    @Test fun pausedPlayerKeepsScreenOnOnlyWhileResumedAndVisible() {
        val fixture = mount()
        compose.onNodeWithContentDescription("暂停").performClick()
        compose.runOnIdle { assertFalse(fixture.playing); assertTrue(fixture.view.keepScreenOn) }
        compose.activityRule.scenario.moveToState(Lifecycle.State.CREATED)
        InstrumentationRegistry.getInstrumentation().runOnMainSync { assertFalse(fixture.view.keepScreenOn) }
        compose.activityRule.scenario.moveToState(Lifecycle.State.RESUMED)
        compose.runOnIdle { assertTrue(fixture.view.keepScreenOn) }
        compose.onNodeWithTag("player-pager").performTouchInput { swipeRight() }
        compose.onNodeWithText("保持亮屏").assertIsDisplayed().performClick()
        compose.runOnIdle { assertFalse(fixture.settings.keepScreenOn); assertFalse(fixture.view.keepScreenOn) }
        compose.onNodeWithText("保持亮屏").performClick()
        compose.runOnIdle { assertTrue(fixture.view.keepScreenOn) }
        captureDeviceScreen("player-info-glass")
        compose.onNodeWithContentDescription("收起播放页").performClick()
        compose.runOnIdle { assertFalse(fixture.sheet.visible); assertFalse(fixture.view.keepScreenOn) }
    }

    @Test fun nativeSeekPagerAndSettingsSheetDoNotDismissPlayer() {
        val fixture = mount()
        val slider = compose.onNode(SemanticsMatcher.keyIsDefined(SemanticsProperties.ProgressBarRangeInfo))
        slider.performSemanticsAction(SemanticsActions.SetProgress) { it(0.75f) }
        compose.runOnIdle { assertEquals(135_000L, fixture.position); assertEquals(1, fixture.seeks) }
        slider.performTouchInput { swipe(center, Offset(width * 0.9f, centerY), 400) }
        compose.runOnIdle {
            assertTrue(fixture.position > 150_000L)
            assertTrue(fixture.sheet.visible)
            assertEquals(0f, fixture.sheet.offsetPx, 0.5f)
        }
        compose.onNodeWithTag("player-pager").performTouchInput { swipeRight() }
        compose.onNodeWithText("保持亮屏").assertIsDisplayed()
        compose.onNodeWithContentDescription("偏好音质").performClick()
        compose.onNodeWithText("偏好音质").assertIsDisplayed()
        captureDeviceScreen("player-quality-sheet")
        compose.runOnIdle { assertTrue(fixture.sheet.visible); assertEquals(0f, fixture.sheet.offsetPx, 0.5f) }
        // The real modal BackHandler must close its own sheet, not the player below it.
        // Use the test automation channel, not app-UID Instrumentation key injection.
        // The latter can throw INJECT_EVENTS for dialog windows on API 31. Still inject
        // a real Back key and assert the actual modal BackHandler, never call onDismiss.
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val automation = instrumentation.uiAutomation
        compose.waitUntil(5_000) {
            val root = automation.rootInActiveWindow
            val inApp = root?.packageName?.toString() == instrumentation.targetContext.packageName
            root?.recycle()
            inApp
        }
        val down = android.os.SystemClock.uptimeMillis()
        for (action in listOf(android.view.KeyEvent.ACTION_DOWN, android.view.KeyEvent.ACTION_UP)) {
            val event = android.view.KeyEvent(down, android.os.SystemClock.uptimeMillis(), action,
                android.view.KeyEvent.KEYCODE_BACK, 0, 0, android.view.KeyCharacterMap.VIRTUAL_KEYBOARD, 0,
                android.view.KeyEvent.FLAG_FROM_SYSTEM, android.view.InputDevice.SOURCE_KEYBOARD)
            assertTrue("Back key must be injected into the focused app window", automation.injectInputEvent(event, true))
        }
        compose.waitForIdle()
        compose.onNodeWithText("偏好音质").assertDoesNotExist()
        compose.runOnIdle { assertTrue(fixture.sheet.visible); assertEquals(0, fixture.toggles) }
    }

    @Test fun compactLargeFontLyricsStayAboveControlsInNormalAndImmersiveModes() {
        val fixture = mount(compact = true)
        compose.onNodeWithTag("player-pager").performTouchInput { swipeLeft() }
        fun assertBounds() {
            val source = compose.onNodeWithText("歌词 · 酷狗").assertIsDisplayed().fetchSemanticsNode().boundsInRoot
            val controls = compose.onNodeWithTag("player-controls").fetchSemanticsNode().boundsInRoot
            val pager = compose.onNodeWithTag("player-pager").fetchSemanticsNode().boundsInRoot
            assertTrue("Source must fit in measured lyric viewport", source.top >= pager.top && source.bottom <= pager.bottom + 1f)
            assertTrue("Source must be above controls", source.bottom <= controls.top + 1f)
            assertTrue(source.height >= with(compose.density) { 48.dp.toPx() } - 1f)
            compose.onNodeWithContentDescription("翻译歌词").assertIsDisplayed()
            compose.onNodeWithText("音").assertIsDisplayed()
        }
        assertBounds()
        captureDeviceScreen("lyrics-compact-large-font")
        compose.runOnIdle { fixture.settings = fixture.settings.copy(immersivePlayer = true) }
        assertBounds()
        captureDeviceScreen("lyrics-compact-immersive")
        compose.onNodeWithContentDescription("下滑或点按收起播放页").assertIsDisplayed().performClick()
        compose.runOnIdle { assertFalse(fixture.sheet.visible); assertEquals(0, fixture.toggles) }
    }
}
