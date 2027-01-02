// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 lrm-com

package com.sona.music.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Leaderboard
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.Alignment
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.unit.dp
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.layout.ContentScale
import coil.compose.AsyncImage
import com.sona.music.model.Song
import com.sona.music.model.Playlist
import com.sona.music.ui.components.SonaTopBar
import com.sona.music.ui.components.SonaTopBarSize
import com.sona.music.ui.components.PlaylistTile
import com.sona.music.ui.components.SectionHeader
import com.sona.music.ui.theme.GroupPosition
import com.sona.music.ui.theme.SonaUi
import com.sona.music.ui.components.SonaCircularProgressIndicator
import com.sona.music.ui.components.SongRow
import java.time.LocalDate
import androidx.compose.runtime.remember
import com.sona.music.ui.components.SonaIconButton

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    songs: List<Song>,
    playlists: List<Playlist>,
    isLoading: Boolean,
    usingFallback: Boolean,
    avatarUrl: String?,
    onPlaySong: (Song) -> Unit,
    onMoreSong: (Song) -> Unit,
    onRefresh: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenPlaylist: (Playlist) -> Unit,
    onOpenCharts: () -> Unit,
    onOpenProfile: () -> Unit,
    /**
     * 容器变换的**源侧**修饰符（`Modifier.sharedBounds`），由 SonaApp 在
     * SharedTransitionLayout 作用域内构造后传下来 —— 首页自己拿不到那个作用域。
     * 点开后整页会从这枚头像的边界长出来。
     */
    avatarSharedModifier: Modifier = Modifier,
    radioContent: @Composable () -> Unit,
) {
    val refreshState = rememberPullToRefreshState()
    // 大标题折叠：滚过 88dp（LARGE 档的标题行高度）就完全收成 64dp 小顶栏。
    val homeListState = rememberLazyListState()
    val collapseDistancePx = with(LocalDensity.current) { 88.dp.toPx() }
    val homeScrollProgress by remember(homeListState, collapseDistancePx) {
        derivedStateOf {
            if (homeListState.firstVisibleItemIndex > 0) 1f
            else (homeListState.firstVisibleItemScrollOffset / collapseDistancePx).coerceIn(0f, 1f)
        }
    }
    PullToRefreshBox(
        isRefreshing = isLoading,
        onRefresh = onRefresh,
        modifier = Modifier.fillMaxSize(),
        state = refreshState,
        indicator = {
            if (isLoading || refreshState.distanceFraction > 0f) {
                PullToRefreshDefaults.IndicatorBox(
                    state = refreshState,
                    isRefreshing = isLoading,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .statusBarsPadding()
                        .padding(top = 12.dp),
                    elevation = 0.dp,
                ) {
                    if (isLoading) {
                        SonaCircularProgressIndicator(Modifier.size(34.dp))
                    } else {
                        SonaCircularProgressIndicator(
                            modifier = Modifier.size(34.dp),
                            progress = { refreshState.distanceFraction },
                        )
                    }
                }
            }
        },
    ) {
        Column(Modifier.fillMaxSize()) {
            // 首页也用 SonaTopBar：标题/副标题/操作区与其余页面同构，滚动遮罩与无障碍语义一致。
            // 首页用 LARGE 档（152dp，标题 28sp）：随列表下滚折叠回 64dp 的小标题 ——
            // 这是 M3「大标题随滚动折叠」的招牌行为（canvas TOP_BAR_SIZES）。
            SonaTopBar(
                title = "Sona",
                subtitle = "听见热爱",
                size = SonaTopBarSize.LARGE,
                scrollProgress = homeScrollProgress,
                actions = {
                    SonaIconButton(onClick = onOpenSearch) {
                        Icon(Icons.Rounded.Search, contentDescription = "搜索")
                    }
            Box(
                modifier = Modifier
                    .size(48.dp)
                    // 涟漪随圆形裁剪（方形 Box 上的 clickable 会画出圆角矩形波纹）。
                    .clip(CircleShape)
                    .clickable(onClick = onOpenProfile),
                contentAlignment = Alignment.Center,
            ) {
                Surface(
                    modifier = Modifier.size(38.dp).then(avatarSharedModifier),
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                ) {
                    if (!avatarUrl.isNullOrBlank()) {
                        AsyncImage(
                            model = avatarUrl,
                            contentDescription = "我的",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                    } else {
                        Icon(
                            Icons.Rounded.Person,
                            contentDescription = "我的",
                            modifier = Modifier.padding(8.dp),
                        )
                    }
                }
            }
                },
            )
            LazyColumn(
                modifier = Modifier.weight(1f),
                state = homeListState,
                contentPadding = PaddingValues(bottom = 16.dp),
            ) {
        item(key = "personal-radio") { radioContent() }
        item {
            SectionHeader(
                title = if (usingFallback) "公开热门" else "为你推荐",
            )
        }
        if (isLoading && songs.isEmpty()) {
            item { Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) { SonaCircularProgressIndicator() } }
        }
        items(songs.take(4).size) { index ->
            val song = songs[index]
            SongRow(
                song,
                onClick = { onPlaySong(song) },
                onMore = { onMoreSong(song) },
                auxio = true,
                rowPosition = GroupPosition.of(index, songs.take(4).size),
            )
        }
        item(key = "charts-entry") {
            // m3e 分段列表里的一行：与上下歌曲行同样的外侧大圆角容器，不再是"裸行"。
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = SonaUi.groupedItemGap / 2)
                    .clip(SonaUi.groupedShape(GroupPosition.SINGLE))
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    .clickable(onClick = onOpenCharts)
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        Icons.Rounded.Leaderboard,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(24.dp),
                    )
                }
                Column(Modifier.weight(1f).padding(start = 12.dp)) {
                    Text("排行榜", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "飙升榜 · TOP500 · 新歌榜",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Icon(
                    Icons.Rounded.ChevronRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        item { SectionHeader("精选歌单") }
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                playlists.forEach { playlist ->
                    PlaylistTile(playlist, onClick = { onOpenPlaylist(playlist) }, modifier = Modifier.width(164.dp))
                }
            }
        }
        val trending = songs.drop(4).take(2)
        if (trending.isNotEmpty()) item { SectionHeader("更多推荐") }
        items(trending.size) { index ->
            val song = trending[index]
            SongRow(
                song,
                onClick = { onPlaySong(song) },
                onMore = { onMoreSong(song) },
                auxio = true,
                rowPosition = GroupPosition.of(index, trending.size),
            )
        }
            }
        }
    }
}
