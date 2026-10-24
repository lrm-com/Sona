package com.sona.music.ui.screens

import com.sona.music.ui.state.LocalSongSelection
import com.sona.music.ui.components.SongSelectionToolbar
import com.sona.music.ui.components.SongSelectionEntry

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Sort
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.sona.music.model.Song
import com.sona.music.ui.components.SonaCircularProgressIndicator
import com.sona.music.ui.components.SongRow

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryScreen(
    songs: List<Song>,
    isLoading: Boolean,
    error: String?,
    sortLabel: String,
    onBack: () -> Unit,
    onOpenSort: () -> Unit,
    onPlaySong: (Song) -> Unit,
    onMoreSong: (Song) -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(bottom = 20.dp),
    ) {
        item {
            if (LocalSongSelection.current?.state?.active == true) SongSelectionToolbar() else TopAppBar(
                title = { Text("播放历史", style = MaterialTheme.typography.titleLarge) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "返回")
                    }
                },
            )
        }
        item {
            Row(
                modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 12.dp, top = 12.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("歌曲", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                TextButton(onClick = onOpenSort) {
                    Icon(Icons.Rounded.Sort, contentDescription = null)
                    Text(sortLabel)
                }
            }
        }
        if (isLoading) {
            item {
                Box(Modifier.fillMaxWidth().padding(36.dp), contentAlignment = Alignment.Center) {
                    SonaCircularProgressIndicator()
                }
            }
        } else if (songs.isEmpty()) {
            item {
                Text(
                    error ?: "还没有播放历史",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 20.dp),
                )
            }
        }
        items(songs.size) { index ->
            val song = songs[index]
            SongRow(
                song = song,
                showIndex = index + 1,
                onClick = { onPlaySong(song) },
                onMore = { onMoreSong(song) },
            )
        }
    }
}
