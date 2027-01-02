// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 lrm-com

package com.sona.music.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.sona.music.data.LyricAnimationMode
import com.sona.music.data.AudioEffectMode
import com.sona.music.data.AudioQuality
import com.sona.music.data.SonaSettings
import com.sona.music.ui.components.SonaButton
import com.sona.music.ui.components.SonaSlider
import com.sona.music.ui.components.ChoiceRow
import com.sona.music.ui.theme.GroupPosition
import com.sona.music.playback.PlaybackAudioInfo
import kotlin.math.abs
import kotlin.math.roundToInt
import com.sona.music.ui.theme.SonaUi
import com.sona.music.ui.components.SonaSliderSetting
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.background

@Composable
internal fun QualityQuickSettings(
    preferred: AudioQuality,
    actual: PlaybackAudioInfo?,
    availableQualities: Set<String>,
    onSelect: (AudioQuality) -> Unit,
) {
    Column(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 16.dp)) {
        Text(
            "偏好音质",
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.padding(bottom = 4.dp),
        )
        actual?.let {
            Text(
                "当前播放：${it.label} · ${it.detail}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 4.dp),
            )
        }
        AudioQuality.entries.forEachIndexed { index, quality ->
            val available = quality.apiValue in availableQualities
            ChoiceRow(
                title = quality.label,
                subtitle = when {
                    actual?.quality == quality.apiValue -> "正在使用"
                    !available -> "当前歌曲不可用"
                    preferred == quality -> "已设为偏好"
                    else -> null
                },
                selected = preferred == quality,
                enabled = available,
                position = GroupPosition.of(index, AudioQuality.entries.size),
                onClick = { onSelect(quality) },
            )
        }
    }
}

/** 倍速档位：0.5×–2.0×。 */
internal val PlaybackSpeedOptions = listOf(0.5f, 0.75f, 1f, 1.25f, 1.5f, 1.75f, 2f)

internal fun formatPlaybackSpeed(speed: Float): String =
    if (speed % 1f == 0f) "${speed.toInt()}×" else "${speed}×"

/**
 * 倍速：一行标题 + 一条离散滑块。
 *
 * 旧实现是 7 个整行 [ChoiceRow]（≈500dp）再加一个与分组标题重复的"倍速"标题，
 * 在一个 3/4 高的 sheet 里读起来非常散。现在压成 3 行，和播放页设置页共用同一个滑块。
 */
@Composable
internal fun SpeedQuickSettings(
    current: Float,
    onSelect: (Float) -> Unit,
) {
    Column(Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 20.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "播放倍速",
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.weight(1f),
            )
            Text(
                formatPlaybackSpeed(current),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.primary,
            )
        }
        Spacer(Modifier.height(4.dp))
        PlaybackSpeedSlider(current = current, onSelect = onSelect)
        Text(
            "影响全部播放来源；FM 电台与峰值模式不受影响。",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** 0.5×–2.0× 的离散滑块，7 个档位。播放页 sheet 与设置页共用。 */
@Composable
internal fun PlaybackSpeedSlider(
    current: Float,
    onSelect: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    val index = PlaybackSpeedOptions.indexOfFirst { abs(it - current) < 0.01f }.coerceAtLeast(0)
    SonaSliderSetting(
        value = index.toFloat(),
        onValueChange = { raw ->
            val next = PlaybackSpeedOptions[
                raw.roundToInt().coerceIn(0, PlaybackSpeedOptions.lastIndex)
            ]
            if (abs(next - current) > 0.01f) onSelect(next)
        },
        valueRange = 0f..PlaybackSpeedOptions.lastIndex.toFloat(),
        steps = PlaybackSpeedOptions.size - 2,
        minLabel = formatPlaybackSpeed(PlaybackSpeedOptions.first()),
        maxLabel = formatPlaybackSpeed(PlaybackSpeedOptions.last()),
        contentDescription = "播放倍速 " + formatPlaybackSpeed(current),
        modifier = modifier,
    )
}

@Composable
internal fun EffectQuickSettings(
    preferred: AudioEffectMode,
    availableEffects: Set<String>,
    onSelect: (AudioEffectMode) -> Unit,
) {
    Column(
        Modifier
            .fillMaxWidth()
            .heightIn(max = 650.dp)
            .verticalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 16.dp),
    ) {
        Text(
            "音效",
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.padding(bottom = 4.dp),
        )
        AudioEffectMode.entries.forEachIndexed { index, effect ->
            val available = effect == AudioEffectMode.ORIGINAL || effect.apiValue in availableEffects
            ChoiceRow(
                title = effect.label,
                subtitle = when {
                    !available -> "当前歌曲不可用"
                    preferred == effect -> "已设为偏好"
                    else -> null
                },
                selected = preferred == effect,
                enabled = available,
                position = GroupPosition.of(index, AudioEffectMode.entries.size),
                onClick = { onSelect(effect) },
            )
        }
    }
}

