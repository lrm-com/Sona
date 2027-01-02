// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 lrm-com

package com.sona.music.ui.components

import androidx.compose.foundation.Image
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.LocalIndication
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.platform.testTag
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Pause
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sona.music.playback.SonaPlaybackService
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Checkbox
import com.sona.music.ui.state.LocalSongSelection
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.LocalContentColor
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.layout.ContentScale
import coil.compose.AsyncImage
import com.sona.music.ui.theme.GroupPosition
import com.sona.music.ui.theme.LocalGroupRowInset
import com.sona.music.ui.theme.SonaUi
import com.sona.music.model.Playlist
import com.sona.music.model.PlaylistKind
import com.sona.music.model.Song

// getter（非一次性 val）：封面圆角要跟着圆角程度 dial 走，缓存会留旧值。
internal val AlbumArtworkShape: RoundedCornerShape get() = SonaUi.artworkShape

@Composable
fun AlbumArtwork(
    accent: Long,
    modifier: Modifier = Modifier,
    iconScale: Float = 0.42f,
    artworkUrl: String? = null,
    // 传 false 时不裁圆角，交给外层形状统一裁，
    // 避免两层 clip 叠出锯齿/错位。
    clipCorners: Boolean = true,
    /**
     * 封面圆角。
     *
     * 默认是 [AlbumArtworkShape]（百分比 12%），只适合**大图**（详情页 140dp+ 头图）；
     * 列表行这种 56dp 的小封面必须传 [SonaUi.coverShapeIn]（固定 12dp 并按边长夹紧），
     * 否则 56dp × 12% = 6.7dp，与另一处 12dp 的同一张封面圆角对不上 ——
     * 这是"同一张封面在列表里圆角不一样"的根因（第五轮修正）。
     */
    shape: Shape = AlbumArtworkShape,
) {
    Box(
        modifier = modifier
            .then(if (clipCorners) Modifier.clip(shape) else Modifier)
            .background(Color(accent)),
        contentAlignment = Alignment.Center,
    ) {
        if (!artworkUrl.isNullOrBlank()) {
            AsyncImage(
                model = artworkUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxWidth(iconScale)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.MusicNote,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.9f),
                    modifier = Modifier.padding(12.dp),
                )
            }
        }
    }
}

@Composable
fun PlaylistArtwork(
    playlist: Playlist,
    modifier: Modifier = Modifier,
    clipCorners: Boolean = true,
    /** 封面圆角，语义同 [AlbumArtwork.shape]；列表行务必传 [SonaUi.coverShapeIn]。 */
    shape: Shape = AlbumArtworkShape,
) {
    val isDefaultFavorite = playlist.title.contains("默认收藏")
    val isLiked = playlist.kind == PlaylistKind.LIKED || playlist.title == "我喜欢"
    if (!isDefaultFavorite && !isLiked) {
        AlbumArtwork(
            playlist.accent,
            modifier,
            artworkUrl = playlist.artworkUrl,
            clipCorners = clipCorners,
            shape = shape,
        )
        return
    }
    val background = if (isDefaultFavorite) {
        MaterialTheme.colorScheme.tertiaryContainer
    } else {
        MaterialTheme.colorScheme.errorContainer
    }
    val foreground = if (isDefaultFavorite) {
        MaterialTheme.colorScheme.onTertiaryContainer
    } else {
        MaterialTheme.colorScheme.onErrorContainer
    }
    Box(
        modifier = modifier
            .then(if (clipCorners) Modifier.clip(shape) else Modifier)
            .background(background),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = if (isDefaultFavorite) Icons.Rounded.Star else Icons.Rounded.Favorite,
            contentDescription = null,
            tint = foreground,
            modifier = Modifier.fillMaxSize(0.52f),
        )
    }
}

/** 详情页大图分辨率：酷狗模板默认 `{size}` → 400px，全屏拉伸会明显发糊。 */
private const val DetailArtworkSize = 1080

/** 只替换 URL 里的尺寸分段（`/400/`），避免误伤日期之类的数字路径。 */
private val ArtworkSizeSegment = Regex("(?<=/)(?:240|400|500|750|1000)(?=/)")

