package com.sona.music.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Sort
import androidx.compose.material.icons.rounded.ViewList
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.sona.music.data.ArtistSongSort
import com.sona.music.model.Song
import com.sona.music.ui.components.*

enum class SongCollectionKind { ARTIST, ALBUM }
enum class CollectionTab { SONGS, ALBUMS }
enum class AlbumView { GRID, LIST }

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
    artistSort: ArtistSongSort = ArtistSongSort.NEW,
    onArtistSortChange: (ArtistSongSort) -> Unit = {},
    onOpenAlbum: (Song) -> Unit = {},
    headerArtworkUrl: String? = null,
    onRetry: () -> Unit = {},
    onRefresh: () -> Unit = onRetry,
    onBack: () -> Unit,
    onPlaySong: (Song) -> Unit,
    onMoreSong: (Song) -> Unit,
    onPlayAll: () -> Unit,
) {
    val isArtist = kind == SongCollectionKind.ARTIST
    val title = if (isArtist) seedSong.artist else seedSong.album.ifBlank { "未知专辑" }
    // Artist identity fixes from PR #1: never substitute a seed song's album artwork.
    val artwork = if (isArtist) headerArtworkUrl?.takeIf { it.isNotBlank() }
        else seedSong.artworkUrl ?: songs.firstOrNull { !it.artworkUrl.isNullOrBlank() }?.artworkUrl
    val songsState = rememberLazyListState()
    val albumGridState = rememberLazyListState()
    val albumRowsState = rememberLazyListState()
    val sharedHeader = rememberSharedHeaderState()
    val showAlbums = isArtist && tab == CollectionTab.ALBUMS
    val activeList = when {
        !showAlbums -> songsState
        albumView == AlbumView.GRID -> albumGridState
        else -> albumRowsState
    }
    val albumColumns = ((LocalConfiguration.current.screenWidthDp - 32) / 180).coerceIn(2, 5)
    var showSort by remember { mutableStateOf(false) }
    DetailArtworkTheme(artwork) {
        val background = MaterialTheme.colorScheme.background
        val rows: @Composable () -> Unit = {
            key(if (!showAlbums) "songs" else albumView.name) {
                DetailListView(
                    songs = songs,
                    isLoading = isLoading,
                    isLoadingMore = isLoadingMore,
                    hasMore = hasMore,
                    error = if (showAlbums) null else error,
                    onRetry = onRetry,
                    listState = activeList,
                    currentSongId = currentSongId,
                    emptyText = "暂时没有可显示的歌曲",
                    showColumnHeader = false,
                    showAlbumColumn = false,
                    showDuration = false,
                    empty = !showAlbums && songs.isEmpty(),
                    showSkeleton = !showAlbums && isLoading && songs.isEmpty(),
                    showFooter = !showAlbums && songs.isNotEmpty(),
                    locateEnabled = !showAlbums,
                    headerCollapsed = sharedHeader.fraction > 0f,
                    onBackToTop = sharedHeader::expand,
                    content = { highlight ->
                        if (showAlbums) {
                            if (albumsError != null) item(key = "albums-error") {
                                Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                                    Text(albumsError, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    TextButton(onClick = onRetry) { Text("重试") }
                                }
                            }
                            when {
                                albumsLoading && albums.isEmpty() -> item(key = "albums-loading") {
                                    Box(Modifier.fillMaxWidth().padding(40.dp), contentAlignment = Alignment.Center) {
                                        SonaCircularProgressIndicator(Modifier.size(28.dp))
                                    }
                                }
                                albums.isEmpty() && albumsError == null -> item(key = "albums-empty") {
                                    ListEmptyState("没有找到相关专辑", "换个关键词，或稍后再来看看")
                                }
                                albumView == AlbumView.GRID -> albumGridItems(albums, albumColumns, onOpenAlbum)
                                else -> albumListItems(albums, onOpenAlbum)
                            }
                            if (albumsLoading && albums.isNotEmpty()) item(key = "albums-more") {
                                Box(Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
                                    SonaCircularProgressIndicator(Modifier.size(24.dp))
                                }
                            }
                        } else {
                            SongListItems(songs, { onPlaySong(songs[it]) }, onMoreSong,
                                showAlbumColumn = false, showDuration = false, highlightIndex = highlight, showAlbumSubtitle = false)
                        }
                    },
                )
            }
        }
        if (isArtist) {
            SharedDetailHeaderLayout(
                state = sharedHeader,
                header = { height, progress ->
                    ImmersiveCoverHeader(fallbackIcon = Icons.Rounded.Person, collapseProgress = progress, headerHeight = height) {
                        CollectionTitle(title, "$songCount 首歌曲 · $albumCount 张专辑", songs.isNotEmpty(), onPlayAll)
                    }
                },
                chrome = {
                    Column(Modifier.fillMaxWidth().background(background)) {
                        SonaCategoryTabs(listOf("歌曲", "专辑"), tab.ordinal, { onTabChange(CollectionTab.entries[it]) })
                        SongListSearchField(
                            query = searchQuery,
                            onQueryChange = onSearchQueryChange,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                            placeholder = if (showAlbums) "在专辑中搜索" else "在歌曲中搜索",
                        )
                        // Same height for both tabs. All three chrome rows are a single pinned group.
                        Box(Modifier.fillMaxWidth().height(48.dp)) {
                            if (showAlbums) {
                                Row(Modifier.fillMaxSize().padding(start = 16.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Text("$albumCount 张专辑", style = MaterialTheme.typography.labelLarge, modifier = Modifier.weight(1f))
                                    IconButton(onClick = { onAlbumViewChange(if (albumView == AlbumView.GRID) AlbumView.LIST else AlbumView.GRID) }) {
                                        Icon(if (albumView == AlbumView.GRID) Icons.Rounded.ViewList else Icons.Rounded.GridView,
                                            contentDescription = if (albumView == AlbumView.GRID) "切换为专辑列表" else "切换为专辑网格")
                                    }
                                }
                            } else {
                                SongListColumnHeader(false, false, Modifier.align(Alignment.Center), background)
                                Box(Modifier.align(Alignment.CenterEnd)) {
                                    IconButton(onClick = { showSort = true }) { Icon(Icons.Rounded.Sort, "歌曲排序") }
                                    DropdownMenu(expanded = showSort, onDismissRequest = { showSort = false }) {
                                        ArtistSongSort.entries.forEach { sort ->
                                            DropdownMenuItem(
                                                text = { Text((if (sort == artistSort) "✓ " else "") + if (sort == ArtistSongSort.NEW) "最新" else "热门") },
                                                onClick = { showSort = false; if (sort != artistSort) onArtistSortChange(sort) },
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                },
                topBar = { progress ->
                    DetailTopBar(activeList, title, onBack, collapseProgress = progress,
                        actions = { IconButton(onClick = onRefresh) { Icon(Icons.Rounded.Refresh, "刷新艺术家") } })
                },
                content = rows,
            )
        } else {
            val albumArtist = seedSong.albumArtist.ifBlank { seedSong.artist }
            val release = seedSong.releaseDate.takeUnless { it.isBlank() || it == "0" }
                ?: songs.firstOrNull { it.releaseDate.isNotBlank() && it.releaseDate != "0" }?.releaseDate.orEmpty()
            val description = seedSong.albumDescription.ifBlank { songs.firstOrNull { it.albumDescription.isNotBlank() }?.albumDescription.orEmpty() }
            val duration = totalDurationLabel(songs)
            Box(Modifier.fillMaxSize().background(background)) {
                DetailListView(
                    songs, isLoading, isLoadingMore, hasMore, error,
                    content = { highlight ->
                        SongListItems(songs, { onPlaySong(songs[it]) }, onMoreSong,
                            showAlbumColumn = false, showDuration = false, highlightIndex = highlight)
                    },
                    listState = songsState,
                    currentSongId = currentSongId,
                    onRetry = onRetry,
                    showAlbumColumn = false,
                    showDuration = false,
                    header = {
                        Column {
                            ImmersiveCoverHeader(fallbackIcon = Icons.Rounded.Album, listState = songsState) {
                                CollectionTitle(title, albumArtist, songs.isNotEmpty(), onPlayAll)
                            }
                            Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp)) {
                                Text("专辑信息", style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(bottom = 8.dp))
                                AlbumInfoLine("歌曲数量", "$songCount 首")
                                if (duration.isNotBlank()) AlbumInfoLine("总时长", duration)
                                if (release.isNotBlank()) AlbumInfoLine("发行日期", release)
                                if (description.isNotBlank()) {
                                    Text("专辑介绍", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 14.dp, bottom = 6.dp))
                                    ExpandableText(description, style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant, collapsedLines = 5, modifier = Modifier.fillMaxWidth())
                                }
                            }
                        }
                    },
                    stickyTop = {
                        SongListSearchField(searchQuery, onSearchQueryChange, Modifier.padding(horizontal = 16.dp, vertical = 6.dp))
                    },
                )
                DetailTopBar(songsState, title, onBack,
                    actions = { IconButton(onClick = onRefresh) { Icon(Icons.Rounded.Refresh, "刷新专辑") } })
            }
        }
    }
}

@Composable
private fun CollectionTitle(title: String, subtitle: String, canPlay: Boolean, onPlayAll: () -> Unit) {
    Text(title, style = MaterialTheme.typography.headlineSmall, color = Color.White, maxLines = 2, overflow = TextOverflow.Ellipsis)
    if (subtitle.isNotBlank()) Text(subtitle, style = MaterialTheme.typography.bodyLarge,
        color = Color.White.copy(alpha = 0.86f), maxLines = 1, overflow = TextOverflow.Ellipsis)
    Box(Modifier.padding(top = 10.dp)) {
        Button(onClick = onPlayAll, enabled = canPlay) {
            Icon(Icons.Rounded.PlayArrow, contentDescription = null)
            Text("播放")
        }
    }
}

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
