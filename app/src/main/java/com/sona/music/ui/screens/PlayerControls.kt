// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 lrm-com

package com.sona.music.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.tween
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.automirrored.rounded.PlaylistPlay
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.sona.music.data.PlaybackMode
import com.sona.music.model.Song
import com.sona.music.ui.components.PlaybackWaveTrack
import com.sona.music.ui.components.LocalWavyProgress
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.unit.Dp
import com.sona.music.ui.theme.SonaUi
import com.sona.music.ui.components.SonaIconButton
import com.sona.music.ui.theme.SonaMotion

@Composable
internal fun FullControls(
    song: Song,
    isPlaying: Boolean,
    positionMs: Long,
    durationMs: Long,
    onToggle: () -> Unit,
    onSeek: (Long) -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onQueue: () -> Unit,
    playbackMode: PlaybackMode,
    onCyclePlaybackMode: () -> Unit,
    onOpenSpeed: () -> Unit,
    playbackSpeed: Float,
    onOpenSleepTimer: () -> Unit,
    onOpenSongInfo: () -> Unit,
    canSeek: Boolean,
    radioModeLabel: String?, modeEnabled: Boolean, canPrevious: Boolean,
) {
    Column(
        modifier = Modifier.fillMaxWidth().testTag("player-controls").padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        PlayerSeekControls(song, isPlaying, positionMs, durationMs, onSeek, canSeek)
        MainTransport(isPlaying, onToggle, onPrevious, onNext, canPrevious, modeEnabled)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            PlayerIcon(
                if (radioModeLabel == null) playbackMode.icon else Icons.Rounded.Radio,
                radioModeLabel?.let { "$it · 切换电台模式" } ?: playbackMode.label,
                onCyclePlaybackMode,
                enabled = modeEnabled,
                tint = if (playbackMode == PlaybackMode.SEQUENCE) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.primary,
            )
            PlayerIcon(Icons.Rounded.Timer, "自动关闭", onOpenSleepTimer)
            PlayerIcon(
                Icons.Rounded.Speed,
                "倍速 ${formatPlaybackSpeed(playbackSpeed)}",
                onOpenSpeed,
                tint = if (playbackSpeed == 1f) MaterialTheme.colorScheme.onSurfaceVariant
                else MaterialTheme.colorScheme.primary,
            )
            PlayerIcon(Icons.AutoMirrored.Rounded.QueueMusic, "播放列表", onQueue)
            PlayerIcon(Icons.Rounded.Info, "歌曲信息", onOpenSongInfo)
        }
    }
}

