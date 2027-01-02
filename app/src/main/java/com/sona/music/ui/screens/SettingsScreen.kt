// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 lrm-com

package com.sona.music.ui.screens

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.outlined.Lyrics
import androidx.compose.material.icons.outlined.Wallpaper
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.Repeat
import com.sona.music.data.PlayerBackdropStyle
import com.sona.music.ui.components.SonaActionSheet
import com.sona.music.ui.components.SonaButtonGroup
import com.sona.music.ui.components.SonaTopBar
import com.sona.music.BuildConfig
import androidx.compose.foundation.background
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Clear
import androidx.compose.material3.IconButton
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Android
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Colorize
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.Bluetooth
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Fullscreen
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material.icons.outlined.Waves
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.HighQuality
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.SearchBar
import androidx.compose.material3.SearchBarDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp
import com.sona.music.data.SeedTheme
import com.sona.music.data.ShapeScale
import com.sona.music.data.PlaybackMode
import com.sona.music.data.FloatingLyricsColor
import com.sona.music.data.AudioEffectMode
import com.sona.music.data.AudioQuality
import com.sona.music.color.hct.Hct
import com.sona.music.color.palettes.TonalPalette
import com.sona.music.data.SonaSettings
import com.sona.music.data.ThemeColorSource
import com.sona.music.data.ThemeMode
import com.sona.music.ui.theme.GroupPosition
import com.sona.music.ui.theme.LocalGroupRowInset
import com.sona.music.ui.theme.SonaUi
import com.sona.music.ui.theme.m3ColorScheme
import com.sona.music.ui.components.SectionHeader
import com.sona.music.ui.components.ChoiceRow
import com.sona.music.ui.components.GroupedItem
import com.sona.music.ui.components.SettingRow
import com.sona.music.ui.theme.SonaMotion
import com.sona.music.ui.components.SonaTextButton
import com.sona.music.ui.components.SonaIconButton
import com.sona.music.ui.components.SonaSlider

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    settings: SonaSettings,
    currentAudioQuality: String?,
    availableAudioEffects: Set<String> = emptySet(),
    onUpdate: ((SonaSettings) -> SonaSettings) -> Unit,
    onOpenCache: () -> Unit,
    onOpenAbout: () -> Unit,
    onBack: () -> Unit,
) {
    // 二级页身份用枚举（旧实现是中文文案字符串：改文案 = 导航失效）。
    // 存档仍写字符串（枚举 name），避免依赖 Parcelable/Serializable 的自动保存。
    var settingsSectionName by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf("") }
    val settingsSection = SettingsSection.entries.firstOrNull { it.name == settingsSectionName }
    var settingsQuery by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf("") }
    // LazyListScope 的 lambda 不是 @Composable，搜索必须在 LazyColumn 之前算好。
    val searchMatches = remember(settingsQuery) { settingsSearch(settingsQuery) }
    androidx.activity.compose.BackHandler(enabled = settingsSection != null) { settingsSectionName = "" }
    var showQualitySheet by remember { mutableStateOf(false) }
    var showEffectSheet by remember { mutableStateOf(false) }
    var showSeedSheet by remember { mutableStateOf(false) }
    var showBackdropSheet by remember { mutableStateOf(false) }
    var showPlaybackModeSheet by remember { mutableStateOf(false) }
    var showColorSourceSheet by remember { mutableStateOf(false) }
    val colorSources = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        ThemeColorSource.entries
    } else {
        ThemeColorSource.entries.filterNot { it == ThemeColorSource.MONET }
    }
    val activeColorSource = settings.themeColorSource.takeIf { it in colorSources } ?: ThemeColorSource.MANUAL
    val context = LocalContext.current
    val overlayPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) {
        onUpdate { it.copy(floatingLyricsEnabled = Settings.canDrawOverlays(context)) }
    }

    // 顶栏 + 搜索固定在列表之上：它们不参与滚动，列表内容不会从状态栏下面穿过去。
    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        SonaTopBar(
            title = settingsSection?.title ?: "设置",
            onBack = { if (settingsSection == null) onBack() else settingsSectionName = "" },
            // 二级页切换时标题做一次极短的位移淡入，而不是硬切字符串。
            animateTitle = true,
        )
        if (settingsSection == null) {
            // 与详情页搜索共用 M3 的 SearchBar，不再另起一套圆角输入框。
            SettingsSearchBar(
                query = settingsQuery,
                onQueryChange = { settingsQuery = it },
                modifier = Modifier.fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
                    .testTag("settings-search"),
            )
        }
        // ★ 二级页切换现在是**有过渡的**：整块列表随容器一起滑入/滑出。
        //   之前是「按当前页字符串逐段 if」直接换内容 —— 点进去是硬切，
        //   这正是"设置内部子页没有动画"的原因。
        //   位移距离取屏宽 25%，曲线走 spatial/effects 弹簧（见 theme/Motion.kt）。
        val pageShiftPx = with(LocalDensity.current) {
            (LocalConfiguration.current.screenWidthDp.dp * 0.25f).roundToPx()
        }
        AnimatedContent(
            targetState = settingsSection,
            modifier = Modifier.weight(1f),
            transitionSpec = {
                val dir = if (targetState != null) 1 else -1
                // canvas 曲线族：几何 240ms（expressive 空间曲线）+ 透明度 160/120ms（标准曲线）
                (fadeIn(SonaMotion.standardSpec(SonaMotion.stateMillis)) +
                    slideInHorizontally(SonaMotion.spatialSpec(SonaMotion.geometryMillis)) { dir * pageShiftPx }) togetherWith
                    (fadeOut(SonaMotion.standardSpec(SonaMotion.feedbackMillis)) +
                        slideOutHorizontally(SonaMotion.spatialSpec(SonaMotion.stateMillis)) { -dir * pageShiftPx })
            },
            label = "settingsSection",
        ) { section ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().navigationBarsPadding().testTag("settings-list"),
            contentPadding = PaddingValues(bottom = 20.dp),
        ) {

        if (section == null && settingsQuery.isBlank()) {
            item {
                SettingsCard {
                    settingsCategories.forEachIndexed { index, (title, categoryIcon) ->
                        SettingRow(
                            title = title,
                            leading = { Icon(categoryIcon, contentDescription = null) },
                            position = GroupPosition.of(index, settingsCategories.size),
                            trailing = { Icon(Icons.Outlined.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.outline) },
                            onClick = {
                                settingsSectionName = SettingsSection.entries
                                    .first { it.title == title }.name
                                settingsQuery = ""
                            },
                        )
                    }
                }
            }
        }
        if (section == null && settingsQuery.isNotBlank()) {
            val matches = searchMatches
            item {
                Text(
                    if (matches.isEmpty()) "没有匹配的设置项" else "${matches.size} 个匹配结果",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 20.dp, end = 16.dp, top = 4.dp, bottom = 6.dp),
                )
            }
            if (matches.isNotEmpty()) item {
                SettingsCard {
                    matches.forEachIndexed { index, entry ->
                        SettingRow(
                            title = entry.label,
                            subtitle = entry.page.ifEmpty { "关于" },
                            leading = { Icon(Icons.Outlined.Search, contentDescription = null) },
                            position = GroupPosition.of(index, matches.size),
                            trailing = { Icon(Icons.Outlined.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.outline) },
                            onClick = {
                                val target = SettingsSection.entries.firstOrNull { it.title == entry.page }
                                if (target == null) onOpenAbout() else settingsSectionName = target.name
                                settingsQuery = ""
                            },
                        )
                    }
                }
            }
        }
        if (section == SettingsSection.APPEARANCE) {
        item { SectionHeader("外观") }
        item { AppearancePreviewCard() }
        item {
            SettingsCard {
                AppearanceModeShapeRow(
                    themeMode = settings.themeMode,
                    shapeScale = settings.shapeScale,
                    onThemeMode = { mode -> onUpdate { it.copy(themeMode = mode) } },
                    onShapeScale = { scale -> onUpdate { it.copy(shapeScale = scale) } },
                )
                SettingRow(
                    // 组内序号：显示模式/圆角(0) → AMOLED(1) → 主题色(2) → 色彩方案(3, 仅手动时出现)
                    position = GroupPosition.of(1, if (activeColorSource == ThemeColorSource.MANUAL) 4 else 3),
                    title = "AMOLED 纯黑背景",
                    subtitle = "仅深色模式生效 · 不影响详情页与完整播放页",
                    leading = { Icon(Icons.Outlined.DarkMode, contentDescription = null) },
                    trailing = {
                        Switch(
                            checked = settings.amoledBackground,
                            onCheckedChange = { enabled -> onUpdate { it.copy(amoledBackground = enabled) } },
                        )
                    },
                )
                SettingRow(
                    position = GroupPosition.of(2, if (activeColorSource == ThemeColorSource.MANUAL) 4 else 3),
                    title = "主题色",
                    subtitle = when (activeColorSource) {
                        ThemeColorSource.MONET -> "跟随系统"
                        ThemeColorSource.MANUAL -> "手动 · ${
                            settings.customSeedArgb?.let { hexOf(it) } ?: settings.seedTheme.zh
                        }"
                        ThemeColorSource.COVER -> "跟随封面"
                    },
                    leading = { Icon(Icons.Outlined.AutoAwesome, contentDescription = null) },
                    trailing = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Box(
                                Modifier
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    // 与当前实际主题的强调色保持一致。
                                    .background(MaterialTheme.colorScheme.primary),
                            )
                            Icon(Icons.Outlined.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.outline)
                        }
                    },
                    onClick = { showColorSourceSheet = true },
                )
                // 手动模式下展开色彩方案，选择后即时更新主题。
                AnimatedVisibility(
                    visible = activeColorSource == ThemeColorSource.MANUAL,
                    enter = expandVertically(
                        expandFrom = Alignment.Top,
                        animationSpec = spring(dampingRatio = 1.1f, stiffness = 220f),
                    ) + fadeIn(tween(SonaUi.motionShortMillis, easing = SonaMotion.standard)),
                    exit = shrinkVertically(
                        shrinkTowards = Alignment.Top,
                        animationSpec = spring(dampingRatio = 1.1f, stiffness = 220f),
                    ) + fadeOut(tween(SonaUi.motionMicroMillis, easing = SonaMotion.standard)),
                ) {
                    Column(Modifier.fillMaxWidth()) {
                        Box(
                            Modifier.fillMaxWidth(),
                        ) {
                            SettingRow(
                                position = GroupPosition.of(3, 4),
                                title = "色彩方案",
                                leading = { Icon(Icons.Outlined.Palette, contentDescription = null) },
                                trailing = {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Text(
                                            settings.customSeedArgb?.let { hexOf(it) } ?: settings.seedTheme.zh,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                        Box(
                                            Modifier
                                                .size(22.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    Color(
                                                        settings.customSeedArgb
                                                            ?: settings.seedTheme.argb.toInt(),
                                                    ),
                                                ),
                                        )
                                        Icon(Icons.Outlined.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.outline)
                                    }
                                },
                                onClick = { showSeedSheet = !showSeedSheet },
                            )
                        }
                        AnimatedVisibility(visible = showSeedSheet) {
                            SeedThemeSheet(
                                selected = settings.seedTheme,
                                customSeedArgb = settings.customSeedArgb,
                                onSelect = { seed -> onUpdate { it.copy(seedTheme = seed, customSeedArgb = null) } },
                                onCustomSeed = { color -> onUpdate { it.copy(customSeedArgb = color) } },
                                onCancel = { onUpdate { it.copy(seedTheme = SeedTheme.PURPLE, customSeedArgb = null) } },
                            )
                        }
                    }
                }
            }
        }
        }
        if (section == SettingsSection.PLAYBACK) {
        item { SectionHeader("播放体验") }
        item {
            SettingsCard {
                val modeLabel = when (settings.playbackMode) {
                    PlaybackMode.SEQUENCE -> "顺序播放"
                    PlaybackMode.LIST_LOOP -> "列表循环"
                    PlaybackMode.SINGLE_LOOP -> "单曲循环"
                    PlaybackMode.SHUFFLE -> "随机播放"
                }
                SettingRow(
                    position = GroupPosition.FIRST,
                    title = "播放页背景",
                    subtitle = "${settings.playerBackdropStyle.label} · 由封面派生",
                    leading = { Icon(Icons.Outlined.Wallpaper, contentDescription = null) },
                    trailing = { Icon(Icons.Outlined.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.outline) },
                    onClick = { showBackdropSheet = true },
                )
                // 倍速只占一行：一个数值 + 一条滑块。之前铺 7 行选项，把整个"播放"页推得很散。
                SettingRow(
                    position = GroupPosition.MIDDLE,
                    title = "播放倍速",
                    subtitle = "对所有播放来源生效",
                    leading = { Icon(Icons.Outlined.Speed, contentDescription = null) },
                    trailing = {
                        Text(
                            formatPlaybackSpeed(settings.playbackSpeed),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    },
                ) {
                    PlaybackSpeedSlider(
                        current = settings.playbackSpeed,
                        onSelect = { speed -> onUpdate { it.copy(playbackSpeed = speed) } },
                        modifier = Modifier.fillMaxWidth()
                            .padding(start = 20.dp, end = 20.dp, bottom = 4.dp),
                    )
                }
                SettingRow(
                    position = GroupPosition.MIDDLE,
                    title = "播放模式", subtitle = modeLabel,
                    leading = { Icon(Icons.Outlined.Repeat, contentDescription = null) },
                    trailing = { Icon(Icons.Outlined.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.outline) },
                    onClick = { showPlaybackModeSheet = true },
                )
                SettingRow(
                    position = GroupPosition.MIDDLE,
                    title = "沉浸式播放器",
                    subtitle = "封面与歌词优先，仅保留核心播放控制",
                    leading = { Icon(Icons.Outlined.Fullscreen, contentDescription = null) },
                    trailing = {
                        Switch(
                            checked = settings.immersivePlayer,
                            onCheckedChange = { enabled -> onUpdate { it.copy(immersivePlayer = enabled) } },
                        )
                    },
                )
                SettingRow(
                    position = GroupPosition.MIDDLE,
                    title = "波浪进度条",
                    subtitle = "播放时流动，暂停时平滑收拢",
                    leading = { Icon(Icons.Outlined.Waves, contentDescription = null) },
                    trailing = {
                        Switch(
                            checked = settings.wavyProgress,
                            onCheckedChange = { enabled -> onUpdate { it.copy(wavyProgress = enabled) } },
                        )
                    },
                )
                SettingRow(
                    position = GroupPosition.LAST,
                    title = "播放页保持亮屏",
                    subtitle = "仅完整播放页在前台时生效，暂停时也保持亮屏",
                    leading = { Icon(Icons.Outlined.WbSunny, contentDescription = null) },
                    trailing = {
                        Switch(
                            checked = settings.keepScreenOn,
                            onCheckedChange = { enabled -> onUpdate { it.copy(keepScreenOn = enabled) } },
                        )
                    },
                )
            }
        }
        item { SectionHeader("音质与音效") }
        item {
            SettingsCard {
                SettingRow(
                    position = GroupPosition.FIRST,
                    title = "在线播放音质",
                    subtitle = buildString {
                        append("偏好 ").append(settings.audioQuality.label)
                        currentAudioQuality?.let { append(" · 当前 ").append(it) }
                    },
                    leading = { Icon(Icons.Outlined.HighQuality, contentDescription = null) },
                    trailing = { Icon(Icons.Outlined.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.outline) },
                    onClick = { showQualitySheet = true },
                )
                SettingRow(
                    position = GroupPosition.LAST,
                    title = "音效",
                    subtitle = settings.audioEffect.label,
                    leading = { Icon(Icons.Outlined.GraphicEq, contentDescription = null) },
                    trailing = { Icon(Icons.Outlined.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.outline) },
                    onClick = { showEffectSheet = true },
                )
            }
        }
        item { SectionHeader("会员") }
        item {
            SettingsCard {
                SettingRow(
                    position = GroupPosition.SINGLE,
                    title = "每日概念会员",
                    subtitle = "登录后每天尝试领取一次",
                    leading = { Icon(Icons.Outlined.AutoAwesome, contentDescription = null) },
                    trailing = {
                        Switch(
                            checked = settings.autoClaimVip,
                            onCheckedChange = { enabled -> onUpdate { it.copy(autoClaimVip = enabled) } },
                        )
                    },
                )
            }
        }
        }
        if (section == SettingsSection.STORAGE) {
            item { SectionHeader("存储") }
            item {
                SettingsCard {
                    SettingRow(
                        position = GroupPosition.SINGLE,
                        title = "缓存管理",
                        subtitle = "上限 ${settings.cacheLimitMb} MB · 查看已用空间并清理",
                        leading = { Icon(Icons.Outlined.Storage, contentDescription = null) },
                        trailing = { Icon(Icons.Outlined.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.outline) },
                        onClick = onOpenCache,
                    )
                }
            }
        }
        if (section == SettingsSection.LYRICS) {
        item { SectionHeader("歌词") }
        item { LyricQuickSettings(settings = settings, onUpdate = onUpdate, scrollable = false) }
        item {
            SettingsCard {
                SettingRow(
                    title = "显示歌词翻译",
                    subtitle = "在原文下方显示译文，随逐字进度同步",
                    leading = { Icon(Icons.Outlined.MusicNote, contentDescription = null) },
                    trailing = { Switch(checked = settings.showTranslationLyrics,
                        onCheckedChange = { enabled -> onUpdate { it.copy(showTranslationLyrics = enabled) } }) },
                    position = GroupPosition.FIRST,
                )
                SettingRow(
                    title = "显示歌词音译",
                    subtitle = "外语歌词额外显示罗马音转写",
                    leading = { Icon(Icons.Outlined.MusicNote, contentDescription = null) },
                    trailing = { Switch(checked = settings.showRomanizedLyrics,
                        onCheckedChange = { enabled -> onUpdate { it.copy(showRomanizedLyrics = enabled) } }) },
                    position = GroupPosition.LAST,
                )
            }
        }
        item {
            SettingsCard {
                SettingRow(
                    position = GroupPosition.FIRST,
                    title = "通知栏歌词",
                    subtitle = "标题显示当前歌词，副行显示艺术家 · 歌曲标题",
                    leading = { Icon(Icons.Outlined.MusicNote, contentDescription = null) },
                    trailing = {
                        Switch(
                            checked = settings.showNotificationLyrics,
                            onCheckedChange = { enabled -> onUpdate { it.copy(showNotificationLyrics = enabled) } },
                        )
                    },
                )
                SettingRow(
                    position = GroupPosition.MIDDLE,
                    title = "蓝牙歌词",
                    subtitle = "通过媒体信息发送当前歌词；车机显示效果因设备而异",
                    leading = { Icon(Icons.Outlined.Bluetooth, contentDescription = null) },
                    trailing = {
                        Switch(
                            checked = settings.showBluetoothLyrics,
                            onCheckedChange = { enabled -> onUpdate { it.copy(showBluetoothLyrics = enabled) } },
                        )
                    },
                )
                SettingRow(
                    position = GroupPosition.LAST,
                    title = "桌面歌词",
                    subtitle = if (settings.floatingLyricsEnabled) "轻触歌词打开控制栏；右侧 × 或播放通知可关闭" else "显示在其他应用上层，需要授予悬浮窗权限",
                    leading = { Icon(Icons.Outlined.MusicNote, contentDescription = null) },
                    trailing = {
                        Switch(
                            checked = settings.floatingLyricsEnabled,
                            onCheckedChange = { enabled ->
                                if (enabled && !Settings.canDrawOverlays(context)) {
                                    overlayPermissionLauncher.launch(
                                        Intent(
                                            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                            Uri.parse("package:${context.packageName}"),
                                        ),
                                    )
                                } else {
                                    onUpdate { it.copy(floatingLyricsEnabled = enabled) }
                                }
                            },
                        )
                    },
                ) {
                    if (settings.floatingLyricsEnabled) {
                        Column(Modifier.fillMaxWidth().padding(start = 56.dp, end = 16.dp, bottom = 12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text("字号", style = MaterialTheme.typography.bodyMedium)
                                Text("${settings.floatingLyricsFontSize} sp", style = MaterialTheme.typography.labelLarge)
                            }
                            SonaSlider(
                                value = settings.floatingLyricsFontSize.toFloat(),
                                onValueChange = { value ->
                                    val size = value.toInt().coerceIn(14, 32)
                                    onUpdate { it.copy(floatingLyricsFontSize = size) }
                                },
                                valueRange = 14f..32f,
                                steps = 17,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            Text("文字颜色", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 4.dp, bottom = 6.dp))
                            Row(
                                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                FloatingLyricsColor.themeOptions.forEach { color ->
                                    Column(
                                        modifier = Modifier.clickable { onUpdate { it.copy(floatingLyricsColor = color) } }
                                            .padding(vertical = 4.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                    ) {
                                        Box(
                                            Modifier.size(34.dp).clip(CircleShape).background(Color(color.argb))
                                                .border(
                                                    if (settings.floatingLyricsColor == color) 3.dp else 1.dp,
                                                    if (settings.floatingLyricsColor == color) MaterialTheme.colorScheme.primary
                                                    else MaterialTheme.colorScheme.outlineVariant,
                                                    CircleShape,
                                                ),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            if (settings.floatingLyricsColor == color) Icon(
                                                androidx.compose.material.icons.Icons.Outlined.Check,
                                                contentDescription = null,
                                                // 色板里有纯白项：白勾在白底上等于没有勾，按亮度取反。
                                                tint = if (Color(color.argb).luminance() > 0.5f) Color.Black else Color.White,
                                                modifier = Modifier.size(16.dp),
                                            )
                                        }
                                        Text(color.label, style = MaterialTheme.typography.labelSmall, maxLines = 1)
                                    }
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text("居中对齐", style = MaterialTheme.typography.bodyMedium)
                                Switch(
                                    checked = settings.floatingLyricsCentered,
                                    onCheckedChange = { centered -> onUpdate { it.copy(floatingLyricsCentered = centered) } },
                                )
                            }
                            Text(
                                "轻触歌词打开控制栏；使用 × 关闭桌面歌词，也可通过播放通知关闭。",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(top = 2.dp),
                            )
                        }
                    }
                }
            }
        }
        }
        if (section == null) {
        item { SectionHeader("关于") }
        item {
            SettingsCard {
                SettingRow(
                    title = "Sona",
                    subtitle = "${BuildConfig.VERSION_NAME} · 版本、项目与组件信息",
                    leading = { Icon(Icons.Outlined.Info, contentDescription = null) },
                    trailing = { Icon(Icons.Outlined.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.outline) },
                    onClick = onOpenAbout,
                )
            }
        }
        }
        }
        }
    }


    if (showPlaybackModeSheet) {
        SonaActionSheet(
            title = "播放模式",
            subtitle = "只影响队列推进顺序，不改变当前歌曲",
            onDismiss = { showPlaybackModeSheet = false },
        ) {
            PlaybackMode.entries.forEachIndexed { index, mode ->
                val label = when (mode) {
                    PlaybackMode.SEQUENCE -> "顺序播放"
                    PlaybackMode.LIST_LOOP -> "列表循环"
                    PlaybackMode.SINGLE_LOOP -> "单曲循环"
                    PlaybackMode.SHUFFLE -> "随机播放"
                }
                ChoiceRow(
                    title = label,
                    subtitle = when (mode) {
                        PlaybackMode.SEQUENCE -> "播完最后一首就停下"
                        PlaybackMode.LIST_LOOP -> "播到队尾后从头继续"
                        PlaybackMode.SINGLE_LOOP -> "反复播放当前这一首"
                        PlaybackMode.SHUFFLE -> "随机打乱队列顺序"
                    },
                    selected = settings.playbackMode == mode,
                    position = GroupPosition.of(index, PlaybackMode.entries.size),
                    onClick = {
                        onUpdate { it.copy(playbackMode = mode) }
                        showPlaybackModeSheet = false
                    },
                )
            }
        }
    }

    if (showColorSourceSheet) {
        SonaActionSheet(
            title = "主题色来源",
            subtitle = "改的是配色从哪里取，不影响下面的色彩方案",
            onDismiss = { showColorSourceSheet = false },
        ) {
            listOf(ThemeColorSource.MANUAL, ThemeColorSource.COVER, ThemeColorSource.MONET)
                .filter { it in colorSources }
                .let { sources ->
                    sources.forEachIndexed { index, source ->
                        ChoiceRow(
                            title = when (source) {
                                ThemeColorSource.MANUAL -> "手动"
                                ThemeColorSource.COVER -> "跟随封面"
                                ThemeColorSource.MONET -> "跟随系统"
                            },
                            subtitle = when (source) {
                                ThemeColorSource.MANUAL -> "从下面的色彩方案或自定义色取"
                                ThemeColorSource.COVER -> "播放页按当前封面取色"
                                ThemeColorSource.MONET -> "跟随 Android 系统壁纸配色"
                            },
                            selected = activeColorSource == source,
                            position = GroupPosition.of(index, sources.size),
                            onClick = {
                                onUpdate { it.copy(themeColorSource = source) }
                                showColorSourceSheet = false
                            },
                        )
                    }
                }
        }
    }

    if (showBackdropSheet) {
        ModalBottomSheet(
            shape = SonaUi.sheetShape,
            onDismissRequest = { showBackdropSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        ) {
            Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(bottom = 24.dp)) {
                Text(
                    "播放页背景",
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.padding(start = 4.dp, bottom = 4.dp),
                )
                Text(
                    "两种风格都由当前封面派生颜色，切换后回到播放页即时生效。",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 4.dp, bottom = 12.dp),
                )
                PlayerBackdropStyle.entries.forEachIndexed { index, style ->
                    ChoiceRow(
                        title = style.label,
                        subtitle = when (style) {
                            PlayerBackdropStyle.ORGANIC -> "封面重度模糊 + 单层渐变遮罩，颜色有结构感（新版）"
                            PlayerBackdropStyle.CLASSIC -> "封面主色平铺，底部渐黑（旧版）"
                        },
                        selected = settings.playerBackdropStyle == style,
                        position = GroupPosition.of(index, PlayerBackdropStyle.entries.size),
                        onClick = {
                            onUpdate { it.copy(playerBackdropStyle = style) }
                            showBackdropSheet = false
                        },
                    )
                }
            }
        }
    }

    if (showQualitySheet) {
        ModalBottomSheet(onDismissRequest = { showQualitySheet = false },
            shape = SonaUi.sheetShape,
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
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
        ModalBottomSheet(onDismissRequest = { showEffectSheet = false },
            shape = SonaUi.sheetShape,
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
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

}

/**
 * 显示模式 + 圆角程度：一段说明 + 两排 m3e 胶囊按钮。
 *
 * 之前把 3+3 个 36dp 图标塞进 `SettingRow` 的 trailing 里，行高被撑到 100dp 以上，
 * 而圆角全圆档下整行又被超大半径裁掉（"分组第一行整行消失"的现场）。现在改为
 * 标题行 + 行内两条等宽胶囊：每个选项都是 ≥36dp 的整块可点区域，比 36dp 圆形图标
 * 更好按，也不会把行高推到 100dp。
 */
@Composable
private fun AppearanceModeShapeRow(
    themeMode: ThemeMode,
    shapeScale: ShapeScale,
    onThemeMode: (ThemeMode) -> Unit,
    onShapeScale: (ShapeScale) -> Unit,
) {
    val themeLabel = when (themeMode) {
        ThemeMode.SYSTEM -> "系统"
        ThemeMode.LIGHT -> "浅色"
        ThemeMode.DARK -> "深色"
    }
    SettingRow(
        position = GroupPosition.of(0, 4),
        title = "显示模式与圆角",
        subtitle = "$themeLabel · ${shapeScale.label}",
        leading = {
            Icon(
                when (themeMode) {
                    ThemeMode.SYSTEM -> Icons.Outlined.Android
                    ThemeMode.LIGHT -> Icons.Outlined.LightMode
                    ThemeMode.DARK -> Icons.Outlined.DarkMode
                },
                contentDescription = null,
            )
        },
        content = {
            Column(
                Modifier.fillMaxWidth().padding(start = 14.dp, end = 14.dp, bottom = 10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                PillChoiceRow(
                    options = ThemeMode.entries,
                    selected = themeMode,
                    label = { mode ->
                        when (mode) {
                            ThemeMode.SYSTEM -> "系统"
                            ThemeMode.LIGHT -> "浅色"
                            ThemeMode.DARK -> "深色"
                        }
                    },
                    onSelect = onThemeMode,
                )
                PillChoiceRow(
                    options = ShapeScale.entries,
                    selected = shapeScale,
                    label = { it.label },
                    onSelect = onShapeScale,
                )
            }
        },
    )
}

/** m3e 的单选胶囊：选中项铺 primaryContainer，未选中透明，等分整行。 */
@Composable
private fun <T> PillChoiceRow(
    options: List<T>,
    selected: T,
    label: (T) -> String,
    onSelect: (T) -> Unit,
) {
    // M3E 的横向连接组：外侧 28dp / 相邻 8dp / 缝 3dp（canvas `connect.axis = "x"`）。
    // 之前是一串各自独立的胶囊，读起来是 n 个按钮而不是"一个多选控件"。
    SonaButtonGroup(
        options = options,
        selected = selected,
        label = label,
        onSelect = onSelect,
    )
}

/** 设置分组只保留行自身的形状与背景，避免双层圆角底板。 */
/** 一级入口。缓存从"播放与存储"里拆出来：一页混五件事读起来太重。 */
/**
 * 设置二级页身份。
 *
 * ★ 旧实现用中文文案字符串当页标识（`settingsPage == "外观"`），并在存档里恢复它 ——
 *   改文案就静默丢失导航能力，属于规范性缺陷。这里改成枚举，文案只作为展示用的 [title]。
 */
private enum class SettingsSection(val title: String) {
    APPEARANCE("外观"),
    PLAYBACK("播放"),
    LYRICS("歌词"),
    STORAGE("存储"),
}

private val settingsCategories = listOf(
    "外观" to Icons.Outlined.Palette,
    "播放" to Icons.Outlined.PlayCircle,
    "歌词" to Icons.Outlined.Lyrics,
    "存储" to Icons.Outlined.Storage,
)

/** 设置项索引：搜索命中的是条目，不是分类，点进去直接落到所在页。 */
private data class SettingsEntry(val label: String, val keywords: String, val page: String)

private val settingsEntries = listOf(
    SettingsEntry("深色 / 浅色模式", "主题 深色 浅色 模式 dark light theme appearance", "外观"),
    SettingsEntry("圆角程度", "形状 圆角 方圆 shape corner", "外观"),
    SettingsEntry("AMOLED 纯黑背景", "纯黑 黑色 oled amoled 深色", "外观"),
    SettingsEntry("主题色 / 色彩方案", "主题色 莫奈 monet 封面取色 种子 自定义 hex", "外观"),
    SettingsEntry("播放页背景", "背景 封面 模糊 磨砂 backdrop blur", "播放"),
    SettingsEntry("播放倍速", "倍速 速度 speed 变速", "播放"),
    SettingsEntry("播放模式", "顺序 列表循环 单曲循环 随机 shuffle", "播放"),
    SettingsEntry("在线播放音质", "音质 品质 hq flac 无损", "播放"),
    SettingsEntry("音效", "音效 蝰蛇 3d effect", "播放"),
    SettingsEntry("每日概念会员", "会员 vip 领取 签到", "播放"),
    SettingsEntry("缓存管理与上限", "缓存 空间 清理 存储 cache", "存储"),
    SettingsEntry("歌词字号与字重", "歌词 字号 字体 加粗 大小", "歌词"),
    SettingsEntry("歌词翻译 / 音译", "翻译 音译 roman 罗马音", "歌词"),
    SettingsEntry("通知栏歌词", "通知 状态栏 歌词 notification", "歌词"),
    SettingsEntry("蓝牙歌词", "蓝牙 车机 歌词 bluetooth", "歌词"),
    SettingsEntry("桌面歌词", "悬浮 桌面 歌词 悬浮窗 字色", "歌词"),
    SettingsEntry("播放页保持亮屏", "亮屏 常亮 屏幕 唤醒", "播放"),
    SettingsEntry("波浪进度条", "进度条 波浪 动画 wavy", "播放"),
    SettingsEntry("沉浸式播放器", "沉浸 全屏 播放器 immersive", "播放"),
    SettingsEntry("关于 / 版本 / 开源许可", "关于 版本 开源 许可 gpl 协议", ""),
)

private fun settingsSearch(query: String): List<SettingsEntry> {
    val needle = query.trim().lowercase()
    if (needle.isEmpty()) return emptyList()
    // 拆词：任意一个词命中即可，中英混输（"歌词 font"）也能找到。
    val terms = needle.split(' ', '　').filter { it.isNotEmpty() }
    return settingsEntries.filter { entry ->
        val haystack = (entry.label + " " + entry.keywords + " " + entry.page).lowercase()
        terms.any { haystack.contains(it) }
    }
}

/**
 * 外观预览：标题、色板与一组真实控件。
 *
 * 旧实现三处毛病：① 色块标签是 `primary / container / secondary / surface` 英文 token，
 * 对用户没有意义；② 色块 34dp 与 44dp 交替高矮，看起来像排版事故而不是"圆角档位"；
 * ③ AMOLED 下 surface 色接近纯黑，整排色块几乎看不见。
 * 现在：中文名、等高色块、圆角跟随当前档位，下面直接摆按钮/标签/开关看实际效果。
 */
@Composable
private fun AppearancePreviewCard() {
    val scheme = MaterialTheme.colorScheme
    val swatches = listOf(
        "主色" to scheme.primary,
        "主容器" to scheme.primaryContainer,
        "次级" to scheme.secondaryContainer,
        "第三" to scheme.tertiaryContainer,
        "表面" to scheme.surfaceContainerHighest,
    )
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp)) {
        Text(
            "预览 · 当前配色与圆角",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 4.dp, bottom = 6.dp),
        )
        Column(
            Modifier.fillMaxWidth()
                .clip(SonaUi.groupedShape(GroupPosition.SINGLE))
                .background(MaterialTheme.colorScheme.surfaceContainer)
                .padding(14.dp),
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                swatches.forEach { (label, color) ->
                    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(
                            Modifier.fillMaxWidth().height(40.dp)
                                // 圆角跟随当前档位：调圆角时这一排会一起变，效果直接可见。
                                .clip(SonaUi.shapeOf(SonaUi.radius(12.dp)))
                                .background(color),
                        )
                        Text(
                            label,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            modifier = Modifier.padding(top = 6.dp),
                        )
                    }
                }
            }
            HorizontalDivider(
                Modifier.padding(vertical = 12.dp),
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .clip(SonaUi.shapeOf(SonaUi.radius(20.dp)))
                        .background(MaterialTheme.colorScheme.primary)
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                ) {
                    Text(
                        "按钮",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onPrimary,
                    )
                }
                Spacer(Modifier.width(8.dp))
                Box(
                    Modifier
                        .clip(SonaUi.shapeOf(SonaUi.radius(20.dp)))
                        .background(MaterialTheme.colorScheme.secondaryContainer)
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                ) {
                    Text(
                        "标签",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                    )
                }
                Spacer(Modifier.weight(1f))
                Switch(checked = true, onCheckedChange = null)
            }
            // 临时诊断行（定位"浅色模式仍是深黑"用，问题确认后删掉）：
            // 把当前 ColorScheme 里最关键的几个角色打成 HEX，截图就能判断
            // 主题引擎给出的到底是浅色还是深色、角色之间是否自洽。
            Text(
                text = "诊断 · " + listOf(
                    "bg" to scheme.background,
                    "onBg" to scheme.onBackground,
                    "cLow" to scheme.surfaceContainerLow,
                    "prim" to scheme.primary,
                    "pCont" to scheme.primaryContainer,
                    "onPCont" to scheme.onPrimaryContainer,
                ).joinToString("  ") { (name, color) ->
                    name + "=#" + (color.toArgb() and 0xFFFFFF).toString(16).padStart(6, '0')
                },
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 10.dp),
            )
        }
    }
}

