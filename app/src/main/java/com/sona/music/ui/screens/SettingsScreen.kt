package com.sona.music.ui.screens

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Android
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.Waves
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.HighQuality
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.RadioButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.sona.music.data.SeedTheme
import com.sona.music.data.AudioEffectMode
import com.sona.music.data.AudioQuality
import com.sona.music.data.SonaSettings
import com.sona.music.data.ThemeColorSource
import com.sona.music.data.ThemeMode
import com.sona.music.ui.components.SectionHeader
import com.sona.music.ui.components.SettingRow

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    settings: SonaSettings,
    currentAudioQuality: String?,
    availableAudioEffects: Set<String> = emptySet(),
    onUpdate: ((SonaSettings) -> SonaSettings) -> Unit,
    onOpenCache: () -> Unit,
    onBack: () -> Unit,
) {
    var showQualitySheet by remember { mutableStateOf(false) }
    var showEffectSheet by remember { mutableStateOf(false) }
    var showSeedSheet by remember { mutableStateOf(false) }
    val colorSources = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        ThemeColorSource.entries
    } else {
        ThemeColorSource.entries.filterNot { it == ThemeColorSource.MONET }
    }
    val activeColorSource = settings.themeColorSource.takeIf { it in colorSources } ?: ThemeColorSource.MANUAL

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).navigationBarsPadding(),
        contentPadding = PaddingValues(bottom = 20.dp),
    ) {
        item {
            TopAppBar(
                title = { Text("设置", style = MaterialTheme.typography.titleLarge) },
                navigationIcon = {
                    androidx.compose.material3.IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "返回")
                    }
                },
            )
        }
        item { SectionHeader("外观") }
        item {
            SettingsCard {
                SettingRow(
                    title = "显示模式",
                    subtitle = "跟随系统、浅色或深色",
                    leading = {
                        Icon(
                            when (settings.themeMode) {
                                ThemeMode.SYSTEM -> Icons.Rounded.Android
                                ThemeMode.LIGHT -> Icons.Rounded.LightMode
                                ThemeMode.DARK -> Icons.Rounded.DarkMode
                            },
                            contentDescription = null,
                        )
                    },
                    trailing = {},
                )
                SingleChoiceSegmentedButtonRow(
                    modifier = Modifier.fillMaxWidth().padding(start = 56.dp, end = 16.dp, bottom = 10.dp),
                ) {
                    ThemeMode.entries.forEachIndexed { index, mode ->
                        SegmentedButton(
                            modifier = Modifier.weight(1f),
                            selected = settings.themeMode == mode,
                            onClick = { onUpdate { it.copy(themeMode = mode) } },
                            shape = SegmentedButtonDefaults.itemShape(index, ThemeMode.entries.size),
                            icon = {},
                            label = {
                                Icon(
                                    when (mode) {
                                        ThemeMode.SYSTEM -> Icons.Rounded.Android
                                        ThemeMode.LIGHT -> Icons.Rounded.LightMode
                                        ThemeMode.DARK -> Icons.Rounded.DarkMode
                                    },
                                    contentDescription = when (mode) {
                                        ThemeMode.SYSTEM -> "跟随系统"
                                        ThemeMode.LIGHT -> "浅色"
                                        ThemeMode.DARK -> "深色"
                                    },
                                    modifier = Modifier.size(20.dp),
                                )
                            },
                        )
                    }
                }
                SettingsCardDivider()
                SettingRow(
                    title = "主题色",
                    subtitle = when (activeColorSource) {
                        ThemeColorSource.MONET -> "莫奈取色 · 读取系统壁纸"
                        ThemeColorSource.MANUAL -> "手动选择配色"
                        ThemeColorSource.COVER -> "跟随当前播放的专辑封面"
                    },
                    leading = { Icon(Icons.Rounded.AutoAwesome, contentDescription = null) },
                    trailing = {},
                )
                SingleChoiceSegmentedButtonRow(
                    modifier = Modifier.fillMaxWidth().padding(start = 56.dp, end = 16.dp, bottom = 6.dp),
                ) {
                    colorSources.forEachIndexed { index, source ->
                        SegmentedButton(
                            modifier = Modifier.weight(1f),
                            selected = activeColorSource == source,
                            onClick = { onUpdate { it.copy(themeColorSource = source) } },
                            shape = SegmentedButtonDefaults.itemShape(index, colorSources.size),
                            icon = {},
                            label = { Text(source.label) },
                        )
                    }
                }
                if (activeColorSource == ThemeColorSource.MANUAL) {
                    SettingsCardDivider()
                    SettingRow(
                        title = "色彩方案",
                        leading = { Icon(Icons.Rounded.Palette, contentDescription = null) },
                        trailing = {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    settings.seedTheme.label,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Box(
                                    Modifier
                                        .size(22.dp)
                                        .clip(CircleShape)
                                        .background(Color(settings.seedTheme.argb)),
                                )
                                Icon(Icons.Rounded.ChevronRight, contentDescription = null)
                            }
                        },
                        onClick = { showSeedSheet = true },
                    )
                }
            }
        }
        item { SectionHeader("播放与存储") }
        item {
            SettingsCard {
                SettingRow(
                    title = "在线播放音质",
                    subtitle = buildString {
                        append("偏好 ").append(settings.audioQuality.label)
                        currentAudioQuality?.let { append(" · 当前 ").append(it) }
                    },
                    leading = { Icon(Icons.Rounded.HighQuality, contentDescription = null) },
                    trailing = { Icon(Icons.Rounded.ChevronRight, contentDescription = null) },
                    onClick = { showQualitySheet = true },
                )
                SettingsCardDivider()
                SettingRow(
                    title = "音效",
                    subtitle = settings.audioEffect.label,
                    leading = { Icon(Icons.Rounded.GraphicEq, contentDescription = null) },
                    trailing = { Icon(Icons.Rounded.ChevronRight, contentDescription = null) },
                    onClick = { showEffectSheet = true },
                )
                SettingsCardDivider()
                SettingRow(
                    title = "波浪进度条",
                    subtitle = "播放页与迷你播放器的波浪轨道；暂停时自然收平",
                    leading = { Icon(Icons.Rounded.Waves, contentDescription = null) },
                    trailing = {
                        Switch(
                            checked = settings.wavyProgress,
                            onCheckedChange = { enabled -> onUpdate { it.copy(wavyProgress = enabled) } },
                        )
                    },
                )
                SettingsCardDivider()
                SettingRow(
                    title = "AMOLED 纯黑背景",
                    subtitle = if (settings.themeMode == ThemeMode.LIGHT) {
                        "仅深色模式生效；当前为浅色模式"
                    } else {
                        "深色模式使用纯黑背景，抬升容器保留层次"
                    },
                    leading = { Icon(Icons.Rounded.DarkMode, contentDescription = null) },
                    trailing = {
                        Switch(
                            checked = settings.amoledBlack,
                            onCheckedChange = { enabled -> onUpdate { it.copy(amoledBlack = enabled) } },
                        )
                    },
                )
                SettingsCardDivider()
                SettingRow(
                    title = "沉浸式播放器",
                    subtitle = "封面与歌词优先，仅保留核心播放控制",
                    leading = { Icon(Icons.Rounded.Fullscreen, contentDescription = null) },
                    trailing = {
                        Switch(
                            checked = settings.immersivePlayer,
                            onCheckedChange = { enabled -> onUpdate { it.copy(immersivePlayer = enabled) } },
                        )
                    },
                )
                SettingsCardDivider()
                SettingRow(
                    title = "播放页保持亮屏",
                    subtitle = "打开全屏播放页时不自动息屏",
                    leading = { Icon(Icons.Rounded.LightMode, contentDescription = null) },
                    trailing = {
                        Switch(
                            checked = settings.keepScreenOn,
                            onCheckedChange = { enabled -> onUpdate { it.copy(keepScreenOn = enabled) } },
                        )
                    },
                )
                SettingsCardDivider()
                SettingRow(
                    title = "缓存管理",
                    subtitle = "上限 ${settings.cacheLimitMb} MB",
                    leading = { Icon(Icons.Rounded.Storage, contentDescription = null) },
                    trailing = { Icon(Icons.Rounded.ChevronRight, contentDescription = null) },
                    onClick = onOpenCache,
                )
                SettingsCardDivider()
                SettingRow(
                    title = "每日概念会员",
                    subtitle = "登录后每天尝试领取一次",
                    leading = { Icon(Icons.Rounded.AutoAwesome, contentDescription = null) },
                    trailing = {
                        Switch(
                            checked = settings.autoClaimVip,
                            onCheckedChange = { enabled -> onUpdate { it.copy(autoClaimVip = enabled) } },
                        )
                    },
                )
            }
        }
        item { SectionHeader("关于") }
        item {
            SettingsCard {
                SettingRow(
                    title = "Sona",
                    subtitle = "0.1.0 · Compose / Material 3 / Media3",
                    leading = { Icon(Icons.Rounded.Info, contentDescription = null) },
                )
            }
        }
    }

    if (showQualitySheet) {
        ModalBottomSheet(onDismissRequest = { showQualitySheet = false }) {
            SettingsQualitySheet(
                selected = settings.audioQuality,
                currentAudioQuality = currentAudioQuality,
                onSelect = { quality ->
                    onUpdate { it.copy(audioQuality = quality) }
                    showQualitySheet = false
                },
            )
        }
    }

    if (showEffectSheet) {
        ModalBottomSheet(onDismissRequest = { showEffectSheet = false }) {
            SettingsEffectSheet(
                selected = settings.audioEffect,
                availableAudioEffects = availableAudioEffects,
                onSelect = { effect ->
                    onUpdate { it.copy(audioEffect = effect) }
                    showEffectSheet = false
                },
            )
        }
    }

    if (showSeedSheet) {
        var draftSeed by remember(showSeedSheet, settings.seedTheme) { mutableStateOf(settings.seedTheme) }
        Dialog(onDismissRequest = { showSeedSheet = false }) {
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                tonalElevation = 6.dp,
            ) {
                SeedThemeSheet(
                    selected = draftSeed,
                    onSelect = { draftSeed = it },
                    onCancel = { showSeedSheet = false },
                    onConfirm = {
                        onUpdate { it.copy(seedTheme = draftSeed) }
                        showSeedSheet = false
                    },
                )
            }
        }
    }
}

