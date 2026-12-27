// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 lrm-com

package com.sona.music.ui.screens

import android.os.Build
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.sona.music.data.SonaSettings
import com.sona.music.data.ShapeScale
import com.sona.music.data.ThemeColorSource
import com.sona.music.data.ThemeMode
import com.sona.music.ui.components.ChoiceRow
import com.sona.music.ui.components.SonaMark
import com.sona.music.ui.components.rememberStaggeredEntry
import com.sona.music.ui.theme.GroupPosition
import com.sona.music.ui.theme.SonaUi
import kotlinx.coroutines.launch
import kotlin.math.absoluteValue

/**
 * 首次启动引导，4 页 HorizontalPager：
 * 0 使用条款（必勾）→ 1 外观个性化 → 2 默认项速配 → 3 可跳过的登录引导。
 * 完成后写入 settings.onboarded，SonaApp 据此跳过本页。
 *
 * 动效参考手机系统首次开机（新机开箱）：
 *  - 每个元素按 70ms 交错入场：标题先落位，说明/选项依次上浮 + 放大 + 淡入；
 *  - 翻页时页面内容以 0.28 倍速做视差并轻微缩放，而不是整页硬切；
 *  - 页码指示是一段拉长的药丸，宽度/颜色都有动画。
 *
 * 交错入场用 [rememberStaggeredEntry] 的 `index` 定位：每个元素的 index 是**固定值**，
 * 循环里的元素用 `key(...)` 保证槽位独立，这样进度值不会互相覆盖。
 */
@Composable
fun OnboardingScreen(
    settings: SonaSettings,
    onUpdate: ((SonaSettings) -> SonaSettings) -> Unit,
    onDone: () -> Unit,
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    var legalDocument by remember { mutableStateOf<String?>(null) }
    if (legalDocument != null) LegalDocumentDialog(
        title = if (legalDocument == "terms") "用户协议" else "隐私政策",
        content = if (legalDocument == "terms") USER_AGREEMENT else PRIVACY_POLICY,
        onDismiss = { legalDocument = null },
    )
    var agreed by rememberSaveable { mutableStateOf(false) }
    val pagerState = rememberPagerState(pageCount = { 4 })
    val scope = rememberCoroutineScope()
    val colorSources = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        ThemeColorSource.entries
    } else {
        ThemeColorSource.entries.filterNot { it == ThemeColorSource.MONET }
    }
    val activeColorSource = settings.themeColorSource.takeIf { it in colorSources } ?: ThemeColorSource.MANUAL
    val currentPage = pagerState.currentPage
    val isLastPage = currentPage == 3
    val headerEntry = rememberStaggeredEntry(0)

    Column(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("onboarding"),
    ) {
        // 顶部品牌区：开屏的标志在这里继续存在（同尺寸/同位置），不会跳变。
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 12.dp)
                .graphicsLayer {
                    alpha = headerEntry
                    translationY = (1f - headerEntry) * -8f
                },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SonaMark(size = 34.dp, active = currentPage > 0)
            Text(
                "Sona",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(start = 10.dp).weight(1f),
            )
            Text(
                "${currentPage + 1} / 4",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        HorizontalPager(
            state = pagerState,
            modifier = Modifier.weight(1f).fillMaxWidth(),
            pageSpacing = 0.dp,
            userScrollEnabled = false,
        ) { page ->
            // 视差：以当前页为 0 计算偏移，内容比 pager 慢 28% 移动并轻微缩放。
            val offset by remember {
                derivedStateOf {
                    (pagerState.currentPage - page) + pagerState.currentPageOffsetFraction
                }
            }
            Column(
                Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        translationX = offset * size.width * 0.28f
                        val distance = offset.absoluteValue.coerceIn(0f, 1f)
                        val scale = 1f - distance * 0.06f
                        scaleX = scale
                        scaleY = scale
                        alpha = 1f - distance * 0.55f
                    }
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp),
            ) {
                when (page) {
                    0 -> OnboardingTermsPage(agreed = agreed, onAgreedChange = { agreed = it },
                        onOpenDocument = { legalDocument = it }, onExit = {
                            var current = context
                            while (current is android.content.ContextWrapper && current !is android.app.Activity) current = current.baseContext
                            (current as? android.app.Activity)?.finish()
                        })
                    1 -> OnboardingAppearancePage(
                        settings = settings,
                        onUpdate = onUpdate,
                        colorSources = colorSources,
                        activeColorSource = activeColorSource,
                    )
                    2 -> OnboardingDefaultsPage(settings = settings, onUpdate = onUpdate)
                    else -> OnboardingLoginPage()
                }
            }
        }

        Column(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 16.dp),
        ) {
            // m3e 页码指示：当前页是一段拉长的药丸，其余是圆点。
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(bottom = 14.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                repeat(4) { index ->
                    val selected = index == currentPage
                    val width by animateFloatAsState(
                        targetValue = if (selected) 26f else 8f,
                        animationSpec = tween(SonaUi.motionStandardMillis),
                        label = "onboardingDotWidth",
                    )
                    Box(
                        Modifier
                            .padding(horizontal = 4.dp)
                            .size(width = width.dp, height = 8.dp)
                            .clip(CircleShape)
                            .background(
                                if (selected) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.surfaceVariant,
                            ),
                    )
                }
            }
            val enabled = agreed || currentPage > 0
            FilledTonalButton(
                onClick = {
                    if (isLastPage) {
                        onDone()
                    } else {
                        scope.launch { pagerState.animateScrollToPage(currentPage + 1) }
                    }
                },
                enabled = enabled,
                modifier = Modifier.fillMaxWidth().height(52.dp),
            ) {
                Text(
                    when {
                        !enabled -> "请先阅读并同意条款"
                        isLastPage -> "开始使用"
                        else -> "下一步"
                    },
                    style = MaterialTheme.typography.titleMedium,
                )
            }
        }
    }
}

