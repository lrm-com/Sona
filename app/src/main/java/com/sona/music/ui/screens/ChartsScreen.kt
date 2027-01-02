// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 lrm-com

package com.sona.music.ui.screens

import androidx.compose.material3.FilledTonalButton
import com.sona.music.ui.components.SonaButton
import com.sona.music.ui.components.SonaEmptyState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Leaderboard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.sona.music.ui.components.SonaTopBar
import com.sona.music.data.KugouRank
import com.sona.music.ui.components.SonaCircularProgressIndicator
import com.sona.music.ui.theme.SonaUi

/** 排行榜入口页：酷狗官方榜单列表（飙升榜/TOP500/…）。 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChartsScreen(
    ranks: List<KugouRank>,
    isLoading: Boolean,
    error: String?,
    onBack: () -> Unit,
    onRefresh: () -> Unit,
    onOpenChart: (KugouRank) -> Unit,
) {
    // 顶栏固定在列表之上（Column + weight），不再是列表的第一个 item：
    // 否则列表一滚动就钻进状态栏下面，标题与状态栏的衔接也无从统一。
    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        SonaTopBar(
            title = "排行榜",
            onBack = onBack,
            divider = false,
        )
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(bottom = 20.dp),
        ) {
        when {
            isLoading && ranks.isEmpty() -> item {
                Box(Modifier.fillMaxWidth().padding(40.dp), contentAlignment = Alignment.Center) {
                    SonaCircularProgressIndicator()
                }
            }
            ranks.isEmpty() -> item {
                SonaEmptyState(
                    title = error ?: "榜单加载失败",
                    subtitle = "网络或服务可能暂时不可用",
                    icon = Icons.Rounded.Leaderboard,
                    actions = { SonaButton(text = "重试", onClick = onRefresh, tonal = true) },
                )
            }
            else -> items(ranks, key = { it.rankId }) { rank ->
                ChartRow(rank = rank, onClick = { onOpenChart(rank) })
            }
        }
        }
    }
}

@Composable
private fun ChartRow(rank: KugouRank, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = SonaUi.listContentInset, vertical = SonaUi.listRowVertical),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (rank.coverUrl != null) {
            AsyncImage(
                model = rank.coverUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(SonaUi.listCoverSize)
                    .clip(SonaUi.coverShapeIn(SonaUi.listCoverSize))
                    .background(MaterialTheme.colorScheme.surfaceVariant),
            )
        } else {
            Box(
                modifier = Modifier
                    .size(SonaUi.listCoverSize)
                    .clip(SonaUi.coverShapeIn(SonaUi.listCoverSize))
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.Rounded.Leaderboard,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(28.dp),
                )
            }
        }
        Column(
            Modifier
                .weight(1f)
                .padding(start = 12.dp, end = 8.dp),
        ) {
            Text(
                rank.name,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            val subtitle = listOf(rank.updateFrequency, rank.intro.take(28))
                .filter(String::isNotBlank)
                .joinToString(" · ")
            if (subtitle.isNotBlank()) {
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Icon(
            Icons.Rounded.ChevronRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
