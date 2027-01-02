// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 lrm-com

package com.sona.music.ui.components

import androidx.compose.foundation.LocalIndication
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.RowScope
import androidx.compose.material3.LocalTextStyle
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowDropDown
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
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sona.music.ui.theme.GroupPosition
import com.sona.music.ui.theme.SonaMotion
import com.sona.music.ui.theme.SonaUi
import androidx.compose.runtime.getValue
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.material.icons.rounded.Check
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import com.sona.music.ui.theme.ClampedRoundedShape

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

/**
 * M3E 的**文字按钮**：不是"没有底色的按钮"，而是**次级动作**的固定档位。
 *
 * 之前全 App 有 28 处裸 `TextButton`（17 个文件）：M3 默认高 40dp、`labelLarge`、
 * 圆角形状，和 56dp 的 `SonaButton` 排在一起时矮一档、圆角也不同类。
 * 现在统一为：**48dp 命中区 + 胶囊 + 16dp 内边距 + 按下 0.96**，
 * 与图标按钮的 48dp 网格对齐；视觉上仍是无底色的次级动作。
 */
@Composable
fun SonaTextButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    contentColor: Color = MaterialTheme.colorScheme.primary,
    content: @Composable RowScope.() -> Unit,
) {
    val source = remember { MutableInteractionSource() }
    Row(
        modifier = modifier
            .heightIn(min = 48.dp)
            .pressScale(source, pressedScale = 0.96f)
            .clip(SonaUi.pillShape)
            .clickable(
                interactionSource = source,
                indication = LocalIndication.current,
                enabled = enabled,
                onClick = onClick,
            )
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        CompositionLocalProvider(
            LocalContentColor provides if (enabled) contentColor else contentColor.copy(alpha = 0.38f),
            LocalTextStyle provides MaterialTheme.typography.labelLarge,
        ) {
            content()
        }
    }
}

/**
 * `SonaIconButton` 的**内容版**：与 M3 `IconButton(onClick) { Icon(...) }` 同形，
 * 便于把散落各处的裸 `IconButton`（28 处 / 12 文件）直接换过来 —— 命中区 48dp、
 * 圆形裁剪、按下 0.94 保持一致。
 */
@Composable
fun SonaIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    size: Dp = 48.dp,
    content: @Composable () -> Unit,
) {
    val source = remember { MutableInteractionSource() }
    val base = LocalContentColor.current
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
        CompositionLocalProvider(
            LocalContentColor provides if (enabled) base else base.copy(alpha = 0.38f),
        ) { content() }
    }
}

/**
 * M3E 的 **Split button**：一个按钮切成两段 —— 承载动作的主段 + 展开菜单的箭头段。
 *
 * 规范（m3e-canvas `tokens.ts:73-83`）：
 *  - 主段就是同尺寸的普通按钮（这里复用 56dp / padX 24 / icon 24 / 16sp）；
 *  - 两段之间留 **2dp** 发丝缝（`SPLIT_GAP = 2`）；
 *  - 箭头段宽度 = 图标 24 + 更紧的内边距（`trailPadX = round(padX * 0.6)` = 14）。
 *
 * 之前这类"主操作 + 相关动作"只能拆成两个并排按钮，读起来是两件事；
 * split button 表达的是"同一件事的两种入口"。
 */
@Composable
fun SonaSplitButton(
    text: String,
    onClick: () -> Unit,
    onMenu: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: ImageVector? = null,
    tonal: Boolean = false,
    containerColor: Color? = null,
    contentColor: Color? = null,
    menuContentDescription: String? = null,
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
    val mainSource = remember { MutableInteractionSource() }
    val menuSource = remember { MutableInteractionSource() }
    Row(
        modifier = modifier
            .height(IntrinsicSize.Min)
            .heightIn(min = 56.dp)
            .clip(SonaUi.pillShape)
            .background(if (enabled) container else container.copy(alpha = 0.38f)),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            modifier = Modifier
                .pressScale(mainSource, pressedScale = 0.94f)
                .clickable(
                    interactionSource = mainSource,
                    indication = LocalIndication.current,
                    enabled = enabled,
                    onClick = onClick,
                )
                .padding(start = 24.dp, end = 20.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CompositionLocalProvider(LocalContentColor provides content) {
                if (icon != null) {
                    Icon(icon, contentDescription = null, modifier = Modifier.size(24.dp))
                    Spacer(Modifier.width(8.dp))
                }
                Text(text = text, fontSize = 16.sp, fontWeight = FontWeight.Medium, color = content)
            }
        }
        // 2dp 发丝缝：用容器色透出底色，而不是画一条深色线。
        Box(
            Modifier
                .fillMaxHeight()
                .width(2.dp)
                .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.55f)),
        )
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .width(52.dp)
                .pressScale(menuSource, pressedScale = 0.94f)
                .clickable(
                    interactionSource = menuSource,
                    indication = LocalIndication.current,
                    enabled = enabled,
                    onClick = onMenu,
                ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Outlined.ArrowDropDown,
                contentDescription = menuContentDescription,
                tint = content,
                modifier = Modifier.size(24.dp),
            )
        }
    }
}