/** 设置页搜索：与详情页共用 M3 的 [SearchBar]，只是不展开成全屏搜索态。 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SettingsSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    SearchBar(
        modifier = modifier,
        expanded = false,
        onExpandedChange = {},
        inputField = {
            SearchBarDefaults.InputField(
                query = query,
                onQueryChange = onQueryChange,
                onSearch = {},
                expanded = false,
                onExpandedChange = {},
                placeholder = { Text("搜索设置项") },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        SonaIconButton(onClick = { onQueryChange("") }) {
                            Icon(Icons.Outlined.Clear, contentDescription = "清除搜索")
                        }
                    }
                },
            )
        },
        content = {},
    )
}

@Composable
private fun SettingsCard(content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp)) {
        CompositionLocalProvider(LocalGroupRowInset provides 0.dp) { content() }
    }
}

/**
 * 色彩方案选择（对照 m3e-canvas 的调色板页）：
 *  - 左侧 34dp 双色圆（种子色 / 派生 primary 对角切分）+ 名称，整行可点；
 *  - 右侧是**紧密叠压的 5 档色阶带**（同色相 80→20 tone，18dp 圆、-6dp 间距，共 66dp），
 *    既比原来 5 个独立圆点窄，也能一眼读出"深浅跨度"；低亮种子不再出现乱跳的色点；
 *  - 行高 56dp、相邻行只留 2dp，选中行用 secondaryContainer 铺满整行并显示勾选；
 *  - 列表可滚动，小屏 / 大字号不会把"确定"挤出屏幕。
 */
