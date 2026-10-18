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
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.IntOffset
import androidx.lifecycle.compose.collectAsStateWithLifecycle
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
import com.sona.music.ui.nav.CollectionLoadPolicy
import com.sona.music.ui.nav.CollectionPageState
import com.sona.music.ui.nav.AlbumLoadPolicy
import com.sona.music.ui.nav.PlaylistPageState
import com.sona.music.ui.nav.RecommendPageState
import com.sona.music.ui.nav.SearchCacheEntry
import com.sona.music.ui.nav.SearchCacheKey
import com.sona.music.ui.nav.SearchLoadPolicy
import com.sona.music.ui.nav.SearchPageState
import com.sona.music.ui.nav.SearchResultCache
import com.sona.music.playback.SonaPlaybackService
import com.sona.music.ui.components.AlbumArtwork
import com.sona.music.ui.components.AddToPlaylistSheet
import com.sona.music.ui.components.DragVelocityTracker
import com.sona.music.ui.components.SheetDismissPolicy
import com.sona.music.ui.components.LocalWavyProgress
import com.sona.music.ui.components.QueueSheet
import com.sona.music.ui.components.SonaLinearProgressIndicator
import com.sona.music.ui.components.SongActionSheet
import com.sona.music.ui.components.SongPropertiesDialog
import com.sona.music.ui.components.WaveProgressTrack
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
import com.sona.music.ui.theme.SonaTheme
import com.sona.music.ui.theme.extractCoverSeedColor
import kotlinx.coroutines.delay
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.random.Random
import java.time.LocalDate

private enum class OverlayScreen { NONE, MINE, SETTINGS, CACHE, LOGIN, PLAYER, PLAYLIST, SEARCH, ARTIST, ALBUM, HISTORY, RECOMMEND }
private enum class PlaylistSort { ADDED_DATE, NAME, ARTIST, ALBUM, DURATION }
private enum class SortDirection { ASC, DESC }

private val LocalBottomBarHeight = compositionLocalOf { mutableIntStateOf(0) }
private data class SongActionTarget(val song: Song, val source: List<Song>)
/** 导航页面实例快照：持有状态实例本身，返回时整体恢复（含已加载数据与滚动位置）。 */
private data class OverlaySnapshot(
    val screen: OverlayScreen,
    val collection: CollectionPageState?,
    val playlist: PlaylistPageState?,
    val search: SearchPageState,
    val recommend: RecommendPageState?,
    val recommendKind: RecommendKind,
    val playlistSortName: String,
    val playlistSortDirectionName: String,
)

private const val MAX_VIP_CLAIM_ATTEMPTS_PER_DAY = 3

/** Material 3 标准缓动：cubic-bezier(0.2, 0, 0, 1)。 */
private val M3StandardEasing = CubicBezierEasing(0.2f, 0f, 0f, 1f)

