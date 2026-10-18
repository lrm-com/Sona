package com.sona.music.ui.screens

import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.AnimatedContent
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
import com.sona.music.ui.theme.SonaTypography
import com.sona.music.ui.theme.isSonaDarkTheme
import com.sona.music.ui.theme.m3ColorScheme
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import com.sona.music.ui.components.detailArtworkUrl
import com.sona.music.ui.components.SheetPullDownPolicy
import androidx.compose.ui.graphics.Color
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
import com.sona.music.data.SonaSettings
import com.sona.music.model.LyricLine
import com.sona.music.model.Song
import com.sona.music.playback.PlaybackAudioInfo
import com.sona.music.ui.components.AlbumArtwork
import com.sona.music.ui.components.LocalWavyProgress
import com.sona.music.ui.components.WaveProgressTrack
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
    onDragStart: () -> Unit = {},
    onDrag: (Float) -> Unit = {},
    onDragEnd: () -> Unit = {},
    /** 播放页当前偏移（px）：嵌套滚动用它判断是否需要优先回位。 */
    sheetOffsetPx: () -> Float = { 0f },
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
) {
    val pagerState = rememberPagerState(initialPage = 1, pageCount = { 3 })
    var showLyricSettings by remember { mutableStateOf(false) }
    var showQualitySettings by remember { mutableStateOf(false) }
    var showEffectSettings by remember { mutableStateOf(false) }
    var showSleepTimer by remember { mutableStateOf(false) }

    // 保持亮屏：仅完整播放页处于前台时生效（暂停也有效）；收起或进入后台时释放。
    // 用窗口 FLAG_KEEP_SCREEN_ON，不需要 WAKE_LOCK 权限；进程前台/后台由生命周期感知。
    val keepScreenOnView = LocalView.current
    val keepScreenOnLifecycle = androidx.compose.ui.platform.LocalLifecycleOwner.current
    DisposableEffect(keepScreenOnView, keepScreenOnLifecycle, settings.keepScreenOn) {
        val window = (keepScreenOnView.context as? android.app.Activity)?.window
        var screenOnWhilePaused = false
        fun applyKeepScreenOn(enabled: Boolean) {
            if (window != null) {
                if (enabled) {
                    window.addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                } else {
                    window.clearFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                }
            }
            keepScreenOnView.keepScreenOn = enabled
        }
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            when (event) {
                androidx.lifecycle.Lifecycle.Event.ON_STOP -> {
                    // 进入后台：立即释放，避免无窗口可见时仍保持亮屏。
                    screenOnWhilePaused = settings.keepScreenOn
                    applyKeepScreenOn(false)
                }
                androidx.lifecycle.Lifecycle.Event.ON_START -> {
                    if (screenOnWhilePaused && settings.keepScreenOn) {
                        applyKeepScreenOn(true)
                    }
                }
                else -> Unit
            }
        }
        applyKeepScreenOn(settings.keepScreenOn)
        keepScreenOnLifecycle.lifecycle.addObserver(observer)
        onDispose {
            keepScreenOnLifecycle.lifecycle.removeObserver(observer)
            applyKeepScreenOn(false)
        }
    }

    BackHandler(onBack = onClose)
    PlayerBackdrop(
        song = song,
        settings = settings,
        modifier = Modifier,
    ) {
        val immersive = settings.immersivePlayer
        val lyricsPage = pagerState.currentPage == 2
        val fullControlsVisible = !(lyricsPage && settings.hideLyricControls)
        // Keep these reserved areas stable across all three pages. 沉浸模式
        // changes control visibility, not the content coordinate system.
        val topInset = 96.dp
        val bottomInset = if (fullControlsVisible) 236.dp else 72.dp

        Box(Modifier.fillMaxSize()) {
            PlayerContentPager(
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
                topInset = topInset,
                bottomInset = bottomInset,
                onOpenLyricSettings = { showLyricSettings = true },
                onOpenEffectSettings = { showEffectSettings = true },
                onOpenArtist = onOpenArtist,
                onOpenArtistName = onOpenArtistName,
                onOpenAlbum = onOpenAlbum,
                onUpdateSettings = onUpdateSettings,
                onSeek = onSeek,
                onDragStart = onDragStart,
                onDrag = onDrag,
                onDragEnd = onDragEnd,
                sheetOffsetPx = sheetOffsetPx,
            )
            PlayerOverlayControls(
                song = song,
                immersive = immersive,
                fullControlsVisible = fullControlsVisible,
                isPlaying = isPlaying,
                positionMs = positionMs,
                durationMs = durationMs,
                playbackMode = settings.playbackMode,
                playbackSourceLabel = playbackSourceLabel,
                onClose = onClose,
                onDragStart = onDragStart,
                onDrag = onDrag,
                onDragEnd = onDragEnd,
                onToggle = onTogglePlaying,
                onSeek = onSeek,
                onPrevious = onPrevious,
                onNext = onNext,
                onQueue = onQueue,
                onCyclePlaybackMode = onCyclePlaybackMode,
                onOpenQuality = { showQualitySettings = true },
                onOpenSleepTimer = { showSleepTimer = true },
                onOpenSongInfo = onOpenSongActions,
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
}

/**
 * 下滑关闭：垂直拖动时 1:1 跟随手指移动整张播放页（偏移由 SonaApp 持有）。
 * 回调用 rememberUpdatedState 保鲜、pointerInput 用 Unit 作 key，避免拖动导致
 * 的重组重启手势检测器。仅挂在拖动手柄与封面上，不拦截歌词/详情页的滚动。
 */
@Composable
private fun Modifier.swipeDownToClose(
    onDragStart: () -> Unit,
    onDrag: (Float) -> Unit,
    onDragEnd: () -> Unit,
): Modifier {
    val currentOnDragStart by rememberUpdatedState(onDragStart)
    val currentOnDrag by rememberUpdatedState(onDrag)
    val currentOnDragEnd by rememberUpdatedState(onDragEnd)
    return pointerInput(Unit) {
        detectVerticalDragGestures(
            onDragStart = { currentOnDragStart() },
            onVerticalDrag = { change, amount ->
                change.consume()
                currentOnDrag(amount)
            },
            onDragEnd = { currentOnDragEnd() },
            onDragCancel = { currentOnDragEnd() },
        )
    }
}

/**
 * 信息/歌词列表的嵌套滚动：列表优先正常滚动；到顶后继续下拉，
 * 余量转给播放页收起手势（跟手）。播放页已被拖离原位时，上滑优先回位。
 * 不拦截横向翻页；进度条/按钮不在滚动容器内，不受影响。
 */
@Composable
private fun Modifier.pullDownAtTopToClose(
    sheetOffsetPx: () -> Float,
    onDragStart: () -> Unit,
    onDrag: (Float) -> Unit,
    onDragEnd: () -> Unit,
): Modifier {
    val currentOnDragStart by rememberUpdatedState(onDragStart)
    val currentOnDrag by rememberUpdatedState(onDrag)
    val currentOnDragEnd by rememberUpdatedState(onDragEnd)
    val currentOffset by rememberUpdatedState(sheetOffsetPx)
    val connection = remember {
        object : androidx.compose.ui.input.nestedScroll.NestedScrollConnection {
            var dragging = false
            override fun onPreScroll(
                available: androidx.compose.ui.geometry.Offset,
                source: androidx.compose.ui.input.nestedScroll.NestedScrollSource,
            ): androidx.compose.ui.geometry.Offset {
                if (source != androidx.compose.ui.input.nestedScroll.NestedScrollSource.UserInput) {
                    return androidx.compose.ui.geometry.Offset.Zero
                }
                if (SheetPullDownPolicy.shouldRestoreOnPreScroll(available.y, currentOffset())) {
                    if (!dragging) {
                        dragging = true
                        currentOnDragStart()
                    }
                    currentOnDrag(available.y)
                    return androidx.compose.ui.geometry.Offset(0f, available.y)
                }
                return androidx.compose.ui.geometry.Offset.Zero
            }

            override fun onPostScroll(
                consumed: androidx.compose.ui.geometry.Offset,
                available: androidx.compose.ui.geometry.Offset,
                source: androidx.compose.ui.input.nestedScroll.NestedScrollSource,
            ): androidx.compose.ui.geometry.Offset {
                if (source != androidx.compose.ui.input.nestedScroll.NestedScrollSource.UserInput) {
                    return androidx.compose.ui.geometry.Offset.Zero
                }
                if (SheetPullDownPolicy.shouldDragSheetOnPostScroll(available.y, consumed.y, dragging)) {
                    if (!dragging) {
                        dragging = true
                        currentOnDragStart()
                    }
                    currentOnDrag(available.y)
                    return androidx.compose.ui.geometry.Offset(0f, available.y)
                }
                return androidx.compose.ui.geometry.Offset.Zero
            }

            override suspend fun onPreFling(available: androidx.compose.ui.unit.Velocity): androidx.compose.ui.unit.Velocity {
                if (dragging) {
                    dragging = false
                    currentOnDragEnd()
                    // 拖动收起手势吞掉竖直速度，避免列表跟着甩。
                    return androidx.compose.ui.unit.Velocity(0f, available.y)
                }
                return androidx.compose.ui.unit.Velocity.Zero
            }

            override suspend fun onPostFling(
                consumed: androidx.compose.ui.unit.Velocity,
                available: androidx.compose.ui.unit.Velocity,
            ): androidx.compose.ui.unit.Velocity {
                if (dragging) {
                    dragging = false
                    currentOnDragEnd()
                }
                return super.onPostFling(consumed, available)
            }
        }
    }
    return androidx.compose.ui.input.nestedScroll.nestedScroll(connection)
}

@Composable
private fun PlayerDragHandle(
    onClose: () -> Unit,
    onDragStart: () -> Unit,
    onDrag: (Float) -> Unit,
    onDragEnd: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .statusBarsPadding()
            .size(width = 112.dp, height = 32.dp)
            .swipeDownToClose(onDragStart, onDrag, onDragEnd)
            .clickable(onClick = onClose)
            .semantics { contentDescription = "下滑或点按收起播放页" },
        contentAlignment = Alignment.TopCenter,
    ) {
        Box(
            Modifier
                .padding(top = 8.dp)
                .size(width = 40.dp, height = 4.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.35f)),
        )
    }
}