@Composable
private fun SeedThemeSheet(
    selected: SeedTheme,
    customSeedArgb: Int?,
    onSelect: (SeedTheme) -> Unit,
    onCustomSeed: (Int?) -> Unit,
    onCancel: () -> Unit,
) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 16.dp)) {
        Text("色彩方案", style = MaterialTheme.typography.titleLarge)
        Text(
            "手动配色以种子色生成整套色调",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 2.dp, bottom = 8.dp),
        )
        var showCustom by remember { mutableStateOf(customSeedArgb != null) }
        var hexInput by remember {
            mutableStateOf(customSeedArgb?.let { hexOf(it) } ?: "")
        }
        val parsedCustom = remember(hexInput) { parseHexColor(hexInput) }
        // 自定义颜色一旦确认，列表里的预设全部取消选中（二者互斥）。
        val effectiveSelected = if (customSeedArgb != null) null else selected
        Column(
            Modifier.fillMaxWidth(),
        ) {
            SeedTheme.entries.forEachIndexed { index, seed ->
                SeedOptionRow(
                    seed = seed,
                    selected = effectiveSelected == seed,
                    position = GroupPosition.of(index, SeedTheme.entries.size + 1),
                    onClick = {
                        onCustomSeed(null)
                        onSelect(seed)
                    },
                )
            }
            // m3e-canvas 的"自定义"档：基准色 + HEX 输入，8 个常用色点做快捷起手。
            CustomSeedRow(
                selected = customSeedArgb != null,
                expanded = showCustom,
                discArgb = customSeedArgb ?: parsedCustom?.toInt(),
                hexInput = hexInput,
                valid = parsedCustom != null,
                onHexChange = {
                    hexInput = it
                    parseHexColor(it)?.let { argb -> onCustomSeed(argb.toInt()) }
                },
                onToggle = {
                    showCustom = !showCustom
                },
                onColorPick = { argb ->
                    hexInput = hexOf(argb)
                    onCustomSeed(argb)
                },
                position = GroupPosition.of(SeedTheme.entries.size, SeedTheme.entries.size + 1),
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
        ) {
            SonaTextButton(onClick = { hexInput = ""; showCustom = false; onCancel() }) { Text("重置") }
        }
    }
}

