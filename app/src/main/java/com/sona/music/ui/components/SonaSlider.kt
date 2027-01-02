// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 lrm-com

package com.sona.music.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics

/**
 * M3E 的 **Expressive 滑块**：粗轨道 + 一颗竖条把手。
 *
 * 与 M3 古典滑块的差别（这套规格来自 m3e-canvas 的 slider 部件与 M3 播放器进度条的既有实现）：
 *  - 轨道 **12dp** 粗、两端全圆，而不是 4dp 细线；
 *  - 把手是一颗 **4×28dp 的竖条**（不是圆点），按下时不放大、靠 `pressScale` 的轻微缩放给反馈；
 *  - 已走的部分是 `primary`，未走的部分是 `surfaceContainerHighest`，两者同一厚度。
 *
 * 为什么沿用 `Slider(thumb =, track =)` 槽位：项目里的播放页进度条已经用这套 API
 * （`PlayerControls.kt:175`）验证过可编译，行为（拖动/点击/无障碍）仍由 M3 组件负责，
 * 我们只换外观 —— 自己写手势会丢掉读屏与键盘操作。
 */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun SonaSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    steps: Int = 0,
    enabled: Boolean = true,
    onValueChangeFinished: (() -> Unit)? = null,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
    activeColor: Color = MaterialTheme.colorScheme.primary,
    inactiveColor: Color = MaterialTheme.colorScheme.surfaceContainerHighest,
) {
    Slider(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier.fillMaxWidth(),
        enabled = enabled,
        valueRange = valueRange,
        steps = steps,
        onValueChangeFinished = onValueChangeFinished,
        interactionSource = interactionSource,
        thumb = {
            Box(
                Modifier
                    .size(width = 4.dp, height = 28.dp)
                    .clip(RoundedCornerShape(percent = 50))
                    .background(if (enabled) activeColor else inactiveColor),
            )
        },
        track = { sliderState ->
            val fraction = if (valueRange.endInclusive > valueRange.start) {
                ((sliderState.value - valueRange.start) / (valueRange.endInclusive - valueRange.start))
                    .coerceIn(0f, 1f)
            } else {
                0f
            }
            Canvas(Modifier.fillMaxWidth().height(12.dp)) {
                val radius = CornerRadius(size.height / 2f, size.height / 2f)
                drawRoundRect(
                    color = inactiveColor,
                    topLeft = Offset.Zero,
                    size = Size(size.width, size.height),
                    cornerRadius = radius,
                )
                if (fraction > 0f) {
                    drawRoundRect(
                        color = if (enabled) activeColor else inactiveColor,
                        topLeft = Offset.Zero,
                        size = Size(size.width * fraction, size.height),
                        cornerRadius = radius,
                    )
                }
            }
        },
    )
}

/**
 * 统一的「滑块设置行」排版（标题行 + 滑块 + 可选的范围标签/说明），
 * 缓存上限、播放速度、歌词字号/粗细、悬浮歌词字号共用这一套，
 * 不再每处自己排 Row —— 之前三处滑块排版各写一份，一眼就能看出"不规范"。
 *
 * [title] 为 null 时不画标题行（调用方已有 SettingRow 标题时用）。
 */
@Composable
fun SonaSliderSetting(
    title: String? = null,
    valueLabel: String? = null,
    value: Float,
    onValueChange: (Float) -> Unit,
    valueRange: ClosedFloatingPointRange<Float>,
    modifier: Modifier = Modifier,
    steps: Int = 0,
    enabled: Boolean = true,
    hint: String? = null,
    minLabel: String? = null,
    maxLabel: String? = null,
    contentDescription: String? = null,
) {
    Column(modifier.fillMaxWidth()) {
        if (title != null) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    title,
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f),
                )
                if (valueLabel != null) {
                    Text(
                        valueLabel,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }
        SonaSlider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
            steps = steps,
            enabled = enabled,
            modifier = Modifier
                .padding(top = if (title != null) 8.dp else 0.dp)
                .then(
                    if (contentDescription != null) {
                        Modifier.semantics { this.contentDescription = contentDescription }
                    } else {
                        Modifier
                    },
                ),
        )
        if (minLabel != null || maxLabel != null) {
            Row(Modifier.fillMaxWidth()) {
                Text(
                    minLabel.orEmpty(),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.weight(1f))
                Text(
                    maxLabel.orEmpty(),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        if (hint != null) {
            Text(
                hint,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp),
            )
        }
    }
}
