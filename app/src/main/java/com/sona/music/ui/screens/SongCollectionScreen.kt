package com.sona.music.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.ViewList
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedScroll.NestedScrollConnection
import androidx.compose.ui.input.nestedScroll.NestedScrollSource
import androidx.compose.ui.input.nestedScroll.nestedScroll
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.offset
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import com.sona.music.model.Song
import com.sona.music.ui.components.AlbumArtwork
import com.sona.music.ui.components.DetailListView
import com.sona.music.ui.components.DetailTopBar
import com.sona.music.ui.components.ExpandableText
import com.sona.music.ui.components.DetailArtworkTheme
import com.sona.music.ui.components.HeaderCollapsePolicy
import com.sona.music.ui.components.ImmersiveCoverHeader
import com.sona.music.ui.components.ListEmptyState
import com.sona.music.ui.components.SonaCircularProgressIndicator
import com.sona.music.ui.components.SongListItems
import com.sona.music.ui.components.SongListSearchField

enum class SongCollectionKind { ARTIST, ALBUM }

/** 「歌曲 / 专辑」分区标题行的固定高度：两个 Tab 共用，切 Tab 时布局不跳。 */
private val CollectionSectionHeight = 56.dp

/** 共享折叠头部基准高度（与 ImmersiveCoverHeader 一致）。 */
private val CollectionHeaderHeight = 440.dp

/** 歌手页 Tab：歌曲 / 专辑。 */
enum class CollectionTab { SONGS, ALBUMS }

/** 专辑展示形态：封面网格（默认）/ 纵向行列表。 */
enum class AlbumView { GRID, LIST }