@Composable
private fun SeedOptionRow(
    seed: SeedTheme,
    selected: Boolean,
    position: GroupPosition,
    onClick: () -> Unit,
) {
    val scheme = remember(seed) { m3ColorScheme(Color(seed.argb), dark = false) }
    val container by androidx.compose.animation.animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.secondaryContainer
        else Color.Transparent,
        animationSpec = androidx.compose.animation.core.tween(SonaUi.motionStandardMillis),
        label = "seedRowContainer",
    )
    val content = if (selected) MaterialTheme.colorScheme.onSecondaryContainer
    else MaterialTheme.colorScheme.onSurface
    GroupedItem(
        position = position,
        onClick = onClick,
        selected = selected,
        background = container,
    ) {
        SeedDisc(seed.argb, scheme.primary, Modifier.size(34.dp))
        Text(
            seed.zh,
            style = MaterialTheme.typography.bodyLarge,
            color = content,
            modifier = Modifier.weight(1f),
        )
        SeedSwatches(seedArgb = seed.argb)
        if (selected) {
            Icon(
                Icons.Outlined.Check,
                contentDescription = null,
                tint = content,
                modifier = Modifier.size(18.dp),
            )
        } else {
            Spacer(Modifier.size(18.dp))
        }
    }
}

/**
 * "自定义"档（对照 m3e-canvas 的自定义页）：基准色 + HEX 输入 + 8 个快捷色点。
 *
 * 只在**用户真的把颜色定下来**时写回设置 —— 输入框每敲一个合法 HEX 就实时预览，
 * 但预览的是同一个 `customSeedArgb` 字段，所以不存在"草稿"被顺带持久化的问题；
 * 关掉自定义（收起）会把该字段清空，退回预设色板。
 */
