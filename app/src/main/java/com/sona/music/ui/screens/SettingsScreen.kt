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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Android
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Colorize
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
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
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
                    position = GroupPosition.of(2, if (activeColorSource == ThemeColorSource.MANUAL) 4 else 3),
                    title = "主题色",
                    subtitle = when (activeColorSource) {
                        ThemeColorSource.MONET -> "跟随系统"
                        ThemeColorSource.MANUAL -> "手动 · ${
                            settings.customSeedArgb?.let { hexOf(it) } ?: settings.seedTheme.zh
                        }"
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
                                        // 小圆点显示当前**实际生效**的种子色（自定义优先于预设）。
                                        .background(
                                            Color(
                                                settings.customSeedArgb ?: settings.seedTheme.argb.toInt(),
                                            ),
                                        ),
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
                                position = GroupPosition.of(3, 4),
                                title = "色彩方案",
                                leading = { Icon(Icons.Rounded.Palette, contentDescription = null) },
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
                                        Icon(Icons.Rounded.ChevronRight, contentDescription = null)
                                    }
                                },
                                onClick = { showSeedSheet = true },
                            )
                            if (showSeedSheet) {
                                var draftSeed by remember(showSeedSheet, settings.seedTheme) {
                                    mutableStateOf(settings.seedTheme)
                                }
                                var draftCustomSeed by remember(showSeedSheet, settings.customSeedArgb) {
                                    mutableStateOf(settings.customSeedArgb)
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
                                // 锚点 Box 现在铺满整个分组底板宽度（页边距由 SettingsCard 提供，
                                // 行内 inset 为 0），所以弹层宽度与锚点同宽即可严丝合缝地对齐
                                // 色彩方案行，不再需要额外内缩。锚点尺寸要等一帧才有值 ——
                                // 拿到宽度之前不要硬塞 width(0)，否则弹层会先塌一次。
                                val anchorWidth = if (seedAnchorWidth > 0) {
                                    Modifier.width(with(density) { seedAnchorWidth.toDp() })
                                } else {
                                    Modifier
                                }
                                Popup(
                                    onDismissRequest = { showSeedSheet = false },
                                    offset = IntOffset(0, seedAnchorHeight),
                                    properties = PopupProperties(
                                        focusable = true,
                                        dismissOnBackPress = true,
                                        dismissOnClickOutside = true,
                                    ),
                                ) {
                                    Surface(
                                        // 弹层浮在分组之上：用 Highest 一档 + 自夹紧形状，
                                        // 与"行 High / 底板 Low"拉开第三层 tonal 层次。
                                        shape = SonaUi.shapeOf(SonaUi.radius(28.dp)),
                                        color = MaterialTheme.colorScheme.surfaceContainerHighest,
                                        tonalElevation = 3.dp,
                                        modifier = anchorWidth.graphicsLayer {
                                            transformOrigin = TransformOrigin(0f, 0f)
                                            scaleX = popupScale
                                            scaleY = popupScale
                                            alpha = popupAlpha
                                        },
                                    ) {
                                        SeedThemeSheet(
                                            selected = draftSeed,
                                            customSeedArgb = draftCustomSeed,
                                            onSelect = { draftSeed = it },
                                            onCustomSeed = { draftCustomSeed = it },
                                            onCancel = { showSeedSheet = false },
                                            onConfirm = {
                                                onUpdate {
                                                    it.copy(seedTheme = draftSeed, customSeedArgb = draftCustomSeed)
                                                }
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
                    ThemeMode.SYSTEM -> Icons.Rounded.Android
                    ThemeMode.LIGHT -> Icons.Rounded.LightMode
                    ThemeMode.DARK -> Icons.Rounded.DarkMode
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
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        options.forEach { option ->
            val isSelected = option == selected
            val container by animateColorAsState(
                // 未选中用比行面（High）更浅一档的 Highest，胶囊才看得出来；
                // 不再是"和行同色的隐形按钮"。
                targetValue = if (isSelected) MaterialTheme.colorScheme.primaryContainer
                else MaterialTheme.colorScheme.surfaceContainerHighest,
                animationSpec = tween(SonaUi.motionShortMillis),
                label = "pillChoiceContainer",
            )
            Box(
                Modifier
                    .weight(1f)
                    .heightIn(min = 36.dp)
                    .clip(SonaUi.pillShape)
                    .background(container)
                    .clickable { onSelect(option) }
                    .padding(horizontal = 10.dp, vertical = 7.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    label(option),
                    style = MaterialTheme.typography.labelLarge,
                    color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }
        }
    }
}

/**
 * 一个分段列表组（m3e 的"分层托举"）：
 *  - 画布是 `background`，组底板是更浅一档的 `surfaceContainerLow`（深色下 10 vs 6），
 *    行再用 `surfaceContainerHigh`（17）浮在底板上 —— 三层 tonal 差是 m3e 的层次来源，
 *    不是靠描边或阴影；
 *  - 组内相邻行只隔 [SonaUi.groupedItemGap]（2dp），在底板上留出"发丝缝"；
 *  - 底板的形状也自夹紧，切圆角档位不会被裁没。
 */
@Composable
private fun SettingsCard(content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .clip(SonaUi.shapeOf(SonaUi.radius(30.dp)))
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            // 底板相对行外扩 4dp：行自身的内缩归零后，仍留一圈能看见的底板边，
            // 行的 2dp 缝才不会直接漏到画布背景上。
            .padding(horizontal = 4.dp, vertical = 6.dp),
    ) {
        // 行内不再重复 16dp 页边距：底板自己就是页边距，行铺满底板宽度。
        CompositionLocalProvider(LocalGroupRowInset provides 0.dp) {
            content()
        }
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
        var showCustom by remember { mutableStateOf(customSeedArgb != null) }
        var hexInput by remember {
            mutableStateOf(customSeedArgb?.let { hexOf(it) } ?: "")
        }
        val parsedCustom = remember(hexInput) { parseHexColor(hexInput) }
        // 自定义颜色一旦确认，列表里的预设全部取消选中（二者互斥）。
        val effectiveSelected = if (customSeedArgb != null) null else selected
        Column(
            Modifier
                .fillMaxWidth()
                .heightIn(max = 360.dp)
                .verticalScroll(rememberScrollState()),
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
                    if (!showCustom) {
                        hexInput = ""
                        onCustomSeed(null)
                    }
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
        animationSpec = tween(SonaUi.motionStandardMillis),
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
                Icon(Icons.Rounded.Colorize, contentDescription = null, modifier = Modifier.size(18.dp))
            }
        }
        Text("自定义", style = MaterialTheme.typography.bodyLarge, color = content, modifier = Modifier.weight(1f))
        if (selected) {
            Icon(Icons.Rounded.Check, contentDescription = null, tint = content, modifier = Modifier.size(18.dp))
        } else {
            Spacer(Modifier.size(18.dp))
        }
    }
    AnimatedVisibility(
        visible = expanded,
        enter = expandVertically(expandFrom = Alignment.Top) + fadeIn(tween(120)),
        exit = shrinkVertically(shrinkTowards = Alignment.Top) + fadeOut(tween(90)),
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
                Modifier.fillMaxWidth().padding(top = 10.dp),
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
