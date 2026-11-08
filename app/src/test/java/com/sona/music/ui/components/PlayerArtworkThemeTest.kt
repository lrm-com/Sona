package com.sona.music.ui.components

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.CompositionLocalProvider
import com.sona.music.ui.theme.LocalCoverThemeSeed
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.test.junit4.createComposeRule
import com.sona.music.ui.theme.globalSurfaceScheme
import com.sona.music.ui.theme.m3ColorScheme
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [30, 31, 36])
class PlayerArtworkThemeTest {
    @get:Rule val compose = createComposeRule()

    @Test fun selectedCoverSeedIsSharedByPlayerAndGlobalPalette() {
        val seed = Color(0xFF2A9A57)
        lateinit var player: ColorScheme
        compose.setContent {
            CompositionLocalProvider(LocalCoverThemeSeed provides seed.toArgb()) {
                PlayerArtworkTheme(null) { player = MaterialTheme.colorScheme }
            }
        }
        compose.runOnIdle { assertEquals(m3ColorScheme(seed, true).primary, player.primary) }
    }

    @Test fun rootHostedPlayerModalPaletteDoesNotInheritGlobalSeedOrAmoled() {
        val global = mutableStateOf(globalSurfaceScheme(m3ColorScheme(Color.Red, false), false, false))
        lateinit var playerColors: ColorScheme
        lateinit var modalColors: ColorScheme
        compose.setContent {
            MaterialTheme(colorScheme = global.value) {
                PlayerArtworkTheme(null) { playerColors = MaterialTheme.colorScheme }
                // Root-level sibling, just like queue/actions/properties in SonaApp.
                PlayerArtworkTheme(null) { modalColors = MaterialTheme.colorScheme }
            }
        }
        lateinit var original: ColorScheme
        compose.runOnIdle {
            original = playerColors
            assertEquals(playerColors.surfaceContainer, modalColors.surfaceContainer)
            global.value = globalSurfaceScheme(m3ColorScheme(Color.Green, true), true, true)
        }
        compose.runOnIdle {
            assertEquals(original.background, playerColors.background)
            assertEquals(original.primary, modalColors.primary)
            assertEquals(original.surfaceContainerHigh, modalColors.surfaceContainerHigh)
            assertNotEquals(Color.Black, modalColors.background)
        }
    }
}
