package com.sona.music.ui.components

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

/**
 * 详情页顶栏，实现 Auxio `DetailFragment.onOffsetChanged` 的两段式曲线：
 * - 后半程 `inRatio = max(ratio-0.5,0)*2`：标题 alpha + 小位移浮入；
 * - 顶栏背景与标题同一条曲线升起，返回键/标题色随之由白色过渡到主题前景色；
 * - 前半程完全透明，滚动中不会给封面蒙上一层白。
 *
 * Auxio 原版要滚到 100% 才显示完，Sona 把两段整体前移：
 * 25% 起标题开始浮入（此时封面还在淡出，不会出现"封面没了顶栏还没来"的空窗），
 * 70% 就完成收口，不再拖到最后一格。
 *
 * 折叠进度在本组件内部订阅，避免整屏随滚动逐帧重组。
 */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun DetailTopBar(
    listState: LazyListState,
    title: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    headerHeight: Dp = 440.dp,
    collapseProgress: Float? = null,
    actions: @Composable RowScope.() -> Unit = {},
) {
    val progress = (collapseProgress ?: rememberDetailCollapse(listState, headerHeight)).coerceIn(0f, 1f)
    // 标题：25% 起，70% 满
    val inRatio = ((progress - 0.25f) / 0.45f).coerceIn(0f, 1f)
    // 背景：稍晚起步、稍早收口，尽量少给封面压白，又不至于让标题悬在半空
    val bgRatio = ((progress - 0.38f) / 0.32f).coerceIn(0f, 1f)
    // 封面淡出进度，决定标题由白色过渡到主题前景色的时机
    val coverOutRatio = (progress * 2f).coerceIn(0f, 1f)
    val lift = inRatio
    val background = MaterialTheme.colorScheme.background
    val onSurface = MaterialTheme.colorScheme.onSurface
    val contentColor = lerp(Color.White, onSurface, maxOf(coverOutRatio, bgRatio))
    val smallOffset = with(LocalDensity.current) { 8.dp.toPx() }
    Box(
        modifier.background(background.copy(alpha = bgRatio)),
    ) {
        TopAppBar(
            modifier = Modifier.statusBarsPadding(),
            title = {
                Text(
                    text = title,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = contentColor,
                    modifier = Modifier.graphicsLayer {
                        alpha = inRatio
                        translationY = smallOffset * (1f - inRatio)
                    },
                )
            },
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "返回",
                        tint = contentColor,
                    )
                }
            },
            actions = actions,
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = Color.Transparent,
                titleContentColor = contentColor,
                navigationIconContentColor = contentColor,
                actionIconContentColor = contentColor,
            ),
        )
    }
}