@Composable
private fun PlayerContentPager(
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
    onOpenLyricSettings: () -> Unit,
    onOpenEffectSettings: () -> Unit,
    onOpenArtist: () -> Unit,
    onOpenArtistName: (String) -> Unit,
    onOpenAlbum: () -> Unit,
    onUpdateSettings: ((SonaSettings) -> SonaSettings) -> Unit,
    onSeek: (Long) -> Unit,
    onDragStart: () -> Unit = {},
    onDrag: (Float) -> Unit = {},
    onDragEnd: () -> Unit = {},
    sheetOffsetPx: () -> Float = { 0f },
) {
    HorizontalPager(state = pagerState, modifier = Modifier.fillMaxSize()) { page ->
        when (page) {
            0 -> SongDetailPage(
                song = song,
                settings = settings,
                audioInfo = audioInfo,
                onUpdateSettings = onUpdateSettings,
                onOpenEffectSettings = onOpenEffectSettings,
                onOpenArtist = onOpenArtist,
                onOpenArtistName = onOpenArtistName,
                onOpenAlbum = onOpenAlbum,
                topInset = topInset,
                bottomInset = bottomInset,
                onDragStart = onDragStart,
                onDrag = onDrag,
                onDragEnd = onDragEnd,
                sheetOffsetPx = sheetOffsetPx,
            )
            1 -> NowPlayingPage(
                song = song,
                onDragStart = onDragStart,
                onDrag = onDrag,
                onDragEnd = onDragEnd,
                onOpenArtist = onOpenArtist,
                onOpenArtistName = onOpenArtistName,
                onOpenAlbum = onOpenAlbum,
                topInset = topInset,
                bottomInset = bottomInset,
            )
            else -> LyricsPage(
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
                onDragStart = onDragStart,
                onDrag = onDrag,
                onDragEnd = onDragEnd,
                sheetOffsetPx = sheetOffsetPx,
            )
        }
    }
}

