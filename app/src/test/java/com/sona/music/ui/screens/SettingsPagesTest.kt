package com.sona.music.ui.screens

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import com.sona.music.data.SonaSettings
import com.sona.music.data.ThemeColorSource
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [30, 31, 36])
class SettingsPagesTest {
    @get:Rule val compose = createComposeRule()

    @Test fun manualPaletteExpandsInPageAndResetIsVisible() {
        compose.setContent {
            var settings by remember { mutableStateOf(SonaSettings(themeColorSource = ThemeColorSource.MANUAL)) }
            MaterialTheme {
                SettingsScreen(settings, null, onUpdate = { settings = it(settings) },
                    onOpenCache = {}, onOpenAbout = {}, onBack = {})
            }
        }
        compose.onNodeWithText("外观").performClick()
        compose.onNodeWithTag("settings-list").performScrollToNode(hasText("色彩方案"))
        compose.onNodeWithText("色彩方案").performClick()
        compose.onNodeWithTag("settings-list").performScrollToNode(hasText("自定义"))
        compose.onNodeWithText("自定义").assertIsDisplayed().performClick()
        compose.onNodeWithTag("settings-list").performScrollToNode(hasText("基准色 HEX"))
        compose.onNodeWithText("基准色 HEX").assertIsDisplayed()
    }
}
