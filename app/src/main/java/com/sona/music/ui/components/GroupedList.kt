// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 lrm-com

package com.sona.music.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.runtime.remember
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.sona.music.ui.theme.GroupPosition
import com.sona.music.ui.theme.SonaUi
import androidx.compose.material3.HorizontalDivider
import com.sona.music.ui.theme.SonaMotion

/**
 * Material 3 Expressive 的**分段列表**容器：同一个组里相邻行只隔 [SonaUi.groupedItemGap]，
 * 内侧小圆角贴合、整组外侧大圆角（见 [com.sona.music.ui.theme.groupedItemShape]）。
 *
 * 之前每行都是独立 card + 行缝，视觉上是一串药丸；截图要求的是"一整块圆角板"。
 * 这里的 surface 只负责底色与形状，按压/选中反馈由子项自己完成。
 */
@Composable
internal fun GroupedItemSurface(
    position: GroupPosition,
    modifier: Modifier = Modifier,
    color: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.surfaceContainerHigh,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier
            .fillMaxWidth()
            .padding(vertical = SonaUi.groupedItemGap / 2)
            .background(color, SonaUi.groupedShape(position)),
        content = content,
    )
}

/**
 * 内容列表（歌单/专辑/歌曲）的分隔线。
 *
 * 这一轮把内容列表的圆角矩形容器全部去掉：一行内容的容器本身不携带任何信息
 * （既不是可选中项，也不是卡片），只会让整页变成"一叠灰盒子"。改成
 * 透明底 + 一条缩进到标题起始位置的分隔线，密度更高、也更接近 M3 的列表观感。
 *
 * 设置页里携带选中状态的选项组**不走**这里，那里的容器是选中反馈的一部分。
 */
@Composable
internal fun ListRowDivider(inset: Dp = 99.dp) {
    HorizontalDivider(
        modifier = Modifier.padding(start = inset),
        thickness = 1.dp,
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
    )
}

/** 分段列表一行：主题色面、Material 状态层与可选中语义。 */
@Composable
internal fun GroupedItem(
    position: GroupPosition,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
    selected: Boolean? = null,
    enabled: Boolean = true,
    background: androidx.compose.ui.graphics.Color? = null,
    content: @Composable RowScope.() -> Unit,
) {
    val tint = background ?: MaterialTheme.colorScheme.surfaceContainer
    val shape = SonaUi.groupedShape(position)
    val pressSource = remember { MutableInteractionSource() }
    Column(
        modifier
            .fillMaxWidth()
            .padding(vertical = SonaUi.groupedItemGap / 2)
            .then(if (onClick != null) Modifier.pressScale(pressSource) else Modifier)
            // ★ clip 必须在 background / clickable 之前：background(color, shape) 只画圆角底，
            //   节点本身仍是矩形，涟漪会沿矩形四角溢出（"涟漪超位"的根因）。
            .clip(shape)
            .background(tint)
            .then(
                if (onClick != null) {
                    Modifier
                        .semantics {
                            selected?.let { this.selected = it }
                            role = Role.Button
                        }
                        .clickable(
                            interactionSource = pressSource,
                            indication = LocalIndication.current,
                            enabled = enabled,
                            onClick = onClick,
                        )
                } else {
                    Modifier
                },
            ),
    ) {
        // 这一行本身就是完整的点击目标（最小 56dp），显式清零 M3 的 48dp 交互尺寸内边距，
        // 否则每个选项行下方会多出一条无意义空白，分段列表看起来"没对齐"。
        CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides Dp.Unspecified) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                content = content,
            )
        }
    }
}

/**
 * 分组选项行：m3e 的单选列表不是裸 [androidx.compose.material3.RadioButton] 排在透明行里，
 * 而是"整行是可点表面 + 选中行着色 + 右侧勾选"。设置里的音质/音效/排序/逐字高亮都用它。
 */
@Composable
internal fun ChoiceRow(
    title: String,
    selected: Boolean,
    position: GroupPosition,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    enabled: Boolean = true,
) {
    val container by animateColorAsState(
        targetValue = when {
            selected -> MaterialTheme.colorScheme.secondaryContainer
            else -> MaterialTheme.colorScheme.surfaceContainer
        },
        animationSpec = tween(SonaUi.motionStandardMillis, easing = SonaMotion.standard),
        label = "choiceRowContainer",
    )
    GroupedItem(
        position = position,
        onClick = onClick,
        modifier = modifier,
        selected = selected,
        enabled = enabled,
        background = container,
    ) {
        // 选中态由 GroupedItem 写在整行（可合并的）语义节点上，读屏与测试都从行上读到，
        // 不依赖内部那个小勾选图标是否存在。
        Column(Modifier.weight(1f)) {
            Text(
                title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = if (selected) FontWeight.Medium else FontWeight.Normal,
                color = if (!enabled) MaterialTheme.colorScheme.onSurfaceVariant
                else if (selected) MaterialTheme.colorScheme.onSecondaryContainer
                else MaterialTheme.colorScheme.onSurface,
            )
            if (subtitle != null) {
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (selected) MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.78f)
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 2.dp),
                )
            }
        }
        if (selected) {
            Box(
                Modifier
                    .size(24.dp)
                    // 与歌曲行的播放/选中徽标同一套有机形状，不再是硬圆圈。
                    .clip(OrganicBlobShape(0.28f))
                    .background(MaterialTheme.colorScheme.primary),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.Rounded.Check,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(16.dp),
                )
            }
        } else {
            Spacer(Modifier.size(24.dp))
        }
    }
}

/** 分组列表里的小节标题：m3e 用 titleSmall + primary 色，与行内文字拉开层级。 */
@Composable
internal fun GroupLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = modifier.padding(start = 16.dp, end = 16.dp, top = 18.dp, bottom = 6.dp),
    )
}

/** 提供 onPrimaryContainer 内容的 40dp 图标底，让分组行保留 m3e 的图标容器。 */
@Composable
internal fun GroupedIcon(
    accent: Boolean = false,
    content: @Composable () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(
                if (accent) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.primaryContainer,
            ),
        contentAlignment = Alignment.Center,
    ) {
        CompositionLocalProvider(
            LocalContentColor provides if (accent) MaterialTheme.colorScheme.onPrimary
            else MaterialTheme.colorScheme.onPrimaryContainer,
        ) { content() }
    }
}
