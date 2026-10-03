package com.sona.music.ui

import android.content.Intent
import android.util.Log
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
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
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sona.music.data.KugouAuthExpiredException
import com.sona.music.data.KugouDirectClient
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
import com.sona.music.model.LyricLine
import com.sona.music.model.Playlist
import com.sona.music.model.Song
import com.sona.music.playback.SonaPlaybackService
import com.sona.music.ui.components.AlbumArtwork
import com.sona.music.ui.components.AddToPlaylistSheet
import com.sona.music.ui.components.LocalWavyProgress
import com.sona.music.ui.components.QueueSheet
import com.sona.music.ui.components.SonaLinearProgressIndicator
import com.sona.music.ui.components.SongActionSheet
import com.sona.music.ui.components.SongPropertiesDialog
import com.sona.music.ui.screens.CacheScreen
import com.sona.music.ui.screens.HomeScreen
import com.sona.music.ui.screens.HistoryScreen
import com.sona.music.ui.screens.LoginScreen
import com.sona.music.ui.screens.MineScreen
import com.sona.music.ui.screens.PlayerScreen
import com.sona.music.ui.screens.PlaylistDetailScreen
import com.sona.music.ui.screens.RecommendKind
import com.sona.music.ui.screens.RecommendScreen
import com.sona.music.ui.screens.SearchScreen
import com.sona.music.ui.screens.SettingsScreen
import com.sona.music.ui.screens.SongCollectionKind
import com.sona.music.ui.screens.SongCollectionScreen
import com.sona.music.ui.theme.SonaTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.random.Random
import java.time.LocalDate

