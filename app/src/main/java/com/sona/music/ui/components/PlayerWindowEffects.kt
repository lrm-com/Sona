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