/** 共享轴 X（M3 shared axis）：进入 300ms、退出 190ms。 */
private val M3SlideIn = tween<IntOffset>(durationMillis = 300, easing = M3StandardEasing)
private val M3SlideOut = tween<IntOffset>(durationMillis = 190, easing = M3StandardEasing)
private val M3EnterFade = tween<Float>(durationMillis = 300, easing = M3StandardEasing)
private val M3ExitFade = tween<Float>(durationMillis = 190, easing = M3StandardEasing)
private val M3FadeThroughOut = tween<Float>(durationMillis = 120, easing = M3StandardEasing)
private val M3FadeThroughIn = tween<Float>(durationMillis = 240, delayMillis = 80, easing = M3StandardEasing)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SonaApp(
    settingsRepository: SettingsRepository,
    sessionRepository: SessionRepository,
    kugouClient: KugouDirectClient,
    playbackQueueRepository: PlaybackQueueRepository,
    offlineContentRepository: OfflineContentRepository,
) {
    val settings by settingsRepository.settings.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val screenHeightPx = with(density) { LocalConfiguration.current.screenHeightDp.dp.toPx() }
    // 下拉收起的松手速度阈值：600dp/s 换算成 px/s。
    val dismissVelocityPx = with(density) { SheetDismissPolicy.DISMISS_VELOCITY_DP_PER_SECOND.dp.toPx() }
    val restoredQueue = remember { playbackQueueRepository.load() }
    val restoredSongs = remember(restoredQueue) { restoredQueue.songs.map(::sanitizeSongMetadata) }
    val queue = remember { mutableStateListOf<Song>().apply { addAll(restoredSongs) } }
    var overlayName by rememberSaveable { mutableStateOf(OverlayScreen.NONE.name) }
    var showPlayerSheet by rememberSaveable { mutableStateOf(false) }
    var playerSheetOffsetPx by remember { mutableFloatStateOf(0f) }
    var playerSheetDragging by remember { mutableStateOf(false) }
    val playerDragVelocity = remember { DragVelocityTracker() }
    var currentSong by remember {
        mutableStateOf(restoredSongs.firstOrNull { it.id == restoredQueue.currentSongId })
    }
    val isPlaying by SonaPlaybackService.isPlaying.collectAsStateWithLifecycle()
    val playbackPositionMs by SonaPlaybackService.positionMs.collectAsStateWithLifecycle()
    val playbackDurationMs by SonaPlaybackService.durationMs.collectAsStateWithLifecycle()
    val playbackAudioInfo by SonaPlaybackService.audioInfo.collectAsStateWithLifecycle()
    val sleepTimerRemainingMs by SonaPlaybackService.sleepTimerRemainingMs.collectAsStateWithLifecycle()
    val sleepTimerTotalMs by SonaPlaybackService.sleepTimerTotalMs.collectAsStateWithLifecycle()
    val sleepWaitingForTrackEnd by SonaPlaybackService.sleepWaitingForTrackEnd.collectAsStateWithLifecycle()
    val sleepFinishCurrent by SonaPlaybackService.sleepFinishCurrent.collectAsStateWithLifecycle()
    val playbackError by SonaPlaybackService.playbackError.collectAsStateWithLifecycle()
    val playbackEndedCount by SonaPlaybackService.endedCount.collectAsStateWithLifecycle()
    val systemNextRequestCount by SonaPlaybackService.nextRequestCount.collectAsStateWithLifecycle()
    val systemPreviousRequestCount by SonaPlaybackService.previousRequestCount.collectAsStateWithLifecycle()
    var showQueue by rememberSaveable { mutableStateOf(false) }
    val snackHostState = remember { SnackbarHostState() }
    val bottomBarHeightPx = remember { mutableIntStateOf(0) }
    var coverSeedColor by remember { mutableStateOf<Int?>(null) }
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
    var recommendKindName by rememberSaveable { mutableStateOf(RecommendKind.DAILY.name) }
    // 按导航页面实例持有状态：返回已加载页面时不清空、不重载，Tab/筛选/滚动位置都在实例里。
    var collectionPage by remember { mutableStateOf<CollectionPageState?>(null) }
    var playlistPage by remember { mutableStateOf<PlaylistPageState?>(null) }
    var recommendPage by remember { mutableStateOf<RecommendPageState?>(null) }
    val searchPage = remember { SearchPageState() }
    val searchCache = remember { SearchResultCache() }
    var playlistSortName by rememberSaveable { mutableStateOf(PlaylistSort.ADDED_DATE.name) }
    var playlistSortDirectionName by rememberSaveable { mutableStateOf(SortDirection.DESC.name) }
    var showPlaylistSort by rememberSaveable { mutableStateOf(false) }
    var actionTarget by remember { mutableStateOf<SongActionTarget?>(null) }
    var addPlaylistSong by remember { mutableStateOf<Song?>(null) }
    var addPlaylistLoading by remember { mutableStateOf(false) }
    var addPlaylistPendingId by remember { mutableStateOf<String?>(null) }
    var showAuthExpiredDialog by rememberSaveable { mutableStateOf(false) }
    var propertiesSong by remember { mutableStateOf<Song?>(null) }
    var artistChoiceSong by remember { mutableStateOf<Song?>(null) }
    var lyrics by remember { mutableStateOf(emptyList<LyricLine>()) }
    var lyricsLoading by remember { mutableStateOf(false) }
    var lyricsError by remember { mutableStateOf<String?>(null) }
    var handledEndedCount by rememberSaveable { mutableStateOf(0) }
    var handledNextRequestCount by remember { mutableStateOf(systemNextRequestCount) }
    var handledPreviousRequestCount by remember { mutableStateOf(systemPreviousRequestCount) }
    val overlayHistory = remember { mutableStateListOf<OverlaySnapshot>() }
    var navForwards by remember { mutableStateOf(true) }
    val startupShuffleSeed = remember { System.nanoTime().toInt() }
    val overlay = runCatching { OverlayScreen.valueOf(overlayName) }.getOrDefault(OverlayScreen.NONE)
    val recommendKind = runCatching { RecommendKind.valueOf(recommendKindName) }.getOrDefault(RecommendKind.DAILY)
    val visibleOverlay = when {
        overlay == OverlayScreen.PLAYER -> OverlayScreen.NONE
        overlay == OverlayScreen.PLAYLIST && playlistPage == null -> OverlayScreen.NONE
        (overlay == OverlayScreen.ARTIST || overlay == OverlayScreen.ALBUM) && collectionPage?.seedSong == null -> OverlayScreen.NONE
        else -> overlay
    }
    val playlistSort = PlaylistSort.valueOf(playlistSortName)
    val playlistSortDirection = SortDirection.valueOf(playlistSortDirectionName)
    val playlistSongs = playlistPage?.songs.orEmpty()
    val sortedPlaylistSongs = remember(playlistSongs, playlistSort, playlistSortDirection) {
        when (playlistSort) {
            PlaylistSort.ADDED_DATE -> when {
                playlistSongs.none { it.addedAt > 0 } && playlistSortDirection == SortDirection.DESC -> playlistSongs
                playlistSongs.none { it.addedAt > 0 } -> playlistSongs.asReversed()
                playlistSortDirection == SortDirection.DESC -> playlistSongs.sortedByDescending { it.addedAt }
                else -> playlistSongs.sortedBy { it.addedAt }
            }
            PlaylistSort.NAME -> if (playlistSortDirection == SortDirection.DESC) playlistSongs.sortedByDescending { it.title.lowercase() } else playlistSongs.sortedBy { it.title.lowercase() }
            PlaylistSort.ARTIST -> if (playlistSortDirection == SortDirection.DESC) playlistSongs.sortedByDescending { it.artist.lowercase() } else playlistSongs.sortedBy { it.artist.lowercase() }
            PlaylistSort.ALBUM -> if (playlistSortDirection == SortDirection.DESC) playlistSongs.sortedByDescending { it.album.lowercase() } else playlistSongs.sortedBy { it.album.lowercase() }
            PlaylistSort.DURATION -> if (playlistSortDirection == SortDirection.DESC) playlistSongs.sortedByDescending { parseDurationForSort(it.duration) } else playlistSongs.sortedBy { parseDurationForSort(it.duration) }
        }
    }
    val sortedHistorySongs = remember(historySongs, playlistSort, playlistSortDirection) {
        when (playlistSort) {
            PlaylistSort.ADDED_DATE -> when {
                historySongs.none { it.addedAt > 0 } && playlistSortDirection == SortDirection.DESC -> historySongs
                historySongs.none { it.addedAt > 0 } -> historySongs.asReversed()
                playlistSortDirection == SortDirection.DESC -> historySongs.sortedByDescending { it.addedAt }
                else -> historySongs.sortedBy { it.addedAt }
            }
            PlaylistSort.NAME -> if (playlistSortDirection == SortDirection.DESC) historySongs.sortedByDescending { it.title.lowercase() } else historySongs.sortedBy { it.title.lowercase() }
            PlaylistSort.ARTIST -> if (playlistSortDirection == SortDirection.DESC) historySongs.sortedByDescending { it.artist.lowercase() } else historySongs.sortedBy { it.artist.lowercase() }
            PlaylistSort.ALBUM -> if (playlistSortDirection == SortDirection.DESC) historySongs.sortedByDescending { it.album.lowercase() } else historySongs.sortedBy { it.album.lowercase() }
            PlaylistSort.DURATION -> if (playlistSortDirection == SortDirection.DESC) historySongs.sortedByDescending { parseDurationForSort(it.duration) } else historySongs.sortedBy { parseDurationForSort(it.duration) }
        }
    }
    val playlistSearchQuery = playlistPage?.searchQuery.orEmpty()
    val visiblePlaylistSongs = remember(sortedPlaylistSongs, playlistSearchQuery) {
        filterByQuery(sortedPlaylistSongs, playlistSearchQuery)
    }
    val collectionSearchQuery = collectionPage?.searchQuery.orEmpty()
    val collectionSongs = collectionPage?.songs.orEmpty()
    val collectionAlbums = collectionPage?.albums.orEmpty()
    val visibleCollectionSongs = remember(collectionSongs, collectionSearchQuery) {
        filterByQuery(collectionSongs, collectionSearchQuery)
    }
    val visibleCollectionAlbums = remember(collectionAlbums, collectionSearchQuery) {
        filterByQuery(collectionAlbums, collectionSearchQuery)
    }

    fun currentOverlaySnapshot() = OverlaySnapshot(
        screen = visibleOverlay,
        collection = collectionPage,
        playlist = playlistPage,
        search = searchPage,
        recommend = recommendPage,
        recommendKind = recommendKind,
        playlistSortName = playlistSortName,
        playlistSortDirectionName = playlistSortDirectionName,
    )

    fun navigateTo(
        target: OverlayScreen,
        playlist: Playlist? = null,
        seedSong: Song? = null,
        recommend: RecommendKind? = null,
    ) {
        if (overlayHistory.size >= 80) overlayHistory.removeAt(0)
        overlayHistory.add(currentOverlaySnapshot())
        navForwards = true
        when (target) {
            OverlayScreen.PLAYLIST -> playlist?.let { playlistPage = PlaylistPageState(it) }
            OverlayScreen.ARTIST,
            OverlayScreen.ALBUM,
            -> seedSong?.let { seed ->
                collectionPage = CollectionPageState().also {
                    it.seedSong = seed
                    it.kind = target.name
                }
            }
            OverlayScreen.RECOMMEND -> recommend?.let {
                recommendKindName = it.name
                recommendPage = RecommendPageState(it)
            }
            else -> Unit
        }
        overlayName = target.name
    }

    fun navigateBack() {
        navForwards = false
        if (overlayHistory.isEmpty()) {
            overlayName = OverlayScreen.NONE.name
            return
        }
        val previous = overlayHistory.removeAt(overlayHistory.lastIndex)
        // 页面实例整体恢复：已加载数据、Tab、筛选、排序、展示模式、滚动位置都不丢。
        collectionPage = previous.collection
        playlistPage = previous.playlist
        recommendPage = previous.recommend
        recommendKindName = previous.recommendKind.name
        playlistSortName = previous.playlistSortName
        playlistSortDirectionName = previous.playlistSortDirectionName
        overlayName = previous.screen.name
    }

    fun snack(message: String) {
        scope.launch { snackHostState.showSnackbar(message) }
    }

    fun persistQueue() {
        playbackQueueRepository.save(queue, currentSong?.id)
    }

    fun openPlayer() {
        if (currentSong == null) return
        showPlayerSheet = true
        playerSheetDragging = false
        playerDragVelocity.reset()
        playerSheetOffsetPx = screenHeightPx
        scope.launch {
            delay(16)
            playerSheetOffsetPx = 0f
        }
    }

    fun beginPlayerDragOpen() {
        if (currentSong == null) return
        showPlayerSheet = true
        playerSheetDragging = true
        playerDragVelocity.reset()
        playerSheetOffsetPx = screenHeightPx
    }

    fun dragPlayerSheet(deltaY: Float) {
        if (currentSong == null) return
        if (!showPlayerSheet) beginPlayerDragOpen()
        playerDragVelocity.addSample(android.os.SystemClock.uptimeMillis(), deltaY)
        playerSheetOffsetPx = (playerSheetOffsetPx + deltaY).coerceIn(0f, screenHeightPx)
    }

    fun settlePlayerDragOpen() {
        if (!showPlayerSheet) return
        playerSheetDragging = false
        val velocity = playerDragVelocity.velocityPxPerSecond()
        playerDragVelocity.reset()
        if (SheetDismissPolicy.shouldOpen(playerSheetOffsetPx, screenHeightPx) && velocity > -dismissVelocityPx) {
            playerSheetOffsetPx = 0f
        } else {
            playerSheetOffsetPx = screenHeightPx
            scope.launch {
                delay(220)
                showPlayerSheet = false
                playerSheetOffsetPx = 0f
            }
        }
    }

    fun closePlayerSheet() {
        playerSheetDragging = false
        playerDragVelocity.reset()
        playerSheetOffsetPx = screenHeightPx
        scope.launch {
            delay(220)
            showPlayerSheet = false
            playerSheetOffsetPx = 0f
        }
    }

    fun beginPlayerDragDismiss() {
        if (!showPlayerSheet || currentSong == null) return
        playerSheetDragging = true
        playerDragVelocity.reset()
    }

    fun settlePlayerDragDismiss() {
        if (!showPlayerSheet) return
        playerSheetDragging = false
        val velocity = playerDragVelocity.velocityPxPerSecond()
        playerDragVelocity.reset()
        if (SheetDismissPolicy.shouldDismiss(
                offsetPx = playerSheetOffsetPx,
                sheetHeightPx = screenHeightPx,
                velocityYPxPerS = velocity,
                dismissVelocityPxPerS = dismissVelocityPx,
            )
        ) {
            closePlayerSheet()
        } else {
            playerSheetOffsetPx = 0f
        }
    }

    LaunchedEffect(overlay, visibleOverlay, currentSong?.id) {
        if (overlay == OverlayScreen.PLAYER) {
            if (currentSong != null) showPlayerSheet = true
            navigateBack()
        } else if (overlay != visibleOverlay) {
            navigateBack()
        }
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

    LaunchedEffect(loggedIn, userLibraryReloadKey) {
        if (!loggedIn) {
            userPlaylists = emptyList()
            historyCount = 0
            historySongs = emptyList()
            return@LaunchedEffect
        }
        val userId = sessionRepository.session()?.userId ?: return@LaunchedEffect
        val cachedLibrary = withContext(Dispatchers.IO) {
            offlineContentRepository.loadUserLibrary(userId)
        }
        if (cachedLibrary != null) {
            userPlaylists = cachedLibrary.playlists
            historySongs = cachedLibrary.historySongs
            historyCount = cachedLibrary.historySongs.size
        }
        userLibraryLoading = cachedLibrary == null
        userLibraryError = null
        val result = runCatching { kugouClient.loadUserLibrary() }
        val library = result.getOrNull()
        if (library != null) {
            account = library.account
            userPlaylists = if (library.playlistsLoaded) library.playlists else cachedLibrary?.playlists.orEmpty()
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

    LaunchedEffect(loggedIn, settings.autoClaimVip) {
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
        runCatching { kugouClient.claimDailyVip(today) }
            .onSuccess {
                settingsRepository.setLastVipClaimDate(today, userId)
                settingsRepository.clearVipClaimAttempt(userId)
                userLibraryReloadKey++
            }
            .onFailure { Log.e("SonaVip", "daily VIP claim failed: ${it.message}") }
    }

    LaunchedEffect(loggedIn, homeReloadKey) {
        homeLoading = true
        runCatching { kugouClient.loadHomeFeed() }
            .onSuccess { feed ->
                if (feed.songs.isNotEmpty()) {
                    val refreshedSongs = feed.songs.shuffled(Random(startupShuffleSeed + homeReloadKey))
                    homeSongs = refreshedSongs
                }
                if (feed.playlists.isNotEmpty()) {
                    homePlaylists = feed.playlists.shuffled(Random(startupShuffleSeed + homeReloadKey * 31))
                }
                homeUsingFallback = feed.usedFallback
            }
            .onFailure { homeUsingFallback = true }
        homeLoading = false
    }

    LaunchedEffect(recommendPage, recommendPage?.reloadKey) {
        val page = recommendPage ?: return@LaunchedEffect
        if (!loggedIn) {
            page.songs = emptyList()
            page.songsLoaded = true
            page.error = null
            page.loading = false
            page.loadedGeneration = page.reloadKey
            return@LaunchedEffect
        }
        if (page.songsLoaded && !page.loading && page.loadedGeneration == page.reloadKey) {
            // 返回已加载页面：不清空、不转圈。
            return@LaunchedEffect
        }
        page.loading = true
        page.error = null
        runCatching {
            when (page.kind) {
                RecommendKind.DAILY -> kugouClient.recommendSongs()
                RecommendKind.PERSONAL_FM -> kugouClient.personalFmSongs()
            }
        }
            .onSuccess {
                page.songs = it
                page.songsLoaded = true
                page.loadedGeneration = page.reloadKey
            }
            .onFailure { error ->
                if (error is CancellationException) throw error
                page.error = error.message ?: "${page.kind.title}加载失败"
            }
        page.loading = false
    }

    LaunchedEffect(playlistPage, playlistPage?.reloadKey) {
        val page = playlistPage ?: return@LaunchedEffect
        val playlist = page.playlist
        val userId = sessionRepository.session()?.userId
        if (page.songsComplete && !page.loading && page.loadedGeneration == page.reloadKey) {
            // 返回已加载页面：不清空、不转圈。
            return@LaunchedEffect
        }
        if (!page.songsLoaded) {
            val cachedSongs = withContext(Dispatchers.IO) {
                offlineContentRepository.loadPlaylistSongs(userId, playlist)
            }
            if (cachedSongs != null) {
                page.songs = cachedSongs
                page.songsLoaded = true
                // 离线缓存只作展示兜底，仍需网络校验，不标记完成。
            }
        }
        page.loading = !page.songsLoaded
        page.error = null
        page.hasMore = true
        page.loadingMore = page.songsLoaded
        val loader = PagedSongLoader(
            fetchPage = { pageNo, pageSize -> kugouClient.loadPlaylistSongPage(playlist, pageNo, pageSize) },
            pageSize = 200,
            onPageLoaded = { snapshot, phase, error ->
                if (error is CancellationException) throw error
                page.songs = snapshot
                page.songsLoaded = true
                page.hasMore = phase == PagedSongLoader.Phase.FIRST || phase == PagedSongLoader.Phase.REMAINING
                page.loadingMore = phase == PagedSongLoader.Phase.REMAINING
                if (phase == PagedSongLoader.Phase.FIRST) page.loading = false
                if (phase == PagedSongLoader.Phase.FAILED && snapshot.isEmpty()) {
                    page.error = error?.message ?: "歌单加载失败"
                }
            },
        )
        try {
            loader.run()
            page.songsComplete = loader.completed
            if (loader.completed) page.loadedGeneration = page.reloadKey
        } finally {
            page.loading = false
            page.hasMore = false
            page.loadingMore = false
        }
        if (CollectionLoadPolicy.canPersistOffline(page.songsComplete, page.error) && page.songs.isNotEmpty()) {
            withContext(Dispatchers.IO) {
                offlineContentRepository.savePlaylistSongs(userId, playlist, page.songs)
            }
        }
    }

    LaunchedEffect(collectionPage, collectionPage?.reloadKey) {
        val page = collectionPage ?: return@LaunchedEffect
        val originalSeed = page.seedSong ?: return@LaunchedEffect
        val kind = when (page.kind) {
            OverlayScreen.ALBUM.name -> SongCollectionKind.ALBUM
            else -> SongCollectionKind.ARTIST
        }
        val sort = runCatching { ArtistSongSort.valueOf(page.sortName) }.getOrDefault(ArtistSongSort.NEW)
        // 返回已加载页面：不清空、不转圈；强制刷新（reloadKey 变化）才重新校验。
        if (
            CollectionLoadPolicy.shouldSkipReload(
                snapshot = CollectionLoadPolicy.Snapshot(
                    seedKey = page.seedKey(),
                    resolvedKey = page.resolvedArtist?.artistId?.toString(),
                    songsLoaded = page.songsLoaded,
                    songsComplete = page.songsComplete && page.loadedGeneration == page.reloadKey,
                    loading = page.loading,
                ),
                seedKey = page.seedKey(),
                forceRefresh = false,
            )
        ) {
            return@LaunchedEffect
        }
        val hadRows = page.songs.isNotEmpty()
        page.loading = !hadRows
        page.error = null
        if (!hadRows && !page.songsLoaded) {
            page.hasMore = false
            page.loadingMore = false
        }
        if (page.resolvedArtist == null && page.artistDetail == null && !hadRows) {
            page.albums = emptyList()
            page.albumsComplete = false
            page.albumsError = null
        }
        val seed = try {
            if (kind == SongCollectionKind.ARTIST) kugouClient.resolveArtist(originalSeed) else originalSeed
        } catch (error: Exception) {
            if (error is CancellationException) throw error
            page.error = error.message ?: "歌手身份解析失败，请重试"
            page.albumsError = page.error
            page.loading = false
            return@LaunchedEffect
        }
        page.resolvedArtist = seed.takeIf { kind == SongCollectionKind.ARTIST }
        coroutineScope {
            launch {
                page.artistDetail = if (kind == SongCollectionKind.ARTIST && seed.artistId > 0) {
                    try { kugouClient.loadArtistDetail(seed.artistId) } catch (error: Exception) {
                        if (error is CancellationException) throw error
                        null
                    }
                } else {
                    null
                }
            }
            val loader = PagedSongLoader(
                fetchPage = { pageNo, pageSize ->
                    if (kind == SongCollectionKind.ARTIST) {
                        kugouClient.loadArtistSongPage(seed, pageNo, pageSize, sort)
                    } else {
                        kugouClient.loadAlbumSongPage(seed, pageNo, pageSize)
                    }
                },
                pageSize = if (kind == SongCollectionKind.ARTIST) 100 else 30,
                onPageLoaded = { snapshot, phase, error ->
                    if (error is CancellationException) throw error
                    page.songs = snapshot
                    page.songsLoaded = true
                    page.hasMore = phase == PagedSongLoader.Phase.FIRST || phase == PagedSongLoader.Phase.REMAINING
                    page.loadingMore = phase == PagedSongLoader.Phase.REMAINING
                    if (phase == PagedSongLoader.Phase.FIRST) page.loading = false
                    if (phase == PagedSongLoader.Phase.FAILED) {
                        page.error = error?.message ?: "Songs load failed"
                    }
                },
            )
            try {
                loader.run()
                page.songsComplete = loader.completed
                if (loader.completed) page.loadedGeneration = page.reloadKey
            } finally {
                page.loading = false
                page.hasMore = false
                page.loadingMore = false
            }
        }
    }

    LaunchedEffect(collectionPage, collectionPage?.resolvedArtist, collectionPage?.tab, collectionPage?.reloadKey) {
        val page = collectionPage ?: return@LaunchedEffect
        if (page.kind != OverlayScreen.ARTIST.name) return@LaunchedEffect
        if (page.tab != CollectionTab.ALBUMS) return@LaunchedEffect
        val seed = page.resolvedArtist ?: return@LaunchedEffect
        if (AlbumLoadPolicy.shouldSkipReload(
                complete = page.albumsComplete && page.albumsError == null,
                loading = page.albumsLoading,
                forceRefresh = false,
            )
        ) {
            return@LaunchedEffect
        }
        page.albumsLoading = true
        page.albumsError = null
        val all = mutableListOf<Song>()
        var pageNo = 1
        var more = true
        val seen = mutableSetOf<String>()
        try {
            while (more) {
                val albumPage = kugouClient.loadArtistAlbumPage(seed, pageNo)
                val added = albumPage.songs.filter { seen.add(it.albumId.takeIf { id -> id > 0 }?.toString() ?: it.id) }
                all += added
                page.albums = all.toList()
                more = albumPage.hasMore
                check(!more || added.isNotEmpty()) { "专辑分页没有返回新增内容，列表尚未加载完整" }
                pageNo += 1
            }
            page.albumsComplete = true
        } catch (error: Exception) {
            if (error is CancellationException) throw error
            // 取消/失败的部分加载不算完成，不缓存为已加载。
            page.albumsError = error.message ?: "专辑未加载完整，请重试"
        } finally {
            page.albumsLoading = false
        }
    }

    LaunchedEffect(currentSong?.id) {
        val song = currentSong ?: return@LaunchedEffect
        lyricsLoading = true
        lyricsError = null
        lyrics = emptyList()
        runCatching { kugouClient.loadLyrics(song) }
            .onSuccess { lyrics = it }
            .onFailure { lyricsError = it.message ?: "Lyrics load failed" }
        lyricsLoading = false
    }

    fun search(keyword: String, forceRefresh: Boolean = false) {
        val clean = keyword.trim()
        val changed = clean != searchPage.query
        searchPage.query = clean
        if (SearchLoadPolicy.isBlankQuery(clean)) {
            searchPage.displayed = SearchCacheEntry.EmptySuccess
            searchPage.displayedKey = null
            searchPage.error = null
            searchPage.loading = false
            return
        }
        if (forceRefresh || (!changed && searchPage.displayedKey == searchPage.cacheKey())) {
            // 主动刷新（同关键词再次提交）：旧缓存失效，强制重载；旧行保留避免布局跳动。
            searchCache.invalidate(searchPage.cacheKey())
            searchPage.forceRefreshKey += 1
        }
    }

    fun claimVip() {
        if (vipClaiming) return
        vipClaiming = true
        scope.launch {
            val today = LocalDate.now().toString()
            val userId = sessionRepository.session()?.userId
            settingsRepository.recordVipClaimAttempt(today, userId)
            runCatching { kugouClient.claimDailyVip(today) }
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

    LaunchedEffect(overlayName, searchPage.query, searchPage.category, searchPage.forceRefreshKey) {
        if (overlay != OverlayScreen.SEARCH) return@LaunchedEffect
        val key = searchPage.cacheKey()
        if (SearchLoadPolicy.isBlankQuery(key.query)) {
            searchPage.inFlightKey = null
            searchPage.loading = false
            return@LaunchedEffect
        }
        // 缓存命中（含成功空结果）：直接展示，不重复加载、不转圈。
        if (searchPage.showFromCache(searchCache)) {
            searchPage.inFlightKey = null
            return@LaunchedEffect
        }
        searchPage.inFlightKey = key
        searchPage.loading = true
        searchPage.error = null
        delay(450)
        val entry = try {
            when (key.category) {
                SearchCategory.SONGS.name -> SearchCacheEntry(songs = kugouClient.searchSongs(key.query))
                SearchCategory.PLAYLISTS.name -> SearchCacheEntry(playlists = kugouClient.searchPlaylistResults(key.query))
                SearchCategory.ALBUMS.name -> SearchCacheEntry(albums = kugouClient.searchAlbumResults(key.query))
                SearchCategory.ARTISTS.name -> SearchCacheEntry(artists = kugouClient.searchArtistResults(key.query))
                else -> SearchCacheEntry.EmptySuccess
            }
        } catch (error: Exception) {
            // 取消/失败不写缓存；过期响应丢弃。
            if (error is CancellationException) throw error
            if (!SearchLoadPolicy.isStale(key, searchPage.cacheKey())) {
                searchPage.error = error.message ?: "搜索失败"
                searchPage.loading = false
            }
            searchPage.inFlightKey = null
            return@LaunchedEffect
        }
        if (SearchLoadPolicy.isStale(submittedKey = key, currentKey = searchPage.cacheKey())) {
            searchPage.inFlightKey = null
            return@LaunchedEffect
        }
        // 成功的空结果也写入缓存。
        searchCache.putSuccess(key, entry)
        searchPage.displayed = entry
        searchPage.displayedKey = key
        searchPage.error = null
        searchPage.loading = false
        searchPage.inFlightKey = null
    }

    fun play(
        song: Song,
        sourceQueue: List<Song>? = null,
        sourceLabel: String? = null,
        qualityOverride: AudioQuality? = null,
        effectOverride: AudioEffectMode? = null,
        startPositionMs: Long = 0L,
    ) {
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
        currentSong = cleanSong
        persistQueue()
        scope.launch {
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
            } ?: runCatching {
                if (cleanSong.hash.isNotBlank()) {
                    kugouClient.resolveSongUrl(cleanSong, preferredQuality, preferredEffect)
                } else {
                    cleanSong.streamUrl?.let { ResolvedSongStream(it, "auto") }
                }
            }.getOrElse { error ->
                resolveAuthExpired = error is KugouAuthExpiredException
                null
            }
            if (resolved != null) {
                val cacheKey = cachedAudio?.cacheKey ?: buildString {
                    append("song:").append(cleanSong.id)
                    append(':').append(resolved.quality)
                    append(':').append(resolved.effect.ifBlank { "original" })
                }
                val playableSong = cleanSong.copy(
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
                        .putExtra(SonaPlaybackService.EXTRA_TITLE, cleanSong.title)
                        .putExtra(SonaPlaybackService.EXTRA_ARTIST, cleanSong.artist)
                        .putExtra(
                            SonaPlaybackService.EXTRA_ALBUM,
                            cleanSong.album.ifBlank { cleanSong.albumArtist }.ifBlank { cleanSong.artist },
                        )
                        .putExtra(SonaPlaybackService.EXTRA_EFFECT, resolved.effect)
                        .putExtra(SonaPlaybackService.EXTRA_RESOLVED_QUALITY, resolved.quality)
                        .putExtra(SonaPlaybackService.EXTRA_START_POSITION_MS, startPositionMs)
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

    fun playNext(song: Song) {
        val clean = sanitizeSongMetadata(song)
        if (currentSong?.id == clean.id) {
            snack("Already playing")
            return
        }
        queue.indexOfFirst { it.id == clean.id }.takeIf { it >= 0 }?.let(queue::removeAt)
        val currentIndex = queue.indexOfFirst { it.id == currentSong?.id }
        queue.add(if (currentIndex >= 0) currentIndex + 1 else queue.size, clean)
        persistQueue()
        snack("Added to play next")
    }

    fun addToQueue(song: Song) {
        val clean = sanitizeSongMetadata(song)
        if (queue.any { it.id == clean.id }) {
            snack("Already in queue")
            return
        }
        queue.add(clean)
        persistQueue()
        snack("Added to queue")
    }

    fun addSongToPlaylist(song: Song, playlist: Playlist) {
        if (addPlaylistLoading) return
        addPlaylistLoading = true
        addPlaylistPendingId = playlist.id
        scope.launch {
            val message = runCatching {
                val existing = runCatching { kugouClient.loadPlaylistSongs(playlist) }.getOrNull()
                val duplicated = existing?.any { track ->
                    track.id == song.id || (song.hash.isNotBlank() && track.hash.equals(song.hash, true))
                } == true
                when {
                    duplicated -> "歌单中已有此内容"
                    !kugouClient.addPlaylistTrack(playlist.listId.ifBlank { playlist.id }, song) -> null
                    else -> {
                        userLibraryReloadKey++
                        val openPage = playlistPage
                        if (openPage != null && openPage.playlist.id == playlist.id) {
                            // 同页歌单内容已变化：强制重新加载。
                            openPage.reloadKey += 1
                        }
                        "添加成功"
                    }
                }
            }.getOrNull()
            snack(message ?: "添加到歌单失败，请稍后重试")
            addPlaylistLoading = false
            addPlaylistPendingId = null
            if (message != null) addPlaylistSong = null
        }
    }

    fun clearAccountScopedState() {
        // 账号切换/失效：丢弃所有已加载页面与搜索缓存，避免恢复过期数据。
        collectionPage = null
        playlistPage = null
        recommendPage = null
        searchPage.query = ""
        searchPage.displayed = SearchCacheEntry.EmptySuccess
        searchPage.displayedKey = null
        searchPage.error = null
        searchPage.loading = false
        searchPage.inFlightKey = null
        searchCache.clear()
    }

    fun goToLoginAfterExpiry() {
        sessionRepository.clearSession()
        loggedIn = false
        account = null
        userPlaylists = emptyList()
        historyCount = 0
        historySongs = emptyList()
        clearAccountScopedState()
        addPlaylistSong = null
        showAuthExpiredDialog = false
        overlayHistory.clear()
        if (overlay != OverlayScreen.LOGIN) navigateTo(OverlayScreen.LOGIN)
    }

    fun openCollection(song: Song, target: OverlayScreen) {
        val cleanSong = sanitizeSongMetadata(song)
        actionTarget = null
        artistChoiceSong = null
        navigateTo(target, seedSong = cleanSong)
    }

    fun openPlaylist(playlist: Playlist) {
        navigateTo(OverlayScreen.PLAYLIST, playlist = playlist)
    }

    fun openArtist(song: Song) {
        val artists = splitArtistNames(song.artist)
        if (artists.size > 1) {
            artistChoiceSong = song
            actionTarget = null
        } else {
            openCollection(song, OverlayScreen.ARTIST)
        }
    }

    fun openArtistName(song: Song, artist: String) {
        openCollection(song.copy(artist = artist, artistId = song.artists.singleOrNull {
            it.name.equals(artist, true) && it.id > 0
        }?.id ?: 0), OverlayScreen.ARTIST)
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
        if (!SonaPlaybackService.toggle()) currentSong?.let(::play)
    }

    fun skip(offset: Int) {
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

    fun handlePlaybackEnded() {
        val current = currentSong ?: return
        if (queue.isEmpty()) return
        val index = queue.indexOfFirst { it.id == current.id }.coerceAtLeast(0)
        when (settings.playbackMode) {
            PlaybackMode.SINGLE_LOOP -> SonaPlaybackService.replayCurrent()
            PlaybackMode.SHUFFLE -> play(queue[randomQueueIndex(queue.size, index)])
            PlaybackMode.LIST_LOOP -> play(queue[(index + 1).mod(queue.size)])
            PlaybackMode.SEQUENCE -> {
                if (index < queue.lastIndex) play(queue[index + 1]) else SonaPlaybackService.stop()
            }
        }
    }

    LaunchedEffect(playbackEndedCount) {
        if (playbackEndedCount > 0 && playbackEndedCount != handledEndedCount) {
            handledEndedCount = playbackEndedCount
            handlePlaybackEnded()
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

    SonaTheme(settings, coverSeedColor) {
        CompositionLocalProvider(
            LocalWavyProgress provides settings.wavyProgress,
            LocalBottomBarHeight provides bottomBarHeightPx,
        ) {
        AnimatedContent(
            targetState = visibleOverlay,
            transitionSpec = {
                val fromHome = initialState == OverlayScreen.NONE || initialState == OverlayScreen.MINE
                val toHome = targetState == OverlayScreen.NONE || targetState == OverlayScreen.MINE
                if (fromHome && toHome) {
                    // 顶层目的地（首页 ↔ 我的）：M3 fade-through，先退后进
                    fadeIn(M3FadeThroughIn) togetherWith fadeOut(M3FadeThroughOut)
                } else if (navForwards) {
                    // 进详情：M3 shared axis X，新页面从右进入，旧页面左移退出
                    (slideInHorizontally(M3SlideIn) { it / 4 } + fadeIn(M3EnterFade)) togetherWith
                        (slideOutHorizontally(M3SlideOut) { -it / 5 } + fadeOut(M3ExitFade))
                } else {
                    // 返回：方向镜像
                    (slideInHorizontally(M3SlideIn) { -it / 4 } + fadeIn(M3EnterFade)) togetherWith
                        (slideOutHorizontally(M3SlideOut) { it / 5 } + fadeOut(M3ExitFade))
                }
            },
            label = "sonaScreen",
        ) { targetOverlay ->
        when (targetOverlay) {
            OverlayScreen.MINE -> PlaybackChrome(
                song = currentSong,
                isPlaying = isPlaying,
                positionMs = playbackPositionMs,
                durationMs = playbackDurationMs,
                onOpenPlayer = ::openPlayer,
                onBeginOpenPlayerDrag = ::beginPlayerDragOpen,
                onPlayerDrag = ::dragPlayerSheet,
                onEndOpenPlayerDrag = ::settlePlayerDragOpen,
                onToggle = { togglePlayback() },
                onQueue = { showQueue = true },
            ) {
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
                        userPlaylists = emptyList()
                        historyCount = 0
                        historySongs = emptyList()
                        clearAccountScopedState()
                        overlayHistory.clear()
                        snack("已退出登录")
                    },
                    onClaimVip = ::claimVip,
                    vipClaiming = vipClaiming,
                    onBack = ::navigateBack,
                    onSettings = { navigateTo(OverlayScreen.SETTINGS) },
                    onOpenHistory = {
                        playlistSortName = PlaylistSort.ADDED_DATE.name
                        playlistSortDirectionName = SortDirection.DESC.name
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
                        currentSong?.let {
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
                    navigateBack()
                },
            )
            OverlayScreen.PLAYLIST -> playlistPage?.let { page ->
                val playlist = page.playlist
                PlaybackChrome(
                    song = currentSong,
                    isPlaying = isPlaying,
                    positionMs = playbackPositionMs,
                    durationMs = playbackDurationMs,
                    onOpenPlayer = ::openPlayer,
                    onBeginOpenPlayerDrag = ::beginPlayerDragOpen,
                    onPlayerDrag = ::dragPlayerSheet,
                    onEndOpenPlayerDrag = ::settlePlayerDragOpen,
                    onToggle = { togglePlayback() },
                    onQueue = { showQueue = true },
                ) {
                    PlaylistDetailScreen(
                        playlist = playlist,
                        songs = visiblePlaylistSongs,
                        isLoading = page.loading,
                        error = page.error,
                        isLoadingMore = page.loadingMore,
                        hasMore = page.hasMore,
                        sortLabel = playlistSort.labelFor(playlistSortDirection),
                        currentSongId = currentSong?.id,
                        searchQuery = page.searchQuery,
                        onSearchQueryChange = { page.searchQuery = it },
                        listState = page.listState,
                        onBack = ::navigateBack,
                        onPlaySong = { play(it, visiblePlaylistSongs, "${playlist.title}（歌单）") },
                        onMoreSong = { showSongActions(it, visiblePlaylistSongs) },
                        onPlayAll = { visiblePlaylistSongs.firstOrNull()?.let { song -> play(song, visiblePlaylistSongs, "${playlist.title}（歌单）") } },
                        onOpenSort = { showPlaylistSort = true },
                    )
                }
            }
            OverlayScreen.SEARCH -> PlaybackChrome(
                song = currentSong,
                isPlaying = isPlaying,
                positionMs = playbackPositionMs,
                durationMs = playbackDurationMs,
                onOpenPlayer = ::openPlayer,
                onBeginOpenPlayerDrag = ::beginPlayerDragOpen,
                onPlayerDrag = ::dragPlayerSheet,
                onEndOpenPlayerDrag = ::settlePlayerDragOpen,
                onToggle = { togglePlayback() },
                onQueue = { showQueue = true },
            ) {
                SearchScreen(
                    query = searchPage.query,
                    category = searchPage.category,
                    results = searchPage.displayed.songs,
                    playlistResults = searchPage.displayed.playlists,
                    albumResults = searchPage.displayed.albums,
                    artistResults = searchPage.displayed.artists,
                    isLoading = searchPage.loading,
                    error = searchPage.error,
                    onQueryChange = { searchPage.query = it },
                    onSearch = { search(it) },
                    onCategoryChange = { category ->
                        searchPage.category = category
                        // 同步回填缓存：切回分类不重复加载、不转圈、不布局跳动。
                        searchPage.showFromCache(searchCache)
                    },
                    listState = searchPage.listStates.getValue(searchPage.category),
                    onBack = ::navigateBack,
                    onPlaySong = { play(it, searchPage.displayed.songs, "搜索：${searchPage.query}") },
                    onMoreSong = { showSongActions(it, searchPage.displayed.songs) },
                    onOpenPlaylist = { openPlaylist(it) },
                    onOpenAlbum = { openCollection(it, OverlayScreen.ALBUM) },
                    onOpenArtist = { openArtist(it) },
                )
            }
            OverlayScreen.ARTIST,
            OverlayScreen.ALBUM -> collectionPage?.takeIf { it.seedSong != null }?.let { page ->
                val seed = page.seedSong!!
                PlaybackChrome(
                    song = currentSong,
                    isPlaying = isPlaying,
                    positionMs = playbackPositionMs,
                    durationMs = playbackDurationMs,
                    onOpenPlayer = ::openPlayer,
                    onBeginOpenPlayerDrag = ::beginPlayerDragOpen,
                    onPlayerDrag = ::dragPlayerSheet,
                    onEndOpenPlayerDrag = ::settlePlayerDragOpen,
                    onToggle = { togglePlayback() },
                    onQueue = { showQueue = true },
                ) {
                    SongCollectionScreen(
                        kind = if (targetOverlay == OverlayScreen.ARTIST) SongCollectionKind.ARTIST else SongCollectionKind.ALBUM,
                        seedSong = seed,
                        songs = visibleCollectionSongs,
                        isLoading = page.loading,
                        error = page.error,
                        isLoadingMore = page.loadingMore,
                        hasMore = page.hasMore,
                        currentSongId = currentSong?.id,
                        songCount = page.songs.size,
                        searchQuery = page.searchQuery,
                        onSearchQueryChange = { page.searchQuery = it },
                        tab = page.tab,
                        onTabChange = { page.tab = it },
                        albums = visibleCollectionAlbums,
                        albumsLoading = page.albumsLoading,
                        albumsError = page.albumsError,
                        albumCount = page.artistDetail?.albumCount?.takeIf { it > 0 } ?: page.albums.size,
                        albumView = page.albumView,
                        onAlbumViewChange = { page.albumView = it },
                        onOpenAlbum = { openCollection(it, OverlayScreen.ALBUM) },
                        headerArtworkUrl = page.artistDetail?.artworkUrl?.takeIf { it.isNotBlank() }
                            ?: page.resolvedArtist?.artists?.firstOrNull {
                                it.id == page.resolvedArtist?.artistId
                            }?.artworkUrl,
                        songsListState = page.songsListState,
                        albumsGridListState = page.albumsGridListState,
                        albumsListListState = page.albumsListListState,
                        headerCollapsePx = page.headerCollapsePx,
                        onHeaderCollapsePxChange = { page.headerCollapsePx = it },
                        onRetry = {
                            page.albums = emptyList()
                            page.albumsComplete = false
                            page.albumsError = null
                            page.songsComplete = false
                            page.error = null
                            page.reloadKey += 1
                        },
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
            OverlayScreen.HISTORY -> PlaybackChrome(
                song = currentSong,
                isPlaying = isPlaying,
                positionMs = playbackPositionMs,
                durationMs = playbackDurationMs,
                onOpenPlayer = ::openPlayer,
                onBeginOpenPlayerDrag = ::beginPlayerDragOpen,
                onPlayerDrag = ::dragPlayerSheet,
                onEndOpenPlayerDrag = ::settlePlayerDragOpen,
                onToggle = { togglePlayback() },
                onQueue = { showQueue = true },
            ) {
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
            OverlayScreen.PLAYER -> Unit
            OverlayScreen.RECOMMEND -> recommendPage?.let { page ->
                PlaybackChrome(
                    song = currentSong,
                    isPlaying = isPlaying,
                    positionMs = playbackPositionMs,
                    durationMs = playbackDurationMs,
                    onOpenPlayer = ::openPlayer,
                    onBeginOpenPlayerDrag = ::beginPlayerDragOpen,
                    onPlayerDrag = ::dragPlayerSheet,
                    onEndOpenPlayerDrag = ::settlePlayerDragOpen,
                    onToggle = { togglePlayback() },
                    onQueue = { showQueue = true },
                ) {
                    RecommendScreen(
                        kind = page.kind,
                        songs = page.songs,
                        isLoading = page.loading,
                        error = page.error,
                        isLoggedIn = loggedIn,
                        onBack = ::navigateBack,
                        onRefresh = { page.reloadKey += 1 },
                        onPlaySong = { play(it, page.songs, page.kind.title) },
                        onMoreSong = { showSongActions(it, page.songs) },
                        onPlayAll = {
                            page.songs.firstOrNull()?.let { song ->
                                play(song, page.songs, page.kind.title)
                            }
                        },
                        onLogin = { navigateTo(OverlayScreen.LOGIN) },
                    )
                }
            }
            OverlayScreen.NONE -> PlaybackChrome(
                song = currentSong,
                isPlaying = isPlaying,
                positionMs = playbackPositionMs,
                durationMs = playbackDurationMs,
                onOpenPlayer = ::openPlayer,
                onBeginOpenPlayerDrag = ::beginPlayerDragOpen,
                onPlayerDrag = ::dragPlayerSheet,
                onEndOpenPlayerDrag = ::settlePlayerDragOpen,
                onToggle = { togglePlayback() },
                onQueue = { showQueue = true },
            ) {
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
                    onOpenDailyRecommend = {
                        navigateTo(OverlayScreen.RECOMMEND, recommend = RecommendKind.DAILY)
                    },
                    onOpenPersonalFm = {
                        navigateTo(OverlayScreen.RECOMMEND, recommend = RecommendKind.PERSONAL_FM)
                    },
                )
            }
        }

        if (showPlayerSheet) {
            val sheetSong = currentSong
            if (sheetSong != null) {
                val animatedOffset by animateFloatAsState(
                    targetValue = playerSheetOffsetPx.coerceIn(0f, screenHeightPx),
                    animationSpec = if (playerSheetDragging) {
                        tween(0)
                    } else {
                        spring(stiffness = Spring.StiffnessMediumLow, dampingRatio = Spring.DampingRatioNoBouncy)
                    },
                    label = "playerSheetOffset",
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer { translationY = animatedOffset },
                ) {
                    PlayerScreen(
                        song = sheetSong,
                        isPlaying = isPlaying,
                        positionMs = playbackPositionMs,
                        durationMs = playbackDurationMs,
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
                        onSeek = SonaPlaybackService::seekTo,
                        onPrevious = { skip(-1) },
                        onNext = { skip(1) },
                        onClose = { closePlayerSheet() },
                        onDragStart = ::beginPlayerDragDismiss,
                        onDrag = ::dragPlayerSheet,
                        onDragEnd = ::settlePlayerDragDismiss,
                        sheetOffsetPx = { playerSheetOffsetPx },
                        onQueue = { showQueue = true },
                        onCyclePlaybackMode = {
                            settingsRepository.update { it.copy(playbackMode = it.playbackMode.next()) }
                            SonaPlaybackService.setPlaybackContext(
                                queue = queue.toList(),
                                currentSongId = currentSong?.id.orEmpty(),
                                mode = settings.playbackMode.next(),
                                quality = settings.audioQuality.apiValue,
                                effect = settings.audioEffect.apiValue,
                                client = kugouClient,
                            )
                        },
                        onSelectAudioQuality = { quality ->
                            settingsRepository.update { it.copy(audioQuality = quality) }
                            play(sheetSong, sourceLabel = playbackSourceLabel, qualityOverride = quality, startPositionMs = playbackPositionMs)
                        },
                        onSelectAudioEffect = { effect ->
                            settingsRepository.update { it.copy(audioEffect = effect) }
                            play(sheetSong, sourceLabel = playbackSourceLabel, effectOverride = effect, startPositionMs = playbackPositionMs)
                        },
                        onOpenArtist = {
                            showPlayerSheet = false
                            playerSheetOffsetPx = 0f
                            openArtist(sheetSong)
                        },
                        onOpenArtistName = { artist ->
                            showPlayerSheet = false
                            playerSheetOffsetPx = 0f
                            openArtistName(sheetSong, artist)
                        },
                        onOpenAlbum = {
                            showPlayerSheet = false
                            playerSheetOffsetPx = 0f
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
                showPlayerSheet = false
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

        if (showQueue && currentSong != null) {
            ModalBottomSheet(onDismissRequest = { showQueue = false }) {
                QueueSheet(
                    songs = queue,
                    currentSong = currentSong!!,
                    onSelect = {
                        play(it)
                        showQueue = false
                    },
                    onMove = { from, to ->
                        queue.add(to, queue.removeAt(from))
                        persistQueue()
                    },
                    onClear = {
                        queue.clear()
                        currentSong = null
                        playbackQueueRepository.clear()
                        SonaPlaybackService.stop()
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
                        addPlaylistSong = target.song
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
                )
            }
        }

        propertiesSong?.let { song ->
            SongPropertiesDialog(song = song, onDismiss = { propertiesSong = null })
        }

        addPlaylistSong?.let { song ->
            ModalBottomSheet(
                onDismissRequest = { if (!addPlaylistLoading) addPlaylistSong = null },
            ) {
                AddToPlaylistSheet(
                    song = song,
                    playlists = userPlaylists,
                    isLoggedIn = loggedIn,
                    isLoading = addPlaylistLoading,
                    libraryLoading = userLibraryLoading,
                    pendingPlaylistId = addPlaylistPendingId,
                    onAdd = { playlist -> addSongToPlaylist(song, playlist) },
                    onLogin = { goToLoginAfterExpiry() },
                    onDismiss = { if (!addPlaylistLoading) addPlaylistSong = null },
                )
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
                        openArtistName(song, artist)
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
                        playlistSortName = sort.name
                        playlistSortDirectionName = direction.name
                        showPlaylistSort = false
                    },
                    onDismiss = { showPlaylistSort = false },
                )
            }
        }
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

@Composable
private fun ArtistChoiceSheet(
    song: Song,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val artists = splitArtistNames(song.artist)
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
        Text("艺术家", style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(bottom = 4.dp))
        artists.forEach { artist ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onSelect(artist) }
                    .padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AlbumArtwork(song.accent, Modifier.size(64.dp), artworkUrl = song.artworkUrl)
                Text(
                    artist,
                    style = MaterialTheme.typography.titleLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(start = 16.dp).weight(1f),
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 16.dp),
            horizontalArrangement = Arrangement.End,
        ) {
            TextButton(onClick = onDismiss) { Text("取消") }
        }
    }
}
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
private fun PlaybackChrome(
    song: Song?,
    isPlaying: Boolean,
    positionMs: Long,
    durationMs: Long,
    onOpenPlayer: () -> Unit,
    onBeginOpenPlayerDrag: () -> Unit,
    onPlayerDrag: (Float) -> Unit,
    onEndOpenPlayerDrag: () -> Unit,
    onToggle: () -> Unit,
    onQueue: () -> Unit,
    content: @Composable () -> Unit,
) {
    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            val bottomBarHeight = LocalBottomBarHeight.current
            Column(
                modifier = Modifier.onGloballyPositioned {
                    bottomBarHeight.intValue = it.size.height
                },
            ) {
                song?.let {
                    MiniPlayer(
                        song = it,
                        isPlaying = isPlaying,
                        positionMs = positionMs,
                        durationMs = durationMs,
                        onOpen = onOpenPlayer,
                        onBeginOpenDrag = onBeginOpenPlayerDrag,
                        onDragOpen = onPlayerDrag,
                        onEndOpenDrag = onEndOpenPlayerDrag,
                        onToggle = onToggle,
                        onQueue = onQueue,
                    )
                }
            }
        },
    ) { padding ->
        Box(Modifier.padding(padding)) {
            content()
        }
    }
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
    onEndOpenDrag: () -> Unit,
    onToggle: () -> Unit,
    onQueue: () -> Unit,
) {
    var verticalDrag by remember { mutableFloatStateOf(0f) }
    var dragStarted by remember { mutableStateOf(false) }
    Surface(
        modifier = Modifier.navigationBarsPadding(),
        color = MaterialTheme.colorScheme.surfaceContainer,
        tonalElevation = 3.dp,
    ) {
        Column {
            Box(
                // 迷你波浪更细更小：纵向占用从 16dp 降到 10dp。
                modifier = Modifier.fillMaxWidth().height(10.dp),
                contentAlignment = Alignment.Center,
            ) {
                WaveProgressTrack(
                    playedFraction = if (durationMs > 0L) (positionMs.toFloat() / durationMs).coerceIn(0f, 1f) else 0f,
                    isPlaying = isPlaying,
                    wavy = LocalWavyProgress.current,
                    thickness = 2.5.dp,
                    amplitude = 0.7.dp,
                    wavelength = 12.dp,
                    speedDpPerSecond = 7f,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                .clickable(onClick = onOpen)
                .pointerInput(Unit) {
                    detectVerticalDragGestures(
                        onVerticalDrag = { change, amount ->
                            change.consume()
                            verticalDrag += amount
                            if (!dragStarted && verticalDrag < -4.dp.toPx()) {
                                dragStarted = true
                                onBeginOpenDrag()
                            }
                            if (dragStarted) {
                                onDragOpen(amount)
                            }
                        },
                        onDragEnd = {
                            if (dragStarted) onEndOpenDrag()
                            else if (verticalDrag < -18.dp.toPx()) onOpen()
                            verticalDrag = 0f
                            dragStarted = false
                        },
                        onDragCancel = {
                            verticalDrag = 0f
                            dragStarted = false
                            onEndOpenDrag()
                        },
                    )
                }
                .padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
            AlbumArtwork(song.accent, Modifier.size(46.dp), artworkUrl = song.artworkUrl)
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
            IconButton(onClick = onToggle) {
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
                        contentDescription = if (playing) "Pause" else "Play",
                    )
                }
            }
            IconButton(onClick = onQueue) {
                Icon(Icons.AutoMirrored.Rounded.QueueMusic, contentDescription = "Queue")
            }
            }
        }
    }
}
