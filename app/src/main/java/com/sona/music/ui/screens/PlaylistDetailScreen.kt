package com.sona.music.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Sort
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.TextButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import java.time.Instant
import java.time.ZoneId
import com.sona.music.model.Playlist
import com.sona.music.model.Song
import com.sona.music.ui.components.PlaylistArtwork
import com.sona.music.ui.components.SonaCircularProgressIndicator
import com.sona.music.ui.components.SongRow

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PlaylistDetailScreen(
    playlist: Playlist,
    songs: List<Song>,
    isLoading: Boolean,
    error: String?,
    sortLabel: String,
    onBack: () -> Unit,
    onPlaySong: (Song) -> Unit,
    onMoreSong: (Song) -> Unit,
    onPlayAll: () -> Unit,
    onOpenSort: () -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(bottom = 20.dp),
    ) {
        item {
            TopAppBar(
                title = { Text(playlist.title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "返回")
                    }
                },
            )
        }
        item {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                PlaylistArtwork(playlist, Modifier.size(124.dp))
                Column(Modifier.weight(1f).padding(start = 16.dp)) {
                    Text(playlist.title, style = MaterialTheme.typography.titleLarge, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Text(
                        playlistHeaderSubtitle(playlist, songs),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 6.dp),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    FlowRow(
                        modifier = Modifier.padding(top = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        playlist.tags.take(3).forEach { tag ->
                            DetailPill(tag)
                        }
                        if (playlist.playCount > 0) DetailPill("${compactCount(playlist.playCount)} 播放")
                        if (playlist.collectCount > 0) DetailPill("${compactCount(playlist.collectCount)} 收藏")
                    }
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
        item {
            PlaylistInfoBlock(playlist = playlist, songs = songs)
        }
        item {
            Row(
                modifier = Modifier.fillMaxWidth().padding(start = 20.dp, end = 12.dp, top = 10.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("歌曲", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                TextButton(onClick = onOpenSort) {
                    Icon(Icons.Rounded.Sort, contentDescription = null)
                    Text(sortLabel)
                }
            }
        }
        if (isLoading) {
            item {
                Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                    SonaCircularProgressIndicator()
                }
            }
        } else if (songs.isEmpty()) {
            item {
                Text(
                    error ?: "这个歌单暂时没有可显示的歌曲",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 18.dp),
                )
            }
        }
        items(songs.size) { index ->
            SongRow(songs[index], onClick = { onPlaySong(songs[index]) }, showIndex = index + 1, onMore = { onMoreSong(songs[index]) })
        }
    }
}

@Composable
private fun PlaylistInfoBlock(playlist: Playlist, songs: List<Song>) {
    val created = playlist.createdDate.ifBlank { epochDateLabel(playlist.createdAt).orEmpty() }
    val updated = playlist.updatedDate.ifBlank { epochDateLabel(playlist.updatedAt).orEmpty() }
    val recent = playlistDateLabel(songs).orEmpty()
    val duration = totalDurationLabel(songs)
    val description = playlist.description.ifBlank {
        playlist.subtitle.takeUnless {
            it in setOf("我喜欢", "创建歌单", "收藏", "收藏歌单", "酷狗推荐歌单")
        }.orEmpty()
    }
    if (
        created.isBlank() &&
        updated.isBlank() &&
        recent.isBlank() &&
        duration.isBlank() &&
        playlist.creatorName.isBlank() &&
        description.isBlank()
    ) return
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text("歌单信息", style = MaterialTheme.typography.titleLarge)
        if (playlist.creatorName.isNotBlank()) PlaylistInfoLine("创建者", playlist.creatorName)
        val count = playlist.songCount.takeIf { it > 0 } ?: songs.size.takeIf { it > 0 }
        if (count != null) PlaylistInfoLine("歌曲数量", "$count 首")
        if (duration.isNotBlank()) PlaylistInfoLine("总时长", duration)
        if (created.isNotBlank()) PlaylistInfoLine("创建时间", created)
        if (updated.isNotBlank()) PlaylistInfoLine("更新时间", updated)
        if (recent.isNotBlank()) PlaylistInfoLine("最近添加", recent)
        if (description.isNotBlank()) {
            Text(
                "歌单介绍",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(top = 8.dp),
            )
            Text(
                description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 5,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun PlaylistInfoLine(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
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

@Composable
private fun DetailPill(text: String) {
    Surface(
        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.52f),
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
        shape = RoundedCornerShape(6.dp),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

private fun playlistHeaderSubtitle(playlist: Playlist, songs: List<Song>): String =
    listOf(
        playlist.creatorName.takeIf(String::isNotBlank),
        (playlist.songCount.takeIf { it > 0 } ?: songs.size).takeIf { it > 0 }?.let { "$it 首歌曲" },
        playlist.subtitle.takeIf { it.isNotBlank() && it !in setOf("创建歌单", "收藏歌单", "收藏", "我喜欢") },
    ).filterNotNull().joinToString(" · ").ifBlank { playlist.subtitle }

private fun compactCount(value: Long): String = when {
    value >= 100_000_000L -> "%.1f".format(value / 100_000_000.0).removeSuffix(".0") + "亿"
    value >= 10_000L -> "%.1f".format(value / 10_000.0).removeSuffix(".0") + "万"
    else -> value.toString()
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

private fun playlistDateLabel(songs: List<Song>): String? {
    val seconds = songs.maxOfOrNull { it.addedAt }?.takeIf { it > 0 } ?: return null
    return epochDateLabel(seconds)
}

private fun epochDateLabel(value: Long): String? {
    val seconds = value.takeIf { it > 0 } ?: return null
    return Instant.ofEpochSecond(if (seconds > 10_000_000_000L) seconds / 1000L else seconds)
        .atZone(ZoneId.systemDefault())
        .toLocalDate()
        .toString()
}
