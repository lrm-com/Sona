// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 lrm-com

package com.sona.music.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import com.sona.music.ui.theme.SonaMotion
import androidx.compose.runtime.getValue

/**
 * 按压反馈的"缩放层"。
 *
 * 为什么需要它：涟漪只表示"点在哪儿"，不表示"按下去有多实"。m3e-canvas 的按钮与瓦片
 * 在按下时是 `transform: scale(0.94)` / `scale(0.96)` + 120ms 标准曲线
 * （`app/globals.css:69-87`），这就是那种"顺手"的手感来源。
 *
 * 用法：**同一个** `InteractionSource` 既交给 `clickable`/`toggleable`，
 * 也交给这个 modifier，两者才不会各拿一份按下状态：
 *
 * ```kotlin
 * val source = remember { MutableInteractionSource() }
 * Row(
 *     Modifier
 *         .pressScale(source, pressedScale = 0.96f)
 *         .clickable(interactionSource = source, indication = LocalIndication.current, onClick = …)
 * )
 * ```
 *
 * ★ 取值：按钮 0.94（canvas 值），列表行/卡片 0.96（行比按钮重，缩太多会晃）。
 * ★ 无障碍：`animateFloatAsState` 在系统"移除动画"时由 Compose 自动退化为瞬时跳变。
 */
@Composable
internal fun rememberPressScale(
    source: InteractionSource,
    pressedScale: Float = 0.96f,
): State<Float> {
    val pressed by source.collectIsPressedAsState()
    return animateFloatAsState(
        targetValue = if (pressed) pressedScale else 1f,
        animationSpec = SonaMotion.standardSpec(SonaMotion.feedbackMillis),
        label = "pressScale",
    )
}

/** 见 [rememberPressScale]：把缩放直接挂到 modifier 链上。 */
@Composable
internal fun Modifier.pressScale(
    source: InteractionSource,
    pressedScale: Float = 0.96f,
): Modifier {
    val scale by rememberPressScale(source, pressedScale)
    return this.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}
