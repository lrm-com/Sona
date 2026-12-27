// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 lrm-com

package com.sona.music

import androidx.activity.ComponentActivity
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.sona.music.data.SonaSettings
import com.sona.music.data.ThemeColorSource
import com.sona.music.ui.screens.SettingsScreen
import com.sona.music.ui.theme.SonaTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SettingsShapeDeviceTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    @Test fun labelsRemainPaintedAcrossShapeChanges() {
        compose.setContent {
            var settings by remember { mutableStateOf(SonaSettings(themeColorSource = ThemeColorSource.MANUAL)) }
            SonaTheme(settings) {
                SettingsScreen(settings, null, onUpdate = { settings = it(settings) },
                    onOpenCache = {}, onOpenAbout = {}, onBack = {})
            }
        }
        compose.onNodeWithText("外观").performClick()
        for (shape in listOf("方形", "全圆", "圆角", "全圆")) {
            compose.onNodeWithText(shape).performClick()
            val title = compose.onNodeWithText("显示模式与圆角").assertIsDisplayed()
            val pixels = title.captureToImage().toPixelMap()
            val colors = mutableSetOf<Int>()
            for (y in 0 until pixels.height) for (x in 0 until pixels.width) {
                val color = pixels[x, y]
                colors.add(android.graphics.Color.rgb((color.red * 255).toInt(), (color.green * 255).toInt(), (color.blue * 255).toInt()))
            }
            assertTrue("$shape: title must be painted, not just present in semantics", colors.size > 3)
            compose.onNodeWithText("AMOLED 纯黑背景").assertIsDisplayed()
        }
    }
}
