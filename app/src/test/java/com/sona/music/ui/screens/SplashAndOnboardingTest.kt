package com.sona.music.ui.screens

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import com.sona.music.data.SonaSettings
import com.sona.music.data.ThemeMode
import com.sona.music.ui.components.SonaSplashScreen
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * 开屏 + 首次启动引导的骨架回归：
 *  - 开屏在动效关闭（系统动画=0 / 省电）时必须**立即**结束，不能卡在品牌页；
 *  - 引导页首页在未勾选条款前主按钮不可用，勾选后可以前进到第二页。
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [30, 31, 36])
class SplashAndOnboardingTest {
    @get:Rule val compose = createComposeRule()

    @Test fun splashFinishesImmediatelyWhenMotionIsDisabled() {
        var finished = false
        compose.setContent {
            MaterialTheme {
                Box(Modifier.size(320.dp, 640.dp)) {
                    SonaSplashScreen(enabled = false, onFinished = { finished = true })
                }
            }
        }
        compose.waitForIdle()
        assertTrue("无动效时必须直接进入内容", finished)
    }

    @Test fun splashShowsBrandMarkAndWordmark() {
        compose.setContent {
            MaterialTheme {
                Box(Modifier.size(320.dp, 640.dp)) {
                    SonaSplashScreen(enabled = true, onFinished = {})
                }
            }
        }
        compose.onNodeWithTag("sona-splash").assertIsDisplayed()
        compose.onNodeWithText("Sona").assertIsDisplayed()
        compose.onNodeWithText("听见热爱").assertIsDisplayed()
    }

    @Test fun onboardingRequiresAgreementBeforeLeavingTheFirstPage() {
        val settings = SonaSettings(themeMode = ThemeMode.DARK, onboarded = false)
        compose.setContent {
            MaterialTheme {
                Box(Modifier.size(360.dp, 720.dp)) {
                    OnboardingScreen(settings = settings, onUpdate = { _ -> }, onDone = {})
                }
            }
        }
        compose.onNodeWithText("请先阅读并同意条款").assertIsDisplayed()
        compose.onNodeWithText("我已阅读并同意上述条款").performClick()
        compose.onNodeWithText("下一步").assertIsDisplayed()
    }
}
