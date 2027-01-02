// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 lrm-com

package com.sona.music.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Sort
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.sona.music.ui.state.LocalSongSelection
import com.sona.music.ui.theme.GroupPosition
import com.sona.music.ui.theme.SonaMotion
import com.sona.music.ui.theme.SonaUi

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SongSelectionToolbar() {
    val context = LocalSongSelection.current ?: return
    val state = context.state
    var menuOpen by remember { mutableStateOf(false) }
    BackHandler(state.active) { state.finish() }
    // 与 SonaTopBar 同高（默认 64dp），多选态切换时列表不会上下跳。
    TopAppBar(modifier = Modifier.statusBarsPadding(), windowInsets = WindowInsets(0, 0, 0, 0),
        title = { Text("已选 ${state.count} 首", style = MaterialTheme.typography.titleMedium) },
        navigationIcon = { SonaIconButton(onClick = state::finish) { Icon(Icons.Rounded.Close, "退出歌曲选择") } },
        actions = {
            SonaIconButton(onClick = { context.onAdd(state.songs) }, enabled = state.count > 0) {
                Icon(Icons.Rounded.PlaylistAdd, "批量添加到歌单")
            }
            // 两个批量操作也走底部弹层：手机上 ⋮ 菜单贴着右上角弹出，容易被挤成窄条。
            SonaIconButton(onClick = { menuOpen = true }) { Icon(Icons.Rounded.MoreVert, "选择操作") }
        })
    if (menuOpen) {
        SonaActionSheet(
            title = "选择操作",
            subtitle = "已选 ${state.count} 首 · 共 ${context.available.size} 首",
            onDismiss = { menuOpen = false },
        ) {
            SonaActionRow(
                title = "全选已加载",
                subtitle = "把当前列表里已加载的歌曲全部选中",
                icon = Icons.Rounded.DoneAll,
                position = GroupPosition.FIRST,
                onClick = { state.selectAll(context.available); menuOpen = false },
            )
            SonaActionRow(
                title = "清空选择",
                subtitle = "退出多选前先取消全部选中",
                icon = Icons.Rounded.Clear,
                position = GroupPosition.LAST,
                onClick = { state.clearSelection(); menuOpen = false },
            )
        }
    }
}

/** Sort choices rendered inside the tools pill (pages whose sort is a small dropdown,
 * e.g. artist 最新/热门). Sheet-based sorts (playlist/history) pass `onSort` instead. */
internal class PageSortMenu(
    val options: List<String>,
    val selectedIndex: Int,
    val onSelect: (Int) -> Unit,
)

/**
 * Bottom-end page tools (Auxio speed-dial style): a rounded-square FAB toggles a pill with
 * 排序 / 多选 / 刷新 / (extra) / 加入歌单. The cluster only renders when it has something to
 * offer — a selection context and/or sort/refresh/extra actions — so pages without tools
 * (home, login) never show it, and it steps aside entirely while selection is active (the
 * selection top bar owns those actions then). The extra slot carries one page-specific
 * action (e.g. 我的页的 导入歌单).
 */
@Composable
internal fun PageToolsFab(
    modifier: Modifier = Modifier,
    onSort: (() -> Unit)? = null,
    sortMenu: PageSortMenu? = null,
    onRefresh: (() -> Unit)? = null,
    extraLabel: String? = null,
    extraIcon: ImageVector = Icons.Rounded.PlaylistAdd,
    onExtra: (() -> Unit)? = null,
) {
    val context = LocalSongSelection.current
    val hasExtra = extraLabel != null && onExtra != null
    if (context == null && onSort == null && sortMenu == null && onRefresh == null && !hasExtra) return
    if (context?.state?.active == true) return
    var expanded by remember { mutableStateOf(false) }
    var sortMenuOpen by remember { mutableStateOf(false) }
    BackHandler(expanded || sortMenuOpen) {
        expanded = false
        sortMenuOpen = false
    }
    Row(
        modifier = modifier,
        // M3 spacing scale: 12dp between the pill and the FAB (10 was off-scale).
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.Bottom,
    ) {
        AnimatedVisibility(
            visible = expanded,
            // Grow out of the FAB's side of the row instead of sliding in from the screen edge.
            enter = fadeIn(SonaUi.effectsSpring) + scaleIn(
                animationSpec = SonaUi.fastSpatialSpring,
                initialScale = 0.6f,
                transformOrigin = TransformOrigin(1f, 0.5f),
            ),
            exit = fadeOut(SonaUi.effectsSpring) + scaleOut(
                animationSpec = SonaUi.fastSpatialSpring,
                targetScale = 0.6f,
                transformOrigin = TransformOrigin(1f, 0.5f),
            ),
        ) {
            Surface(
                // 与列表容器同源的组外侧圆角（吃"圆角程度"dial）。
                shape = SonaUi.groupedShape(GroupPosition.SINGLE),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                shadowElevation = 4.dp,
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (onSort != null || sortMenu != null) SonaIconButton(onClick = {
                        if (sortMenu != null) sortMenuOpen = true else onSort?.invoke()
                    }) { Icon(Icons.Rounded.Sort, contentDescription = "排序") }
                    if (context != null) SonaIconButton(onClick = { context.state.start() }) {
                        Icon(Icons.Rounded.Check, contentDescription = "多选")
                    }
                    if (onRefresh != null) SonaIconButton(onClick = onRefresh) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "刷新")
                    }
                    if (extraLabel != null && onExtra != null) SonaIconButton(onClick = onExtra) {
                        Icon(extraIcon, contentDescription = extraLabel)
                    }
                    if (context != null) SonaIconButton(
                        onClick = { context.onAdd(context.available) },
                        enabled = context.available.isNotEmpty(),
                    ) { Icon(Icons.Rounded.PlaylistAdd, contentDescription = "加入歌单") }
                }
            }
        }
        // M3E 的 FAB menu：展开/收起时图标自身做 0 → 45°（Menu → Close 的形状语言）
        // 与尺寸的轻微收缩，而不是换一个图标硬切。
        val fabRotation by animateFloatAsState(
            targetValue = if (expanded) 45f else 0f,
            animationSpec = SonaMotion.spatialSpec(SonaMotion.geometryMillis),
            label = "fabRotation",
        )
        FloatingActionButton(onClick = { expanded = !expanded }) {
            Icon(
                Icons.Rounded.Menu,
                contentDescription = if (expanded) "收起页面工具" else "页面工具",
                modifier = Modifier.graphicsLayer { rotationZ = fabRotation },
            )
        }
    }
    if (sortMenu != null && sortMenuOpen) {
        SonaActionSheet(title = "排序方式", onDismiss = { sortMenuOpen = false }) {
            sortMenu.options.forEachIndexed { index, label ->
                ChoiceRow(
                    title = label,
                    selected = index == sortMenu.selectedIndex,
                    position = GroupPosition.of(index, sortMenu.options.size),
                    onClick = { sortMenuOpen = false; sortMenu.onSelect(index) },
                )
            }
        }
    }
}
