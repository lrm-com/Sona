// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 lrm-com

package com.sona.music.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.sona.music.BuildConfig
import com.sona.music.R
import com.sona.music.ui.components.SonaTopBar
import com.sona.music.ui.theme.GroupPosition
import com.sona.music.ui.theme.SonaUi
import com.sona.music.ui.components.SonaTextButton

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AboutScreen(onBack: () -> Unit) {
    val uriHandler = LocalUriHandler.current
    var legalDocument by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf<String?>(null) }
    // 开源许可作为关于页的子页面，返回键回到关于页而不直接退出。
    var showLicenses by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
    if (showLicenses) {
        LicensesScreen(onBack = { showLicenses = false })
        return
    }
    if (legalDocument != null) LegalDocumentDialog(
        title = if (legalDocument == "terms") "用户协议" else "隐私政策",
        content = if (legalDocument == "terms") USER_AGREEMENT else PRIVACY_POLICY,
        onDismiss = { legalDocument = null },
    )
    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).navigationBarsPadding()) {
        SonaTopBar(title = "关于 Sona", onBack = onBack)
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = SonaUi.groupedShape(GroupPosition.SINGLE),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
            ) {
                Column(
                    Modifier.fillMaxWidth().padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Image(
                        painter = painterResource(R.drawable.ic_sona_brand),
                        contentDescription = "Sona 标志",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.size(104.dp).clip(SonaUi.groupedShape(GroupPosition.SINGLE)),
                    )
                    Text("Sona", style = MaterialTheme.typography.headlineMedium)
                    Text("听见热爱", style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        shape = RoundedCornerShape(percent = 50),
                    ) {
                        Text(
                            "版本 ${BuildConfig.VERSION_NAME} · ${BuildConfig.VERSION_CODE}",
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                        )
                    }
                }
            }

            Text("项目与反馈", style = MaterialTheme.typography.titleMedium)
            AboutLinkCard(
                icon = Icons.Rounded.Code,
                title = "查看项目",
                subtitle = "查看源代码与版本更新",
                onClick = { uriHandler.openUri("https://github.com/lrm-com/Sona") },
            )
            AboutLinkCard(
                icon = Icons.Rounded.FavoriteBorder,
                title = "问题反馈",
                subtitle = "报告错误或提出建议",
                onClick = { uriHandler.openUri("https://github.com/lrm-com/Sona/issues") },
            )

            SonaTextButton(onClick = { legalDocument = "terms" }) { Text("用户协议") }
            SonaTextButton(onClick = { legalDocument = "privacy" }) { Text("隐私政策") }
            Text("关于应用", style = MaterialTheme.typography.titleMedium)
            Text("个人开发者 · lrm-com@outlook.com · GPL-3.0-or-later", style = MaterialTheme.typography.bodyMedium)
            Text(
                "Sona 是独立开发的第三方酷狗音乐概念客户端，与酷狗音乐没有官方关联或授权关系。你可以发现每日推荐与私人电台、管理喜欢和收藏的歌单，并在播放时查看逐字歌词、译文与音译。",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                "支持播放队列、播放历史、歌单导入与批量整理；桌面歌词和通知歌词让音乐在切换应用时也能继续陪伴。部分在线内容与服务依赖酷狗音乐接口及网络连接。",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Text("开源许可", style = MaterialTheme.typography.titleMedium)
            Card(
                onClick = { showLicenses = true },
                shape = SonaUi.groupedShape(GroupPosition.SINGLE),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
            ) {
                Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text("开源许可与第三方声明", style = MaterialTheme.typography.bodyLarge)
                        Text(
                            "GPL-3.0-or-later · 依赖均为 Apache-2.0 · 可查看完整正文",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
            Text("© ${java.time.Year.now().value} Sona", style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.align(Alignment.CenterHorizontally).padding(bottom = 16.dp))
        }
    }
}

@Composable
private fun AboutLinkCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
) {
    Card(
        onClick = onClick,
        shape = SonaUi.groupedShape(GroupPosition.SINGLE),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    ) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(subtitle, style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Icon(Icons.Rounded.OpenInNew, contentDescription = "打开链接", tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
