// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 lrm-com

package com.sona.music.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.DragInteraction
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.Job
import androidx.compose.runtime.withFrameNanos
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsPropertyKey
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.sona.music.data.RadioMode
import com.sona.music.data.RadioState
import com.sona.music.data.RadioTrack
import com.sona.music.model.Song
import com.sona.music.ui.theme.SonaUi
import com.sona.music.ui.theme.SonaMotion

internal val RadioCoverLoaded = SemanticsPropertyKey<Boolean>("RadioCoverLoaded")

/** Reference composition: a foreground information panel conceals the left part of a
 * horizontal record train. The current record and all candidates share one vertical centre.
 * Only record positions/metadata animate; the panel and the home list do not slide or resize.
 */
@Composable
internal fun PersonalRadioCard(
    state: RadioState, playing: Boolean,
    onMode: (RadioMode) -> Unit, onPlay: () -> Unit, onDislike: () -> Unit,
    onSelect: (RadioTrack) -> Unit, onRetry: () -> Unit, onLogin: () -> Unit,
    onMore: (Song) -> Unit = {},
) {
    val palette = rememberRadioPalette(state.display?.song?.artworkUrl)
    val motion = rememberPlayerMotionEnabled()
    Column(Modifier.fillMaxWidth().padding(start = 16.dp, top = 8.dp, bottom = 8.dp).testTag("personal-radio")) {
        // Extremely small hosts pan the same horizontal composition, never stack it vertically.
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val width = maxOf(maxWidth, 240.dp)
            val spec = radioLayout(width)
            val stage: @Composable () -> Unit = {
                key(state.accountId) {
                    RadioStage(state, playing, spec, palette, motion, onMode, onPlay, onDislike, onSelect, onLogin, onMore,
                        Modifier.width(width))
                }
            }
            if (maxWidth < 240.dp) Box(Modifier.horizontalScroll(rememberScrollState())) { stage() }
            else stage()
        }
        state.error?.let { error ->
            Row(Modifier.fillMaxWidth().padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(error, Modifier.weight(1f), style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
                SonaTextButton(onClick = onRetry, enabled = !state.busy) { Text("重试电台") }
            }
        }
    }
}