@Composable
private fun PlayerOverlayControls(
    song: Song,
    immersive: Boolean,
    fullControlsVisible: Boolean,
    isPlaying: Boolean,
    positionMs: Long,
    durationMs: Long,
    playbackMode: PlaybackMode,
    playbackSourceLabel: String,
    onClose: () -> Unit,
    onDragStart: () -> Unit = {},
    onDrag: (Float) -> Unit = {},
    onDragEnd: () -> Unit = {},
    onToggle: () -> Unit,
    onSeek: (Long) -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onQueue: () -> Unit,
    onCyclePlaybackMode: () -> Unit,
    onOpenQuality: () -> Unit,
    onOpenSleepTimer: () -> Unit,
    onOpenSongInfo: () -> Unit,
) {
    Box(Modifier.fillMaxSize()) {
        if (!immersive) {
            Box(Modifier.align(Alignment.TopCenter)) { PlayerHeader(song, playbackSourceLabel, onClose) }
        } else {
            Box(
                Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .height(64.dp),
            )
        }
        PlayerDragHandle(
            onClose = onClose,
            onDragStart = onDragStart,
            onDrag = onDrag,
            onDragEnd = onDragEnd,
            modifier = Modifier.align(Alignment.TopCenter),
        )
        Box(Modifier.align(Alignment.BottomCenter)) {
            when {
                !fullControlsVisible -> Unit
                immersive -> CoreTransport(isPlaying, onToggle, onPrevious, onNext)
                else -> {
                    FullControls(
                        song = song,
                        isPlaying = isPlaying,
                        positionMs = positionMs,
                        durationMs = durationMs,
                        onToggle = onToggle,
                        onSeek = onSeek,
                        onPrevious = onPrevious,
                        onNext = onNext,
                        onQueue = onQueue,
                        playbackMode = playbackMode,
                        onCyclePlaybackMode = onCyclePlaybackMode,
                        onOpenQuality = onOpenQuality,
                        onOpenSleepTimer = onOpenSleepTimer,
                        onOpenSongInfo = onOpenSongInfo,
                    )
                }
            }
        }
    }
}

