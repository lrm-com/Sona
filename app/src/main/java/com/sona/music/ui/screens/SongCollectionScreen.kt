// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 lrm-com

package com.sona.music.ui.screens

import com.sona.music.ui.components.SonaButton
import com.sona.music.ui.components.ListRowDivider
import com.sona.music.ui.state.LocalSongSelection

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.sona.music.data.ArtistSongSort
import com.sona.music.model.Song
import com.sona.music.ui.theme.SonaUi
import com.sona.music.ui.components.*
import com.sona.music.ui.components.SonaTextButton

enum class SongCollectionKind { ARTIST, ALBUM }
enum class CollectionTab { SONGS, ALBUMS }
enum class AlbumView { GRID, LIST }

/** Account for 16dp gutters and 12dp gaps, using the actual measured list width. */
internal fun albumGridColumnCount(widthDp: Float): Int =
    ((widthDp - 32f + 12f) / (136f + 12f)).toInt().coerceIn(1, 5)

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
    albumView: AlbumView = AlbumView.LIST,
    onAlbumViewChange: (AlbumView) -> Unit = {},
    artistSort: ArtistSongSort = ArtistSongSort.HOT,
    onArtistSortChange: (ArtistSongSort) -> Unit = {},
    onOpenAlbum: (Song) -> Unit = {},
    headerArtworkUrl: String? = null,
    artistIntro: String = "",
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
    // Full-page in-detail search (方案A): query lives on page.filter, this only flips the shell.
    var pageSearch by rememberSaveable { mutableStateOf(false) }
    // Same as PlaylistDetailScreen: exiting search must clear page.filter or the
    // main list stays filtered behind the closed search shell.
    BackHandler(enabled = pageSearch) {
        pageSearch = false
        onSearchQueryChange("")
    }
    val showAlbums = isArtist && tab == CollectionTab.ALBUMS
    val activeList = when {
        !showAlbums -> songsState
        albumView == AlbumView.GRID -> albumGridState
        else -> albumRowsState
    }
    // The actual list width may differ from the display in split-screen or on foldables.
    var albumWidth by remember { mutableIntStateOf(0) }
    val density = androidx.compose.ui.platform.LocalDensity.current
    val albumWidthDp = with(density) { albumWidth.toDp().value }
    val albumColumns = albumGridColumnCount(albumWidthDp)
    DetailArtworkTheme(artwork) {
        val background = MaterialTheme.colorScheme.background
        val rows: @Composable () -> Unit = {
            key(if (!showAlbums) "songs" else albumView.name) {
                DetailListView(
                    modifier = Modifier.onSizeChanged { albumWidth = it.width },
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
                                    SonaTextButton(onClick = onRetry) { Text("重试") }
                                }
                            }
                            when {
                                albumsLoading && albums.isEmpty() -> item(key = "albums-loading") {
                                    Box(Modifier.fillMaxWidth().padding(40.dp), contentAlignment = Alignment.Center) {
                                        SonaCircularProgressIndicator(Modifier.size(28.dp))
                                    }
                                }
                                albums.isEmpty() && albumsError == null -> item(key = "albums-empty") {
                                    ListEmptyState("没有找到相关专辑", "换个关键词，或稍后再来看看", icon = Icons.Rounded.SearchOff)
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
                                showAlbumColumn = false, showDuration = false, highlightIndex = highlight, showAlbumSubtitle = false, numberInsteadOfArtwork = !isArtist)
                        }
                    },
                )
            }
        }
        if (pageSearch) {
            // 空查询只显示占位（不再把全部内容倒出来）；输入后同时给出歌曲与专辑两个
            // 分组——不再受当前标签页限制（歌单/专辑页没有专辑分组，只有歌曲）。
            val typed = searchQuery.isNotBlank()
            val matchedAlbums = if (isArtist) albums else emptyList()
            DetailSearchPage(
                query = searchQuery,
                onQueryChange = onSearchQueryChange,
                placeholder = if (isArtist) "在歌曲与专辑中搜索" else "在歌曲中搜索",
                summary = when {
                    !typed -> if (isArtist) "同时搜索歌曲与专辑" else "搜索本页歌曲"
                    songs.isEmpty() && matchedAlbums.isEmpty() -> "没有匹配的结果"
                    else -> "找到 ${songs.size} 首歌曲" +
                        (if (isArtist) " · ${matchedAlbums.size} 张专辑" else "")
                },
                onExit = {
                    pageSearch = false
                    onSearchQueryChange("")
                },
            ) {
                when {
                    !typed -> SearchPromptHint(if (isArtist) "歌曲与专辑都会被搜索" else "搜索本页歌曲")
                    songs.isEmpty() && matchedAlbums.isEmpty() -> Box(
                        Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center,
                    ) { ListEmptyState("没有找到相关内容", "换个关键词，或稍后再来看看", icon = Icons.Rounded.SearchOff) }
                    else -> {
                        val searchListState = rememberLazyListState()
                        val highlight = songs.indexOfFirst { it.id == currentSongId }
                        LazyColumn(
                            state = searchListState,
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(vertical = 4.dp),
                        ) {
                            if (songs.isNotEmpty()) {
                                item(key = "search-songs-header") {
                                    Text(
                                        "歌曲",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp),
                                    )
                                }
                                SongListItems(songs, { onPlaySong(songs[it]) }, onMoreSong,
                                    showAlbumColumn = false, showDuration = false,
                                    highlightIndex = highlight, showAlbumSubtitle = false, numberInsteadOfArtwork = !isArtist)
                            }
                            if (matchedAlbums.isNotEmpty()) {
                                item(key = "search-albums-header") {
                                    Text(
                                        "专辑",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp),
                                    )
                                }
                                albumListItems(matchedAlbums, onOpenAlbum)
                            }
                        }
                    }
                }
            }
        } else if (isArtist) {
            SharedDetailHeaderLayout(
                state = sharedHeader,
                header = { height, progress ->
                    ImmersiveCoverHeader(fallbackIcon = Icons.Rounded.Person, collapseProgress = progress, headerHeight = height) {
                        CollectionTitle(title, "$songCount 首歌曲 · $albumCount 张专辑", songs.isNotEmpty(), onPlayAll)
                    }
                },
                aboveChrome = { if (artistIntro.isNotBlank()) ArtistIntroduction(artistIntro) },
                chrome = {
                    Row(Modifier.fillMaxWidth().height(48.dp).background(background), verticalAlignment = Alignment.CenterVertically) {
                        SonaCategoryTabs(listOf("歌曲", "专辑"), tab.ordinal, { onTabChange(CollectionTab.entries[it]) }, Modifier.weight(1f))
                    }
                },
                topBar = { progress ->
                    DetailTopBar(activeList, title, onBack, collapseProgress = progress,
                        searchQuery = searchQuery, onSearch = { pageSearch = true })
                },
                content = rows,
            )
        } else {
            val albumArtist = seedSong.albumArtist.ifBlank { seedSong.artist }
            val release = seedSong.releaseDate.takeUnless { it.isBlank() || it == "0" }
                ?: songs.firstOrNull { it.releaseDate.isNotBlank() && it.releaseDate != "0" }?.releaseDate.orEmpty()
            val description = seedSong.albumDescription.ifBlank { songs.firstOrNull { it.albumDescription.isNotBlank() }?.albumDescription.orEmpty() }
            val duration = totalDurationLabel(songs)
            SharedDetailHeaderLayout(
                state = sharedHeader,
                header = { height, progress ->
                    ImmersiveCoverHeader(fallbackIcon = Icons.Rounded.Album, collapseProgress = progress, headerHeight = height) {
                        CollectionTitle(title, albumArtist, songs.isNotEmpty(), onPlayAll)
                    }
                },
                chrome = {},
                topBar = { progress ->
                    DetailTopBar(songsState, title, onBack, collapseProgress = progress,
                        searchQuery = searchQuery, onSearch = { pageSearch = true })
                },
            ) {
                DetailListView(
                    songs, isLoading, isLoadingMore, hasMore, error,
                    content = { highlight ->
                        SongListItems(songs, { onPlaySong(songs[it]) }, onMoreSong,
                            showAlbumColumn = false, showDuration = false, highlightIndex = highlight, numberInsteadOfArtwork = true)
                    },
                    listState = songsState, currentSongId = currentSongId, onRetry = onRetry,
                    showColumnHeader = false, showAlbumColumn = false, showDuration = false,
                    headerCollapsed = sharedHeader.fraction > 0f, onBackToTop = sharedHeader::expand,
                    header = {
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
                    },
                )
            }
        }
    }
}

