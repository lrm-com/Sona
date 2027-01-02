// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 lrm-com

package com.sona.music.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.sona.music.data.BatchAddReport
import com.sona.music.model.Playlist
import com.sona.music.model.Song
import com.sona.music.ui.theme.SonaUi

@Composable
internal fun AddToPlaylistSheet(
    songs: List<Song>, playlists: List<Playlist>, isLoggedIn: Boolean, isLoading: Boolean,
    libraryLoading: Boolean, pendingPlaylistId: String?, report: BatchAddReport?, stopping: Boolean,
    onAdd: (Playlist) -> Unit, onLogin: () -> Unit, onDismiss: () -> Unit, onStop: () -> Unit,
) {
    Column(Modifier.fillMaxWidth().heightIn(max = LocalConfiguration.current.screenHeightDp.dp * 0.85f).navigationBarsPadding()) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
            Text("添加 ${songs.size} 首到歌单", style = MaterialTheme.typography.titleLarge)
            if (songs.size == 1) Text(songs.first().title, maxLines = 1, overflow = TextOverflow.Ellipsis,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            report?.let {
                Text(it.summary, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 8.dp))
                if (isLoading && it.total > 0) SonaLinearProgressIndicator(progress = { it.done.toFloat() / it.total },
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp))
                it.error?.let { error -> Text(error, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error) }
            }
        }
        HorizontalDivider()
        // Sheet opens fully expanded (skipPartiallyExpanded upstream), so the list fills
        // the space between header and footer instead of collapsing into them.
        LazyColumn(Modifier.weight(1f).fillMaxWidth()) {
            when {
                !isLoggedIn -> item { SonaTextButton(onClick = onLogin, modifier = Modifier.padding(16.dp)) { Text("登录后添加到歌单") } }
                playlists.isEmpty() && libraryLoading -> item { Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) { SonaCircularProgressIndicator() } }
                playlists.isEmpty() -> item { Text("没有可写的歌单：这里只显示自己的歌单与我喜欢", Modifier.padding(16.dp)) }
                else -> items(playlists, key = { it.listId }) { playlist ->
                    Row(Modifier.fillMaxWidth().nameActions(playlist.title, enabled = !isLoading, onClick = { onAdd(playlist) })
                        .padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                        // 56dp 圆角方形封面：跟主题的 coverShape 一致（外层统一裁剪）。
                        Box(Modifier.size(SonaUi.listCoverSize).clip(SonaUi.coverShapeIn(SonaUi.listCoverSize))) {
                            PlaylistArtwork(playlist, Modifier.fillMaxSize(), clipCorners = false)
                        }
                        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                            Text(playlist.title, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(if (pendingPlaylistId == playlist.id && report?.retry?.isNotEmpty() == true && !isLoading)
                                "点按只重试失败 / 未处理项" else "${playlist.songCount} 首", style = MaterialTheme.typography.bodySmall)
                        }
                        if (isLoading && pendingPlaylistId == playlist.id) SonaCircularProgressIndicator(Modifier.size(22.dp))
                    }
                }
            }
        }
        Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp), horizontalArrangement = Arrangement.End) {
            if (isLoading) SonaTextButton(onClick = onStop, enabled = !stopping) { Text(if (stopping) "正在完成当前批次…" else "停止后续批次") }
            SonaTextButton(onClick = onDismiss) { Text("关闭") }
        }
    }
}
