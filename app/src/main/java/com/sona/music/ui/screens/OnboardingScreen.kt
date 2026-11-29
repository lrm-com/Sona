package com.sona.music.ui.screens

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.sona.music.data.SonaSettings
import com.sona.music.data.ShapeScale
import com.sona.music.data.ThemeColorSource
import com.sona.music.data.ThemeMode
import kotlinx.coroutines.launch

/**
 * 首次启动引导，4 页 HorizontalPager：
 * 0 使用条款（必勾）→ 1 外观个性化 → 2 默认项速配 → 3 可跳过的登录引导。
 * 完成后写入 settings.onboarded，SonaApp 据此跳过本页。
 */
@Composable
fun OnboardingScreen(
    settings: SonaSettings,
    onUpdate: ((SonaSettings) -> SonaSettings) -> Unit,
    onDone: () -> Unit,
) {
    var agreed by remember { mutableStateOf(false) }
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

    Column(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        HorizontalPager(
            state = pagerState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
        ) { page ->
            when (page) {
                0 -> OnboardingTermsPage(agreed = agreed, onAgreedChange = { agreed = it })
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

        Column(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 16.dp),
        ) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                repeat(4) { index ->
                    Box(
                        Modifier
                            .padding(horizontal = 4.dp)
                            .size(if (index == currentPage) 8.dp else 6.dp)
                            .clip(CircleShape)
                            .background(
                                if (index == currentPage) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant
                                },
                            ),
                    )
                }
            }
            Button(
                onClick = {
                    if (isLastPage) {
                        onDone()
                    } else {
                        scope.launch { pagerState.animateScrollToPage(currentPage + 1) }
                    }
                },
                enabled = agreed,
                modifier = Modifier.fillMaxWidth().height(48.dp),
            ) {
                Text(
                    when {
                        !agreed -> "请先阅读并同意条款"
                        isLastPage -> "开始使用"
                        else -> "下一步"
                    },
                )
            }
        }
    }
}

@Composable
private fun OnboardingPageColumn(content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp),
        content = content,
    )
}

@Composable
private fun OnboardingTermsPage(agreed: Boolean, onAgreedChange: (Boolean) -> Unit) {
    OnboardingPageColumn {
        Spacer(Modifier.height(36.dp))
        Text("欢迎使用 Sona", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.SemiBold)
        Text(
            "简洁的本地优先音乐播放器",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 6.dp),
        )

        OnboardingSectionTitle("使用条款与隐私")
        Text(
            "Sona 仅在本机缓存你的设置与试听内容，不做行为追踪。继续使用即表示你阅读并同意" +
                "《使用条款》与《隐私政策》；你可以随时在“设置 · 关于”中查看全文。",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .padding(top = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Checkbox(checked = agreed, onCheckedChange = onAgreedChange)
            Text(
                "我已阅读并同意上述条款",
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(start = 4.dp),
            )
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun OnboardingAppearancePage(
    settings: SonaSettings,
    onUpdate: ((SonaSettings) -> SonaSettings) -> Unit,
    colorSources: List<ThemeColorSource>,
    activeColorSource: ThemeColorSource,
) {
    OnboardingPageColumn {
        Spacer(Modifier.height(36.dp))
        OnboardingSectionTitle("个性化外观")
        Text(
            "跟随系统、浅色或深色",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth().padding(top = 6.dp)) {
            ThemeMode.entries.forEachIndexed { index, mode ->
                SegmentedButton(
                    modifier = Modifier.weight(1f),
                    selected = settings.themeMode == mode,
                    onClick = { onUpdate { it.copy(themeMode = mode) } },
                    shape = SegmentedButtonDefaults.itemShape(index, ThemeMode.entries.size),
                    icon = {},
                    label = {
                        Text(
                            when (mode) {
                                ThemeMode.SYSTEM -> "系统"
                                ThemeMode.LIGHT -> "浅色"
                                ThemeMode.DARK -> "深色"
                            },
                            maxLines = 1,
                        )
                    },
                )
            }
        }
        Text(
            "主题色取色来源",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 10.dp),
        )
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth().padding(top = 6.dp)) {
            colorSources.forEachIndexed { index, source ->
                SegmentedButton(
                    modifier = Modifier.weight(1f),
                    selected = activeColorSource == source,
                    onClick = { onUpdate { it.copy(themeColorSource = source) } },
                    shape = SegmentedButtonDefaults.itemShape(index, colorSources.size),
                    icon = {},
                    label = { Text(source.label, maxLines = 1) },
                )
            }
        }
        Text(
            "圆角程度",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 10.dp),
        )
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth().padding(top = 6.dp)) {
            ShapeScale.entries.forEachIndexed { index, scale ->
                SegmentedButton(
                    modifier = Modifier.weight(1f),
                    selected = settings.shapeScale == scale,
                    onClick = { onUpdate { it.copy(shapeScale = scale) } },
                    shape = SegmentedButtonDefaults.itemShape(index, ShapeScale.entries.size),
                    icon = {},
                    label = { Text(scale.label, maxLines = 1) },
                )
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun OnboardingDefaultsPage(
    settings: SonaSettings,
    onUpdate: ((SonaSettings) -> SonaSettings) -> Unit,
) {
    OnboardingPageColumn {
        Spacer(Modifier.height(36.dp))
        OnboardingSectionTitle("默认项")
        OnboardingSwitchRow(
            title = "歌词翻译",
            subtitle = "播放页与通知栏显示译文",
            checked = settings.showTranslationLyrics,
            onCheckedChange = { enabled -> onUpdate { it.copy(showTranslationLyrics = enabled) } },
        )
        OnboardingSwitchRow(
            title = "歌词罗马音",
            subtitle = "显示原文注音",
            checked = settings.showRomanizedLyrics,
            onCheckedChange = { enabled -> onUpdate { it.copy(showRomanizedLyrics = enabled) } },
        )
        OnboardingSwitchRow(
            title = "通知栏歌词",
            subtitle = "锁屏与通知显示当前歌词",
            checked = settings.showNotificationLyrics,
            onCheckedChange = { enabled -> onUpdate { it.copy(showNotificationLyrics = enabled) } },
        )
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun OnboardingLoginPage() {
    OnboardingPageColumn {
        Spacer(Modifier.height(36.dp))
        OnboardingSectionTitle("登录（可选）")
        Text(
            "登录酷狗账号后可同步收藏、歌单与播放历史；离线缓存与本地功能无需登录，" +
                "之后随时可以在“我的”页面登录。",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun OnboardingSectionTitle(title: String) {
    Text(
        title,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Medium,
        modifier = Modifier.padding(top = 28.dp, bottom = 6.dp),
    )
}

@Composable
private fun OnboardingSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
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
