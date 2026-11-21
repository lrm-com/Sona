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
import androidx.compose.ui.test.onNodeWithText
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
        compose.setContent {
            MaterialTheme {
                CompositionLocalProvider(
                    LocalSongSelection provides SongSelectionContext(selection, emptyList()) {},
                ) {
                    Box(Modifier.size(360.dp, 640.dp)) {
                        SongSelectionToolsFab(Modifier.align(Alignment.BottomEnd))
                    }
                }
            }
        }
        compose.onNodeWithText("多选").assertIsDisplayed().performClick()
        compose.onNodeWithText("进入多选").assertIsDisplayed().performClick()
        compose.runOnIdle { assertTrue(selection.active) }
    }
}
