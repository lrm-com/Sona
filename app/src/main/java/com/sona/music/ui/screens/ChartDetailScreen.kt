// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 lrm-com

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Leaderboard
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Button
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import androidx.compose.material3.FilledTonalButton
import com.sona.music.ui.components.SonaButton
import com.sona.music.ui.components.SonaEmptyState
import com.sona.music.ui.components.SonaTopBar
import com.sona.music.data.KugouRank
import com.sona.music.model.Song
import com.sona.music.ui.components.SonaCircularProgressIndicator
import com.sona.music.ui.theme.GroupPosition
import com.sona.music.ui.theme.SonaUi
import com.sona.music.ui.components.SongRow
import com.sona.music.ui.state.LocalSongSelection
import com.sona.music.ui.components.SongSelectionToolbar

/** 榜单详情：榜内歌曲列表（序号即排名），复用歌单/推荐页的播放与多选模式。 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChartDetailScreen(
    rank: KugouRank,
    songs: List<Song>,
    isLoading: Boolean,
    error: String?,
    onBack: () -> Unit,
    onRefresh: () -> Unit,
    onPlaySong: (Song) -> Unit,
    onMoreSong: (Song) -> Unit,
    onPlayAll: () -> Unit,
) {
    // 顶栏固定在列表之上（Column + weight），不再是列表的第一个 item：
    // 否则列表一滚动就钻进状态栏下面，标题与状态栏的衔接也无从统一。
    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        if (LocalSongSelection.current?.state?.active == true) SongSelectionToolbar() else SonaTopBar(
            title = rank.name,
            onBack = onBack,
            divider = false,
        )
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(bottom = 20.dp),
        ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ChartCover(rank, Modifier.size(96.dp))
                Column(
                    Modifier.weight(1f).padding(start = 16.dp),
                    verticalArrangement = Arrangement.Center,
                ) {
                    Text(rank.name, style = MaterialTheme.typography.titleLarge)
                    Spacer(Modifier.height(4.dp))
                    val subtitle = listOf(rank.updateFrequency, rank.intro.take(40))
                        .filter(String::isNotBlank)
                        .joinToString(" · ")
                    if (subtitle.isNotBlank()) {
                        Text(
                            subtitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (songs.isNotEmpty()) {
                        Text(
                            "${songs.size} 首",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 6.dp),
                        )
                    }
                }
            }
        }
        when {
            isLoading && songs.isEmpty() -> item {
                Box(Modifier.fillMaxWidth().padding(40.dp), contentAlignment = Alignment.Center) {
                    SonaCircularProgressIndicator()
                }
            }
            songs.isEmpty() -> item {
                SonaEmptyState(
                    title = error ?: "${rank.name}暂无内容",
                    subtitle = if (error != null) "网络或服务可能暂时不可用" else "稍后再来看看，或换个榜单",
                    icon = Icons.Rounded.Leaderboard,
                    actions = if (error != null) {
                        { SonaButton(text = "重试", onClick = onRefresh, tonal = true) }
                    } else null,
                )
            }
            else -> {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Button(
                            onClick = onPlayAll,
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                            Text("播放全部", modifier = Modifier.padding(start = 6.dp))
                        }
                        if (isLoading) {
                            SonaCircularProgressIndicator(Modifier.size(18.dp).padding(start = 12.dp))
                        }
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
    }
}

@Composable
private fun ChartCover(rank: KugouRank, modifier: Modifier = Modifier) {
    if (rank.coverUrl != null) {
        AsyncImage(
            model = rank.coverUrl,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = modifier
                .clip(SonaUi.coverShape)
                .background(MaterialTheme.colorScheme.surfaceVariant),
        )
    } else {
        Box(
            modifier = modifier
                .clip(SonaUi.coverShape)
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                Icons.Rounded.Leaderboard,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.size(44.dp),
            )
        }
    }
}