private enum class OverlayScreen { NONE, MINE, SETTINGS, CACHE, LOGIN, PLAYER, PLAYLIST, SEARCH, ARTIST, ALBUM, HISTORY, RECOMMEND }
private enum class PlaylistSort { ADDED_DATE, NAME, ARTIST, ALBUM, DURATION }
private enum class SortDirection { ASC, DESC }
private data class SongActionTarget(val song: Song, val source: List<Song>)
private data class OverlaySnapshot(
    val screen: OverlayScreen,
    val playlist: Playlist?,
    val collectionSeedSong: Song?,
    val searchQuery: String,
    val recommendKind: RecommendKind,
)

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
    val restoredQueue = remember { playbackQueueRepository.load() }
    val restoredSongs = remember(restoredQueue) { restoredQueue.songs.map(::sanitizeSongMetadata) }
    val queue = remember { mutableStateListOf<Song>().apply { addAll(restoredSongs) } }
    var overlayName by rememberSaveable { mutableStateOf(OverlayScreen.NONE.name) }
    var showPlayerSheet by rememberSaveable { mutableStateOf(false) }
    var playerSheetOffsetPx by remember { mutableFloatStateOf(0f) }
    var playerSheetDragging by remember { mutableStateOf(false) }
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
    var recommendSongs by remember { mutableStateOf(emptyList<Song>()) }
    var recommendLoading by remember { mutableStateOf(false) }
    var recommendError by remember { mutableStateOf<String?>(null) }
    var recommendReloadKey by rememberSaveable { mutableStateOf(0) }
    var selectedPlaylist by remember { mutableStateOf<Playlist?>(null) }
    var playlistSongs by remember { mutableStateOf(emptyList<Song>()) }
    var playlistLoading by remember { mutableStateOf(false) }
    var playlistError by remember { mutableStateOf<String?>(null) }
    var playlistReloadKey by rememberSaveable { mutableStateOf(0) }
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
    var collectionSeedSong by remember { mutableStateOf<Song?>(null) }
    var collectionSongs by remember { mutableStateOf(emptyList<Song>()) }
    var collectionLoading by remember { mutableStateOf(false) }
    var collectionError by remember { mutableStateOf<String?>(null) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var searchResults by remember { mutableStateOf(emptyList<Song>()) }
    var searchLoading by remember { mutableStateOf(false) }
    var searchError by remember { mutableStateOf<String?>(null) }
    var lyrics by remember { mutableStateOf(emptyList<LyricLine>()) }
    var lyricsLoading by remember { mutableStateOf(false) }
    var lyricsError by remember { mutableStateOf<String?>(null) }
    var handledEndedCount by rememberSaveable { mutableStateOf(0) }
    var handledNextRequestCount by remember { mutableStateOf(systemNextRequestCount) }
    var handledPreviousRequestCount by remember { mutableStateOf(systemPreviousRequestCount) }
    val overlayHistory = remember { mutableStateListOf<OverlaySnapshot>() }
    val startupShuffleSeed = remember { System.nanoTime().toInt() }
    val overlay = runCatching { OverlayScreen.valueOf(overlayName) }.getOrDefault(OverlayScreen.NONE)
    val recommendKind = runCatching { RecommendKind.valueOf(recommendKindName) }.getOrDefault(RecommendKind.DAILY)
    val visibleOverlay = when {
        overlay == OverlayScreen.PLAYER -> OverlayScreen.NONE
        overlay == OverlayScreen.PLAYLIST && selectedPlaylist == null -> OverlayScreen.NONE
        (overlay == OverlayScreen.ARTIST || overlay == OverlayScreen.ALBUM) && collectionSeedSong == null -> OverlayScreen.NONE
        else -> overlay
    }
    val playlistSort = PlaylistSort.valueOf(playlistSortName)
    val playlistSortDirection = SortDirection.valueOf(playlistSortDirectionName)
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

    fun currentOverlaySnapshot() = OverlaySnapshot(
        screen = visibleOverlay,
        playlist = selectedPlaylist,
        collectionSeedSong = collectionSeedSong,
        searchQuery = searchQuery,
        recommendKind = recommendKind,
    )

    fun navigateTo(
        target: OverlayScreen,
        playlist: Playlist? = null,
        seedSong: Song? = null,
        recommend: RecommendKind? = null,
    ) {
        if (overlayHistory.size >= 80) overlayHistory.removeAt(0)
        overlayHistory.add(currentOverlaySnapshot())
        when (target) {
            OverlayScreen.PLAYLIST -> selectedPlaylist = playlist
            OverlayScreen.ARTIST,
            OverlayScreen.ALBUM,
            -> collectionSeedSong = seedSong
            OverlayScreen.RECOMMEND -> recommend?.let { recommendKindName = it.name }
            else -> Unit
        }
        overlayName = target.name
    }

    fun navigateBack() {
        if (overlayHistory.isEmpty()) {
            overlayName = OverlayScreen.NONE.name
            return
        }
        val previous = overlayHistory.removeAt(overlayHistory.lastIndex)
        selectedPlaylist = previous.playlist
        collectionSeedSong = previous.collectionSeedSong
        searchQuery = previous.searchQuery
        recommendKindName = previous.recommendKind.name
        overlayName = previous.screen.name
    }

    fun persistQueue() {
        playbackQueueRepository.save(queue, currentSong?.id)
    }

    fun openPlayer() {
        if (currentSong == null) return
        showPlayerSheet = true
        playerSheetDragging = false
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
        playerSheetOffsetPx = screenHeightPx
    }

    fun dragPlayerSheet(deltaY: Float) {
        if (currentSong == null) return
        if (!showPlayerSheet) beginPlayerDragOpen()
        playerSheetOffsetPx = (playerSheetOffsetPx + deltaY).coerceIn(0f, screenHeightPx)
    }

    fun settlePlayerDragOpen() {
        if (!showPlayerSheet) return
        playerSheetDragging = false
        if (playerSheetOffsetPx < screenHeightPx * 0.72f) {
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
        playerSheetOffsetPx = screenHeightPx
        scope.launch {
            delay(220)
            showPlayerSheet = false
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
        playbackError?.let { Toast.makeText(context, it, Toast.LENGTH_SHORT).show() }
    }

    LaunchedEffect(Unit) {
        SessionExpiryBus.tick.collect { showAuthExpiredDialog = true }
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
        if (!loggedIn || !settings.autoClaimVip || settingsRepository.lastVipClaimDate(userId) == today) {
            return@LaunchedEffect
        }
        runCatching { kugouClient.claimDailyVip(today) }
            .onSuccess {
                settingsRepository.setLastVipClaimDate(today, userId)
                userLibraryReloadKey++
            }
            .onFailure { Log.w("SonaVip", "automatic daily VIP claim failed", it) }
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

    LaunchedEffect(overlay, recommendKind, recommendReloadKey) {
        if (overlay != OverlayScreen.RECOMMEND) return@LaunchedEffect
        if (!loggedIn) {
            recommendSongs = emptyList()
            recommendError = null
            recommendLoading = false
            return@LaunchedEffect
        }
        recommendLoading = true
        recommendError = null
        runCatching {
            when (recommendKind) {
                RecommendKind.DAILY -> kugouClient.recommendSongs()
                RecommendKind.PERSONAL_FM -> kugouClient.personalFmSongs()
            }
        }
            .onSuccess { recommendSongs = it }
            .onFailure { recommendError = it.message ?: "${recommendKind.title}加载失败" }
        recommendLoading = false
    }

    LaunchedEffect(selectedPlaylist?.id, playlistReloadKey) {
        val playlist = selectedPlaylist ?: return@LaunchedEffect
        val userId = sessionRepository.session()?.userId
        val cachedSongs = withContext(Dispatchers.IO) {
            offlineContentRepository.loadPlaylistSongs(userId, playlist)
        }
        playlistSongs = cachedSongs.orEmpty()
        playlistLoading = cachedSongs == null
        playlistError = null
        val result = runCatching { kugouClient.loadPlaylistSongs(playlist) }
        result.getOrNull()?.let { songs ->
            playlistSongs = songs
            withContext(Dispatchers.IO) {
                offlineContentRepository.savePlaylistSongs(userId, playlist, songs)
            }
        }
        if (result.isFailure && cachedSongs == null) {
            playlistError = result.exceptionOrNull()?.message ?: "歌单加载失败"
        }
        playlistLoading = false
    }

    LaunchedEffect(overlayName, collectionSeedSong?.id) {
        val seed = collectionSeedSong ?: return@LaunchedEffect
        val kind = when (overlay) {
            OverlayScreen.ARTIST -> SongCollectionKind.ARTIST
            OverlayScreen.ALBUM -> SongCollectionKind.ALBUM
            else -> return@LaunchedEffect
        }
        collectionLoading = true
        collectionError = null
        collectionSongs = emptyList()
        runCatching {
            if (kind == SongCollectionKind.ARTIST) kugouClient.loadArtistSongs(seed)
            else kugouClient.loadAlbumSongs(seed)
        }.onSuccess { collectionSongs = it }
            .onFailure { collectionError = it.message ?: "Songs load failed" }
        collectionLoading = false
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

    fun search(keyword: String) {
        val clean = keyword.trim()
        searchQuery = clean
        if (clean.isBlank()) {
            searchResults = emptyList()
            searchError = null
            return
        }
    }

    fun claimVip() {
        if (vipClaiming) return
        vipClaiming = true
        scope.launch {
            runCatching { kugouClient.claimDailyVip(LocalDate.now().toString()) }
                .onSuccess { message ->
                    settingsRepository.setLastVipClaimDate(
                        LocalDate.now().toString(),
                        sessionRepository.session()?.userId,
                    )
                    Toast.makeText(context, message.ifBlank { "VIP claimed" }, Toast.LENGTH_SHORT).show()
                    userLibraryReloadKey++
                }
                .onFailure { error ->
                    val message = error.message.orEmpty()
                    Toast.makeText(
                        context,
                        if (message.contains("claimed", true) || message.contains("repeat", true)) "VIP already claimed" else message.ifBlank { "VIP claim failed" },
                        Toast.LENGTH_SHORT,
                    ).show()
                }
            vipClaiming = false
        }
    }

    LaunchedEffect(overlayName, searchQuery) {
        if (overlay != OverlayScreen.SEARCH) return@LaunchedEffect
        val clean = searchQuery.trim()
        if (clean.isBlank()) {
            searchResults = emptyList()
            searchError = null
            searchLoading = false
            return@LaunchedEffect
        }
        delay(450)
        searchLoading = true
        searchError = null
        runCatching { kugouClient.searchSongs(clean) }
            .onSuccess { searchResults = it }
            .onFailure { searchError = it.message ?: "Search failed" }
        searchLoading = false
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
                Toast.makeText(
                    context,
                    if (resolveAuthExpired) "登录已过期，请重新登录" else "网络不可用，且此歌曲没有完整缓存",
                    Toast.LENGTH_SHORT,
                ).show()
            }
        }
    }

    fun showSongActions(song: Song, source: List<Song>) {
        actionTarget = SongActionTarget(sanitizeSongMetadata(song), source.map(::sanitizeSongMetadata))
    }

    fun playNext(song: Song) {
        val clean = sanitizeSongMetadata(song)
        if (currentSong?.id == clean.id) {
            Toast.makeText(context, "Already playing", Toast.LENGTH_SHORT).show()
            return
        }
        queue.indexOfFirst { it.id == clean.id }.takeIf { it >= 0 }?.let(queue::removeAt)
        val currentIndex = queue.indexOfFirst { it.id == currentSong?.id }
        queue.add(if (currentIndex >= 0) currentIndex + 1 else queue.size, clean)
        persistQueue()
        Toast.makeText(context, "Added to play next", Toast.LENGTH_SHORT).show()
    }

    fun addToQueue(song: Song) {
        val clean = sanitizeSongMetadata(song)
        if (queue.any { it.id == clean.id }) {
            Toast.makeText(context, "Already in queue", Toast.LENGTH_SHORT).show()
            return
        }
        queue.add(clean)
        persistQueue()
        Toast.makeText(context, "Added to queue", Toast.LENGTH_SHORT).show()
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
                        if (selectedPlaylist?.id == playlist.id) playlistReloadKey++
                        "添加成功"
                    }
                }
            }.getOrNull()
            Toast.makeText(context, message ?: "添加到歌单失败，请稍后重试", Toast.LENGTH_SHORT).show()
            addPlaylistLoading = false
            addPlaylistPendingId = null
            if (message != null) addPlaylistSong = null
        }
    }

    fun goToLoginAfterExpiry() {
        sessionRepository.clearSession()
        loggedIn = false
        account = null
        userPlaylists = emptyList()
        historyCount = 0
        historySongs = emptyList()
        recommendSongs = emptyList()
        searchResults = emptyList()
        addPlaylistSong = null
        showAuthExpiredDialog = false
        overlayHistory.clear()
        if (overlay != OverlayScreen.LOGIN) navigateTo(OverlayScreen.LOGIN)
    }

    fun openCollection(song: Song, target: OverlayScreen) {
        val cleanSong = sanitizeSongMetadata(song)
        collectionSongs = emptyList()
        collectionError = null
        actionTarget = null
        artistChoiceSong = null
        navigateTo(target, seedSong = cleanSong)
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
        openCollection(song.copy(artist = artist, artistId = 0), OverlayScreen.ARTIST)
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

    SonaTheme(settings) {
        CompositionLocalProvider(LocalWavyProgress provides settings.wavyProgress) {
        AnimatedContent(
            targetState = visibleOverlay,
            transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(140)) },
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
                        Toast.makeText(context, "已退出登录", Toast.LENGTH_SHORT).show()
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
                        navigateTo(OverlayScreen.PLAYLIST, playlist = it)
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
                    loggedIn = true
                    account = sessionRepository.account()
                    navigateBack()
                },
            )
            OverlayScreen.PLAYLIST -> selectedPlaylist?.let { playlist ->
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
                        songs = sortedPlaylistSongs,
                        isLoading = playlistLoading,
                        error = playlistError,
                        sortLabel = playlistSort.labelFor(playlistSortDirection),
                        onBack = ::navigateBack,
                        onPlaySong = { play(it, sortedPlaylistSongs, "${playlist.title}（歌单）") },
                        onMoreSong = { showSongActions(it, sortedPlaylistSongs) },
                        onPlayAll = { sortedPlaylistSongs.firstOrNull()?.let { song -> play(song, sortedPlaylistSongs, "${playlist.title}（歌单）") } },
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
                    query = searchQuery,
                    results = searchResults,
                    isLoading = searchLoading,
                    error = searchError,
                    onQueryChange = { searchQuery = it },
                    onSearch = ::search,
                    onBack = ::navigateBack,
                    onPlaySong = { play(it, searchResults, "搜索：$searchQuery") },
                    onMoreSong = { showSongActions(it, searchResults) },
                )
            }
            OverlayScreen.ARTIST,
            OverlayScreen.ALBUM -> collectionSeedSong?.let { seed ->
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
                        songs = collectionSongs,
                        isLoading = collectionLoading,
                        error = collectionError,
                        onBack = ::navigateBack,
                        onPlaySong = {
                            play(
                                it,
                                collectionSongs,
                                if (targetOverlay == OverlayScreen.ARTIST) "${seed.artist}（艺术家）" else "${seed.album.ifBlank { "未知专辑" }}（专辑）",
                            )
                        },
                        onMoreSong = { showSongActions(it, collectionSongs) },
                        onPlayAll = {
                            collectionSongs.firstOrNull()?.let { song ->
                                play(
                                    song,
                                    collectionSongs,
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
            OverlayScreen.RECOMMEND -> PlaybackChrome(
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
                    kind = recommendKind,
                    songs = recommendSongs,
                    isLoading = recommendLoading,
                    error = recommendError,
                    isLoggedIn = loggedIn,
                    onBack = ::navigateBack,
                    onRefresh = { recommendReloadKey++ },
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
                        navigateTo(OverlayScreen.PLAYLIST, playlist = it)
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
                                Toast.makeText(context, "请先开始播放", Toast.LENGTH_SHORT).show()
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
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp)) {
        Text("艺术家", style = MaterialTheme.typography.headlineSmall)
        Spacer(Modifier.height(10.dp))
        artists.forEach { artist ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onSelect(artist) }
                    .padding(vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AlbumArtwork(song.accent, Modifier.size(56.dp), artworkUrl = song.artworkUrl)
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
            modifier = Modifier.fillMaxWidth().padding(bottom = 18.dp),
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
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp)) {
        Text("排序", style = MaterialTheme.typography.headlineSmall)
        PlaylistSort.entries.forEach { sort ->
            Row(
                modifier = Modifier.fillMaxWidth().clickable { pendingSort = sort.name }.padding(vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                RadioButton(selected = currentSort == sort, onClick = { pendingSort = sort.name })
                Text(sort.label, style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(start = 12.dp))
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            "顺序",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.labelLarge,
        )
        SingleChoiceSegmentedButtonRow(
            modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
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
            modifier = Modifier.padding(top = 14.dp, bottom = 8.dp),
        )
        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = 18.dp),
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
        color = MaterialTheme.colorScheme.surfaceContainer,
        tonalElevation = 3.dp,
    ) {
        Column {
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
            Box(
                modifier = Modifier.fillMaxWidth().height(18.dp).padding(horizontal = 14.dp),
                contentAlignment = Alignment.Center,
            ) {
                SonaLinearProgressIndicator(
                    progress = {
                        if (durationMs > 0L) (positionMs.toFloat() / durationMs).coerceIn(0f, 1f) else 0f
                    },
                    modifier = Modifier.fillMaxWidth(),
                    wavy = isPlaying && LocalWavyProgress.current,
                )
            }
        }
    }
}