@Composable
internal fun SleepTimerSheet(
    remainingMs: Long?,
    totalMs: Long?,
    waitingForTrackEnd: Boolean,
    activeFinishCurrent: Boolean,
    onStart: (Long, Boolean) -> Unit,
    onCancel: () -> Unit,
) {
    val active = remainingMs != null || waitingForTrackEnd
    var durationMinutes by remember { mutableFloatStateOf(30f) }
    var finishCurrent by remember(activeFinishCurrent, active) { mutableStateOf(activeFinishCurrent) }
    val activeMaximum = (totalMs?.toFloat()?.div(60_000f) ?: 1f).coerceAtLeast(1f)
    val sliderValue = if (active) {
        (remainingMs?.toFloat()?.div(60_000f) ?: 0f).coerceIn(0f, activeMaximum)
    } else durationMinutes
    Column(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 16.dp)) {
        Text("自动关闭", style = MaterialTheme.typography.titleLarge)
        Text(
            when {
                waitingForTrackEnd -> "倒计时结束，听完当前歌曲后停止"
                remainingMs != null -> "剩余 ${formatSleepDuration(remainingMs)}"
                else -> "${durationMinutes.roundToInt()} 分钟"
            },
            style = MaterialTheme.typography.titleMedium,
            color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(top = 16.dp),
        )
        SonaSlider(
            value = sliderValue,
            onValueChange = { durationMinutes = it },
            valueRange = if (active) 0f..activeMaximum else 5f..180f,
            steps = if (active) 0 else 34,
            enabled = !active,
            modifier = Modifier.padding(top = 8.dp),
        )
        SonaButton(
            text = if (active) "停止" else "开始",
            onClick = {
                if (active) onCancel()
                else onStart(durationMinutes.roundToInt() * 60_000L, finishCurrent)
            },
            tonal = true,
        )
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text("听完当前歌曲停止", style = MaterialTheme.typography.titleMedium)
                Text(
                    "倒计时结束时若仍在播放，则等待这一首播完再停止。",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Switch(
                checked = if (active) activeFinishCurrent else finishCurrent,
                onCheckedChange = { finishCurrent = it },
                enabled = !active,
            )
        }
    }
}