@Composable
private fun CustomSeedRow(
    selected: Boolean,
    expanded: Boolean,
    discArgb: Int?,
    hexInput: String,
    valid: Boolean,
    onHexChange: (String) -> Unit,
    onToggle: () -> Unit,
    onColorPick: (Int) -> Unit,
    position: GroupPosition,
) {
    val container by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.secondaryContainer else Color.Transparent,
        animationSpec = tween(SonaUi.motionStandardMillis, easing = SonaMotion.standard),
        label = "customSeedContainer",
    )
    val content = if (selected) MaterialTheme.colorScheme.onSecondaryContainer
    else MaterialTheme.colorScheme.onSurface
    GroupedItem(
        position = position,
        onClick = onToggle,
        selected = selected,
        background = container,
    ) {
        if (discArgb != null) {
            SeedDisc(discArgb.toLong() and 0xFFFFFFFFL, Color(discArgb), Modifier.size(34.dp))
        } else {
            Box(
                Modifier.size(34.dp).clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceContainerHighest),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Outlined.Colorize, contentDescription = null, modifier = Modifier.size(18.dp))
            }
        }
        Text("自定义", style = MaterialTheme.typography.bodyLarge, color = content, modifier = Modifier.weight(1f))
        if (selected) {
            Icon(Icons.Outlined.Check, contentDescription = null, tint = content, modifier = Modifier.size(18.dp))
        } else {
            Spacer(Modifier.size(18.dp))
        }
    }
    AnimatedVisibility(
        visible = expanded,
        enter = expandVertically(expandFrom = Alignment.Top) + fadeIn(tween(SonaUi.motionMicroMillis, easing = SonaMotion.standard)),
        exit = shrinkVertically(shrinkTowards = Alignment.Top) + fadeOut(tween(SonaUi.motionInstantMillis, easing = SonaMotion.standard)),
    ) {
        Column(Modifier.fillMaxWidth().padding(start = 4.dp, end = 4.dp, top = 6.dp, bottom = 10.dp)) {
            OutlinedTextField(
                value = hexInput,
                onValueChange = onHexChange,
                singleLine = true,
                isError = hexInput.isNotBlank() && !valid,
                label = { Text("基准色 HEX") },
                placeholder = { Text("#6750A4") },
                shape = SonaUi.controlShape,
                modifier = Modifier.fillMaxWidth(),
            )
            if (hexInput.isNotBlank() && !valid) {
                Text(
                    "需要 #RRGGBB 或 #AARRGGBB",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(top = 4.dp, start = 4.dp),
                )
            }
            Row(
                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(top = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                CUSTOM_SEED_PRESETS.forEach { argb ->
                    val picked = discArgb == argb
                    Box(
                        Modifier.size(32.dp).clip(CircleShape).background(Color(argb))
                            .border(
                                width = if (picked) 3.dp else 1.dp,
                                color = if (picked) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.outlineVariant,
                                shape = CircleShape,
                            )
                            .clickable { onColorPick(argb) },
                    )
                }
            }
        }
    }
}

