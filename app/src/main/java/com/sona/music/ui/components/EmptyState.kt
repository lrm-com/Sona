// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 lrm-com

package com.sona.music.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.sona.music.ui.theme.SonaUi

/**
 * 空态插图：一组大小/轮廓/颜色各不相同的有机团块。
 *
 * 构图固定（不是每次随机摆），保证"同一个家族"：
 *
 * ```
 *        [S 角感]        [M 柔粉]
 *              [ L 主块 + 图标 ]
 *   [M 次块]
 *                          [XS 点缀]
 * ```
 *
 * [tint] 用来做弱化：列表里的空态比整页空态更轻。
 */
@Composable
internal fun BlobIllustration(
    icon: ImageVector?,
    modifier: Modifier = Modifier,
    animate: Boolean = true,
    compact: Boolean = false,
) {
    val scheme = MaterialTheme.colorScheme
    // 呼吸只改形变量，不改尺寸 —— 尺寸变化会让整幅插画抖动。
    val breathe = if (animate) rememberBreatheAmount() else 0f
    val scale = if (compact) 0.72f else 1f
    fun dp(value: Int): Dp = (value * scale).dp
    val morph = 0.86f + 0.14f * breathe

    Box(Modifier.size(dp(240), dp(196))) {
        // 主块：占据视觉重心，图标落在它中心。
        Box(
            Modifier
                .offset(dp(46), dp(30))
                .size(dp(148))
                .clip(OrganicBlobShape(morph, BlobVariant.LOBED))
                .background(scheme.primaryContainer),
            contentAlignment = Alignment.Center,
        ) {
            if (icon != null) {
                Icon(
                    icon,
                    contentDescription = null,
                    tint = scheme.onPrimaryContainer,
                    modifier = Modifier.size(dp(48)),
                )
            }
        }
        // 右上：柔和的第三色块。
        Blob(scheme.tertiaryContainer, dp(96), dp(150), dp(4), morph, BlobVariant.SOFT)
        // 左下：更淡的次色块。
        Blob(scheme.secondaryContainer.copy(alpha = 0.62f), dp(86), dp(2), dp(112), morph, BlobVariant.SOFT)
        // 左上：小而角感强，做视觉锚点。
        Blob(scheme.onSurfaceVariant.copy(alpha = 0.55f), dp(40), dp(40), dp(6), morph, BlobVariant.ANGULAR)
        // 右下：最小点缀。
        Blob(scheme.primary.copy(alpha = 0.45f), dp(26), dp(194), dp(150), morph, BlobVariant.PEBBLE)
    }
}

@Composable
private fun Blob(color: Color, size: Dp, x: Dp, y: Dp, morph: Float, variant: BlobVariant) {
    Box(
        Modifier
            .offset(x, y)
            .size(size)
            .clip(OrganicBlobShape(morph, variant))
            .background(color),
    )
}

/**
 * 全应用统一空态：插画 + 标题 + 一句"能做什么" + 可选按钮。
 *
 * 之前 7 处空态是 4 种写法、6 处只有一行灰字，是"界面粗糙感"最集中的来源。
 * 新代码一律走这里，不要再手写 `Text("暂无内容")`。
 */
@Composable
fun SonaEmptyState(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    compact: Boolean = false,
    actions: @Composable (() -> Unit)? = null,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 32.dp, vertical = if (compact) 24.dp else 40.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (icon != null) {
            BlobIllustration(icon = icon, compact = compact)
        }
        Spacer(Modifier.height(if (compact) 14.dp else 20.dp))
        Text(
            title,
            style = if (compact) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleLarge,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        if (actions != null) {
            Spacer(Modifier.height(if (compact) 14.dp else 20.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(SonaUi.compactGap),
                verticalAlignment = Alignment.CenterVertically,
                content = { actions() },
            )
        }
    }
}
