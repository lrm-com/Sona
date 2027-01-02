// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 lrm-com

package com.sona.music.ui

import android.content.Intent
import android.util.Log
import androidx.core.content.ContextCompat
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.ViewList
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.activity.compose.BackHandler
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.graphicsLayer
import kotlin.math.roundToInt
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.invisibleToUser
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.zIndex
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sona.music.data.PersonalRadio
import com.sona.music.data.RadioMode
import com.sona.music.ui.components.PersonalRadioCard
import com.sona.music.data.BatchAddReport
import com.sona.music.data.canAddToPlaylist
import com.sona.music.data.runPlaylistBatch
import com.sona.music.data.songArtistIdentities
import com.sona.music.data.collectedPlaylist
import com.sona.music.data.collectionKey
import com.sona.music.data.isOwnOrSystemPlaylist
import com.sona.music.data.KugouAuthExpiredException
import com.sona.music.data.KugouDirectClient
import com.sona.music.data.KugouArtistDetail
import com.sona.music.data.KugouRank
import com.sona.music.data.ArtistSongSort
import com.sona.music.data.PagedSongLoader
import com.sona.music.data.OfflineContentRepository
import com.sona.music.data.NetworkMonitor
import com.sona.music.data.AudioEffectMode
import com.sona.music.data.AudioQuality
import com.sona.music.data.canGenerateFromOriginal
import com.sona.music.data.PlaybackQueueRepository
import com.sona.music.data.PlaybackMode
import com.sona.music.data.ResolvedSongStream
import com.sona.music.data.SessionExpiryBus
import com.sona.music.data.SessionRepository
import com.sona.music.data.SettingsRepository
import com.sona.music.data.ThemeColorSource
import com.sona.music.model.LyricLine
import com.sona.music.model.filterLyricLines
import com.sona.music.model.Playlist
import com.sona.music.model.PlaylistKind
import com.sona.music.model.Song
import com.sona.music.model.SongArtist
import com.sona.music.playback.SonaPlaybackService
import com.sona.music.ui.components.pageMotion
import com.sona.music.ui.theme.SonaMotion
import com.sona.music.ui.components.PlayerArtworkTheme
import com.sona.music.ui.components.DetailArtworkTheme
import com.sona.music.ui.components.PlayerSheetOverlay
import com.sona.music.ui.components.ArtistChoiceSheet
import com.sona.music.ui.components.ArtistAvatar
import com.sona.music.ui.components.AlbumArtwork
import com.sona.music.ui.components.AddToPlaylistSheet
import com.sona.music.ui.components.LocalWavyProgress
import com.sona.music.ui.components.MiniPlaybackProgress
import com.sona.music.ui.components.OfflineStatusBanner
import com.sona.music.ui.components.QueueSheet
import com.sona.music.ui.components.SonaLinearProgressIndicator
import com.sona.music.ui.components.SongActionSheet
import com.sona.music.ui.components.SongPropertiesDialog
import com.sona.music.ui.components.PageToolsFab
import com.sona.music.ui.components.PageSortMenu
import com.sona.music.ui.screens.AboutScreen
import com.sona.music.ui.screens.AlbumView
import com.sona.music.ui.screens.CacheScreen
import com.sona.music.ui.screens.CollectionTab
import com.sona.music.ui.screens.HomeScreen
import com.sona.music.ui.screens.HistoryScreen
import com.sona.music.ui.screens.LoginScreen
import com.sona.music.ui.screens.MineScreen
import com.sona.music.ui.screens.OnboardingScreen
import com.sona.music.ui.screens.PlayerScreen
import com.sona.music.ui.screens.PlaylistDetailScreen
import com.sona.music.ui.screens.PlaylistLinkImportDialog
import com.sona.music.ui.screens.RecommendKind
import com.sona.music.ui.screens.RecommendScreen
import com.sona.music.ui.screens.ChartsScreen
import com.sona.music.ui.screens.ChartDetailScreen
import com.sona.music.ui.screens.SearchCategory
import com.sona.music.ui.screens.SearchScreen
import com.sona.music.ui.screens.SettingsScreen
import com.sona.music.ui.screens.SplashScreen
import com.sona.music.ui.screens.SongCollectionKind
import com.sona.music.ui.screens.SongCollectionScreen
import com.sona.music.ui.state.*
import com.sona.music.ui.theme.SonaTheme
import com.sona.music.ui.theme.extractCoverSeedColor
import kotlinx.coroutines.delay
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.flow.first
import androidx.compose.runtime.snapshotFlow
import kotlinx.coroutines.withContext
import kotlin.random.Random
import java.time.LocalDate
import com.sona.music.ui.components.SonaTextButton
import com.sona.music.ui.theme.SonaUi

private val LocalBottomBarHeight = compositionLocalOf { mutableIntStateOf(0) }
private val LocalPlaybackPadding = compositionLocalOf { PaddingValues(0.dp) }
private data class SongActionTarget(
    val song: Song,
    val source: List<Song>,
    /** 非空 = 歌曲来自当前账号的自建歌单，动作单里多一项“从歌单移除”。 */
    val removeFromPlaylist: Playlist? = null,
)
private const val MAX_VIP_CLAIM_ATTEMPTS_PER_DAY = 3