@Composable
private fun SettingsCard(content: @Composable ColumnScope.() -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Column(content = content)
    }
}

@Composable
private fun SettingsCardDivider() {
    HorizontalDivider(modifier = Modifier.padding(start = 56.dp, end = 16.dp))
}

@Composable
private fun SeedThemeSheet(
    selected: SeedTheme,
    onSelect: (SeedTheme) -> Unit,
    onCancel: () -> Unit,
    onConfirm: () -> Unit,
) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 20.dp)) {
        Text("色彩方案", style = MaterialTheme.typography.headlineSmall)
        Text(
            selected.label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 4.dp, bottom = 16.dp),
        )
        SeedTheme.entries.chunked(4).forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                row.forEach { seed ->
                    val isSelected = selected == seed
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { onSelect(seed) }
                            .padding(vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .clip(CircleShape)
                                .background(Color(seed.argb))
                                .border(
                                    width = if (isSelected) 3.dp else 0.dp,
                                    color = if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent,
                                    shape = CircleShape,
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (isSelected) {
                                Icon(
                                    Icons.Rounded.Check,
                                    contentDescription = "已选",
                                    tint = Color.White,
                                    modifier = Modifier.size(22.dp),
                                )
                            }
                        }
                        Text(
                            seed.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(top = 6.dp),
                        )
                    }
                }
                repeat(4 - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
        ) {
            TextButton(onClick = onCancel) { Text("取消") }
            Button(onClick = onConfirm) { Text("确定") }
        }
    }
}

