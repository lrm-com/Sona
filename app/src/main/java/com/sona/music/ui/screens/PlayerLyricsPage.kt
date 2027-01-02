// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 lrm-com

package com.sona.music.ui.screens

import android.os.Build
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import kotlinx.coroutines.delay
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.IconToggleButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sona.music.data.LyricAnimationMode
import com.sona.music.data.SonaSettings
import com.sona.music.model.LyricLine
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.runtime.derivedStateOf
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.RenderEffect
import androidx.compose.ui.graphics.TileMode
import androidx.compose.material.icons.rounded.MusicNote
import com.sona.music.ui.components.SonaEmptyState
import com.sona.music.ui.components.TimedLyricParagraph
import com.sona.music.ui.components.rememberLyricPosition
import com.sona.music.ui.components.rememberPlayerMotionEnabled
import com.sona.music.ui.state.nonOverlappingLyricTops
import com.sona.music.ui.state.hasRealWordTiming
import com.sona.music.ui.state.lyricActivationTime
import com.sona.music.ui.state.lyricDepth
import com.sona.music.ui.state.lyricStaggerCascadeDelays
import com.sona.music.ui.state.intervalSpringPolicy
import com.sona.music.ui.state.lyricGap
import com.sona.music.ui.components.softEdges
import com.sona.music.ui.theme.SonaUi
import com.sona.music.ui.state.PlayerLyricsState
import com.sona.music.ui.state.rememberPlayerLyricsState
import kotlin.math.roundToInt
import com.sona.music.ui.theme.SonaMotion

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun LyricsPage(
    settings: SonaSettings,
    lyrics: List<LyricLine>,
    positionMs: Long,
    isLoading: Boolean,
    error: String?,
    controlsVisible: Boolean,
    topInset: androidx.compose.ui.unit.Dp,
    bottomInset: androidx.compose.ui.unit.Dp,
    onOpenSettings: () -> Unit,
    onUpdateSettings: ((SonaSettings) -> SonaSettings) -> Unit,
    onSeek: (Long) -> Unit,
    state: PlayerLyricsState = rememberPlayerLyricsState(),
    isPlaying: Boolean = false,
    sourceRowInPage: Boolean = true,
) {
    val activeIndex = lyrics.indexOfLast { lyricActivationTime(it) <= positionMs }.coerceAtLeast(0)
    // The indicator belongs immediately before this lyric, not at the viewport's bottom.
    val gapBeforeIndex = lyricGap(lyrics, positionMs)?.nextIndex ?: -1
    val listState = state.list
    val framePosition = rememberLyricPosition(positionMs, isPlaying, lyrics)
    val motion = rememberPlayerMotionEnabled() && settings.lyricAnimationMode == LyricAnimationMode.AUTO
    val density = LocalDensity.current
    val blurEffects: List<RenderEffect?> = remember(density.density) {
        if (Build.VERSION.SDK_INT >= 31) listOf(null) + (1..8).map { step ->
            val radius = with(density) { (step * 0.3f).dp.toPx() }
            BlurEffect(radius, radius, TileMode.Decal)
        } else List(9) { null }
    }
    val viewportHeight by remember(listState) { derivedStateOf { listState.layoutInfo.viewportSize.height } }
    val activeHeight by remember(listState, activeIndex) { derivedStateOf {
        listState.layoutInfo.visibleItemsInfo.firstOrNull { it.index == activeIndex }?.size ?: 0
    } }
    val hasTranslation = lyrics.any { !it.translation.isNullOrBlank() }
    val hasRomanization = lyrics.any { !it.romanization.isNullOrBlank() }
    val showTranslation = settings.showTranslationLyrics
    val showRomanization = settings.showRomanizedLyrics
    var tappedIndex by remember { mutableStateOf<Int?>(null) }

    LaunchedEffect(tappedIndex) {
        if (tappedIndex != null) {
            kotlinx.coroutines.delay(520)
            tappedIndex = null
        }
    }

    val userDragging by listState.interactionSource.collectIsDraggedAsState()
    var programmaticScroll by remember { mutableStateOf(false) }
    // Preserve main's manual-scroll grace period, including the inertial part of a fling.
    LaunchedEffect(listState.isScrollInProgress) {
        if (listState.isScrollInProgress) {
            if (!programmaticScroll) state.followPlayback = false
        } else if (!state.followPlayback) {
            kotlinx.coroutines.delay(3_000)
            state.followPlayback = true
        }
    }
    // AMLL only staggers the line wave on a natural playback advance; seeks and list jumps
    // move by more than one line and snap the wave away instead (its disableStagger rules).
    var previousActiveIndex by remember { mutableStateOf(activeIndex) }
    val naturalAdvance = activeIndex == previousActiveIndex + 1
    LaunchedEffect(activeIndex) { previousActiveIndex = activeIndex }
    // AMLL stagger wave: on a natural one-line advance the COLUMN keeps its continuous
    // spring glide (never a snap), while each visible line first HOLDS its pre-advance
    // screen position (translation = startOffset - liveOffset) and only starts sliding
    // at its cascade slot (50ms per line top→bottom, ×1/1.05 at/below focus —
    // lyricStaggerCascadeDelays), blending into the column as its progress reaches 1.
    // Blur/depth track the VISUAL offset so the correspondence stays honest. Seek/jumps
    // keep the plain glide (AMLL's disableStagger rule).
    var waveActive by remember { mutableStateOf(false) }
    var waveGeneration by remember { mutableStateOf(0) }
    var waveStiffness by remember { mutableStateOf(220f) }
    var waveRatio by remember { mutableStateOf(1.1f) }
    var waveDelays by remember { mutableStateOf<Map<Int, Long>>(emptyMap()) }
    var waveHolds by remember { mutableStateOf<Map<Int, Int>>(emptyMap()) }
    val waveAnims = remember { mutableMapOf<Int, Animatable<Float, AnimationVector1D>>() }
    fun waveAnimFor(index: Int): Animatable<Float, AnimationVector1D> =
        waveAnims.getOrPut(index) { Animatable(1f) }
    fun waveTranslation(index: Int): Float {
        if (!waveActive) return 0f
        val visible = listState.layoutInfo.visibleItemsInfo.sortedBy { it.index }
        val rows = visible.map { item ->
            val hold = waveHolds[item.index]
            val progress = waveAnims[item.index]?.value ?: 1f
            Triple(item.offset, item.size, hold?.let { (it - item.offset) * (1f - progress) })
        }
        val position = visible.indexOfFirst { it.index == index }
        if (position < 0) return 0f
        return nonOverlappingLyricTops(rows)[position] - visible[position].offset
    }
    suspend fun endWave() {
        if (waveActive || waveDelays.isNotEmpty() || waveHolds.isNotEmpty()) {
            waveActive = false
            waveDelays = emptyMap()
            waveHolds = emptyMap()
            waveGeneration++
        }
    }
    // A touch during the wave rejoins every line to the list before the drag moves it.
    LaunchedEffect(userDragging) {
        if (userDragging && waveActive) endWave()
    }
    // AMLL motion model: seeks/browsing keep ONE live velocity across line changes (the
    // next glide seeds itself with the cancelled glide's velocity). Natural advances with
    // the stagger setting take the wave above; the remaining moves keep the batch-3 specs.
    var glideVelocity by remember { mutableStateOf(0f) }
    LaunchedEffect(activeIndex, lyrics, state.followPlayback, viewportHeight) {
        if (state.followPlayback && !userDragging && lyrics.isNotEmpty() && activeIndex in lyrics.indices) {
            val target = (viewportHeight * 0.5f - activeHeight / 2f).coerceAtLeast(0f)
            val centerOffset = -target.roundToInt()
            val visible = listState.layoutInfo.visibleItemsInfo.firstOrNull { it.index == activeIndex }
            // Any new move retires the previous wave first (its lines rejoin the list).
            endWave()
            programmaticScroll = true
            try {
                if (!motion) {
                    glideVelocity = 0f
                    listState.scrollToItem(activeIndex, centerOffset)
                } else if (visible == null) {
                    glideVelocity = 0f
                    listState.animateScrollToItem(activeIndex, centerOffset)
                } else {
                    val delta = visible.offset - target
                    val carry = glideVelocity
                    glideVelocity = 0f
                    // Resolve the spring BEFORE animate() so its type argument is pinned by
                    // the expected animationSpec type (an intermediate `when` of bare
                    // spring() calls leaves T uninferred).
                    val (stiffness, ratio) = if (settings.lyricStaggeredScroll) {
                        200f to 1.1f
                    } else {
                        180f to 0.95f
                    }
                    // Staggered natural advance: capture where every visible line sits NOW
                    // and arm the per-line cascade BEFORE the column moves — the glide below
                    // then runs exactly like every other move (continuous, velocity-carry),
                    // while each held line releases at its own delay and catches up.
                    if (settings.lyricStaggeredScroll && naturalAdvance && kotlin.math.abs(delta) >= 1f) {
                        val before = listState.layoutInfo.visibleItemsInfo.associate { it.index to it.offset }
                        if (before.isNotEmpty()) {
                            val gap = lyrics.getOrNull(activeIndex + 1)?.timeMs
                                ?.minus(lyrics[activeIndex].timeMs) ?: 800L
                            val (waveStiff, waveDamp) = intervalSpringPolicy(gap)
                            waveStiffness = waveStiff
                            waveRatio = waveDamp
                            waveDelays = lyricStaggerCascadeDelays(before.keys.sorted(), activeIndex)
                            waveHolds = before
                            before.keys.forEach { waveAnims.getOrPut(it) { Animatable(1f) }.snapTo(0f) }
                            waveActive = true
                            waveGeneration++
                        }
                    }
                    var applied = 0f
                    // One scroll mutation for the whole glide (the same shape animateScrollBy
                    // uses internally): scrollBy is a ScrollScope member, so it resolves inside
                    // `scroll { }` — LazyListState has no plain scrollBy.
                    listState.scroll {
                        animate(
                            initialValue = 0f,
                            targetValue = delta,
                            initialVelocity = carry,
                            animationSpec = spring(dampingRatio = ratio, stiffness = stiffness),
                        ) { value, velocity ->
                            glideVelocity = velocity
                            val step = value - applied
                            applied = value
                            if (step != 0f) scrollBy(step)
                        }
                    }
                    glideVelocity = 0f
                }
            } finally {
                programmaticScroll = false
            }
        } else {
            endWave()
        }
    }

    Column(Modifier.fillMaxSize()) {
        Box(Modifier.weight(1f).fillMaxWidth()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize().testTag("player-lyrics")
                .softEdges(top = 24.dp, bottom = 32.dp, blur = settings.lyricBlur && motion),
            state = listState,
            contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 24.dp, bottom = 32.dp),
            horizontalAlignment = if (settings.lyricCentered) Alignment.CenterHorizontally else Alignment.Start,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            when {
                isLoading -> item {
                    Text(
                        "正在加载歌词...",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = settings.lyricFontSize.sp,
                        modifier = Modifier.fillMaxWidth().padding(top = 72.dp),
                        textAlign = if (settings.lyricCentered) TextAlign.Center else TextAlign.Start,
                    )
                }
                lyrics.isEmpty() -> item {
                    // 整页只有一行灰字，是全 App 最空的界面；给小尺寸团块插画。
                    SonaEmptyState(
                        title = error ?: "暂无歌词",
                        subtitle = if (error != null) "歌词加载失败，可以稍后重试" else "这首歌没有提供歌词",
                        icon = Icons.Rounded.MusicNote,
                        compact = true,
                        modifier = Modifier.padding(top = 48.dp),
                    )
                }
            }
            itemsIndexed(lyrics) { index, line ->
                val active = index == activeIndex
                val lineCentered = settings.lyricCentered
                val lineAlignment = if (lineCentered) Alignment.CenterHorizontally else Alignment.Start
                val lineTextAlign = if (lineCentered) TextAlign.Center else TextAlign.Start
                val animatedColor = MaterialTheme.colorScheme.onBackground
                val pressSource = remember(line) { MutableInteractionSource() }
                val pressed by pressSource.collectIsPressedAsState()
                val focusAmount by animateFloatAsState(if (active) 1f else 0f,
                    animationSpec = tween(if (motion) 220 else 0, easing = SonaMotion.standard), label = "lyricFocus")
                val tapBackground by animateColorAsState(
                    targetValue = if (pressed || index == tappedIndex) MaterialTheme.colorScheme.onSurface.copy(alpha = 0.14f) else Color.Transparent,
                    animationSpec = tween(SonaUi.motionQuickMillis, easing = SonaMotion.standard),
                    label = "lyricTapBackground",
                )
                val highlightColor = MaterialTheme.colorScheme.onBackground
                // One line of the parent-owned stagger wave: held at its live displacement
                // until its cascade slot, then progress 0→1 blends it into the column with
                // AMLL's interval spring params (slightly overdamped — settles cleanly).
                val waveAnim = waveAnimFor(index)
                LaunchedEffect(waveGeneration, index) {
                    if (waveActive) {
                        val wait = waveDelays[index] ?: 0L
                        if (wait > 0) delay(wait)
                        if (waveActive) {
                            waveAnim.animateTo(1f, spring(dampingRatio = waveRatio, stiffness = waveStiffness))
                        } else {
                            waveAnim.snapTo(1f)
                        }
                    } else if (waveAnim.value != 1f) {
                        waveAnim.snapTo(1f)
                    }
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(interactionSource = pressSource, indication = null) {
                            tappedIndex = index
                            state.followPlayback = true
                            onSeek(lyricActivationTime(line))
                        }
                        .heightIn(min = maxOf(48.dp, with(density) { (settings.lyricFontSize * 1.2f).sp.toDp() }))
                        // 注意顺序：`animateContentSize` 必须挂在两个 graphicsLayer **之后**。
                        // 它每帧改变的是布局尺寸，而由它包裹的 graphicsLayer 会随之被
                        // 重新测量、并把 renderEffect 层裁到新的边界上 —— 行在交错波里被
                        // 钉在原位时尺寸还在变，于是先被"原位置"切一刀、下一帧又恢复。
                        // 挂在最外层后，尺寸动画只影响外层布局，不影响行自身的绘制边界。
                        // Two stacked layers: the OUTER one owns only the wave transform
                        // (translation/scale) and is never promoted to an offscreen buffer,
                        // so a held line is never clipped to where it originally laid out —
                        // that bounds clip was the "sliced by its old position" artifact.
                        // The INNER one owns alpha + blur; its content sits at the rest
                        // position and fits those bounds exactly, so its forced clip is a no-op.
                        .graphicsLayer {
                            val item = listState.layoutInfo.visibleItemsInfo.firstOrNull { it.index == index }
                            val height = listState.layoutInfo.viewportSize.height.toFloat().coerceAtLeast(1f)
                            val liveOffset = item?.offset
                            val translation = waveTranslation(index)
                            // Scale tracks the VISUAL offset (layout + hold) so it stays in
                            // sync with the blur/alpha layer below during the wave.
                            val visualOffset = (liveOffset ?: 0) + translation
                            val distance = item?.let {
                                kotlin.math.abs(visualOffset + it.size / 2f - height * 0.5f) / (height * 0.5f)
                            } ?: 1f
                            val depth = lyricDepth(distance, false, !state.followPlayback,
                                settings.lyricFade, settings.lyricDistant, settings.lyricBlur && motion)
                            val depthScale = depth.scale + (1f - depth.scale) * focusAmount
                            scaleX = if (motion) depthScale else 1f
                            scaleY = if (motion) depthScale else 1f
                            translationY = translation
                            transformOrigin = androidx.compose.ui.graphics.TransformOrigin(
                                if (lineCentered) 0.5f else 0f,
                                0.5f,
                            )
                        }
                        .graphicsLayer {
                            val item = listState.layoutInfo.visibleItemsInfo.firstOrNull { it.index == index }
                            val height = listState.layoutInfo.viewportSize.height.toFloat().coerceAtLeast(1f)
                            // Depth/blur read the VISUAL offset (layout + hold translation)
                            // so the correspondence follows what the eye sees.
                            val liveOffset = item?.offset
                            val translation = waveTranslation(index)
                            val visualOffset = (liveOffset ?: 0) + translation
                            val distance = item?.let {
                                kotlin.math.abs(visualOffset + it.size / 2f - height * 0.5f) / (height * 0.5f)
                            } ?: 1f
                            val depth = lyricDepth(distance, false, !state.followPlayback,
                                settings.lyricFade, settings.lyricDistant, settings.lyricBlur && motion)
                            val inactiveAlpha = if (state.followPlayback) minOf(depth.alpha, 0.48f) else depth.alpha
                            alpha = inactiveAlpha + (1f - inactiveAlpha) * focusAmount
                            renderEffect = blurEffects[if (active) 0 else (depth.blurStep * (1f - focusAmount)).roundToInt()]
                        }
                        .animateContentSize(
                            animationSpec = if (waveActive && !active) {
                                androidx.compose.animation.core.snap()
                            } else if (settings.lyricStaggeredScroll) {
                                spring(dampingRatio = 1.1f, stiffness = 200f)
                            } else spring(stiffness = Spring.StiffnessMediumLow),
                        ),
                    horizontalAlignment = lineAlignment,
                ) {
                    AnimatedVisibility(
                        visible = index == gapBeforeIndex,
                        enter = fadeIn(tween(SonaUi.motionQuickMillis, easing = SonaMotion.standard)) + expandVertically(tween(SonaUi.motionSettleMillis, easing = SonaMotion.expressiveSpatial)),
                        exit = fadeOut(tween(SonaUi.motionSubtleMillis, easing = SonaMotion.standard)) + shrinkVertically(tween(SonaUi.motionSettleMillis, easing = SonaMotion.expressiveSpatial)),
                    ) {
                        // Keep the same row index and scroll anchor as the following lyric.
                        LyricGapIndicator(
                            position = { framePosition.value },
                            modifier = Modifier
                                .padding(start = if (lineCentered) 0.dp else 10.dp, bottom = 4.dp)
                                .testTag("lyric-gap-indicator"),
                        )
                    }
                    Column(
                        // Rounded tap feedback WITHOUT clipping children: a hard clip here
                        // sliced line bottoms (romaji) whenever the row height animated.
                        Modifier.fillMaxWidth().background(tapBackground, SonaUi.cardShape)
                            .padding(horizontal = 10.dp, vertical = 2.dp),
                    ) {
                    Box(
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                        contentAlignment = if (lineCentered) Alignment.Center else Alignment.CenterStart,
                    ) {
                        if (
                            active &&
                            settings.lyricAnimationMode == LyricAnimationMode.AUTO &&
                            hasRealWordTiming(line)
                        ) {
                            TimedLyricParagraph(
                                line = line,
                                position = { framePosition.value },
                                emphasize = motion && state.followPlayback,
                                baseColor = animatedColor.copy(alpha = 0.42f),
                                highlightColor = highlightColor,
                                fontSize = settings.lyricFontSize,
                                fontWeight = settings.lyricFontWeight,
                                centered = lineCentered,
                            )
                        } else {
                            Text(
                                text = line.text,
                                color = animatedColor,
                                fontSize = settings.lyricFontSize.sp,
                                lineHeight = (settings.lyricFontSize + 4).sp,
                                fontWeight = FontWeight(settings.lyricFontWeight),
                                textAlign = lineTextAlign,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                    AnimatedVisibility(
                        visible = showTranslation && !line.translation.isNullOrBlank(),
                        enter = fadeIn(tween(SonaUi.motionQuickMillis, easing = SonaMotion.standard)) + expandVertically(tween(SonaUi.motionSettleMillis, easing = SonaMotion.expressiveSpatial)),
                        exit = fadeOut(tween(SonaUi.motionSubtleMillis, easing = SonaMotion.standard)) + shrinkVertically(tween(SonaUi.motionSettleMillis, easing = SonaMotion.expressiveSpatial)),
                    ) {
                        Text(
                            text = line.translation.orEmpty(),
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = if (active) 0.82f else 0.52f),
                            fontSize = (settings.lyricFontSize - 5).coerceAtLeast(14).sp,
                            lineHeight = (settings.lyricFontSize - 2).coerceAtLeast(18).sp,
                            textAlign = lineTextAlign,
                            modifier = Modifier.fillMaxWidth().padding(top = 1.dp),
                        )
                    }
                    AnimatedVisibility(
                        visible = showRomanization && !line.romanization.isNullOrBlank(),
                        enter = fadeIn(tween(SonaUi.motionQuickMillis, easing = SonaMotion.standard)) + expandVertically(tween(SonaUi.motionSettleMillis, easing = SonaMotion.expressiveSpatial)),
                        exit = fadeOut(tween(SonaUi.motionSubtleMillis, easing = SonaMotion.standard)) + shrinkVertically(tween(SonaUi.motionSettleMillis, easing = SonaMotion.expressiveSpatial)),
                    ) {
                        Text(
                            text = line.romanization.orEmpty(),
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = if (active) 0.76f else 0.48f),
                            fontSize = (settings.lyricFontSize - 6).coerceAtLeast(13).sp,
                            lineHeight = (settings.lyricFontSize - 2).coerceAtLeast(18).sp,
                            textAlign = lineTextAlign,
                            modifier = Modifier.fillMaxWidth().padding(top = 1.dp),
                        )
                    }
                    }
                }
            }
        }
        }
        if (sourceRowInPage) {
            LyricSourceRow(
                hasTranslation = hasTranslation,
                hasRomanization = hasRomanization,
                showTranslation = showTranslation,
                showRomanization = showRomanization,
                onToggleTranslation = { onUpdateSettings { it.copy(showTranslationLyrics = !showTranslation) } },
                onToggleRomanization = { onUpdateSettings { it.copy(showRomanizedLyrics = !showRomanization) } },
                onOpenSettings = onOpenSettings,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
internal fun LyricSourceRow(
    hasTranslation: Boolean,
    hasRomanization: Boolean,
    showTranslation: Boolean,
    showRomanization: Boolean,
    onToggleTranslation: () -> Unit,
    onToggleRomanization: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val subtle = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f)
    Row(
        modifier.fillMaxWidth().padding(horizontal = 16.dp).heightIn(min = 48.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            Modifier.weight(1f).heightIn(min = 48.dp).clip(SonaUi.controlShape)
                .clickable(onClick = onOpenSettings).padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(Icons.Rounded.Tune, contentDescription = "歌词设置", tint = subtle, modifier = Modifier.size(14.dp))
            Text("歌词 · 酷狗", color = subtle, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        if (hasTranslation) IconToggleButton(checked = showTranslation, onCheckedChange = { onToggleTranslation() }) {
            Icon(Icons.Rounded.Translate, "翻译歌词", modifier = Modifier.size(17.dp),
                tint = MaterialTheme.colorScheme.onSurface.copy(alpha = if (showTranslation) 0.85f else 0.35f))
        }
        if (hasRomanization) IconToggleButton(checked = showRomanization, onCheckedChange = { onToggleRomanization() },
            modifier = Modifier.semantics { contentDescription = "音译歌词" }) {
            Text("音", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = if (showRomanization) 0.85f else 0.35f))
        }
    }
}

@Composable
private fun LyricGapIndicator(position: () -> Long, modifier: Modifier = Modifier) {
    val color = MaterialTheme.colorScheme.onSurface
    androidx.compose.foundation.Canvas(modifier.size(width = 42.dp, height = 18.dp)
        .semantics { contentDescription = "间奏" }) {
        val phase = (position() % 1800L).toFloat() / 1800f
        repeat(3) { dot ->
            val strength = (0.5f + 0.5f * kotlin.math.sin((phase - dot / 3f) * 2f * kotlin.math.PI).toFloat())
            drawCircle(color.copy(alpha = 0.25f + 0.55f * strength), radius = 2.dp.toPx(),
                center = androidx.compose.ui.geometry.Offset((5 + dot * 12).dp.toPx(), size.height / 2f))
        }
    }
}