@Composable
private fun PlayerBackdrop(
    song: Song,
    settings: SonaSettings,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val background = MaterialTheme.colorScheme.background
    val accent = Color(song.accent)
    val dark = isSonaDarkTheme(settings)
    // 与 coriander_player 一致：整页配色（含标题/副标题/控件文字色）由当前封面派生，
    // 而不是沿用全局 onSurface —— 换封面时页面观感随之改变。
    // 不在主题设置里强制开启 COVER 时，也能让播放页跟着封面走。
    val coverScheme = remember(song.accent, dark) { m3ColorScheme(accent, dark) }
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(background),
    ) {
        // 封面极小尺寸重采样后放大铺满，产生柔和模糊（全版本一致，
        // 不用 Modifier.blur——它在 Android 11 及以下失效）。
        AsyncImage(
            model = ImageRequest.Builder(LocalContext.current)
                .data(detailArtworkUrl(song.artworkUrl))
                .size(24)
                .crossfade(false)
                .build(),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize().alpha(0.55f),
        )
        // 主色染色：统一成封面色系，向下淡入背景色，替代生硬的纯色覆盖。
        Box(
            Modifier.fillMaxSize().background(
                Brush.verticalGradient(
                    0f to accent.copy(alpha = 0.42f),
                    0.45f to accent.copy(alpha = 0.58f),
                    1f to background,
                ),
            ),
        )
        // 顶部再压一层背景色，保证状态栏/标题区文字对比度。
        Box(
            Modifier.fillMaxSize().background(
                Brush.verticalGradient(
                    0f to background.copy(alpha = 0.55f),
                    0.28f to Color.Transparent,
                ),
            ),
        )
        // 把封面派生的配色注入播放页；背景仍用全局 background，
        // 避免整页被单一色调淹没。
        MaterialTheme(
            colorScheme = coverScheme.copy(background = background, surface = background),
            typography = SonaTypography,
            content = content,
        )
    }
}

