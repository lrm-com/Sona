// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 lrm-com

package com.sona.music.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconToggleButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.sona.music.model.Song
import kotlin.math.abs
import com.sona.music.ui.theme.SonaUi

@Composable
fun QueueSheet(
    songs: List<Song>,
    currentSong: Song,
    shuffle: Boolean,
    onToggleShuffle: () -> Unit,
    onSelect: (Song) -> Unit,
    onMove: (Int, Int) -> Unit,
    onClear: () -> Unit,
    onDismiss: () -> Unit,
    onMore: (Song) -> Unit = {},
    dynamicQueue: Boolean = false,
) {
    val currentIndex = songs.indexOfFirst { it.id == currentSong.id }
    Column {
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text("播放列表", style = MaterialTheme.typography.titleLarge)
                Text(
                    if (songs.isEmpty()) "暂无歌曲" else if (currentIndex < 0) "${songs.size} 首" else "${songs.size} 首 · 当前第 ${currentIndex + 1} 首",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (!dynamicQueue) IconToggleButton(checked = shuffle, onCheckedChange = { onToggleShuffle() }, enabled = songs.isNotEmpty()) {
                Icon(Icons.Rounded.Shuffle, contentDescription = "随机播放")
            }
            SonaIconButton(onClick = onClear) { Icon(Icons.Rounded.DeleteSweep, contentDescription = "清空播放列表") }
            SonaIconButton(onClick = onDismiss) { Icon(Icons.Rounded.Close, contentDescription = "关闭") }
        }
        HorizontalDivider()
        LazyColumn {
            // Queue occurrences can share a song ID. Position keys avoid duplicate-key crashes;
            // full occurrence-aware playback selection is managed separately from this list.
            itemsIndexed(songs) { index, song ->
                var dragDistance by remember(index, song.id) { mutableFloatStateOf(0f) }
                val active = index == currentIndex
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(if (active) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surface)
                        .alpha(if (index < currentIndex && !active) 0.58f else 1f)
                        .nameActions(
                            "${song.title}\n${song.artist}",
                            onClick = { onSelect(song) },
                            onLongClick = { onMore(song) },
                            longClickLabel = "更多操作",
                        )
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    AlbumArtwork(
                        song.accent,
                        Modifier.size(SonaUi.listCoverSize),
                        artworkUrl = song.artworkUrl,
                        shape = SonaUi.coverShapeIn(SonaUi.listCoverSize),
                    )
                    Column(
                        modifier = Modifier.weight(1f).padding(start = 16.dp, end = 8.dp),
                    ) {
                        Text(
                            song.title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            song.artist,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    if (!dynamicQueue) Icon(
                        Icons.Rounded.DragHandle,
                        // 本调用末尾已有 contentDescription = "拖动手柄排序"，这里不能再加一个。
                        modifier = Modifier.size(48.dp).semantics {
                            customActions = buildList {
                                if (index > 0) add(CustomAccessibilityAction("上移") { onMove(index, index - 1); true })
                                if (index < songs.lastIndex) add(CustomAccessibilityAction("下移") { onMove(index, index + 1); true })
                            }
                        }.pointerInput(song.id, index, songs.size) {
                            detectDragGestures(onDragEnd = { dragDistance = 0f }, onDragCancel = { dragDistance = 0f }) { change, drag ->
                                change.consume()
                                dragDistance += drag.y
                                if (abs(dragDistance) > 52.dp.toPx()) {
                                    val target = (index + if (dragDistance > 0) 1 else -1).coerceIn(songs.indices)
                                    if (target != index) onMove(index, target)
                                    dragDistance = 0f
                                }
                            }
                        },
                        contentDescription = "拖动手柄排序",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}
