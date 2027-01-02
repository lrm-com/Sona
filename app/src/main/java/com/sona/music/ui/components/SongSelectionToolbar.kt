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
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape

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
 * 页面工具的 FAB menu（竖向展开，形态对齐 ebook-android / M3E FAB menu）：
 * - 收起：56dp **圆角矩形** FAB（16dp 圆角）+ Menu 图标；
 * - 展开：主 FAB 形变为**圆形**（28dp 半径）且图标旋转 45°；
 *   上方竖向列出小 FAB（48dp），每项 = 文字标签胶囊 + 图标按钮，
 *   小 FAB 自身也做圆角矩形（14dp）→ 圆形（24dp）形变；离主 FAB 越近入场越早（错峰 28ms）。
 * - 点击任一项执行后收起；排序菜单打开底部弹层时一并收起。
 *
 * 工具为空时整簇不渲染（首页/登录页没有工具），多选进行中也不渲染（多选顶栏接管动作）。
 * extra 槽位承载页面专属动作（如我的页的导入歌单）。
 */
private data class FabMenuItem(
    val label: String,
    val icon: ImageVector,
    val enabled: Boolean = true,
    val action: () -> Unit,
)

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
    // items[0] 离主 FAB 最近（最常用），展开时最先入场。
    val items = mutableListOf<FabMenuItem>()
    if (onSort != null || sortMenu != null) {
        items += FabMenuItem("排序", Icons.Rounded.Sort) {
            if (sortMenu != null) sortMenuOpen = true else onSort?.invoke()
        }
    }
    if (context != null) {
        items += FabMenuItem("多选", Icons.Rounded.Check) { context.state.start() }
    }
    if (onRefresh != null) {
        items += FabMenuItem("刷新", Icons.Rounded.Refresh, action = onRefresh)
    }
    if (extraLabel != null && onExtra != null) {
        items += FabMenuItem(extraLabel, extraIcon, action = onExtra)
    }
    if (context != null) {
        items += FabMenuItem(
            label = "加入歌单",
            icon = Icons.Rounded.PlaylistAdd,
            enabled = context.available.isNotEmpty(),
        ) { context.onAdd(context.available) }
    }
    // 主 FAB 形变：收起圆角矩形（16dp）→ 展开圆形（28dp = 半高）。
    val fabRadius by animateFloatAsState(
        targetValue = if (expanded) 28f else 16f,
        animationSpec = SonaMotion.spatialSpec(SonaMotion.geometryMillis),
        label = "fabMenuRadius",
    )
    val fabRotation by animateFloatAsState(
        targetValue = if (expanded) 45f else 0f,
        animationSpec = SonaMotion.spatialSpec(SonaMotion.geometryMillis),
        label = "fabRotation",
    )
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.End,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // 显示顺序 top→bottom 与 items 相反：最远的一项在最上面。
        items.reversed().forEachIndexed { displayIndex, item ->
            FabMenuEntry(
                item = item,
                expanded = expanded,
                staggerIndex = items.size - 1 - displayIndex,
            ) {
                item.action()
                expanded = false
            }
        }
        FloatingActionButton(
            onClick = { expanded = !expanded },
            shape = RoundedCornerShape(fabRadius.dp),
        ) {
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

/** FAB menu 的一项：标签胶囊 + 小 FAB（圆角矩形 → 圆形形变 + 错峰入场）。 */
@Composable
private fun FabMenuEntry(
    item: FabMenuItem,
    expanded: Boolean,
    staggerIndex: Int,
    onClick: () -> Unit,
) {
    val delay = staggerIndex * 28
    val radius by animateFloatAsState(
        targetValue = if (expanded) 24f else 14f,
        animationSpec = tween(
            durationMillis = SonaMotion.geometryMillis,
            delayMillis = delay,
            easing = SonaMotion.expressiveSpatial,
        ),
        label = "fabMenuItemRadius",
    )
    AnimatedVisibility(
        visible = expanded,
        enter = fadeIn(
            tween(
                durationMillis = SonaMotion.stateMillis,
                delayMillis = delay,
                easing = SonaMotion.standard,
            ),
        ) + slideInVertically(
            animationSpec = tween(
                durationMillis = SonaMotion.geometryMillis,
                delayMillis = delay,
                easing = SonaMotion.expressiveSpatial,
            ),
        ) { it / 3 } + scaleIn(
            animationSpec = tween(
                durationMillis = SonaMotion.geometryMillis,
                delayMillis = delay,
                easing = SonaMotion.expressiveSpatial,
            ),
            initialScale = 0.7f,
            transformOrigin = TransformOrigin(1f, 1f),
        ),
        exit = fadeOut(SonaMotion.standardSpec(SonaMotion.feedbackMillis)),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Surface(
                shape = SonaUi.pillShape,
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                shadowElevation = 4.dp,
            ) {
                Text(
                    item.label,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                )
            }
            FloatingActionButton(
                onClick = { if (item.enabled) onClick() },
                modifier = Modifier.size(48.dp),
                shape = RoundedCornerShape(radius.dp),
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                contentColor = if (item.enabled) MaterialTheme.colorScheme.onSurface
                else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f),
            ) {
                Icon(item.icon, contentDescription = item.label)
            }
        }
    }
}