/**
 * 交错入场的包装：把 [index] 位置上的入场进度应用到透明度 / 上浮 / 轻微放大。
 * 每个调用点都是一个独立的组合槽位，配合固定的 index 才能正确错峰。
 */
@Composable
private fun StaggerIn(index: Int, content: @Composable () -> Unit) {
    val progress = rememberStaggeredEntry(index)
    Box(
        Modifier.graphicsLayer {
            alpha = progress
            translationY = (1f - progress) * 18f
            val scale = 0.97f + 0.03f * progress
            scaleX = scale
            scaleY = scale
        },
    ) { content() }
}

@Composable
private fun OnboardingPageTitle(title: String, subtitle: String? = null) {
    StaggerIn(1) {
        Text(title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
    }
    if (subtitle != null) {
        StaggerIn(2) {
            Text(
                subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp),
            )
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(top = 18.dp, bottom = 6.dp),
    )
}

@Composable
private fun OnboardingTermsPage(agreed: Boolean, onAgreedChange: (Boolean) -> Unit, onOpenDocument: (String) -> Unit, onExit: () -> Unit) {
    Spacer(Modifier.height(24.dp))
    StaggerIn(1) {
        Text("欢迎使用 Sona", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.SemiBold)
    }
    StaggerIn(2) {
        Text(
            "简洁的本地优先音乐播放器",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 6.dp),
        )
    }
    Spacer(Modifier.height(20.dp))
    StaggerIn(3) { SectionLabel("使用条款与隐私") }
    StaggerIn(4) {
        Text(
            "请阅读用户协议与隐私政策，了解账号、网络请求和本地存储。未同意前不会启动在线服务。",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    Row {
        androidx.compose.material3.TextButton(onClick = { onOpenDocument("terms") }) { Text("用户协议") }
        androidx.compose.material3.TextButton(onClick = { onOpenDocument("privacy") }) { Text("隐私政策") }
    }
    Spacer(Modifier.height(12.dp))
    StaggerIn(5) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(SonaUi.groupedShape(GroupPosition.SINGLE))
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                .clickable { onAgreedChange(!agreed) }
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Checkbox(checked = agreed, onCheckedChange = onAgreedChange)
            Text(
                "我已阅读并同意上述条款",
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(start = 4.dp),
            )
        }
    }
    androidx.compose.material3.TextButton(onClick = onExit) { Text("不同意并退出") }
    Spacer(Modifier.height(24.dp))
}

