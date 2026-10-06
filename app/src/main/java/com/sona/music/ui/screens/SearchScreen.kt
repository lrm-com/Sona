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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SearchBar
import androidx.compose.material3.SearchBarDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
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
) {
    val hasAnyResult = when (category) {
        SearchCategory.SONGS -> results.isNotEmpty()
        SearchCategory.PLAYLISTS -> playlistResults.isNotEmpty()
        SearchCategory.ALBUMS -> albumResults.isNotEmpty()
        SearchCategory.ARTISTS -> artistResults.isNotEmpty()
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(bottom = 20.dp),
    ) {
        item {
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
        }
        item {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                SearchCategory.entries.forEach { entry ->
                    CategoryChip(
                        label = entry.label,
                        selected = entry == category,
                        modifier = Modifier.weight(1f),
                        onClick = { onCategoryChange(entry) },
                    )
                }
            }
        }
        if (isLoading) {
            item {
                Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                    SonaCircularProgressIndicator()
                }
            }
        } else if (query.isBlank()) {
            item {
                EmptyState(
                    icon = Icons.Rounded.Search,
                    title = "搜索歌曲、歌手或专辑",
                    message = "输入关键词即可开始搜索",
                )
            }
        } else if (!hasAnyResult) {
            item {
                EmptyState(
                    icon = Icons.Rounded.SearchOff,
                    title = error ?: "没有搜索到${category.label}",
                    message = "换个关键词试试",
                )
            }
        } else {
            item { SectionHeader("搜索结果") }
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
private fun CategoryChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        },
        modifier = modifier,
    )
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
