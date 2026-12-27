// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 lrm-com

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

    @Test fun newPreferencesUseDefaultsAndPersistWithoutResettingLyricChoices() {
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
        assertFalse(repository.settings.value.lyricStaggeredScroll)
        assertTrue(repository.settings.value.lyricFade)
        assertTrue(repository.settings.value.lyricDistant)
        repository.update {
            it.copy(
                amoledBackground = true,
                keepScreenOn = true,
                lyricFontSize = 34,
                lyricCentered = true,
                lyricInterleaved = true,
                lyricStaggeredScroll = true,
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
        assertTrue(restored.lyricStaggeredScroll)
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

    @Test fun explicitSavedLyricFadeChoicesAreNotOverwrittenByTheNewDefault() {
        context.getSharedPreferences("sona_settings", Context.MODE_PRIVATE).edit()
            .putBoolean("lyric_fade", false)
            .putBoolean("lyric_distant", false)
            .commit()
        val repository = SettingsRepository(context)
        assertFalse(repository.settings.value.lyricFade)
        assertFalse(repository.settings.value.lyricDistant)
    }

    @Test fun playbackSpeedAndLyricFilterRegexRoundTripWithClampedDefaults() {
        val repository = SettingsRepository(context)
        assertEquals(1f, repository.settings.value.playbackSpeed, 0f)
        assertEquals("", repository.settings.value.lyricFilterRegex)
        repository.update { it.copy(playbackSpeed = 1.5f, lyricFilterRegex = "翻译|\\[") }
        val restored = SettingsRepository(context).settings.value
        assertEquals(1.5f, restored.playbackSpeed, 0f)
        assertEquals("翻译|\\[", restored.lyricFilterRegex)
        // 存储侧夹取：越界倍速写入后读回仍是合法范围。
        repository.update { it.copy(playbackSpeed = 9f) }
        assertEquals(2f, SettingsRepository(context).settings.value.playbackSpeed, 0f)
        repository.update { it.copy(playbackSpeed = 0.1f) }
        assertEquals(0.5f, SettingsRepository(context).settings.value.playbackSpeed, 0f)
    }
}
