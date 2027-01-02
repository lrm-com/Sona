// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 lrm-com

package com.sona.music.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LibraryAdd
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.QueuePlayNext
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.sona.music.model.Song

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun SongActionSheet(
    song: Song,
    onPlay: () -> Unit,
    onPlayNext: () -> Unit,
    onAddToQueue: () -> Unit,
    onAddToPlaylist: () -> Unit,
    onArtist: () -> Unit,
    onAlbum: () -> Unit,
    onProperties: () -> Unit,
    onShare: () -> Unit,
    // 仅在自建歌单页面内出现（EchoMusic /playlist/tracks/del 的前端入口）。
    onRemoveFromPlaylist: (() -> Unit)? = null,
) {
    Column(
        Modifier
            .fillMaxWidth()
            .heightIn(max = 680.dp)
            .verticalScroll(rememberScrollState())
            .padding(bottom = 16.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AlbumArtwork(song.accent, Modifier.size(88.dp), artworkUrl = song.artworkUrl)
            Column(Modifier.weight(1f).padding(start = 16.dp)) {
                Text(
                    song.title,
                    style = MaterialTheme.typography.titleLarge,
                    maxLines = 1,
                    modifier = Modifier.fillMaxWidth().basicMarquee(),
                )
                Text(
                    song.artist,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    modifier = Modifier.fillMaxWidth().basicMarquee(),
                )
                Text(
                    listOf(song.album, song.duration).filter(String::isNotBlank).joinToString(" · "),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    modifier = Modifier.fillMaxWidth().basicMarquee(),
                )
            }
        }
        HorizontalDivider()
        SongAction(Icons.Rounded.PlayArrow, "播放", onPlay)
        SongAction(Icons.Rounded.QueuePlayNext, "下一首播放", onPlayNext)
        SongAction(Icons.Rounded.PlaylistAdd, "加入播放列表", onAddToQueue)
        SongAction(Icons.Rounded.LibraryAdd, "添加到歌单", onAddToPlaylist)
        if (onRemoveFromPlaylist != null) SongAction(Icons.Rounded.Delete, "从歌单移除", onRemoveFromPlaylist)
        SongAction(Icons.Rounded.Person, "查看艺术家", onArtist)
        SongAction(Icons.Rounded.Album, "查看专辑", onAlbum)
        SongAction(Icons.Rounded.Info, "歌曲属性", onProperties)
        SongAction(Icons.Rounded.Share, "分享", onShare)
    }
}

@Composable
private fun SongAction(icon: ImageVector, title: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(24.dp))
        Text(
            title,
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.padding(start = 20.dp),
        )
    }
}

@Composable
fun SongPropertiesDialog(song: Song, onDismiss: () -> Unit) {
    val year = Regex("(?:19|20)\\d{2}").find(song.releaseDate)?.value.orEmpty().ifBlank { "未知" }
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = { SonaTextButton(onClick = onDismiss) { Text("确定") } },
        title = { Text("歌曲属性") },
        text = {
            Column(
                Modifier
                    .fillMaxWidth()
                    .heightIn(max = 600.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                SongPropertyField("名称", song.title)
                SongPropertyField("专辑", song.album.ifBlank { "未知专辑" })
                SongPropertyField("艺术家", song.artist.ifBlank { "未知艺术家" })
                SongPropertyField("专辑艺术家", song.albumArtist.ifBlank { "未知" })
                SongPropertyField("流派", song.genre.ifBlank { "未知" })
                SongPropertyField("年份", year)
                SongPropertyField("发行日期", song.releaseDate.ifBlank { "未知" })
                SongPropertyField("音轨", song.trackNumber.ifBlank { "未知" })
                HorizontalDivider()
                SongPropertyField("歌曲 ID", song.id.ifBlank { "未知" })
                SongPropertyField("MixSongID", song.mixSongId.takeIf { it > 0 }?.toString() ?: "未提供")
                SongPropertyField("艺术家 ID", song.artistId.takeIf { it > 0 }?.toString() ?: "未提供")
                SongPropertyField("专辑 ID", song.albumId.takeIf { it > 0 }?.toString() ?: "未提供")
                SongPropertyField("文件 Hash", song.hash.ifBlank { "未提供" })
            }
        },
    )
}

@Composable
private fun SongPropertyField(label: String, value: String) {
    OutlinedTextField(
        value = value,
        onValueChange = {},
        label = { Text(label) },
        readOnly = true,
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
    )
}