/**
 * 歌手/专辑详情页。
 *
 * 「歌曲 / 专辑」（以及专辑网格/列表）共享同一个折叠头部：封面位置与头部折叠进度
 * 是页面级共享状态，切换 Tab 时头部不跳动；歌曲列表、专辑网格、专辑列表各自持有
 * 独立滚动位置。Tab、搜索框和歌曲列头依次吸顶，不互相顶走。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SongCollectionScreen(
    kind: SongCollectionKind,
    seedSong: Song,
    songs: List<Song>,
    isLoading: Boolean,
    error: String?,
    isLoadingMore: Boolean = false,
    hasMore: Boolean = false,
    currentSongId: String? = null,
    songCount: Int = songs.size,
    searchQuery: String = "",
    onSearchQueryChange: (String) -> Unit = {},
    tab: CollectionTab = CollectionTab.SONGS,
    onTabChange: (CollectionTab) -> Unit = {},
    albums: List<Song> = emptyList(),
    albumsLoading: Boolean = false,
    albumsError: String? = null,
    albumCount: Int = 0,
    albumView: AlbumView = AlbumView.GRID,
    onAlbumViewChange: (AlbumView) -> Unit = {},
    onOpenAlbum: (Song) -> Unit = {},
    headerArtworkUrl: String? = null,
    songsListState: LazyListState = rememberLazyListState(),
    albumsGridListState: LazyListState = rememberLazyListState(),
    albumsListListState: LazyListState = rememberLazyListState(),
    headerCollapsePx: Float = 0f,
    onHeaderCollapsePxChange: (Float) -> Unit = {},
    onRetry: () -> Unit = {},
    onBack: () -> Unit,
    onPlaySong: (Song) -> Unit,
    onMoreSong: (Song) -> Unit,
    onPlayAll: () -> Unit,
) {
    val title = if (kind == SongCollectionKind.ARTIST) seedSong.artist else seedSong.album.ifBlank { "未知专辑" }
    val isArtist = kind == SongCollectionKind.ARTIST
    val albumArtist = seedSong.albumArtist.ifBlank { seedSong.artist.takeIf { kind == SongCollectionKind.ALBUM }.orEmpty() }
        .ifBlank { songs.firstOrNull { it.albumArtist.isNotBlank() }?.albumArtist.orEmpty() }
    val releaseDate = seedSong.releaseDate.takeUnless { it.isBlank() || it == "0" }
        ?: songs.firstOrNull { it.releaseDate.isNotBlank() && it.releaseDate != "0" }?.releaseDate.orEmpty()
    val albumDescription = seedSong.albumDescription.ifBlank {
        songs.firstOrNull { it.albumDescription.isNotBlank() }?.albumDescription.orEmpty()
    }
    val artworkFallback = seedSong.artworkUrl ?: songs.firstOrNull { !it.artworkUrl.isNullOrBlank() }?.artworkUrl
    // 歌手头像缺失时使用中性占位，绝不把歌曲的专辑封面当作歌手头像。
    val albumArtworkUrl = if (isArtist) headerArtworkUrl?.takeIf { it.isNotBlank() } else artworkFallback
    val totalDuration = totalDurationLabel(songs)
    val showAlbums = isArtist && tab == CollectionTab.ALBUMS
    val subtitle = when {
        isLoading -> "正在从酷狗加载"
        showAlbums -> albumCount.takeIf { it > 0 }?.let { "共 $it 张专辑" }.orEmpty()
        isArtist -> songCount.takeIf { it > 0 }?.let { "$it 首歌曲" }.orEmpty()
        else -> albumArtist
    }
    // 歌曲 / 专辑网格 / 专辑列表各自持有滚动状态，互不串扰。
    val listState = when {
        showAlbums && albumView == AlbumView.GRID -> albumsGridListState
        showAlbums -> albumsListListState
        else -> songsListState
    }

    DetailArtworkTheme(albumArtworkUrl) {
        val background = MaterialTheme.colorScheme.background
        val density = LocalDensity.current
        val screenWidth = LocalConfiguration.current.screenWidthDp
        val albumColumns = (((screenWidth - 32) / 180).coerceAtLeast(2)).coerceAtMost(5)
        val statusBarPx = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
        val topBarPx = with(density) { (statusBarPx + DetailTopBarStrip).toPx() }
        val headerBasePx = with(density) { CollectionHeaderHeight.toPx() }
        // 头部最多折叠到只剩顶栏高度：完全收起时 Tab 区正好落在顶栏下方。
        val headerRangePx = (headerBasePx - topBarPx).coerceAtLeast(1f)
        val collapseFraction = (headerCollapsePx / headerRangePx).coerceIn(0f, 1f)
        val currentCollapse by rememberUpdatedState(headerCollapsePx)
        val currentChange by rememberUpdatedState(onHeaderCollapsePxChange)

        // 共享头部折叠：手指上滑先收起头部（列表相位在其后）；
        // 手指下滑且列表到顶才展开头部。与 Tab 切换无关，头部不跳。
        val collapseConnection = remember(headerRangePx) {
            object : NestedScrollConnection {
                override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                    val consumed = HeaderCollapsePolicy.consumeCollapse(available.y, currentCollapse, headerRangePx)
                    if (consumed != 0f) {
                        currentChange(currentCollapse - consumed)
                        return Offset(0f, consumed)
                    }
                    return Offset.Zero
                }

                override fun onPostScroll(
                    consumed: Offset,
                    available: Offset,
                    source: NestedScrollSource,
                ): Offset {
                    val eaten = HeaderCollapsePolicy.consumeExpand(available.y, currentCollapse)
                    if (eaten != 0f) {
                        currentChange(currentCollapse - eaten)
                        return Offset(0f, eaten)
                    }
                    return Offset.Zero
                }
            }
        }

        Box(Modifier.fillMaxSize().background(background)) {
            Column(Modifier.fillMaxSize().nestedScroll(collapseConnection)) {
                // 共享折叠头部：外层高度随折叠收缩，内部 440dp 图层整体上移（视差）。
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(with(density) { (headerBasePx - headerCollapsePx).coerceAtLeast(topBarPx).toDp() })
                        .clipToBounds()
                        .draggable(
                            orientation = Orientation.Vertical,
                            state = rememberDraggableState { delta ->
                                currentChange(
                                    HeaderCollapsePolicy.dragTo(currentCollapse, delta, headerRangePx),
                                )
                            },
                        ),
                ) {
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .height(CollectionHeaderHeight),
                    ) {
                        Box(
                            Modifier
                                .fillMaxSize()
                                .clipToBounds()
                                .offset { IntOffset(0, -headerCollapsePx.roundToInt()) },
                        ) {
                            ImmersiveCoverHeader(
                                fallbackIcon = if (isArtist) Icons.Rounded.Person else Icons.Rounded.Album,
                                collapseProgress = collapseFraction,
                            ) {
                                Text(
                                    text = title,
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = Color.White,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                if (subtitle.isNotBlank()) {
                                    Text(
                                        text = subtitle,
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = Color.White.copy(alpha = 0.86f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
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
                        }
                    }
                }
                DetailListView(
                    songs = songs,
                    isLoading = isLoading,
                    isLoadingMore = isLoadingMore,
                    hasMore = hasMore,
                    error = if (showAlbums) null else error,
                    onRetry = onRetry,
                    content = {
                        if (showAlbums) {
                            if (albumsError != null) {
                                item(key = "albums-error") {
                                    Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                                        Text(albumsError, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        TextButton(onClick = onRetry) { Text("重试") }
                                    }
                                }
                            }
                            when {
                                albumsLoading && albums.isEmpty() -> item(key = "albums-loading") {
                                    Box(
                                        Modifier.fillMaxWidth().padding(vertical = 56.dp),
                                        contentAlignment = Alignment.Center,
                                    ) { SonaCircularProgressIndicator(Modifier.size(28.dp)) }
                                }
                                albums.isEmpty() -> item(key = "albums-empty") {
                                    ListEmptyState(
                                        message = albumsError ?: "没有找到相关专辑",
                                        subtitle = if (albumsError != null) "换个方式再试试" else "稍后再来看看",
                                    )
                                }
                                albumView == AlbumView.GRID -> albumGridItems(albums, albumColumns, onOpenAlbum)
                                else -> albumListItems(albums, onOpenAlbum)
                            }
                            if (albumsLoading && albums.isNotEmpty()) {
                                item(key = "albums-loading-more") {
                                    Box(Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
                                        SonaCircularProgressIndicator(Modifier.size(24.dp))
                                    }
                                }
                            }
                        } else {
                            SongListItems(
                                songs = songs,
                                onClick = { index -> onPlaySong(songs[index]) },
                                onMore = onMoreSong,
                                showAlbumColumn = isArtist,
                                showDuration = false,
                                highlightIndex = it,
                            )
                        }
                    },
                    modifier = Modifier.fillMaxSize(),
                    listState = listState,
                    currentSongId = currentSongId,
                    emptyText = "暂时没有可显示的歌曲",
                    showColumnHeader = !showAlbums,
                    showAlbumColumn = isArtist,
                    showDuration = false,
                    empty = if (showAlbums) false else songs.isEmpty(),
                    showSkeleton = !showAlbums && isLoading && songs.isEmpty(),
                    showFooter = !showAlbums && songs.isNotEmpty(),
                    locateEnabled = !showAlbums,
                    stickyTopFirst = true,
                    stickyUnderTopBar = false,
                    header = {
                        Column(Modifier.fillMaxWidth()) {
                            if (kind == SongCollectionKind.ALBUM) {
                                val hasAlbumInfo = releaseDate.isNotBlank() ||
                                    totalDuration.isNotBlank() ||
                                    albumDescription.isNotBlank() ||
                                    songs.isNotEmpty()
                                if (hasAlbumInfo) {
                                    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp)) {
                                        Text(
                                            "专辑信息",
                                            style = MaterialTheme.typography.titleLarge,
                                            modifier = Modifier.padding(bottom = 8.dp),
                                        )
                                        if (songs.isNotEmpty()) AlbumInfoLine("歌曲数量", "$songCount 首")
                                        if (totalDuration.isNotBlank()) AlbumInfoLine("总时长", totalDuration)
                                        if (releaseDate.isNotBlank()) AlbumInfoLine("发行日期", releaseDate)
                                        if (albumDescription.isNotBlank()) {
                                            Text(
                                                "专辑介绍",
                                                style = MaterialTheme.typography.titleMedium,
                                                modifier = Modifier.padding(top = 14.dp, bottom = 6.dp),
                                            )
                                            ExpandableText(
                                                albumDescription,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                collapsedLines = 5,
                                                modifier = Modifier.fillMaxWidth(),
                                            )
                                        }
                                    }
                                }
                            }
                            // 「歌曲」与「专辑」两栏用同一行结构 + 固定高度：
                            // 之前一个是纯 Text、一个是带 IconButton 的 Row，高度差十几 dp，
                            // 切 Tab 时整块内容会上下跳。
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 12.dp, bottom = 8.dp)
                                    .height(CollectionSectionHeight)
                                    .padding(horizontal = 16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = if (showAlbums) "专辑" else "歌曲",
                                    style = MaterialTheme.typography.titleLarge,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                                if (showAlbums) {
                                    if (albumCount > 0) {
                                        Text(
                                            "共 $albumCount 张",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(end = 4.dp),
                                        )
                                    }
                                    IconButton(onClick = {
                                        onAlbumViewChange(if (albumView == AlbumView.GRID) AlbumView.LIST else AlbumView.GRID)
                                    }) {
                                        Icon(
                                            imageVector = if (albumView == AlbumView.GRID) Icons.Rounded.ViewList else Icons.Rounded.GridView,
                                            contentDescription = if (albumView == AlbumView.GRID) "列表视图" else "网格视图",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        }
                    },
                    stickyTop = if (isArtist) {
                        {
                            Column(Modifier.fillMaxWidth()) {
                                TabRow(
                                    selectedTabIndex = tab.ordinal,
                                    containerColor = background,
                                    contentColor = MaterialTheme.colorScheme.primary,
                                ) {
                                    CollectionTab.entries.forEach { current ->
                                        Tab(
                                            selected = tab == current,
                                            onClick = { onTabChange(current) },
                                            text = { Text(if (current == CollectionTab.SONGS) "歌曲" else "专辑") },
                                        )
                                    }
                                }
                                SongListSearchField(
                                    query = searchQuery,
                                    onQueryChange = onSearchQueryChange,
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                                    placeholder = if (showAlbums) "在专辑中搜索" else "在歌曲中搜索",
                                )
                            }
                        }
                    } else {
                        null
                    },
                )
            }
            DetailTopBar(
                listState = listState,
                title = title,
                onBack = onBack,
                collapseProgress = collapseFraction,
            )
        }
    }
}

/** 顶栏条带高度（不含状态栏）：共享头部折叠的最小保留高度。 */
internal val DetailTopBarStrip = 64.dp

