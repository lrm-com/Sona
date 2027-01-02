// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 lrm-com

package com.sona.music.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import com.sona.music.ui.theme.SonaUi
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.sqrt
import com.sona.music.ui.theme.SonaMotion

/** Lives in the caller's theme (including artwork dialogs). Long press never also plays a row. */
@Composable
internal fun rememberFullNameAction(value: String, label: String = "完整名称"): () -> Unit {
    var visible by remember(value) { mutableStateOf(false) }
    val clipboard = LocalClipboardManager.current
    if (visible) AlertDialog(
        onDismissRequest = { visible = false }, title = { Text(label) },
        text = { SelectionContainer { Column(Modifier.heightIn(max = 320.dp).verticalScroll(rememberScrollState())) { Text(value) } } },
        confirmButton = { SonaTextButton(onClick = { visible = false }) { Text("关闭") } },
        dismissButton = { SonaTextButton(onClick = { clipboard.setText(AnnotatedString(value)); visible = false }) { Text("复制") } },
    )
    return { visible = true }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun Modifier.nameActions(value: String, onClick: () -> Unit): Modifier =
    nameActions(value, true, onClick)

@Composable
internal fun Modifier.nameActions(
    value: String,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    longClickLabel: String = "歌曲属性",
): Modifier = nameActions(value, true, onClick, onLongClick, longClickLabel)

/**
 * The press wave is clipped to the card path, not the content layer. Clipping the clickable
 * Row/Column itself also clips descenders and subtitle text at the rounded bottom corners.
 *
 * `enabled` 有默认值：分段列表行只想设置 `grouped` 时不必再重复写 `enabled = true`。
 * `grouped` 放在最后，所以尾随 lambda（`nameActions(title) { ... }`）仍然命中
 * 上面那个「最后一个参数是函数类型」的短重载，不会被这个长重载抢走。
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun Modifier.nameActions(
    value: String,
    enabled: Boolean = true,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
    longClickLabel: String = "显示完整名称",
    // 分段列表行：波纹裁剪半径跟随组形状（外侧 28dp）。行本身已被 groupedShape 裁剪，
    // 这里取更大的半径只是为了不把波纹在内侧小圆角处切掉一块。
    grouped: Boolean = false,
): Modifier {
    val longAction = onLongClick ?: rememberFullNameAction(value)
    val interactions = remember { MutableInteractionSource() }
    val progress = remember { Animatable(0f) }
    var pressPosition by remember { mutableStateOf(Offset.Zero) }
    val waveColor = MaterialTheme.colorScheme.primary

    LaunchedEffect(interactions) {
        var animation: Job? = null
        interactions.interactions.collect { interaction ->
            when (interaction) {
                is PressInteraction.Press -> {
                    pressPosition = interaction.pressPosition
                    animation?.cancel()
                    animation = launch {
                        progress.snapTo(0f)
                        // 380ms 与 M3 的 pressed 状态层节奏一致（旧值 420ms 偏慢）。
                        progress.animateTo(1f, tween(SonaUi.motionEmphasizedMillis, easing = FastOutSlowInEasing))
                    }
                }
                is PressInteraction.Release, is PressInteraction.Cancel -> {
                    animation?.cancel()
                    animation = launch { progress.animateTo(0f, tween(SonaUi.motionStandardMillis, easing = SonaMotion.standard)) }
                }
            }
        }
    }

    return drawWithCache {
        val radius = minOf(
            (if (grouped) SonaUi.groupOuterRadius else SonaUi.cardRadius).toPx(),
            size.minDimension / 2f,
        )
        val shapePath = Path().apply {
            addRoundRect(
                RoundRect(
                    left = 0f,
                    top = 0f,
                    right = size.width,
                    bottom = size.height,
                    cornerRadius = CornerRadius(radius, radius),
                ),
            )
        }
        val farthestCorner = sqrt(size.width * size.width + size.height * size.height)
        onDrawWithContent {
            drawContent()
            val amount = progress.value
            if (amount > 0f) {
                clipPath(shapePath) {
                    // M3 pressed state layer 基线是 0.10；这里用 0.12 是因为扩散成
                    // 圆形后单位面积密度被摊薄，0.10 在深色画布上几乎看不见。
                    drawCircle(
                        color = waveColor.copy(alpha = 0.12f * (1f - amount * 0.38f)),
                        center = pressPosition,
                        radius = farthestCorner * amount,
                    )
                }
            }
        }
    }.combinedClickable(
        enabled = enabled,
        interactionSource = interactions,
        indication = null,
        onClick = onClick,
        onLongClick = longAction,
        onLongClickLabel = longClickLabel,
    )
}
