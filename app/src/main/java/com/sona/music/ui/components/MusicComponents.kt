package com.sona.music.ui.components

import androidx.compose.foundation.Image
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Album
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.layout.ContentScale
import coil.compose.AsyncImage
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
) {
    Box(
        modifier = modifier
            .then(if (clipCorners) Modifier.clip(AlbumArtworkShape) else Modifier)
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
) {
    val isDefaultFavorite = playlist.title.contains("默认收藏")
    val isLiked = playlist.kind == PlaylistKind.LIKED || playlist.title == "我喜欢"
    if (!isDefaultFavorite && !isLiked) {
        AlbumArtwork(playlist.accent, modifier, artworkUrl = playlist.artworkUrl, clipCorners = clipCorners)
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
            .then(if (clipCorners) Modifier.clip(AlbumArtworkShape) else Modifier)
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
    val CoverSize = 52.dp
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
) {
    val selection = LocalSongSelection.current?.state
    val selecting = selection?.active == true
    var showProperties by remember(song.id) { mutableStateOf(false) }
    val selectionAction = selection?.takeIf { it.active }?.let { state ->
        CustomAccessibilityAction("切换${song.title}的选择状态") {
            state.toggle(song)
            true
        }
    }
    val subtitleAlbum = !auxio && (showAlbumColumn || showAlbumSubtitle)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            // image-8 列表样式：每行一个圆角容器、行间留缝（靠在一起、但分开）。
            .padding(horizontal = 12.dp, vertical = 2.dp)
            .clip(SonaUi.cardShape)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .nameActions(
                listOfNotNull(song.title, song.artist, song.album.takeIf { subtitleAlbum })
                    .filter { it.isNotBlank() }.joinToString("\n"),
                onClick = { if (selecting) selection?.toggle(song) else onClick() },
                onLongClick = { showProperties = true },
                longClickLabel = "歌曲属性",
            )
            .semantics { if (selectionAction != null) customActions = listOf(selectionAction) }
            .padding(horizontal = 12.dp, vertical = if (auxio) 10.dp else 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (selecting) Checkbox(checked = selection?.contains(song) == true, onCheckedChange = { selection?.toggle(song) })
        else if (showIndex != null && !auxio) {
            Text(
                text = showIndex.toString().padStart(2, '0'),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.width(SongRowColumns.IndexWidth).padding(end = 10.dp),
            )
        }
        AlbumArtwork(
            song.accent,
            Modifier.size(if (auxio) 48.dp else SongRowColumns.CoverSize),
            artworkUrl = song.artworkUrl,
        )
        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
            Text(
                song.title,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.titleMedium,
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
                color = MaterialTheme.colorScheme.onSurfaceVariant,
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
        if (!selecting) IconButton(onClick = { onMore?.invoke() }, enabled = onMore != null) {
            Icon(Icons.Rounded.MoreVert, contentDescription = "更多")
        }
    }
    if (showProperties) SongPropertiesDialog(song, onDismiss = { showProperties = false })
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
        modifier = modifier
            .fillMaxWidth()
            .background(background)
            .padding(horizontal = 16.dp, vertical = 10.dp),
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
 * Connected-card list item: transparent on its section card (rows read as one unit
 * divided by hairlines), a 72dp minimum row height, and a 40dp tonal circle around the
 * leading icon. m3e press emphasis scales the row slightly under the finger and springs
 * it back on release.
 */
@Composable
fun SettingRow(
    title: String,
    subtitle: String? = null,
    leading: @Composable () -> Unit,
    trailing: @Composable () -> Unit = {},
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit = {},
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (pressed) 0.97f else 1f,
        animationSpec = spring(dampingRatio = 1.1f, stiffness = 600f),
        label = "settingPressScale",
    )
    val rowModifier = Modifier
        .fillMaxWidth()
        // image-8 列表样式：每行一个圆角容器、行间留缝（与 SongRow 同款）；
        // padding 在最外层，按压缩放只作用于容器本身，行缝不跟着抖。
        .padding(horizontal = 12.dp, vertical = 2.dp)
        .heightIn(min = 72.dp)
        .graphicsLayer {
            scaleX = pressScale
            scaleY = pressScale
        }
        .clip(SonaUi.cardShape)
        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
        .then(
            if (onClick != null) {
                Modifier.clickable(
                    interactionSource = interaction,
                    indication = LocalIndication.current,
                    onClick = onClick,
                )
            } else {
                Modifier
            },
        )
    val rowContent: @Composable RowScope.() -> Unit = {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center,
        ) {
            CompositionLocalProvider(
                LocalContentColor provides MaterialTheme.colorScheme.onPrimaryContainer,
            ) { leading() }
        }
        Column(Modifier.weight(1f).padding(start = 4.dp)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
            if (subtitle != null) {
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 2.dp),
                )
            }
        }
        trailing()
    }
    Column(rowModifier) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            content = rowContent,
        )
        content()
    }
}