/** 详情页/播放页大图 URL：把酷狗模板的尺寸段换成高清值，避免拉伸发糊。 */
fun detailArtworkUrl(url: String?): String? = url?.replace(ArtworkSizeSegment, DetailArtworkSize.toString())

/**
 * One continuous cover coordinate space. Both image layers occupy exactly the same bounds;
 * an offscreen alpha mask fades the sharp image into real CPU blur, then into the page color.
 * No API-level branch, independently cropped lower image, or fixed-height image cut-off.
 * Must be hosted in [DetailArtworkTheme].
 */
@Composable
fun ImmersiveCoverHeader(
    fallbackIcon: ImageVector = Icons.Rounded.MusicNote,
    modifier: Modifier = Modifier,
    listState: LazyListState? = null,
    collapseProgress: Float? = null,
    headerHeight: androidx.compose.ui.unit.Dp = 440.dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    val artwork = LocalDetailArtwork.current
    val background = MaterialTheme.colorScheme.background
    val collapse = collapseProgress ?: if (listState != null) rememberDetailCollapse(listState) else 0f
    val outRatio = (collapse * 2f).coerceIn(0f, 1f)
    Box(
        modifier.fillMaxWidth().height(headerHeight).clip(RectangleShape)
            .background(background)
            // Auxio-style whole-header fade: the cover, scrims and info row recede together
            // while SharedDetailHeaderLayout pushes the list up underneath. Fading only the
            // info column (previous behavior) left the artwork pinned behind the chrome.
            .graphicsLayer {
                alpha = 1f - outRatio
                scaleX = 1f - 0.08f * outRatio
                scaleY = 1f - 0.08f * outRatio
            },
    ) {
        artwork.blurred?.let { bitmap ->
            Image(
                bitmap = bitmap.asImageBitmap(), contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize(),
            )
        }
        artwork.image?.let { bitmap ->
            Image(
                bitmap = bitmap.asImageBitmap(), contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize()
                    .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                    .drawWithContent {
                        drawContent()
                        drawRect(
                            brush = Brush.verticalGradient(
                                0f to Color.White,
                                0.58f to Color.White,
                                0.92f to Color.Transparent,
                                1f to Color.Transparent,
                            ),
                            blendMode = BlendMode.DstIn,
                        )
                    },
            )
        } ?: Icon(
            imageVector = fallbackIcon, contentDescription = null,
            tint = Color.White.copy(alpha = 0.18f),
            modifier = Modifier.size(140.dp).align(Alignment.Center),
        )
        // Only the aligned image is visible above; the final row is exactly the page background.
        Box(Modifier.matchParentSize().background(Brush.verticalGradient(
            0f to Color.Transparent,
            0.50f to Color.Transparent,
            0.76f to background.copy(alpha = 0.48f),
            0.96f to background,
            1f to background,
        )))
        Box(Modifier.matchParentSize().background(Brush.verticalGradient(
            0f to Color.Black.copy(alpha = 0.20f),
            0.24f to Color.Transparent,
            1f to Color.Transparent,
        )))
        Column(
            modifier = Modifier.fillMaxWidth().align(Alignment.BottomCenter)
                .padding(start = 20.dp, end = 20.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            content = content,
        )
    }
}

@Composable
fun SectionHeader(title: String, action: String? = null, onAction: (() -> Unit)? = null) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = SonaUi.pageGutter, vertical = SonaUi.sectionGap),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(title, style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
        if (action != null && onAction != null) {
            Text(
                text = action,
                color = MaterialTheme.colorScheme.primary,
                style = MaterialTheme.typography.labelLarge,
                modifier = Modifier.clickable(onClick = onAction).padding(6.dp),
            )
        }
    }
}

/** 详情页歌曲列表的列宽约定，行与粘性列头共用以保证对齐。 */
object SongRowColumns {
    val IndexWidth = 32.dp

    /** 行内封面边长；与所有列表行共用 [SonaUi.listCoverSize]（第五轮统一 56dp）。 */
    val CoverSize = SonaUi.listCoverSize
    val DurationWidth = 44.dp
    val ActionsWidth = 48.dp
}

