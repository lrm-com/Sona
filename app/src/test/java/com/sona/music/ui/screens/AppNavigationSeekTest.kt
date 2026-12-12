package com.sona.music.ui.screens

import android.content.Context
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.core.app.ApplicationProvider
import com.sona.music.data.*
import com.sona.music.model.Song
import com.sona.music.playback.SonaPlaybackService
import com.sona.music.ui.SonaApp
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Real SonaApp wiring; all remote requests are intercepted, never sent to a user account. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [30, 31, 36])
class AppNavigationSeekTest {
    @get:Rule val compose = createComposeRule()
    private fun mount() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val settings = SettingsRepository(context)
        settings.update { it.copy(themeMode = ThemeMode.DARK, onboarded = true) }
        val session = SessionRepository(context, context.getSharedPreferences("test_secrets", Context.MODE_PRIVATE)).also { it.clearSession() }
        val queue = PlaybackQueueRepository(context)
        queue.save(listOf(Song("restored", "冷启动定位测试", "艺人", "专辑", "03:00", 0)), "restored")
        SonaPlaybackService.stop()
        val http = OkHttpClient.Builder().addInterceptor { chain ->
            Response.Builder().request(chain.request()).protocol(Protocol.HTTP_1_1).code(200).message("fixture")
                .body("{\"status\":1,\"data\":[]}".toResponseBody("application/json".toMediaType())).build()
        }.build()
        val client = KugouDirectClient(session, http)
        val offline = OfflineContentRepository(context)
        // 跳过冷启动开屏：本类测的是主界面导航 / 迷你播放条 / 播放页手势，
        // 开屏会先独占 1.25s（此时主界面尚未挂载），不跳过的话首帧找不到任何节点。
        // 开屏本身见 SplashAndOnboardingTest。
        compose.setContent { SonaApp(settings, session, client, queue, offline, showSplash = false) }
    }

    @Test fun restoredSongCanSeekSilentlyBeforeAnyPlayerExistsAndKeepsItAcrossSheetReopen() {
        mount()
        compose.onNodeWithTag("mini-player").assertIsDisplayed()
        compose.onNodeWithText("冷启动定位测试").performClick()
        val slider = compose.onNode(SemanticsMatcher.keyIsDefined(SemanticsProperties.ProgressBarRangeInfo) and
            SemanticsMatcher.keyIsDefined(SemanticsActions.SetProgress))
        slider.assertIsEnabled().performSemanticsAction(SemanticsActions.SetProgress) { it(0.5f) }
        compose.onNodeWithText("01:30").assertIsDisplayed()
        compose.runOnIdle {
            assertFalse(SonaPlaybackService.isPlaying.value)
            assertNull(SonaPlaybackService.timelineSongId.value)
        }
        compose.onNodeWithContentDescription("下滑或点按收起播放页").performClick()
        compose.onNodeWithText("冷启动定位测试").performClick()
        compose.onNodeWithText("01:30").assertIsDisplayed()
        compose.runOnIdle { assertFalse(SonaPlaybackService.isPlaying.value) }
    }

    @Test fun repeatedSwipesFromMiniProgressOpenPlayer() {
        mount()
        repeat(4) {
            compose.onNodeWithTag("mini-progress", useUnmergedTree = true).performTouchInput {
                down(center)
                moveBy(androidx.compose.ui.geometry.Offset(0f, -400f))
                up()
            }
            compose.onNodeWithTag("player-pager").assertIsDisplayed()
            compose.onNodeWithContentDescription("下滑或点按收起播放页").performClick()
            compose.onNodeWithTag("mini-player").assertIsDisplayed()
        }
    }

    @Test fun repeatedRealClicksAndSwipesOpenAndCloseTheVisiblePlayer() {
        mount()
        repeat(8) { iteration ->
            if (iteration % 2 == 0) {
                compose.onNodeWithTag("mini-player").performTouchInput { click(center) }
            } else {
                compose.onNodeWithTag("mini-progress", useUnmergedTree = true).performTouchInput {
                    down(center)
                    moveBy(androidx.compose.ui.geometry.Offset(0f, -500f), delayMillis = 120)
                    up()
                }
            }
            compose.onNodeWithTag("player-pager").assertIsDisplayed()
            val pager = compose.onNodeWithTag("player-pager").fetchSemanticsNode().boundsInRoot
            assertTrue("Player must be on screen on attempt $iteration: $pager", pager.top < 500f)
            compose.onNodeWithContentDescription("下滑或点按收起播放页").performClick()
            compose.onNodeWithTag("mini-player").assertIsDisplayed()
        }
    }

    @Test fun miniPlayerCanInterruptDismissalWithoutWaitingForAnimation() {
        mount()
        compose.onNodeWithTag("mini-player").performTouchInput { click(center) }
        compose.onNodeWithTag("player-pager").assertIsDisplayed()
        compose.mainClock.autoAdvance = false
        compose.onNodeWithContentDescription("下滑或点按收起播放页").performClick()
        // Grab mid-dismiss (the close spring runs ~300ms; 100ms matches the proven
        // sharedCover twin so both interruptions hit the same sheet region).
        compose.mainClock.advanceTimeBy(100)
        // The first mini player remains under the shield; the second is the interrupt target.
        // The sheet renders above the shield mini (z -1), so interruption is the designed
        // grab: a vertical drag from the mini's position is caught by the sheet overlay.
        compose.onAllNodesWithTag("mini-player")[1].assertIsDisplayed().performTouchInput {
            down(center)
            moveBy(androidx.compose.ui.geometry.Offset(0f, -500f), delayMillis = 120)
            up()
        }
        compose.mainClock.advanceTimeBy(2000)
        compose.mainClock.autoAdvance = true
        // Report the exact end state on failure: null = sheet fully closed (dismiss won),
        // large top = sheet stuck near its closed offset (interruption cancelled the
        // animation but never settled it back open).
        val header = runCatching {
            compose.onNodeWithTag("player-header").fetchSemanticsNode().boundsInRoot
        }.getOrNull()
        val pager = runCatching {
            compose.onNodeWithTag("player-pager").fetchSemanticsNode().boundsInRoot
        }.getOrNull()
        assertTrue(
            "Grabbing the mini must cancel the in-flight dismiss and reopen the sheet: " +
                "header=$header pager=$pager",
            header != null && pager != null && header.top < 500f && pager.top < 500f,
        )
        compose.onNodeWithContentDescription("下滑或点按收起播放页").performClick()
        compose.onNodeWithTag("mini-player").assertIsDisplayed()
    }

    @Test fun miniProgressSwipeCanInterruptDismissal() {
        mount()
        compose.onNodeWithTag("mini-player").performTouchInput { click(center) }
        compose.onNodeWithTag("player-pager").assertIsDisplayed()
        compose.mainClock.autoAdvance = false
        compose.onNodeWithContentDescription("下滑或点按收起播放页").performClick()
        compose.mainClock.advanceTimeBy(80)
        compose.onAllNodesWithTag("mini-progress", useUnmergedTree = true)[1].performTouchInput {
            down(center)
            moveBy(androidx.compose.ui.geometry.Offset(0f, -500f), delayMillis = 120)
            up()
        }
        compose.mainClock.advanceTimeBy(2000)
        compose.mainClock.autoAdvance = true
        compose.onNodeWithTag("player-pager").assertIsDisplayed()
    }

    @Test fun sharedCoverRemainsPresentAcrossCloseAndInterruptedReopen() {
        mount()
        compose.onNodeWithTag("mini-player").performTouchInput { click(center) }
        val expanded = compose.onNodeWithTag("shared-player-cover").fetchSemanticsNode().boundsInRoot
        compose.mainClock.autoAdvance = false
        compose.onNodeWithContentDescription("下滑或点按收起播放页").performClick()
        compose.mainClock.advanceTimeBy(100)
        val closing = compose.onNodeWithTag("shared-player-cover").assertExists().fetchSemanticsNode().boundsInRoot
        assertTrue("Cover should move toward the mini player during close: $expanded / $closing", closing.center.y > expanded.center.y)
        compose.onAllNodesWithTag("mini-player")[1].performTouchInput {
            down(center)
            moveBy(androidx.compose.ui.geometry.Offset(0f, -500f), delayMillis = 120)
            up()
        }
        compose.mainClock.advanceTimeBy(80)
        val reopening = compose.onNodeWithTag("shared-player-cover").assertExists().fetchSemanticsNode().boundsInRoot
        assertTrue("Cover should return toward the player after interruption: $closing / $reopening", reopening.center.y < closing.center.y)
        compose.mainClock.advanceTimeBy(2000)
        compose.mainClock.autoAdvance = true
        compose.onNodeWithTag("player-pager").assertIsDisplayed()
    }

    @Test fun aboutIsASeparatePageAndReturnsToSettings() {
        mount()
        compose.onNodeWithContentDescription("我的").performClick()
        compose.onNodeWithContentDescription("设置").performClick()
        compose.onNodeWithTag("settings-list").performScrollToNode(hasText("版本、项目与组件信息", substring = true))
        compose.onNodeWithText("版本、项目与组件信息", substring = true).performClick()
        compose.onNodeWithText("关于 Sona").assertIsDisplayed()
        compose.onNodeWithText("查看项目").performScrollTo().assertIsDisplayed()
        compose.onNodeWithContentDescription("返回").performClick()
        compose.onNodeWithTag("settings-list").assertIsDisplayed()
    }

    @Test fun homeMineTransitionKeepsExactlyOnePersistentMiniPlayer() {
        mount()
        compose.mainClock.autoAdvance = false
        compose.onNodeWithContentDescription("我的").performClick()
        compose.mainClock.advanceTimeBy(80)
        compose.onAllNodesWithTag("mini-player").assertCountEquals(1)
        compose.mainClock.advanceTimeBy(400)
        compose.mainClock.autoAdvance = true
        compose.onNodeWithText("我的").assertIsDisplayed()
        compose.onNodeWithContentDescription("返回").performClick()
        compose.onAllNodesWithTag("mini-player").assertCountEquals(1)
        compose.onNodeWithText("Sona").assertIsDisplayed()
    }
}
