package com.sona.music.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import coil.request.ImageRequest
import androidx.compose.ui.platform.LocalContext
import com.sona.music.model.Playlist
import com.sona.music.model.PlaylistKind
import com.sona.music.model.Song

@Composable
fun AlbumArtwork(
    accent: Long,
    modifier: Modifier = Modifier,
    iconScale: Float = 0.42f,
    artworkUrl: String? = null,
    // 传 false 时不裁圆角，交给外层形状（如播放页 Surface 的 28dp）统一裁，
    // 避免两层 clip 叠出锯齿/错位。
    clipCorners: Boolean = true,
) {
    Box(
        modifier = modifier
            .then(if (clipCorners) Modifier.clip(RoundedCornerShape(percent = 12)) else Modifier)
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
fun PlaylistArtwork(playlist: Playlist, modifier: Modifier = Modifier) {
    val isDefaultFavorite = playlist.title.contains("默认收藏")
    val isLiked = playlist.kind == PlaylistKind.LIKED || playlist.title == "我喜欢"
    if (!isDefaultFavorite && !isLiked) {
        AlbumArtwork(playlist.accent, modifier, artworkUrl = playlist.artworkUrl)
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
            .clip(RoundedCornerShape(percent = 12))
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
 * 沉浸式封面头（Apple Music 风格）。
 *
 * 分三层，从后往前叠：
 * 1. 背景层 —— 同一张封面放大 + 高斯模糊铺满整块，再叠一层封面主色（[fallbackColor]）
 *    染色，往下淡入背景色。这层替代了旧版"纯黑→背景色"的生硬渐变，模糊延伸出来的
 *    是封面自身的色块，和列表区自然衔接。
 * 2. 前景封面 —— 只占顶部约六成高度的清晰封面，底部用透明到背景色的遮罩收口。
 * 3. 内容层 —— 标题 / 副标题 / 播放按钮，永远压在最上。
 *
 * 模糊走 `Modifier.blur`（API 31+ RenderEffect）。低版本没有系统级模糊，退化成
 * "放大后重采样"——模糊的本质是低频化，放大再缩回去能丢掉一部分高频细节，
 * 虽不如真高斯柔和，但比直接铺一张清晰图要糊得多，视觉可接受。
 */
@Composable
fun ImmersiveCoverHeader(
    artworkUrl: String?,
    fallbackColor: Long,
    fallbackIcon: ImageVector = Icons.Rounded.MusicNote,
    modifier: Modifier = Modifier,
    listState: LazyListState? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val outRatio = if (listState != null) {
        (rememberDetailCollapse(listState) * 2f).coerceIn(0f, 1f)
    } else {
        0f
    }
    // 封面主色，用来把模糊背景染成同色系，避免黑白封面把底部染脏。
    val accent = Color(fallbackColor)
    Box(
        modifier
            .fillMaxWidth()
            .height(420.dp)
            .clip(RectangleShape)
            .graphicsLayer { alpha = 1f - outRatio },
    ) {
        if (!artworkUrl.isNullOrBlank()) {
            BlurArtworkBackground(
                artworkUrl = artworkUrl,
                accent = accent,
                modifier = Modifier.matchParentSize(),
            )
            AsyncImage(
                model = detailArtworkUrl(artworkUrl),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                // 清晰封面只占顶部，底部留出空间给模糊层透出来。
                modifier = Modifier.fillMaxWidth().align(Alignment.TopCenter).height(260.dp),
            )
            // 前景封面底部 → 背景的柔和过渡，接住清晰图与模糊层的交界。
            Box(
                Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter)
                    .height(260.dp)
                    .background(
                        Brush.verticalGradient(
                            0.45f to Color.Transparent,
                            1f to accent.copy(alpha = 0.35f),
                        ),
                    ),
            )
        } else {
            Box(Modifier.fillMaxSize().background(accent)) {
                Icon(
                    imageVector = fallbackIcon,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.24f),
                    modifier = Modifier.size(140.dp).align(Alignment.Center),
                )
            }
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomStart)
                .padding(start = 20.dp, end = 20.dp, bottom = 96.dp)
                .graphicsLayer {
                    scaleX = 1f - 0.12f * outRatio
                    scaleY = 1f - 0.12f * outRatio
                },
            verticalArrangement = Arrangement.spacedBy(6.dp),
            content = content,
        )
    }
}

/**
 * 模糊背景层：封面极小尺寸重采样 → 主色染色 → 底部淡入背景色。
 *
 * 模糊不用 `Modifier.blur`（需 API 31，Android 11 及以下直接失效、露出第二张清晰封面），
 * 而是让 Coil 只解码约 24px 的缩略图再放大铺满——双线性插值天然产生柔和模糊，
 * 全版本一致，且比 RenderEffect 更省。
 */
@Composable
private fun BlurArtworkBackground(
    artworkUrl: String,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    val background = MaterialTheme.colorScheme.background
    val context = LocalContext.current
    Box(modifier) {
        AsyncImage(
            model = ImageRequest.Builder(context)
                .data(detailArtworkUrl(artworkUrl))
                .size(BlurSampleSize)
                .crossfade(false)
                .build(),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.matchParentSize(),
        )
        // 主色染色：让模糊背景统一成封面色系，往下逐步交给背景色。
        Box(
            Modifier.matchParentSize().background(
                Brush.verticalGradient(
                    0f to accent.copy(alpha = 0.55f),
                    0.5f to accent.copy(alpha = 0.72f),
                    1f to background,
                ),
            ),
        )
    }
}

/** 模糊背景取样的缩略图边长（px）：越小越糊，24px 约等于 28dp 的高斯观感。 */
private const val BlurSampleSize = 24

@Composable
fun SectionHeader(title: String, action: String? = null, onAction: (() -> Unit)? = null) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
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
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (showIndex != null) {
            Text(
                text = showIndex.toString().padStart(2, '0'),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.width(SongRowColumns.IndexWidth).padding(end = 10.dp),
            )
        }
        AlbumArtwork(song.accent, Modifier.size(SongRowColumns.CoverSize), artworkUrl = song.artworkUrl)
        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
            Text(
                song.title,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.titleMedium,
            )
            Spacer(Modifier.height(3.dp))
            Text(
                if (showAlbumColumn) song.artist else "${song.artist} · ${song.album}",
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (showAlbumColumn) {
            Text(
                song.album,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(0.6f).padding(end = 8.dp),
            )
        }
        if (showDuration) {
            Text(
                song.duration.ifBlank { "--:--" },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.End,
                modifier = Modifier.width(SongRowColumns.DurationWidth),
            )
        }
        IconButton(onClick = { onMore?.invoke() }, enabled = onMore != null) {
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
    Column(modifier = modifier.clickable(onClick = onClick)) {
        Box {
            AlbumArtwork(
                playlist.accent,
                Modifier.fillMaxWidth().height(148.dp),
                artworkUrl = playlist.artworkUrl,
            )
            Surface(
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.86f),
                shape = CircleShape,
                modifier = Modifier.align(Alignment.BottomEnd).padding(10.dp),
            ) {
                Icon(
                    Icons.Rounded.PlayArrow,
                    contentDescription = "播放歌单",
                    modifier = Modifier.padding(8.dp).size(20.dp),
                )
            }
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
    var expanded by remember(text) { mutableStateOf(false) }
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

@Composable
fun SettingRow(
    title: String,
    subtitle: String? = null,
    leading: @Composable () -> Unit,
    trailing: @Composable () -> Unit = {},
    onClick: (() -> Unit)? = null,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        leading()
        Column(Modifier.weight(1f)) {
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
}