/** 8 个常用基准色，覆盖冷暖两极与低饱和，起手后再用 HEX 微调。 */
private val CUSTOM_SEED_PRESETS = listOf(
    0xFF6750A4.toInt(), 0xFF0061A4.toInt(), 0xFF00696E.toInt(), 0xFF3F6833.toInt(),
    0xFF8F5600.toInt(), 0xFFA32E1F.toInt(), 0xFF8E4585.toInt(), 0xFF777777.toInt(),
)

/** 颜色 → `#RRGGBB`（忽略 alpha，输入框只收 6/8 位）。 */
private fun hexOf(argb: Int): String = "#%06X".format(argb and 0xFFFFFF)

/** `#RRGGBB` / `#AARRGGBB`（也接受不带 #）→ ARGB；非法输入返回 null。 */
private fun parseHexColor(input: String): Long? {
    val text = input.trim().trimStart('#')
    if (text.length != 6 && text.length != 8) return null
    if (!text.all { it.isDigit() || it in 'a'..'f' || it in 'A'..'F' }) return null
    val value = text.toLongOrNull(16) ?: return null
    return if (text.length == 6) value or 0xFF000000L else value
}

/** 对角切分的双色圆：左上半是种子色，右下半是派生 primary。 */
@Composable
private fun SeedDisc(seedArgb: Long, primary: Color, modifier: Modifier = Modifier) {
    Box(modifier.clip(CircleShape)) {
        Canvas(Modifier.fillMaxSize()) {
            drawRect(Color(seedArgb))
            val light = Path().apply {
                moveTo(size.width, 0f)
                lineTo(size.width, size.height)
                lineTo(0f, size.height)
                close()
            }
            drawPath(light, primary)
        }
    }
}

