package com.sona.music.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.sona.music.model.Song
import com.sona.music.ui.components.AlbumArtwork
import com.sona.music.ui.components.SonaCircularProgressIndicator
import com.sona.music.ui.components.SongRow

enum class SongCollectionKind { ARTIST, ALBUM }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SongCollectionScreen(
    kind: SongCollectionKind,
    seedSong: Song,
    songs: List<Song>,
    isLoading: Boolean,
    error: String?,
    onBack: () -> Unit,
    onPlaySong: (Song) -> Unit,
    onMoreSong: (Song) -> Unit,
    onPlayAll: () -> Unit,
) {
    val title = if (kind == SongCollectionKind.ARTIST) seedSong.artist else seedSong.album.ifBlank { "未知专辑" }
    val albumArtist = seedSong.albumArtist.ifBlank { seedSong.artist.takeIf { kind == SongCollectionKind.ALBUM }.orEmpty() }
        .ifBlank { songs.firstOrNull { it.albumArtist.isNotBlank() }?.albumArtist.orEmpty() }
    val releaseDate = seedSong.releaseDate.takeUnless { it.isBlank() || it == "0" }
        ?: songs.firstOrNull { it.releaseDate.isNotBlank() && it.releaseDate != "0" }?.releaseDate.orEmpty()
    val albumDescription = seedSong.albumDescription.ifBlank {
        songs.firstOrNull { it.albumDescription.isNotBlank() }?.albumDescription.orEmpty()
    }
    val albumArtworkUrl = seedSong.artworkUrl ?: songs.firstOrNull { !it.artworkUrl.isNullOrBlank() }?.artworkUrl
    val totalDuration = totalDurationLabel(songs)
    val subtitle = when {
        isLoading -> "正在从酷狗加载"
        songs.isNotEmpty() -> {
            val base = "${songs.size} 首歌曲"
            if (kind == SongCollectionKind.ALBUM) {
                listOf(releaseDate, base, albumArtist)
                    .filter { it.isNotBlank() }
                    .joinToString(" · ")
            } else {
                base
            }
        }
        else -> albumArtist
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(bottom = 20.dp),
    ) {
        item {
            TopAppBar(
                title = { Text(if (kind == SongCollectionKind.ARTIST) "艺术家" else "专辑") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "返回")
                    }
                },
            )
        }
        item {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 18.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AlbumArtwork(
                    accent = seedSong.accent,
                    artworkUrl = albumArtworkUrl,
                    modifier = Modifier.size(132.dp),
                )
                Column(Modifier.weight(1f).padding(start = 18.dp)) {
                    Icon(
                        imageVector = if (kind == SongCollectionKind.ARTIST) Icons.Rounded.Person else Icons.Rounded.Album,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp),
                    )
                    Text(
                        text = title,
                        style = MaterialTheme.typography.headlineSmall,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 6.dp),
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 4.dp),
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Button(
                        onClick = onPlayAll,
                        enabled = songs.isNotEmpty(),
                        modifier = Modifier.padding(top = 12.dp),
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                        Text("播放")
                    }
                }
            }
        }
        if (kind == SongCollectionKind.ALBUM) {
            val hasAlbumInfo = albumArtist.isNotBlank() ||
                releaseDate.isNotBlank() ||
                totalDuration.isNotBlank() ||
                albumDescription.isNotBlank()
            if (hasAlbumInfo) item {
                Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 10.dp)) {
                    Text(
                        "专辑信息",
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.padding(bottom = 8.dp),
                    )
                    if (albumArtist.isNotBlank()) {
                        AlbumInfoLine("专辑艺人", albumArtist)
                    }
                    if (songs.isNotEmpty()) {
                        AlbumInfoLine("歌曲数量", "${songs.size} 首")
                    }
                    if (totalDuration.isNotBlank()) {
                        AlbumInfoLine("总时长", totalDuration)
                    }
                    if (releaseDate.isNotBlank()) {
                        AlbumInfoLine("发行日期", releaseDate)
                    }
                    if (albumDescription.isNotBlank()) {
                        Text(
                            "专辑介绍",
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.padding(top = 14.dp, bottom = 6.dp),
                        )
                        Text(
                            albumDescription,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 5,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
        item {
            Text(
                text = "歌曲",
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 8.dp),
            )
        }
        if (isLoading) {
            item {
                Box(Modifier.fillMaxWidth().padding(36.dp), contentAlignment = Alignment.Center) {
                    SonaCircularProgressIndicator()
                }
            }
        } else if (songs.isEmpty()) {
            item {
                Text(
                    text = error ?: "暂时没有可显示的歌曲",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 20.dp),
                )
            }
        }
        items(songs.size) { index ->
            val song = songs[index]
            SongRow(
                song = song,
                showIndex = index + 1,
                onClick = { onPlaySong(song) },
                onMore = { onMoreSong(song) },
            )
        }
    }
}

private fun totalDurationLabel(songs: List<Song>): String {
    val totalSeconds = songs.sumOf { durationSeconds(it.duration) }
    if (totalSeconds <= 0) return ""
    val hours = totalSeconds / 3600
    val minutes = (totalSeconds % 3600) / 60
    return if (hours > 0) "${hours} 小时 ${minutes} 分钟" else "${minutes.coerceAtLeast(1)} 分钟"
}

private fun durationSeconds(value: String): Long {
    val parts = value.split(':').mapNotNull { it.toLongOrNull() }
    return when (parts.size) {
        2 -> parts[0] * 60 + parts[1]
        3 -> parts[0] * 3600 + parts[1] * 60 + parts[2]
        else -> 0
    }
}

@Composable
private fun AlbumInfoLine(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(0.34f),
        )
        Text(
            value,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(0.66f),
        )
    }
}