// @OptIn 不可重复标注：m3 的实验 API 与 sharedBounds 共用一行。
@OptIn(ExperimentalMaterial3Api::class, ExperimentalSharedTransitionApi::class)
@Composable
fun SonaApp(
    settingsRepository: SettingsRepository,
    sessionRepository: SessionRepository,
    kugouClient: KugouDirectClient,
    playbackQueueRepository: PlaybackQueueRepository,
    offlineContentRepository: OfflineContentRepository,
    radio: PersonalRadio? = null,
) {
    val settings by settingsRepository.settings.collectAsStateWithLifecycle()
    val context = LocalContext.current
    // 开屏：冷启动的第一屏是品牌面，约 700ms 后交出控制权
    // （之前没有开屏，首帧直接是顶栏 + 空骨架，数据回来再"长出来"，观感像卡了一下）。
    // ★ 这里用"先返回"而不是"盖一层遮罩"：下面那棵树在冷启动时本来也没有可用内容，
    //   一次性切换比骨架 → 数据的两段跳更稳，也避免为遮罩改动主布局结构。
    var splashDone by rememberSaveable { mutableStateOf(false) }
    if (!splashDone) {
        SonaTheme(settings) { SplashScreen(onDone = { splashDone = true }) }
        return
    }
    // 在同意协议之前不创建网络监测、恢复账号或启动任何数据请求。
    if (!settings.onboarded) {
        SonaTheme(settings) {
            OnboardingScreen(
                settings = settings,
                onUpdate = settingsRepository::update,
                onDone = { settingsRepository.update { it.copy(onboarded = true) } },
            )
        }
        return
    }
    val networkMonitor = remember(context) { NetworkMonitor(context) }
    val networkOnline by networkMonitor.online.collectAsStateWithLifecycle()
    DisposableEffect(networkMonitor) { onDispose { networkMonitor.close() } }
    val scope = rememberCoroutineScope()
    val radioController = remember(radio, kugouClient, sessionRepository) { radio ?: PersonalRadio(kugouClient::personalRadio,
        { sessionRepository.session()?.userId }, sessionRepository::radioMode, sessionRepository::saveRadioMode) }
    DisposableEffect(radioController) { onDispose { if (radio == null) radioController.close() } }
    val radioState by radioController.state.collectAsStateWithLifecycle()
    val radioPlayback by SonaPlaybackService.radioPlayback.collectAsStateWithLifecycle()
    val loadedSong by SonaPlaybackService.loadedSong.collectAsStateWithLifecycle()
    val density = LocalDensity.current
    val screenHeightPx = with(density) { LocalConfiguration.current.screenHeightDp.dp.toPx() }
    // 页面转场的位移距离基准（屏宽），见下面 AnimatedContent 的 transitionSpec。
    val screenWidthPx = with(density) { LocalConfiguration.current.screenWidthDp.dp.toPx() }
    var restoredQueue by remember { mutableStateOf<com.sona.music.data.PlaybackQueueSnapshot?>(null) }
    LaunchedEffect(playbackQueueRepository) {
        restoredQueue = withContext(Dispatchers.IO) { playbackQueueRepository.load() }
    }
    val restoredSongs = remember(restoredQueue) { restoredQueue?.songs.orEmpty().map(::sanitizeSongMetadata) }
    val queue = remember { mutableStateListOf<Song>() }
    var playerContainerHeightPx by remember { mutableFloatStateOf(screenHeightPx) }
    val playerSheet = rememberPlayerSheetState(playerContainerHeightPx, density.density)
    val playerUiState = rememberPlayerUiState()
    var miniCoverBounds by remember { mutableStateOf<Rect?>(null) }
    var playerCoverBounds by remember { mutableStateOf<Rect?>(null) }
    var coverTransitionWait by remember { mutableStateOf<Job?>(null) }
    val seekState = remember { PlaybackSeekState() }
    var playbackResolveJob by remember { mutableStateOf<Job?>(null) }
    var playbackRequestGeneration by remember { mutableIntStateOf(0) }
    // Bumped when a resolve job ends WITHOUT handing playback to the service (failure or
    // cancellation), so the timeline sync below gets another chance after a skip.
    var playbackResolveSettled by remember { mutableIntStateOf(0) }
    val showPlayerSheet = playerSheet.visible
    var currentSong by remember { mutableStateOf<Song?>(null) }
    val isPlaying by SonaPlaybackService.isPlaying.collectAsStateWithLifecycle()
    val playbackPositionState = SonaPlaybackService.positionMs.collectAsStateWithLifecycle()
    val playbackPositionMs by playbackPositionState
    val playbackDurationMs by SonaPlaybackService.durationMs.collectAsStateWithLifecycle()
    val timelineSongId by SonaPlaybackService.timelineSongId.collectAsStateWithLifecycle()
    val timelinePrepared by SonaPlaybackService.timelinePrepared.collectAsStateWithLifecycle()
    val timelineSeekable by SonaPlaybackService.timelineSeekable.collectAsStateWithLifecycle()
    val shownDurationMs = if (currentSong?.id == timelineSongId && playbackDurationMs > 0L) playbackDurationMs
        else metadataDurationMs(currentSong?.duration.orEmpty())
    fun shownPositionMs() = seekState.position(currentSong?.id, timelineSongId, playbackPositionMs)
    val canSeek = currentSong?.id != timelineSongId || !timelinePrepared || timelineSeekable
    val playbackAudioInfo by SonaPlaybackService.audioInfo.collectAsStateWithLifecycle()
    val sleepTimerRemainingMs by SonaPlaybackService.sleepTimerRemainingMs.collectAsStateWithLifecycle()
    val sleepTimerTotalMs by SonaPlaybackService.sleepTimerTotalMs.collectAsStateWithLifecycle()
    val sleepWaitingForTrackEnd by SonaPlaybackService.sleepWaitingForTrackEnd.collectAsStateWithLifecycle()
    val sleepFinishCurrent by SonaPlaybackService.sleepFinishCurrent.collectAsStateWithLifecycle()
    val playbackError by SonaPlaybackService.playbackError.collectAsStateWithLifecycle()

    // 倍速：设置一变就落到正在跑的播放器上；服务重建时 onCreate 会再应用一次。
    LaunchedEffect(settings.playbackSpeed) {
        SonaPlaybackService.setPlaybackSpeed(settings.playbackSpeed)
    }
    var showQueue by rememberSaveable { mutableStateOf(false) }
    val snackHostState = remember { SnackbarHostState() }
    val bottomBarHeightPx = remember { mutableIntStateOf(0) }
    var coverSeedColor by remember(currentSong?.artworkUrl) { mutableStateOf<Int?>(null) }
    var playbackSourceLabel by rememberSaveable { mutableStateOf("当前播放队列") }
    LaunchedEffect(restoredQueue) {
        val saved = restoredQueue ?: return@LaunchedEffect
        if (queue.isEmpty() && currentSong == null) {
            queue.addAll(restoredSongs)
            currentSong = restoredSongs.firstOrNull { it.id == saved.currentSongId }
            playbackSourceLabel = if (restoredSongs.isNotEmpty()) "上次播放" else "当前播放队列"
        }
    }
    var loggedIn by rememberSaveable { mutableStateOf(sessionRepository.session() != null) }
    var account by remember { mutableStateOf(sessionRepository.account()) }
    var userPlaylists by remember { mutableStateOf(emptyList<com.sona.music.model.Playlist>()) }
    var historyCount by remember { mutableStateOf(0) }
    var historySongs by remember { mutableStateOf(emptyList<Song>()) }
    var userLibraryLoading by remember { mutableStateOf(sessionRepository.session() != null) }
    var userLibraryError by remember { mutableStateOf<String?>(null) }
    var userLibraryReloadKey by rememberSaveable { mutableStateOf(0) }
    var vipClaiming by remember { mutableStateOf(false) }
    var homeSongs by remember { mutableStateOf(emptyList<Song>()) }
    var homePlaylists by remember { mutableStateOf(emptyList<Playlist>()) }
    var homeLoading by remember { mutableStateOf(true) }
    var homeUsingFallback by remember { mutableStateOf(false) }
    var homeReloadKey by rememberSaveable { mutableStateOf(0) }
    var showPlaylistSort by rememberSaveable { mutableStateOf(false) }
    var actionTarget by remember { mutableStateOf<SongActionTarget?>(null) }
    var addPlaylistSongs by remember { mutableStateOf<List<Song>?>(null) }
    var batchSelection by remember { mutableStateOf<SongSelectionState?>(null) }
    var batchReport by remember { mutableStateOf<BatchAddReport?>(null) }
    var batchStopRequested by remember { mutableStateOf(false) }
    var batchTargetId by remember { mutableStateOf<String?>(null) }
    var addPlaylistLoading by remember { mutableStateOf(false) }
    var addPlaylistPendingId by remember { mutableStateOf<String?>(null) }
    var showAuthExpiredDialog by rememberSaveable { mutableStateOf(false) }
    var showPlaylistImportDialog by rememberSaveable { mutableStateOf(false) }
    // 删除歌单的确认目标：FAB 在 SaveableStateProvider 内设置，弹窗在外层渲染。
    var playlistDeleteTarget by remember { mutableStateOf<Playlist?>(null) }
    var propertiesSong by remember { mutableStateOf<Song?>(null) }
    var artistChoiceSong by remember { mutableStateOf<Song?>(null) }
    var lyrics by remember { mutableStateOf(emptyList<LyricLine>()) }
    // 界面与通知共用的“过滤后歌词”：按设置里的正则隐藏匹配行；规则无效/为空时即原文。
    val displayLyrics = remember(lyrics, settings.lyricFilterRegex) {
        filterLyricLines(lyrics, settings.lyricFilterRegex)
    }
    var lyricsSongId by remember { mutableStateOf<String?>(null) }
    var lyricsLoading by remember { mutableStateOf(false) }
    var lyricsError by remember { mutableStateOf<String?>(null) }
    val navigation = remember { PageBackStack() }
    val pageStateHolder = rememberSaveableStateHolder()
    var accountEpoch by remember { mutableIntStateOf(0) }
    var collectionsKnown by remember(accountEpoch) { mutableStateOf(false) }
    var collectionVersion by remember(accountEpoch) { mutableIntStateOf(0) }
    var collectionPending by remember(accountEpoch) { mutableStateOf<String?>(null) }
    var collectionConfirmed by remember(accountEpoch) { mutableStateOf<Map<String, Boolean>>(emptyMap()) }
    var collectionToRemove by remember(accountEpoch) { mutableStateOf<Playlist?>(null) }
    val accountActionJob = remember(accountEpoch) { SupervisorJob(scope.coroutineContext[Job]) }
    val accountActionScope = remember(accountActionJob) { CoroutineScope(scope.coroutineContext + accountActionJob) }
    DisposableEffect(accountActionJob) { onDispose { accountActionJob.cancel() } }
    var navForwards by remember { mutableStateOf(true) }
    val startupShuffleSeed = remember { System.nanoTime().toInt() }
    val page = navigation.current
    val overlay = page.screen
    val visibleOverlay = overlay
    val playlistSort = page.playlistSort
    val playlistSortDirection = page.sortDirection

    fun navigateTo(
        target: OverlayScreen,
        playlist: Playlist? = null,
        seedSong: Song? = null,
        recommend: RecommendKind? = null,
        rank: KugouRank? = null,
    ) {
        navForwards = true
        if (playerSheet.visible) playerSheet.hideImmediately()
        navigation.push(PageEntry(target, playlist, seedSong, recommend ?: RecommendKind.DAILY, rank))
            ?.let { pageStateHolder.removeState(it.id) }
    }

    fun navigateBack() {
        navForwards = false
        navigation.back()
    }

    fun resetAccountPages(screen: OverlayScreen) {
        val oldEntries = navigation.entries
        SonaPlaybackService.exitRadio()
        radioController.setAccount(sessionRepository.session()?.userId)
        playerSheet.hideImmediately()
        accountActionJob.cancel()
        playbackResolveJob?.cancel()
        playbackRequestGeneration++
        accountEpoch++
        navigation.reset(screen)
        oldEntries.forEach { pageStateHolder.removeState(it.id) }
        userPlaylists = emptyList()
        historySongs = emptyList()
        historyCount = 0
        userLibraryLoading = sessionRepository.session() != null
        userLibraryError = null
        vipClaiming = false
        addPlaylistLoading = false
        addPlaylistPendingId = null
        batchStopRequested = true
        batchReport = null
        batchTargetId = null
        batchSelection = null
        addPlaylistSongs = null
        actionTarget = null
        artistChoiceSong = null
        propertiesSong = null
        showPlaylistSort = false
        homeSongs = emptyList()
        homePlaylists = emptyList()
        homeLoading = true
    }

    LaunchedEffect(accountEpoch, loggedIn) { radioController.setAccount(sessionRepository.session()?.userId) }
    LaunchedEffect(accountEpoch, loggedIn, overlay, networkOnline) {
        if (networkOnline && loggedIn && overlay == OverlayScreen.NONE && !radioState.active && radioState.preview == null && !radioState.loading) {
            radioController.preview()
        }
    }
    LaunchedEffect(radioPlayback, radioState.queue) {
        if (radioPlayback) { queue.clear(); queue.addAll(radioState.queue) }
    }

    PageLoadEffects(
        page = page,
        accountEpoch = accountEpoch,
        userId = sessionRepository.session()?.userId,
        client = kugouClient,
        offline = offlineContentRepository,
        networkOnline = networkOnline,
    )

    fun snack(message: String) {
        scope.launch { snackHostState.showSnackbar(message) }
    }

    fun syncPlaybackContext(mode: PlaybackMode = settingsRepository.settings.value.playbackMode) {
        if (SonaPlaybackService.radioPlayback.value) return
        val latest = settingsRepository.settings.value
        SonaPlaybackService.setPlaybackContext(
            queue = queue.toList(), currentSongId = currentSong?.id.orEmpty(), mode = mode,
            quality = latest.audioQuality.apiValue, effect = latest.audioEffect.apiValue, client = kugouClient,
        )
    }

    fun setPlaybackMode(mode: PlaybackMode) {
        settingsRepository.update { it.copy(playbackMode = mode) }
        syncPlaybackContext(mode)
        snack(when (mode) { PlaybackMode.SEQUENCE -> "顺序播放"; PlaybackMode.LIST_LOOP -> "列表循环";
            PlaybackMode.SINGLE_LOOP -> "单曲循环"; PlaybackMode.SHUFFLE -> "随机播放" })
    }

    fun persistQueue() {
        if (!SonaPlaybackService.radioPlayback.value) playbackQueueRepository.save(queue, currentSong?.id)
    }

    fun openPlayer() {
        if (currentSong == null) return
        coverTransitionWait?.cancel()
        playerCoverBounds = null
        playerSheet.prepareOpen()
        if (playerUiState.pager.currentPage == 1 && miniCoverBounds != null) {
            coverTransitionWait = scope.launch {
                withTimeoutOrNull(400) {
                    snapshotFlow { playerCoverBounds }.first { it != null }
                }
                if (playerSheet.visible && !playerSheet.closing) playerSheet.animateOpen()
            }
        } else {
            playerSheet.animateOpen()
        }
    }
    fun beginPlayerDragOpen() {
        coverTransitionWait?.cancel()
        coverTransitionWait = null
        if (currentSong != null) playerSheet.beginOpenDrag()
    }
    fun dragPlayerSheet(deltaY: Float) { if (currentSong != null) playerSheet.dragBy(deltaY) }
    fun settlePlayerDragOpen(velocity: Float) { playerSheet.finishOpening(velocity) }
    fun closePlayerSheet() {
        coverTransitionWait?.cancel()
        coverTransitionWait = null
        playerSheet.close()
    }

    BackHandler(enabled = showPlayerSheet || visibleOverlay != OverlayScreen.NONE) {
        if (showPlayerSheet) closePlayerSheet() else navigateBack()
    }

    LaunchedEffect(playbackError) {
        playbackError?.let { snack(it) }
    }

    LaunchedEffect(Unit) {
        SessionExpiryBus.tick.collect { if (it > 0L) showAuthExpiredDialog = true }
    }

    LaunchedEffect(currentSong?.artworkUrl, settings.themeColorSource) {
        if (settings.themeColorSource != ThemeColorSource.COVER) return@LaunchedEffect
        val url = currentSong?.artworkUrl ?: return@LaunchedEffect
        Log.e("CoverTheme", "effect: extracting $url")
        extractCoverSeedColor(context, url)?.let {
            Log.e("CoverTheme", "effect: seed=#${Integer.toHexString(it)}")
            coverSeedColor = it
        }
    }

    LaunchedEffect(accountEpoch, loggedIn, userLibraryReloadKey, networkOnline) {
        if (!loggedIn) {
            userPlaylists = emptyList()
            historyCount = 0
            historySongs = emptyList()
            userLibraryLoading = false
            return@LaunchedEffect
        }
        val userId = sessionRepository.session()?.userId ?: run { userLibraryLoading = false; return@LaunchedEffect }
        userLibraryLoading = userPlaylists.isEmpty() && historySongs.isEmpty()
        val startedCollectionVersion = collectionVersion
        val cachedLibrary = withContext(Dispatchers.IO) {
            offlineContentRepository.loadUserLibrary(userId)
        }
        if (cachedLibrary != null) {
            if (startedCollectionVersion == collectionVersion) userPlaylists = cachedLibrary.playlists
            collectionsKnown = true
            historySongs = cachedLibrary.historySongs
            historyCount = cachedLibrary.historySongs.size
        }
        userLibraryLoading = cachedLibrary == null
        userLibraryError = null
        if (!networkOnline) {
            userLibraryError = if (cachedLibrary != null) "设备离线，显示上次缓存" else "设备离线，用户内容尚未缓存，请联网后重试"
            userLibraryLoading = false
            return@LaunchedEffect
        }
        val result = cancellableResult { kugouClient.loadUserLibrary() }
        val library = result.getOrNull()
        if (library != null) {
            sessionRepository.saveAccount(library.account)
            account = library.account
            if (startedCollectionVersion == collectionVersion) {
                userPlaylists = if (library.playlistsLoaded) library.playlists else cachedLibrary?.playlists.orEmpty()
                if (library.playlistsLoaded) {
                    collectionsKnown = true
                    if (collectionPending == null) collectionConfirmed = emptyMap()
                }
            }
            historySongs = if (library.historyLoaded) library.historySongs else cachedLibrary?.historySongs.orEmpty()
            historyCount = historySongs.size
            if ((!library.playlistsLoaded || !library.historyLoaded) && cachedLibrary == null) {
                userLibraryError = "网络不可用，部分内容未加载"
            }
            if ((library.playlistsLoaded && library.historyLoaded) || cachedLibrary != null) {
                withContext(Dispatchers.IO) {
                    offlineContentRepository.saveUserLibrary(userId, userPlaylists, historySongs)
                }
            }
        } else if (cachedLibrary == null) {
            userLibraryError = result.exceptionOrNull()?.message ?: "用户资料加载失败"
        }
        userLibraryLoading = false
    }

    LaunchedEffect(accountEpoch, loggedIn, settings.autoClaimVip, networkOnline) {
        val today = LocalDate.now().toString()
        val userId = sessionRepository.session()?.userId
        if (!networkOnline || !loggedIn || !settings.autoClaimVip) return@LaunchedEffect
        if (settingsRepository.lastVipClaimDate(userId) == today) return@LaunchedEffect
        val attemptsToday = if (settingsRepository.vipClaimAttemptDate(userId) == today) {
            settingsRepository.vipClaimAttemptCount(userId)
        } else {
            0
        }
        if (attemptsToday >= MAX_VIP_CLAIM_ATTEMPTS_PER_DAY) return@LaunchedEffect
        settingsRepository.recordVipClaimAttempt(today, userId)
        cancellableResult { kugouClient.claimDailyVip(today) }
            .onSuccess {
                settingsRepository.setLastVipClaimDate(today, userId)
                settingsRepository.clearVipClaimAttempt(userId)
                userLibraryReloadKey++
            }
            .onFailure { Log.e("SonaVip", "daily VIP claim failed: ${it.message}") }
    }

    LaunchedEffect(accountEpoch, loggedIn, homeReloadKey, networkOnline) {
        val cachedHome = withContext(Dispatchers.IO) { offlineContentRepository.loadHomeFeed() }
        if (homeSongs.isEmpty() && cachedHome != null) {
            homeSongs = cachedHome.songs.shuffled(Random(startupShuffleSeed + homeReloadKey))
            homePlaylists = cachedHome.playlists.shuffled(Random(startupShuffleSeed + homeReloadKey * 31))
            homeUsingFallback = cachedHome.usedFallback
        }
        if (!networkOnline) {
            homeLoading = false
            return@LaunchedEffect
        }
        homeLoading = homeSongs.isEmpty() && homePlaylists.isEmpty()
        val homeResult = cancellableResult { kugouClient.loadHomeFeed() }
        val feed = homeResult.getOrNull()
        if (feed != null) {
            homeSongs = feed.songs.shuffled(Random(startupShuffleSeed + homeReloadKey))
            homePlaylists = feed.playlists.shuffled(Random(startupShuffleSeed + homeReloadKey * 31))
            homeUsingFallback = feed.usedFallback
            withContext(Dispatchers.IO) { offlineContentRepository.saveHomeFeed(feed.songs, feed.playlists, feed.usedFallback) }
        } else homeUsingFallback = true
        homeLoading = false
    }

    LaunchedEffect(currentSong?.id, networkOnline) {
        seekState.select(currentSong?.id)
        val song = currentSong ?: return@LaunchedEffect
        if (!networkOnline) {
            if (lyricsSongId != song.id) {
                lyrics = emptyList()
                lyricsSongId = song.id
            }
            lyricsLoading = false
            lyricsError = if (lyrics.isEmpty()) "设备离线，歌词尚未缓存" else null
            return@LaunchedEffect
        }
        lyricsSongId = song.id
        lyricsLoading = true
        lyricsError = null
        lyrics = emptyList()
        cancellableResult { kugouClient.loadLyrics(song) }
            .onSuccess { lines -> lyrics = lines }
            .onFailure { lyricsError = it.message ?: "Lyrics load failed" }
        lyricsLoading = false
    }

    // 通知/悬浮歌词与界面共用过滤结果；换歌或改过滤规则时重发。
    LaunchedEffect(lyrics, lyricsSongId, settings.lyricFilterRegex) {
        val id = lyricsSongId ?: return@LaunchedEffect
        SonaPlaybackService.publishLyrics(id, displayLyrics)
    }

    LaunchedEffect(currentSong?.id, currentSong?.artists, networkOnline) {
        if (!networkOnline) return@LaunchedEffect
        val selected = currentSong ?: return@LaunchedEffect
        val artists = kugouClient.enrichArtistPortraits(selected)
        if (currentSong?.id == selected.id && artists != currentSong?.artists) {
            val updated = requireNotNull(currentSong).copy(artists = artists)
            currentSong = updated
            queue.indexOfFirst { it.id == updated.id }.takeIf { it >= 0 }?.let { queue[it] = updated }
            // Queue persistence remains serialized with user transport/queue actions. A late
            // background portrait save must not overwrite a newer selected song on disk.
        }
    }

    LaunchedEffect(artistChoiceSong?.id, networkOnline) {
        if (!networkOnline) return@LaunchedEffect
        val target = artistChoiceSong ?: return@LaunchedEffect
        val artists = kugouClient.enrichArtistPortraits(target)
        if (artistChoiceSong?.id == target.id && artists != artistChoiceSong?.artists) {
            artistChoiceSong = requireNotNull(artistChoiceSong).copy(artists = artists)
        }
    }

    ObservePlaybackSeek(seekState, timelineSongId, playbackDurationMs, timelinePrepared, timelineSeekable,
        playbackPositionState, onUnsupported = { snack("此音源不支持定位播放") })

    fun seekSelectedSong(position: Long) {
        val song = currentSong ?: return
        seekState.request(song.id, position, shownDurationMs)
        SonaPlaybackService.seekToSong(song.id, seekState.pending(song.id) ?: 0L)
    }

    fun claimVip() {
        if (vipClaiming) return
        vipClaiming = true
        accountActionScope.launch {
            val today = LocalDate.now().toString()
            val userId = sessionRepository.session()?.userId
            settingsRepository.recordVipClaimAttempt(today, userId)
            cancellableResult { kugouClient.claimDailyVip(today) }
                .onSuccess { message ->
                    settingsRepository.setLastVipClaimDate(today, userId)
                    settingsRepository.clearVipClaimAttempt(userId)
                    snack(message.ifBlank { "VIP claimed" })
                    userLibraryReloadKey++
                }
                .onFailure { error ->
                    val message = error.message.orEmpty()
                    snack(
                        if (message.contains("claimed", true) || message.contains("repeat", true)) "VIP already claimed" else message.ifBlank { "VIP claim failed" },
                    )
                }
            vipClaiming = false
        }
    }

    fun play(
        song: Song,
        sourceQueue: List<Song>? = null,
        sourceLabel: String? = null,
        qualityOverride: AudioQuality? = null,
        effectOverride: AudioEffectMode? = null,
        startPositionMs: Long = 0L,
    ) {
        SonaPlaybackService.exitRadio()
        radioController.deactivate()
        val cleanSong = sanitizeSongMetadata(song)
        if (sourceQueue != null) {
            queue.clear()
            queue.addAll(sourceQueue.map(::sanitizeSongMetadata))
            if (queue.none { it.id == cleanSong.id }) queue.add(cleanSong)
            playbackSourceLabel = sourceLabel ?: "当前播放队列"
        }
        if (queue.isEmpty()) {
            queue.addAll(homeSongs.map(::sanitizeSongMetadata))
            if (queue.none { it.id == cleanSong.id }) queue.add(cleanSong)
        }
        seekState.select(cleanSong.id)
        currentSong = cleanSong
        persistQueue()
        playbackResolveJob?.cancel()
        val requestGeneration = ++playbackRequestGeneration
        // The optimistic currentSong above must not stick when this request never reaches
        // the service: failures restore from the timeline, and any non-handoff completion
        // (failure OR cancellation) re-arms the timeline sync via playbackResolveSettled.
        var handedOffToService = false
        val resolveJob = scope.launch {
            val preferredQuality = (qualityOverride ?: settings.audioQuality).apiValue
            val preferredEffect = (effectOverride ?: settings.audioEffect).apiValue
            val cachedAudio = withContext(Dispatchers.IO) {
                SonaPlaybackService.findCachedAudio(
                    context = context,
                    songId = cleanSong.id,
                    preferredQuality = preferredQuality,
                    preferredEffect = preferredEffect,
                )
            }
            var resolveAuthExpired = false
            val resolved = cachedAudio?.let { cached ->
                ResolvedSongStream(
                    url = SonaPlaybackService.offlineCacheUri(cached.cacheKey),
                    quality = cached.quality,
                    effect = cached.effect,
                )
            } ?: cancellableResult {
                if (cleanSong.hash.isNotBlank()) {
                    kugouClient.resolveSongUrl(cleanSong, preferredQuality, preferredEffect)
                } else {
                    cleanSong.streamUrl?.let { ResolvedSongStream(it, "auto") }
                }
            }.getOrElse { error ->
                resolveAuthExpired = error is KugouAuthExpiredException
                null
            }
            if (requestGeneration != playbackRequestGeneration || currentSong?.id != cleanSong.id) return@launch
            if (resolved != null) {
                val cacheKey = cachedAudio?.cacheKey ?: buildString {
                    append("song:").append(cleanSong.id)
                    append(':').append(resolved.quality)
                    append(':').append(resolved.effect.ifBlank { "original" })
                }
                val playableSong = (currentSong ?: cleanSong).copy(
                    streamUrl = resolved.url,
                    qualityHashes = cleanSong.qualityHashes + resolved.qualityHashes,
                )
                currentSong = playableSong
                queue.indexOfFirst { it.id == cleanSong.id }.takeIf { it >= 0 }?.let { queue[it] = playableSong }
                persistQueue()
                handedOffToService = true
                ContextCompat.startForegroundService(
                    context,
                    Intent(context, SonaPlaybackService::class.java)
                        .putExtra(SonaPlaybackService.EXTRA_URL, resolved.url)
                        .putExtra(SonaPlaybackService.EXTRA_SONG_ID, cleanSong.id)
                        .putExtra(SonaPlaybackService.EXTRA_TITLE, cleanSong.title)
                        .putExtra(SonaPlaybackService.EXTRA_ARTIST, cleanSong.artist)
                        .putExtra(
                            SonaPlaybackService.EXTRA_ALBUM,
                            cleanSong.album.ifBlank { cleanSong.albumArtist }.ifBlank { cleanSong.artist },
                        )
                        .putExtra(SonaPlaybackService.EXTRA_EFFECT, resolved.effect)
                        .putExtra(SonaPlaybackService.EXTRA_RESOLVED_QUALITY, resolved.quality)
                        .putExtra(SonaPlaybackService.EXTRA_START_POSITION_MS, seekState.pending(cleanSong.id) ?: startPositionMs)
                        .putExtra(SonaPlaybackService.EXTRA_CACHE_KEY, cacheKey)
                        .putExtra(SonaPlaybackService.EXTRA_ARTWORK, cleanSong.artworkUrl),
                )
                SonaPlaybackService.setPlaybackContext(
                    queue = queue.toList(),
                    currentSongId = cleanSong.id,
                    mode = settings.playbackMode,
                    quality = settings.audioQuality.apiValue,
                    effect = settings.audioEffect.apiValue,
                    client = kugouClient,
                )
            } else {
                // Fix A: this request never reaches the service — roll the optimistic
                // currentSong back to whatever is actually playing (may be null on a
                // first-play failure, which keeps the attempted song selected).
                val serviceSongId = SonaPlaybackService.timelineSongId.value
                val restored = serviceSongId?.let { id -> queue.firstOrNull { it.id == id } }
                if (restored != null && currentSong?.id == cleanSong.id) {
                    seekState.select(restored.id)
                    currentSong = restored
                }
                snack(
                    if (resolveAuthExpired) "登录已过期，请重新登录" else "网络不可用，且此歌曲没有完整缓存",
                )
            }
        }
        resolveJob.invokeOnCompletion { if (!handedOffToService) playbackResolveSettled++ }
        playbackResolveJob = resolveJob
    }

    fun showSongActions(song: Song, source: List<Song>, playlist: Playlist? = null) {
        actionTarget = SongActionTarget(
            sanitizeSongMetadata(song),
            source.map(::sanitizeSongMetadata),
            playlist?.takeIf {
                it.kind == PlaylistKind.CREATED && it.accountUserId > 0 &&
                    it.accountUserId == sessionRepository.session()?.userId
            },
        )
    }

    fun leaveRadioForQueueEdit() {
        if (SonaPlaybackService.radioPlayback.value) {
            SonaPlaybackService.exitRadio(pause = false)
            radioController.deactivate()
            playbackSourceLabel = "当前播放列表"
        }
    }

    fun playNext(song: Song) {
        leaveRadioForQueueEdit()
        val clean = sanitizeSongMetadata(song)
        if (currentSong?.id == clean.id) {
            snack("Already playing")
            return
        }
        queue.indexOfFirst { it.id == clean.id }.takeIf { it >= 0 }?.let(queue::removeAt)
        val currentIndex = queue.indexOfFirst { it.id == currentSong?.id }
        queue.add(if (currentIndex >= 0) currentIndex + 1 else queue.size, clean)
        persistQueue()
        syncPlaybackContext()
        snack("Added to play next")
    }

    fun addToQueue(song: Song) {
        leaveRadioForQueueEdit()
        val clean = sanitizeSongMetadata(song)
        if (queue.any { it.id == clean.id }) {
            snack("Already in queue")
            return
        }
        queue.add(clean)
        persistQueue()
        syncPlaybackContext()
        snack("Added to queue")
    }

    fun openAddSongs(songs: List<Song>, selection: SongSelectionState? = null) {
        if (addPlaylistLoading) { snack("正在完成当前批次，请稍候"); return }
        if (songs.isEmpty()) return
        addPlaylistSongs = songs.toList()
        batchSelection = selection
        batchReport = null
        batchTargetId = null
        batchStopRequested = false
    }

    fun addSongsToPlaylist(songs: List<Song>, playlist: Playlist) {
        if (addPlaylistLoading) return
        val userId = sessionRepository.session()?.userId ?: return
        if (!canAddToPlaylist(playlist, userId)) { snack("请选择当前账号可写的歌单"); return }
        val input = if (batchTargetId == playlist.id && batchReport != null) batchReport!!.retry else songs
        if (input.isEmpty()) return
        val previous = if (batchTargetId == playlist.id) batchReport else null
        val owner = batchSelection
        val epoch = accountEpoch
        batchTargetId = playlist.id
        batchStopRequested = false
        addPlaylistLoading = true
        addPlaylistPendingId = playlist.id
        accountActionScope.launch {
            var accepted = 0
            try {
                val existing = kugouClient.playlistSongsForAdd(playlist)
                if (epoch != accountEpoch) return@launch
                val report = runPlaylistBatch(input, existing,
                    canContinue = { !batchStopRequested && epoch == accountEpoch },
                    send = { chunk -> kugouClient.addPlaylistTracks(playlist, chunk, userId) },
                    publish = { progress -> if (epoch == accountEpoch) {
                        accepted = progress.added.size
                        batchReport = progress.copy(added = previous?.added.orEmpty() + progress.added,
                            existing = previous?.existing.orEmpty() + progress.existing)
                    } })
                if (epoch == accountEpoch) {
                    snack(batchReport?.summary ?: report.summary)
                    if (report.retry.isEmpty()) { owner?.finish(); addPlaylistSongs = null }
                }
            } catch (error: Exception) {
                if (error is CancellationException) throw error
                if (epoch == accountEpoch) {
                    batchReport = BatchAddReport(added = previous?.added.orEmpty(), existing = previous?.existing.orEmpty(),
                        unprocessed = input, error = error.message ?: "读取或提交失败")
                    snack("未完成添加，请查看失败原因后重试")
                }
            } finally {
                if (epoch == accountEpoch) {
                    if (accepted > 0) {
                        collectionVersion++
                        userLibraryReloadKey++
                        navigation.entries.filter { entry -> entry.playlist?.let {
                            com.sona.music.data.samePlaylistIdentity(it, playlist, userId)
                        } == true }.forEach { it.songs.invalidate(); it.playlistDetails.invalidate() }
                    }
                    addPlaylistLoading = false
                }
            }
        }
    }

    fun goToLoginAfterExpiry() {
        sessionRepository.clearSession()
        loggedIn = false
        account = null
        addPlaylistSongs = null
        showAuthExpiredDialog = false
        resetAccountPages(OverlayScreen.LOGIN)
    }

    fun openCollection(song: Song, target: OverlayScreen) {
        actionTarget = null
        artistChoiceSong = null
        navigateTo(target, seedSong = sanitizeSongMetadata(song))
    }

    fun mutatePlaylistCollection(target: Playlist, remove: Boolean) {
        val userId = sessionRepository.session()?.userId ?: run {
            navigateTo(OverlayScreen.LOGIN)
            return
        }
        if (collectionPending != null) return
        val epoch = accountEpoch
        val key = collectionKey(target)
        collectionPending = key
        accountActionScope.launch {
            try {
                // Reconcile against the account, not a recommendation's placeholder kind/ID.
                val fresh = kugouClient.userPlaylistCollections(userId)
                if (epoch != accountEpoch) return@launch
                userPlaylists = fresh
                collectionsKnown = true
                val metadata = kugouClient.playlistCollectionMetadata(target)
                check(!isOwnOrSystemPlaylist(metadata, userId)) { "自己的歌单或默认歌单无需收藏" }
                val record = collectedPlaylist(metadata, fresh, userId)
                if (remove) {
                    if (record != null) kugouClient.uncollectPlaylist(record, userId)
                } else if (record == null) {
                    kugouClient.collectPlaylist(metadata, userId)
                }
                if (epoch != accountEpoch) return@launch
                collectionVersion++
                collectionConfirmed = (if (collectionConfirmed.size >= 256) emptyMap() else collectionConfirmed) + (key to !remove)
                if (remove && record != null) userPlaylists = userPlaylists.filterNot { it.listId == record.listId }
                // A successful write is still successful if the subsequent read fails. Keep the
                // confirmed membership and never invite a duplicate submission in that case.
                val refreshed = cancellableResult { kugouClient.userPlaylistCollections(userId) }
                if (epoch != accountEpoch) return@launch
                refreshed.onSuccess {
                    userPlaylists = it
                    if ((collectedPlaylist(metadata, it, userId) != null) == !remove) {
                        collectionConfirmed = collectionConfirmed - key
                    }
                }
                val snapshot = userPlaylists
                val history = historySongs
                withContext(Dispatchers.IO) { offlineContentRepository.saveUserLibrary(userId, snapshot, history) }
                snack(if (refreshed.isFailure) "操作已成功，收藏列表稍后重试同步" else if (remove) "已取消收藏歌单" else "已收藏歌单")
            } catch (error: Exception) {
                if (error is CancellationException) throw error
                if (epoch == accountEpoch) snack(error.message ?: "收藏操作失败，请重试")
            } finally {
                if (epoch == accountEpoch) collectionPending = null
            }
        }
    }

    fun requestPlaylistCollection(target: Playlist) {
        val userId = sessionRepository.session()?.userId
        if (userId == null) { navigateTo(OverlayScreen.LOGIN); return }
        val collected = collectionConfirmed[collectionKey(target)] ?: (collectedPlaylist(target, userPlaylists, userId) != null)
        if (collected) collectionToRemove = target else mutatePlaylistCollection(target, remove = false)
    }

    /** 删除自建歌单（EchoMusic /playlist/del）：成功后回退并刷新歌单库。 */
    fun deleteOwnPlaylist(target: Playlist) {
        val userId = sessionRepository.session()?.userId ?: run {
            navigateTo(OverlayScreen.LOGIN)
            return
        }
        if (collectionPending != null) return
        val epoch = accountEpoch
        accountActionScope.launch {
            try {
                kugouClient.deletePlaylist(target, userId)
                if (epoch != accountEpoch) return@launch
                userPlaylists = userPlaylists.filterNot {
                    it.accountUserId == userId && it.listId == target.listId
                }
                userLibraryReloadKey++
                withContext(Dispatchers.IO) {
                    offlineContentRepository.saveUserLibrary(userId, userPlaylists, historySongs)
                }
                snack("歌单已删除")
                navigateBack()
            } catch (error: Exception) {
                if (error is CancellationException) throw error
                if (epoch == accountEpoch) snack(error.message ?: "删除歌单失败，请重试")
            }
        }
    }

    /** 从自建歌单移除一首歌（EchoMusic /playlist/tracks/del），成功后重载当前页列表。 */
    fun removeSongsFromPlaylist(playlist: Playlist, song: Song) {
        val userId = sessionRepository.session()?.userId ?: run {
            navigateTo(OverlayScreen.LOGIN)
            return
        }
        val epoch = accountEpoch
        accountActionScope.launch {
            try {
                val ok = kugouClient.deletePlaylistTracks(playlist, listOf(song), userId)
                check(ok) { "移除未被服务端确认" }
                if (epoch != accountEpoch) return@launch
                page.refresh()
                snack("已从歌单移除")
            } catch (error: Exception) {
                if (error is CancellationException) throw error
                if (epoch == accountEpoch) snack(error.message ?: "移除失败，请重试")
            }
        }
    }

    fun openPlaylist(playlist: Playlist) {
        navigateTo(OverlayScreen.PLAYLIST, playlist = playlist)
    }

    fun openChart(rank: KugouRank) {
        navigateTo(OverlayScreen.CHART, rank = rank)
    }

    fun openArtistName(song: Song, artist: String) {
        openCollection(song.copy(artist = artist, artistId = songArtistIdentities(song).singleOrNull {
            it.name.equals(artist, true) && it.id > 0
        }?.id ?: 0), OverlayScreen.ARTIST)
    }

    fun openArtist(song: Song) {
        val artists = songArtistIdentities(song).map { it.name }.ifEmpty { splitArtistNames(song.artist) }
        if (artists.size > 1) {
            artistChoiceSong = song
            actionTarget = null
        } else {
            openArtistName(song, artists.single())
        }
    }

    fun shareSong(song: Song) {
        val text = buildString {
            append(song.title)
            if (song.artist.isNotBlank()) append(" - ").append(song.artist)
            song.streamUrl?.takeIf(String::isNotBlank)?.let { append('\n').append(it) }
        }
        context.startActivity(
            Intent.createChooser(
                Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text),
                "Share song",
            ),
        )
    }

    fun togglePlayback() {
        if (SonaPlaybackService.radioPlayback.value) {
            if (!radioController.state.value.busy && !SonaPlaybackService.toggleRadio()) SonaPlaybackService.startRadio(context)
            return
        }
        val song = currentSong ?: return
        if (!SonaPlaybackService.toggleSong(song.id)) play(song, startPositionMs = seekState.pending(song.id) ?: 0L)
    }

    fun skip(offset: Int) {
        if (SonaPlaybackService.radioPlayback.value) {
            SonaPlaybackService.startRadio(context, action = if (offset < 0) "previous" else "play")
            return
        }
        val current = currentSong ?: return
        if (queue.isEmpty()) return
        val index = queue.indexOfFirst { it.id == current.id }.coerceAtLeast(0)
        val nextIndex = when (settings.playbackMode) {
            PlaybackMode.SHUFFLE -> randomQueueIndex(queue.size, index)
            PlaybackMode.SEQUENCE -> (index + offset).takeIf { it in queue.indices } ?: return
            PlaybackMode.LIST_LOOP,
            PlaybackMode.SINGLE_LOOP -> (index + offset).mod(queue.size)
        }
        play(queue[nextIndex])
    }

    // The service is the single owner of automatic advancement. Observing it must not
    // issue a second play request (especially a second random choice in shuffle mode).
    // playbackResolveSettled re-keys this after a resolve job ends without a handoff, so a
    // sync skipped while the job was active (e.g. the queue advanced mid-resolve) runs once
    // the job settles instead of being lost forever.
    LaunchedEffect(timelineSongId, loadedSong, playbackResolveSettled) {
        val loadedId = timelineSongId ?: return@LaunchedEffect
        if (playbackResolveJob?.isActive != true) {
            val actual = loadedSong?.takeIf { it.id == loadedId } ?: queue.firstOrNull { it.id == loadedId }
            actual?.let {
                seekState.select(it.id)
                currentSong = if (currentSong?.id == it.id && it.artists.isEmpty()) it.copy(artists = currentSong!!.artists) else it
                if (SonaPlaybackService.radioPlayback.value) playbackSourceLabel = radioController.state.value.mode.title
                persistQueue()
            }
        }
    }

    SonaTheme(settings, coverSeedColor, artworkSystemBars = showPlayerSheet || overlay in setOf(OverlayScreen.ARTIST, OverlayScreen.ALBUM, OverlayScreen.PLAYLIST)) {
        CompositionLocalProvider(
            LocalWavyProgress provides settings.wavyProgress,
            LocalBottomBarHeight provides bottomBarHeightPx,
        ) {
        Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)
            .onSizeChanged { playerContainerHeightPx = it.height.toFloat() }) {
        val showMini = currentSong != null && overlay !in setOf(OverlayScreen.SETTINGS, OverlayScreen.ABOUT, OverlayScreen.CACHE, OverlayScreen.LOGIN)
        val sharedCover = showMini && showPlayerSheet && playerUiState.pager.currentPage == 1 && !playerUiState.pager.isScrollInProgress &&
            miniCoverBounds != null && playerCoverBounds != null
        LaunchedEffect(showPlayerSheet) { if (!showPlayerSheet) playerCoverBounds = null }
        LaunchedEffect(showMini) { if (!showMini) bottomBarHeightPx.intValue = 0 }
        Scaffold(
            modifier = Modifier.semantics { if (showPlayerSheet) invisibleToUser() },
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            bottomBar = {
                if (showMini) Column(Modifier.onSizeChanged { bottomBarHeightPx.intValue = it.height }) {
                    currentSong?.let { song ->
                        MiniPlayer(song, isPlaying, shownPositionMs(), shownDurationMs,
                            ::openPlayer, ::beginPlayerDragOpen, ::dragPlayerSheet, ::settlePlayerDragOpen,
                            ::togglePlayback, { showQueue = true }, controlsEnabled = !radioPlayback || !radioState.busy,
                            coverModifier = Modifier.onGloballyPositioned { coordinates ->
                                val pos = coordinates.positionInRoot()
                                miniCoverBounds = Rect(pos.x, pos.y, pos.x + coordinates.size.width, pos.y + coordinates.size.height)
                            }.graphicsLayer { alpha = if (sharedCover) 0f else 1f })
                    }
                }
            },
        ) { padding ->
        CompositionLocalProvider(LocalPlaybackPadding provides padding) {
        // ★ 容器变换（Container Transform）：让「首页头像 → 我的页」「我的页设置入口 → 设置页」
        //   从被点的那一小块**长成整页**，而不是整屏滑入。做法与参考实现一致：
        //   源与目标是同一个 SharedTransitionLayout 下、同一个 key 的两个 sharedBounds，
        //   形变期间两者共存（AnimatedContent 正好保证这一点）。
        SharedTransitionLayout(modifier = Modifier.fillMaxSize()) {
        AnimatedContent(
            targetState = page,
            modifier = Modifier.semantics { if (showPlayerSheet) invisibleToUser() },
            transitionSpec = {
                val topLevel = initialState.screen in setOf(OverlayScreen.NONE, OverlayScreen.MINE) &&
                    targetState.screen in setOf(OverlayScreen.NONE, OverlayScreen.MINE)
                // 走容器变换的两组：首页 ↔ 我的、我的 ↔ 设置。
                // 这两个转场的"位移/尺寸"由 sharedBounds 有弹簧地完成，
                // 外层只负责淡入淡出 —— 否则会和形变叠成"滑 + 长"的混乱运动。
                val container = setOf(
                    setOf(OverlayScreen.NONE, OverlayScreen.MINE),
                    setOf(OverlayScreen.MINE, OverlayScreen.SETTINGS),
                ).let { pairs ->
                    pairs.any { it == setOf(initialState.screen, targetState.screen) }
                }
                // 二级详情页（我的/搜索 → 歌单、专辑、艺术家）：容器变换式的入场。
                // 参考 YunX 的弹出页动画：不是整屏平移，而是淡入 + 从 0.94 缩放回原尺寸
                // + 短位移，像从被点开的那块区域"长"成一整页；退出对称。
                // 设置内部分项、首页↔我的仍走已有分支（容器变换/淡入淡出），不在此列。
                val detailScreens = setOf(
                    OverlayScreen.PLAYLIST, OverlayScreen.ALBUM, OverlayScreen.ARTIST,
                )
                val drill = (initialState.screen in detailScreens) != (targetState.screen in detailScreens)
                if (container) {
                    fadeIn(SonaMotion.standardSpec(SonaMotion.stateMillis)) togetherWith
                        fadeOut(SonaMotion.standardSpec(SonaMotion.feedbackMillis))
                } else if (drill) {
                    val dir = if (navForwards) 1 else -1
                    val driftPx = (screenWidthPx * 0.12f).toInt()
                    (fadeIn(SonaMotion.standardSpec(SonaMotion.stateMillis)) +
                        scaleIn(
                            animationSpec = SonaMotion.spatialSpec(SonaMotion.geometryMillis),
                            initialScale = 0.94f,
                        ) +
                        slideInHorizontally(
                            animationSpec = SonaMotion.spatialSpec(SonaMotion.geometryMillis),
                        ) { dir * driftPx }) togetherWith
                        (fadeOut(SonaMotion.standardSpec(SonaMotion.feedbackMillis)) +
                            scaleOut(
                                animationSpec = SonaMotion.spatialSpec(SonaMotion.stateMillis),
                                targetScale = 0.97f,
                            ) +
                            slideOutHorizontally(
                                animationSpec = SonaMotion.spatialSpec(SonaMotion.stateMillis),
                            ) { -dir * driftPx })
                } else {
                    // 位移距离 = 屏宽 30%：M3 shared axis 是"整页推入"，
                    // 原来的 24dp 只够"抖一下"（第五轮修正）。
                    pageMotion(navForwards, topLevel, (screenWidthPx * 0.3f).toInt())
                }
            },
            label = "sonaScreen",
        ) { targetPage ->
        pageStateHolder.SaveableStateProvider(targetPage.id) {
        DisposableEffect(targetPage) {
            onDispose {
                targetPage.selection.finish()
                if (!navigation.contains(targetPage)) pageStateHolder.removeState(targetPage.id)
            }
        }
        val targetOverlay = targetPage.screen
        // 共享元素：这两个页面走容器变换，转场几何由 sharedBounds 负责，
        // 外层的页面位移退化成纯淡入淡出（见 transitionSpec 的 container 分支）。
        val sharedScope = this
        val mineSharedModifier = Modifier.sharedBounds(
            rememberSharedContentState(key = "overlay-mine"),
            animatedVisibilityScope = sharedScope,
        )
        val settingsSharedModifier = Modifier.sharedBounds(
            rememberSharedContentState(key = "overlay-settings"),
            animatedVisibilityScope = sharedScope,
        )
        val selectedPlaylist = targetPage.playlistDetails.snapshot.data ?: targetPage.playlist
        val collectionSeedSong = targetPage.seedSong
        val songLoad = targetPage.songs.snapshot
        val playlistSongs = songLoad.data.orEmpty()
        val playlistSort = targetPage.playlistSort
        val playlistSortDirection = targetPage.sortDirection
        val visiblePlaylistSongs = remember(playlistSongs, playlistSort, playlistSortDirection, targetPage.filter) {
            filterByQuery(sortSongs(playlistSongs, playlistSort, playlistSortDirection), targetPage.filter)
        }
        val sortedHistorySongs = remember(targetOverlay, historySongs, playlistSort, playlistSortDirection) {
            if (targetOverlay == OverlayScreen.HISTORY) sortSongs(historySongs, playlistSort, playlistSortDirection)
            else emptyList()
        }
        val playlistLoading = songLoad.initialLoading
        val playlistError = songLoad.error
        val playlistLoadingMore = songLoad.loading && songLoad.data != null
        val playlistHasMore = !songLoad.complete
        val playlistSearchQuery = targetPage.filter
        val collectionSongs = songLoad.data.orEmpty()
        val collectionAlbums = targetPage.albums.snapshot.data.orEmpty()
        val collectionLoading = songLoad.initialLoading && targetPage.artist.snapshot.error == null
        val collectionLoadingMore = songLoad.loading && songLoad.data != null
        val collectionHasMore = !songLoad.complete
        val collectionError = targetPage.artist.snapshot.error ?: songLoad.error
        val collectionSearchQuery = targetPage.filter
        val collectionTab = targetPage.collectionTab
        val collectionAlbumView = targetPage.albumView
        val collectionArtistDetail = targetPage.artistDetail.snapshot.data
        val collectionResolvedArtist = targetPage.artist.snapshot.data
        val collectionAlbumsLoading = (targetPage.albums.snapshot.initialLoading || targetPage.albums.snapshot.loading) && targetPage.artist.snapshot.error == null
        val collectionAlbumsError = targetPage.artist.snapshot.error ?: targetPage.albums.snapshot.error
        val visibleCollectionSongs = remember(collectionSongs, targetPage.filter) { filterByQuery(collectionSongs, targetPage.filter) }
        val visibleCollectionAlbums = remember(collectionAlbums, targetPage.filter) { filterByQuery(collectionAlbums, targetPage.filter) }
        val recommendKind = targetPage.recommendKind
        val recommendSongs = songLoad.data.orEmpty()
        val recommendLoading = songLoad.initialLoading && loggedIn
        val recommendError = songLoad.error
        val selectable = when (targetOverlay) {
            OverlayScreen.PLAYLIST -> visiblePlaylistSongs
            OverlayScreen.ARTIST -> if (collectionTab == CollectionTab.SONGS) visibleCollectionSongs else emptyList()
            OverlayScreen.ALBUM -> visibleCollectionSongs
            OverlayScreen.HISTORY -> sortedHistorySongs
            OverlayScreen.RECOMMEND, OverlayScreen.CHART -> recommendSongs
            OverlayScreen.SEARCH -> if (targetPage.search.category == SearchCategory.SONGS)
                targetPage.search.active.result.snapshot.data?.songs.orEmpty() else emptyList()
            OverlayScreen.NONE -> (homeSongs.take(4) + homeSongs.drop(4).take(2).ifEmpty { homeSongs.takeLast(2) }).distinctBy { it.id }
            else -> emptyList()
        }
        val selectionAllowed = targetOverlay in setOf(
            OverlayScreen.PLAYLIST, OverlayScreen.ALBUM, OverlayScreen.ARTIST,
            OverlayScreen.SEARCH, OverlayScreen.HISTORY, OverlayScreen.RECOMMEND, OverlayScreen.CHART,
        ) && (targetOverlay != OverlayScreen.ARTIST || collectionTab == CollectionTab.SONGS) &&
            (targetOverlay != OverlayScreen.SEARCH || targetPage.search.category == SearchCategory.SONGS)
        val selectionContext = if (selectionAllowed) SongSelectionContext(targetPage.selection, selectable) {
            if (targetPage === page) openAddSongs(it, targetPage.selection)
        } else null
        val retryOfflinePage: () -> Unit = {
            when (targetOverlay) {
                OverlayScreen.NONE -> homeReloadKey++
                OverlayScreen.MINE, OverlayScreen.HISTORY -> userLibraryReloadKey++
                OverlayScreen.SEARCH -> targetPage.search.active.result.invalidate()
                OverlayScreen.PLAYLIST, OverlayScreen.ALBUM, OverlayScreen.ARTIST, OverlayScreen.RECOMMEND,
                OverlayScreen.CHART -> targetPage.refresh()
                else -> Unit
            }
        }
        var offlineBannerDismissed by remember { mutableStateOf(false) }
        LaunchedEffect(networkOnline) { if (networkOnline) offlineBannerDismissed = false }
        Column(Modifier.fillMaxSize()) {
            if (!networkOnline && !offlineBannerDismissed) OfflineStatusBanner(
                modifier = Modifier.statusBarsPadding().padding(horizontal = 12.dp, vertical = 6.dp),
                message = "无网络 · 在线内容暂不可用",
                onRetry = retryOfflinePage,
                onDismiss = { offlineBannerDismissed = true },
            )
            Box(Modifier.weight(1f).fillMaxWidth()) {
        CompositionLocalProvider(LocalSongSelection provides selectionContext) {
        when (targetOverlay) {
            OverlayScreen.MINE -> PlaybackInset {
                Box(Modifier.fillMaxSize().then(mineSharedModifier)) {
                MineScreen(
                    loggedIn = loggedIn,
                    account = account,
                    playlists = userPlaylists,
                    historyCount = historyCount,
                    isLoading = userLibraryLoading,
                    loadError = userLibraryError,
                    onLogin = { navigateTo(OverlayScreen.LOGIN) },
                    onLogout = {
                        sessionRepository.clearSession()
                        loggedIn = false
                        account = null
                        resetAccountPages(OverlayScreen.MINE)
                        snack("已退出登录")
                    },
                    onClaimVip = ::claimVip,
                    vipClaiming = vipClaiming,
                    onBack = ::navigateBack,
                    onSettings = { navigateTo(OverlayScreen.SETTINGS) },
                    onOpenHistory = {
                        navigateTo(OverlayScreen.HISTORY)
                    },
                    onOpenPlaylist = {
                        openPlaylist(it)
                    },
                    settingsSharedModifier = settingsSharedModifier,
                )
                }
            }
            OverlayScreen.SETTINGS -> Box(Modifier.fillMaxSize().then(settingsSharedModifier)) {
                SettingsScreen(
                settings = settings,
                currentAudioQuality = playbackAudioInfo?.let { "${it.label} · ${it.detail}" },
                availableAudioEffects = buildSet {
                    addAll(currentSong?.qualityHashes?.keys.orEmpty())
                    if (!currentSong?.hash.isNullOrBlank()) {
                        AudioEffectMode.entries.filter { it.canGenerateFromOriginal }.forEach { add(it.apiValue) }
                    }
                },
                onUpdate = { transform ->
                    val next = transform(settings)
                    settingsRepository.update { next }
                    if (next.playbackMode != settings.playbackMode) syncPlaybackContext(next.playbackMode)
                    if (next.audioEffect != settings.audioEffect || next.audioQuality != settings.audioQuality) {
                        if (radioPlayback) SonaPlaybackService.startRadio(context, action = "reload")
                        else currentSong?.let {
                            play(
                                it,
                                sourceLabel = playbackSourceLabel,
                                qualityOverride = next.audioQuality,
                                effectOverride = next.audioEffect,
                                startPositionMs = playbackPositionMs,
                            )
                        }
                    }
                },
                onOpenCache = { navigateTo(OverlayScreen.CACHE) },
                onOpenAbout = { navigateTo(OverlayScreen.ABOUT) },
                onBack = ::navigateBack,
            )
            }
            OverlayScreen.ABOUT -> AboutScreen(onBack = ::navigateBack)
            OverlayScreen.CACHE -> CacheScreen(
                settings = settings,
                onUpdate = settingsRepository::update,
                onBack = ::navigateBack,
            )
            OverlayScreen.LOGIN -> LoginScreen(
                client = kugouClient,
                onBack = ::navigateBack,
                onLogin = {
                    SessionExpiryBus.reset()
                    loggedIn = true
                    account = sessionRepository.account()
                    resetAccountPages(OverlayScreen.MINE)
                },
            )
            OverlayScreen.PLAYLIST -> selectedPlaylist?.let { playlist ->
                PlaybackInset {
                    PlaylistDetailScreen(
                        playlist = if (songLoad.complete) playlist.copy(songCount = playlistSongs.size) else playlist,
                        songs = visiblePlaylistSongs,
                        isLoading = playlistLoading,
                        error = playlistError,
                        isLoadingMore = playlistLoadingMore,
                        hasMore = playlistHasMore,
                        sortLabel = playlistSort.labelFor(playlistSortDirection),
                        currentSongId = currentSong?.id,
                        searchQuery = playlistSearchQuery,
                        onSearchQueryChange = { targetPage.filter = it },
                        onRetry = { targetPage.refresh(); if (loggedIn) userLibraryReloadKey++ },
                        onBack = ::navigateBack,
                        onPlaySong = { play(it, visiblePlaylistSongs, "${playlist.title}（歌单）") },
                        onMoreSong = { showSongActions(it, visiblePlaylistSongs, playlist) },
                        onPlayAll = { visiblePlaylistSongs.firstOrNull()?.let { song -> play(song, visiblePlaylistSongs, "${playlist.title}（歌单）") } },
                        onOpenSort = { showPlaylistSort = true },
                        collectionVisible = playlist.source == 1 && !isOwnOrSystemPlaylist(playlist, sessionRepository.session()?.userId),
                        collected = collectionConfirmed[collectionKey(playlist)] ?: (collectedPlaylist(playlist, userPlaylists, sessionRepository.session()?.userId) != null),
                        collectionBusy = collectionPending != null,
                        collectionKnown = (collectionsKnown && (targetPage.playlistDetails.snapshot.data != null || playlist.accountUserId > 0)) || !loggedIn,
                        onCollection = { requestPlaylistCollection(playlist) },
                    )
                }
            }
            OverlayScreen.SEARCH -> PlaybackInset {
                val search = targetPage.search
                val bucket = search.active
                val result = bucket.result.snapshot
                val songs = result.data?.songs.orEmpty()
                SearchScreen(
                    query = search.draft,
                    submittedQuery = search.submitted,
                    category = search.category,
                    results = if (search.category == SearchCategory.SONGS) songs else emptyList(),
                    playlistResults = result.data?.playlists.orEmpty(),
                    albumResults = if (search.category == SearchCategory.ALBUMS) songs else emptyList(),
                    artistResults = if (search.category == SearchCategory.ARTISTS) songs else emptyList(),
                    isLoading = search.submitted.isNotBlank() && result.initialLoading,
                    isRefreshing = result.loading && result.data != null,
                    error = result.error,
                    listState = bucket.scroll,
                    onQueryChange = { search.draft = it },
                    onSearch = search::submit,
                    onRefresh = { bucket.result.invalidate() },
                    onCategoryChange = { if (it != SearchCategory.SONGS) targetPage.selection.finish(); search.category = it },
                    onBack = ::navigateBack,
                    onPlaySong = { play(it, songs, "搜索：${search.submitted}") },
                    onMoreSong = { showSongActions(it, songs) },
                    onOpenPlaylist = { openPlaylist(it) },
                    onOpenAlbum = { openCollection(it, OverlayScreen.ALBUM) },
                    onOpenArtist = { openArtist(it) },
                )
            }
            OverlayScreen.ARTIST,
            OverlayScreen.ALBUM -> collectionSeedSong?.let { seed ->
                PlaybackInset {
                    SongCollectionScreen(
                        kind = if (targetOverlay == OverlayScreen.ARTIST) SongCollectionKind.ARTIST else SongCollectionKind.ALBUM,
                        seedSong = seed,
                        songs = visibleCollectionSongs,
                        isLoading = collectionLoading,
                        error = collectionError,
                        isLoadingMore = collectionLoadingMore,
                        hasMore = collectionHasMore,
                        currentSongId = currentSong?.id,
                        songCount = collectionSongs.size,
                        searchQuery = collectionSearchQuery,
                        onSearchQueryChange = { targetPage.filter = it },
                        tab = collectionTab,
                        onTabChange = { if (it != CollectionTab.SONGS) targetPage.selection.finish(); targetPage.collectionTab = it },
                        albums = visibleCollectionAlbums,
                        albumsLoading = collectionAlbumsLoading,
                        albumsError = collectionAlbumsError,
                        albumCount = collectionArtistDetail?.albumCount?.takeIf { it > 0 } ?: collectionAlbums.size,
                        albumView = collectionAlbumView,
                        onAlbumViewChange = { targetPage.albumView = it },
                        artistSort = targetPage.artistSort,
                        onArtistSortChange = {
                            targetPage.songs.invalidate(clear = true)
                            targetPage.artistSort = it
                        },
                        onOpenAlbum = { openCollection(it, OverlayScreen.ALBUM) },
                        artistIntro = collectionArtistDetail?.intro.orEmpty(),
                        headerArtworkUrl = collectionArtistDetail?.artworkUrl?.takeIf { it.isNotBlank() }
                            ?: collectionResolvedArtist?.artists?.firstOrNull {
                                it.id == collectionResolvedArtist?.artistId
                            }?.artworkUrl,
                        onRetry = targetPage::retry,
                        onRefresh = targetPage::refresh,
                        onBack = ::navigateBack,
                        onPlaySong = {
                            play(
                                it,
                                visibleCollectionSongs,
                                if (targetOverlay == OverlayScreen.ARTIST) "${seed.artist}（艺术家）" else "${seed.album.ifBlank { "未知专辑" }}（专辑）",
                            )
                        },
                        onMoreSong = { showSongActions(it, visibleCollectionSongs) },
                        onPlayAll = {
                            visibleCollectionSongs.firstOrNull()?.let { song ->
                                play(
                                    song,
                                    visibleCollectionSongs,
                                    if (targetOverlay == OverlayScreen.ARTIST) "${seed.artist}（艺术家）" else "${seed.album.ifBlank { "未知专辑" }}（专辑）",
                                )
                            }
                        },
                    )
                }
            }
            OverlayScreen.HISTORY -> PlaybackInset {
                HistoryScreen(
                    songs = sortedHistorySongs,
                    isLoading = userLibraryLoading,
                    error = userLibraryError,
                    sortLabel = playlistSort.labelFor(playlistSortDirection),
                    onBack = ::navigateBack,
                    onOpenSort = { showPlaylistSort = true },
                    onPlaySong = { play(it, sortedHistorySongs, "播放历史") },
                    onMoreSong = { showSongActions(it, sortedHistorySongs) },
                )
            }
            OverlayScreen.RECOMMEND -> PlaybackInset {
                RecommendScreen(
                    kind = recommendKind,
                    songs = recommendSongs,
                    isLoading = recommendLoading,
                    error = recommendError,
                    isLoggedIn = loggedIn,
                    onBack = ::navigateBack,
                    onRefresh = { targetPage.songs.invalidate() },
                    onPlaySong = { play(it, recommendSongs, recommendKind.title) },
                    onMoreSong = { showSongActions(it, recommendSongs) },
                    onPlayAll = {
                        recommendSongs.firstOrNull()?.let { song ->
                            play(song, recommendSongs, recommendKind.title)
                        }
                    },
                    onLogin = { navigateTo(OverlayScreen.LOGIN) },
                )
            }
            OverlayScreen.CHARTS -> PlaybackInset {
                ChartsScreen(
                    ranks = targetPage.charts.snapshot.data.orEmpty(),
                    isLoading = targetPage.charts.snapshot.initialLoading,
                    error = targetPage.charts.snapshot.error,
                    onBack = ::navigateBack,
                    onRefresh = { targetPage.charts.invalidate() },
                    onOpenChart = { openChart(it) },
                )
            }
            OverlayScreen.CHART -> PlaybackInset {
                val rank = requireNotNull(targetPage.rank)
                ChartDetailScreen(
                    rank = rank,
                    songs = recommendSongs,
                    isLoading = songLoad.initialLoading,
                    error = recommendError,
                    onBack = ::navigateBack,
                    onRefresh = { targetPage.songs.invalidate() },
                    onPlaySong = { play(it, recommendSongs, rank.name) },
                    onMoreSong = { showSongActions(it, recommendSongs) },
                    onPlayAll = {
                        recommendSongs.firstOrNull()?.let { song ->
                            play(song, recommendSongs, rank.name)
                        }
                    },
                )
            }
            OverlayScreen.NONE -> PlaybackInset {
                HomeScreen(
                    songs = homeSongs,
                    playlists = homePlaylists,
                    isLoading = homeLoading,
                    usingFallback = homeUsingFallback,
                    avatarUrl = account?.avatarUrl,
                    onPlaySong = { play(it, homeSongs, if (homeUsingFallback) "公开热门" else "首页推荐") },
                    onMoreSong = { showSongActions(it, homeSongs) },
                    onRefresh = { homeReloadKey++ },
                    onOpenSearch = { navigateTo(OverlayScreen.SEARCH) },
                    onOpenPlaylist = {
                        openPlaylist(it)
                    },
                    onOpenCharts = { navigateTo(OverlayScreen.CHARTS) },
                    onOpenProfile = { navigateTo(OverlayScreen.MINE) },
                    avatarSharedModifier = mineSharedModifier,
                    radioContent = {
                        PersonalRadioCard(radioState, playing = radioPlayback && isPlaying && radioState.current?.song?.id == timelineSongId,
                            onMode = { mode ->
                                if (radioPlayback) SonaPlaybackService.startRadio(context, mode = mode)
                                else scope.launch { radioController.preview(mode, force = true) }
                            },
                            onPlay = {
                                playbackResolveJob?.cancel(); playbackRequestGeneration++
                                if (radioPlayback && radioState.canResume) togglePlayback()
                                else SonaPlaybackService.startRadio(context, key = radioState.display?.key)
                            },
                            onDislike = {
                                if (radioPlayback && radioState.active) SonaPlaybackService.startRadio(context, action = "dislike")
                                else scope.launch { radioController.preview(force = true) }
                            },
                            onSelect = { track ->
                                playbackResolveJob?.cancel(); playbackRequestGeneration++
                                SonaPlaybackService.startRadio(context, key = track.key)
                            },
                            onRetry = {
                                if (radioPlayback || radioState.retryKey != null) SonaPlaybackService.startRadio(context, key = radioState.retryKey)
                                else scope.launch { radioController.preview(force = true) }
                            },
                            onLogin = { navigateTo(OverlayScreen.LOGIN) },
                            onMore = { song -> showSongActions(song, radioState.queue) })
                    },
                )
            }
        }
        CompositionLocalProvider(LocalSongSelection provides selectionContext) {
            // Raise the tools FAB above the mini player: Scaffold draws the bottom bar over
            // page content, so a plain 16dp inset would leave the FAB behind the mini.
            val toolsFabBottom = with(density) { bottomBarHeightPx.intValue.toDp() } + 16.dp
            // 删除（自建歌单）与专辑视图切换都收在 FAB；顶栏只留 返回/搜索（歌单页另留收藏星）。
            val deletableSelected = targetOverlay == OverlayScreen.PLAYLIST && selectedPlaylist?.let {
                it.kind == PlaylistKind.CREATED && it.accountUserId > 0 &&
                    it.accountUserId == sessionRepository.session()?.userId
            } == true
            val albumViewToggle = targetOverlay == OverlayScreen.ARTIST && collectionTab == CollectionTab.ALBUMS
            PageToolsFab(
                Modifier.align(Alignment.BottomEnd).padding(end = 16.dp, bottom = toolsFabBottom),
                onSort = when (targetOverlay) {
                    OverlayScreen.PLAYLIST, OverlayScreen.HISTORY -> ({ showPlaylistSort = true })
                    else -> null
                },
                sortMenu = if (targetOverlay == OverlayScreen.ARTIST && collectionTab == CollectionTab.SONGS) {
                    PageSortMenu(
                        // ArtistSongSort declaration order: HOT, NEW — same labels as the old chrome menu.
                        options = ArtistSongSort.entries.map { if (it == ArtistSongSort.NEW) "最新" else "热门" },
                        selectedIndex = targetPage.artistSort.ordinal,
                        onSelect = { index ->
                            val sort = ArtistSongSort.entries[index]
                            if (sort != targetPage.artistSort) {
                                targetPage.songs.invalidate(clear = true)
                                targetPage.artistSort = sort
                            }
                        },
                    )
                } else null,
                onRefresh = when (targetOverlay) {
                    OverlayScreen.PLAYLIST, OverlayScreen.ALBUM, OverlayScreen.ARTIST,
                    OverlayScreen.RECOMMEND, OverlayScreen.HISTORY, OverlayScreen.CHART -> retryOfflinePage
                    // Same reload the top bar used; gated on login like the old button.
                    OverlayScreen.MINE -> if (loggedIn) retryOfflinePage else null
                    else -> null
                },
                extraLabel = when {
                    targetOverlay == OverlayScreen.MINE && loggedIn -> "导入歌单链接"
                    deletableSelected -> "删除歌单"
                    albumViewToggle ->
                        if (collectionAlbumView == AlbumView.GRID) "切换为专辑列表" else "切换为专辑网格"
                    else -> null
                },
                extraIcon = when {
                    deletableSelected -> Icons.Rounded.Delete
                    albumViewToggle ->
                        if (collectionAlbumView == AlbumView.GRID) Icons.Rounded.ViewList else Icons.Rounded.GridView
                    else -> Icons.Rounded.PlaylistAdd
                },
                onExtra = when {
                    targetOverlay == OverlayScreen.MINE && loggedIn -> ({ showPlaylistImportDialog = true })
                    deletableSelected -> ({ playlistDeleteTarget = selectedPlaylist })
                    albumViewToggle -> ({
                        targetPage.albumView =
                            if (collectionAlbumView == AlbumView.GRID) AlbumView.LIST else AlbumView.GRID
                    })
                    else -> null
                },
            )
        }
        } // Song selection belongs to this page instance.
        } // Routed page content.
        } // Connectivity notice and routed content.
        } // SaveableStateProvider: scroll/expanded UI belongs to this navigation instance.
        } // AnimatedContent: only page content transitions; one persistent mini player.
        } // SharedTransitionLayout: 容器变换的作用域（我的页 / 设置页从中长出）。
        } // LocalPlaybackPadding
        } // Scaffold

        if (showPlayerSheet) {
            val sheetSong = currentSong
            if (sheetSong != null) {
                PlayerSheetOverlay(offsetPx = { playerSheet.offsetPx }, sheetAlpha = {
                    if (!playerSheet.closing) 1f else
                        ((1f - playerSheet.offsetPx / playerContainerHeightPx.coerceAtLeast(1f)) / 0.35f).coerceIn(0f, 1f)
                }, onDragStart = { playerSheet.beginOpenDrag() }, onDrag = { playerSheet.dragBy(it) },
                onDragEnd = { velocity -> playerSheet.finishDismissDrag(velocity) }) {
                    PlayerScreen(
                        uiState = playerUiState,
                        coverModifier = Modifier.onGloballyPositioned { coordinates ->
                            val pos = coordinates.positionInRoot()
                            val y = pos.y - playerSheet.offsetPx
                            playerCoverBounds = Rect(pos.x, y, pos.x + coordinates.size.width, y + coordinates.size.height)
                        }.graphicsLayer { alpha = if (sharedCover) 0f else 1f },
                        canSeek = canSeek,
                        song = sheetSong,
                        isPlaying = isPlaying,
                        positionMs = shownPositionMs(),
                        durationMs = shownDurationMs,
                        lyrics = displayLyrics,
                        lyricsLoading = lyricsLoading,
                        lyricsError = lyricsError,
                        playbackSourceLabel = playbackSourceLabel,
                        settings = settings,
                        audioInfo = playbackAudioInfo,
                        sleepTimerRemainingMs = sleepTimerRemainingMs,
                        sleepTimerTotalMs = sleepTimerTotalMs,
                        sleepWaitingForTrackEnd = sleepWaitingForTrackEnd,
                        sleepFinishCurrent = sleepFinishCurrent,
                        onUpdateSettings = settingsRepository::update,
                        onTogglePlaying = { togglePlayback() },
                        onSeek = ::seekSelectedSong,
                        onPrevious = { skip(-1) },
                        onNext = { skip(1) },
                        onClose = { closePlayerSheet() },
                        foreground = !playerSheet.closing,
                        transitionProgress = {
                            if (playerContainerHeightPx > 0f)
                                (1f - playerSheet.offsetPx / playerContainerHeightPx).coerceIn(0f, 1f) else 0f
                        },
                        gesturesEnabled = !showQueue && actionTarget == null && propertiesSong == null &&
                            addPlaylistSongs == null && artistChoiceSong == null && !showAuthExpiredDialog,
                        sheetOffset = { playerSheet.offsetPx },
                        onSheetDrag = playerSheet::dragBy,
                        onSheetDragEnd = playerSheet::finishDismissDrag,
                        onSheetDragCancel = playerSheet::cancelDrag,
                        onQueue = { showQueue = true },
                        radioModeLabel = if (radioPlayback) radioState.mode.title else null,
                        modeEnabled = !radioPlayback || !radioState.busy,
                        canPrevious = !radioPlayback || radioState.history.isNotEmpty(),
                        onCyclePlaybackMode = {
                            if (radioPlayback) SonaPlaybackService.startRadio(context, mode = radioState.mode.next())
                            else setPlaybackMode(settingsRepository.settings.value.playbackMode.next())
                        },
                        onSelectAudioQuality = { quality ->
                            settingsRepository.update { it.copy(audioQuality = quality) }
                            if (radioPlayback) SonaPlaybackService.startRadio(context, action = "reload")
                            else play(sheetSong, sourceLabel = playbackSourceLabel, qualityOverride = quality, startPositionMs = playbackPositionMs)
                        },
                        onSelectAudioEffect = { effect ->
                            settingsRepository.update { it.copy(audioEffect = effect) }
                            if (radioPlayback) SonaPlaybackService.startRadio(context, action = "reload")
                            else play(sheetSong, sourceLabel = playbackSourceLabel, effectOverride = effect, startPositionMs = playbackPositionMs)
                        },
                        onOpenArtist = {
                            openArtist(sheetSong)
                        },
                        onOpenArtistName = { artist -> openArtistName(sheetSong, artist) },
                        onOpenArtistIdentity = { artist ->
                            openCollection(sheetSong.copy(artist = artist.name, artistId = artist.id), OverlayScreen.ARTIST)
                        },
                        onOpenAlbum = {
                            openCollection(sheetSong, OverlayScreen.ALBUM)
                        },
                        onStartSleepTimer = { duration, finishCurrent ->
                            if (!SonaPlaybackService.startSleepTimer(duration, finishCurrent)) {
                                snack("请先开始播放")
                            }
                        },
                        onCancelSleepTimer = SonaPlaybackService::cancelSleepTimer,
                        onOpenSongActions = { showSongActions(sheetSong, queue.toList()) },
                    )
                }
            } else {
                LaunchedEffect(Unit) { playerSheet.hideImmediately() }
            }
        }
        // Touch shield for dismissal: the mini stays mounted for the whole close so a new
        // touch can grab it, but it must never sit ON TOP of the sheet. While closing the
        // fading sheet renders above it (z -1) so the page doesn't slide beneath the mini;
        // interruption happens by grabbing the sheet itself (observe-only overlay passes
        // the drag through to dragBy, which cancels closing). The same -1 covers the
        // interrupted re-open — otherwise the sheet opens beneath the mini and pops into
        // place at release instead of always opening on top of it.
        if (showMini && (playerSheet.closing || playerSheet.openingDrag)) {
            currentSong?.let { song ->
                Box(Modifier.align(Alignment.BottomCenter)
                    .zIndex(if (playerSheet.openingDrag || playerSheet.closing) -1f else 0f)
                    .background(MaterialTheme.colorScheme.surfaceContainer)) {
                    MiniPlayer(song, isPlaying, shownPositionMs(), shownDurationMs,
                        ::openPlayer, ::beginPlayerDragOpen, ::dragPlayerSheet, ::settlePlayerDragOpen,
                        ::togglePlayback, { showQueue = true }, controlsEnabled = !radioPlayback || !radioState.busy,
                        coverModifier = Modifier.graphicsLayer { alpha = if (sharedCover) 0f else 1f })
                }
            }
        }
        if (sharedCover) {
            val from = miniCoverBounds!!
            val to = playerCoverBounds!!
            currentSong?.let { song ->
                AlbumArtwork(song.accent, Modifier.size(with(density) { to.width.toDp() }, with(density) { to.height.toDp() })
                    .graphicsLayer {
                        transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0f, 0f)
                        val progress = if (playerContainerHeightPx > 0f)
                            (1f - playerSheet.offsetPx / playerContainerHeightPx).coerceIn(0f, 1f) else 0f
                        fun mix(a: Float, b: Float) = a + (b - a) * progress
                        translationX = mix(from.left, to.left)
                        translationY = mix(from.top, to.top)
                        scaleX = mix(from.width, to.width) / to.width.coerceAtLeast(1f)
                        scaleY = mix(from.height, to.height) / to.height.coerceAtLeast(1f)
                    }.testTag("shared-player-cover"), artworkUrl = song.artworkUrl)
            }
        }
        }
        }

        Box(Modifier.fillMaxSize()) {
            SnackbarHost(
                hostState = snackHostState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(
                        bottom = maxOf(
                            WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding(),
                            with(density) { bottomBarHeightPx.intValue.toDp() },
                        ) + 12.dp,
                    ),
            )
        }

        val hasModal = showQueue || actionTarget != null || propertiesSong != null || addPlaylistSongs != null ||
            showAuthExpiredDialog || artistChoiceSong != null || showPlaylistSort || collectionToRemove != null ||
            showPlaylistImportDialog || playlistDeleteTarget != null
        if (hasModal) PageModalTheme(currentSong.takeIf { showPlayerSheet }, page) {
            playlistDeleteTarget?.let { target ->
                AlertDialog(
                    onDismissRequest = { playlistDeleteTarget = null },
                    title = { Text("删除歌单？") },
                    text = { Text("将删除“${target.title}”，其中的歌曲会一并从你的歌单移除，此操作不可恢复。") },
                    confirmButton = { SonaTextButton(onClick = {
                        playlistDeleteTarget = null
                        deleteOwnPlaylist(target)
                    }) { Text("删除") } },
                    dismissButton = { SonaTextButton(onClick = { playlistDeleteTarget = null }) { Text("取消") } },
                )
            }

            collectionToRemove?.let { target ->
                AlertDialog(
                    onDismissRequest = { collectionToRemove = null },
                    title = { Text("取消收藏歌单？") },
                    text = { Text("仅从你的收藏中移除“${target.title}”，不影响原歌单和当前播放。") },
                    confirmButton = { SonaTextButton(onClick = {
                        collectionToRemove = null
                        mutatePlaylistCollection(target, remove = true)
                    }) { Text("取消收藏") } },
                    dismissButton = { SonaTextButton(onClick = { collectionToRemove = null }) { Text("保留") } },
                )
            }

            if (showQueue && currentSong != null) {
                ModalBottomSheet(onDismissRequest = { showQueue = false },
                    shape = SonaUi.sheetShape,
                    sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
                    QueueSheet(
                        songs = queue,
                        dynamicQueue = radioPlayback,
                        currentSong = currentSong!!,
                        shuffle = settings.playbackMode == PlaybackMode.SHUFFLE,
                        onToggleShuffle = {
                            setPlaybackMode(if (settingsRepository.settings.value.playbackMode == PlaybackMode.SHUFFLE)
                                PlaybackMode.LIST_LOOP else PlaybackMode.SHUFFLE)
                        },
                        onSelect = {
                            if (radioPlayback) radioController.keyForSong(it.id)?.let { key -> SonaPlaybackService.startRadio(context, key = key) }
                            else play(it)
                            showQueue = false
                        },
                        onMove = { from, to ->
                            queue.add(to, queue.removeAt(from))
                            persistQueue()
                            syncPlaybackContext()
                        },
                        onClear = {
                            playbackResolveJob?.cancel()
                            playbackRequestGeneration++
                            seekState.select(null)
                            queue.clear()
                            currentSong = null
                            playbackQueueRepository.clear()
                            SonaPlaybackService.stop()
                            radioController.deactivate()
                            showQueue = false
                        },
                        onDismiss = { showQueue = false },
                        onMore = { song -> showQueue = false; showSongActions(song, queue.toList()) },
                    )
                }
            }

            actionTarget?.let { target ->
                ModalBottomSheet(onDismissRequest = { actionTarget = null },
                    shape = SonaUi.sheetShape,
                    sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
                    SongActionSheet(
                        song = target.song,
                        onPlay = {
                            actionTarget = null
                            play(target.song, target.source)
                        },
                        onPlayNext = {
                            actionTarget = null
                            playNext(target.song)
                        },
                        onAddToQueue = {
                            actionTarget = null
                            addToQueue(target.song)
                        },
                        onAddToPlaylist = {
                            actionTarget = null
                            openAddSongs(listOf(target.song))
                        },
                        onArtist = { openArtist(target.song) },
                        onAlbum = { openCollection(target.song, OverlayScreen.ALBUM) },
                        onProperties = {
                            actionTarget = null
                            propertiesSong = target.song
                        },
                        onShare = {
                            actionTarget = null
                            shareSong(target.song)
                        },
                        onRemoveFromPlaylist = target.removeFromPlaylist?.let { pl ->
                            {
                                actionTarget = null
                                removeSongsFromPlaylist(pl, target.song)
                            }
                        },
                    )
                }
            }

            propertiesSong?.let { song ->
                SongPropertiesDialog(song = song, onDismiss = { propertiesSong = null })
            }

            addPlaylistSongs?.let { songs ->
                fun dismissBatch() { batchStopRequested = true; addPlaylistSongs = null }
                ModalBottomSheet(onDismissRequest = ::dismissBatch,
                    shape = SonaUi.sheetShape,
                    sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
                    AddToPlaylistSheet(songs = songs,
                        playlists = userPlaylists.filter { canAddToPlaylist(it, sessionRepository.session()?.userId) },
                        isLoggedIn = loggedIn, isLoading = addPlaylistLoading, libraryLoading = userLibraryLoading,
                        pendingPlaylistId = addPlaylistPendingId, report = batchReport, stopping = batchStopRequested,
                        onAdd = { addSongsToPlaylist(songs, it) }, onLogin = ::goToLoginAfterExpiry,
                        onDismiss = ::dismissBatch, onStop = { batchStopRequested = true })
                }
            }

            if (showPlaylistImportDialog) {
                PlaylistLinkImportDialog(
                    client = kugouClient,
                    onDismiss = { showPlaylistImportDialog = false },
                    onImported = { userLibraryReloadKey++ },
                )
            }

            if (showAuthExpiredDialog) {
                AlertDialog(
                    onDismissRequest = { showAuthExpiredDialog = false },
                    title = { Text("登录已过期") },
                    text = { Text("您的登录信息已失效，为了您的账号安全，请重新登录。") },
                    confirmButton = {
                        SonaTextButton(onClick = ::goToLoginAfterExpiry) { Text("去登录") }
                    },
                    dismissButton = {
                        SonaTextButton(onClick = { showAuthExpiredDialog = false }) { Text("稍后再说") }
                    },
                )
            }

            artistChoiceSong?.let { song ->
                ModalBottomSheet(onDismissRequest = { artistChoiceSong = null },
            shape = SonaUi.sheetShape,
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
                    ArtistChoiceSheet(
                        song = song,
                        onSelect = { artist ->
                            artistChoiceSong = null
                            openCollection(song.copy(artist = artist.name, artistId = artist.id), OverlayScreen.ARTIST)
                        },
                        onDismiss = { artistChoiceSong = null },
                    )
                }
            }

            if (showPlaylistSort) {
                ModalBottomSheet(onDismissRequest = { showPlaylistSort = false },
            shape = SonaUi.sheetShape,
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
                    PlaylistSortSheet(
                        selected = playlistSort,
                        direction = playlistSortDirection,
                        onApply = { sort, direction ->
                            page.playlistSort = sort
                            page.sortDirection = direction
                            showPlaylistSort = false
                        },
                        onDismiss = { showPlaylistSort = false },
                    )
                }
            }
        } // PageModalTheme: keep dialogs in the artwork scope they were opened from.
    }
}