@Composable
private fun OnboardingAppearancePage(
    settings: SonaSettings,
    onUpdate: ((SonaSettings) -> SonaSettings) -> Unit,
    colorSources: List<ThemeColorSource>,
    activeColorSource: ThemeColorSource,
) {
    Spacer(Modifier.height(24.dp))
    OnboardingPageTitle("个性化外观", "随时可以在设置里修改")
    StaggerIn(3) { SectionLabel("显示方式") }
    ThemeMode.entries.forEachIndexed { index, mode ->
        key("theme-$index") {
            StaggerIn(10 + index) {
                ChoiceRow(
                    title = when (mode) {
                        ThemeMode.SYSTEM -> "跟随系统"
                        ThemeMode.LIGHT -> "浅色"
                        ThemeMode.DARK -> "深色"
                    },
                    selected = settings.themeMode == mode,
                    position = GroupPosition.of(index, ThemeMode.entries.size),
                    onClick = { onUpdate { it.copy(themeMode = mode) } },
                )
            }
        }
    }
    StaggerIn(20) { SectionLabel("主题色来源") }
    colorSources.forEachIndexed { index, source ->
        key("source-$index") {
            StaggerIn(21 + index) {
                ChoiceRow(
                    title = source.label,
                    subtitle = when (source) {
                        ThemeColorSource.MONET -> "使用壁纸与系统主题色生成配色"
                        ThemeColorSource.MANUAL -> "从预置的几套色彩方案里挑一套"
                        ThemeColorSource.COVER -> "跟随当前播放/浏览的封面取色"
                    },
                    selected = activeColorSource == source,
                    position = GroupPosition.of(index, colorSources.size),
                    onClick = { onUpdate { it.copy(themeColorSource = source) } },
                )
            }
        }
    }
    StaggerIn(30) { SectionLabel("圆角程度") }
    ShapeScale.entries.forEachIndexed { index, scale ->
        key("shape-$index") {
            StaggerIn(31 + index) {
                ChoiceRow(
                    title = scale.label,
                    selected = settings.shapeScale == scale,
                    position = GroupPosition.of(index, ShapeScale.entries.size),
                    onClick = { onUpdate { it.copy(shapeScale = scale) } },
                )
            }
        }
    }
    Spacer(Modifier.height(24.dp))
}

@Composable
private fun OnboardingDefaultsPage(
    settings: SonaSettings,
    onUpdate: ((SonaSettings) -> SonaSettings) -> Unit,
) {
    Spacer(Modifier.height(24.dp))
    OnboardingPageTitle("默认项", "先按推荐值来，之后在设置里就能改")
    Spacer(Modifier.height(14.dp))
    StaggerIn(3) {
        OnboardingSwitchRow(
            title = "歌词翻译",
            subtitle = "播放页与通知栏显示译文",
            checked = settings.showTranslationLyrics,
            onCheckedChange = { enabled -> onUpdate { it.copy(showTranslationLyrics = enabled) } },
            position = GroupPosition.FIRST,
        )
    }
    StaggerIn(4) {
        OnboardingSwitchRow(
            title = "歌词罗马音",
            subtitle = "显示原文注音",
            checked = settings.showRomanizedLyrics,
            onCheckedChange = { enabled -> onUpdate { it.copy(showRomanizedLyrics = enabled) } },
            position = GroupPosition.MIDDLE,
        )
    }
    StaggerIn(5) {
        OnboardingSwitchRow(
            title = "通知栏歌词",
            subtitle = "锁屏与通知显示当前歌词",
            checked = settings.showNotificationLyrics,
            onCheckedChange = { enabled -> onUpdate { it.copy(showNotificationLyrics = enabled) } },
            position = GroupPosition.LAST,
        )
    }
    Spacer(Modifier.height(24.dp))
}

@Composable
private fun OnboardingLoginPage() {
    Spacer(Modifier.height(24.dp))
    OnboardingPageTitle("登录（可选）")
    StaggerIn(3) {
        Text(
            "登录酷狗账号后可同步收藏、歌单与播放历史；离线缓存与本地功能无需登录，" +
                "之后随时可以在“我的”页面登录。",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 6.dp),
        )
    }
    Spacer(Modifier.height(16.dp))
    StaggerIn(4) {
        Row(
            Modifier
                .fillMaxWidth()
                .clip(SonaUi.groupedShape(GroupPosition.SINGLE))
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SonaMark(size = 40.dp)
            Column(Modifier.padding(start = 14.dp)) {
                Text("本地功能不受影响", style = MaterialTheme.typography.titleSmall)
                Text(
                    "播放、缓存、歌词都可以直接使用",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
    Spacer(Modifier.height(24.dp))
}

@Composable
private fun OnboardingSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    position: GroupPosition,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = SonaUi.groupedItemGap / 2)
            .clip(SonaUi.groupedShape(position))
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
