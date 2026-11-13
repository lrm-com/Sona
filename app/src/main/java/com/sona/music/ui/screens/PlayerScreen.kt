package com.sona.music.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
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
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.sona.music.data.AudioEffectMode
import com.sona.music.data.AudioQuality
import com.sona.music.data.LyricBackgroundMode
import com.sona.music.data.canGenerateFromOriginal
import com.sona.music.data.songArtistIdentities
import com.sona.music.data.SonaSettings
import com.sona.music.model.LyricLine
import com.sona.music.model.Song
import com.sona.music.model.SongArtist
import com.sona.music.playback.PlaybackAudioInfo
import com.sona.music.ui.components.AlbumArtwork
import com.sona.music.ui.components.AlbumArtworkShape
import com.sona.music.ui.components.rememberPlayerResumed
import com.sona.music.ui.components.PlayerArtworkTheme
import com.sona.music.ui.state.PlayerUiState
import com.sona.music.ui.state.rememberPlayerUiState
import com.sona.music.ui.components.LocalDetailArtwork
import com.sona.music.ui.components.PlayerKeepScreenOn
import com.sona.music.ui.components.rememberPlayerDismissConnection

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

    PlayerKeepScreenOn(settings.keepScreenOn, foreground)
    val resumed = rememberPlayerResumed()
    val canDrag = gesturesEnabled && !showLyricSettings && !showQualitySettings && !showEffectSettings && !showSleepTimer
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
    PlayerBackdrop(
        song = song,
        lyricBackgroundMode = settings.lyricBackgroundMode.takeIf { pagerState.currentPage == 2 },
    ) {
        val immersive = settings.immersivePlayer
        val fullControlsVisible = !(pagerState.currentPage == 2 && settings.hideLyricControls)
        // Measure real controls rather than guessing fixed 96/236dp overlay insets. Text scale,
        // navigation gestures and landscape therefore cannot cover the lyrics/source row.
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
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
                    onOpenQuality = { showQualitySettings = true }, onOpenSleepTimer = { showSleepTimer = true },
                    onOpenSongInfo = onOpenSongActions,
                    canSeek = canSeek,
                    radioModeLabel = radioModeLabel, modeEnabled = modeEnabled, canPrevious = canPrevious,
                )
            }
        }

        if (showLyricSettings) {
            ModalBottomSheet(onDismissRequest = { showLyricSettings = false }) {
                LyricQuickSettings(settings = settings, onUpdate = onUpdateSettings)
            }
        }
        if (showQualitySettings) {
            ModalBottomSheet(onDismissRequest = { showQualitySettings = false }) {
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
        if (showSleepTimer) {
            ModalBottomSheet(onDismissRequest = { showSleepTimer = false }) {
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
            ModalBottomSheet(onDismissRequest = { showEffectSettings = false }) {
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
    lyricBackgroundMode: LyricBackgroundMode?,
    content: @Composable () -> Unit,
) {
    PlayerArtworkTheme(song.artworkUrl) {
        val artwork = LocalDetailArtwork.current
        val background = MaterialTheme.colorScheme.background
        Box(Modifier.fillMaxSize().background(background)) {
            when (lyricBackgroundMode) {
                LyricBackgroundMode.COVER -> artwork.image?.let { bitmap ->
                    Image(bitmap.asImageBitmap(), contentDescription = null, contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize().alpha(0.88f))
                }
                else -> artwork.blurred?.let { bitmap ->
                    Image(bitmap.asImageBitmap(), contentDescription = null, contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize().alpha(0.8f))
                }
            }
            if (lyricBackgroundMode == LyricBackgroundMode.FLUID) {
                val transition = rememberInfiniteTransition(label = "fluidLyricBackdrop")
                val rotation by transition.animateFloat(
                    initialValue = 0f,
                    targetValue = 360f,
                    animationSpec = androidx.compose.animation.core.infiniteRepeatable(
                        animation = tween(24_000, easing = LinearEasing),
                        repeatMode = RepeatMode.Restart,
                    ),
                    label = "fluidLyricBackdropRotation",
                )
                Box(
                    Modifier.fillMaxSize().graphicsLayer {
                        rotationZ = rotation
                        scaleX = 1.8f
                        scaleY = 1.8f
                    }.background(Brush.linearGradient(
                        listOf(
                            artwork.highlight.copy(alpha = 0.34f),
                            artwork.background.copy(alpha = 0.5f),
                            background.copy(alpha = 0.42f),
                            artwork.highlight.copy(alpha = 0.22f),
                        ),
                    )),
                )
            }
            val overlay = when (lyricBackgroundMode) {
                LyricBackgroundMode.COVER -> Brush.verticalGradient(
                    0f to background.copy(alpha = 0.34f),
                    0.5f to background.copy(alpha = 0.58f),
                    1f to background.copy(alpha = 0.94f),
                )
                LyricBackgroundMode.FLUID -> Brush.verticalGradient(
                    0f to background.copy(alpha = 0.48f),
                    0.5f to background.copy(alpha = 0.66f),
                    1f to background.copy(alpha = 0.92f),
                )
                else -> Brush.verticalGradient(
                    0f to background.copy(alpha = 0.22f),
                    0.5f to background.copy(alpha = 0.38f),
                    1f to background.copy(alpha = 0.88f),
                )
            }
            Box(Modifier.fillMaxSize().background(overlay))
            content()
        }
    }
}

@Composable
@OptIn(ExperimentalMaterial3Api::class)
private fun PlayerHeader(song: Song, playbackSourceLabel: String, onClose: () -> Unit, modifier: Modifier = Modifier) {
    TopAppBar(
        modifier = modifier,
        windowInsets = WindowInsets(0, 0, 0, 0),
        navigationIcon = {
            IconButton(onClick = onClose) {
                Icon(Icons.Rounded.ExpandMore, contentDescription = "收起播放页")
            }
        },
        title = {
            Column {
                Text(
                    "正在播放",
                    style = MaterialTheme.typography.titleLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    playbackSourceLabel.ifBlank { "当前播放队列" },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = Color.Transparent,
            scrolledContainerColor = MaterialTheme.colorScheme.surface,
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
                shape = AlbumArtworkShape,
                tonalElevation = 0.dp,
                shadowElevation = 2.dp,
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