/** Root-hosted dialogs must use the visible page's palette, not silently fall back to global. */
@Composable
private fun PageModalTheme(playerSong: Song?, page: PageEntry, content: @Composable () -> Unit) {
    when {
        playerSong != null -> PlayerArtworkTheme(playerSong.artworkUrl, content = content)
        page.screen == OverlayScreen.ARTIST -> {
            val artist = page.artist.snapshot.data
            val artwork = page.artistDetail.snapshot.data?.artworkUrl?.takeIf { it.isNotBlank() }
                ?: artist?.artists?.firstOrNull { it.id == artist?.artistId }?.artworkUrl
            DetailArtworkTheme(artwork, content)
        }
        page.screen == OverlayScreen.ALBUM -> DetailArtworkTheme(
            page.seedSong?.artworkUrl ?: page.songs.snapshot.data?.firstOrNull { !it.artworkUrl.isNullOrBlank() }?.artworkUrl,
            content,
        )
        page.screen == OverlayScreen.PLAYLIST -> DetailArtworkTheme((page.playlistDetails.snapshot.data ?: page.playlist)?.artworkUrl, content)
        else -> content()
    }
}

@Composable
private fun PlaybackInset(content: @Composable () -> Unit) {
    val padding = LocalPlaybackPadding.current
    Box(Modifier.fillMaxSize().padding(padding).consumeWindowInsets(padding)) { content() }
}