/**
 * 紧密叠压的色阶带：5 个 18dp 圆点相互重叠 6dp，像一条由深到浅的光谱。
 *
 * 之前是 5 个互不相干的圆点（primary / primaryContainer / secondary / …），
 * 既占宽又读不出"这是一套色阶"；现在按**同一色相、不同明度**取 5 档（primary 的
 * 80/65/50/35/20 tone），三个种子（珊瑚、琥珀、单色）也不会再出现色点互相跳变。 */
@Composable
private fun SeedSwatches(seedArgb: Long) {
    val ramp = remember(seedArgb) { seedToneRamp(seedArgb) }
    // 负间距叠压：总宽 = 5×18 - 4×6 = 66dp，比 5 个独立圆点（+4dp 间距共 94dp）窄得多，
    // 也不会在右侧留下量错宽度的空白。
    Row(
        horizontalArrangement = Arrangement.spacedBy((-6).dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ramp.forEach { color ->
            Box(
                Modifier
                    .size(18.dp)
                    .clip(CircleShape)
                    .background(color),
            )
        }
    }
}

/**
 * 同一色相的 5 档明度（tone 80/65/50/35/20）。
 *
 * 用原始种子的 hue/chroma 直接取调色板，而不是走 `m3ColorScheme` —— 后者会把 chroma
 * 夹到 36–60、tertiary 再 +60° 色相，低亮度种子（珊瑚 #A32E1F、琥珀 #8F5600）算出来的
 * 色点因此互不相关、明暗乱跳，看起来"很凌乱"。
 */
private fun seedToneRamp(seedArgb: Long): List<Color> {
    // Hct / TonalPalette 是从 material-color-utilities 移植过来的 Java 类，
    // 且不在本文件所在包里，必须显式 import（之前写成全限定名的 Java 静态方法，
    // Kotlin 解析不到 `color` 这个包段，CI 直接报 Unresolved reference 'color'）。
    val hct = Hct.fromInt(seedArgb.toInt())
    val chroma = hct.chroma.coerceAtLeast(4.0)
    val palette = TonalPalette.fromHueAndChroma(hct.hue, chroma)
    return listOf(80, 65, 50, 35, 20).map { Color(palette.tone(it)) }
}

@Composable
private fun SettingsQualitySheet(
    selected: AudioQuality,
    currentAudioQuality: String?,
    onSelect: (AudioQuality) -> Unit,
) {
    Column(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 16.dp)) {
        Text("在线播放音质", style = MaterialTheme.typography.titleLarge)
        Text(
            currentAudioQuality?.let { "当前 $it" } ?: "选择在线播放的偏好音质",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 4.dp, bottom = 12.dp),
        )
        AudioQuality.entries.forEachIndexed { index, quality ->
            ChoiceRow(
                title = quality.label,
                selected = selected == quality,
                position = GroupPosition.of(index, AudioQuality.entries.size),
                onClick = { onSelect(quality) },
            )
        }
    }
}

@Composable
private fun SettingsEffectSheet(
    selected: AudioEffectMode,
    availableAudioEffects: Set<String>,
    onSelect: (AudioEffectMode) -> Unit,
) {
    Column(
        Modifier.fillMaxWidth().heightIn(max = 560.dp)
            .verticalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 16.dp),
    ) {
        Text("音效", style = MaterialTheme.typography.titleLarge)
        Text(
            "部分音效需要歌曲本身支持",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 4.dp, bottom = 12.dp),
        )
        AudioEffectMode.entries.forEachIndexed { index, effect ->
            val available = effect == AudioEffectMode.ORIGINAL || effect.apiValue in availableAudioEffects
            ChoiceRow(
                title = effect.label,
                subtitle = if (available) null else "当前歌曲不可用",
                selected = selected == effect,
                enabled = available,
                position = GroupPosition.of(index, AudioEffectMode.entries.size),
                onClick = { if (available) onSelect(effect) },
            )
        }
    }
}