@Composable
private fun RadioStage(
    state: RadioState, playing: Boolean, spec: RadioLayout, colors: RadioPalette, motion: Boolean,
    onMode: (RadioMode) -> Unit, onPlay: () -> Unit, onDislike: () -> Unit,
    onSelect: (RadioTrack) -> Unit, onLogin: () -> Unit, onMore: (Song) -> Unit, modifier: Modifier,
) {
    Layout(modifier = modifier.testTag("radio-stage"), content = {
        RadioRecordTrain(state, spec, motion, onSelect, onMore)
        RadioInfoPanel(state, playing, spec, colors, motion, onMode, onPlay, onDislike, onLogin)
    }) { measurables, constraints ->
        val panelWidth = spec.panelWidth.roundToPx().coerceAtMost(constraints.maxWidth)
        val panel = measurables[1].measure(Constraints(minWidth = panelWidth, maxWidth = panelWidth,
            maxHeight = constraints.maxHeight))
        val rail = measurables[0].measure(Constraints.fixed((constraints.maxWidth - panelWidth).coerceAtLeast(0), panel.height))
        layout(constraints.maxWidth, panel.height) {
            rail.placeRelative(panelWidth, 0)
            // Draw the panel last so it masks the covered portion of the current record.
            panel.placeRelative(0, 0)
        }
    }
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun RadioRecordTrain(state: RadioState, spec: RadioLayout, motion: Boolean, onSelect: (RadioTrack) -> Unit, onMore: (Song) -> Unit) {
    val scroll = rememberLazyListState()
    val density = LocalDensity.current
    val records = listOf(state.display) + state.visibleCandidates
    val latestRecords by rememberUpdatedState(records)
    val latestBusy by rememberUpdatedState(state.busy)
    val latestSelect by rememberUpdatedState(onSelect)
    LaunchedEffect(scroll, spec, density, motion) {
        var settleJob: Job? = null
        scroll.interactionSource.interactions.collect { interaction ->
            if (interaction is DragInteraction.Start) settleJob?.cancel()
            if (interaction is DragInteraction.Stop || interaction is DragInteraction.Cancel) {
                settleJob?.cancel()
                settleJob = launch {
                    withFrameNanos { }
                    snapshotFlow { scroll.isScrollInProgress }.filter { !it }.first()
                    val step = with(density) { (spec.discSize + spec.gap).toPx() }
                    val position = scroll.firstVisibleItemIndex + scroll.firstVisibleItemScrollOffset / step
                    val index = if (interaction is DragInteraction.Cancel) 0 else (position + .5f).toInt().coerceAtMost(latestRecords.lastIndex)
                    val selected = latestRecords.getOrNull(index)
                    if (index > 0 && selected != null && !latestBusy) latestSelect(selected)
                    else if (motion) scroll.animateScrollToItem(0) else scroll.scrollToItem(0)
                }
            }
        }
    }
    LaunchedEffect(state.display?.key, state.busy) {
        if (!state.busy && motion) scroll.animateScrollToItem(0) else if (!state.busy) scroll.scrollToItem(0)
    }
    // The viewport starts at the panel's right edge. Hidden records cannot receive touches
    // or accessibility focus through the panel. All items keep a full, constant record size.
    Layout(modifier = Modifier.fillMaxSize().clipToBounds().testTag("radio-record-viewport"), content = {
        LazyRow(state = scroll, modifier = Modifier.fillMaxSize().testTag("radio-candidates"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(spec.gap), contentPadding = PaddingValues(end = spec.discSize * 3)) {
            itemsIndexed(records, key = { index, track -> track?.key ?: "empty-record-$index" }) { index, track ->
                val placement = if (motion) Modifier.animateItem(fadeInSpec = tween(SonaUi.motionQuickMillis, easing = SonaMotion.expressiveSpatial), fadeOutSpec = tween(SonaUi.motionShortMillis, easing = SonaMotion.expressiveSpatial)) else Modifier
                val current = index == 0
                val extraGap = if (current) spec.leadingGap - spec.gap else 0.dp
                Box(placement.width(spec.discSize + extraGap).height(spec.discSize)) {
                    val identity = if (current) Modifier.testTag("radio-current-disc") else Modifier
                        .testTag("radio-candidate-${track?.key}")
                    val action = if (track != null) Modifier
                        .nameActions(
                            "${track.song.title}\n${track.song.artist}",
                            enabled = current || !state.busy,
                            onClick = { onSelect(track) },
                            onLongClick = { onMore(track.song) },
                            longClickLabel = "更多操作",
                        )
                        .semantics {
                            contentDescription = if (current) "当前歌曲：${track.song.title}" else "播放待播歌曲：${track.song.title}"
                        } else Modifier
                    // One call site preserves the loaded painter when a candidate becomes current.
                    RadioDisc(track, Modifier.size(spec.discSize).then(identity).then(action))
                }
            }
        }
    }) { measurables, constraints ->
        val covered = (spec.discSize - spec.currentPeek).roundToPx()
        val row = measurables.single().measure(Constraints.fixed(constraints.maxWidth + covered, constraints.maxHeight))
        layout(constraints.maxWidth, constraints.maxHeight) { row.placeRelative(-covered, 0) }
    }
}

@Composable
private fun RadioInfoPanel(
    state: RadioState, playing: Boolean, spec: RadioLayout, colors: RadioPalette, motion: Boolean,
    onMode: (RadioMode) -> Unit, onPlay: () -> Unit, onDislike: () -> Unit, onLogin: () -> Unit,
) {
    // 面板圆角跟随『圆角程度』dial（宽版取 extraLarge 28dp，窄版取 large 24dp）。
    // 自夹紧：全圆档 28×1.6=44.8dp 会超过卡片半高，直接 RoundedCornerShape 会被裁成空轮廓。
    val shape = SonaUi.shapeOf(SonaUi.radius(if (spec.wide) 28.dp else 24.dp))
    val density = LocalDensity.current
    val largeText = density.fontScale > 1.3f
    val captionHeight = with(density) { (if (spec.wide) 22.sp else 20.sp).toDp() } * if (largeText) 2 else 1
    val headingSize = if (spec.wide) (spec.panelWidth.value * .12f).coerceIn(28f, 42f) else 24f
    val loggedIn = state.accountId != null
    Column(Modifier.fillMaxWidth().heightIn(min = spec.panelMinimumHeight)
        .clip(shape)
        .background(colors.top)
        .border(1.dp, colors.border, shape).testTag("radio-info-panel").padding(spec.panelPadding),
        verticalArrangement = Arrangement.SpaceBetween) {
        Row(Modifier.widthIn(max = if (spec.wide) maxOf(156.dp, spec.panelWidth * .72f) else spec.panelWidth)
            .fillMaxWidth().clip(SonaUi.pillShape).background(colors.tabRail).testTag("radio-mode-tabs")) {
            RadioMode.entries.forEach { mode ->
                Box(Modifier.weight(1f).heightIn(min = 48.dp)
                    .selectable(selected = state.mode == mode, enabled = loggedIn && !state.busy,
                        role = Role.Tab, onClick = { onMode(mode) })
                    .padding(4.dp)
                    .clip(SonaUi.pillShape)
                    .background(if (state.mode == mode) colors.selectedTab else Color.Transparent)
                    .padding(horizontal = 2.dp, vertical = 8.dp), contentAlignment = Alignment.Center) {
                    Text(mode.label, fontSize = 14.sp, lineHeight = 18.sp, fontWeight = FontWeight.Bold,
                        color = colors.foreground.copy(alpha = if (state.mode == mode) 1f else .74f),
                        textAlign = TextAlign.Center, maxLines = 2)
                }
            }
        }
        Column(Modifier.fillMaxWidth().padding(vertical = if (spec.wide) 8.dp else 4.dp),
            verticalArrangement = Arrangement.spacedBy(if (spec.wide) 8.dp else 4.dp)) {
            Text(state.mode.title, color = colors.foreground, fontSize = headingSize.sp,
                lineHeight = (headingSize + 3).sp, fontWeight = FontWeight.ExtraBold,
                maxLines = if (largeText) 2 else 1, overflow = TextOverflow.Ellipsis,
                modifier = Modifier.testTag("radio-title"))
            AnimatedContent(targetState = state.display, contentKey = { it?.key }, label = "radio-caption",
                modifier = Modifier.heightIn(min = captionHeight),
                transitionSpec = {
                    (fadeIn(tween(if (motion) 200 else 0, easing = SonaMotion.expressiveSpatial)) + slideInHorizontally(tween(if (motion) 200 else 0, easing = SonaMotion.expressiveSpatial)) { it / 12 }) togetherWith
                        fadeOut(tween(if (motion) 100 else 0, easing = SonaMotion.standard))
                }) { track ->
                val label = when {
                    !loggedIn -> "登录后按你的口味推荐"
                    track != null -> "${track.song.title} · ${track.song.artist}"
                    state.loading -> "正在载入电台…"
                    else -> "暂无电台预览"
                }
                Text(label, color = colors.secondary, fontSize = if (spec.wide) 16.sp else 14.sp,
                    lineHeight = if (spec.wide) 22.sp else 20.sp, fontWeight = FontWeight.SemiBold,
                    maxLines = if (largeText) 2 else 1, overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.fillMaxWidth().testTag("radio-track-caption")
                        .nameActions(label, loggedIn && track != null && !state.busy, onPlay))
            }
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(if (spec.wide) 12.dp else 8.dp)) {
            RadioStatusBars(playing, colors.secondary, Modifier.weight(1f).height(28.dp))
            FilledTonalIconButton(onClick = onDislike, enabled = loggedIn && state.display != null && !state.busy,
                modifier = Modifier.size(spec.dismissSize).border(1.dp, colors.border, CircleShape).testTag("radio-dislike")
                    .semantics { contentDescription = if (state.active) "不喜欢，换下一首" else "换一个电台预览" },
                shape = CircleShape, colors = IconButtonDefaults.filledTonalIconButtonColors(
                    containerColor = colors.control, contentColor = colors.secondary,
                    disabledContainerColor = colors.control, disabledContentColor = colors.secondary.copy(alpha = .38f))) {
                RadioDislikeGlyph(LocalContentColor.current)
            }
            FilledIconButton(onClick = if (loggedIn) onPlay else onLogin, enabled = !state.busy,
                modifier = Modifier.size(spec.playSize).testTag("radio-play")
                    .semantics { contentDescription = if (!loggedIn) "登录收听私人 FM" else if (playing) "暂停电台" else "播放电台" },
                shape = CircleShape, colors = IconButtonDefaults.filledIconButtonColors(
                    containerColor = colors.accent, contentColor = colors.onAccent,
                    disabledContainerColor = colors.accent.copy(alpha = .6f), disabledContentColor = colors.onAccent)) {
                if (state.busy) CircularProgressIndicator(Modifier.size(20.dp), color = colors.onAccent, strokeWidth = 2.dp)
                else RadioTransportGlyph(playing, colors.onAccent)
            }
        }
    }
}

/** Decorative status bars from the reference; not an FFT/spectrum or a new audio feature. */
@Composable
private fun RadioStatusBars(playing: Boolean, color: Color, modifier: Modifier) {
    Canvas(modifier) {
        val heights = floatArrayOf(.36f, .66f, .28f, .78f, .46f, .62f, .31f, .55f, .29f, .46f, .32f)
        val space = size.width / heights.size
        val stroke = minOf(2.2.dp.toPx(), space * .4f)
        val bottom = size.height - 3.dp.toPx()
        heights.forEachIndexed { index, height ->
            val x = (index + .5f) * space
            drawLine(color.copy(alpha = if (playing) .7f else .46f), Offset(x, bottom),
                Offset(x, bottom - height * size.height), strokeWidth = stroke, cap = StrokeCap.Round)
        }
    }
}

@Composable
private fun RadioDislikeGlyph(color: Color) {
    Box(Modifier.size(24.dp)) {
        Icon(Icons.Outlined.FavoriteBorder, null, tint = color, modifier = Modifier.fillMaxSize())
        Canvas(Modifier.fillMaxSize()) {
            drawLine(color, Offset(2.dp.toPx(), 1.dp.toPx()), Offset(size.width - 2.dp.toPx(), size.height - 1.dp.toPx()),
                strokeWidth = 1.8.dp.toPx(), cap = StrokeCap.Round)
        }
    }
}

@Composable
private fun RadioTransportGlyph(playing: Boolean, color: Color) {
    Canvas(Modifier.size(26.dp)) {
        if (playing) {
            for (x in listOf(.35f, .65f)) drawLine(color, Offset(size.width * x, size.height * .24f),
                Offset(size.width * x, size.height * .76f), strokeWidth = 3.dp.toPx(), cap = StrokeCap.Round)
        } else {
            val path = Path().apply {
                moveTo(size.width * .30f, size.height * .16f)
                lineTo(size.width * .80f, size.height * .50f)
                lineTo(size.width * .30f, size.height * .84f)
                close()
            }
            drawPath(path, color, style = Stroke(2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
    }
}

@Composable
private fun RadioDisc(track: RadioTrack?, modifier: Modifier) {
    val url = track?.song?.artworkUrl
    val context = LocalContext.current
    var loaded by remember(url) { mutableStateOf(false) }
    val request = remember(url, context) { ImageRequest.Builder(context).data(url).allowHardware(false).build() }
    Box(modifier.shadow(8.dp, CircleShape, clip = false).clip(CircleShape)
        .background(Color(0xFF141519)).border(1.dp, Color.White.copy(alpha = .16f), CircleShape)
        .padding(3.dp).border(1.dp, Color.Black.copy(alpha = .9f), CircleShape).padding(2.dp)
        .semantics { this[RadioCoverLoaded] = url.isNullOrBlank() || loaded }, contentAlignment = Alignment.Center) {
        if (!loaded) Icon(Icons.Rounded.MusicNote, null, tint = Color.White.copy(alpha = .34f), modifier = Modifier.fillMaxSize(.30f))
        if (!url.isNullOrBlank()) AsyncImage(model = request, contentDescription = null, contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize().clip(CircleShape), onSuccess = { loaded = true }, onError = { loaded = false })
    }
}