@Composable
private fun CollectionTitle(title: String, subtitle: String, canPlay: Boolean, onPlayAll: () -> Unit) {
    Text(title, style = MaterialTheme.typography.headlineSmall, color = Color.White, textAlign = androidx.compose.ui.text.style.TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis)
    if (subtitle.isNotBlank()) Text(subtitle, style = MaterialTheme.typography.bodyLarge,
        color = Color.White.copy(alpha = 0.86f), textAlign = androidx.compose.ui.text.style.TextAlign.Center, maxLines = 1, overflow = TextOverflow.Ellipsis)
    Box(Modifier.padding(top = 10.dp)) {
        SonaButton(
            text = "播放",
            icon = Icons.Rounded.PlayArrow,
            onClick = onPlayAll,
            enabled = canPlay && LocalSongSelection.current?.state?.active != true,
            containerColor = Color.White,
            contentColor = Color.Black,
            modifier = Modifier.widthIn(min = 160.dp),
        )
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
        AlbumRow(
            album = albums[index],
            onClick = { onOpenAlbum(albums[index]) },
        )
    }
}

@Composable
private fun AlbumCard(album: Song, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Column(modifier.nameActions(album.title, onClick)) {
        AlbumArtwork(
            accent = album.accent,
            modifier = Modifier.fillMaxWidth().aspectRatio(1f).clip(SonaUi.cardShape),
            artworkUrl = album.artworkUrl,
            clipCorners = false,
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
    // 无容器行：与歌单/历史列表一致，只保留封面形状与分隔线。
    Column {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = SonaUi.listGutter)
            .nameActions(album.title, onClick = onClick, grouped = true)
            .padding(horizontal = SonaUi.rowInset, vertical = SonaUi.listRowVertical),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AlbumArtwork(
            accent = album.accent,
            modifier = Modifier.size(SonaUi.listCoverSize),
            artworkUrl = album.artworkUrl,
            shape = SonaUi.coverShapeIn(SonaUi.listCoverSize),
        )
        Column(Modifier.weight(1f).padding(horizontal = SonaUi.listTextGap)) {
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
            imageVector = Icons.Outlined.ChevronRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.outline,
        )
    }
        // 分隔线对齐标题起点：外壳 4 + 行内 12 + 封面 56 + 间距 12 = 84dp。
        ListRowDivider(84.dp)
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

@Composable
private fun ArtistIntroduction(intro: String) {
    val clean = remember(intro) {
        androidx.core.text.HtmlCompat.fromHtml(intro.replace("\n", "<br>"), androidx.core.text.HtmlCompat.FROM_HTML_MODE_LEGACY).toString().trim()
    }
    if (clean.isNotBlank()) Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp)) {
        Text("艺术家简介", style = MaterialTheme.typography.titleMedium)
        ExpandableText(clean, collapsedLines = 3, style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.fillMaxWidth().padding(top = 6.dp))
    }
}
