package com.sona.music.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PlaylistAdd
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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

/** Explicit, expandable entry point for page-scoped bulk actions; song rows have no swipe entry. */
@Composable
internal fun SongSelectionToolsFab(modifier: Modifier = Modifier) {
    val context = LocalSongSelection.current ?: return
    var expanded by remember(context.state) { mutableStateOf(false) }
    BackHandler(expanded) { expanded = false }
    Column(modifier) {
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            DropdownMenuItem(
                text = { Text(if (context.state.active) "退出多选" else "进入多选") },
                onClick = {
                    if (context.state.active) context.state.finish() else context.state.start()
                    expanded = false
                },
            )
            DropdownMenuItem(
                text = { Text("全选当前已加载歌曲") },
                enabled = context.available.isNotEmpty(),
                onClick = {
                    if (!context.state.active) context.state.start()
                    context.state.selectAll(context.available)
                    expanded = false
                },
            )
            DropdownMenuItem(
                text = { Text(if (context.state.active) "批量添加所选到歌单" else "将当前列表加入歌单") },
                enabled = if (context.state.active) context.state.count > 0 else context.available.isNotEmpty(),
                onClick = {
                    context.onAdd(if (context.state.active) context.state.songs else context.available)
                    expanded = false
                },
            )
        }
        ExtendedFloatingActionButton(
            onClick = { expanded = true },
            icon = { Icon(Icons.Rounded.MoreVert, contentDescription = null) },
            text = { Text(if (context.state.active) "歌曲工具" else "多选") },
        )
    }
}
