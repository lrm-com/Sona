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

/** One compact top bar. Search swaps the whole bar for a docked M3 SearchBar rather than
 * stuffing an inline text field into the title slot (which is neither centered nor shaped
 * like a Material 3 search control). */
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
    onSearchQueryChange: ((String) -> Unit)? = null,
    searchPlaceholder: String = "在当前页面搜索",
    actions: @Composable RowScope.() -> Unit = {},
) {
    if (LocalSongSelection.current?.state?.active == true) {
        // Paint the status bar solid while selecting, exactly like the searching branch below
        // (the selection bar itself only insets its content).
        Box(modifier.background(MaterialTheme.colorScheme.background)) { SongSelectionToolbar() }
        return
    }
    var searching by rememberSaveable { mutableStateOf(false) }
    val keyboard = LocalSoftwareKeyboardController.current
    val focus = LocalFocusManager.current
    val requester = remember { FocusRequester() }
    fun closeSearch() { searching = false; focus.clearFocus(); keyboard?.hide() }
    BackHandler(searching) { closeSearch() }
    LaunchedEffect(searching) { if (searching) requester.requestFocus() }
    val progress = (collapseProgress ?: rememberDetailCollapse(listState, headerHeight)).coerceIn(0f, 1f)
    val inRatio = if (searching) 1f else ((progress - 0.25f) / 0.45f).coerceIn(0f, 1f)
    val bgRatio = if (searching) 1f else ((progress - 0.38f) / 0.32f).coerceIn(0f, 1f)
    val background = MaterialTheme.colorScheme.background
    val contentColor = lerp(Color.White, MaterialTheme.colorScheme.onSurface, maxOf((progress * 2f).coerceIn(0f, 1f), bgRatio))
    val smallOffset = with(LocalDensity.current) { 6.dp.toPx() }
    Box(modifier.background(background.copy(alpha = bgRatio))) {
        if (searching && onSearchQueryChange != null) {
            // Docked Material 3 search bar (same SearchBar the global search page uses):
            // rounded container, status-bar inset handled by SearchBar itself, page-owned
            // leading close + trailing clear actions.
            SearchBar(
                inputField = {
                    SearchBarDefaults.InputField(
                        query = searchQuery.orEmpty(),
                        onQueryChange = onSearchQueryChange,
                        onSearch = { keyboard?.hide(); focus.clearFocus() },
                        expanded = false,
                        onExpandedChange = {},
                        placeholder = { Text(searchPlaceholder, maxLines = 1) },
                        leadingIcon = {
                            IconButton(onClick = { closeSearch() }) {
                                Icon(Icons.Rounded.Close, contentDescription = "收起页内搜索", tint = contentColor)
                            }
                        },
                        trailingIcon = {
                            if (!searchQuery.isNullOrEmpty()) IconButton(onClick = { onSearchQueryChange?.invoke("") }) {
                                Icon(Icons.Rounded.Clear, contentDescription = "清除页内搜索", tint = contentColor)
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
        } else TopAppBar(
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
                if (onSearchQueryChange != null) IconButton(onClick = { searching = true }, modifier = Modifier.semantics {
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
