// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 lrm-com

package com.sona.music.ui.components

import com.sona.music.ui.state.LocalSongSelection
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Search
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.ui.platform.LocalDensity

/**
 * 详情页沉浸封面的折叠进度（参考 Auxio `scroll|exitUntilCollapsed`）：
 * 0f = 封面完整可见（顶栏全透明），1f = 封面滚出屏幕或列表已到底（顶栏实心）。
 *
 * 列表太短滚不到头时用 `canScrollForward` 兜底判成已折叠，
 * 否则标题永远停在半透明状态。尚未滚动的短列表必须保持展开，不能隐藏头部内容。
 */
@Composable
fun rememberDetailCollapse(listState: LazyListState, headerHeight: Dp = 440.dp): Float {
    val headerPx = with(LocalDensity.current) { headerHeight.roundToPx().toFloat() }
    return remember(listState, headerPx) {
        derivedStateOf {
            when {
                listState.firstVisibleItemIndex > 0 -> 1f
                !listState.canScrollForward && listState.firstVisibleItemScrollOffset > 0 -> 1f
                else -> (listState.firstVisibleItemScrollOffset / headerPx).coerceIn(0f, 1f)
            }
        }
    }.value
}

/** One compact top bar. The search action hands off to the page's full-page search mode
 * ([DetailSearchPage]) instead of docking a text field inside the bar. */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun DetailTopBar(
    listState: LazyListState,
    title: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    headerHeight: Dp = 440.dp,
    collapseProgress: Float? = null,
    searchQuery: String? = null,
    onSearch: (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
) {
    if (LocalSongSelection.current?.state?.active == true) {
        // Paint the status bar solid while selecting (the selection bar insets its own content).
        Box(modifier.background(MaterialTheme.colorScheme.background)) { SongSelectionToolbar() }
        return
    }
    val progress = (collapseProgress ?: rememberDetailCollapse(listState, headerHeight)).coerceIn(0f, 1f)
    val inRatio = ((progress - 0.25f) / 0.45f).coerceIn(0f, 1f)
    val bgRatio = ((progress - 0.38f) / 0.32f).coerceIn(0f, 1f)
    val background = MaterialTheme.colorScheme.background
    val contentColor = lerp(Color.White, MaterialTheme.colorScheme.onSurface, maxOf((progress * 2f).coerceIn(0f, 1f), bgRatio))
    val smallOffset = with(LocalDensity.current) { 6.dp.toPx() }
    Box(modifier.background(background.copy(alpha = bgRatio))) {
        TopAppBar(
            modifier = Modifier.statusBarsPadding().testTag("detail-top-bar"),
            expandedHeight = 56.dp,
            windowInsets = WindowInsets(0, 0, 0, 0),
            title = {
                Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis, color = contentColor,
                    modifier = Modifier.graphicsLayer { alpha = inRatio; translationY = smallOffset * (1f - inRatio) })
            },
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "返回", tint = contentColor)
                }
            },
            actions = {
                if (onSearch != null) IconButton(onClick = onSearch, modifier = Modifier.semantics {
                    stateDescription = if (searchQuery.isNullOrBlank()) "未筛选" else "已筛选：$searchQuery"
                }) {
                    BadgedBox(badge = { if (!searchQuery.isNullOrBlank()) Badge() }) {
                        Icon(Icons.Rounded.Search, "页内搜索", tint = contentColor)
                    }
                }
                actions()
            },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent,
                titleContentColor = contentColor, navigationIconContentColor = contentColor, actionIconContentColor = contentColor),
        )
    }
}

/**
 * Full-page in-detail search (方案A): the page swaps its immersive layout for a Material 3
 * SearchBar, a result-count row, and the same list filtered live underneath. The query
 * itself lives on the overlay page (`page.filter`), so closing search keeps the filter and
 * the original list keeps its scroll position (both screens reuse the same LazyListState).
 */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun DetailSearchPage(
    query: String,
    onQueryChange: (String) -> Unit,
    placeholder: String,
    summary: String,
    onExit: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val keyboard = LocalSoftwareKeyboardController.current
    val focus = LocalFocusManager.current
    val requester = remember { FocusRequester() }
    LaunchedEffect(Unit) { requester.requestFocus() }
    Column(
        modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding(),
    ) {
        SearchBar(
            inputField = {
                SearchBarDefaults.InputField(
                    query = query,
                    onQueryChange = onQueryChange,
                    onSearch = { keyboard?.hide(); focus.clearFocus() },
                    expanded = false,
                    onExpandedChange = {},
                    placeholder = { Text(placeholder, maxLines = 1) },
                    leadingIcon = {
                        IconButton(onClick = onExit) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "收起页内搜索")
                        }
                    },
                    trailingIcon = {
                        if (query.isNotEmpty()) IconButton(onClick = { onQueryChange("") }) {
                            Icon(Icons.Rounded.Clear, contentDescription = "清除页内搜索")
                        }
                    },
                    modifier = Modifier.focusRequester(requester).testTag("detail-search-input"),
                )
            },
            expanded = false,
            onExpandedChange = {},
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
            content = {},
        )
        Text(
            summary,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
        )
        Box(Modifier.weight(1f).fillMaxWidth(), content = { content() })
    }
}

/**
 * 空查询占位：页内搜索在输入关键词前不展示任何内容（歌单/专辑/艺术家通用），
 * 输入后由调用方渲染结果（艺术家页同时列出歌曲与专辑两个分组）。
 */
@Composable
fun SearchPromptHint(subtitle: String, modifier: Modifier = Modifier) {
    Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(horizontal = 32.dp),
        ) {
            // 与列表空态同一套插图：团块底 + 图标，全应用的空态长相一致。
            val breathe = rememberBreatheAmount()
            Box(Modifier.size(72.dp)) {
                Box(
                    Modifier.fillMaxSize()
                        .clip(OrganicBlobShape(0.10f + 0.16f * breathe))
                        .background(MaterialTheme.colorScheme.surfaceContainer),
                )
                Icon(
                    Icons.Rounded.Search,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.align(Alignment.Center).size(30.dp),
                )
            }
            Text(
                "输入关键词开始搜索",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(top = 14.dp),
            )
            Text(
                subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                modifier = Modifier.padding(top = 4.dp),
            )
        }
    }
}

@Composable
internal fun DetailOverflowMenu(
    onRefresh: (() -> Unit)? = null,
    onSort: (() -> Unit)? = null,
    sortLabel: String = "排序",
    extraLabel: String? = null,
    extraEnabled: Boolean = true,
    onExtra: (() -> Unit)? = null,
) {
    // Bulk tools (多选/排序/刷新/加入歌单) live in the bottom tools pill; the ⋮ keeps only
    // page-specific items (e.g. 收藏歌单) and disappears entirely when there are none.
    if (onRefresh == null && onSort == null && (extraLabel == null || onExtra == null)) return
    var expanded by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { expanded = true }) { Icon(Icons.Rounded.MoreVert, "更多详情操作") }
        DropdownMenu(expanded, onDismissRequest = { expanded = false }) {
            onSort?.let { action -> DropdownMenuItem(text = { Text(sortLabel) }, onClick = { expanded = false; action() }) }
            if (extraLabel != null && onExtra != null) DropdownMenuItem(
                text = { Text(extraLabel) }, enabled = extraEnabled, onClick = { expanded = false; onExtra() })
            onRefresh?.let { action -> DropdownMenuItem(text = { Text("刷新") }, onClick = { expanded = false; action() }) }
        }
    }
}
