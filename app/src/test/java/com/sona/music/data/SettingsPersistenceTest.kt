package com.sona.music.data

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [30, 31, 36])
class SettingsPersistenceTest {
    private val context: Context get() = ApplicationProvider.getApplicationContext()

    @Before fun reset() { context.getSharedPreferences("sona_settings", Context.MODE_PRIVATE).edit().clear().commit() }

    @Test fun newPreferencesAreOffAndPersistWithoutResettingLyricChoices() {
        val repository = SettingsRepository(context)
        assertFalse(repository.settings.value.amoledBackground)
        assertFalse(repository.settings.value.keepScreenOn)
        assertFalse(repository.settings.value.showNotificationLyrics)
        assertFalse(repository.settings.value.showBluetoothLyrics)
        assertFalse(repository.settings.value.floatingLyricsEnabled)
        assertEquals(20, repository.settings.value.floatingLyricsFontSize)
        assertEquals(FloatingLyricsColor.WHITE, repository.settings.value.floatingLyricsColor)
        assertTrue(repository.settings.value.floatingLyricsCentered)
        assertFalse(repository.settings.value.lyricInterleaved)
        assertEquals(LyricBackgroundMode.CURRENT, repository.settings.value.lyricBackgroundMode)
        repository.update {
            it.copy(
                amoledBackground = true,
                keepScreenOn = true,
                lyricFontSize = 34,
                lyricCentered = true,
                lyricInterleaved = true,
                lyricBackgroundMode = LyricBackgroundMode.FLUID,
                showNotificationLyrics = true,
                showBluetoothLyrics = true,
                floatingLyricsEnabled = true,
                floatingLyricsFontSize = 28,
                floatingLyricsColor = FloatingLyricsColor.CYAN,
                floatingLyricsCentered = false,
            )
        }
        val restored = SettingsRepository(context).settings.value
        assertTrue(restored.amoledBackground)
        assertTrue(restored.keepScreenOn)
        assertEquals(34, restored.lyricFontSize)
        assertTrue(restored.lyricCentered)
        assertTrue(restored.lyricInterleaved)
        assertEquals(LyricBackgroundMode.FLUID, restored.lyricBackgroundMode)
        assertTrue(restored.showNotificationLyrics)
        assertTrue(restored.showBluetoothLyrics)
        assertTrue(restored.floatingLyricsEnabled)
        assertEquals(28, restored.floatingLyricsFontSize)
        assertEquals(FloatingLyricsColor.CYAN, restored.floatingLyricsColor)
        assertFalse(restored.floatingLyricsCentered)
        repository.update { it.copy(keepScreenOn = false, amoledBackground = false) }
        assertFalse(SettingsRepository(context).settings.value.keepScreenOn)
        assertFalse(SettingsRepository(context).settings.value.amoledBackground)
    }
}
