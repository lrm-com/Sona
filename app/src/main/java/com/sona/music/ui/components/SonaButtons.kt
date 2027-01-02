// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 lrm-com

package com.sona.music.ui.components

import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sona.music.ui.theme.SonaUi

/**
 * M3E 的按钮尺寸体系（`m3e-canvas lib/tokens.ts:12-18`）。
 *
 * ```
 * xs 32 · s 40 · M(默认) 56 · l 96 · xl 136
 * M 档：横向内边距 24、图标 24、标签 16sp、图标-文字 8
 * ```
 *
 * 为什么要有这一层：Compose M3 的 `Button` 默认高 **40dp**、标签 labelLarge(14sp)，
 * 那是"古典 M3"。M3E 的主行动是 **56dp / 24dp 图标 / 16sp** —— 全 App 都用默认按钮，
 * 观感就是"矮一档、老一版"，这是"看着不像 M3E"最直观的一条（第六轮修正）。
 *
 * - 形状：胶囊（R_FULL），按下 `scale 0.94` + 120ms 标准曲线（canvas `globals.css:69-76`）；
 * - 圆角/高度都不随内容跳动：`heightIn(min = 56.dp)` + 固定 24dp 图标位。
 */
@Composable
fun SonaButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: ImageVector? = null,
    /** true = `primaryContainer` 面料（次要但仍是主行动级尺寸）。 */
    tonal: Boolean = false,
    containerColor: Color? = null,
    contentColor: Color? = null,
) {
    val container = when {
        containerColor != null -> containerColor
        tonal -> MaterialTheme.colorScheme.primaryContainer
        else -> MaterialTheme.colorScheme.primary
    }
    val content = when {
        contentColor != null -> contentColor
        tonal -> MaterialTheme.colorScheme.onPrimaryContainer
        else -> MaterialTheme.colorScheme.onPrimary
    }
    val source = remember { MutableInteractionSource() }
    Row(
        modifier = modifier
            .heightIn(min = 56.dp)
            .pressScale(source, pressedScale = 0.94f)
            .clip(SonaUi.pillShape)
            .background(if (enabled) container else container.copy(alpha = 0.38f))
            .clickable(
                interactionSource = source,
                indication = LocalIndication.current,
                enabled = enabled,
                onClick = onClick,
            )
            .padding(horizontal = 24.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CompositionLocalProvider(LocalContentColor provides content) {
            if (icon != null) {
                Icon(icon, contentDescription = null, modifier = Modifier.size(24.dp))
                Spacer(Modifier.width(8.dp))
            }
            Text(
                text = text,
                fontSize = 16.sp,
                fontWeight = FontWeight.Medium,
                color = content,
            )
        }
    }
}

/**
 * M3E 的图标按钮：**48dp** 容器、24dp 图标（`tokens.ts:1192` `iconButton: w/h 48, radius 24`）。
 *
 * 之前全用 Compose 默认的 40dp 容器，顶栏一排动作按钮比 M3E 小一圈。
 */
@Composable
fun SonaIconButton(
    icon: ImageVector,
    contentDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    size: Dp = 48.dp,
    tint: Color = LocalContentColor.current,
) {
    val source = remember { MutableInteractionSource() }
    Box(
        modifier = modifier
            .size(size)
            .pressScale(source, pressedScale = 0.94f)
            .clip(CircleShape)
            .clickable(
                interactionSource = source,
                indication = LocalIndication.current,
                enabled = enabled,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (enabled) tint else tint.copy(alpha = 0.38f),
            modifier = Modifier.size(24.dp),
        )
    }
}
