// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 lrm-com

package com.sona.music.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import com.sona.music.ui.theme.GroupPosition
import com.sona.music.ui.theme.SonaUi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.LocationSearching
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.sona.music.model.Song
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.foundation.interaction.MutableInteractionSource

/** 「定位当前播放」后的行高亮持续时间。 */
private const val LocateHighlightMillis = 1_600L

/**
 * 详情页（歌单/艺术家/专辑）共用的列表外壳：
 * 沉浸封面头部槽 + 吸顶区（Tab 行 / 搜索框 / 列头）+ 骨架/空态 + 行内容 + 页脚
 * + 回到顶部 / 定位当前播放悬浮球。行内容由 [content] 提供。
 */
@Composable
fun DetailListView(
    songs: List<Song>,
    isLoading: Boolean,
    isLoadingMore: Boolean,
    hasMore: Boolean,
    error: String?,
    content: LazyListScope.(highlightIndex: Int) -> Unit,
    modifier: Modifier = Modifier,
    listState: LazyListState = rememberLazyListState(),
    currentSongId: String? = null,
    emptyText: String = "列表光秃秃的，啥都没有哦",
    header: (@Composable () -> Unit)? = null,
    stickyTop: (@Composable () -> Unit)? = null,
    showColumnHeader: Boolean = true,
    showAlbumColumn: Boolean = true,
    showDuration: Boolean = true,
    empty: Boolean = songs.isEmpty(),
    showSkeleton: Boolean = isLoading && songs.isEmpty(),
    showFooter: Boolean = songs.isNotEmpty(),
    locateEnabled: Boolean = true,
    onRetry: (() -> Unit)? = null,
    headerCollapsed: Boolean = false,
    onBackToTop: () -> Unit = {},
) {
    val background = MaterialTheme.colorScheme.background
    val currentSongIndex = currentSongId?.let { id -> songs.indexOfFirst { it.id == id } } ?: -1
    val scope = rememberCoroutineScope()
    val highlightIndex = remember { mutableStateOf(-1) }

    Box(modifier.fillMaxSize().background(background)) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize().navigationBarsPadding()
                .softEdges(top = if (listState.canScrollBackward) 12.dp else 0.dp,
                    bottom = if (listState.canScrollForward) 20.dp else 0.dp).testTag("detail-list"),
        ) {
            header?.let { content ->
                item(key = "detail-header") { content() }
            }
            if (stickyTop != null || showColumnHeader) {
                stickyHeader("detail-chrome") {
                    StickyInsetBox(background, listState, "detail-chrome") {
                        Column {
                            stickyTop?.invoke()
                            if (showColumnHeader) SongListColumnHeader(
                                showAlbum = showAlbumColumn,
                                showDuration = showDuration,
                                background = Color.Transparent,
                            )
                        }
                    }
                }
            }
            when {
                showSkeleton -> items(SkeletonRowCount) { SongRowSkeleton() }
                empty -> item(key = "empty") {
                    ListEmptyState(
                        message = error ?: emptyText,
                        subtitle = if (error != null) "换个方式再试试" else "这里一首歌都没有",
                    )
                }
            }
            if (error != null) {
                item(key = "detail-load-error") {
                    androidx.compose.foundation.layout.Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                        if (!empty) Text("部分内容未加载：$error", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        onRetry?.let { retry -> TextButton(onClick = retry) { Text("重试") } }
                    }
                }
            }
            content(highlightIndex.value)
            if (showFooter && error == null) {
                item(key = "footer") {
                    ListFooter(isLoadingMore = isLoadingMore, hasMore = hasMore)
                }
            }
        }
        DetailFloatButtons(
            modifier = Modifier.align(Alignment.BottomEnd),
            listState = listState,
            currentSongIndex = currentSongIndex,
            locateEnabled = locateEnabled,
            headerCollapsed = headerCollapsed,
            onBackToTop = onBackToTop,
            onLocate = {
                val target = currentSongIndex
                if (target >= 0) {
                    scope.launch {
                        highlightIndex.value = -1
                        val leadingItems = (if (header != null) 1 else 0) +
                            (if (stickyTop != null || showColumnHeader) 1 else 0) + (if (error != null) 1 else 0)
                        listState.animateScrollToItem(target + leadingItems)
                        highlightIndex.value = target
                        delay(LocateHighlightMillis)
                        if (highlightIndex.value == target) highlightIndex.value = -1
                    }
                }
            },
        )
    }
}

