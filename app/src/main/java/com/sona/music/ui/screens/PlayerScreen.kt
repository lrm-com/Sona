// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 lrm-com

package com.sona.music.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.sona.music.data.AudioEffectMode
import com.sona.music.data.AudioQuality
import com.sona.music.data.canGenerateFromOriginal
import com.sona.music.data.songArtistIdentities
import com.sona.music.data.SonaSettings
import com.sona.music.model.LyricLine
import com.sona.music.model.Song
import com.sona.music.model.SongArtist
import com.sona.music.playback.PlaybackAudioInfo
import com.sona.music.ui.components.AlbumArtwork
import com.sona.music.ui.components.rememberPlayerResumed
import com.sona.music.ui.components.PlayerArtworkTheme
import com.sona.music.ui.theme.SonaUi
import com.sona.music.ui.state.PlayerUiState
import com.sona.music.ui.state.rememberPlayerUiState
import com.sona.music.ui.components.LocalDetailArtwork
import com.sona.music.ui.components.PlayerArtworkBackdrop
import com.sona.music.ui.components.PlayerKeepScreenOn
import com.sona.music.ui.components.rememberPlayerDismissConnection
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.geometry.Offset
import com.sona.music.data.PlayerBackdropStyle
import com.sona.music.ui.components.SonaIconButton

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlayerScreen(
    song: Song,
    isPlaying: Boolean,
    positionMs: Long,
    durationMs: Long,
    lyrics: List<LyricLine>,
    lyricsLoading: Boolean,
    lyricsError: String?,
    playbackSourceLabel: String,
    settings: SonaSettings,
    audioInfo: PlaybackAudioInfo?,
    sleepTimerRemainingMs: Long?,
    sleepTimerTotalMs: Long?,
    sleepWaitingForTrackEnd: Boolean,
    sleepFinishCurrent: Boolean,
    onUpdateSettings: ((SonaSettings) -> SonaSettings) -> Unit,
    onTogglePlaying: () -> Unit,
    onSeek: (Long) -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onClose: () -> Unit,
    onQueue: () -> Unit,
    onCyclePlaybackMode: () -> Unit,
    onSelectAudioQuality: (AudioQuality) -> Unit,
    onSelectAudioEffect: (AudioEffectMode) -> Unit,
    onOpenArtist: () -> Unit,
    onOpenArtistName: (String) -> Unit,
    onOpenAlbum: () -> Unit,
    onStartSleepTimer: (Long, Boolean) -> Unit,
    onCancelSleepTimer: () -> Unit,
    onOpenSongActions: () -> Unit,
    foreground: Boolean = true,
    transitionProgress: () -> Float = { 1f },
    gesturesEnabled: Boolean = true,
    sheetOffset: () -> Float = { 0f },
    onSheetDrag: (Float) -> Float = { 0f },
    onSheetDragEnd: (Float) -> Unit = {},
    onSheetDragCancel: () -> Unit = {},
    uiState: PlayerUiState = rememberPlayerUiState(),
    canSeek: Boolean = true,
    onOpenArtistIdentity: ((SongArtist) -> Unit)? = null,
    radioModeLabel: String? = null,
    modeEnabled: Boolean = true,
    canPrevious: Boolean = true,
    coverModifier: Modifier = Modifier,
) {
    val pagerState = uiState.pager
    SideEffect { uiState.lyrics.trackChanged(song.id) }
    var showLyricSettings by remember { mutableStateOf(false) }
    var showQualitySettings by remember { mutableStateOf(false) }
    var showEffectSettings by remember { mutableStateOf(false) }
    var showSleepTimer by remember { mutableStateOf(false) }
    var showSpeedSettings by remember { mutableStateOf(false) }

    PlayerKeepScreenOn(settings.keepScreenOn, foreground)
    val resumed = rememberPlayerResumed()
    val canDrag = gesturesEnabled && !showLyricSettings && !showQualitySettings && !showEffectSettings && !showSleepTimer && !showSpeedSettings
    val nestedDismiss = rememberPlayerDismissConnection(canDrag, sheetOffset, onSheetDrag, onSheetDragEnd)
    val dragModifier = Modifier.draggable(
        state = rememberDraggableState { if (canDrag) onSheetDrag(it) },
        orientation = Orientation.Vertical,
        enabled = canDrag && !pagerState.isScrollInProgress,
        onDragStopped = { if (canDrag) onSheetDragEnd(it) else onSheetDragCancel() },
    )
    LaunchedEffect(canDrag) { if (!canDrag && sheetOffset() > 0f) onSheetDragCancel() }
    BackHandler(onBack = onClose)
    val accentScheme = MaterialTheme.colorScheme
    val transitionOffsetPx = with(LocalDensity.current) { 18.dp.toPx() }
    PlayerBackdrop(
        song = song,
        transitionProgress = transitionProgress(),
        style = settings.playerBackdropStyle,
    ) {
        val immersive = settings.immersivePlayer
        val fullControlsVisible = !(pagerState.currentPage == 2 && settings.hideLyricControls)
        // Measure real controls rather than guessing fixed 96/236dp overlay insets. Text scale,
        // navigation gestures and landscape therefore cannot cover the lyrics/source row.
        Column(
            Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().graphicsLayer {
                val progress = transitionProgress().coerceIn(0f, 1f)
                alpha = (progress / 0.32f).coerceIn(0f, 1f)
                translationY = transitionOffsetPx * (1f - progress)
            },
        ) {
            Box(Modifier.fillMaxWidth().testTag("player-header").then(dragModifier)) {
                if (!immersive) PlayerHeader(song, playbackSourceLabel, onClose)
                else Spacer(Modifier.fillMaxWidth().height(64.dp))
                // Retain main's visible, accessible close handle, including immersive mode.
                Box(
                    Modifier.align(Alignment.TopCenter).size(width = 112.dp, height = 28.dp)
                        .clickable(onClick = onClose).semantics { contentDescription = "下滑或点按收起播放页" },
                    contentAlignment = Alignment.TopCenter,
                ) {
                    Box(Modifier.padding(top = 6.dp).size(width = 40.dp, height = 4.dp)
                        .clip(RoundedCornerShape(2.dp)).background(Color.White.copy(alpha = 0.35f)))
                }
            }
            PlayerContentPager(
                uiState = uiState,
                lyricClockRunning = isPlaying && foreground && resumed && pagerState.currentPage == 2,
                pagerState = pagerState,
                song = song,
                lyrics = lyrics,
                lyricsLoading = lyricsLoading,
                lyricsError = lyricsError,
                playbackSourceLabel = playbackSourceLabel,
                positionMs = positionMs,
                settings = settings,
                audioInfo = audioInfo,
                controlsVisible = fullControlsVisible,
                sourceRowInPage = true,
                topInset = 0.dp,
                bottomInset = 0.dp,
                modifier = Modifier.weight(1f).fillMaxWidth().testTag("player-pager").nestedScroll(nestedDismiss),
                coverDragModifier = dragModifier,
                coverModifier = coverModifier,
                accentScheme = accentScheme,
                onOpenLyricSettings = { showLyricSettings = true },
                onOpenEffectSettings = { showEffectSettings = true },
                onOpenQualitySettings = { showQualitySettings = true },
                onOpenArtist = onOpenArtist,
                onOpenArtistIdentity = onOpenArtistIdentity,
                onOpenArtistName = onOpenArtistName,
                onOpenAlbum = onOpenAlbum,
                onUpdateSettings = onUpdateSettings,
                onSeek = onSeek,
            )
            when {
                !fullControlsVisible -> Unit
                immersive -> CoreTransport(song, isPlaying, positionMs, durationMs, onTogglePlaying, onSeek, onPrevious, onNext, canSeek, canPrevious, modeEnabled)
                else -> FullControls(
                    song = song, isPlaying = isPlaying, positionMs = positionMs, durationMs = durationMs,
                    onToggle = onTogglePlaying, onSeek = onSeek, onPrevious = onPrevious, onNext = onNext,
                    onQueue = onQueue, playbackMode = settings.playbackMode, onCyclePlaybackMode = onCyclePlaybackMode,
                    onOpenSpeed = { showSpeedSettings = true }, playbackSpeed = settings.playbackSpeed, onOpenSleepTimer = { showSleepTimer = true },
                    onOpenSongInfo = onOpenSongActions,
                    canSeek = canSeek,
                    radioModeLabel = radioModeLabel, modeEnabled = modeEnabled, canPrevious = canPrevious,
                )
            }
        }

        if (showLyricSettings) {
            ModalBottomSheet(onDismissRequest = { showLyricSettings = false },
                shape = SonaUi.sheetShape,
                sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
                LyricQuickSettings(settings = settings, onUpdate = onUpdateSettings)
            }
        }
        if (showQualitySettings) {
            ModalBottomSheet(onDismissRequest = { showQualitySettings = false },
            shape = SonaUi.sheetShape,
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
                QualityQuickSettings(
                    preferred = settings.audioQuality,
                    actual = audioInfo,
                    availableQualities = buildSet {
                        add("128")
                        addAll(song.qualityHashes.keys)
                        audioInfo?.quality?.let(::add)
                    },
                    onSelect = {
                        showQualitySettings = false
                        onSelectAudioQuality(it)
                    },
                )
            }
        }
        if (showSpeedSettings) {
            ModalBottomSheet(onDismissRequest = { showSpeedSettings = false },
                shape = SonaUi.sheetShape,
                sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
                SpeedQuickSettings(current = settings.playbackSpeed, onSelect = { speed ->
                    showSpeedSettings = false
                    onUpdateSettings { it.copy(playbackSpeed = speed) }
                })
            }
        }
        if (showSleepTimer) {
            ModalBottomSheet(onDismissRequest = { showSleepTimer = false },
            shape = SonaUi.sheetShape,
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
                SleepTimerSheet(
                    remainingMs = sleepTimerRemainingMs,
                    totalMs = sleepTimerTotalMs,
                    waitingForTrackEnd = sleepWaitingForTrackEnd,
                    activeFinishCurrent = sleepFinishCurrent,
                    onStart = onStartSleepTimer,
                    onCancel = onCancelSleepTimer,
                )
            }
        }
        if (showEffectSettings) {
            ModalBottomSheet(onDismissRequest = { showEffectSettings = false },
                shape = SonaUi.sheetShape,
                sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
                EffectQuickSettings(
                    preferred = settings.audioEffect,
                    availableEffects = buildSet {
                        addAll(song.qualityHashes.keys)
                        if (song.hash.isNotBlank()) {
                            AudioEffectMode.entries.filter { it.canGenerateFromOriginal }.forEach { add(it.apiValue) }
                        }
                    },
                    onSelect = {
                        showEffectSettings = false
                        onSelectAudioEffect(it)
                    },
                )
            }
        }
    } // PlayerBackdrop also scopes its settings sheets to the cover palette.
}

