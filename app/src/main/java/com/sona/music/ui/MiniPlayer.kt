// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 lrm-com

package com.sona.music.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.sona.music.model.Song
import com.sona.music.ui.components.AlbumArtwork
import com.sona.music.ui.components.LocalWavyProgress
import com.sona.music.ui.components.MiniPlaybackProgress
import com.sona.music.ui.theme.SonaUi
import com.sona.music.ui.components.SonaIconButton
import com.sona.music.ui.theme.SonaMotion


@Composable
internal fun MiniPlayer(
    song: Song,
    isPlaying: Boolean,
    positionMs: Long,
    durationMs: Long,
    onOpen: () -> Unit,
    onBeginOpenDrag: () -> Unit,
    onDragOpen: (Float) -> Unit,
    onEndOpenDrag: (Float) -> Unit,
    onToggle: () -> Unit,
    onQueue: () -> Unit,
    controlsEnabled: Boolean = true,
    coverModifier: Modifier = Modifier,
) {
    var dragStarted by remember { mutableStateOf(false) }
    // m3e 按压强调：整张迷你条在手指下轻微收缩、松手回弹。
    val pressInteraction = remember { MutableInteractionSource() }
    val pressed by pressInteraction.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (pressed) 0.98f else 1f,
        animationSpec = spring(dampingRatio = 1.1f, stiffness = 600f),
        label = "miniPressScale",
    )
    Surface(
        modifier = Modifier.navigationBarsPadding().padding(bottom = 4.dp).testTag("mini-player")
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            },
        color = MaterialTheme.colorScheme.surfaceContainer,
        tonalElevation = 3.dp,
    ) {
        Column(modifier = Modifier
            .clickable(interactionSource = pressInteraction, indication = LocalIndication.current, onClick = onOpen)
            .draggable(
            state = rememberDraggableState { amount ->
                if (!dragStarted && amount < 0f) { dragStarted = true; onBeginOpenDrag() }
                if (dragStarted) onDragOpen(amount)
            },
            orientation = Orientation.Vertical,
            onDragStarted = { dragStarted = false },
            onDragStopped = { velocity ->
                if (dragStarted) onEndOpenDrag(velocity)
                dragStarted = false
            },
        )) {
            MiniPlaybackProgress(
                progress = if (durationMs > 0L) (positionMs.toFloat() / durationMs).coerceIn(0f, 1f) else 0f,
                playing = isPlaying,
                wavy = LocalWavyProgress.current,
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
            AlbumArtwork(song.accent, Modifier.size(46.dp).then(coverModifier), artworkUrl = song.artworkUrl)
            Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                Text(song.title, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.titleMedium)
                Text(
                    song.artist,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            SonaIconButton(onClick = onToggle, enabled = controlsEnabled) {
                AnimatedContent(
                    targetState = isPlaying,
                    transitionSpec = {
                        (fadeIn(tween(SonaUi.motionSubtleMillis, easing = SonaMotion.standard)) + scaleIn(tween(SonaUi.motionQuickMillis, easing = SonaMotion.expressiveSpatial), initialScale = 0.72f)) togetherWith
                            (fadeOut(tween(SonaUi.motionInstantMillis, easing = SonaMotion.standard)) + scaleOut(tween(SonaUi.motionSubtleMillis, easing = SonaMotion.expressiveSpatial), targetScale = 0.72f))
                    },
                    label = "miniPlayerToggle",
                ) { playing ->
                    Icon(
                        if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (playing) "暂停" else "播放",
                    )
                }
            }
            SonaIconButton(onClick = onQueue) {
                Icon(Icons.AutoMirrored.Rounded.QueueMusic, contentDescription = "播放列表")
            }
            }
        }
    }
}
