package com.sona.music.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Album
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
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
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
    onSelectMultiple: (() -> Unit)? = null,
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
        onSelectMultiple?.let { SongAction(Icons.Rounded.PlaylistAdd, "选择多首歌曲", it) }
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

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun SongPropertiesDialog(song: Song, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = { TextButton(onClick = onDismiss) { Text("好的") } },
        title = { Text(song.title, maxLines = 1, modifier = Modifier.fillMaxWidth().basicMarquee()) },
        text = {
            Column(
                Modifier
                    .fillMaxWidth()
                    .heightIn(max = 560.dp)
                    .verticalScroll(rememberScrollState()),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    AlbumArtwork(song.accent, Modifier.size(112.dp), artworkUrl = song.artworkUrl)
                    Column(Modifier.weight(1f).padding(start = 14.dp)) {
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
                            song.album.ifBlank { "未知专辑" },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            modifier = Modifier.fillMaxWidth().basicMarquee(),
                        )
                    }
                }
                PropertyLine("艺术家", song.artist)
                PropertyLine("专辑", song.album.ifBlank { "未知专辑" })
                PropertyLine("时长", song.duration)
                PropertyLine("歌曲 ID", song.mixSongId.takeIf { it > 0 }?.toString() ?: song.id)
                if (song.hash.isNotBlank()) PropertyLine("文件 Hash", song.hash.uppercase())
            }
        },
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun PropertyLine(label: String, value: String) {
    Column(Modifier.fillMaxWidth().padding(bottom = 12.dp)) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            text = value,
            style = MaterialTheme.typography.bodyLarge,
            maxLines = 1,
            modifier = Modifier.fillMaxWidth().basicMarquee(),
        )
    }
}
