package com.sona.music.ui.screens

import com.sona.music.ui.state.LocalSongSelection
import com.sona.music.ui.components.SongSelectionToolbar
import com.sona.music.ui.components.SongSelectionEntry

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.sona.music.model.Song
import com.sona.music.ui.components.SonaCircularProgressIndicator
import com.sona.music.ui.components.SongRow
import java.time.LocalDate

enum class RecommendKind(val title: String, val subtitle: String) {
    DAILY("每日推荐", "为你量身定制"),
    PERSONAL_FM("私人FM", "实时推送契合口味的音乐"),
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecommendScreen(
    kind: RecommendKind,
    songs: List<Song>,
    isLoading: Boolean,
    error: String?,
    isLoggedIn: Boolean,
    onBack: () -> Unit,
    onRefresh: () -> Unit,
    onPlaySong: (Song) -> Unit,
    onMoreSong: (Song) -> Unit,
    onPlayAll: () -> Unit,
    onLogin: () -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(bottom = 20.dp),
    ) {
        item {
            if (LocalSongSelection.current?.state?.active == true) SongSelectionToolbar() else TopAppBar(
                title = { Text(kind.title, style = MaterialTheme.typography.titleLarge) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "返回")
                    }
                },
                actions = {
                    SongSelectionEntry()
                    if (isLoggedIn) {
                        IconButton(onClick = onRefresh, enabled = !isLoading) {
                            Icon(Icons.Rounded.Refresh, contentDescription = "刷新")
                        }
                    }
                },
            )
        }
        item {
            Row(
                modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                RecommendCover(kind, Modifier.size(96.dp))
                Column(
                    Modifier.weight(1f).padding(start = 16.dp),
                    verticalArrangement = Arrangement.Center,
                ) {
                    Text(kind.title, style = MaterialTheme.typography.titleLarge)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        kind.subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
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
            !isLoggedIn -> item {
                Column(
                    Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 34.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text("请先登录酷狗账号", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "登录后才能查看" + kind.title,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 6.dp),
                    )
                    TextButton(onClick = onLogin, modifier = Modifier.padding(top = 8.dp)) {
                        Text("去登录")
                    }
                }
            }
            isLoading && songs.isEmpty() -> item {
                Box(Modifier.fillMaxWidth().padding(40.dp), contentAlignment = Alignment.Center) {
                    SonaCircularProgressIndicator()
                }
            }
            songs.isEmpty() -> item {
                Column(
                    Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 34.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(error ?: "${kind.title}暂无内容", style = MaterialTheme.typography.titleMedium)
                    if (error != null) {
                        TextButton(onClick = onRefresh, modifier = Modifier.padding(top = 6.dp)) {
                            Text("重试")
                        }
                    }
                }
            }
            else -> {
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 4.dp),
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
                        onClick = { onPlaySong(song) },
                        onMore = { onMoreSong(song) },
                    )
                }
            }
        }
    }
}

@Composable
private fun RecommendCover(kind: RecommendKind, modifier: Modifier = Modifier) {
    val colors = when (kind) {
        RecommendKind.DAILY -> listOf(
            MaterialTheme.colorScheme.primaryContainer,
            MaterialTheme.colorScheme.tertiaryContainer,
        )
        RecommendKind.PERSONAL_FM -> listOf(
            MaterialTheme.colorScheme.primaryContainer,
            MaterialTheme.colorScheme.secondaryContainer,
        )
    }
    val contentColor = MaterialTheme.colorScheme.onPrimaryContainer
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(Brush.linearGradient(colors)),
        contentAlignment = Alignment.Center,
    ) {
        when (kind) {
            RecommendKind.DAILY -> Text(
                text = LocalDate.now().dayOfMonth.toString(),
                color = contentColor,
                style = MaterialTheme.typography.displaySmall,
                fontWeight = FontWeight.Bold,
            )
            RecommendKind.PERSONAL_FM -> Icon(
                Icons.Rounded.GraphicEq,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(44.dp),
            )
        }
    }
}
