package com.sona.music.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PlaylistAdd
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.sona.music.ui.state.LocalSongSelection

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SongSelectionToolbar() {
    val context = LocalSongSelection.current ?: return
    val state = context.state
    BackHandler(state.active) { state.finish() }
    TopAppBar(modifier = Modifier.statusBarsPadding(), expandedHeight = 56.dp, windowInsets = WindowInsets(0, 0, 0, 0),
        title = { Text("已选 ${state.count} 首", style = MaterialTheme.typography.titleMedium) },
        navigationIcon = { IconButton(onClick = state::finish) { Icon(Icons.Rounded.Close, "退出歌曲选择") } },
        actions = {
            TextButton(onClick = {
                if (context.available.isNotEmpty() && context.available.all(state::contains)) state.clearSelection()
                else state.selectAll(context.available)
            }) { Text(if (context.available.isNotEmpty() && context.available.all(state::contains)) "清空" else "全选已加载") }
            IconButton(onClick = { context.onAdd(state.songs) }, enabled = state.count > 0) { Icon(Icons.Rounded.PlaylistAdd, "批量添加到歌单") }
        })
}

@Composable
internal fun SongSelectionEntry() {
    val context = LocalSongSelection.current ?: return
    if (context.available.isNotEmpty() && !context.state.active) IconButton(onClick = { context.state.start() }) {
        Icon(Icons.Rounded.Checklist, "选择歌曲")
    }
}
