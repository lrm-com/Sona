// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 lrm-com

package com.sona.music.ui.screens

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.verticalScroll
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.HighQuality
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.sona.music.ui.theme.SonaUi
import com.sona.music.data.AudioEffectMode
import com.sona.music.data.songArtistIdentities
import com.sona.music.data.SonaSettings
import com.sona.music.model.Song
import com.sona.music.model.SongArtist
import com.sona.music.playback.PlaybackAudioInfo
import com.sona.music.ui.components.ArtistAvatar
import com.sona.music.ui.components.AlbumArtwork
import com.sona.music.ui.components.softEdges
import com.sona.music.ui.theme.SonaMotion

@Composable
internal fun SongDetailPage(
    scrollState: ScrollState,
    song: Song,
    settings: SonaSettings,
    audioInfo: PlaybackAudioInfo?,
    accentScheme: androidx.compose.material3.ColorScheme,
    onUpdateSettings: ((SonaSettings) -> SonaSettings) -> Unit,
    onOpenEffectSettings: () -> Unit,
    onOpenQualitySettings: () -> Unit,
    onOpenArtist: () -> Unit,
    onOpenArtistIdentity: ((SongArtist) -> Unit)?,
    onOpenArtistName: (String) -> Unit,
    onOpenAlbum: () -> Unit,
    topInset: androidx.compose.ui.unit.Dp,
    bottomInset: androidx.compose.ui.unit.Dp,
) {
    val immersive = settings.immersivePlayer
    val artists = songArtistIdentities(song).ifEmpty { listOf(SongArtist(song.artistId, song.artist.ifBlank { "未知歌手" })) }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(top = topInset, bottom = bottomInset)
            .softEdges(top = if (scrollState.canScrollBackward) 20.dp else 0.dp,
                bottom = if (scrollState.canScrollForward) 28.dp else 0.dp)
            .verticalScroll(scrollState)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            FeatureTile(
                icon = Icons.Rounded.WbSunny,
                title = "保持亮屏",
                selected = settings.keepScreenOn,
                toggle = true,
                accentScheme = accentScheme,
                onClick = { onUpdateSettings { it.copy(keepScreenOn = !it.keepScreenOn) } },
                modifier = Modifier.weight(1f).fillMaxHeight(),
            )
            FeatureTile(
                icon = Icons.Rounded.Fullscreen,
                title = "沉浸模式",
                selected = immersive,
                toggle = true,
                accentScheme = accentScheme,
                onClick = { onUpdateSettings { it.copy(immersivePlayer = !immersive) } },
                modifier = Modifier.weight(1f).fillMaxHeight(),
            )
        }
        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            FeatureTile(
                icon = Icons.Rounded.GraphicEq,
                title = settings.audioEffect.label,
                selected = settings.audioEffect != AudioEffectMode.ORIGINAL,
                accentScheme = accentScheme,
                onClick = onOpenEffectSettings,
                modifier = Modifier.weight(1f).fillMaxHeight(),
            )
            FeatureTile(
                icon = Icons.Rounded.HighQuality,
                title = "音质 · ${settings.audioQuality.label}",
                onClick = onOpenQualitySettings,
                modifier = Modifier.weight(1f).fillMaxHeight(),
            )
        }
        DetailSection(title = "音频信息") {
            Row(
                modifier = Modifier.fillMaxWidth().clickable(onClick = onOpenQualitySettings),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        audioInfo?.label ?: "等待播放信息",
                        color = MaterialTheme.colorScheme.onSurface,
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(
                        audioInfo?.detail ?: "开始播放后显示码率、真实音质与格式",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
                Icon(Icons.Rounded.ChevronRight, contentDescription = "调整音质")
            }
        }
        DetailSection(title = "专辑") {
            Row(
                modifier = Modifier.fillMaxWidth().clickable(onClick = onOpenAlbum),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AlbumArtwork(
                    0xFF555158,
                    Modifier.size(SonaUi.listCoverSize),
                    iconScale = 0.46f,
                    artworkUrl = song.artworkUrl,
                    shape = SonaUi.coverShapeIn(SonaUi.listCoverSize),
                )
                Column(Modifier.weight(1f).padding(start = 12.dp)) {
                    Text(song.albumArtist.ifBlank { "专辑艺人未知" }, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        song.album.ifBlank { "未知专辑" },
                        color = MaterialTheme.colorScheme.onSurface,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (song.releaseDate.isNotBlank()) {
                        Text(
                            song.releaseDate,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.bodyMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Icon(Icons.Rounded.ChevronRight, contentDescription = "打开专辑")
            }
        }
        DetailSection(title = "艺术家") {
            artists.forEachIndexed { index, artist ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            if (onOpenArtistIdentity != null) onOpenArtistIdentity(artist)
                            else if (artists.size == 1) onOpenArtist() else onOpenArtistName(artist.name)
                        }
                        .padding(vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    ArtistAvatar(artist.artworkUrl, Modifier.size(48.dp))
                    Column(Modifier.weight(1f).padding(start = 12.dp)) {
                        Text(
                            if (artists.size > 1) "艺术家 ${index + 1}" else "歌曲艺人",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            artist.name,
                            color = MaterialTheme.colorScheme.onSurface,
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Icon(Icons.Rounded.ChevronRight, contentDescription = "打开艺术家")
                }
            }
        }
    }
}

internal fun featureTileColors(scheme: androidx.compose.material3.ColorScheme, selected: Boolean): Pair<Color, Color> =
    if (selected) scheme.primary to scheme.onPrimary else Color.White.copy(alpha = 0.09f) to Color.White

@Composable
private fun FeatureTile(
    icon: ImageVector,
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    toggle: Boolean = false,
    accentScheme: androidx.compose.material3.ColorScheme = MaterialTheme.colorScheme,
) {
    val highlight = accentScheme.primary
    val (targetColor, contentColor) = featureTileColors(accentScheme, selected)
    val tileColor by animateColorAsState(
        targetColor,
        animationSpec = tween(SonaUi.motionQuickMillis, easing = SonaMotion.standard), label = "featureTileColor",
    )
    Surface(
        onClick = onClick,
        modifier = modifier.heightIn(min = 72.dp).semantics {
            if (toggle) stateDescription = if (selected) "已开启" else "已关闭"
        },
        shape = SonaUi.cardShape,
        color = tileColor,
        contentColor = contentColor,
        tonalElevation = 0.dp,
        border = BorderStroke(1.dp, if (selected) highlight else Color.White.copy(alpha = 0.07f)),
    ) {
        Row(
            Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(24.dp))
            Text(title, modifier = Modifier.weight(1f), maxLines = 2, overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.bodyMedium, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium)
        }
    }
}

@Composable
private fun DetailSection(title: String, content: @Composable ColumnScope.() -> Unit) {
    Surface(
        color = Color.White.copy(alpha = 0.075f),
        contentColor = Color.White,
        shape = SonaUi.cardShape,
        tonalElevation = 0.dp,
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.05f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            content()
        }
    }
}