/** 专辑封面网格：不用 LazyVerticalGrid，按行手动分块以避免嵌套滚动冲突。 */
private fun LazyListScope.albumGridItems(
    albums: List<Song>,
    columns: Int,
    onOpenAlbum: (Song) -> Unit,
) {
    albums.chunked(columns).forEachIndexed { rowIndex, row ->
        item(key = "album-row-$rowIndex") {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                row.forEach { album ->
                    AlbumCard(
                        album = album,
                        onClick = { onOpenAlbum(album) },
                        modifier = Modifier.weight(1f),
                    )
                }
                repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

private fun LazyListScope.albumListItems(albums: List<Song>, onOpenAlbum: (Song) -> Unit) {
    items(albums.size, key = { "album-${albums[it].id}" }) { index ->
        AlbumRow(album = albums[index], onClick = { onOpenAlbum(albums[index]) })
    }
}

@Composable
private fun AlbumCard(album: Song, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Column(modifier.clickable(onClick = onClick)) {
        AlbumArtwork(
            accent = album.accent,
            modifier = Modifier.fillMaxWidth().aspectRatio(1f),
            artworkUrl = album.artworkUrl,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = album.title,
            style = MaterialTheme.typography.bodyMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = album.releaseDate.takeIf { it.isNotBlank() && it != "0" } ?: album.artist,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun AlbumRow(album: Song, onClick: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AlbumArtwork(
            accent = album.accent,
            modifier = Modifier.size(52.dp),
            artworkUrl = album.artworkUrl,
        )
        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
            Text(
                text = album.title,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(3.dp))
            Text(
                text = listOf(
                    album.artist,
                    album.releaseDate.takeIf { it.isNotBlank() && it != "0" },
                ).filterNotNull().joinToString(" · ").ifBlank { "未知歌手" },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Icon(
            imageVector = Icons.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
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
