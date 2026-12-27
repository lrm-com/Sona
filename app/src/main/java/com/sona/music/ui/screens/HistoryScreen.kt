// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 lrm-com

package com.sona.music.ui.screens

import androidx.compose.material.icons.rounded.History
import com.sona.music.ui.components.SonaEmptyState
import com.sona.music.ui.components.SonaTopBar
import com.sona.music.ui.state.LocalSongSelection
import com.sona.music.ui.components.SongSelectionToolbar

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.sona.music.model.Song
import com.sona.music.ui.components.SonaCircularProgressIndicator
import com.sona.music.ui.components.SongRow
import com.sona.music.ui.theme.GroupPosition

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
    // 顶栏固定在列表之上（Column + weight），不再是列表的第一个 item：
    // 否则列表一滚动就钻进状态栏下面，标题与状态栏的衔接也无从统一。
    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        if (LocalSongSelection.current?.state?.active == true) SongSelectionToolbar() else SonaTopBar(
            title = "播放历史",
            onBack = onBack,
            divider = false,
        )
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(bottom = 20.dp),
        ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 12.dp, top = 12.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("歌曲", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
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
                SonaEmptyState(
                    title = error ?: "还没有播放历史",
                    subtitle = if (error != null) "加载失败，返回后再试一次" else "你播放过的歌曲会出现在这里",
                    icon = Icons.Rounded.History,
                )
            }
        }
        items(songs.size) { index ->
            val song = songs[index]
            SongRow(
                song = song,
                showIndex = index + 1,
                auxio = true,
                rowPosition = GroupPosition.of(index, songs.size),
                onClick = { onPlaySong(song) },
                onMore = { onMoreSong(song) },
            )
        }
        }
    }
}