/** One native seek component for normal AND immersive modes. */
@Composable
internal fun PlayerSeekControls(song: Song, isPlaying: Boolean, positionMs: Long, durationMs: Long, onSeek: (Long) -> Unit, canSeek: Boolean = true) {
    var seekPositionMs by remember(song.id) { mutableFloatStateOf(0f) }
    var isSeeking by remember(song.id) { mutableStateOf(false) }
    val knownDurationMs = durationMs.coerceAtLeast(0L)
    val shownPositionMs = if (isSeeking) seekPositionMs.toLong() else positionMs
    val sliderMax = knownDurationMs.coerceAtLeast(1L).toFloat()
    val progressFraction = if (sliderMax > 0f) {
        shownPositionMs.coerceIn(0L, knownDurationMs.coerceAtLeast(1L)).toFloat() / sliderMax
    } else 0f
    val useWavyProgress = LocalWavyProgress.current && knownDurationMs > 0L
    PlayerProgressSlider(
        value = progressFraction,
        enabled = canSeek && knownDurationMs > 0L,
        wavy = useWavyProgress,
        playing = isPlaying,
        onValueChange = { fraction ->
            isSeeking = true
            seekPositionMs = sliderMax * fraction
        },
        onValueChangeFinished = {
            onSeek(seekPositionMs.toLong())
            isSeeking = false
        },
    )
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(formatPlaybackTime(shownPositionMs), color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            if (knownDurationMs > 0L) formatPlaybackTime(knownDurationMs) else song.duration,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PlayerProgressSlider(
    value: Float,
    enabled: Boolean,
    wavy: Boolean,
    playing: Boolean,
    onValueChange: (Float) -> Unit,
    onValueChangeFinished: () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val activeColor = if (enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.42f)
    // Native Slider reserves half the thumb at either end. Widen the native control,
    // not its painted track, so visible endpoints meet the 16dp content guides.
    BoxWithConstraints(Modifier.fillMaxWidth()) {
    Slider(
        value = value.coerceIn(0f, 1f),
        onValueChange = { onValueChange(it.coerceIn(0f, 1f)) },
        modifier = Modifier.requiredWidth(maxWidth + 4.dp).align(Alignment.Center).heightIn(min = 48.dp),
        enabled = enabled,
        valueRange = 0f..1f,
        onValueChangeFinished = onValueChangeFinished,
        interactionSource = interactionSource,
        thumb = {
            Box(Modifier.size(width = 4.dp, height = 24.dp).clip(RoundedCornerShape(percent = 50)).background(activeColor))
        },
        track = { sliderState ->
            PlaybackWaveTrack(
                fraction = sliderState.value,
                playing = playing,
                wavy = wavy,
                // Track-slot width already excludes the thumb. Its origin is the native
                // minimum thumb center, including RTL; no overlay or manual thumb offset.
                modifier = Modifier.fillMaxWidth().height(24.dp).testTag("player-progress-track"),
                thumbGapDp = 5f,
                color = activeColor,
            )
        },
    )
    }
}

private fun formatPlaybackTime(milliseconds: Long): String {
    val seconds = (milliseconds.coerceAtLeast(0L) / 1000L)
    return "%02d:%02d".format(seconds / 60L, seconds % 60L)
}

internal fun splitArtistNames(value: String): List<String> =
    value
        .split(" / ", "/", "、", "，", ",", "&", " feat. ", " ft. ")
        .map { it.trim() }
        .filter { it.isNotBlank() }
        .distinct()
        .ifEmpty { listOf(value.ifBlank { "未知歌手" }) }

@Composable
internal fun CoreTransport(
    song: Song,
    isPlaying: Boolean,
    positionMs: Long,
    durationMs: Long,
    onToggle: () -> Unit,
    onSeek: (Long) -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    canSeek: Boolean,
    canPrevious: Boolean, transportEnabled: Boolean,
) {
    Column(
        modifier = Modifier.fillMaxWidth().testTag("player-controls").padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        PlayerSeekControls(song, isPlaying, positionMs, durationMs, onSeek, canSeek)
        MainTransport(isPlaying, onToggle, onPrevious, onNext, canPrevious, transportEnabled)
    }
}

@Composable
private fun MainTransport(
    isPlaying: Boolean,
    onToggle: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    canPrevious: Boolean = true,
    transportEnabled: Boolean = true,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        FilledTonalIconButton(onClick = onPrevious, enabled = canPrevious && transportEnabled, modifier = Modifier.size(68.dp)) {
            Icon(Icons.Rounded.SkipPrevious, contentDescription = "上一首", modifier = Modifier.size(SonaUi.iconSizeTransport))
        }
        // 主操作**必须是正圆**：M3E 的有机轮廓只用于插画/装饰，给按钮用会被读成"渲染坏了"。
        // 强调只靠颜色与尺寸，图形切换仍然走 AnimatedContent。
        FilledIconButton(
            onClick = onToggle,
            enabled = transportEnabled,
            modifier = Modifier.size(88.dp),
            // 显式指定正圆，不依赖 IconButtonDefaults 在 Expressive 主题下的形状 token。
            shape = CircleShape,
            colors = IconButtonDefaults.filledIconButtonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
            ),
        ) {
            AnimatedContent(
                targetState = isPlaying,
                transitionSpec = {
                    (fadeIn(tween(SonaUi.motionSubtleMillis, easing = SonaMotion.standard)) + scaleIn(tween(SonaUi.motionQuickMillis, easing = SonaMotion.expressiveSpatial), initialScale = 0.72f)) togetherWith
                        (fadeOut(tween(SonaUi.motionInstantMillis, easing = SonaMotion.standard)) + scaleOut(tween(SonaUi.motionSubtleMillis, easing = SonaMotion.expressiveSpatial), targetScale = 0.72f))
                },
                label = "playPauseToggle",
            ) { playing ->
                Icon(
                    if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = if (playing) "暂停" else "播放",
                    modifier = Modifier.size(SonaUi.iconSizeHero),
                )
            }
        }
        FilledTonalIconButton(onClick = onNext, enabled = transportEnabled, modifier = Modifier.size(68.dp)) {
            Icon(Icons.Rounded.SkipNext, contentDescription = "下一首", modifier = Modifier.size(SonaUi.iconSizeTransport))
        }
    }
}

@Composable
private fun PlayerIcon(
    icon: ImageVector,
    description: String,
    onClick: () -> Unit = {},
    iconSize: Dp = SonaUi.iconSizeLarge,
    tint: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    enabled: Boolean = true,
) {
    SonaIconButton(onClick = onClick, enabled = enabled) {
        Icon(icon, contentDescription = description, tint = tint, modifier = Modifier.size(iconSize))
    }
}

private val PlaybackMode.icon: ImageVector
    get() = when (this) {
        PlaybackMode.SEQUENCE -> Icons.AutoMirrored.Rounded.PlaylistPlay
        PlaybackMode.LIST_LOOP -> Icons.Rounded.Repeat
        PlaybackMode.SINGLE_LOOP -> Icons.Rounded.RepeatOne
        PlaybackMode.SHUFFLE -> Icons.Rounded.Shuffle
    }

private val PlaybackMode.label: String
    get() = when (this) {
        PlaybackMode.SEQUENCE -> "顺序播放"
        PlaybackMode.LIST_LOOP -> "列表循环"
        PlaybackMode.SINGLE_LOOP -> "单曲循环"
        PlaybackMode.SHUFFLE -> "随机播放"
    }
