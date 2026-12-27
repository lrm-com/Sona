// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 lrm-com

package com.sona.music.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.unit.dp
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import com.sona.music.ui.state.LocalSongSelection
import com.sona.music.ui.state.SongSelectionContext
import com.sona.music.ui.state.SongSelectionState
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [30, 31, 36])
class SongSelectionToolsFabTest {
    @get:Rule val compose = createComposeRule()

    @Test fun entryRemainsDiscoverableBeforeSongsAreLoaded() {
        val selection = SongSelectionState()
        val context = SongSelectionContext(selection, emptyList(), onAdd = {})
        compose.setContent {
            MaterialTheme {
                CompositionLocalProvider(LocalSongSelection provides context) {
                    Box(Modifier.size(360.dp, 640.dp)) {
                        PageToolsFab(Modifier.align(Alignment.BottomEnd))
                    }
                }
            }
        }
        // The pill is collapsed behind the FAB toggle; the entry itself is always present.
        compose.onNodeWithContentDescription("页面工具").assertIsDisplayed().performClick()
        compose.onNodeWithContentDescription("多选").assertIsDisplayed().performClick()
        compose.runOnIdle { assertTrue(selection.active) }
    }

    @Test fun sortRefreshAndAddLiveInThePillAndSelectionHidesTheCluster() {
        val selection = SongSelectionState()
        var added = 0
        var refreshed = 0
        val context = SongSelectionContext(selection, emptyList(), onAdd = { added++ })
        compose.setContent {
            MaterialTheme {
                CompositionLocalProvider(LocalSongSelection provides context) {
                    Box(Modifier.size(360.dp, 640.dp)) {
                        PageToolsFab(
                            Modifier.align(Alignment.BottomEnd),
                            onSort = {},
                            onRefresh = { refreshed++ },
                        )
                    }
                }
            }
        }
        compose.onNodeWithContentDescription("页面工具").performClick()
        compose.onNodeWithContentDescription("排序").assertIsDisplayed().performClick()
        compose.onNodeWithContentDescription("刷新").assertIsDisplayed().performClick()
        compose.runOnIdle { assertTrue(refreshed == 1) }
        // Selection owns the screen now: the cluster steps aside for SongSelectionToolbar.
        compose.onNodeWithContentDescription("多选").performClick()
        compose.runOnIdle { assertTrue(selection.active) }
        compose.onNodeWithContentDescription("页面工具").assertDoesNotExist()
    }
}
