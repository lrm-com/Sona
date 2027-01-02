// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 lrm-com

package com.sona.music.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.sona.music.ui.theme.SonaUi
import com.sona.music.data.KugouAccount
import com.sona.music.data.accountAge
import com.sona.music.data.listeningDuration

@Composable
internal fun AccountProfileCard(account: KugouAccount?) {
    var expanded by rememberSaveable(account?.userId) { mutableStateOf(false) }
    val profile = account?.profile
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
        Row(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
            listOf("等级" to ((profile?.level ?: account?.level?.takeIf { it > 0 })?.let { "Lv.$it" } ?: "—"),
                "关注" to (profile?.following?.toString() ?: "—"), "粉丝" to (profile?.fans?.toString() ?: "—"),
                "访客" to (profile?.visitors?.toString() ?: "—")).forEach { (label, value) ->
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(value, style = MaterialTheme.typography.titleMedium)
                    Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOfNotNull(account?.tvip, account?.svip).filter { it.active }.forEach { vip ->
                Surface(color = MaterialTheme.colorScheme.secondaryContainer, shape = MaterialTheme.shapes.small) {
                    Text(vip.displayName, style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                }
            }
        }
        Card(Modifier.fillMaxWidth().padding(top = 8.dp), shape = SonaUi.cardShape, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
            SonaTextButton(onClick = { expanded = !expanded }, modifier = Modifier.fillMaxWidth()) {
                Text("账号档案", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                Icon(if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    if (expanded) "收起账号档案" else "展开账号档案")
            }
            if (expanded) Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                val rows = listOf(
                    "用户 ID" to (account?.userId?.toString() ?: "未提供"),
                    "性别" to when (profile?.gender) { 0 -> "女"; 1 -> "男"; 2 -> "保密"; else -> "未提供" },
                    "乐龄" to accountAge(profile?.registeredAt),
                    "累计听歌" to listeningDuration(profile?.listeningSeconds),
                    "所在地区" to listOfNotNull(profile?.province, profile?.city).filter { it.isNotBlank() }.distinct().joinToString(" · ").ifBlank { "未提供" },
                )
                rows.forEach { (label, value) ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(label, Modifier.weight(0.36f), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(value, Modifier.weight(0.64f), style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }
    }
}