@Composable
@OptIn(ExperimentalMaterial3Api::class)
private fun PlayerHeader(song: Song, playbackSourceLabel: String, onClose: () -> Unit, modifier: Modifier = Modifier) {
    TopAppBar(
        modifier = modifier,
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
    onDragStart: () -> Unit = {},
    onDrag: (Float) -> Unit = {},
    onDragEnd: () -> Unit = {},
    onOpenArtist: () -> Unit,
    onOpenArtistName: (String) -> Unit,
    onOpenAlbum: () -> Unit,
    topInset: androidx.compose.ui.unit.Dp,
    bottomInset: androidx.compose.ui.unit.Dp,
) {
    val artists = splitArtistNames(song.artist)
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .padding(top = topInset, bottom = bottomInset)
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center,
    ) {
        val coverSize = minOf(maxWidth, (maxHeight - 100.dp).coerceAtLeast(220.dp), 420.dp)
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Surface(
                modifier = Modifier
                    .size(coverSize)
                    .swipeDownToClose(onDragStart, onDrag, onDragEnd),
                shape = RoundedCornerShape(28.dp),
                tonalElevation = 1.dp,
                shadowElevation = 2.dp,
            ) {
                AlbumArtwork(
                    accent = song.accent,
                    modifier = Modifier.fillMaxSize(),
                    iconScale = 0.52f,
                    artworkUrl = song.artworkUrl,
                    clipCorners = false,
                )
            }
            Column(
                modifier = Modifier.fillMaxWidth().padding(top = 20.dp),
                horizontalAlignment = Alignment.Start,
            ) {
                Text(
                    song.title,
                    style = MaterialTheme.typography.headlineSmall,
                    maxLines = 1,
                    modifier = Modifier.fillMaxWidth().basicMarquee(),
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
                            if (artists.size == 1) onOpenArtist() else onOpenArtistName(artists.first())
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
}

@Composable
private fun SongDetailPage(
    song: Song,
    settings: SonaSettings,
    audioInfo: PlaybackAudioInfo?,
    onUpdateSettings: ((SonaSettings) -> SonaSettings) -> Unit,
    onOpenEffectSettings: () -> Unit,
    onOpenArtist: () -> Unit,
    onOpenArtistName: (String) -> Unit,
    onOpenAlbum: () -> Unit,
    topInset: androidx.compose.ui.unit.Dp,
    bottomInset: androidx.compose.ui.unit.Dp,
    onDragStart: () -> Unit = {},
    onDrag: (Float) -> Unit = {},
    onDragEnd: () -> Unit = {},
    sheetOffsetPx: () -> Float = { 0f },
) {
    val immersive = settings.immersivePlayer
    val artists = splitArtistNames(song.artist)
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(top = topInset, bottom = bottomInset)
            // 列表优先正常滚动；到顶继续下拉 → 收起播放页。
            .pullDownAtTopToClose(sheetOffsetPx, onDragStart, onDrag, onDragEnd)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            FeatureTile(
                icon = Icons.Rounded.WbSunny,
                title = "保持亮屏",
                selected = settings.keepScreenOn,
                onClick = { onUpdateSettings { it.copy(keepScreenOn = !settings.keepScreenOn) } },
                modifier = Modifier.weight(1f),
            )
            FeatureTile(
                icon = Icons.Rounded.Fullscreen,
                title = "沉浸模式",
                selected = immersive,
                onClick = { onUpdateSettings { it.copy(immersivePlayer = !immersive) } },
                modifier = Modifier.weight(1f),
            )
        }
        // 音效是真实功能；DLNA 未实现，不做点击无反应的假按钮。
        FeatureTile(
            icon = Icons.Rounded.GraphicEq,
            title = "音效 · ${settings.audioEffect.label}",
            selected = settings.audioEffect != AudioEffectMode.ORIGINAL,
            onClick = onOpenEffectSettings,
            modifier = Modifier.fillMaxWidth(),
        )
        DetailSection(title = "音频信息") {
            Row(
                modifier = Modifier.fillMaxWidth().clickable(onClick = onOpenEffectSettings),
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
                Icon(Icons.Rounded.ChevronRight, contentDescription = "调整音质音效")
            }
        }
        DetailSection(title = "专辑") {
            Row(
                modifier = Modifier.fillMaxWidth().clickable(onClick = onOpenAlbum),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AlbumArtwork(song.accent, Modifier.size(58.dp), iconScale = 0.46f, artworkUrl = song.artworkUrl)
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
                            if (artists.size == 1) onOpenArtist() else onOpenArtistName(artist)
                        }
                        .padding(vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    AlbumArtwork(song.accent, Modifier.size(48.dp), iconScale = 0.46f, artworkUrl = song.artworkUrl)
                    Column(Modifier.weight(1f).padding(start = 12.dp)) {
                        Text(
                            if (artists.size > 1) "艺术家 ${index + 1}" else "歌曲艺人",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            artist,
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

/**
 * SALT Player 风格的半透明功能键：融入当前封面背景的柔和层次
 * （低透明度前景色 + 细描边），不用全局深色容器实底，避免与封面割裂。
 * 选中态用主题色轻染 + 描边加亮，而不是整块实色。
 */
@Composable
private fun FeatureTile(
    icon: ImageVector,
    title: String,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    onClick: () -> Unit = {},
) {
    val tileColor by animateColorAsState(
        targetValue = if (selected) {
            MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)
        } else {
            MaterialTheme.colorScheme.onSurface.copy(alpha = 0.10f)
        },
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "featureTileColor",
    )
    val tileBorderColor by animateColorAsState(
        targetValue = if (selected) {
            MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
        } else {
            MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f)
        },
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "featureTileBorderColor",
    )
    val tileContentColor by animateColorAsState(
        targetValue = MaterialTheme.colorScheme.onSurface.copy(alpha = if (selected) 1f else 0.92f),
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "featureTileContentColor",
    )
    Box(
        modifier = modifier
            .height(68.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(tileColor)
            .border(1.dp, tileBorderColor, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(
                icon,
                contentDescription = null,
                tint = tileContentColor,
                modifier = Modifier.size(22.dp),
            )
            Text(
                title,
                maxLines = 2,
                style = MaterialTheme.typography.bodyLarge,
                color = tileContentColor,
                lineHeight = 18.sp,
            )
        }
    }
}

/** 信息卡片：与功能键一致的半透明层次，融入封面背景。 */
@Composable
private fun DetailSection(title: String, content: @Composable ColumnScope.() -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))
            .border(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.10f), RoundedCornerShape(16.dp)),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.92f),
            )
            content()
        }
    }
}

