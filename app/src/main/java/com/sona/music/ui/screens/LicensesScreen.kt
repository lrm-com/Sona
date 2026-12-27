// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 lrm-com

package com.sona.music.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.sona.music.R
import com.sona.music.ui.components.SonaTopBar
import com.sona.music.ui.theme.GroupPosition
import com.sona.music.ui.theme.SonaUi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * 开源许可页（GPL-3.0 §6 / Apache-2.0 §4 的可视化落地）。
 *
 * 应用内必须能翻到：本应用的许可、每个随包分发的第三方组件及其许可证、以及许可正文。
 * 正文来自 `res/raw`，与仓库根目录的 `LICENSE` / `THIRD_PARTY_NOTICES.md` 同源。
 */
private data class LicenseEntry(val name: String, val detail: String, val license: String)

private data class LicenseSection(
    val title: String,
    val entries: List<LicenseEntry>,
)

private val licenseSections = listOf(
    LicenseSection(
        "本应用",
        listOf(
            LicenseEntry("Sona", "com.sona.music · 独立第三方酷狗音乐客户端", "GPL-3.0-or-later"),
        ),
    ),
    LicenseSection(
        "第三方库",
        listOf(
            LicenseEntry("AndroidX Core", "androidx.core:core-ktx 1.15.0", "Apache-2.0"),
            LicenseEntry("AndroidX Security Crypto", "androidx.security:security-crypto 1.1.0", "Apache-2.0"),
            LicenseEntry("Activity Compose", "androidx.activity:activity-compose 1.9.3", "Apache-2.0"),
            LicenseEntry("Lifecycle", "lifecycle-runtime-compose 2.8.7", "Apache-2.0"),
            LicenseEntry("Palette", "androidx.palette:palette-ktx 1.0.0", "Apache-2.0"),
            LicenseEntry("Compose UI", "ui / foundation / ui-tooling-preview 1.7.6", "Apache-2.0"),
            LicenseEntry("Compose Material 3", "material3 1.4.0-alpha17", "Apache-2.0"),
            LicenseEntry("Material Icons", "material-icons-extended 1.7.6", "Apache-2.0"),
            LicenseEntry("Media3", "exoplayer / session / common / ui 1.5.1", "Apache-2.0"),
            LicenseEntry("OkHttp", "com.squareup.okhttp3:okhttp 4.12.0", "Apache-2.0"),
            LicenseEntry("ZXing Core", "com.google.zxing:core 3.5.3", "Apache-2.0"),
            LicenseEntry("Coil", "io.coil-kt:coil-compose 2.7.0", "Apache-2.0"),
            LicenseEntry("Kotlin Coroutines", "kotlinx-coroutines-android 1.8.1", "Apache-2.0"),
            LicenseEntry("Kotlin", "Kotlin 标准库与编译器运行时", "Apache-2.0"),
        ),
    ),
    LicenseSection(
        "内嵌源码",
        listOf(
            LicenseEntry(
                "Material Color Utilities",
                "CAM16 / HCT / TonalPalette 的 Java 子集，pin dd62982",
                "Apache-2.0",
            ),
        ),
    ),
    LicenseSection(
        "仅作协议参考（未复制代码、未随包分发）",
        listOf(
            LicenseEntry("EchoMusic", "KuGou 路由契约与 KuGouMusicApi 子模块版本", "GPL-3.0"),
            LicenseEntry("KuGouMusicApi", "服务端路由、参数与响应结构", "MIT"),
        ),
    ),
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun LicensesScreen(onBack: () -> Unit) {
    var document by remember { mutableStateOf<LicenseDocument?>(null) }
    val current = document
    if (current != null) {
        LicenseTextViewer(
            title = current.title,
            resId = current.resId,
            onBack = { document = null },
        )
        return
    }
    Column(
        Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).navigationBarsPadding(),
    ) {
        SonaTopBar(title = "开源许可", onBack = onBack, divider = true)
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(SonaUi.groupedRowGap),
        ) {
            item {
                LicenseRow(
                    title = "GPL-3.0 许可正文",
                    subtitle = "本应用以 GPL-3.0-or-later 发布；这是随附的完整条文",
                    leadingIcon = true,
                    position = GroupPosition.SINGLE,
                    onClick = { document = LicenseDocument.fromRaw("GNU General Public License v3.0", R.raw.license_gpl_3) },
                    modifier = Modifier.padding(horizontal = SonaUi.pageGutter, vertical = 4.dp),
                )
            }
            licenseSections.forEach { section ->
                item {
                    Text(
                        section.title,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(
                            start = SonaUi.pageGutter + 4.dp,
                            end = SonaUi.pageGutter,
                            top = 16.dp,
                            bottom = 6.dp,
                        ),
                    )
                }
                items(section.entries.size) { index ->
                    val entry = section.entries[index]
                    LicenseRow(
                        title = entry.name,
                        subtitle = "${entry.detail} · ${entry.license}",
                        leadingIcon = false,
                        position = GroupPosition.of(index, section.entries.size),
                        onClick = null,
                        modifier = Modifier.padding(horizontal = SonaUi.pageGutter),
                    )
                }
            }
            item {
                LicenseRow(
                    title = "完整第三方声明",
                    subtitle = "含依赖清单、版权声明与 Apache-2.0 提示",
                    leadingIcon = true,
                    position = GroupPosition.SINGLE,
                    onClick = { document = LicenseDocument.fromRaw("第三方声明", R.raw.third_party_notices) },
                    modifier = Modifier.padding(horizontal = SonaUi.pageGutter, vertical = 8.dp),
                )
            }
            item {
                Text(
                    "各组件版权归其作者所有。音频、封面、歌词与商标属于各自权利人，本应用不授予其任何权利。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(
                        start = SonaUi.pageGutter + 4.dp,
                        end = SonaUi.pageGutter + 4.dp,
                        top = 12.dp,
                    ),
                )
            }
        }
    }
}

