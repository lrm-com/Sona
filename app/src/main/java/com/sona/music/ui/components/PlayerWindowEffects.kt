// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 lrm-com

package com.sona.music.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.platform.LocalView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner

internal fun shouldKeepPlayerScreenOn(preference: Boolean, foreground: Boolean, resumed: Boolean) =
    preference && foreground && resumed

/** View-backed keep-screen-on works on API 26+, and deliberately does not depend on playback. */
@Composable
internal fun PlayerKeepScreenOn(preference: Boolean, foreground: Boolean) {
    val view = LocalView.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    DisposableEffect(view, lifecycle, preference, foreground) {
        val previous = view.keepScreenOn
        fun update() {
            view.keepScreenOn = shouldKeepPlayerScreenOn(
                preference, foreground, lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED),
            )
        }
        val observer = LifecycleEventObserver { _, _ -> update() }
        lifecycle.addObserver(observer)
        update()
        onDispose {
            lifecycle.removeObserver(observer)
            view.keepScreenOn = previous
        }
    }
}

/** Animations must stop when the window is backgrounded, even when audio keeps playing. */
@Composable
internal fun rememberPlayerResumed(): Boolean {
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val resumed = androidx.compose.runtime.remember(lifecycle) {
        androidx.compose.runtime.mutableStateOf(lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED))
    }
    DisposableEffect(lifecycle) {
        val observer = LifecycleEventObserver { _, _ ->
            resumed.value = lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)
        }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer) }
    }
    return resumed.value
}

@Composable
internal fun rememberPlayerMotionEnabled(): Boolean {
    val context = androidx.compose.ui.platform.LocalContext.current
    val resumed = rememberPlayerResumed()
    return androidx.compose.runtime.remember(context, resumed) {
        val scale = android.provider.Settings.Global.getFloat(context.contentResolver,
            android.provider.Settings.Global.ANIMATOR_DURATION_SCALE, 1f)
        val power = context.getSystemService(android.content.Context.POWER_SERVICE) as? android.os.PowerManager
        scale > 0f && power?.isPowerSaveMode != true
    }
}