@Composable
private fun LyricsPage(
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
    onDragStart: () -> Unit = {},
    onDrag: (Float) -> Unit = {},
    onDragEnd: () -> Unit = {},
    sheetOffsetPx: () -> Float = { 0f },
) {
    val activeIndex = lyrics.indexOfLast { it.timeMs <= positionMs }.coerceAtLeast(0)
    val listState = rememberLazyListState()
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

    // 手动滚动歌词时暂停自动跟随，停手 3 秒后恢复，避免列表和手指抢滚动。
    var followLyrics by remember { mutableStateOf(true) }
    var programmaticScroll by remember { mutableStateOf(false) }
    LaunchedEffect(listState.isScrollInProgress) {
        if (listState.isScrollInProgress) {
            if (!programmaticScroll) followLyrics = false
        } else if (!followLyrics) {
            kotlinx.coroutines.delay(3_000)
            followLyrics = true
        }
    }

    LaunchedEffect(activeIndex, lyrics.size, followLyrics) {
        if (followLyrics && lyrics.isNotEmpty() && activeIndex in lyrics.indices) {
            val centerOffset = -(listState.layoutInfo.viewportSize.height / 3)
            programmaticScroll = true
            try {
                listState.animateScrollToItem(activeIndex, centerOffset)
            } finally {
                programmaticScroll = false
            }
        }
    }

    Box(Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                // 歌词优先正常滚动；到顶继续下拉 → 收起播放页。
                .pullDownAtTopToClose(sheetOffsetPx, onDragStart, onDrag, onDragEnd)
                .padding(
                    top = topInset,
                    bottom = if (controlsVisible) bottomInset + 48.dp else 56.dp,
                )
                // 上下渐隐（SALT Player 式）：靠近视口边缘的歌词淡出，普通/沉浸一致。
                .graphicsLayer { compositingStrategy = androidx.compose.ui.graphics.CompositingStrategy.Offscreen }
                .drawWithContent {
                    drawContent()
                    drawRect(
                        brush = Brush.verticalGradient(
                            0f to Color.Transparent,
                            0.07f to Color.White,
                            0.88f to Color.White,
                            1f to Color.Transparent,
                        ),
                        blendMode = androidx.compose.ui.graphics.BlendMode.DstIn,
                    )
                },
            state = listState,
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 28.dp),
            horizontalAlignment = if (settings.lyricCentered) Alignment.CenterHorizontally else Alignment.Start,
            verticalArrangement = Arrangement.spacedBy(10.dp),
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
                val distance = kotlin.math.abs(index - activeIndex)
                val distantScale = if (settings.lyricDistant && !active) {
                    (1f - distance.coerceAtMost(6) * 0.025f).coerceAtLeast(0.84f)
                } else 1f
                val animatedColor by animateColorAsState(
                    targetValue = MaterialTheme.colorScheme.onBackground.copy(
                        alpha = when {
                            active -> 1f
                            settings.lyricFade -> 0.26f
                            else -> 0.42f
                        },
                    ),
                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                    label = "lyricColor",
                )
                val tapBackground by animateColorAsState(
                    targetValue = if (index == tappedIndex) MaterialTheme.colorScheme.onSurface.copy(alpha = 0.16f) else Color.Transparent,
                    animationSpec = tween(180),
                    label = "lyricTapBackground",
                )
                val highlightColor = MaterialTheme.colorScheme.onBackground
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(if (settings.lyricBlur && !active) Modifier.blur(0.8.dp) else Modifier)
                        .clip(RoundedCornerShape(8.dp))
                        .background(tapBackground)
                        .clickable {
                            tappedIndex = index
                            followLyrics = true
                            onSeek(line.timeMs)
                        }
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                        .animateContentSize(animationSpec = spring(stiffness = Spring.StiffnessMediumLow))
                        .graphicsLayer {
                            scaleX = distantScale
                            scaleY = distantScale
                            transformOrigin = androidx.compose.ui.graphics.TransformOrigin(
                                if (settings.lyricCentered) 0.5f else 0f,
                                0.5f,
                            )
                        },
                    horizontalAlignment = if (settings.lyricCentered) Alignment.CenterHorizontally else Alignment.Start,
                ) {
                    if (
                        active &&
                        settings.lyricAnimationMode == LyricAnimationMode.AUTO &&
                        line.words.isNotEmpty()
                    ) {
                        TimedLyricText(
                            line = line,
                            positionMs = positionMs,
                            baseColor = animatedColor.copy(alpha = 0.34f),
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
                            lineHeight = (settings.lyricFontSize + 3).sp,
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
                            lineHeight = settings.lyricFontSize.sp,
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
                            lineHeight = settings.lyricFontSize.sp,
                            textAlign = if (settings.lyricCentered) TextAlign.Center else TextAlign.Start,
                            modifier = Modifier.fillMaxWidth().padding(top = 1.dp),
                        )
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
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = if (controlsVisible) bottomInset + 2.dp else 10.dp),
        )
    }
}

