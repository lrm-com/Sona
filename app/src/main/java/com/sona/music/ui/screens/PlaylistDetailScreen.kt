package com.sona.music.ui.screens

import com.sona.music.ui.state.LocalSongSelection

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.style.TextOverflow
import java.time.Instant
import java.time.ZoneId
import com.sona.music.model.Playlist
import com.sona.music.model.PlaylistKind
import com.sona.music.model.Song
import com.sona.music.ui.components.SharedDetailHeaderLayout
import com.sona.music.ui.components.rememberSharedHeaderState
import com.sona.music.ui.components.DetailListView
import com.sona.music.ui.components.DetailTopBar
import com.sona.music.ui.components.DetailSearchPage
import com.sona.music.ui.components.SearchPromptHint
import com.sona.music.ui.components.ExpandableText
import com.sona.music.ui.components.DetailArtworkTheme
import com.sona.music.ui.components.ImmersiveCoverHeader
import com.sona.music.ui.components.SongListItems
import com.sona.music.ui.theme.GroupPosition
import com.sona.music.ui.theme.SonaUi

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
) {
    val listState = rememberLazyListState()
    val sharedHeader = rememberSharedHeaderState()
    // Full-page in-detail search (方案A): query lives on page.filter, this only flips the shell.
    var pageSearch by rememberSaveable { mutableStateOf(false) }
    // Leaving search must clear the filter too: the query lives upstream on page.filter,
    // so flipping only the shell kept the main list filtered after exit.
    BackHandler(enabled = pageSearch) {
        pageSearch = false
        onSearchQueryChange("")
    }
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
                onExit = {
                    pageSearch = false
                    onSearchQueryChange("")
                },
            ) {
                if (!typed) SearchPromptHint("搜索本歌单歌曲")
                else DetailListView(
                    songs = songs, isLoading = isLoading, isLoadingMore = isLoadingMore, hasMore = hasMore,
                    error = error, onRetry = onRetry,
                    content = { SongListItems(songs, { index -> onPlaySong(songs[index]) }, onMoreSong,
                        showAlbumColumn = false, showDuration = false, highlightIndex = it) },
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
                    // 收藏是本页主操作，放回沉浸封面的按钮组里（与播放并排），
                    // 折叠后仍可从右下角页面工具/更多菜单进入，顶栏只留返回/搜索。
                    FlowRow(
                        Modifier.fillMaxWidth().padding(top = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Button(onClick = onPlayAll, enabled = songs.isNotEmpty() && LocalSongSelection.current?.state?.active != true,
                            modifier = Modifier.widthIn(min = 148.dp).heightIn(min = 48.dp),
                            colors = androidx.compose.material3.ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color.Black)) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                            Text("播放")
                        }
                        // 折叠到 40% 之后封面已基本滚出屏幕：此时收藏交给顶栏星标，
                        // 封面这颗不再参与组合，避免同一页出现两个 "收藏歌单" 语义节点。
                        if (collectionVisible && progress < 0.4f) {
                            CollectionGlassButton(
                                label = collectionLabel,
                                collected = collected,
                                busy = collectionBusy,
                                onClick = onCollection,
                            )
                        }
                    }
                }
            },
            chrome = {},
            topBar = { progress ->
                DetailTopBar(listState, playlist.title, onBack, collapseProgress = progress,
                    searchQuery = searchQuery, onSearch = { pageSearch = true },
                    actions = {
                        // 沉浸封面上有玻璃收藏按钮（CollectionGlassButton），但封面一折叠就
                        // 滚出屏幕、连语义节点都不可见。顶栏星标只在**折叠后**出现，
                        // 与封面上那颗互斥——同时出现会变成两个"收藏歌单"入口（重复 + 歧义）。
                        if (collectionVisible && progress > 0.4f) {
                            IconButton(onClick = onCollection, enabled = !collectionBusy) {
                                // 不显式给 tint：DetailTopBar 会把 actionIconContentColor 写进
                                // LocalContentColor，随折叠进度在白色与 onSurface 之间过渡。
                                Icon(
                                    if (collected) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                                    contentDescription = collectionLabel,
                                )
                            }
                        }
                    })
            },
        ) {
            DetailListView(
                songs = songs, isLoading = isLoading, isLoadingMore = isLoadingMore, hasMore = hasMore,
                error = error, onRetry = onRetry,
                content = { SongListItems(songs, { index -> onPlaySong(songs[index]) }, onMoreSong,
                    showAlbumColumn = false, showDuration = false, highlightIndex = it) },
                modifier = Modifier.fillMaxSize(), listState = listState, currentSongId = currentSongId,
                emptyText = "这个歌单暂时没有可显示的歌曲",
                showColumnHeader = false, showAlbumColumn = false, showDuration = false,
                headerCollapsed = sharedHeader.fraction > 0f, onBackToTop = sharedHeader::expand,
                header = { PlaylistInfoBlock(playlist, songs) },
            )
        }
    }

}

/**
 * 沉浸封面上的玻璃收藏按钮：与白色"播放"按钮并排，低透明白底 + 白色内容，
 * 与封面渐变融合；收藏态用实心星图标 + 主色描边表达。
 */
@Composable
private fun CollectionGlassButton(
    label: String,
    collected: Boolean,
    busy: Boolean,
    onClick: () -> Unit,
) {
    val interaction = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (pressed) 0.96f else 1f,
        animationSpec = androidx.compose.animation.core.spring(dampingRatio = 1.1f, stiffness = 600f),
        label = "collectionButtonScale",
    )
    val alpha by androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (busy) 0.55f else 1f,
        animationSpec = androidx.compose.animation.core.tween(180),
        label = "collectionButtonAlpha",
    )
    Row(
        modifier = Modifier
            .heightIn(min = 48.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                this.alpha = alpha
            }
            .clip(RoundedCornerShape(percent = 50))
            .background(Color.White.copy(alpha = if (collected) 0.26f else 0.16f))
            .then(
                if (collected) Modifier.border(1.dp, Color.White.copy(alpha = 0.55f), RoundedCornerShape(percent = 50))
                else Modifier,
            )
            .clickable(
                interactionSource = interaction,
                indication = null,
                enabled = !busy,
                onClick = onClick,
            )
            .padding(horizontal = 18.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(
            if (collected) Icons.Rounded.Star else Icons.Rounded.StarBorder,
            contentDescription = label,
            tint = Color.White,
            modifier = Modifier.size(20.dp),
        )
        Text(label, style = MaterialTheme.typography.labelLarge, color = Color.White, maxLines = 1)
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
        shape = SonaUi.groupedShape(GroupPosition.MIDDLE),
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
