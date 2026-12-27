// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 lrm-com

package com.sona.music.ui.components

import android.view.View
import androidx.activity.ComponentActivity
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.lifecycle.Lifecycle
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [30, 31, 36])
class PlayerWindowEffectsTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    @Test fun actualViewFlagFollowsPreferenceForegroundAndActivityLifecycle() {
        val preference = mutableStateOf(false)
        val foreground = mutableStateOf(true)
        val present = mutableStateOf(true)
        lateinit var view: View
        compose.setContent {
            view = LocalView.current
            if (present.value) PlayerKeepScreenOn(preference.value, foreground.value)
        }
        compose.runOnIdle { assertFalse(view.keepScreenOn); preference.value = true }
        compose.runOnIdle { assertTrue(view.keepScreenOn) }
        // No playback state is involved: a paused full player uses the same flag.
        compose.activityRule.scenario.moveToState(Lifecycle.State.STARTED)
        assertFalse(view.keepScreenOn)
        compose.activityRule.scenario.moveToState(Lifecycle.State.RESUMED)
        compose.runOnIdle { assertTrue(view.keepScreenOn); foreground.value = false }
        compose.runOnIdle { assertFalse(view.keepScreenOn); foreground.value = true }
        compose.runOnIdle { assertTrue(view.keepScreenOn); present.value = false }
        compose.runOnIdle { assertFalse(view.keepScreenOn) }
    }
}
