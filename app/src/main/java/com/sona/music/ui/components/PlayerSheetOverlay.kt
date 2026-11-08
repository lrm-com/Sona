package com.sona.music.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics

/**
 * The stationary hit-test layer prevents input through the gap above a dragged player.
 * It observes, but never consumes, child input: the pager, slider and buttons remain native.
 * Kept separate from navigation so device tests exercise the same overlay as SonaApp.
 */
@Composable
internal fun PlayerSheetOverlay(offsetPx: () -> Float, sheetAlpha: () -> Float = { 1f }, content: @Composable () -> Unit) {
    Box(Modifier.fillMaxSize().pointerInput(Unit) {
        awaitPointerEventScope { while (true) awaitPointerEvent() }
    }) {
        Box(
            Modifier.fillMaxSize()
                .graphicsLayer { translationY = offsetPx(); alpha = sheetAlpha() }
                .semantics { paneTitle = "正在播放" },
        ) { content() }
    }
}
