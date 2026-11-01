package com.sona.music.ui.screens

import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.automirrored.rounded.PlaylistPlay
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Cast
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.HighQuality
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconToggleButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.graphicsLayer
import coil.compose.AsyncImage
import coil.request.ImageRequest
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.platform.LocalContext
import com.sona.music.ui.components.detailArtworkUrl
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.sp
import com.sona.music.data.LyricAnimationMode
import com.sona.music.data.AudioEffectMode
import com.sona.music.data.AudioQuality
import com.sona.music.data.canGenerateFromOriginal
import com.sona.music.data.PlaybackMode
import com.sona.music.data.songArtistIdentities
import com.sona.music.data.SonaSettings
import com.sona.music.model.LyricLine
import com.sona.music.model.Song
import com.sona.music.model.SongArtist
import com.sona.music.playback.PlaybackAudioInfo
import com.sona.music.ui.components.ArtistAvatar
import com.sona.music.ui.components.AlbumArtwork
import com.sona.music.ui.components.AlbumArtworkShape
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.runtime.derivedStateOf
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.RenderEffect
import androidx.compose.ui.graphics.TileMode
import com.sona.music.ui.components.TimedLyricParagraph
import com.sona.music.ui.components.rememberLyricPosition
import com.sona.music.ui.components.rememberPlayerResumed
import com.sona.music.ui.components.rememberPlayerMotionEnabled
import com.sona.music.ui.state.hasRealWordTiming
import com.sona.music.ui.state.lyricActivationTime
import com.sona.music.ui.state.lyricDepth
import com.sona.music.ui.state.lyricGap
import com.sona.music.ui.components.softEdges
import com.sona.music.ui.components.PlayerArtworkTheme
import com.sona.music.ui.state.PlayerUiState
import com.sona.music.ui.state.PlayerLyricsState
import com.sona.music.ui.state.rememberPlayerUiState
import com.sona.music.ui.state.rememberPlayerLyricsState
import com.sona.music.ui.components.LocalDetailArtwork
import com.sona.music.ui.components.PlaybackWaveTrack
import com.sona.music.ui.components.PlayerKeepScreenOn
import com.sona.music.ui.components.rememberPlayerDismissConnection
import com.sona.music.ui.components.LocalWavyProgress
import com.sona.music.ui.components.SonaLinearProgressIndicator
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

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
    PlayerBackdrop(song = song) {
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
private fun PlayerBackdrop(song: Song, content: @Composable () -> Unit) {
    PlayerArtworkTheme(song.artworkUrl) {
        val artwork = LocalDetailArtwork.current
        Box(Modifier.fillMaxSize().background(artwork.background)) {
            artwork.blurred?.let { bitmap ->
                Image(bitmap.asImageBitmap(), contentDescription = null, contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize().alpha(0.8f))
            }
            Box(Modifier.fillMaxSize().background(Brush.verticalGradient(
                0f to artwork.background.copy(alpha = 0.22f),
                0.5f to artwork.background.copy(alpha = 0.38f),
                1f to artwork.background.copy(alpha = 0.88f),
            )))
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

@Composable
private fun SongDetailPage(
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
                AlbumArtwork(0xFF555158, Modifier.size(58.dp), iconScale = 0.46f, artworkUrl = song.artworkUrl)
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
    val tileColor by animateColorAsState(
        if (selected) highlight else Color.White.copy(alpha = 0.09f),
        animationSpec = tween(180), label = "featureTileColor",
    )
    Surface(
        onClick = onClick,
        modifier = modifier.heightIn(min = 72.dp).semantics {
            if (toggle) stateDescription = if (selected) "已开启" else "已关闭"
        },
        shape = RoundedCornerShape(20.dp),
        color = tileColor,
        contentColor = if (selected) accentScheme.onPrimary else Color.White,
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
        shape = RoundedCornerShape(22.dp),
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
) {
    val activeIndex = lyrics.indexOfLast { lyricActivationTime(it) <= positionMs }.coerceAtLeast(0)
    // The indicator belongs immediately before this lyric, not at the viewport's bottom.
    val gapBeforeIndex = lyricGap(lyrics, positionMs)?.nextIndex ?: -1
    val listState = state.list
    val framePosition = rememberLyricPosition(positionMs, isPlaying, lyrics)
    val motion = rememberPlayerMotionEnabled() && settings.lyricAnimationMode == LyricAnimationMode.AUTO
    val density = LocalDensity.current
    val blurEffects: List<RenderEffect?> = remember(density.density) {
        if (Build.VERSION.SDK_INT >= 31) listOf(null) + (1..4).map { step ->
            val radius = with(density) { (step * 0.45f).dp.toPx() }
            BlurEffect(radius, radius, TileMode.Decal)
        } else List(5) { null }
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
    LaunchedEffect(activeIndex, lyrics, state.followPlayback, viewportHeight) {
        if (state.followPlayback && !userDragging && lyrics.isNotEmpty() && activeIndex in lyrics.indices) {
            val target = (viewportHeight * 0.38f - activeHeight / 2f).coerceAtLeast(0f)
            val centerOffset = -target.roundToInt()
            programmaticScroll = true
            try {
                val visible = listState.layoutInfo.visibleItemsInfo.firstOrNull { it.index == activeIndex }
                if (!motion) listState.scrollToItem(activeIndex, centerOffset)
                else if (visible != null) listState.animateScrollBy(visible.offset - target,
                    animationSpec = spring(dampingRatio = 0.95f, stiffness = 180f))
                else listState.animateScrollToItem(activeIndex, centerOffset)
            } finally {
                programmaticScroll = false
            }
        }
    }

    Column(Modifier.fillMaxSize()) {
        Box(Modifier.weight(1f).fillMaxWidth()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize().testTag("player-lyrics")
                .softEdges(top = 24.dp, bottom = 32.dp, blur = settings.lyricBlur && motion && state.followPlayback),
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
                    Text(
                        error ?: "暂无歌词",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = settings.lyricFontSize.sp,
                        modifier = Modifier.fillMaxWidth().padding(top = 72.dp),
                        textAlign = if (settings.lyricCentered) TextAlign.Center else TextAlign.Start,
                    )
                }
            }
            itemsIndexed(lyrics) { index, line ->
                val active = index == activeIndex
                val animatedColor = MaterialTheme.colorScheme.onBackground
                val focusAmount by animateFloatAsState(if (active) 1f else 0f,
                    animationSpec = tween(if (motion) 220 else 0), label = "lyricFocus")
                val tapBackground by animateColorAsState(
                    targetValue = if (index == tappedIndex) MaterialTheme.colorScheme.onSurface.copy(alpha = 0.16f) else Color.Transparent,
                    animationSpec = tween(180),
                    label = "lyricTapBackground",
                )
                val highlightColor = MaterialTheme.colorScheme.onBackground
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(tapBackground)
                        .clickable {
                            tappedIndex = index
                            state.followPlayback = true
                            onSeek(lyricActivationTime(line))
                        }
                        .heightIn(min = 48.dp)
                        .padding(horizontal = 10.dp, vertical = 3.dp)
                        .animateContentSize(animationSpec = spring(stiffness = Spring.StiffnessMediumLow))
                        .graphicsLayer {
                            val item = listState.layoutInfo.visibleItemsInfo.firstOrNull { it.index == index }
                            val height = listState.layoutInfo.viewportSize.height.toFloat().coerceAtLeast(1f)
                            val distance = item?.let { kotlin.math.abs(it.offset + it.size / 2f - height * 0.38f) / (height * 0.5f) } ?: 1f
                            val depth = lyricDepth(distance, false, !state.followPlayback,
                                settings.lyricFade, settings.lyricDistant, settings.lyricBlur && motion)
                            val inactiveAlpha = if (state.followPlayback) minOf(depth.alpha, 0.48f) else depth.alpha
                            alpha = inactiveAlpha + (1f - inactiveAlpha) * focusAmount
                            val depthScale = depth.scale + (1f - depth.scale) * focusAmount
                            scaleX = if (motion) depthScale else 1f
                            scaleY = if (motion) depthScale else 1f
                            renderEffect = blurEffects[if (active) 0 else (depth.blurStep * (1f - focusAmount)).roundToInt()]
                            transformOrigin = androidx.compose.ui.graphics.TransformOrigin(
                                if (settings.lyricCentered) 0.5f else 0f,
                                0.5f,
                            )
                        },
                    horizontalAlignment = if (settings.lyricCentered) Alignment.CenterHorizontally else Alignment.Start,
                ) {
                    AnimatedVisibility(
                        visible = index == gapBeforeIndex,
                        enter = fadeIn(tween(180)) + expandVertically(tween(220)),
                        exit = fadeOut(tween(140)) + shrinkVertically(tween(220)),
                    ) {
                        // Keep the same row index and scroll anchor as the following lyric.
                        LyricGapIndicator(
                            position = { framePosition.value },
                            modifier = Modifier.padding(bottom = 4.dp).testTag("lyric-gap-indicator"),
                        )
                    }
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
                            centered = settings.lyricCentered,
                        )
                    } else {
                        Text(
                            text = line.text,
                            color = animatedColor,
                            fontSize = settings.lyricFontSize.sp,
                            lineHeight = (settings.lyricFontSize + 4).sp,
                            fontWeight = FontWeight(settings.lyricFontWeight),
                            textAlign = if (settings.lyricCentered) TextAlign.Center else TextAlign.Start,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    AnimatedVisibility(
                        visible = showTranslation && !line.translation.isNullOrBlank(),
                        enter = fadeIn(tween(180)) + expandVertically(tween(220)),
                        exit = fadeOut(tween(140)) + shrinkVertically(tween(220)),
                    ) {
                        Text(
                            text = line.translation.orEmpty(),
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = if (active) 0.82f else 0.52f),
                            fontSize = (settings.lyricFontSize - 5).coerceAtLeast(14).sp,
                            lineHeight = (settings.lyricFontSize - 2).coerceAtLeast(18).sp,
                            textAlign = if (settings.lyricCentered) TextAlign.Center else TextAlign.Start,
                            modifier = Modifier.fillMaxWidth().padding(top = 1.dp),
                        )
                    }
                    AnimatedVisibility(
                        visible = showRomanization && !line.romanization.isNullOrBlank(),
                        enter = fadeIn(tween(180)) + expandVertically(tween(220)),
                        exit = fadeOut(tween(140)) + shrinkVertically(tween(220)),
                    ) {
                        Text(
                            text = line.romanization.orEmpty(),
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = if (active) 0.76f else 0.48f),
                            fontSize = (settings.lyricFontSize - 6).coerceAtLeast(13).sp,
                            lineHeight = (settings.lyricFontSize - 2).coerceAtLeast(18).sp,
                            textAlign = if (settings.lyricCentered) TextAlign.Center else TextAlign.Start,
                            modifier = Modifier.fillMaxWidth().padding(top = 1.dp),
                        )
                    }
                }
            }
        }
        }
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
            Modifier.weight(1f).heightIn(min = 48.dp).clip(RoundedCornerShape(12.dp))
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

@Composable
private fun FullControls(
    song: Song,
    isPlaying: Boolean,
    positionMs: Long,
    durationMs: Long,
    onToggle: () -> Unit,
    onSeek: (Long) -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onQueue: () -> Unit,
    playbackMode: PlaybackMode,
    onCyclePlaybackMode: () -> Unit,
    onOpenQuality: () -> Unit,
    onOpenSleepTimer: () -> Unit,
    onOpenSongInfo: () -> Unit,
    canSeek: Boolean,
    radioModeLabel: String?, modeEnabled: Boolean, canPrevious: Boolean,
) {
    Column(
        modifier = Modifier.fillMaxWidth().testTag("player-controls").padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        PlayerSeekControls(song, isPlaying, positionMs, durationMs, onSeek, canSeek)
        MainTransport(isPlaying, onToggle, onPrevious, onNext, canPrevious, modeEnabled)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            PlayerIcon(
                if (radioModeLabel == null) playbackMode.icon else Icons.Rounded.Radio,
                radioModeLabel?.let { "$it · 切换电台模式" } ?: playbackMode.label,
                onCyclePlaybackMode,
                enabled = modeEnabled,
                tint = if (playbackMode == PlaybackMode.SEQUENCE) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.primary,
            )
            PlayerIcon(Icons.Rounded.Timer, "自动关闭", onOpenSleepTimer)
            PlayerIcon(Icons.Rounded.HighQuality, "偏好音质", onOpenQuality)
            PlayerIcon(Icons.AutoMirrored.Rounded.QueueMusic, "播放列表", onQueue)
            PlayerIcon(Icons.Rounded.Info, "歌曲信息", onOpenSongInfo)
        }
    }
}

/** One native seek component for normal AND immersive modes. */
@Composable
internal fun PlayerSeekControls(song: Song, isPlaying: Boolean, positionMs: Long, durationMs: Long, onSeek: (Long) -> Unit, canSeek: Boolean = true) {
    var seekPositionMs by remember(song.id) { mutableFloatStateOf(0f) }
    var isSeeking by remember(song.id) { mutableStateOf(false) }
    val knownDurationMs = durationMs.coerceAtLeast(0L)
    val shownPositionMs = if (isSeeking) seekPositionMs.toLong() else positionMs
    val sliderMax = knownDurationMs.coerceAtLeast(1L).toFloat()
    val progressFraction = if (sliderMax > 0f) {
        shownPositionMs.coerceIn(0L, knownDurationMs.coerceAtLeast(1L)).toFloat() / sliderMax
    } else 0f
    val useWavyProgress = LocalWavyProgress.current && knownDurationMs > 0L
    PlayerProgressSlider(
        value = progressFraction,
        enabled = canSeek && knownDurationMs > 0L,
        wavy = useWavyProgress,
        playing = isPlaying,
        onValueChange = { fraction ->
            isSeeking = true
            seekPositionMs = sliderMax * fraction
        },
        onValueChangeFinished = {
            onSeek(seekPositionMs.toLong())
            isSeeking = false
        },
    )
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(formatPlaybackTime(shownPositionMs), color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            if (knownDurationMs > 0L) formatPlaybackTime(knownDurationMs) else song.duration,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PlayerProgressSlider(
    value: Float,
    enabled: Boolean,
    wavy: Boolean,
    playing: Boolean,
    onValueChange: (Float) -> Unit,
    onValueChangeFinished: () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val activeColor = if (enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.42f)
    // Native Slider reserves half the thumb at either end. Widen the native control,
    // not its painted track, so visible endpoints meet the 16dp content guides.
    BoxWithConstraints(Modifier.fillMaxWidth()) {
    Slider(
        value = value.coerceIn(0f, 1f),
        onValueChange = { onValueChange(it.coerceIn(0f, 1f)) },
        modifier = Modifier.requiredWidth(maxWidth + 4.dp).align(Alignment.Center).heightIn(min = 48.dp),
        enabled = enabled,
        valueRange = 0f..1f,
        onValueChangeFinished = onValueChangeFinished,
        interactionSource = interactionSource,
        thumb = {
            Box(Modifier.size(width = 4.dp, height = 24.dp).clip(RoundedCornerShape(percent = 50)).background(activeColor))
        },
        track = { sliderState ->
            PlaybackWaveTrack(
                fraction = sliderState.value,
                playing = playing,
                wavy = wavy,
                // Track-slot width already excludes the thumb. Its origin is the native
                // minimum thumb center, including RTL; no overlay or manual thumb offset.
                modifier = Modifier.fillMaxWidth().height(24.dp).testTag("player-progress-track"),
                thumbGapDp = 5f,
                color = activeColor,
            )
        },
    )
    }
}

private fun formatPlaybackTime(milliseconds: Long): String {
    val seconds = (milliseconds.coerceAtLeast(0L) / 1000L)
    return "%02d:%02d".format(seconds / 60L, seconds % 60L)
}

private fun splitArtistNames(value: String): List<String> =
    value
        .split(" / ", "/", "、", "，", ",", "&", " feat. ", " ft. ")
        .map { it.trim() }
        .filter { it.isNotBlank() }
        .distinct()
        .ifEmpty { listOf(value.ifBlank { "未知歌手" }) }

@Composable
private fun CoreTransport(
    song: Song,
    isPlaying: Boolean,
    positionMs: Long,
    durationMs: Long,
    onToggle: () -> Unit,
    onSeek: (Long) -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    canSeek: Boolean,
    canPrevious: Boolean, transportEnabled: Boolean,
) {
    Column(
        modifier = Modifier.fillMaxWidth().testTag("player-controls").padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        PlayerSeekControls(song, isPlaying, positionMs, durationMs, onSeek, canSeek)
        MainTransport(isPlaying, onToggle, onPrevious, onNext, canPrevious, transportEnabled)
    }
}

@Composable
private fun MainTransport(
    isPlaying: Boolean,
    onToggle: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    canPrevious: Boolean = true,
    transportEnabled: Boolean = true,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        FilledTonalIconButton(onClick = onPrevious, enabled = canPrevious && transportEnabled, modifier = Modifier.size(68.dp)) {
            Icon(Icons.Rounded.SkipPrevious, contentDescription = "上一首", modifier = Modifier.size(36.dp))
        }
        FilledIconButton(onClick = onToggle, enabled = transportEnabled, modifier = Modifier.size(88.dp)) {
            AnimatedContent(
                targetState = isPlaying,
                transitionSpec = {
                    (fadeIn(tween(140)) + scaleIn(tween(180), initialScale = 0.72f)) togetherWith
                        (fadeOut(tween(100)) + scaleOut(tween(140), targetScale = 0.72f))
                },
                label = "playPauseToggle",
            ) { playing ->
                Icon(
                    if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = if (playing) "暂停" else "播放",
                    modifier = Modifier.size(52.dp),
                )
            }
        }
        FilledTonalIconButton(onClick = onNext, enabled = transportEnabled, modifier = Modifier.size(68.dp)) {
            Icon(Icons.Rounded.SkipNext, contentDescription = "下一首", modifier = Modifier.size(36.dp))
        }
    }
}

@Composable
private fun PlayerIcon(
    icon: ImageVector,
    description: String,
    onClick: () -> Unit = {},
    iconSize: Int = 28,
    tint: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    enabled: Boolean = true,
) {
    IconButton(onClick = onClick, enabled = enabled) {
        Icon(icon, contentDescription = description, tint = tint, modifier = Modifier.size(iconSize.dp))
    }
}

private val PlaybackMode.icon: ImageVector
    get() = when (this) {
        PlaybackMode.SEQUENCE -> Icons.AutoMirrored.Rounded.PlaylistPlay
        PlaybackMode.LIST_LOOP -> Icons.Rounded.Repeat
        PlaybackMode.SINGLE_LOOP -> Icons.Rounded.RepeatOne
        PlaybackMode.SHUFFLE -> Icons.Rounded.Shuffle
    }

private val PlaybackMode.label: String
    get() = when (this) {
        PlaybackMode.SEQUENCE -> "顺序播放"
        PlaybackMode.LIST_LOOP -> "列表循环"
        PlaybackMode.SINGLE_LOOP -> "单曲循环"
        PlaybackMode.SHUFFLE -> "随机播放"
    }

@Composable
private fun QualityQuickSettings(
    preferred: AudioQuality,
    actual: PlaybackAudioInfo?,
    availableQualities: Set<String>,
    onSelect: (AudioQuality) -> Unit,
) {
    Column(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 16.dp)) {
        Text(
            "偏好音质",
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.padding(bottom = 4.dp),
        )
        actual?.let {
            Text(
                "当前播放：${it.label} · ${it.detail}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 4.dp),
            )
        }
        AudioQuality.entries.forEach { quality ->
            val available = quality.apiValue in availableQualities
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .alpha(if (available) 1f else 0.42f)
                    .clickable(enabled = available) { onSelect(quality) },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                RadioButton(
                    selected = preferred == quality,
                    onClick = { if (available) onSelect(quality) },
                    enabled = available,
                )
                Column(Modifier.padding(start = 8.dp)) {
                    Text(quality.label, style = MaterialTheme.typography.titleMedium)
                    Text(
                        when {
                            actual?.quality == quality.apiValue -> "正在使用"
                            !available -> "当前歌曲不可用"
                            preferred == quality -> "已设为偏好"
                            else -> "可用"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun EffectQuickSettings(
    preferred: AudioEffectMode,
    availableEffects: Set<String>,
    onSelect: (AudioEffectMode) -> Unit,
) {
    Column(
        Modifier
            .fillMaxWidth()
            .heightIn(max = 650.dp)
            .verticalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 16.dp),
    ) {
        Text(
            "音效",
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.padding(bottom = 4.dp),
        )
        AudioEffectMode.entries.forEach { effect ->
            val available = effect == AudioEffectMode.ORIGINAL || effect.apiValue in availableEffects
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .alpha(if (available) 1f else 0.42f)
                    .clickable(enabled = available) { onSelect(effect) },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                RadioButton(
                    selected = preferred == effect,
                    onClick = { if (available) onSelect(effect) },
                    enabled = available,
                )
                Column(Modifier.padding(start = 8.dp)) {
                    Text(effect.label, style = MaterialTheme.typography.titleMedium)
                    Text(
                        when {
                            !available -> "当前歌曲不可用"
                            preferred == effect -> "已设为偏好"
                            else -> "可用"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun SleepTimerSheet(
    remainingMs: Long?,
    totalMs: Long?,
    waitingForTrackEnd: Boolean,
    activeFinishCurrent: Boolean,
    onStart: (Long, Boolean) -> Unit,
    onCancel: () -> Unit,
) {
    val active = remainingMs != null || waitingForTrackEnd
    var durationMinutes by remember { mutableFloatStateOf(30f) }
    var finishCurrent by remember(activeFinishCurrent, active) { mutableStateOf(activeFinishCurrent) }
    val activeMaximum = (totalMs?.toFloat()?.div(60_000f) ?: 1f).coerceAtLeast(1f)
    val sliderValue = if (active) {
        (remainingMs?.toFloat()?.div(60_000f) ?: 0f).coerceIn(0f, activeMaximum)
    } else durationMinutes
    Column(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 16.dp)) {
        Text("自动关闭", style = MaterialTheme.typography.titleLarge)
        Text(
            when {
                waitingForTrackEnd -> "倒计时结束，听完当前歌曲后停止"
                remainingMs != null -> "剩余 ${formatSleepDuration(remainingMs)}"
                else -> "${durationMinutes.roundToInt()} 分钟"
            },
            style = MaterialTheme.typography.titleMedium,
            color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(top = 16.dp),
        )
        Slider(
            value = sliderValue,
            onValueChange = { durationMinutes = it },
            valueRange = if (active) 0f..activeMaximum else 5f..180f,
            steps = if (active) 0 else 34,
            enabled = !active,
            modifier = Modifier.padding(top = 8.dp),
        )
        FilledTonalButton(
            onClick = {
                if (active) onCancel()
                else onStart(durationMinutes.roundToInt() * 60_000L, finishCurrent)
            },
        ) {
            Text(if (active) "停止" else "开始")
        }
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text("听完当前歌曲停止", style = MaterialTheme.typography.titleMedium)
                Text(
                    "倒计时结束时若仍在播放，则等待这一首播完再停止。",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Switch(
                checked = if (active) activeFinishCurrent else finishCurrent,
                onCheckedChange = { finishCurrent = it },
                enabled = !active,
            )
        }
    }
}

private fun formatSleepDuration(milliseconds: Long): String {
    val totalSeconds = (milliseconds.coerceAtLeast(0L) + 999L) / 1000L
    val hours = totalSeconds / 3600L
    val minutes = (totalSeconds % 3600L) / 60L
    val seconds = totalSeconds % 60L
    return if (hours > 0) "%d:%02d:%02d".format(hours, minutes, seconds)
    else "%02d:%02d".format(minutes, seconds)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LyricQuickSettings(
    settings: SonaSettings,
    onUpdate: ((SonaSettings) -> SonaSettings) -> Unit,
) {
    var showHighlightSheet by remember { mutableStateOf(false) }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
    ) {
        Text("歌词设置", style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(12.dp))
        SliderSetting(
            title = "字体大小",
            valueLabel = settings.lyricFontSize.toString(),
            value = settings.lyricFontSize.toFloat(),
            range = 16f..36f,
            onValueChange = { value -> onUpdate { it.copy(lyricFontSize = value.roundToInt()) } },
        )
        SwitchSetting(
            title = "居中显示",
            checked = settings.lyricCentered,
            onCheckedChange = { enabled -> onUpdate { it.copy(lyricCentered = enabled) } },
        )
        SliderSetting(
            title = "字体粗细",
            valueLabel = settings.lyricFontWeight.toString(),
            value = settings.lyricFontWeight.toFloat(),
            range = 300f..800f,
            steps = 4,
            onValueChange = { value ->
                val rounded = (value / 100f).roundToInt() * 100
                onUpdate { it.copy(lyricFontWeight = rounded.coerceIn(300, 800)) }
            },
        )
        SwitchSetting(
            title = "歌词视图模糊",
            subtitle = "轻微模糊非当前行",
            checked = settings.lyricBlur,
            onCheckedChange = { enabled -> onUpdate { it.copy(lyricBlur = enabled) } },
        )
        SwitchSetting(
            title = "淡出效果",
            subtitle = "非当前行按距离降低透明度",
            checked = settings.lyricFade,
            onCheckedChange = { enabled -> onUpdate { it.copy(lyricFade = enabled) } },
        )
        SwitchSetting(
            title = "远离视野",
            subtitle = "非当前行按距离缩小",
            checked = settings.lyricDistant,
            onCheckedChange = { enabled -> onUpdate { it.copy(lyricDistant = enabled) } },
        )
        HorizontalDivider(Modifier.padding(vertical = 8.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { showHighlightSheet = true }
                .padding(vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text("逐字高亮", style = MaterialTheme.typography.titleMedium)
                Text(
                    if (settings.lyricAnimationMode == LyricAnimationMode.AUTO) "自动" else "关闭",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Icon(Icons.Rounded.ChevronRight, contentDescription = "逐字高亮")
        }
        SwitchSetting(
            title = "隐藏歌词界面控制面板",
            checked = settings.hideLyricControls,
            onCheckedChange = { enabled -> onUpdate { it.copy(hideLyricControls = enabled) } },
        )
        Text(
            "歌词源 · 酷狗",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 12.dp),
        )
    }
    if (showHighlightSheet) {
        ModalBottomSheet(onDismissRequest = { showHighlightSheet = false }) {
            Column(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 16.dp)) {
                Text("逐字高亮", style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(bottom = 4.dp))
                LyricAnimationMode.entries.forEach { mode ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clickable {
                                onUpdate { it.copy(lyricAnimationMode = mode) }
                                showHighlightSheet = false
                            },
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(
                            selected = settings.lyricAnimationMode == mode,
                            onClick = {
                                onUpdate { it.copy(lyricAnimationMode = mode) }
                                showHighlightSheet = false
                            },
                        )
                        Text(
                            if (mode == LyricAnimationMode.AUTO) "自动" else "关闭",
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.padding(start = 8.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SliderSetting(
    title: String,
    valueLabel: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    steps: Int = 0,
    onValueChange: (Float) -> Unit,
) {
    Column(Modifier.fillMaxWidth().padding(vertical = 10.dp)) {
        Row(Modifier.fillMaxWidth()) {
            Text(title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
            Text(valueLabel, style = MaterialTheme.typography.titleMedium)
        }
        Slider(value = value, onValueChange = onValueChange, valueRange = range, steps = steps)
    }
}

@Composable
private fun SwitchSetting(
    title: String,
    subtitle: String? = null,
    checked: Boolean,
    enabled: Boolean = true,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            if (subtitle != null) {
                Text(subtitle, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Switch(checked = checked, enabled = enabled, onCheckedChange = onCheckedChange)
    }
}
