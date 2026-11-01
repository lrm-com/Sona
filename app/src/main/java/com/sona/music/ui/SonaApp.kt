package com.sona.music.ui

import android.content.Intent
import android.util.Log
import androidx.core.content.ContextCompat
import androidx.compose.animation.AnimatedContent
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.RadioButton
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
import com.sona.music.data.ArtistSongSort
import com.sona.music.data.PagedSongLoader
import com.sona.music.data.OfflineContentRepository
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
import com.sona.music.model.Playlist
import com.sona.music.model.Song
import com.sona.music.model.SongArtist
import com.sona.music.playback.SonaPlaybackService
import com.sona.music.ui.components.pageMotion
import com.sona.music.ui.components.PlayerArtworkTheme
import com.sona.music.ui.components.DetailArtworkTheme
import com.sona.music.ui.components.PlayerSheetOverlay
import com.sona.music.ui.components.ArtistChoiceSheet
import com.sona.music.ui.components.ArtistAvatar
import com.sona.music.ui.components.AlbumArtwork
import com.sona.music.ui.components.AddToPlaylistSheet
import com.sona.music.ui.components.LocalWavyProgress
import com.sona.music.ui.components.MiniPlaybackProgress
import com.sona.music.ui.components.QueueSheet
import com.sona.music.ui.components.SonaLinearProgressIndicator
import com.sona.music.ui.components.SongActionSheet
import com.sona.music.ui.components.SongPropertiesDialog
import com.sona.music.ui.screens.AlbumView
import com.sona.music.ui.screens.CacheScreen
import com.sona.music.ui.screens.CollectionTab
import com.sona.music.ui.screens.HomeScreen
import com.sona.music.ui.screens.HistoryScreen
import com.sona.music.ui.screens.LoginScreen
import com.sona.music.ui.screens.MineScreen
import com.sona.music.ui.screens.PlayerScreen
import com.sona.music.ui.screens.PlaylistDetailScreen
import com.sona.music.ui.screens.RecommendKind
import com.sona.music.ui.screens.RecommendScreen
import com.sona.music.ui.screens.SearchCategory
import com.sona.music.ui.screens.SearchScreen
import com.sona.music.ui.screens.SettingsScreen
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
import kotlinx.coroutines.withContext
import kotlin.random.Random
import java.time.LocalDate

private val LocalBottomBarHeight = compositionLocalOf { mutableIntStateOf(0) }
private val LocalPlaybackPadding = compositionLocalOf { PaddingValues(0.dp) }
private data class SongActionTarget(val song: Song, val source: List<Song>)
private const val MAX_VIP_CLAIM_ATTEMPTS_PER_DAY = 3