private fun formatSleepDuration(milliseconds: Long): String {
    val totalSeconds = (milliseconds.coerceAtLeast(0L) + 999L) / 1000L
    val hours = totalSeconds / 3600L
    val minutes = (totalSeconds % 3600L) / 60L
    val seconds = totalSeconds % 60L
    return if (hours > 0) "%d:%02d:%02d".format(hours, minutes, seconds)
    else "%02d:%02d".format(minutes, seconds)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun LyricQuickSettings(
    settings: SonaSettings,
    onUpdate: ((SonaSettings) -> SonaSettings) -> Unit,
    scrollable: Boolean = true,
    // contained = 设置页形态：整块套一张圆角矩形卡片，与其它分类的 SettingsCard 同形，
    // 不再是一段裸行贴在列表里（之前与其它设置项割裂的直接原因）；播放页 sheet 里不需要。
    contained: Boolean = false,
) {
    var showHighlightSheet by remember { mutableStateOf(false) }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (contained) {
                    Modifier
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                        .clip(SonaUi.groupedShape(GroupPosition.SINGLE))
                        .background(MaterialTheme.colorScheme.surfaceContainerLow)
                } else {
                    Modifier
                },
            )
            .then(if (scrollable) Modifier.verticalScroll(rememberScrollState()) else Modifier)
            .padding(
                start = 16.dp,
                end = 16.dp,
                top = if (contained) 12.dp else 0.dp,
                bottom = if (contained) 12.dp else 16.dp,
            ),
    ) {
        if (!contained) {
            Text("歌词设置", style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(12.dp))
        }
        SliderSetting(
            title = "字体大小",
            valueLabel = settings.lyricFontSize.toString(),
            value = settings.lyricFontSize.toFloat(),
            range = 16f..36f,
            onValueChange = { value -> onUpdate { it.copy(lyricFontSize = value.roundToInt()) } },
        )
        SwitchSetting(
            title = "居中显示",
            checked = settings.lyricCentered,
            onCheckedChange = { enabled -> onUpdate { it.copy(lyricCentered = enabled) } },
        )
        SwitchSetting(
            title = "交错滚动＋弹簧",
            subtitle = "相邻歌词行依次跟随滚动，结束时以弹簧自然收敛",
            checked = settings.lyricStaggeredScroll,
            onCheckedChange = { enabled -> onUpdate { it.copy(lyricStaggeredScroll = enabled) } },
        )
        SliderSetting(
            title = "字体粗细",
            valueLabel = settings.lyricFontWeight.toString(),
            value = settings.lyricFontWeight.toFloat(),
            range = 300f..800f,
            steps = 4,
            onValueChange = { value ->
                val rounded = (value / 100f).roundToInt() * 100
                onUpdate { it.copy(lyricFontWeight = rounded.coerceIn(300, 800)) }
            },
        )
        SwitchSetting(
            title = "歌词视图模糊",
            subtitle = "轻微模糊非当前行",
            checked = settings.lyricBlur,
            onCheckedChange = { enabled -> onUpdate { it.copy(lyricBlur = enabled) } },
        )
        SwitchSetting(
            title = "淡出效果",
            subtitle = "非当前行按距离降低透明度",
            checked = settings.lyricFade,
            onCheckedChange = { enabled -> onUpdate { it.copy(lyricFade = enabled) } },
        )
        SwitchSetting(
            title = "远离视野",
            subtitle = "非当前行按距离缩小",
            checked = settings.lyricDistant,
            onCheckedChange = { enabled -> onUpdate { it.copy(lyricDistant = enabled) } },
        )
        HorizontalDivider(Modifier.padding(vertical = 8.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { showHighlightSheet = true }
                .padding(vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text("逐字高亮", style = MaterialTheme.typography.titleMedium)
                Text(
                    if (settings.lyricAnimationMode == LyricAnimationMode.AUTO) "自动" else "关闭",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Icon(Icons.Rounded.ChevronRight, contentDescription = "逐字高亮")
        }
        SwitchSetting(
            title = "隐藏歌词界面控制面板",
            checked = settings.hideLyricControls,
            onCheckedChange = { enabled -> onUpdate { it.copy(hideLyricControls = enabled) } },
        )
        HorizontalDivider(Modifier.padding(vertical = 8.dp))
        val filterInvalid = settings.lyricFilterRegex.isNotBlank() &&
            runCatching { Regex(settings.lyricFilterRegex) }.isFailure
        OutlinedTextField(
            value = settings.lyricFilterRegex,
            onValueChange = { regex -> onUpdate { it.copy(lyricFilterRegex = regex) } },
            label = { Text("过滤规则（正则）") },
            placeholder = { Text("翻译|罗马音|\\[") },
            supportingText = {
                Text(
                    when {
                        filterInvalid -> "正则无效，暂不过滤"
                        else -> "匹配到的歌词行会被隐藏；留空则不过滤"
                    },
                )
            },
            isError = filterInvalid,
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        Text(
            "歌词源 · 酷狗",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 12.dp),
        )
    }
    if (showHighlightSheet) {
        ModalBottomSheet(onDismissRequest = { showHighlightSheet = false },
            shape = SonaUi.sheetShape,
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
            Column(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 16.dp)) {
                Text("逐字高亮", style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(bottom = 4.dp))
                LyricAnimationMode.entries.forEachIndexed { index, mode ->
                    ChoiceRow(
                        title = if (mode == LyricAnimationMode.AUTO) "自动" else "关闭",
                        subtitle = if (mode == LyricAnimationMode.AUTO) "有逐字时间轴时按字扫光" else "整行切换，不做逐字动画",
                        selected = settings.lyricAnimationMode == mode,
                        position = GroupPosition.of(index, LyricAnimationMode.entries.size),
                        onClick = {
                            onUpdate { it.copy(lyricAnimationMode = mode) }
                            showHighlightSheet = false
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun SliderSetting(
    title: String,
    valueLabel: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    steps: Int = 0,
    onValueChange: (Float) -> Unit,
) {
    // 委托给统一滑块行：排版只有一处，歌词字号/粗细与缓存上限、倍速长得一样。
    SonaSliderSetting(
        title = title,
        valueLabel = valueLabel,
        value = value,
        onValueChange = onValueChange,
        valueRange = range,
        steps = steps,
        modifier = Modifier.padding(vertical = 10.dp),
    )
}

@Composable
private fun SwitchSetting(
    title: String,
    subtitle: String? = null,
    checked: Boolean,
    enabled: Boolean = true,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            if (subtitle != null) {
                Text(subtitle, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Switch(checked = checked, enabled = enabled, onCheckedChange = onCheckedChange)
    }
}
