// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 lrm-com

package com.sona.music.ui.screens

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.sona.music.ui.components.SonaSlider
import com.sona.music.ui.components.SonaTopBar
import com.sona.music.data.SonaSettings
import com.sona.music.playback.SonaPlaybackService
import com.sona.music.ui.theme.GroupPosition
import com.sona.music.ui.theme.SonaUi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.roundToInt
import com.sona.music.ui.components.SonaTextButton

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CacheScreen(
    settings: SonaSettings,
    onUpdate: ((SonaSettings) -> SonaSettings) -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var usage by remember { mutableStateOf(CacheUsage()) }
    var pendingLimit by remember(settings.cacheLimitMb) { mutableStateOf(settings.cacheLimitMb.toFloat()) }

    LaunchedEffect(Unit) { usage = context.cacheUsage() }

    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).navigationBarsPadding()) {
        SonaTopBar(title = "缓存管理", onBack = onBack)
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Rounded.Storage, contentDescription = null)
            Text("已使用", style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(start = 16.dp).weight(1f))
            Text(formatBytes(usage.total), color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        // 四项缓存占用是同一块分段列表：组首/组末外侧大圆角、中间内侧小圆角，
        // 不再用分隔线 + 裸行，也不再一行一张独立卡片。
        CacheUsageRow(
            icon = Icons.Rounded.MusicNote,
            title = "音频",
            bytes = usage.audio,
            position = GroupPosition.FIRST,
            onClear = {
                SonaPlaybackService.clearAudioCache(context)
                scope.launch { usage = context.cacheUsage() }
            },
        )
        CacheUsageRow(
            icon = Icons.Rounded.Folder,
            title = "我的页面资料",
            bytes = usage.offline,
            position = GroupPosition.MIDDLE,
            onClear = {
                scope.launch {
                    context.clearOfflineContentFiles()
                    usage = context.cacheUsage()
                }
            },
        )
        CacheUsageRow(
            icon = Icons.Rounded.Image,
            title = "图片",
            bytes = usage.images,
            position = GroupPosition.MIDDLE,
            onClear = {
                scope.launch {
                    context.clearImageCacheFiles()
                    usage = context.cacheUsage()
                }
            },
        )
        CacheUsageRow(
            icon = Icons.Rounded.Folder,
            title = "临时文件",
            bytes = usage.other,
            position = GroupPosition.LAST,
            onClear = {
                scope.launch {
                    context.clearOtherCacheFiles()
                    usage = context.cacheUsage()
                }
            },
        )
        Column(
            Modifier
                .padding(horizontal = 16.dp)
                .padding(vertical = SonaUi.groupedItemGap * 4)
                .fillMaxWidth()
                .clip(SonaUi.groupedShape(GroupPosition.SINGLE))
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                .padding(horizontal = 14.dp, vertical = 12.dp),
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("缓存上限", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                Text("${pendingLimit.toInt()} MB", color = MaterialTheme.colorScheme.primary)
            }
            SonaSlider(
                value = pendingLimit,
                onValueChange = { value ->
                    val next = value.roundToInt().coerceIn(256, 8192)
                    pendingLimit = next.toFloat()
                    if (next != settings.cacheLimitMb) {
                        onUpdate { it.copy(cacheLimitMb = next) }
                    }
                },
                valueRange = 256f..8192f,
                steps = 30,
                modifier = Modifier.padding(vertical = 8.dp),
            )
            Text(
                "达到上限后由播放器回收较早的音频缓存；我的页面资料保存在本机，不会随临时缓存一起清理。",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun CacheUsageRow(
    icon: ImageVector,
    title: String,
    bytes: Long,
    position: GroupPosition,
    onClear: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = SonaUi.groupedItemGap / 2)
            .clip(SonaUi.groupedShape(position))
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .padding(start = 14.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(24.dp))
        Text(title, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(start = 16.dp).weight(1f))
        Text(formatBytes(bytes), color = MaterialTheme.colorScheme.onSurfaceVariant)
        SonaTextButton(onClick = onClear, enabled = bytes > 0L) {
            Icon(Icons.Rounded.DeleteOutline, contentDescription = "清除$title", modifier = Modifier.size(20.dp))
            Text("清除", modifier = Modifier.padding(start = 6.dp))
        }
    }
}

private data class CacheUsage(
    val audio: Long = 0L,
    val images: Long = 0L,
    val offline: Long = 0L,
    val other: Long = 0L,
) {
    val total: Long get() = audio + images + offline + other
}

private val imageCacheDirectoryNames = setOf("image_cache", "coil", "coil_cache")
private val imageExtensions = setOf("jpg", "jpeg", "png", "webp", "gif", "avif")

private suspend fun Context.cacheUsage(): CacheUsage = withContext(Dispatchers.IO) {
    var images = 0L
    var other = 0L
    cacheDir.walkTopDown().filter(File::isFile).forEach { file ->
        val relative = file.relativeTo(cacheDir).invariantSeparatorsPath
        val topDirectory = relative.substringBefore('/')
        when {
            topDirectory in imageCacheDirectoryNames || file.extension.lowercase() in imageExtensions -> images += file.length()
            else -> other += file.length()
        }
    }
    val audio = File(filesDir, "sona_audio").walkTopDown().filter(File::isFile).sumOf(File::length)
    val offline = File(noBackupFilesDir, "sona_content").walkTopDown().filter(File::isFile).sumOf(File::length)
    CacheUsage(audio = audio, images = images, offline = offline, other = other)
}

private suspend fun Context.clearImageCacheFiles() = withContext(Dispatchers.IO) {
    cacheDir.listFiles().orEmpty().forEach { file ->
        when {
            file.name in imageCacheDirectoryNames -> file.deleteRecursively()
            file.isFile && file.extension.lowercase() in imageExtensions -> file.delete()
        }
    }
}

private suspend fun Context.clearOtherCacheFiles() = withContext(Dispatchers.IO) {
    cacheDir.listFiles().orEmpty().forEach { file ->
        if (file.name !in imageCacheDirectoryNames && file.name !in setOf("sona_audio", "sona_content")) {
            if (file.isDirectory || file.extension.lowercase() !in imageExtensions) file.deleteRecursively()
        }
    }
}

private suspend fun Context.clearOfflineContentFiles() = withContext(Dispatchers.IO) {
    File(noBackupFilesDir, "sona_content").deleteRecursively()
}

private fun formatBytes(value: Long): String = when {
    value >= 1024L * 1024L * 1024L -> "%.2f GB".format(value / 1073741824.0)
    value >= 1024L * 1024L -> "%.1f MB".format(value / 1048576.0)
    value >= 1024L -> "%.1f KB".format(value / 1024.0)
    else -> "$value B"
}
