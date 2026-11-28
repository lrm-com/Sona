package com.sona.music.ui.screens

import com.sona.music.ui.state.LocalSongSelection

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Sort
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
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
import com.sona.music.ui.components.SharedDetailHeaderLayout
import com.sona.music.ui.components.rememberSharedHeaderState
import com.sona.music.ui.components.DetailOverflowMenu
import com.sona.music.ui.components.DetailListView
import com.sona.music.ui.components.DetailTopBar
import com.sona.music.ui.components.DetailSearchPage
import com.sona.music.ui.components.SearchPromptHint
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
    collectionVisible: Boolean = false,
    collected: Boolean = false,
    collectionBusy: Boolean = false,
    collectionKnown: Boolean = true,
    onCollection: () -> Unit = {},
    deletable: Boolean = false,
    onDeletePlaylist: () -> Unit = {},
) {
    val listState = rememberLazyListState()
    val sharedHeader = rememberSharedHeaderState()
    var confirmDelete by rememberSaveable { mutableStateOf(false) }
    // Full-page in-detail search (方案A): query lives on page.filter, this only flips the shell.
    var pageSearch by rememberSaveable { mutableStateOf(false) }
    BackHandler(enabled = pageSearch) { pageSearch = false }
    val collectionLabel = when {
        collectionBusy -> "正在同步收藏…"
        !collectionKnown -> "检查收藏状态"
        collected -> "已收藏"
        else -> "收藏歌单"
    }
    DetailArtworkTheme(playlist.artworkUrl) {
        val background = MaterialTheme.colorScheme.background
        val isDefaultFavorite = playlist.title.contains("默认收藏")
        val isLiked = playlist.kind == PlaylistKind.LIKED || playlist.title == "我喜欢"
        val fallbackIcon = when {
            isDefaultFavorite -> Icons.Rounded.Star
            isLiked -> Icons.Rounded.Favorite
            else -> Icons.Rounded.MusicNote
        }
        if (pageSearch) {
            // 空查询占位（现状会把整份歌单倒进搜索页）；输入关键词后才展示过滤结果。
            val typed = searchQuery.isNotBlank()
            DetailSearchPage(
                query = searchQuery,
                onQueryChange = onSearchQueryChange,
                placeholder = "在歌单中搜索",
                summary = when {
                    !typed -> "搜索本歌单歌曲"
                    songs.isEmpty() -> "没有匹配的歌曲"
                    else -> "找到 ${songs.size} 首歌曲"
                },
                onExit = { pageSearch = false },
            ) {
                if (!typed) SearchPromptHint("搜索本歌单歌曲")
                else DetailListView(
                    songs = songs, isLoading = isLoading, isLoadingMore = isLoadingMore, hasMore = hasMore,
                    error = error, onRetry = onRetry,
                    content = { SongListItems(songs, { index -> onPlaySong(songs[index]) }, onMoreSong,
                        showAlbumColumn = false, showDuration = false, highlightIndex = it, cardStyle = true) },
                    modifier = Modifier.fillMaxSize(), listState = listState, currentSongId = currentSongId,
                    emptyText = "没有匹配的歌曲",
                    showColumnHeader = false, showAlbumColumn = false, showDuration = false,
                )
            }
        } else SharedDetailHeaderLayout(
            state = sharedHeader,
            header = { height, progress ->
                ImmersiveCoverHeader(fallbackIcon = fallbackIcon, collapseProgress = progress, headerHeight = height) {
                    Text(playlist.title, style = MaterialTheme.typography.headlineSmall, color = Color.White,
                        maxLines = 2, textAlign = androidx.compose.ui.text.style.TextAlign.Center, overflow = TextOverflow.Ellipsis)
                    if (playlist.creatorName.isNotBlank()) Text(playlist.creatorName,
                        style = MaterialTheme.typography.bodyLarge, color = Color.White.copy(alpha = 0.86f),
                        maxLines = 1, textAlign = androidx.compose.ui.text.style.TextAlign.Center, overflow = TextOverflow.Ellipsis)
                    FlowRow(Modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        playlist.tags.take(4).forEach { DetailPill(it) }
                        if (playlist.playCount > 0) DetailPill("${compactCount(playlist.playCount)} 播放")
                        if (playlist.collectCount > 0) DetailPill("${compactCount(playlist.collectCount)} 收藏")
                    }
                    FlowRow(Modifier.fillMaxWidth().padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally)) {
                        Button(onClick = onPlayAll, enabled = songs.isNotEmpty() && LocalSongSelection.current?.state?.active != true,
                            modifier = Modifier.widthIn(min = 160.dp).heightIn(min = 48.dp),
                            colors = androidx.compose.material3.ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color.Black)) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                            Text("播放")
                        }
                    }
                }
            },
            chrome = {},
            topBar = { progress ->
                DetailTopBar(listState, playlist.title, onBack, collapseProgress = progress,
                    searchQuery = searchQuery, onSearch = { pageSearch = true },
                    actions = {
                        // 收藏歌单是本页主操作：进顶栏（忙碌态禁用），不再挤在标题区，
                        // 也不再在 ⋮ 里重复一份。自建歌单另给删除入口。
                        if (collectionVisible) {
                            IconButton(onClick = onCollection, enabled = !collectionBusy) {
                                Icon(
                                    if (collected) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                                    contentDescription = collectionLabel,
                                )
                            }
                        }
                        if (deletable) {
                            IconButton(onClick = { confirmDelete = true }) {
                                Icon(Icons.Rounded.Delete, contentDescription = "删除歌单")
                            }
                        }
                    })
            },
        ) {
            DetailListView(
                songs = songs, isLoading = isLoading, isLoadingMore = isLoadingMore, hasMore = hasMore,
                error = error, onRetry = onRetry,
                content = { SongListItems(songs, { index -> onPlaySong(songs[index]) }, onMoreSong,
                    showAlbumColumn = false, showDuration = false, highlightIndex = it, cardStyle = true) },
                modifier = Modifier.fillMaxSize(), listState = listState, currentSongId = currentSongId,
                emptyText = "这个歌单暂时没有可显示的歌曲",
                showColumnHeader = false, showAlbumColumn = false, showDuration = false,
                headerCollapsed = sharedHeader.fraction > 0f, onBackToTop = sharedHeader::expand,
                header = { PlaylistInfoBlock(playlist, songs) },
            )
        }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("删除歌单？") },
            text = { Text("将删除“${playlist.title}”，其中的歌曲会一并从你的歌单移除，此操作不可恢复。") },
            confirmButton = {
                TextButton(onClick = {
                    confirmDelete = false
                    onDeletePlaylist()
                }) { Text("删除") }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("取消") } },
        )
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
