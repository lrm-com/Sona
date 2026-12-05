package com.sona.music.ui.screens

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import com.sona.music.BuildConfig
import androidx.compose.foundation.background
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Android
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Circle
import androidx.compose.material.icons.rounded.CropSquare
import androidx.compose.material.icons.rounded.RoundedCorner
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.Waves
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.HighQuality
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Slider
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.sona.music.data.SeedTheme
import com.sona.music.data.ShapeScale
import com.sona.music.data.FloatingLyricsColor
import com.sona.music.data.AudioEffectMode
import com.sona.music.data.AudioQuality
import com.sona.music.data.SonaSettings
import com.sona.music.data.ThemeColorSource
import com.sona.music.data.ThemeMode
import com.sona.music.ui.theme.GroupPosition
import com.sona.music.ui.theme.SonaUi
import com.sona.music.ui.theme.m3ColorScheme
import com.sona.music.ui.components.SectionHeader
import com.sona.music.ui.components.ChoiceRow
import com.sona.music.ui.components.GroupedItem
import com.sona.music.ui.components.SettingRow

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
    var showQualitySheet by remember { mutableStateOf(false) }
    var showEffectSheet by remember { mutableStateOf(false) }
    var showSeedSheet by remember { mutableStateOf(false) }
    var seedAnchorWidth by remember { mutableIntStateOf(0) }
    var seedAnchorHeight by remember { mutableIntStateOf(0) }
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

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).navigationBarsPadding().testTag("settings-list"),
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
                // m3e image-9: 显示模式 + 圆角程度 merge into one row — two groups of
                // icon buttons on the right keep both pickers one tap away.
                val themeLabel = when (settings.themeMode) {
                    ThemeMode.SYSTEM -> "系统"
                    ThemeMode.LIGHT -> "浅色"
                    ThemeMode.DARK -> "深色"
                }
                SettingRow(
                    position = GroupPosition.FIRST,
                    title = "显示模式与圆角",
                    subtitle = "$themeLabel · ${settings.shapeScale.label}",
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
                    trailing = {
                        Column(
                            horizontalAlignment = Alignment.End,
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                ThemeMode.entries.forEach { mode ->
                                    val selected = settings.themeMode == mode
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(CircleShape)
                                            .background(
                                                if (selected) MaterialTheme.colorScheme.primaryContainer
                                                else Color.Transparent,
                                            )
                                            .clickable { onUpdate { it.copy(themeMode = mode) } },
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            when (mode) {
                                                ThemeMode.SYSTEM -> Icons.Rounded.Android
                                                ThemeMode.LIGHT -> Icons.Rounded.LightMode
                                                ThemeMode.DARK -> Icons.Rounded.DarkMode
                                            },
                                            contentDescription = when (mode) {
                                                ThemeMode.SYSTEM -> "系统"
                                                ThemeMode.LIGHT -> "浅色"
                                                ThemeMode.DARK -> "深色"
                                            },
                                            tint = if (selected) MaterialTheme.colorScheme.onPrimaryContainer
                                            else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(20.dp),
                                        )
                                    }
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                ShapeScale.entries.forEach { scale ->
                                    val selected = settings.shapeScale == scale
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(CircleShape)
                                            .background(
                                                if (selected) MaterialTheme.colorScheme.primaryContainer
                                                else Color.Transparent,
                                            )
                                            .clickable { onUpdate { it.copy(shapeScale = scale) } },
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            when (scale) {
                                                ShapeScale.SQUARE -> Icons.Rounded.CropSquare
                                                ShapeScale.ROUND -> Icons.Rounded.RoundedCorner
                                                ShapeScale.FULL -> Icons.Rounded.Circle
                                            },
                                            contentDescription = scale.label,
                                            tint = if (selected) MaterialTheme.colorScheme.onPrimaryContainer
                                            else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(20.dp),
                                        )
                                    }
                                }
                            }
                        }
                    },
                )
                SettingRow(
                    position = GroupPosition.MIDDLE,
                    title = "AMOLED 纯黑背景",
                    subtitle = "仅深色模式生效 · 不影响详情页与完整播放页",
                    leading = { Icon(Icons.Rounded.DarkMode, contentDescription = null) },
                    trailing = {
                        Switch(
                            checked = settings.amoledBackground,
                            onCheckedChange = { enabled -> onUpdate { it.copy(amoledBackground = enabled) } },
                        )
                    },
                )
                var showColorMenu by remember { mutableStateOf(false) }
                SettingRow(
                    position = if (activeColorSource == ThemeColorSource.MANUAL) {
                        GroupPosition.MIDDLE
                    } else {
                        GroupPosition.LAST
                    },
                    title = "主题色",
                    subtitle = when (activeColorSource) {
                        ThemeColorSource.MONET -> "跟随系统"
                        ThemeColorSource.MANUAL -> "手动 · ${settings.seedTheme.zh}"
                        ThemeColorSource.COVER -> "跟随封面"
                    },
                    leading = { Icon(Icons.Rounded.AutoAwesome, contentDescription = null) },
                    trailing = {
                        Box {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Box(
                                    Modifier
                                        .size(22.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primary),
                                )
                                Icon(Icons.Rounded.ChevronRight, contentDescription = null)
                            }
                            DropdownMenu(
                                expanded = showColorMenu,
                                onDismissRequest = { showColorMenu = false },
                            ) {
                                listOf(
                                    ThemeColorSource.MANUAL,
                                    ThemeColorSource.COVER,
                                    ThemeColorSource.MONET,
                                ).filter { it in colorSources }.forEach { source ->
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                when (source) {
                                                    ThemeColorSource.MANUAL -> "手动"
                                                    ThemeColorSource.COVER -> "跟随封面"
                                                    ThemeColorSource.MONET -> "跟随系统"
                                                },
                                            )
                                        },
                                        onClick = {
                                            onUpdate { it.copy(themeColorSource = source) }
                                            showColorMenu = false
                                        },
                                        trailingIcon = if (activeColorSource == source) {
                                            { Icon(Icons.Rounded.Check, contentDescription = null) }
                                        } else {
                                            null
                                        },
                                    )
                                }
                            }
                        }
                    },
                    onClick = { showColorMenu = true },
                )
                // m3e origin: the 色彩方案 row grows in below the 主题色 row (expand from
                // the top edge), and the seed picker pops out anchored below this
                // exact row instead of a centered dialog window.
                AnimatedVisibility(
                    visible = activeColorSource == ThemeColorSource.MANUAL,
                    enter = expandVertically(
                        expandFrom = Alignment.Top,
                        animationSpec = spring(dampingRatio = 1.1f, stiffness = 220f),
                    ) + fadeIn(tween(160)),
                    exit = shrinkVertically(
                        shrinkTowards = Alignment.Top,
                        animationSpec = spring(dampingRatio = 1.1f, stiffness = 220f),
                    ) + fadeOut(tween(120)),
                ) {
                    Column(Modifier.fillMaxWidth()) {
                        Box(
                            Modifier.fillMaxWidth().onGloballyPositioned { coords ->
                                seedAnchorWidth = coords.size.width
                                seedAnchorHeight = coords.size.height
                            },
                        ) {
                            SettingRow(
                                position = GroupPosition.LAST,
                                title = "色彩方案",
                                leading = { Icon(Icons.Rounded.Palette, contentDescription = null) },
                                trailing = {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Text(
                                            settings.seedTheme.zh,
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
                            if (showSeedSheet) {
                                var draftSeed by remember(showSeedSheet, settings.seedTheme) {
                                    mutableStateOf(settings.seedTheme)
                                }
                                var seedPopupShown by remember { mutableStateOf(false) }
                                LaunchedEffect(Unit) { seedPopupShown = true }
                                val popupScale by animateFloatAsState(
                                    if (seedPopupShown) 1f else 0.92f,
                                    spring(dampingRatio = 1.1f, stiffness = 400f),
                                    label = "seedPopupScale",
                                )
                                val popupAlpha by animateFloatAsState(
                                    if (seedPopupShown) 1f else 0f,
                                    tween(140),
                                    label = "seedPopupAlpha",
                                )
                                val density = LocalDensity.current
                                // The anchor Box now spans the full list width (the card shell
                                // is gone); inset the popup by the row gutter so it lines up
                                // with the 色彩方案 row container. Row bounds arrive one layout
                                // pass after the popup's first frame — never force width(0).
                                val gutterPx = with(density) { 12.dp.roundToPx() }
                                val anchorWidth = if (seedAnchorWidth > gutterPx * 2) {
                                    Modifier.width(with(density) { (seedAnchorWidth - gutterPx * 2).toDp() })
                                } else {
                                    Modifier
                                }
                                Popup(
                                    onDismissRequest = { showSeedSheet = false },
                                    offset = IntOffset(gutterPx, seedAnchorHeight),
                                    properties = PopupProperties(
                                        focusable = true,
                                        dismissOnBackPress = true,
                                        dismissOnClickOutside = true,
                                    ),
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(SonaUi.listItemRadius),
                                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                        tonalElevation = 6.dp,
                                        modifier = anchorWidth.graphicsLayer {
                                            transformOrigin = TransformOrigin(0f, 0f)
                                            scaleX = popupScale
                                            scaleY = popupScale
                                            alpha = popupAlpha
                                        },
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
                    }
                }
            }
        }
        item { SectionHeader("播放与存储") }
        item {
            SettingsCard {
                SettingRow(
                    position = GroupPosition.FIRST,
                    title = "在线播放音质",
                    subtitle = buildString {
                        append("偏好 ").append(settings.audioQuality.label)
                        currentAudioQuality?.let { append(" · 当前 ").append(it) }
                    },
                    leading = { Icon(Icons.Rounded.HighQuality, contentDescription = null) },
                    trailing = { Icon(Icons.Rounded.ChevronRight, contentDescription = null) },
                    onClick = { showQualitySheet = true },
                )
                SettingRow(
                    position = GroupPosition.MIDDLE,
                    title = "音效",
                    subtitle = settings.audioEffect.label,
                    leading = { Icon(Icons.Rounded.GraphicEq, contentDescription = null) },
                    trailing = { Icon(Icons.Rounded.ChevronRight, contentDescription = null) },
                    onClick = { showEffectSheet = true },
                )
                SettingRow(
                    position = GroupPosition.MIDDLE,
                    title = "播放页保持亮屏",
                    subtitle = "仅完整播放页在前台时生效，暂停时也保持亮屏",
                    leading = { Icon(Icons.Rounded.WbSunny, contentDescription = null) },
                    trailing = {
                        Switch(
                            checked = settings.keepScreenOn,
                            onCheckedChange = { enabled -> onUpdate { it.copy(keepScreenOn = enabled) } },
                        )
                    },
                )
                SettingRow(
                    position = GroupPosition.MIDDLE,
                    title = "波浪进度条",
                    subtitle = "播放时流动，暂停时平滑收拢",
                    leading = { Icon(Icons.Rounded.Waves, contentDescription = null) },
                    trailing = {
                        Switch(
                            checked = settings.wavyProgress,
                            onCheckedChange = { enabled -> onUpdate { it.copy(wavyProgress = enabled) } },
                        )
                    },
                )
                SettingRow(
                    position = GroupPosition.MIDDLE,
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
                SettingRow(
                    position = GroupPosition.MIDDLE,
                    title = "缓存管理",
                    subtitle = "上限 ${settings.cacheLimitMb} MB",
                    leading = { Icon(Icons.Rounded.Storage, contentDescription = null) },
                    trailing = { Icon(Icons.Rounded.ChevronRight, contentDescription = null) },
                    onClick = onOpenCache,
                )
                SettingRow(
                    position = GroupPosition.LAST,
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
        item { SectionHeader("歌词与媒体显示") }
        item {
            SettingsCard {
                SettingRow(
                    position = GroupPosition.FIRST,
                    title = "通知栏歌词",
                    subtitle = "标题显示当前歌词，副行显示艺术家 · 歌曲标题",
                    leading = { Icon(Icons.Rounded.MusicNote, contentDescription = null) },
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
                    leading = { Icon(Icons.Rounded.Bluetooth, contentDescription = null) },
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
                    leading = { Icon(Icons.Rounded.MusicNote, contentDescription = null) },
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
                            Slider(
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
                                                androidx.compose.material.icons.Icons.Rounded.Check,
                                                contentDescription = null,
                                                tint = Color.White,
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
        item { SectionHeader("关于") }
        item {
            SettingsCard {
                SettingRow(
                    title = "Sona",
                    subtitle = "${BuildConfig.VERSION_NAME} · 版本、项目与组件信息",
                    leading = { Icon(Icons.Rounded.Info, contentDescription = null) },
                    trailing = { Icon(Icons.Rounded.ChevronRight, contentDescription = null) },
                    onClick = onOpenAbout,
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
        ModalBottomSheet(onDismissRequest = { showEffectSheet = false },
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
 * 一个分段列表组：内部行只隔 2dp，整组上下各留 8dp 与相邻组分开。
 * 行本身的外侧大圆角 / 内侧小圆角由 [SettingRow] 的 `position` 决定。
 */
@Composable
private fun SettingsCard(content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.padding(vertical = 8.dp), content = content)
}

/**
 * 色彩方案选择（参考图三的紧凑布局）：
 *  - 左侧 36dp 双色圆（种子色 / 派生 primary 对角切分）+ 名称，整行可点；
 *  - 右侧是 5 个**互不重叠**的色调圆点（primary / primaryContainer / secondary /
 *    secondaryContainer / tertiary），比之前 6 个 14dp 叠环更清楚，也不会糊成一团；
 *  - 行高 56dp、相邻行只留 2dp，选中行用 secondaryContainer 铺满整行并显示勾选；
 *  - 列表可滚动，小屏 / 大字号不会把"确定"挤出屏幕。
 */
@Composable
private fun SeedThemeSheet(
    selected: SeedTheme,
    onSelect: (SeedTheme) -> Unit,
    onCancel: () -> Unit,
    onConfirm: () -> Unit,
) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 16.dp)) {
        Text("色彩方案", style = MaterialTheme.typography.titleLarge)
        Text(
            "手动配色以种子色生成整套色调",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 2.dp, bottom = 8.dp),
        )
        Column(
            Modifier
                .fillMaxWidth()
                .heightIn(max = 360.dp)
                .verticalScroll(rememberScrollState()),
        ) {
            SeedTheme.entries.forEachIndexed { index, seed ->
                SeedOptionRow(
                    seed = seed,
                    selected = selected == seed,
                    position = GroupPosition.of(index, SeedTheme.entries.size),
                    onClick = { onSelect(seed) },
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
        ) {
            TextButton(onClick = onCancel) { Text("取消") }
            Button(onClick = onConfirm) { Text("确定") }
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
        SeedDisc(seed.argb, scheme.primary, Modifier.size(36.dp))
        Text(
            seed.zh,
            style = MaterialTheme.typography.bodyLarge,
            color = content,
            modifier = Modifier.weight(1f),
        )
        SeedSwatches(
            colors = listOf(
                scheme.primary,
                scheme.primaryContainer,
                scheme.secondary,
                scheme.secondaryContainer,
                scheme.tertiary,
            ),
        )
        if (selected) {
            Icon(
                Icons.Rounded.Check,
                contentDescription = null,
                tint = content,
                modifier = Modifier.size(18.dp),
            )
        } else {
            Spacer(Modifier.size(18.dp))
        }
    }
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

/** 五个互不重叠的色调圆点：一眼能看出这套配色的"深浅跨度"，且不会糊成一团。 */
@Composable
private fun SeedSwatches(colors: List<Color>) {
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
        colors.forEach { color ->
            Box(
                Modifier
                    .size(14.dp)
                    .clip(CircleShape)
                    .background(color),
            )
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
