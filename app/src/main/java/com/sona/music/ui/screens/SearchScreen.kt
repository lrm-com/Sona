package com.sona.music.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SearchBar
import androidx.compose.material3.SearchBarDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.sona.music.model.Playlist
import com.sona.music.model.Song
import com.sona.music.ui.components.PlaylistTile
import com.sona.music.ui.components.SectionHeader
import com.sona.music.ui.components.SonaCircularProgressIndicator
import com.sona.music.ui.components.SongRow

enum class SearchCategory(val label: String) {
    SONGS("歌曲"),
    PLAYLISTS("歌单"),
    ALBUMS("专辑"),
    ARTISTS("歌手"),
}

/**
 * 搜索页。
 *
 * - 分类 Tab 与艺术家页同一套 TabRow 样式，和搜索框一起吸顶，不互相顶走；
 * - 各分类由调用方持有独立 [listState]，切换分类保留各自的滚动位置；
 * - 结果按「关键词 + 分类」缓存（含成功空结果），切回缓存分类不转圈、不布局跳动；
 *   仅在完全没有可展示结果时才显示加载圈。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchScreen(
    query: String,
    category: SearchCategory,
    results: List<Song>,
    playlistResults: List<Playlist>,
    albumResults: List<Song>,
    artistResults: List<Song>,
    isLoading: Boolean,
    error: String?,
    onQueryChange: (String) -> Unit,
    onSearch: (String) -> Unit,
    onCategoryChange: (SearchCategory) -> Unit,
    onBack: () -> Unit,
    onPlaySong: (Song) -> Unit,
    onMoreSong: (Song) -> Unit,
    onOpenPlaylist: (Playlist) -> Unit,
    onOpenAlbum: (Song) -> Unit,
    onOpenArtist: (Song) -> Unit,
    listState: LazyListState = rememberLazyListState(),
) {
    val hasAnyResult = when (category) {
        SearchCategory.SONGS -> results.isNotEmpty()
        SearchCategory.PLAYLISTS -> playlistResults.isNotEmpty()
        SearchCategory.ALBUMS -> albumResults.isNotEmpty()
        SearchCategory.ARTISTS -> artistResults.isNotEmpty()
    }
    val background = MaterialTheme.colorScheme.background
    LazyColumn(
        modifier = Modifier.fillMaxSize().background(background),
        state = listState,
        contentPadding = PaddingValues(bottom = 20.dp),
    ) {
        // 搜索框 + 分类 Tab 吸顶，与艺术家页一致。
        stickyHeader("search-sticky-top") {
            Column(Modifier.fillMaxWidth().background(background)) {
                SearchBar(
                    inputField = {
                        SearchBarDefaults.InputField(
                            query = query,
                            onQueryChange = onQueryChange,
                            onSearch = onSearch,
                            expanded = false,
                            onExpandedChange = {},
                            placeholder = { Text("搜索歌曲、歌单、专辑或歌手") },
                            leadingIcon = {
                                IconButton(onClick = onBack) {
                                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "返回")
                                }
                            },
                            trailingIcon = {
                                if (query.isNotBlank()) {
                                    IconButton(onClick = { onQueryChange("") }) {
                                        Icon(Icons.Rounded.Close, contentDescription = "清空")
                                    }
                                } else {
                                    Icon(Icons.Rounded.Search, contentDescription = null)
                                }
                            },
                        )
                    },
                    expanded = false,
                    onExpandedChange = {},
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                    content = {},
                )
                TabRow(
                    selectedTabIndex = category.ordinal,
                    containerColor = background,
                    contentColor = MaterialTheme.colorScheme.primary,
                ) {
                    SearchCategory.entries.forEach { entry ->
                        Tab(
                            selected = entry == category,
                            onClick = { onCategoryChange(entry) },
                            text = { Text(entry.label) },
                        )
                    }
                }
            }
        }
        // 有结果就先显示结果；加载圈只在完全没有可展示内容时出现（缓存切回不转圈）。
        when {
            isLoading && !hasAnyResult -> item {
                Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                    SonaCircularProgressIndicator()
                }
            }
            query.isBlank() -> item {
                EmptyState(
                    icon = Icons.Rounded.Search,
                    title = "搜索歌曲、歌手或专辑",
                    message = "输入关键词即可开始搜索",
                )
            }
            !hasAnyResult -> item {
                EmptyState(
                    icon = Icons.Rounded.SearchOff,
                    title = error ?: "没有搜索到${category.label}",
                    message = if (error != null) "稍后重试或换个关键词" else "换个关键词试试",
                )
            }
            else -> item { SectionHeader(if (error != null) "部分内容未加载" else "搜索结果") }
        }
        if (error != null && hasAnyResult) {
            item {
                Text(
                    error,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                )
            }
        }
        when (category) {
            SearchCategory.SONGS -> items(results.size) { index ->
                SongRow(results[index], onClick = { onPlaySong(results[index]) }, showIndex = index + 1, onMore = { onMoreSong(results[index]) })
            }
            SearchCategory.ALBUMS -> items(albumResults.size) { index ->
                val album = albumResults[index].copy(
                    artist = albumResults[index].artist.ifBlank { "未知艺术家" },
                    album = "专辑",
                )
                SongRow(album, showIndex = null, onClick = { onOpenAlbum(albumResults[index]) })
            }
            SearchCategory.ARTISTS -> items(artistResults.size) { index ->
                val artist = artistResults[index].copy(album = "艺术家")
                SongRow(artist, showIndex = null, onClick = { onOpenArtist(artistResults[index]) })
            }
            SearchCategory.PLAYLISTS -> items(
                count = (playlistResults.size + 1) / 2,
                key = { index -> playlistResults[index * 2].id },
            ) { index ->
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    val left = playlistResults[index * 2]
                    PlaylistTile(
                        playlist = left,
                        onClick = { onOpenPlaylist(left) },
                        modifier = Modifier.weight(1f),
                    )
                    val right = playlistResults.getOrNull(index * 2 + 1)
                    if (right != null) {
                        PlaylistTile(
                            playlist = right,
                            onClick = { onOpenPlaylist(right) },
                            modifier = Modifier.weight(1f),
                        )
                    } else {
                        Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyState(
    icon: ImageVector,
    title: String,
    message: String,
) {
    Column(
        Modifier.fillMaxWidth().padding(horizontal = 32.dp, vertical = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceContainer,
            modifier = Modifier.size(72.dp),
        ) {
            Icon(
                icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(20.dp),
            )
        }
        Spacer(Modifier.height(16.dp))
        Text(
            title,
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}