/** 悬浮球自身订阅滚动状态，避免列表随滚动逐帧重组。 */
@Composable
private fun DetailFloatButtons(
    modifier: Modifier = Modifier,
    listState: LazyListState,
    currentSongIndex: Int,
    locateEnabled: Boolean,
    headerCollapsed: Boolean,
    onBackToTop: () -> Unit,
    onLocate: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val scrolled by remember(listState, headerCollapsed) {
        derivedStateOf {
            headerCollapsed || listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 100
        }
    }
    val locateNeeded by remember(currentSongIndex, locateEnabled) {
        derivedStateOf {
            locateEnabled &&
                currentSongIndex >= 0 &&
                listState.layoutInfo.visibleItemsInfo.none { it.key == "song-$currentSongIndex" }
        }
    }
    Column(
        // Stack above the tools FAB (16dp inset + 56dp FAB + 10dp gap = 82dp) so the two
        // float buttons never overlap it; both float above the mini player.
        modifier = modifier.padding(end = 16.dp, bottom = 82.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        horizontalAlignment = Alignment.End,
    ) {
        AnimatedVisibility(
            visible = locateNeeded,
            enter = fadeIn(),
            exit = fadeOut(),
        ) {
            ListFloatButton(onClick = onLocate) {
                Icon(Icons.Rounded.LocationSearching, contentDescription = "定位当前播放")
            }
        }
        AnimatedVisibility(
            visible = scrolled,
            enter = fadeIn(),
            exit = fadeOut(),
        ) {
            ListFloatButton(onClick = { scope.launch { listState.animateScrollToItem(0); onBackToTop() } }) {
                Icon(Icons.Rounded.KeyboardArrowUp, contentDescription = "回到顶部")
            }
        }
    }
}

/**
 * 吸顶内容让出「状态栏 + 顶栏」高度，避免被顶栏盖住。
 * 只在**真正吸顶**（已贴到列表顶端）时才让位，未吸顶时不留空隙；
 * 过渡动画让顶栏看起来是把内容“顶”下去的。
 */
@Composable
private fun StickyInsetBox(
    background: Color,
    listState: LazyListState,
    stickyKey: String,
    content: @Composable () -> Unit,
) {
    val stuck by remember(listState, stickyKey) {
        derivedStateOf {
            listState.layoutInfo.visibleItemsInfo.any { it.key == stickyKey && it.offset <= 0 }
        }
    }
    val statusBarInset = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val topInset by animateDpAsState(
        targetValue = if (stuck) statusBarInset + DetailTopBarHeight else 0.dp,
        label = "stickyInset",
    )
    Box(
        Modifier
            .fillMaxWidth()
            .background(background)
            .padding(top = topInset),
        content = { content() },
    )
}

private val DetailTopBarHeight = 64.dp

/** 歌曲行内容（默认形态）。[highlightIndex] 命中的行会渐显/渐隐一圈描边提醒。 */
fun LazyListScope.SongListItems(
    songs: List<Song>,
    onClick: (Int) -> Unit,
    onMore: (Song) -> Unit,
    showIndex: Boolean = true,
    showAlbumColumn: Boolean = true,
    showDuration: Boolean = true,
    highlightIndex: Int = -1,
    showAlbumSubtitle: Boolean = true,
    // 详情类列表统一 Auxio 平铺行（首页直接调用 SongRow，不受此默认影响）。
    auxio: Boolean = true,
    numberInsteadOfArtwork: Boolean = false,
) {
    items(songs.size, key = { "song-$it" }) { index ->
        // 圆角行容器在 SongRow 内部，这里只叠定位高亮描边。
        HighlightSongRow(highlighted = index == highlightIndex) {
            SongRow(
                song = songs[index],
                showIndex = if (showIndex) index + 1 else null,
                showAlbumColumn = showAlbumColumn,
                showDuration = showDuration,
                showAlbumSubtitle = showAlbumSubtitle,
                auxio = auxio,
                numberInsteadOfArtwork = numberInsteadOfArtwork,
                // m3e 分段列表：首行上大、末行下大、中间四角小。
                rowPosition = GroupPosition.of(index, songs.size),
                onClick = { onClick(index) },
                onMore = { onMore(songs[index]) },
            )
        }
    }
}

/** 定位提醒：描边与底色随 [highlighted] 渐显渐隐，行内容本身不动。 */
@Composable
private fun HighlightSongRow(
    highlighted: Boolean,
    content: @Composable () -> Unit,
) {
    val alpha by animateFloatAsState(
        targetValue = if (highlighted) 1f else 0f,
        animationSpec = tween(durationMillis = 420),
        label = "locateHighlight",
    )
    val accent = MaterialTheme.colorScheme.primary
    Box(Modifier.fillMaxWidth()) {
        content()
        if (alpha > 0.01f) {
            Canvas(Modifier.matchParentSize()) {
                drawRect(
                    color = accent.copy(alpha = 0.12f * alpha),
                    topLeft = Offset(SonaUi.listGutter.toPx(), 0f),
                    size = Size(
                        (size.width - SonaUi.listGutter.toPx() * 2f).coerceAtLeast(0f),
                        size.height,
                    ),
                )
            }
        }
    }
}

/** 列表页搜索框（对应 SPlayer ListDetail 的模糊搜索输入）。 */
@Composable
fun SongListSearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "在列表中搜索",
) {
    TextField(
        value = query,
        onValueChange = onQueryChange,
        modifier = modifier.fillMaxWidth(),
        placeholder = { Text(placeholder) },
        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
        singleLine = true,
        shape = SonaUi.groupedShape(GroupPosition.SINGLE),
        colors = TextFieldDefaults.colors(
            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
            focusedIndicatorColor = Color.Transparent,
            unfocusedIndicatorColor = Color.Transparent,
            disabledIndicatorColor = Color.Transparent,
        ),
    )
}