/**
 * 歌词来源行：位于歌词视口底部、进度条上方。
 * 左侧「歌词 · 酷狗」约 11–12sp、图标同步缩小（保留 40dp+ 点击范围）；
 * 右侧放翻译／音译开关，轻量呈现，减轻视觉重量。
 */
@Composable
private fun LyricSourceRow(
    hasTranslation: Boolean,
    hasRomanization: Boolean,
    showTranslation: Boolean,
    showRomanization: Boolean,
    onToggleTranslation: () -> Unit,
    onToggleRomanization: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth().padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(10.dp))
                .clickable(onClick = onOpenSettings)
                .padding(horizontal = 6.dp)
                .heightIn(min = 40.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                Icons.Rounded.Tune,
                contentDescription = "歌词设置",
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f),
                modifier = Modifier.size(14.dp),
            )
            Text(
                "  歌词 · 酷狗",
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f),
                style = MaterialTheme.typography.labelSmall,
                fontSize = 11.5.sp,
            )
        }
        Spacer(Modifier.weight(1f))
        if (hasTranslation) {
            LyricSourceToggle(
                label = "译",
                active = showTranslation,
                contentDescription = if (showTranslation) "关闭翻译歌词" else "显示翻译歌词",
                onClick = onToggleTranslation,
            )
        }
        if (hasRomanization) {
            LyricSourceToggle(
                label = "音",
                active = showRomanization,
                contentDescription = if (showRomanization) "关闭音译歌词" else "显示音译歌词",
                onClick = onToggleRomanization,
            )
        }
    }
}

@Composable
private fun LyricSourceToggle(
    label: String,
    active: Boolean,
    contentDescription: String,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .padding(start = 2.dp)
            .size(40.dp)
            .clip(CircleShape)
            .background(
                if (active) MaterialTheme.colorScheme.onSurface.copy(alpha = 0.14f) else Color.Transparent,
            )
            .clickable(onClick = onClick)
            .semantics { this.contentDescription = contentDescription },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            fontSize = 11.5.sp,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = if (active) 0.92f else 0.45f),
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TimedLyricText(
    line: LyricLine,
    positionMs: Long,
    baseColor: Color,
    highlightColor: Color,
    fontSize: Int,
    fontWeight: Int,
    centered: Boolean,
) {
    val segments = remember(line) { lyricDisplaySegments(line) }
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (centered) Arrangement.Center else Arrangement.Start,
    ) {
        segments.forEach { word ->
            TimedLyricSegment(
                word = word,
                elapsedMs = positionMs - line.timeMs,
                baseColor = baseColor,
                highlightColor = highlightColor,
                fontSize = fontSize,
                fontWeight = fontWeight,
            )
        }
    }
}

@Composable
private fun TimedLyricSegment(
    word: com.sona.music.model.LyricWord,
    elapsedMs: Long,
    baseColor: Color,
    highlightColor: Color,
    fontSize: Int,
    fontWeight: Int,
) {
    val targetProgress = ((elapsedMs - word.startOffsetMs).toFloat() / word.durationMs.coerceAtLeast(1L))
        .coerceIn(0f, 1f)
    val progress by animateFloatAsState(
        targetValue = targetProgress,
        animationSpec = tween(durationMillis = 70, easing = LinearEasing),
        label = "lyricWordProgress",
    )
    Box {
        Text(
            text = word.text,
            color = baseColor,
            fontSize = fontSize.sp,
            lineHeight = (fontSize + 3).sp,
            fontWeight = FontWeight(fontWeight),
            softWrap = false,
            maxLines = 1,
        )
        if (progress > 0f) {
            Text(
                text = word.text,
                color = highlightColor,
                fontSize = fontSize.sp,
                lineHeight = (fontSize + 3).sp,
                fontWeight = FontWeight(fontWeight),
                softWrap = false,
                maxLines = 1,
                modifier = Modifier.drawWithContent {
                    clipRect(right = size.width * progress) {
                        this@drawWithContent.drawContent()
                    }
                },
            )
        }
    }
}

