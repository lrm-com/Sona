package com.sona.music.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Sort
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import java.time.Instant
import java.time.ZoneId
import com.sona.music.model.Playlist
import com.sona.music.model.PlaylistKind
import com.sona.music.model.Song
import com.sona.music.ui.components.DetailListView
import com.sona.music.ui.components.DetailTopBar
import com.sona.music.ui.components.ExpandableText
import com.sona.music.ui.components.DetailArtworkTheme
import com.sona.music.ui.components.ImmersiveCoverHeader
import com.sona.music.ui.components.SongListItems
import com.sona.music.ui.components.SongListSearchField

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PlaylistDetailScreen(
    playlist: Playlist,
    songs: List<Song>,
    isLoading: Boolean,
    error: String?,
    isLoadingMore: Boolean = false,
    hasMore: Boolean = false,
    sortLabel: String,
    currentSongId: String? = null,
    searchQuery: String = "",
    onSearchQueryChange: (String) -> Unit = {},
    onRetry: () -> Unit,
    onBack: () -> Unit,
    onPlaySong: (Song) -> Unit,
    onMoreSong: (Song) -> Unit,
    onPlayAll: () -> Unit,
    onOpenSort: () -> Unit,
) {
    val listState = rememberLazyListState()
    DetailArtworkTheme(playlist.artworkUrl) {
        val background = MaterialTheme.colorScheme.background
        val isDefaultFavorite = playlist.title.contains("默认收藏")
        val isLiked = playlist.kind == PlaylistKind.LIKED || playlist.title == "我喜欢"
        val fallbackIcon = when {
            isDefaultFavorite -> Icons.Rounded.Star
            isLiked -> Icons.Rounded.Favorite
            else -> Icons.Rounded.MusicNote
        }
        Box(Modifier.fillMaxSize().background(background)) {
            DetailListView(
                songs = songs,
                isLoading = isLoading,
                isLoadingMore = isLoadingMore,
                hasMore = hasMore,
                error = error,
                onRetry = onRetry,
                content = {
                    SongListItems(
                        songs = songs,
                        onClick = { index -> onPlaySong(songs[index]) },
                        onMore = onMoreSong,
                        showAlbumColumn = false,
                        showDuration = false,
                        highlightIndex = it,
                    )
                },
                modifier = Modifier.fillMaxSize(),
                listState = listState,
                currentSongId = currentSongId,
                emptyText = "这个歌单暂时没有可显示的歌曲",
                showAlbumColumn = false,
                showDuration = false,
                header = {
                    Column(Modifier.fillMaxWidth()) {
                        ImmersiveCoverHeader(
                            fallbackIcon = fallbackIcon,
                            listState = listState,
                        ) {
                            Text(
                                playlist.title,
                                style = MaterialTheme.typography.headlineSmall,
                                color = Color.White,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (playlist.creatorName.isNotBlank()) {
                                Text(
                                    playlist.creatorName,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = Color.White.copy(alpha = 0.86f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            FlowRow(
                                modifier = Modifier.padding(top = 6.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                playlist.tags.take(4).forEach { tag ->
                                    DetailPill(tag)
                                }
                                if (playlist.playCount > 0) DetailPill("${compactCount(playlist.playCount)} 播放")
                                if (playlist.collectCount > 0) DetailPill("${compactCount(playlist.collectCount)} 收藏")
                            }
                            Box(Modifier.padding(top = 10.dp)) {
                                Button(
                                    onClick = onPlayAll,
                                    enabled = songs.isNotEmpty(),
                                ) {
                                    Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                                    Text("播放")
                                }
                            }
                        }
                        PlaylistInfoBlock(playlist = playlist, songs = songs)
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 12.dp, top = 10.dp, bottom = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("歌曲", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                            TextButton(onClick = onOpenSort) {
                                Icon(Icons.Rounded.Sort, contentDescription = null)
                                Text(sortLabel)
                            }
                        }
                    }
                },
                stickyTop = {
                    SongListSearchField(
                        query = searchQuery,
                        onQueryChange = onSearchQueryChange,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                        placeholder = "在歌单中搜索",
                    )
                },
            )
            DetailTopBar(
                listState = listState,
                title = playlist.title,
                onBack = onBack,
                actions = { IconButton(onClick = onRetry) { Icon(Icons.Rounded.Refresh, "刷新歌单") } },
            )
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
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text("歌单信息", style = MaterialTheme.typography.titleLarge)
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
            ExpandableText(
                description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                collapsedLines = 5,
                modifier = Modifier.fillMaxWidth(),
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