@Composable
private fun SettingsQualitySheet(
    selected: AudioQuality,
    currentAudioQuality: String?,
    onSelect: (AudioQuality) -> Unit,
) {
    Column(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 16.dp)) {
        Text("在线播放音质", style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(bottom = 4.dp))
        currentAudioQuality?.let {
            Text(
                "当前 $it",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 4.dp),
            )
        }
        AudioQuality.entries.forEach { quality ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clickable { onSelect(quality) },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                RadioButton(selected = selected == quality, onClick = { onSelect(quality) })
                Text(
                    quality.label,
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(start = 8.dp),
                )
            }
        }
    }
}

@Composable
private fun SettingsEffectSheet(
    selected: AudioEffectMode,
    availableAudioEffects: Set<String>,
    onSelect: (AudioEffectMode) -> Unit,
) {
    Column(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 16.dp)) {
        Text("音效", style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(bottom = 4.dp))
        AudioEffectMode.entries.forEach { effect ->
            val available = effect == AudioEffectMode.ORIGINAL || effect.apiValue in availableAudioEffects
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clickable(enabled = available) { onSelect(effect) },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                RadioButton(
                    selected = selected == effect,
                    onClick = { if (available) onSelect(effect) },
                    enabled = available,
                )
                Column(Modifier.padding(start = 8.dp)) {
                    Text(
                        effect.label,
                        style = MaterialTheme.typography.titleMedium,
                        color = if (available) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (!available) {
                        Text(
                            "当前歌曲不可用",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}