private fun lyricDisplaySegments(line: LyricLine): List<com.sona.music.model.LyricWord> {
    if (line.words.isEmpty()) return emptyList()
    val merged = line.words.joinToString(separator = "") { it.text }
    if (merged == line.text || line.text.none { it.isWhitespace() }) return line.words
    return line.words.mapIndexed { index, word ->
        if (index == line.words.lastIndex || word.text.lastOrNull()?.isWhitespace() == true) {
            word
        } else {
            word.copy(text = "${word.text} ")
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
) {
    var seekPositionMs by remember(song.id) { mutableFloatStateOf(0f) }
    var isSeeking by remember(song.id) { mutableStateOf(false) }
    val knownDurationMs = durationMs.coerceAtLeast(0L)
    val shownPositionMs = if (isSeeking) seekPositionMs.toLong() else positionMs
    val sliderMax = knownDurationMs.coerceAtLeast(1L).toFloat()
    val progressFraction = if (sliderMax > 0f) {
        shownPositionMs.coerceIn(0L, knownDurationMs.coerceAtLeast(1L)).toFloat() / sliderMax
    } else 0f
    // 波浪开关开着就保持波形几何；暂停时振幅收平（过渡动画），不再切回直线样式。
    val useWavyProgress = LocalWavyProgress.current && knownDurationMs > 0L
    Column(
        modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 22.dp, vertical = 8.dp),
    ) {
        PlayerProgressSlider(
            value = progressFraction,
            enabled = knownDurationMs > 0L,
            wavy = useWavyProgress,
            isPlaying = isPlaying,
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
        MainTransport(isPlaying, onToggle, onPrevious, onNext)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            PlayerIcon(
                playbackMode.icon,
                playbackMode.label,
                onCyclePlaybackMode,
                tint = if (playbackMode == PlaybackMode.SEQUENCE) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.primary,
            )
            PlayerIcon(Icons.Rounded.Timer, "自动关闭", onOpenSleepTimer)
            PlayerIcon(Icons.Rounded.HighQuality, "偏好音质", onOpenQuality)
            PlayerIcon(Icons.AutoMirrored.Rounded.QueueMusic, "播放列表", onQueue)
            PlayerIcon(Icons.Rounded.Info, "歌曲信息", onOpenSongInfo)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PlayerProgressSlider(
    value: Float,
    enabled: Boolean,
    wavy: Boolean,
    isPlaying: Boolean,
    onValueChange: (Float) -> Unit,
    onValueChangeFinished: () -> Unit,
) {
    val thumbWidth = 4.dp
    val thumbHeight = 28.dp
    val trackGapFromCenter = 4.dp
    val interactionSource = remember { MutableInteractionSource() }
    val sliderColors = SliderDefaults.colors(
        thumbColor = MaterialTheme.colorScheme.primary,
        disabledThumbColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.42f),
    )
    Slider(
        value = value.coerceIn(0f, 1f),
        onValueChange = { onValueChange(it.coerceIn(0f, 1f)) },
        modifier = Modifier.fillMaxWidth().height(44.dp),
        enabled = enabled,
        valueRange = 0f..1f,
        onValueChangeFinished = onValueChangeFinished,
        interactionSource = interactionSource,
        colors = sliderColors,
        thumb = {
            SliderDefaults.Thumb(
                interactionSource = interactionSource,
                colors = sliderColors,
                enabled = enabled,
                thumbSize = DpSize(thumbWidth, thumbHeight),
            )
        },
        track = { sliderState ->
            BoxWithConstraints(Modifier.fillMaxWidth().height(28.dp)) {
                val fraction = sliderState.value.coerceIn(0f, 1f)
                val thumbCenter = thumbWidth / 2 + (maxWidth - thumbWidth) * fraction
                // 一条连续波形按拇指位置裁两段（共用相位），与真实轨道几何一致，不会叠加错位。
                WaveProgressTrack(
                    playedFraction = fraction,
                    isPlaying = isPlaying,
                    wavy = wavy,
                    thickness = 5.dp,
                    amplitude = 1.6.dp,
                    wavelength = 26.dp,
                    speedDpPerSecond = 11f,
                    gapSize = trackGapFromCenter,
                    splitBoundaryPx = with(LocalDensity.current) { thumbCenter.toPx() },
                    modifier = Modifier.fillMaxWidth().align(Alignment.Center),
                )
            }
        },
    )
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
    isPlaying: Boolean,
    onToggle: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
) {
    Box(
        modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 28.dp, vertical = 24.dp),
    ) {
        MainTransport(isPlaying, onToggle, onPrevious, onNext)
    }
}

@Composable
private fun MainTransport(
    isPlaying: Boolean,
    onToggle: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        FilledTonalIconButton(onClick = onPrevious, modifier = Modifier.size(68.dp)) {
            Icon(Icons.Rounded.SkipPrevious, contentDescription = "上一首", modifier = Modifier.size(36.dp))
        }
        FilledIconButton(onClick = onToggle, modifier = Modifier.size(88.dp)) {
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
        FilledTonalIconButton(onClick = onNext, modifier = Modifier.size(68.dp)) {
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
) {
    IconButton(onClick = onClick) {
        Icon(icon, contentDescription = description, tint = tint, modifier = Modifier.size(iconSize.dp))
    }
}

private val PlaybackMode.icon: ImageVector
    get() = when (this) {
        PlaybackMode.SEQUENCE -> Icons.AutoMirrored.Rounded.QueueMusic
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