@Composable
fun SongRow(
    song: Song,
    onClick: () -> Unit,
    showIndex: Int? = null,
    onMore: (() -> Unit)? = null,
    showAlbumColumn: Boolean = false,
    showDuration: Boolean = false,
    showAlbumSubtitle: Boolean = true,
    // Auxio 同款：圆角方形封面 + 标题/歌手两行，无序号、无专辑/时长列（首页除外）。
    auxio: Boolean = false,
    // 在分组列表里的位置：决定本行四角取外圈大圆角还是内圈小圆角。
    rowPosition: GroupPosition = GroupPosition.SINGLE,
    numberInsteadOfArtwork: Boolean = false,
) {
    val timelineId by SonaPlaybackService.timelineSongId.collectAsStateWithLifecycle()
    val playing by SonaPlaybackService.isPlaying.collectAsStateWithLifecycle()
    val isCurrent = timelineId != null && timelineId == song.id
    val selection = LocalSongSelection.current?.state
    val selecting = selection?.active == true
    val isSelected = selecting && selection?.contains(song) == true
    val selectionAction = selection?.takeIf { it.active }?.let { state ->
        CustomAccessibilityAction("切换${song.title}的选择状态") {
            state.toggle(song)
            true
        }
    }
    val subtitleAlbum = !auxio && (showAlbumColumn || showAlbumSubtitle)
    // 徽标的形状跟随播放/选中状态做一次有机形变（不是硬切圆圈）。
    // 这里刻意不查 rememberPlayerMotionEnabled()：那是每个列表行挂一个 lifecycle
    // observer，一屏二十行不划算；徽标只是一次 200ms 左右的单发弹簧，不是循环动画。
    val badgeSpec: AnimationSpec<Float> = spring(dampingRatio = 0.78f, stiffness = 460f)
    val playingMorph by animateFloatAsState(
        targetValue = if (playing && isCurrent) 0.32f else 0.10f,
        animationSpec = badgeSpec,
        label = "playingBadgeMorph",
    )
    val selectionMorph by animateFloatAsState(
        targetValue = if (isSelected) 0.34f else 0.08f,
        animationSpec = badgeSpec,
        label = "selectionBadgeMorph",
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            // m3e 分段列表：相邻行内侧小圆角贴合、组首组末外侧大圆角。
            // 行间只留 1dp 发丝缝（m3e 的分段列表是一条连续的面），靠形状而非大缝隙分组。
            .padding(horizontal = SonaUi.listGutter)
            .background(if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.12f) else Color.Transparent)
            .nameActions(
                listOfNotNull(song.title, song.artist, song.album.takeIf { subtitleAlbum })
                    .filter { it.isNotBlank() }.joinToString("\n"),
                onClick = { if (selecting) selection?.toggle(song) else onClick() },
                onLongClick = selection?.let { state -> { if (state.active) state.toggle(song) else state.start(song) } } ?: onMore,
                longClickLabel = if (selection != null) "选择歌曲" else "更多操作",
                grouped = false,
            )
            .semantics {
                if (isCurrent) stateDescription = if (playing) "正在播放" else "已暂停"
                if (selectionAction != null) {
                    customActions = listOf(selectionAction)
                    selected = isSelected
                    stateDescription = listOfNotNull(if (isSelected) "已选择" else "未选择", if (isCurrent) { if (playing) "正在播放" else "已暂停" } else null).joinToString("，")
                }
            }
            .padding(horizontal = SonaUi.rowInset, vertical = SonaUi.listRowVertical),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(SonaUi.listCoverSize), contentAlignment = Alignment.Center) {
            if (numberInsteadOfArtwork) {
                // 专辑曲目号占位与封面同格：56dp + 12dp 圆角框，数字居中。
                // 之前只是裸数字，左侧列宽与有封面的行对不齐、也看不出是"一块"。
                Box(
                    Modifier.fillMaxSize()
                        .clip(SonaUi.coverShapeIn(SonaUi.listCoverSize))
                        .background(
                            if (isCurrent) MaterialTheme.colorScheme.primaryContainer
                            else MaterialTheme.colorScheme.surfaceContainerHigh,
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Text((showIndex ?: 1).toString(), style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.testTag("song-track-number"),
                        color = if (isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
                }
            } else {
                AlbumArtwork(
                    song.accent,
                    Modifier.fillMaxSize().testTag("song-row-artwork"),
                    artworkUrl = song.artworkUrl,
                    shape = SonaUi.coverShapeIn(SonaUi.listCoverSize),
                )
            }
            if (isCurrent && !isSelected) {
                Icon(if (playing) Icons.Rounded.Equalizer else Icons.Rounded.Pause,
                    contentDescription = if (playing) "正在播放" else "已暂停",
                    tint = if (numberInsteadOfArtwork) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.align(Alignment.BottomEnd).size(22.dp)
                        .background(
                            if (numberInsteadOfArtwork) Color.Transparent else MaterialTheme.colorScheme.primary,
                            OrganicBlobShape(playingMorph),
                        )
                        .padding(2.dp))
            }
            if (isSelected) {
                Box(Modifier.align(Alignment.TopEnd).size(22.dp).clip(OrganicBlobShape(selectionMorph))
                    .background(MaterialTheme.colorScheme.primary).testTag("song-selection-badge"),
                    contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.Check, contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(14.dp))
                }
            }
        }
        Column(Modifier.weight(1f).padding(horizontal = SonaUi.listTextGap)) {
            Text(
                song.title,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.titleMedium,
                color = if (isSelected || isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
            )
            Spacer(Modifier.height(3.dp))
            Text(
                when {
                    auxio -> song.artist
                    showAlbumColumn || !showAlbumSubtitle || song.album.isBlank() -> song.artist
                    else -> "${song.artist} · ${song.album}"
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.bodyMedium,
                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (showAlbumColumn && !auxio) {
            Text(
                song.album,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(0.6f).padding(end = 8.dp),
            )
        }
        if (showDuration && !auxio) {
            Text(
                song.duration.ifBlank { "--:--" },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.End,
                modifier = Modifier.width(SongRowColumns.DurationWidth),
            )
        }
        if (!selecting) SonaIconButton(onClick = { onMore?.invoke() }, enabled = onMore != null) {
            Icon(Icons.Rounded.MoreVert, contentDescription = "更多")
        }
    }
}

/** 详情页歌曲列表的粘性列头，列宽与 [SongRow] 保持一致。 */
@Composable
fun SongListColumnHeader(
    showAlbum: Boolean,
    showDuration: Boolean,
    modifier: Modifier = Modifier,
    background: Color = MaterialTheme.colorScheme.background,
) {
    Row(
        // 行本身已是 listGutter + rowInset（见 SongRow），列头必须用同一基准才能对齐。
        modifier = modifier
            .fillMaxWidth()
            .background(background)
            .padding(horizontal = SonaUi.listContentInset, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = "#",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(SongRowColumns.IndexWidth).padding(end = 14.dp),
        )
        Spacer(Modifier.size(SongRowColumns.CoverSize))
        Text(
            text = "标题",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f).padding(horizontal = 12.dp),
        )
        if (showAlbum) {
            Text(
                text = "专辑",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(0.6f).padding(end = 8.dp),
            )
        }
        if (showDuration) {
            Text(
                text = "时长",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.End,
                modifier = Modifier.width(SongRowColumns.DurationWidth),
            )
        }
        Spacer(Modifier.size(SongRowColumns.ActionsWidth))
    }
}

@Composable
fun PlaylistTile(playlist: Playlist, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Column(modifier = modifier.nameActions(playlist.title, onClick)) {
        Box {
            AlbumArtwork(
                playlist.accent,
                Modifier.fillMaxWidth().aspectRatio(1f).clip(SonaUi.cardShape),
                artworkUrl = playlist.artworkUrl,
                clipCorners = false,
            )

        }
        Text(
            playlist.title,
            style = MaterialTheme.typography.titleMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 9.dp),
        )
        Text(
            if (playlist.songCount > 0) "${playlist.songCount} 首 · ${playlist.subtitle}" else playlist.subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 2.dp),
        )
    }
}

@Composable
fun ExpandableText(
    text: String,
    modifier: Modifier = Modifier,
    style: TextStyle? = null,
    color: Color? = null,
    collapsedLines: Int = 4,
) {
    var expanded by androidx.compose.runtime.saveable.rememberSaveable(text) { mutableStateOf(false) }
    var hasOverflow by remember { mutableStateOf(false) }
    Column(modifier) {
        Text(
            text = text,
            style = style ?: MaterialTheme.typography.bodyMedium,
            color = color ?: MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = if (expanded) Int.MAX_VALUE else collapsedLines,
            overflow = TextOverflow.Ellipsis,
            onTextLayout = { hasOverflow = it.hasVisualOverflow },
        )
        if (hasOverflow || expanded) {
            Text(
                text = if (expanded) "收起" else "展开",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .padding(top = 4.dp)
                    .clickable { expanded = !expanded },
            )
        }
    }
}

/**
 * 分段列表里的设置行（规格来自 m3e-canvas `M3Node.tsx` 的 listItem 渲染）。
 *
 * 逐项对应：
 *  - 行高 **72dp**（canvas `listItem.h = 72`）；
 *  - 图标 **40dp 圆形 `primaryContainer` 底 + 22dp 图标**（canvas `iconFill` 默认 primaryContainer，
 *    图标 22dp）—— 第五轮曾按"基础列表不给图标加容器"把它删成裸 24dp 图标，那是错的：
 *    带图标的 M3E 列表项默认就是色底圆；
 *  - 图标-文字间距 **16dp**；标题 **16sp**；副标题 **13sp** / onSurfaceVariant；
 *  - 尾随图标 **22dp**、onSurfaceVariant；
 *  - 横向内边距 **16dp**；行容器 = `surfaceContainerLow` + 连接组形状（28/8）。
 *
 * ★ 按压反馈：`clip(shape)` 必须在 `background` 与 `clickable` **之前** ——
 *   `background(color, shape)` 只画圆角底，节点本身仍是矩形，涟漪按矩形绘制会溢出四角。
 *
 * [position] 决定本行的四个角取外侧还是内侧半径；调用方用 `GroupPosition.of(index, count)`。
 */
@Composable
fun SettingRow(
    title: String,
    subtitle: String? = null,
    leading: @Composable () -> Unit,
    trailing: @Composable () -> Unit = {},
    onClick: (() -> Unit)? = null,
    position: GroupPosition = GroupPosition.SINGLE,
    content: @Composable ColumnScope.() -> Unit = {},
) {
    val shape = SonaUi.groupedShape(position)
    val pressSource = remember { MutableInteractionSource() }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = LocalGroupRowInset.current, vertical = SonaUi.groupedItemGap / 2)
            // 按压时整行缩到 0.96（canvas 的瓦片/行手感），比只有涟漪"更实"。
            .then(if (onClick != null) Modifier.pressScale(pressSource) else Modifier)
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .then(
                if (onClick != null) {
                    Modifier.clickable(
                        interactionSource = pressSource,
                        indication = LocalIndication.current,
                        onClick = onClick,
                    )
                } else {
                    Modifier
                },
            ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 72.dp)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // 40dp 圆形色底 + 22dp 图标（槽位里的图标默认 24dp，被这里的 22dp 约束夹到 22）。
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Box(Modifier.size(22.dp), contentAlignment = Alignment.Center) {
                    CompositionLocalProvider(
                        LocalContentColor provides MaterialTheme.colorScheme.onPrimaryContainer,
                    ) { leading() }
                }
            }
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (subtitle != null) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Spacer(Modifier.width(12.dp))
            Box(
                // 只设最小宽 22dp（给 chevron 刚好），**不设上限**：
                // 之前是 size(22.dp)，Switch(52dp) 溢出盒子向左画，正好盖住左边的标题/副标题，
                // 就是实机上"描述被开关挡住、换行不当"的直接原因。这里按内容自身尺寸占位，
                // 文本列 weight(1f) 拿到剩余宽度正常换行。
                Modifier.widthIn(min = 22.dp),
                contentAlignment = Alignment.CenterEnd,
            ) {
                CompositionLocalProvider(
                    LocalContentColor provides MaterialTheme.colorScheme.onSurfaceVariant,
                ) { trailing() }
            }
        }
        content()
    }
}