@Composable
private fun PlayerContentPager(
    uiState: PlayerUiState,
    lyricClockRunning: Boolean,
    pagerState: PagerState,
    song: Song,
    lyrics: List<LyricLine>,
    lyricsLoading: Boolean,
    lyricsError: String?,
    playbackSourceLabel: String,
    positionMs: Long,
    settings: SonaSettings,
    audioInfo: PlaybackAudioInfo?,
    controlsVisible: Boolean,
    sourceRowInPage: Boolean,
    topInset: androidx.compose.ui.unit.Dp,
    bottomInset: androidx.compose.ui.unit.Dp,
    modifier: Modifier,
    coverDragModifier: Modifier,
    coverModifier: Modifier,
    accentScheme: androidx.compose.material3.ColorScheme,
    onOpenQualitySettings: () -> Unit,
    onOpenLyricSettings: () -> Unit,
    onOpenEffectSettings: () -> Unit,
    onOpenArtist: () -> Unit,
    onOpenArtistIdentity: ((SongArtist) -> Unit)?,
    onOpenArtistName: (String) -> Unit,
    onOpenAlbum: () -> Unit,
    onUpdateSettings: ((SonaSettings) -> SonaSettings) -> Unit,
    onSeek: (Long) -> Unit,
) {
    HorizontalPager(state = pagerState, modifier = modifier) { page ->
        when (page) {
            0 -> SongDetailPage(
                scrollState = uiState.infoScroll,
                song = song,
                settings = settings,
                audioInfo = audioInfo,
                accentScheme = accentScheme,
                onUpdateSettings = onUpdateSettings,
                onOpenEffectSettings = onOpenEffectSettings,
                onOpenQualitySettings = onOpenQualitySettings,
                onOpenArtist = onOpenArtist,
                onOpenArtistIdentity = onOpenArtistIdentity,
                onOpenArtistName = onOpenArtistName,
                onOpenAlbum = onOpenAlbum,
                topInset = topInset,
                bottomInset = bottomInset,
            )
            1 -> NowPlayingPage(
                song = song,
                dragModifier = coverDragModifier,
                coverModifier = coverModifier,
                onOpenArtist = onOpenArtist,
                onOpenArtistName = onOpenArtistName,
                onOpenAlbum = onOpenAlbum,
                topInset = topInset,
                bottomInset = bottomInset,
            )
            else -> LyricsPage(
                state = uiState.lyrics,
                isPlaying = lyricClockRunning,
                settings = settings,
                lyrics = lyrics,
                positionMs = positionMs,
                isLoading = lyricsLoading,
                error = lyricsError,
                controlsVisible = controlsVisible,
                sourceRowInPage = sourceRowInPage,
                topInset = topInset,
                bottomInset = bottomInset,
                onOpenSettings = onOpenLyricSettings,
                onUpdateSettings = onUpdateSettings,
                onSeek = onSeek,
            )
        }
    }
}

