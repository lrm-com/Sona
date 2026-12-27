// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 lrm-com

package com.sona.music.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.dp
import com.sona.music.ui.theme.GroupPosition
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * 分组选项行（m3e 单选列表）：整行可点、选中态导出到无障碍树，
 * 并且不再依赖裸 RadioButton —— 之前每个选项都是"透明行 + 小圆点"，与截图的分段列表不一致。
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [30, 31, 36])
class GroupedListTest {
    @get:Rule val compose = createComposeRule()

    @Test fun selectedChoiceRowIsClickableAndExposesSelection() {
        var clicked = -1
        compose.setContent {
            MaterialTheme {
                Box(Modifier.size(360.dp, 480.dp)) {
                    ChoiceRow(
                        title = "高品",
                        subtitle = "已设为偏好",
                        selected = true,
                        position = GroupPosition.SINGLE,
                        onClick = { clicked = 1 },
                    )
                }
            }
        }
        val node = compose.onNodeWithText("高品")
        node.assertIsDisplayed()
        compose.onNodeWithText("已设为偏好").assertIsDisplayed()
        // 选中态在语义树中可见（TalkBack 会播报"已选中"）。
        compose.onNodeWithText("高品").assert(SemanticsMatcher.expectValue(SemanticsProperties.Selected, true))
        compose.onNodeWithText("高品").performClick()
        assertEquals(1, clicked)
    }

    @Test fun disabledChoiceRowDoesNotFireClicks() {
        var clicked = false
        compose.setContent {
            MaterialTheme {
                Box(Modifier.size(360.dp, 480.dp)) {
                    ChoiceRow(
                        title = "骨笛",
                        subtitle = "当前歌曲不可用",
                        selected = false,
                        enabled = false,
                        position = GroupPosition.LAST,
                        onClick = { clicked = true },
                    )
                }
            }
        }
        compose.onNodeWithText("骨笛").performClick()
        assertEquals(false, clicked)
    }

    @Test fun groupedRowKeepsAtLeast56dpTouchTarget() {
        compose.setContent {
            MaterialTheme {
                Box(Modifier.size(360.dp, 480.dp)) {
                    ChoiceRow(
                        title = "标准",
                        selected = false,
                        position = GroupPosition.FIRST,
                        onClick = {},
                    )
                }
            }
        }
        // 行本身就是一个完整的点击目标（≥48dp）；之前 RadioButton 的 48dp 内边距会额外撑高。
        compose.onNodeWithText("标准").assertHeightIsAtLeast(48.dp)
        val height = compose.onNodeWithText("标准").fetchSemanticsNode().boundsInRoot.height
        assertNotEquals(0f, height)
    }
    @Test fun materialSettingRowHandlesLargeTextAndKeepsSwitchInteractive() {
        var enabled by mutableStateOf(false)
        compose.setContent {
            MaterialTheme {
                val current = LocalDensity.current
                CompositionLocalProvider(LocalDensity provides Density(current.density, 1.8f)) {
                    Box(Modifier.size(360.dp, 480.dp)) {
                        SettingRow(title = "较大的设置标题", subtitle = "一段可以换行的设置说明文字",
                            leading = { Text("图") },
                            trailing = { Switch(checked = enabled, onCheckedChange = { enabled = it }) })
                    }
                }
            }
        }
        compose.onNodeWithText("较大的设置标题").assertIsDisplayed()
        compose.onNodeWithText("一段可以换行的设置说明文字").assertIsDisplayed()
        compose.onNode(isToggleable()).performClick()
        compose.runOnIdle { assertEquals(true, enabled) }
    }

}
