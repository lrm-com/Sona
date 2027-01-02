// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 lrm-com

package com.sona.music.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.sona.music.data.KugouDirectClient
import com.sona.music.data.KugouPlaylistImportTask
import kotlinx.coroutines.launch
import com.sona.music.ui.components.SonaTextButton

@Composable
fun PlaylistLinkImportDialog(
    client: KugouDirectClient,
    onDismiss: () -> Unit,
    onImported: () -> Unit,
) {
    var link by remember { mutableStateOf("") }
    var working by remember { mutableStateOf(false) }
    var progress by remember { mutableStateOf<KugouPlaylistImportTask?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var complete by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    AlertDialog(
        onDismissRequest = { if (!working) onDismiss() },
        title = { Text(if (complete) "导入完成" else "导入歌单链接") },
        text = {
            Column {
                if (!working && !complete) {
                    Text("粘贴外部歌单链接，酷狗将创建导入任务并匹配歌曲。")
                    Spacer(Modifier.height(12.dp))
                    OutlinedTextField(
                        value = link,
                        onValueChange = { link = it; error = null },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("歌单链接") },
                        singleLine = true,
                        isError = error != null,
                    )
                }
                if (working) {
                    val task = progress
                    Text(task?.let {
                        when {
                            it.playlistId.isNotBlank() -> "${it.name.ifBlank { "正在导入歌单" }} · 已导入 ${it.importedSongs} / ${it.totalSongs.coerceAtLeast(it.importedSongs)} 首"
                            it.totalSongs > 0 -> "正在匹配歌曲：${it.importedSongs} / ${it.totalSongs} 首"
                            else -> "已提交，正在读取歌单信息…"
                        }
                    } ?: "正在创建酷狗云端任务…")
                    Spacer(Modifier.height(12.dp))
                    LinearProgressIndicator(Modifier.fillMaxWidth())
                    Spacer(Modifier.height(8.dp))
                    Text("任务在酷狗云端处理；关闭应用不会取消任务。")
                }
                if (complete) {
                    val task = progress
                    Text("${task?.name?.ifBlank { "歌单" } ?: "歌单"}：成功导入 ${task?.importedSongs ?: 0} 首，未匹配 ${task?.missedSongs ?: 0} 首。")
                }
                error?.let { Spacer(Modifier.height(8.dp)); Text(it) }
            }
        },
        confirmButton = {
            SonaTextButton(
                enabled = !working && (complete || link.isNotBlank()),
                onClick = {
                    if (complete) {
                        onDismiss()
                    } else {
                        working = true
                        error = null
                        scope.launch {
                            runCatching { client.importPlaylistLink(link) { progress = it } }
                                .onSuccess { result -> progress = result; complete = true; onImported() }
                                .onFailure { error = it.message ?: "歌单导入失败" }
                            working = false
                        }
                    }
                },
            ) { Text(if (complete) "完成" else if (working) "导入中" else "开始导入") }
        },
        dismissButton = {
            SonaTextButton(enabled = !working, onClick = onDismiss) { Text(if (working) "处理中" else "取消") }
        },
    )
}