@Composable
private fun PlayerBackdrop(
    song: Song,
    transitionProgress: Float,
    style: PlayerBackdropStyle,
    content: @Composable () -> Unit,
) {
    PlayerArtworkTheme(song.artworkUrl, transitionProgress) {
        Box(Modifier.fillMaxSize()) {
            PlayerArtworkBackdrop(LocalDetailArtwork.current, style = style)
            content()
        }
    }
}

/** 顶栏文字投影：只为在亮封面上保住轮廓，不参与构图。 */
private val HeaderTextShadow = Shadow(
    color = Color.Black.copy(alpha = 0.45f),
    offset = Offset(0f, 1f),
    blurRadius = 6f,
)

@Composable
@OptIn(ExperimentalMaterial3Api::class)
private fun PlayerHeader(song: Song, playbackSourceLabel: String, onClose: () -> Unit, modifier: Modifier = Modifier) {
    // 顶栏本身**不加**底色：底色由背景遮罩的顶部一段连续给出。
    // 之前这里平涂了 12% 黑，和下面的渐变交出一条硬边，读起来就是"顶部色差带"。
    TopAppBar(
        modifier = modifier,
        windowInsets = WindowInsets(0, 0, 0, 0),
        navigationIcon = {
            SonaIconButton(onClick = onClose) {
                Icon(Icons.Rounded.ExpandMore, contentDescription = "收起播放页")
            }
        },
        title = {
            Column {
                // 白色 + 轻微投影：既不改色调（onSurfaceVariant 在白 0.72 叠暖色封面上会泛黄），
                // 也不需要再加一层底色来保可读性。
                Text(
                    "正在播放",
                    style = MaterialTheme.typography.titleLarge.copy(shadow = HeaderTextShadow),
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    playbackSourceLabel.ifBlank { "当前播放队列" },
                    style = MaterialTheme.typography.bodyMedium.copy(shadow = HeaderTextShadow),
                    color = Color.White.copy(alpha = 0.82f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = Color.Transparent,
            scrolledContainerColor = Color.Transparent,
            titleContentColor = Color.White,
            navigationIconContentColor = Color.White,
            actionIconContentColor = Color.White,
        ),
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun NowPlayingPage(
    song: Song,
    dragModifier: Modifier,
    coverModifier: Modifier,
    onOpenArtist: () -> Unit,
    onOpenArtistName: (String) -> Unit,
    onOpenAlbum: () -> Unit,
    topInset: androidx.compose.ui.unit.Dp,
    bottomInset: androidx.compose.ui.unit.Dp,
) {
    val artists = songArtistIdentities(song).map { it.name }.ifEmpty { splitArtistNames(song.artist) }
    Column(
        Modifier.fillMaxSize().then(dragModifier)
            .padding(top = topInset, bottom = bottomInset).padding(horizontal = 16.dp),
    ) {
        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            val coverSize = minOf(maxWidth, maxHeight, 420.dp).coerceAtLeast(0.dp)
            Surface(
                modifier = Modifier.size(coverSize).then(coverModifier),
                // 播放页封面是"浮在封面派生背景上"的大卡片：无投影、比列表小图更大的圆角。
                shape = SonaUi.shapeOf(SonaUi.radius(34.dp), coverSize),
                tonalElevation = 0.dp,
                shadowElevation = 0.dp,
            ) {
                AlbumArtwork(
                    accent = 0xFF555158,
                    modifier = Modifier.fillMaxSize(),
                    iconScale = 0.52f,
                    artworkUrl = song.artworkUrl,
                    clipCorners = false,
                )
            }
        }
        Column(
            modifier = Modifier.fillMaxWidth().padding(top = 20.dp),
            horizontalAlignment = Alignment.Start,
        ) {
            Text(
                song.title,
                style = MaterialTheme.typography.headlineSmall,
                maxLines = 1,
                modifier = Modifier.fillMaxWidth().testTag("player-song-title").basicMarquee(),
            )
            Text(
                song.artist.ifBlank { "未知歌手" },
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp)
                    .clickable {
                        onOpenArtist()
                    }
                    .basicMarquee(),
            )
            Text(
                song.album.ifBlank { "未知专辑" },
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 2.dp)
                    .clickable(onClick = onOpenAlbum)
                    .basicMarquee(),
            )
        }
    }
}
