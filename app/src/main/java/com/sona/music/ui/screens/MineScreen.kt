// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 lrm-com

package com.sona.music.ui.screens

import androidx.compose.material.icons.outlined.QueueMusic
import androidx.compose.material.icons.outlined.PlaylistAdd
import com.sona.music.ui.components.SonaButton
import com.sona.music.ui.components.SonaTextButton
import com.sona.music.ui.components.ListRowDivider
import com.sona.music.ui.components.SonaEmptyState
import com.sona.music.ui.components.SonaTopBar
import com.sona.music.ui.components.nameActions
import com.sona.music.ui.components.AccountProfileCard
import com.sona.music.ui.theme.SonaUi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.automirrored.rounded.Login
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.outlined.CardGiftcard
import androidx.compose.material3.Badge
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.compose.ui.layout.ContentScale
import coil.compose.AsyncImage
import com.sona.music.data.KugouAccount
import com.sona.music.data.KugouVipMembership
import com.sona.music.model.Playlist
import com.sona.music.model.PlaylistKind
import com.sona.music.ui.components.PlaylistArtwork
import com.sona.music.ui.components.SonaCircularProgressIndicator

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MineScreen(
    loggedIn: Boolean,
    account: KugouAccount?,
    playlists: List<Playlist>,
    historyCount: Int,
    isLoading: Boolean,
    loadError: String?,
    onLogin: () -> Unit,
    onLogout: () -> Unit,
    onClaimVip: () -> Unit,
    vipClaiming: Boolean,
    onBack: () -> Unit,
    onSettings: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenPlaylist: (Playlist) -> Unit,
    /**
     * 容器变换的**源侧**修饰符（`Modifier.sharedBounds`），由 SonaApp 在
     * SharedTransitionLayout 作用域内构造后传下来：点设置时整页从这枚图标长出来。
     */
    settingsSharedModifier: Modifier = Modifier,
) {
    var selectedPlaylistTab by rememberSaveable { mutableIntStateOf(0) }
    val specialPlaylists = playlists.filter {
        it.kind == PlaylistKind.LIKED || it.title == "我喜欢" || it.title.contains("默认收藏")
    }
        .sortedBy { if (it.title.contains("默认收藏")) 0 else 1 }
    val regularCreatedPlaylists = playlists.filter {
        it !in specialPlaylists && it.kind == PlaylistKind.CREATED
    }
    val collectedPlaylists = playlists.filter {
        it !in specialPlaylists && (it.kind == PlaylistKind.FAVORITE || it.kind == PlaylistKind.COLLECTED)
    }
    // 顶栏固定在列表之上（Column + weight），不再是列表的第一个 item。
    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        SonaTopBar(
            title = "我的",
            onBack = onBack,
            divider = false,
            actions = {
                // 刷新 / 导入歌单 moved to the bottom tools pill (PageToolsFab).
                androidx.compose.material3.IconButton(
                    onClick = onSettings,
                    modifier = settingsSharedModifier,
                ) {
                    Icon(Icons.Outlined.Settings, contentDescription = "设置")
                }
            },
        )
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(bottom = 20.dp),
        ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    if (!account?.avatarUrl.isNullOrBlank()) {
                        AsyncImage(
                            model = account?.avatarUrl,
                            contentDescription = "账号头像",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                    } else {
                        Icon(
                            if (loggedIn) Icons.Outlined.MusicNote else Icons.AutoMirrored.Rounded.Login,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(30.dp),
                        )
                    }
                }
                Column(Modifier.weight(1f).padding(start = 16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            if (loggedIn) account?.nickname ?: "酷狗用户" else "登录酷狗账号",
                            style = MaterialTheme.typography.titleLarge,
                            modifier = Modifier.weight(1f),
                        )
                        if (loggedIn) {
                            androidx.compose.material3.IconButton(onClick = onLogout) {
                                Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = "退出登录")
                            }
                        }
                    }
                    Text(
                        if (loggedIn) buildList {
                            add("ID ${account?.userId ?: 0}")
                            account?.level?.takeIf { it > 0 }?.let { add("Lv.$it") }
                            account?.vipLabel?.takeIf(String::isNotBlank)?.let(::add)
                        }.joinToString(" · ")
                        else "同步收藏、歌单与播放历史",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }
                if (!loggedIn) {
                    Spacer(Modifier.width(12.dp))
                    SonaButton(text = "登录", onClick = onLogin)
                }
            }
            account?.signature?.takeIf(String::isNotBlank)?.let { signature ->
                Text(
                    signature,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                )
            }
        }
        if (loggedIn) item { AccountProfileCard(account) }
        item { Spacer(Modifier.height(8.dp)) }
        if (loggedIn) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                    shape = SonaUi.cardShape,
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainer,
                    ),
                ) {
                    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("会员状态", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                            // 领取 VIP 是次级动作：用文字按钮档（48dp），不再是 56dp 主行动按钮。
                            SonaTextButton(
                                onClick = onClaimVip,
                                enabled = !vipClaiming,
                            ) {
                                Icon(
                                    Icons.Outlined.CardGiftcard,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Text(if (vipClaiming) "领取中" else "领取今日 VIP")
                            }
                        }
                        VipStatusRow(account?.tvip ?: KugouVipMembership("tvip", "畅听会员"))
                        HorizontalDivider(
                            Modifier.padding(start = 34.dp),
                            color = MaterialTheme.colorScheme.outlineVariant,
                        )
                        VipStatusRow(account?.svip ?: KugouVipMembership("svip", "概念会员"))
                    }
                }
            }
        }
        if (loggedIn) item {
            // 无容器：透明底 + 分隔线。历史/歌单都是"一行内容"，不是卡片。
            Column {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = SonaUi.listGutter)
                    .nameActions("播放历史") { onOpenHistory() }
                    .padding(horizontal = SonaUi.rowInset, vertical = SonaUi.listRowVertical),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier.size(SonaUi.listCoverSize)
                        .clip(SonaUi.coverShapeIn(SonaUi.listCoverSize))
                        .background(MaterialTheme.colorScheme.secondaryContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        Icons.Outlined.History,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.size(28.dp),
                    )
                }
                Column(Modifier.weight(1f).padding(horizontal = SonaUi.listTextGap)) {
                    Text("播放历史", style = MaterialTheme.typography.titleMedium)
                    Text(
                        if (historyCount > 0) "$historyCount 首" else "暂无记录",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Icon(Icons.Outlined.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.outline)
            }
                // 分隔线对齐标题起点：外壳 4 + 行内 12 + 封面 56 + 间距 12 = 84dp。
                ListRowDivider(84.dp)
            }
        }
        item {
            TabRow(
                selectedTabIndex = selectedPlaylistTab,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                containerColor = MaterialTheme.colorScheme.background,
            ) {
                Tab(
                    selected = selectedPlaylistTab == 0,
                    onClick = { selectedPlaylistTab = 0 },
                    text = { Text("自建歌单") },
                )
                Tab(
                    selected = selectedPlaylistTab == 1,
                    onClick = { selectedPlaylistTab = 1 },
                    text = { Text("收藏歌单") },
                )
            }
        }
        if (isLoading) {
            item {
                Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                    SonaCircularProgressIndicator()
                }
            }
        } else if (loggedIn && playlists.isEmpty()) {
            item {
                SonaEmptyState(
                    title = loadError ?: "这个账号还没有歌单",
                    subtitle = "在酷狗里创建或收藏的歌单会同步到这里",
                    icon = Icons.Outlined.QueueMusic,
                    compact = true,
                )
            }
        }
        if (selectedPlaylistTab == 0) {
            items(specialPlaylists.size) { index ->
                PlaylistRow(specialPlaylists[index], onOpenPlaylist)
            }
            items(regularCreatedPlaylists.size) { index ->
                PlaylistRow(regularCreatedPlaylists[index], onOpenPlaylist)
            }
            if (!isLoading && specialPlaylists.isEmpty() && regularCreatedPlaylists.isEmpty()) item {
                EmptyPlaylistTab("暂无自建歌单")
            }
        } else {
            items(collectedPlaylists.size) { index ->
                PlaylistRow(collectedPlaylists[index], onOpenPlaylist)
            }
            if (!isLoading && collectedPlaylists.isEmpty()) item {
                EmptyPlaylistTab("暂无收藏歌单")
            }
        }
        }
    }
}

