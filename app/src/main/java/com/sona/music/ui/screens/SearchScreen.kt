// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 lrm-com

package com.sona.music.ui.screens

import com.sona.music.ui.state.LocalSongSelection
import com.sona.music.ui.components.SongSelectionToolbar

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.sona.music.model.Playlist
import com.sona.music.model.Song
import com.sona.music.ui.components.PlaylistTile
import com.sona.music.ui.components.SonaCategoryTabs
import com.sona.music.ui.components.SonaCircularProgressIndicator
import com.sona.music.ui.components.SongRow
import com.sona.music.ui.theme.GroupPosition
import com.sona.music.ui.components.SonaIconButton

enum class SearchCategory(val label: String) {
    SONGS("歌曲"), PLAYLISTS("歌单"), ALBUMS("专辑"), ARTISTS("歌手"),
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchScreen(
    query: String,
    submittedQuery: String,
    category: SearchCategory,
    results: List<Song>,
    playlistResults: List<Playlist>,
    albumResults: List<Song>,
    artistResults: List<Song>,
    isLoading: Boolean,
    isRefreshing: Boolean,
    error: String?,
    listState: LazyListState,
    onQueryChange: (String) -> Unit,
    onSearch: (String) -> Unit,
    onRefresh: () -> Unit,
    onCategoryChange: (SearchCategory) -> Unit,
    onBack: () -> Unit,
    onPlaySong: (Song) -> Unit,
    onMoreSong: (Song) -> Unit,
    onOpenPlaylist: (Playlist) -> Unit,
    onOpenAlbum: (Song) -> Unit,
    onOpenArtist: (Song) -> Unit,
) {
    val keyboard = LocalSoftwareKeyboardController.current
    val submit: (String) -> Unit = { onSearch(it); keyboard?.hide() }
    val hasAnyResult = when (category) {
        SearchCategory.SONGS -> results.isNotEmpty()
        SearchCategory.PLAYLISTS -> playlistResults.isNotEmpty()
        SearchCategory.ALBUMS -> albumResults.isNotEmpty()
        SearchCategory.ARTISTS -> artistResults.isNotEmpty()
    }
    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).navigationBarsPadding()) {
        if (LocalSongSelection.current?.state?.active == true) SongSelectionToolbar() else SearchBar(
            inputField = {
                SearchBarDefaults.InputField(
                    query = query,
                    onQueryChange = onQueryChange,
                    onSearch = submit,
                    expanded = false,
                    onExpandedChange = {},
                    placeholder = { Text("搜索歌曲、歌单、专辑或歌手", maxLines = 1) },
                    leadingIcon = {
                        SonaIconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "返回")
                        }
                    },
                    trailingIcon = {
                        Row {
                            if (query.isNotEmpty()) SonaIconButton(onClick = { onQueryChange("") }) {
                                Icon(Icons.Rounded.Close, contentDescription = "清空输入")
                            }
                            SonaIconButton(onClick = { submit(query) }) {
                                Icon(Icons.Rounded.Search, contentDescription = "提交搜索")
                            }
                        }
                    },
                )
            },
            expanded = false,
            onExpandedChange = {},
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
            content = {},
        )
        SonaCategoryTabs(
            labels = SearchCategory.entries.map { it.label },
            selectedIndex = category.ordinal,
            onSelect = { onCategoryChange(SearchCategory.entries[it]) },
        )
        // Fixed chrome, outside the independently-scrolled results. Cache hits never insert a
        // spinner row above the content, including a cached successful empty result.
        Row(
            Modifier.fillMaxWidth().heightIn(min = 48.dp).padding(start = 16.dp, end = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                if (submittedQuery.isBlank()) "输入关键词后提交搜索" else "“$submittedQuery” · ${category.label}",
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (isRefreshing) SonaCircularProgressIndicator(Modifier.size(18.dp))
            SonaIconButton(onClick = onRefresh, enabled = submittedQuery.isNotBlank()) {
                Icon(Icons.Rounded.Refresh, contentDescription = "刷新当前分类")
            }
        }
        LazyColumn(
            state = listState,
            modifier = Modifier.weight(1f).fillMaxWidth().testTag("search-results"),
            contentPadding = PaddingValues(bottom = 20.dp),
        ) {
            when {
                submittedQuery.isBlank() -> item(key = "initial") {
                    EmptyState(Icons.Rounded.Search, "搜索歌曲、歌手或专辑", "输入关键词后点击搜索或键盘上的搜索键")
                }
                isLoading -> item(key = "loading") {
                    Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                        SonaCircularProgressIndicator()
                    }
                }
                !hasAnyResult -> item(key = "empty") {
                    EmptyState(Icons.Rounded.SearchOff, error ?: "没有搜索到${category.label}", if (error == null) "换个关键词试试" else "点击右上方刷新重试")
                }
            }
            if (error != null && hasAnyResult) item(key = "error") {
                Text("刷新失败：$error", color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(16.dp))
            }
            when (category) {
                SearchCategory.SONGS -> items(results.size, key = { "song-$it-${results[it].id}" }) { index ->
                    SongRow(
                        results[index],
                        onClick = { onPlaySong(results[index]) },
                        showIndex = index + 1,
                        auxio = true,
                        rowPosition = GroupPosition.of(index, results.size),
                        onMore = { onMoreSong(results[index]) },
                    )
                }
                SearchCategory.ALBUMS -> items(albumResults.size, key = { "album-$it-${albumResults[it].id}" }) { index ->
                    SongRow(
                        albumResults[index].copy(album = "专辑"),
                        onClick = { onOpenAlbum(albumResults[index]) },
                        auxio = true,
                        rowPosition = GroupPosition.of(index, albumResults.size),
                    )
                }
                SearchCategory.ARTISTS -> items(artistResults.size, key = { "artist-$it-${artistResults[it].id}" }) { index ->
                    SongRow(
                        artistResults[index].copy(album = "艺术家"),
                        onClick = { onOpenArtist(artistResults[index]) },
                        auxio = true,
                        rowPosition = GroupPosition.of(index, artistResults.size),
                    )
                }
                SearchCategory.PLAYLISTS -> items((playlistResults.size + 1) / 2, key = { "playlist-row-$it" }) { index ->
                    Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        val left = playlistResults[index * 2]
                        PlaylistTile(left, { onOpenPlaylist(left) }, Modifier.weight(1f))
                        val right = playlistResults.getOrNull(index * 2 + 1)
                        if (right != null) PlaylistTile(right, { onOpenPlaylist(right) }, Modifier.weight(1f))
                        else Spacer(Modifier.weight(1f))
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
