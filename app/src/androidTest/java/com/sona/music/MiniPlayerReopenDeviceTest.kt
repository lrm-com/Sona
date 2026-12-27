// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 lrm-com

package com.sona.music

import android.content.Context
import androidx.activity.ComponentActivity
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.sona.music.data.*
import com.sona.music.model.Song
import com.sona.music.playback.SonaPlaybackService
import com.sona.music.ui.SonaApp
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Exercises the real app's mini player and overlay with physical touch events. */
@RunWith(AndroidJUnit4::class)
class MiniPlayerReopenDeviceTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    @Test fun alternatingClicksAndProgressSwipesOpenEveryTime() {
        configureDeviceWindow(compose.activity)
        val context: Context = compose.activity.applicationContext
        val settings = SettingsRepository(context)
        // 引导页只在真实首启出现；测试直接从主界面开始。
        settings.update { it.copy(onboarded = true) }
        val session = SessionRepository(context, context.getSharedPreferences("reopen-test-secrets", Context.MODE_PRIVATE))
        session.clearSession()
        val queue = PlaybackQueueRepository(context)
        queue.save(listOf(Song("reopen-test", "连续打开测试", "艺人", "专辑", "03:00", 0)), "reopen-test")
        SonaPlaybackService.stop()
        val http = OkHttpClient.Builder().addInterceptor { chain ->
            Response.Builder().request(chain.request()).protocol(Protocol.HTTP_1_1).code(200).message("fixture")
                .body("{\"status\":1,\"data\":[]}".toResponseBody("application/json".toMediaType())).build()
        }.build()
        val client = KugouDirectClient(session, http)
        val offline = OfflineContentRepository(context)
        // 跳过冷启动开屏：开屏会先独占 1.25s，主界面还没挂载时找不到 mini-player。
        // 开屏本身由 :app:testDebugUnitTest 的 SplashAndOnboardingTest 覆盖。
        compose.setContent { SonaApp(settings, session, client, queue, offline) }
        repeat(8) { attempt ->
            if (attempt % 2 == 0) compose.onNodeWithTag("mini-player").performTouchInput { click(center) }
            else compose.onNodeWithTag("mini-progress", useUnmergedTree = true).performTouchInput {
                down(center)
                moveBy(Offset(0f, -1000f), delayMillis = 180)
                up()
            }
            val pager = compose.onNodeWithTag("player-pager").assertIsDisplayed().fetchSemanticsNode().boundsInRoot
            val displayHeight = compose.activity.resources.displayMetrics.heightPixels
            assertTrue("Player must be onscreen on attempt $attempt: $pager", pager.top < displayHeight * 0.5f)
            compose.onNodeWithContentDescription("下滑或点按收起播放页").performTouchInput { click(center) }
            compose.onNodeWithTag("mini-player").assertIsDisplayed()
        }
    }
}
