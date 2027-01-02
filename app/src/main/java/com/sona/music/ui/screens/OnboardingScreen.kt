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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.Icon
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
import com.sona.music.ui.components.SonaButton
import com.sona.music.ui.components.ChoiceRow
import com.sona.music.ui.components.SonaMark
import com.sona.music.ui.components.rememberStaggeredEntry
import com.sona.music.ui.theme.GroupPosition
import com.sona.music.ui.theme.SonaUi
import kotlinx.coroutines.launch
import kotlin.math.absoluteValue
import com.sona.music.ui.theme.SonaMotion

/**
 * 首次启动引导，4 页 HorizontalPager：
 * 0 欢迎（这是什么 / 能做什么）→ 1 外观个性化 → 2 默认项速配 → 3 用户条款与隐私。
 * 完成后写入 settings.onboarded，SonaApp 据此跳过本页。
 *
 * ★ 第五轮调整（参考 YunX 的 OnboardingScreen + ebook 的首次提示）：
 *   - 条款从**第 1 页**挪到**最后一页**，并改成三张内联卡片（协议 / 隐私 / 开源许可），
 *     由「同意并开始使用」一次性承接，去掉原来的复选框门禁 ——
 *     首启第一屏就是协议墙是最劝退的排法，而勾选框在 M3 里也不是"同意"的标准表达；
 *   - 原来的「登录（可选）」页移出引导：登录入口本来就在「我的」页，引导里讲不清。
 *     引导只负责"这是什么/怎么用/条款"三件事。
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
                    // 顺序按参考实现（YunX Onboarding）：先讲"这是什么/能做什么"，
                    // 个性化放中间，**条款放最后一页**并由「同意并开始使用」承接 ——
                    // 一上来就堵一张协议墙是首启留存最差的做法。
                    0 -> OnboardingWelcomePage()
                    1 -> OnboardingAppearancePage(
                        settings = settings,
                        onUpdate = onUpdate,
                        colorSources = colorSources,
                        activeColorSource = activeColorSource,
                    )
                    2 -> OnboardingDefaultsPage(settings = settings, onUpdate = onUpdate)
                    else -> OnboardingTermsPage(onOpenDocument = { legalDocument = it })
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
                        animationSpec = tween(SonaUi.motionStandardMillis, easing = SonaMotion.standard),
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
            // 最后一页即条款页：这一下点击同时表示"已阅读并同意"。
            // M3E medium 档按钮（56dp / 24dp 图标位 / 16sp）。
            SonaButton(
                text = if (isLastPage) "同意并开始使用" else "下一步",
                onClick = {
                    if (isLastPage) {
                        onDone()
                    } else {
                        scope.launch { pagerState.animateScrollToPage(currentPage + 1) }
                    }
                },
                tonal = true,
                modifier = Modifier.fillMaxWidth(),
            )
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
private fun OnboardingWelcomePage() {
    Spacer(Modifier.height(24.dp))
    StaggerIn(1) {
        Text("欢迎使用 Sona", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.SemiBold)
    }
    StaggerIn(2) {
        Text(
            "简洁、本地优先的音乐播放器",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 6.dp),
        )
    }
    Spacer(Modifier.height(24.dp))
    StaggerIn(3) {
        OnboardingFactCard(
            icon = Icons.Outlined.PlayCircle,
            title = "先能放，再谈别的",
            body = "本地曲库直接播放；登录后才启用在线搜索、推荐与歌单同步。",
        )
    }
    Spacer(Modifier.height(10.dp))
    StaggerIn(4) {
        OnboardingFactCard(
            icon = Icons.Outlined.Palette,
            title = "外观跟着你来",
            body = "主题色、圆角程度、播放页背景都能在「设置 → 外观」里单独调。",
        )
    }
    Spacer(Modifier.height(10.dp))
    StaggerIn(5) {
        OnboardingFactCard(
            icon = Icons.Outlined.Lock,
            title = "数据留在你手里",
            body = "没有账号体系后端；播放历史与歌单缓存在本机，可随时清除。",
        )
    }
    Spacer(Modifier.height(24.dp))
}

/** 引导页的能力说明卡：18dp primary 图标 + 标题 + 一段话（与条款卡同一套规格）。 */
@Composable
private fun OnboardingFactCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    body: String,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(SonaUi.groupedShape(GroupPosition.SINGLE))
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .padding(16.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(18.dp).padding(top = 2.dp),
        )
        Column(Modifier.padding(start = 10.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            Text(
                body,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp),
            )
        }
    }
}

@Composable
private fun OnboardingTermsPage(onOpenDocument: (String) -> Unit) {
    Spacer(Modifier.height(24.dp))
    StaggerIn(1) {
        Text("开始之前", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.SemiBold)
    }
    StaggerIn(2) {
        Text(
            "Sona 是开源音乐播放器。下面三件事决定了它如何工作，请先读一遍。",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 6.dp),
        )
    }
    Spacer(Modifier.height(20.dp))
    StaggerIn(3) {
        OnboardingTermsCard(
            icon = Icons.Outlined.Description,
            title = "用户协议",
            body = "在线搜索、推荐与账号同步依赖第三方音乐服务；使用即表示你已了解相关条款。",
            action = "阅读全文",
            onAction = { onOpenDocument("terms") },
        )
    }
    Spacer(Modifier.height(10.dp))
    StaggerIn(4) {
        OnboardingTermsCard(
            icon = Icons.Outlined.Shield,
            title = "隐私政策",
            body = "不收集行为数据、不上传曲库。只有在你主动登录时才会上报账号凭证以换取会话。",
            action = "阅读全文",
            onAction = { onOpenDocument("privacy") },
        )
    }
    Spacer(Modifier.height(10.dp))
    StaggerIn(5) {
        OnboardingTermsCard(
            icon = Icons.Outlined.Code,
            title = "开源许可",
            body = "Sona 以 GPL-3.0-or-later 发布，第三方组件许可见「设置 → 关于 → 开源许可」。",
            action = null,
            onAction = {},
        )
    }
    Spacer(Modifier.height(18.dp))
    StaggerIn(6) {
        Text(
            "点击「同意并开始使用」即表示你已阅读并同意上述条款。",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
    }
    Spacer(Modifier.height(24.dp))
}

/** 条款卡：图标 + 标题 + 段落 + 可选「阅读全文」。 */
@Composable
private fun OnboardingTermsCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    body: String,
    action: String?,
    onAction: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(SonaUi.groupedShape(GroupPosition.SINGLE))
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .padding(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp),
            )
            Text(
                title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(start = 8.dp),
            )
        }
        Text(
            body,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 8.dp),
        )
        if (action != null) {
            androidx.compose.material3.TextButton(
                onClick = onAction,
                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 0.dp, vertical = 4.dp),
            ) { Text(action) }
        }
    }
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