@Composable
private fun EmptyPlaylistTab(message: String) {
    SonaEmptyState(
        title = message,
        subtitle = "新建歌单后可以在这里管理",
        icon = Icons.Outlined.PlaylistAdd,
        compact = true,
    )
}

@Composable
private fun PlaylistRow(
    playlist: Playlist,
    onOpenPlaylist: (Playlist) -> Unit,
) {
    // 无容器行：透明底 + 缩进分隔线，封面保留自身圆角。
    Column {
    Row(
        modifier = Modifier.fillMaxWidth()
            .padding(horizontal = SonaUi.listGutter)
            .nameActions(playlist.title) { onOpenPlaylist(playlist) }
            .padding(horizontal = SonaUi.rowInset, vertical = SonaUi.listRowVertical),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PlaylistArtwork(
            playlist,
            Modifier.size(SonaUi.listCoverSize),
            shape = SonaUi.coverShapeIn(SonaUi.listCoverSize),
        )
        Column(Modifier.weight(1f).padding(horizontal = SonaUi.listTextGap)) {
            Text(playlist.title, style = MaterialTheme.typography.titleMedium)
            Text(
                when (playlist.kind) {
                    PlaylistKind.LIKED -> "自建歌单 · ${playlist.songCount} 首"
                    PlaylistKind.CREATED -> "自建歌单 · ${playlist.songCount} 首"
                    PlaylistKind.FAVORITE -> "收藏歌单 · ${playlist.songCount} 首"
                    PlaylistKind.COLLECTED -> "收藏歌单 · ${playlist.songCount} 首"
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Icon(Icons.Outlined.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.outline)
    }
        ListRowDivider(84.dp)
    }
}

@Composable
private fun VipStatusRow(vip: KugouVipMembership) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            Icons.Outlined.CardGiftcard,
            contentDescription = null,
            tint = if (vip.active) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
            modifier = Modifier.size(22.dp),
        )
        Column(Modifier.weight(1f).padding(start = 12.dp)) {
            Text(vip.displayName, style = MaterialTheme.typography.titleMedium)
            Text(
                if (vip.active) "到期时间 ${formatVipTime(vip.endTime)}" else "未领取",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (vip.active) {
            Badge(
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            ) {
                Text("已生效")
            }
        } else {
            Badge(
                containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            ) {
                Text("未开通")
            }
        }
    }
}

private fun formatVipTime(value: String): String {
    if (value.isBlank()) return "--"
    return runCatching {
        val instant = value.toLongOrNull()?.let { raw ->
            java.time.Instant.ofEpochMilli(if (raw < 10_000_000_000L) raw * 1000 else raw)
        } ?: java.time.Instant.parse(value)
        java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")
            .withZone(java.time.ZoneId.systemDefault())
            .format(instant)
    }.getOrElse { value }
}