/**
 * M3E 的 **Button group**（横向连接组，单选）。
 *
 * 按 Material 官方参考图逐项对齐（不再用列表行的 3dp 缝/48dp 高那套参数）：
 *  - 高度 **56dp**（与主按钮同档），段间缝 **8dp**；
 *  - 首段左外侧、末段右外侧为半高圆角（28dp，正胶囊端）；
 *  - 未选段四角 12dp（media 档），**选中段内侧圆角随选中动到 28dp**，与外侧一致成胶囊；
 *  - 未选 = `secondaryContainer`，选中 = `primary`（强色，不是 container 弱色）；
 *  - 选中段左侧出现勾选图标（18dp，横向展开 + 淡入，240ms 空间曲线）；
 *  - 容器色 160ms 标准曲线过渡，按下整段 0.96。
 *
 * 文字色按底色亮度取（深底亮字 / 浅底暗字），不直接信任 `on*` 角色：
 * 主题不自洽时控件自己也要能读（浅黄底 + 浅字这种事实际发生过）。
 */
@Composable
fun <T> SonaButtonGroup(
    options: List<T>,
    selected: T,
    label: (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    showCheck: Boolean = true,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        options.forEachIndexed { index, option ->
            val position = GroupPosition.of(index, options.size)
            val isSelected = option == selected
            val container by animateColorAsState(
                targetValue = if (isSelected) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.secondaryContainer,
                animationSpec = SonaMotion.standardSpec(SonaMotion.stateMillis),
                label = "buttonGroupContainer",
            )
            val onContainer = if (container.luminance() > 0.5f) {
                Color.Black.copy(alpha = 0.87f)
            } else {
                Color.White.copy(alpha = 0.95f)
            }
            // 内侧圆角随选中状态动：未选 12dp（方中带圆）、选中 28dp（与外侧一致成胶囊）。
            val endRadius by animateFloatAsState(
                targetValue = when (position) {
                    GroupPosition.SINGLE, GroupPosition.LAST -> 28f
                    else -> if (isSelected) 28f else 12f
                },
                animationSpec = SonaMotion.spatialSpec(SonaMotion.geometryMillis),
                label = "buttonGroupRadiusEnd",
            )
            val startRadius by animateFloatAsState(
                targetValue = when (position) {
                    GroupPosition.SINGLE, GroupPosition.FIRST -> 28f
                    else -> if (isSelected) 28f else 12f
                },
                animationSpec = SonaMotion.spatialSpec(SonaMotion.geometryMillis),
                label = "buttonGroupRadiusStart",
            )
            val shape = ClampedRoundedShape(startRadius.dp, endRadius.dp, endRadius.dp, startRadius.dp)
            val source = remember { MutableInteractionSource() }
            Box(
                Modifier
                    .weight(1f)
                    .height(56.dp)
                    .pressScale(source, pressedScale = 0.96f)
                    .clip(shape)
                    .background(container)
                    .semantics { this.selected = isSelected }
                    .clickable(
                        interactionSource = source,
                        indication = LocalIndication.current,
                    ) { onSelect(option) }
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    AnimatedVisibility(
                        visible = isSelected && showCheck,
                        enter = expandHorizontally(SonaMotion.spatialSpec(SonaMotion.geometryMillis)) +
                            fadeIn(SonaMotion.standardSpec(SonaMotion.stateMillis)),
                        exit = shrinkHorizontally(SonaMotion.spatialSpec(SonaMotion.geometryMillis)) +
                            fadeOut(SonaMotion.standardSpec(SonaMotion.feedbackMillis)),
                    ) {
                        Icon(
                            Icons.Rounded.Check,
                            contentDescription = null,
                            tint = onContainer,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    Text(
                        label(option),
                        style = MaterialTheme.typography.labelLarge,
                        color = onContainer,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}