private const val SkeletonRowCount = 10

@Composable
private fun ListFloatButton(onClick: () -> Unit, content: @Composable () -> Unit) {
    // 按下时圆 → 有机形（M3E 的按压形状响应），松手弹回。
    val interaction = remember { MutableInteractionSource() }
    SmallFloatingActionButton(
        onClick = onClick,
        interactionSource = interaction,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
        contentColor = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.pressMorph(interaction),
    ) {
        content()
    }
}

@Composable
private fun ListFooter(isLoadingMore: Boolean, hasMore: Boolean) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 18.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        when {
            isLoadingMore -> {
                SonaCircularProgressIndicator(Modifier.size(20.dp))
                Spacer(Modifier.width(10.dp))
                Text(
                    "努力加载中…",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            !hasMore -> {
                Spacer(
                    Modifier
                        .weight(1f)
                        .height(1.dp)
                        .background(MaterialTheme.colorScheme.outlineVariant),
                )
                Text(
                    " 没有更多啦 ~ ",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(
                    Modifier
                        .weight(1f)
                        .height(1.dp)
                        .background(MaterialTheme.colorScheme.outlineVariant),
                )
            }
        }
    }
}

@Composable
private fun SongRowSkeleton() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            // 与 SongRow 同款圆角行容器与外边距，骨架和真实行不跳位。
            .padding(horizontal = SonaUi.listGutter, vertical = 2.dp)
            .clip(SonaUi.cardShape)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .padding(horizontal = 12.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Spacer(Modifier.width(SongRowColumns.IndexWidth).padding(end = 14.dp).size(18.dp))
        Spacer(
            Modifier
                .size(SongRowColumns.CoverSize)
                // 骨架用静态有机圆角：形状语言与真实的 blob 一致，但不逐帧动，
                // 十行占位不会有动画开销。
                .background(
                    MaterialTheme.colorScheme.surfaceContainerHighest,
                    organicSkeletonShape(),
                ),
        )
        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
            Spacer(
                Modifier
                    .fillMaxWidth(0.55f)
                    .height(14.dp)
                    .background(
                        MaterialTheme.colorScheme.surfaceContainerHighest,
                        MaterialTheme.shapes.small,
                    ),
            )
            Spacer(Modifier.height(7.dp))
            Spacer(
                Modifier
                    .fillMaxWidth(0.35f)
                    .height(12.dp)
                    .background(
                        MaterialTheme.colorScheme.surfaceContainer,
                        MaterialTheme.shapes.small,
                    ),
            )
        }
        Spacer(
            Modifier
                .width(48.dp)
                .height(14.dp)
                .background(
                    MaterialTheme.colorScheme.surfaceContainerHighest,
                    MaterialTheme.shapes.small,
                ),
        )
        Spacer(Modifier.size(SongRowColumns.ActionsWidth))
    }
}

@Composable
fun ListEmptyState(message: String, subtitle: String, modifier: Modifier = Modifier) {
    // 空态插图的团块缓慢呼吸（约 4.2s 一轮）；省电/关闭动画时停在圆。
    val breathe = rememberBreatheAmount()
    Column(
        modifier.fillMaxWidth().padding(horizontal = 32.dp, vertical = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.size(72.dp)) {
            Box(
                Modifier.fillMaxSize()
                    .clip(OrganicBlobShape(0.10f + 0.16f * breathe))
                    .background(MaterialTheme.colorScheme.surfaceContainer),
            )
            Icon(
                Icons.Rounded.SearchOff,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.align(Alignment.Center).size(32.dp),
            )
        }
        Spacer(Modifier.height(16.dp))
        Text(
            message,
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}
