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
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import com.sona.music.data.LyricAnimationMode
import com.sona.music.data.AudioEffectMode
import com.sona.music.data.AudioQuality
import com.sona.music.data.SonaSettings
import com.sona.music.playback.PlaybackAudioInfo
import kotlin.math.abs
import kotlin.math.roundToInt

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
        AudioQuality.entries.forEach { quality ->
            val available = quality.apiValue in availableQualities
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .alpha(if (available) 1f else 0.42f)
                    .clickable(enabled = available) { onSelect(quality) },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                RadioButton(
                    selected = preferred == quality,
                    onClick = { if (available) onSelect(quality) },
                    enabled = available,
                )
                Column(Modifier.padding(start = 8.dp)) {
                    Text(quality.label, style = MaterialTheme.typography.titleMedium)
                    Text(
                        when {
                            actual?.quality == quality.apiValue -> "正在使用"
                            !available -> "当前歌曲不可用"
                            preferred == quality -> "已设为偏好"
                            else -> "可用"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

/** 倍速档位：0.5×–2.0×。 */
internal val PlaybackSpeedOptions = listOf(0.5f, 0.75f, 1f, 1.25f, 1.5f, 1.75f, 2f)

internal fun formatPlaybackSpeed(speed: Float): String =
    if (speed % 1f == 0f) "${speed.toInt()}×" else "${speed}×"

@Composable
internal fun SpeedQuickSettings(
    current: Float,
    onSelect: (Float) -> Unit,
) {
    Column(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 16.dp)) {
        Text("倍速", style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(bottom = 4.dp))
        Text(
            "当前 ${formatPlaybackSpeed(current)}",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = 4.dp),
        )
        PlaybackSpeedOptions.forEach { speed ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clickable { onSelect(speed) },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                RadioButton(
                    selected = abs(speed - current) < 0.01f,
                    onClick = { onSelect(speed) },
                )
                Text(
                    formatPlaybackSpeed(speed),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(start = 8.dp),
                )
            }
        }
    }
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
        AudioEffectMode.entries.forEach { effect ->
            val available = effect == AudioEffectMode.ORIGINAL || effect.apiValue in availableEffects
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .alpha(if (available) 1f else 0.42f)
                    .clickable(enabled = available) { onSelect(effect) },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                RadioButton(
                    selected = preferred == effect,
                    onClick = { if (available) onSelect(effect) },
                    enabled = available,
                )
                Column(Modifier.padding(start = 8.dp)) {
                    Text(effect.label, style = MaterialTheme.typography.titleMedium)
                    Text(
                        when {
                            !available -> "当前歌曲不可用"
                            preferred == effect -> "已设为偏好"
                            else -> "可用"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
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
        Slider(
            value = sliderValue,
            onValueChange = { durationMinutes = it },
            valueRange = if (active) 0f..activeMaximum else 5f..180f,
            steps = if (active) 0 else 34,
            enabled = !active,
            modifier = Modifier.padding(top = 8.dp),
        )
        FilledTonalButton(
            onClick = {
                if (active) onCancel()
                else onStart(durationMinutes.roundToInt() * 60_000L, finishCurrent)
            },
        ) {
            Text(if (active) "停止" else "开始")
        }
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
) {
    var showHighlightSheet by remember { mutableStateOf(false) }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
    ) {
        Text("歌词设置", style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(12.dp))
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
        ModalBottomSheet(onDismissRequest = { showHighlightSheet = false }) {
            Column(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 16.dp)) {
                Text("逐字高亮", style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(bottom = 4.dp))
                LyricAnimationMode.entries.forEach { mode ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clickable {
                                onUpdate { it.copy(lyricAnimationMode = mode) }
                                showHighlightSheet = false
                            },
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(
                            selected = settings.lyricAnimationMode == mode,
                            onClick = {
                                onUpdate { it.copy(lyricAnimationMode = mode) }
                                showHighlightSheet = false
                            },
                        )
                        Text(
                            if (mode == LyricAnimationMode.AUTO) "自动" else "关闭",
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.padding(start = 8.dp),
                        )
                    }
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
    Column(Modifier.fillMaxWidth().padding(vertical = 10.dp)) {
        Row(Modifier.fillMaxWidth()) {
            Text(title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
            Text(valueLabel, style = MaterialTheme.typography.titleMedium)
        }
        Slider(value = value, onValueChange = onValueChange, valueRange = range, steps = steps)
    }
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