@OptIn(ExperimentalMaterial3Api::class)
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
    val scope = rememberCoroutineScope()
    val radioController = remember(radio, kugouClient, sessionRepository) { radio ?: PersonalRadio(kugouClient::personalRadio,
        { sessionRepository.session()?.userId }, sessionRepository::radioMode, sessionRepository::saveRadioMode) }
    DisposableEffect(radioController) { onDispose { if (radio == null) radioController.close() } }
    val radioState by radioController.state.collectAsStateWithLifecycle()
    val radioPlayback by SonaPlaybackService.radioPlayback.collectAsStateWithLifecycle()
    val loadedSong by SonaPlaybackService.loadedSong.collectAsStateWithLifecycle()
    val density = LocalDensity.current
    val screenHeightPx = with(density) { LocalConfiguration.current.screenHeightDp.dp.toPx() }
    val restoredQueue = remember { playbackQueueRepository.load() }
    val restoredSongs = remember(restoredQueue) { restoredQueue.songs.map(::sanitizeSongMetadata) }
    val queue = remember { mutableStateListOf<Song>().apply { addAll(restoredSongs) } }
    var playerContainerHeightPx by remember { mutableFloatStateOf(screenHeightPx) }
    val playerSheet = rememberPlayerSheetState(playerContainerHeightPx, density.density)
    val playerUiState = rememberPlayerUiState()
    var miniCoverBounds by remember { mutableStateOf<Rect?>(null) }
    var playerCoverBounds by remember { mutableStateOf<Rect?>(null) }
    val seekState = remember { PlaybackSeekState() }
    var playbackResolveJob by remember { mutableStateOf<Job?>(null) }
    var playbackRequestGeneration by remember { mutableIntStateOf(0) }
    val showPlayerSheet = playerSheet.visible
    var currentSong by remember {
        mutableStateOf(restoredSongs.firstOrNull { it.id == restoredQueue.currentSongId })
    }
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
    val systemNextRequestCount by SonaPlaybackService.nextRequestCount.collectAsStateWithLifecycle()
    val systemPreviousRequestCount by SonaPlaybackService.previousRequestCount.collectAsStateWithLifecycle()
    var showQueue by rememberSaveable { mutableStateOf(false) }
    val snackHostState = remember { SnackbarHostState() }
    val bottomBarHeightPx = remember { mutableIntStateOf(0) }
    var coverSeedColor by remember(currentSong?.artworkUrl) { mutableStateOf<Int?>(null) }
    var playbackSourceLabel by rememberSaveable { mutableStateOf(if (restoredSongs.isNotEmpty()) "上次播放" else "当前播放队列") }
    var loggedIn by rememberSaveable { mutableStateOf(sessionRepository.session() != null) }
    var account by remember { mutableStateOf(sessionRepository.account()) }
    var userPlaylists by remember { mutableStateOf(emptyList<com.sona.music.model.Playlist>()) }
    var historyCount by remember { mutableStateOf(0) }
    var historySongs by remember { mutableStateOf(emptyList<Song>()) }
    var userLibraryLoading by remember { mutableStateOf(false) }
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
    var propertiesSong by remember { mutableStateOf<Song?>(null) }
    var artistChoiceSong by remember { mutableStateOf<Song?>(null) }
    var lyrics by remember { mutableStateOf(emptyList<LyricLine>()) }
    var lyricsLoading by remember { mutableStateOf(false) }
    var lyricsError by remember { mutableStateOf<String?>(null) }
    var handledNextRequestCount by remember { mutableStateOf(systemNextRequestCount) }
    var handledPreviousRequestCount by remember { mutableStateOf(systemPreviousRequestCount) }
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
    ) {
        navForwards = true
        if (playerSheet.visible) playerSheet.hideImmediately()
        navigation.push(PageEntry(target, playlist, seedSong, recommend ?: RecommendKind.DAILY))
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
        userLibraryLoading = false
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
    LaunchedEffect(accountEpoch, loggedIn, overlay) {
        if (loggedIn && overlay == OverlayScreen.NONE && !radioState.active && radioState.preview == null && !radioState.loading) {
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

    fun openPlayer() { if (currentSong != null) playerSheet.open() }
    fun beginPlayerDragOpen() { if (currentSong != null) playerSheet.beginOpenDrag() }
    fun dragPlayerSheet(deltaY: Float) { if (currentSong != null) playerSheet.dragBy(deltaY) }
    fun settlePlayerDragOpen(velocity: Float) { playerSheet.finishOpening(velocity) }
    fun closePlayerSheet() { playerSheet.close() }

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

    LaunchedEffect(accountEpoch, loggedIn, userLibraryReloadKey) {
        if (!loggedIn) {
            userPlaylists = emptyList()
            historyCount = 0
            historySongs = emptyList()
            return@LaunchedEffect
        }
        val userId = sessionRepository.session()?.userId ?: return@LaunchedEffect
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

    LaunchedEffect(accountEpoch, loggedIn, settings.autoClaimVip) {
        val today = LocalDate.now().toString()
        val userId = sessionRepository.session()?.userId
        if (!loggedIn || !settings.autoClaimVip) return@LaunchedEffect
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

    LaunchedEffect(accountEpoch, loggedIn, homeReloadKey) {
        homeLoading = true
        cancellableResult { kugouClient.loadHomeFeed() }
            .onSuccess { feed ->
                homeSongs = feed.songs.shuffled(Random(startupShuffleSeed + homeReloadKey))
                homePlaylists = feed.playlists.shuffled(Random(startupShuffleSeed + homeReloadKey * 31))
                homeUsingFallback = feed.usedFallback
            }
            .onFailure { homeUsingFallback = true }
        homeLoading = false
    }

    LaunchedEffect(currentSong?.id) {
        seekState.select(currentSong?.id)
        val song = currentSong ?: return@LaunchedEffect
        lyricsLoading = true
        lyricsError = null
        lyrics = emptyList()
        cancellableResult { kugouClient.loadLyrics(song) }
            .onSuccess { lyrics = it }
            .onFailure { lyricsError = it.message ?: "Lyrics load failed" }
        lyricsLoading = false
    }

    LaunchedEffect(currentSong?.id, currentSong?.artists) {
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

    LaunchedEffect(artistChoiceSong?.id) {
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
        playbackResolveJob = scope.launch {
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
                snack(
                    if (resolveAuthExpired) "登录已过期，请重新登录" else "网络不可用，且此歌曲没有完整缓存",
                )
            }
        }
    }

    fun showSongActions(song: Song, source: List<Song>) {
        actionTarget = SongActionTarget(sanitizeSongMetadata(song), source.map(::sanitizeSongMetadata))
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

    fun openPlaylist(playlist: Playlist) {
        navigateTo(OverlayScreen.PLAYLIST, playlist = playlist)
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
    LaunchedEffect(timelineSongId, loadedSong) {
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

    LaunchedEffect(systemNextRequestCount) {
        if (systemNextRequestCount != handledNextRequestCount) {
            handledNextRequestCount = systemNextRequestCount
            skip(1)
        }
    }

    LaunchedEffect(systemPreviousRequestCount) {
        if (systemPreviousRequestCount != handledPreviousRequestCount) {
            handledPreviousRequestCount = systemPreviousRequestCount
            skip(-1)
        }
    }

    SonaTheme(settings, coverSeedColor, artworkSystemBars = showPlayerSheet || overlay in setOf(OverlayScreen.ARTIST, OverlayScreen.ALBUM, OverlayScreen.PLAYLIST)) {
        CompositionLocalProvider(
            LocalWavyProgress provides settings.wavyProgress,
            LocalBottomBarHeight provides bottomBarHeightPx,
        ) {
        Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)
            .onSizeChanged { playerContainerHeightPx = it.height.toFloat() }) {
        val showMini = currentSong != null && overlay !in setOf(OverlayScreen.SETTINGS, OverlayScreen.CACHE, OverlayScreen.LOGIN)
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
        AnimatedContent(
            targetState = page,
            modifier = Modifier.semantics { if (showPlayerSheet) invisibleToUser() },
            transitionSpec = {
                val topLevel = initialState.screen in setOf(OverlayScreen.NONE, OverlayScreen.MINE) &&
                    targetState.screen in setOf(OverlayScreen.NONE, OverlayScreen.MINE)
                pageMotion(navForwards, topLevel, with(density) { 24.dp.roundToPx() })
            },
            label = "sonaScreen",
        ) { targetPage ->
        pageStateHolder.SaveableStateProvider(targetPage.id) {
        DisposableEffect(targetPage) {
            onDispose { if (!navigation.contains(targetPage)) pageStateHolder.removeState(targetPage.id) }
        }
        val targetOverlay = targetPage.screen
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
            OverlayScreen.RECOMMEND -> recommendSongs
            OverlayScreen.SEARCH -> if (targetPage.search.category == SearchCategory.SONGS)
                targetPage.search.active.result.snapshot.data?.songs.orEmpty() else emptyList()
            OverlayScreen.NONE -> (homeSongs.take(4) + homeSongs.drop(4).take(2).ifEmpty { homeSongs.takeLast(2) }).distinctBy { it.id }
            else -> emptyList()
        }
        CompositionLocalProvider(LocalSongSelection provides SongSelectionContext(targetPage.selection, selectable) {
            if (targetPage === page) openAddSongs(it, targetPage.selection)
        }) {
        when (targetOverlay) {
            OverlayScreen.MINE -> PlaybackInset {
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
                    onRefresh = { userLibraryReloadKey++ },
                    onOpenHistory = {
                        navigateTo(OverlayScreen.HISTORY)
                    },
                    onOpenPlaylist = {
                        openPlaylist(it)
                    },
                )
            }
            OverlayScreen.SETTINGS -> SettingsScreen(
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
                onBack = ::navigateBack,
            )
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
                        onMoreSong = { showSongActions(it, visiblePlaylistSongs) },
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
                    onOpenProfile = { navigateTo(OverlayScreen.MINE) },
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
                            onLogin = { navigateTo(OverlayScreen.LOGIN) })
                    },
                )
            }
        }
        } // Song selection belongs to this page instance.
        } // SaveableStateProvider: scroll/expanded UI belongs to this navigation instance.
        } // AnimatedContent: only page content transitions; one persistent mini player.
        } // LocalPlaybackPadding
        } // Scaffold

        if (showPlayerSheet) {
            val sheetSong = currentSong
            if (sheetSong != null) {
                PlayerSheetOverlay(offsetPx = { playerSheet.offsetPx }) {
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
                        lyrics = lyrics,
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
                    }, artworkUrl = song.artworkUrl)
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
            showAuthExpiredDialog || artistChoiceSong != null || showPlaylistSort || collectionToRemove != null
        if (hasModal) PageModalTheme(currentSong.takeIf { showPlayerSheet }, page) {
            collectionToRemove?.let { target ->
                AlertDialog(
                    onDismissRequest = { collectionToRemove = null },
                    title = { Text("取消收藏歌单？") },
                    text = { Text("仅从你的收藏中移除“${target.title}”，不影响原歌单和当前播放。") },
                    confirmButton = { TextButton(onClick = {
                        collectionToRemove = null
                        mutatePlaylistCollection(target, remove = true)
                    }) { Text("取消收藏") } },
                    dismissButton = { TextButton(onClick = { collectionToRemove = null }) { Text("保留") } },
                )
            }

            if (showQueue && currentSong != null) {
                ModalBottomSheet(onDismissRequest = { showQueue = false }) {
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
                    )
                }
            }

            actionTarget?.let { target ->
                ModalBottomSheet(onDismissRequest = { actionTarget = null }) {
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
                        onSelectMultiple = if (page.screen in setOf(OverlayScreen.NONE, OverlayScreen.SEARCH, OverlayScreen.ARTIST,
                            OverlayScreen.ALBUM, OverlayScreen.PLAYLIST, OverlayScreen.HISTORY, OverlayScreen.RECOMMEND) && !showPlayerSheet) ({
                            actionTarget = null
                            page.selection.start(target.song)
                        }) else null,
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
                    )
                }
            }

            propertiesSong?.let { song ->
                SongPropertiesDialog(song = song, onDismiss = { propertiesSong = null })
            }

            addPlaylistSongs?.let { songs ->
                fun dismissBatch() { batchStopRequested = true; addPlaylistSongs = null }
                ModalBottomSheet(onDismissRequest = ::dismissBatch) {
                    AddToPlaylistSheet(songs = songs,
                        playlists = userPlaylists.filter { canAddToPlaylist(it, sessionRepository.session()?.userId) },
                        isLoggedIn = loggedIn, isLoading = addPlaylistLoading, libraryLoading = userLibraryLoading,
                        pendingPlaylistId = addPlaylistPendingId, report = batchReport, stopping = batchStopRequested,
                        onAdd = { addSongsToPlaylist(songs, it) }, onLogin = ::goToLoginAfterExpiry,
                        onDismiss = ::dismissBatch, onStop = { batchStopRequested = true })
                }
            }

            if (showAuthExpiredDialog) {
                AlertDialog(
                    onDismissRequest = { showAuthExpiredDialog = false },
                    title = { Text("登录已过期") },
                    text = { Text("您的登录信息已失效，为了您的账号安全，请重新登录。") },
                    confirmButton = {
                        TextButton(onClick = ::goToLoginAfterExpiry) { Text("去登录") }
                    },
                    dismissButton = {
                        TextButton(onClick = { showAuthExpiredDialog = false }) { Text("稍后再说") }
                    },
                )
            }

            artistChoiceSong?.let { song ->
                ModalBottomSheet(onDismissRequest = { artistChoiceSong = null }) {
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
                ModalBottomSheet(onDismissRequest = { showPlaylistSort = false }) {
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
        playerSong != null -> PlayerArtworkTheme(playerSong.artworkUrl, content)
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

private fun sanitizeSongMetadata(song: Song): Song {
    fun clean(value: String): String {
        val extensions = listOf(".mp3", ".flac", ".wav", ".aac", ".m4a", ".ape")
        return extensions.fold(value.trim()) { current, extension ->
            if (current.endsWith(extension, ignoreCase = true)) current.dropLast(extension.length) else current
        }.trim()
    }
    val cleanTitle = clean(song.title)
    val parsed = listOf(" - ", "-").firstNotNullOfOrNull { marker ->
        cleanTitle.split(marker, limit = 2).takeIf { it.size == 2 && it[0].isNotBlank() && it[1].isNotBlank() }
    }
    val artist = when {
        song.artist != "Unknown artist" && song.artist.isNotBlank() -> clean(song.artist)
        parsed != null -> clean(parsed[0])
        else -> song.artist
    }
    val title = parsed?.let { clean(it[1]) } ?: cleanTitle
    return song.copy(title = title, artist = artist)
}

private fun PlaybackMode.next(): PlaybackMode = when (this) {
    PlaybackMode.SEQUENCE -> PlaybackMode.LIST_LOOP
    PlaybackMode.LIST_LOOP -> PlaybackMode.SINGLE_LOOP
    PlaybackMode.SINGLE_LOOP -> PlaybackMode.SHUFFLE
    PlaybackMode.SHUFFLE -> PlaybackMode.SEQUENCE
}

private fun randomQueueIndex(size: Int, currentIndex: Int): Int {
    if (size <= 1) return 0
    var next = Random.nextInt(size)
    if (next == currentIndex) next = (next + 1).mod(size)
    return next
}

private val PlaylistSort.label: String
    get() = when (this) {
        PlaylistSort.ADDED_DATE -> "添加时间"
        PlaylistSort.NAME -> "名称"
        PlaylistSort.ARTIST -> "艺术家"
        PlaylistSort.ALBUM -> "专辑"
        PlaylistSort.DURATION -> "时长"
    }

private fun PlaylistSort.labelFor(direction: SortDirection): String =
    "$label - ${if (direction == SortDirection.DESC) "倒序" else "正序"}"

private fun parseDurationForSort(value: String): Long {
    val parts = value.split(':').mapNotNull { it.toLongOrNull() }
    return when (parts.size) {
        2 -> parts[0] * 60 + parts[1]
        3 -> parts[0] * 3600 + parts[1] * 60 + parts[2]
        else -> 0L
    }
}

private fun sortSongs(songs: List<Song>, sort: PlaylistSort, direction: SortDirection): List<Song> {
    val ascending = when (sort) {
        PlaylistSort.ADDED_DATE -> if (songs.none { it.addedAt > 0 }) songs.asReversed() else songs.sortedBy { it.addedAt }
        PlaylistSort.NAME -> songs.sortedBy { it.title.lowercase() }
        PlaylistSort.ARTIST -> songs.sortedBy { it.artist.lowercase() }
        PlaylistSort.ALBUM -> songs.sortedBy { it.album.lowercase() }
        PlaylistSort.DURATION -> songs.sortedBy { parseDurationForSort(it.duration) }
    }
    return if (direction == SortDirection.ASC) ascending else ascending.asReversed()
}

/** 详情页列表内搜索：匹配标题 / 歌手 / 专辑。 */
private fun filterByQuery(songs: List<Song>, query: String): List<Song> {
    val clean = query.trim()
    if (clean.isEmpty()) return songs
    return songs.filter { song ->
        song.title.contains(clean, true) ||
            song.artist.contains(clean, true) ||
            song.album.contains(clean, true)
    }
}

private fun splitArtistNames(value: String): List<String> =
    value
        .split(" / ", "/", "、", "，", ",", "&", " feat. ", " ft. ")
        .map { it.trim() }
        .filter { it.isNotBlank() }
        .distinct()
        .ifEmpty { listOf(value.ifBlank { "未知歌手" }) }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PlaylistSortSheet(
    selected: PlaylistSort,
    direction: SortDirection,
    onApply: (PlaylistSort, SortDirection) -> Unit,
    onDismiss: () -> Unit,
) {
    var pendingSort by rememberSaveable { mutableStateOf(selected.name) }
    var pendingDirection by rememberSaveable { mutableStateOf(direction.name) }
    val currentSort = PlaylistSort.valueOf(pendingSort)
    val currentDirection = SortDirection.valueOf(pendingDirection)
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
        Text("排序", style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(bottom = 4.dp))
        PlaylistSort.entries.forEach { sort ->
            Row(
                modifier = Modifier.fillMaxWidth().clickable { pendingSort = sort.name }.padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                RadioButton(selected = currentSort == sort, onClick = { pendingSort = sort.name })
                Text(sort.label, style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(start = 12.dp))
            }
        }
        Text(
            "顺序",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.labelLarge,
            modifier = Modifier.padding(top = 12.dp),
        )
        SingleChoiceSegmentedButtonRow(
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
        ) {
            SortDirection.entries.forEachIndexed { index, item ->
                SegmentedButton(
                    selected = currentDirection == item,
                    onClick = { pendingDirection = item.name },
                    shape = SegmentedButtonDefaults.itemShape(index = index, count = SortDirection.entries.size),
                ) {
                    Text(if (item == SortDirection.ASC) "正序" else "倒序")
                }
            }
        }
        Text(
            "默认按添加时间倒序排列，最新在前。",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(top = 12.dp, bottom = 4.dp),
        )
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 16.dp),
            horizontalArrangement = Arrangement.End,
        ) {
            TextButton(onClick = onDismiss) { Text("取消") }
            TextButton(onClick = { onApply(currentSort, currentDirection) }) { Text("确定") }
        }
    }
}

@Composable
private fun PlaybackInset(content: @Composable () -> Unit) {
    val padding = LocalPlaybackPadding.current
    Box(Modifier.fillMaxSize().padding(padding).consumeWindowInsets(padding)) { content() }
}

@Composable
private fun MiniPlayer(
    song: Song,
    isPlaying: Boolean,
    positionMs: Long,
    durationMs: Long,
    onOpen: () -> Unit,
    onBeginOpenDrag: () -> Unit,
    onDragOpen: (Float) -> Unit,
    onEndOpenDrag: (Float) -> Unit,
    onToggle: () -> Unit,
    onQueue: () -> Unit,
    controlsEnabled: Boolean = true,
    coverModifier: Modifier = Modifier,
) {
    var dragStarted by remember { mutableStateOf(false) }
    Surface(
        modifier = Modifier.navigationBarsPadding().padding(bottom = 4.dp).testTag("mini-player"),
        color = MaterialTheme.colorScheme.surfaceContainer,
        tonalElevation = 3.dp,
    ) {
        Column(modifier = Modifier.draggable(
            state = rememberDraggableState { amount ->
                if (!dragStarted && amount < 0f) { dragStarted = true; onBeginOpenDrag() }
                if (dragStarted) onDragOpen(amount)
            },
            orientation = Orientation.Vertical,
            onDragStarted = { dragStarted = false },
            onDragStopped = { velocity ->
                if (dragStarted) onEndOpenDrag(velocity)
                dragStarted = false
            },
        )) {
            MiniPlaybackProgress(
                progress = if (durationMs > 0L) (positionMs.toFloat() / durationMs).coerceIn(0f, 1f) else 0f,
                playing = isPlaying,
                wavy = LocalWavyProgress.current,
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                .clickable(onClick = onOpen)
                .padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
            AlbumArtwork(song.accent, Modifier.size(46.dp).then(coverModifier), artworkUrl = song.artworkUrl)
            Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                Text(song.title, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.titleMedium)
                Text(
                    song.artist,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            IconButton(onClick = onToggle, enabled = controlsEnabled) {
                AnimatedContent(
                    targetState = isPlaying,
                    transitionSpec = {
                        (fadeIn(tween(140)) + scaleIn(tween(180), initialScale = 0.72f)) togetherWith
                            (fadeOut(tween(100)) + scaleOut(tween(140), targetScale = 0.72f))
                    },
                    label = "miniPlayerToggle",
                ) { playing ->
                    Icon(
                        if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (playing) "暂停" else "播放",
                    )
                }
            }
            IconButton(onClick = onQueue) {
                Icon(Icons.AutoMirrored.Rounded.QueueMusic, contentDescription = "播放列表")
            }
            }
        }
    }
}
