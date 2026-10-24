package com.sona.music.ui.components

import com.sona.music.ui.state.LocalSongSelection
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.input.ImeAction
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

/** One compact top bar. Search replaces the title rather than adding a permanent row. */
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
    if (LocalSongSelection.current?.state?.active == true) { SongSelectionToolbar(); return }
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
        TopAppBar(
            modifier = Modifier.statusBarsPadding().testTag("detail-top-bar"),
            expandedHeight = 56.dp,
            windowInsets = WindowInsets(0, 0, 0, 0),
            title = {
                if (searching && onSearchQueryChange != null) {
                    BasicTextField(
                        value = searchQuery.orEmpty(), onValueChange = onSearchQueryChange,
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyLarge.copy(color = contentColor),
                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).focusRequester(requester)
                            .testTag("detail-search-input"),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = { keyboard?.hide(); focus.clearFocus() }),
                        decorationBox = { field ->
                            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.CenterStart) {
                                if (searchQuery.isNullOrEmpty()) Text(searchPlaceholder,
                                    style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                field()
                            }
                        },
                    )
                } else Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis, color = contentColor,
                    modifier = Modifier.graphicsLayer { alpha = inRatio; translationY = smallOffset * (1f - inRatio) })
            },
            navigationIcon = {
                IconButton(onClick = { if (searching) closeSearch() else onBack() }) {
                    Icon(if (searching) Icons.Rounded.Close else Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = if (searching) "收起页内搜索" else "返回", tint = contentColor)
                }
            },
            actions = {
                if (searching) {
                    if (!searchQuery.isNullOrEmpty()) IconButton(onClick = { onSearchQueryChange?.invoke("") }) {
                        Icon(Icons.Rounded.Clear, "清除页内搜索", tint = contentColor)
                    }
                } else {
                    if (onSearchQueryChange != null) IconButton(onClick = { searching = true }, modifier = Modifier.semantics {
                        stateDescription = if (searchQuery.isNullOrBlank()) "未筛选" else "已筛选：$searchQuery"
                    }) {
                        BadgedBox(badge = { if (!searchQuery.isNullOrBlank()) Badge() }) {
                            Icon(Icons.Rounded.Search, "页内搜索", tint = contentColor)
                        }
                    }
                    actions()
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent,
                titleContentColor = contentColor, navigationIconContentColor = contentColor, actionIconContentColor = contentColor),
        )
    }
}

@Composable
internal fun DetailOverflowMenu(
    onRefresh: () -> Unit,
    onSort: (() -> Unit)? = null,
    sortLabel: String = "排序",
    extraLabel: String? = null,
    extraEnabled: Boolean = true,
    onExtra: (() -> Unit)? = null,
) {
    var expanded by remember { mutableStateOf(false) }
    val selection = LocalSongSelection.current
    Box {
        IconButton(onClick = { expanded = true }) { Icon(Icons.Rounded.MoreVert, "更多详情操作") }
        DropdownMenu(expanded, onDismissRequest = { expanded = false }) {
            if (selection != null && selection.available.isNotEmpty()) DropdownMenuItem(text = { Text("选择歌曲") },
                onClick = { expanded = false; selection.state.start() })
            onSort?.let { action -> DropdownMenuItem(text = { Text(sortLabel) }, onClick = { expanded = false; action() }) }
            if (extraLabel != null && onExtra != null) DropdownMenuItem(
                text = { Text(extraLabel) }, enabled = extraEnabled, onClick = { expanded = false; onExtra() })
            DropdownMenuItem(text = { Text("刷新") }, onClick = { expanded = false; onRefresh() })
        }
    }
}