private class LicenseDocument(val title: String, val resId: Int) {
    companion object {
        fun fromRaw(title: String, resId: Int) = LicenseDocument(title, resId)
    }
}

/**
 * 正文按块渲染：GPL 全文 36KB，塞进一个 Text 会明显卡顿，
 * 这里切成固定长度的块交给 LazyColumn 惰性加载。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LicenseTextViewer(title: String, resId: Int, onBack: () -> Unit) {
    val context = LocalContext.current
    val text by produceState<String?>(initialValue = null, resId) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                context.resources.openRawResource(resId).bufferedReader().use { it.readText() }
            }.getOrDefault("无法读取许可正文。")
        }
    }
    Column(
        Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).navigationBarsPadding(),
    ) {
        SonaTopBar(title = title, onBack = onBack, divider = true)
        val content = text
        if (content == null) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        } else {
            SelectionContainer {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = SonaUi.pageGutter,
                        end = SonaUi.pageGutter,
                        bottom = 32.dp,
                    ),
                ) {
                    items(content.chunked(1600)) { chunk ->
                        Text(
                            chunk,
                            style = MaterialTheme.typography.bodySmall,
                            fontFamily = FontFamily.Monospace,
                            modifier = Modifier.padding(vertical = 4.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LicenseRow(
    title: String,
    subtitle: String,
    leadingIcon: Boolean,
    position: GroupPosition,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = SonaUi.groupedShape(position, minHeight = 56.dp),
        modifier = modifier.fillMaxWidth(),
    ) {
        ListItem(
            headlineContent = { Text(title, style = MaterialTheme.typography.bodyLarge) },
            supportingContent = {
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            },
            leadingContent = if (leadingIcon) {
                { Icon(Icons.Rounded.Description, contentDescription = null) }
            } else null,
            trailingContent = if (onClick != null) {
                { Icon(Icons.Rounded.ChevronRight, contentDescription = null) }
            } else null,
            colors = ListItemDefaults.colors(containerColor = androidx.compose.ui.graphics.Color.Transparent),
            modifier = if (onClick == null) Modifier else Modifier.clickable(onClick = onClick),
        )
    }
}
