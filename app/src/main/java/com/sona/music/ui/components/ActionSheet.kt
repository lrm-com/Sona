// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 lrm-com

package com.sona.music.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.sona.music.ui.theme.GroupPosition
import com.sona.music.ui.theme.SonaUi

/**
 * 统一的"一列操作"弹层。
 *
 * 这一轮把所有 `DropdownMenu`（排序 / 播放模式 / 主题色来源 / 多选批量操作 / 详情页更多）
 * 换成底部弹层：手机上菜单会贴着触发按钮弹出、被屏幕边缘挤成窄条，且一行只有文字没有
 * 图标与副标题；弹层有统一标题、完整行高和明确的关闭手势，也是 M3 对"行动列表"的推荐形态。
 *
 * 约定：
 * - 一定有标题（很多旧弹层光秃秃地只有几行字，看不出上下文）；
 * - `skipPartiallyExpanded = true`：这些都是短列表，半展开只会多一次拖动；
 * - 行用 [SonaActionRow]，与设置页的行视觉一致（同一套分组形状与间距）。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SonaActionSheet(
    title: String,
    onDismiss: () -> Unit,
    subtitle: String? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    ModalBottomSheet(
        shape = SonaUi.sheetShape,
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = SonaUi.pageGutter)
                .padding(bottom = 24.dp),
        ) {
            Text(
                title,
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(start = 4.dp, bottom = if (subtitle == null) 10.dp else 2.dp),
            )
            if (subtitle != null) {
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 4.dp, bottom = 10.dp),
                )
            }
            content()
        }
    }
}

/** 弹层里的一行动作：可选前置图标 + 标题 + 可选副标题。 */
@Composable
internal fun SonaActionRow(
    title: String,
    onClick: () -> Unit,
    position: GroupPosition = GroupPosition.SINGLE,
    icon: ImageVector? = null,
    subtitle: String? = null,
    enabled: Boolean = true,
) {
    GroupedItem(
        position = position,
        onClick = onClick,
        enabled = enabled,
        // 弹层里不用 GroupedItem 的选中态：这些是"做一件事"，不是"选一个值"。
        background = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        if (icon != null) {
            Icon(
                icon,
                contentDescription = null,
                tint = if (enabled) MaterialTheme.colorScheme.onSurfaceVariant
                else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.38f),
                // 行内已有 14dp 的 spacedBy，这里不再额外加间距。
                modifier = Modifier
                    .size(SonaUi.iconSizeDefault)
                    .align(Alignment.CenterVertically),
            )
        }
        Column(Modifier.weight(1f)) {
            Text(
                title,
                style = MaterialTheme.typography.bodyLarge,
                color = if (enabled) MaterialTheme.colorScheme.onSurface
                else MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (subtitle != null) {
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 2.dp),
                )
            }
        }
    }
}
