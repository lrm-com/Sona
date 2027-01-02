// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 lrm-com

package com.sona.music.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.lazy.LazyListState
import com.sona.music.ui.theme.SonaUi
import androidx.compose.foundation.layout.padding

/** M3 顶栏三档（m3e-canvas `TOP_BAR_SIZES`：64/112/152，标题 22/24/28）。 */
enum class SonaTopBarSize { SMALL, MEDIUM, LARGE }

/**
 * 全应用统一的顶栏。
 *
 * 统一了之前散在 9 个屏幕里的三种写法：
 * 1. **底色** —— 默认 `Transparent` 的 `TopAppBar` 会落在 `surface` 上，而页面画布是
 *    `background`，两者色差在屏幕顶部形成一条突兀的色带。这里把底衬改成随滚动从透明
 *    渐变到 `background`，顶部与画布始终同色。
 * 2. **状态栏衔接** —— 底衬绘制在 `statusBarsPadding` 之外，状态栏区域与顶栏同一层颜色，
 *    不会出现"状态栏是画布色、顶栏是 surface 色"的断层。
 * 3. **滚动分隔** —— 滚过阈值后淡入一条 `outlineVariant` 发丝线，替代靠色差分隔。
 *
 * 需要"封面沉浸"的屏幕（播放页 / 详情页）不用这个组件：它们有自己的
 * 封面派生 scrim（见 [PlayerArtworkBackdrop] 与 [DetailTopBar]）。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SonaTopBar(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    scrollProgress: Float = 1f,
    scrimColor: Color = MaterialTheme.colorScheme.background,
    divider: Boolean = false,
    animateTitle: Boolean = false,
    /**
     * 顶栏尺寸档（m3e-canvas `TOP_BAR_SIZES`）：
     * SMALL 64 / MEDIUM 112 / LARGE 152，标题 22 / 24 / 28sp。
     *
     * 只有 SMALL 是一行式；MEDIUM/LARGE 把标题挪到图标行下面单独一行，
     * 并随 [scrollProgress]（0 = 顶部，1 = 已滚）收拢回 64dp —— 这是 M3 的
     * "大标题随滚动折叠"行为，之前全 App 只有 64dp 一档。
     */
    size: SonaTopBarSize = SonaTopBarSize.SMALL,
    actions: @Composable RowScope.() -> Unit = {},
) {
    val progress = scrollProgress.coerceIn(0f, 1f)
    Column(modifier.fillMaxWidth()) {
        Box(
            Modifier
                .fillMaxWidth()
                .background(scrimColor.copy(alpha = progress))
                .statusBarsPadding(),
        ) {
            TopAppBar(
                windowInsets = androidx.compose.foundation.layout.WindowInsets(0, 0, 0, 0),
                title = {
                    val inlineAlpha = if (size == SonaTopBarSize.SMALL) 1f
                    else ((progress - 0.55f) / 0.45f).coerceIn(0f, 1f)
                    if (inlineAlpha > 0f) {
                        Box(Modifier.graphicsLayer { alpha = inlineAlpha }) {
                            if (subtitle == null) {
                                TitleText(title, animateTitle, size)
                            } else {
                                Column {
                                    TitleText(title, animateTitle, size)
                                    Text(
                                        subtitle,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                },
                navigationIcon = {
                    if (onBack != null) {
                        SonaIconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "返回")
                        }
                    }
                },
                actions = actions,
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent,
                    scrolledContainerColor = Color.Transparent,
                ),
            )
        }
        if (size != SonaTopBarSize.SMALL) {
            // 展开态独占的标题行：高度随滚动从 88dp（LARGE）/ 48dp（MEDIUM）收到 0。
            val expandedHeight = if (size == SonaTopBarSize.LARGE) 88.dp else 48.dp
            val collapse = (1f - progress).coerceIn(0f, 1f)
            val titleAlpha = ((0.9f - progress) / 0.35f).coerceIn(0f, 1f)
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(expandedHeight * collapse)
                    .clipToBounds()
                    .padding(horizontal = 16.dp),
                contentAlignment = Alignment.BottomStart,
            ) {
                if (titleAlpha > 0f) {
                    Column(Modifier.padding(bottom = 12.dp).graphicsLayer { alpha = titleAlpha }) {
                        Text(
                            text = title,
                            style = if (size == SonaTopBarSize.LARGE) {
                                MaterialTheme.typography.headlineMedium
                            } else {
                                MaterialTheme.typography.headlineSmall
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (subtitle != null) {
                            Text(
                                text = subtitle,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
        if (divider) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = progress * 0.6f)),
            )
        }
    }
}

/** 标题切换时做一次极短的位移淡入，避免二级页切换时文字硬跳。 */
@Composable
private fun TitleText(title: String, animate: Boolean, size: SonaTopBarSize = SonaTopBarSize.SMALL) {
    val style = if (size == SonaTopBarSize.LARGE) {
        MaterialTheme.typography.headlineSmall
    } else {
        MaterialTheme.typography.titleLarge
    }
    if (!animate) {
        Text(title, style = style, maxLines = 1, overflow = TextOverflow.Ellipsis)
        return
    }
    AnimatedContent(
        targetState = title,
        transitionSpec = {
            // 淡入淡出走 Float spec，位移走 IntOffset spec —— 两者类型不同，不能共用一个变量。
            val fade = tween<Float>(durationMillis = SonaUi.motionShortMillis)
            val slide = tween<IntOffset>(durationMillis = SonaUi.motionShortMillis)
            (fadeIn(fade) + slideInVertically(slide) { it / 3 }) togetherWith
                (fadeOut(fade) + slideOutVertically(slide) { -it / 3 })
        },
        label = "topBarTitle",
    ) { value ->
        Text(value, style = style, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/**
 * 从 [LazyListState] 派生顶栏底衬进度：0 = 列表贴顶（透明），1 = 已滚过 [threshold]。
 *
 * 直接读 `firstVisibleItemScrollOffset` 会让顶栏在列表换页时跳变，所以按"当前页偏移 +
 * 已滚过的整页数"折算成连续值。
 */
@Composable
fun rememberTopBarProgress(
    listState: LazyListState,
    threshold: Dp = 56.dp,
): Float {
    val thresholdPx = with(androidx.compose.ui.platform.LocalDensity.current) {
        threshold.roundToPx().coerceAtLeast(1)
    }
    return remember(listState, thresholdPx) {
        derivedStateOf {
            when {
                listState.firstVisibleItemIndex > 0 -> 1f
                else -> (listState.firstVisibleItemScrollOffset.toFloat() / thresholdPx).coerceIn(0f, 1f)
            }
        }
    }.value
}
