// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 lrm-com

package com.sona.music.playback

import android.content.Intent
import android.content.Context
import android.app.NotificationChannel
import android.app.NotificationManager
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.sona.music.SonaApplication
import com.sona.music.data.RadioChoice
import com.sona.music.data.RadioMode
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first
import android.app.Notification
import android.app.PendingIntent
import android.graphics.Bitmap
import android.net.Uri
import android.os.SystemClock
import android.provider.Settings
import android.view.KeyEvent
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.cache.CacheDataSource
import androidx.media3.datasource.cache.Cache
import androidx.media3.datasource.cache.ContentMetadata
import androidx.media3.datasource.cache.ContentMetadataMutations
import androidx.media3.datasource.cache.CacheWriter
import androidx.media3.database.StandaloneDatabaseProvider
import androidx.core.graphics.drawable.toBitmap
import androidx.media3.common.C
import androidx.media3.common.ForwardingPlayer
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.Tracks
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.datasource.cache.SimpleCache
import androidx.media3.datasource.cache.LeastRecentlyUsedCacheEvictor
import androidx.media3.datasource.cache.NoOpCacheEvictor
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import androidx.media3.session.SessionResult
import androidx.media3.ui.PlayerNotificationManager
import coil.Coil
import coil.request.ImageRequest
import coil.request.SuccessResult
import com.sona.music.R
import com.sona.music.data.CacheMaintenance
import com.sona.music.data.AudioCacheStorage
import com.sona.music.data.KugouDirectClient
import com.sona.music.data.PlaybackMode
import com.sona.music.data.ResolvedSongStream
import com.sona.music.model.Song
import com.sona.music.model.LyricLine
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.random.Random

data class PlaybackAudioInfo(
    val label: String,
    val detail: String,
    val quality: String,
)

data class CachedAudioSource(
    val cacheKey: String,
    val quality: String,
    val effect: String,
)

private fun contiguousCachedEnd(cache: Cache, key: String): Long {
    val spans = runCatching { cache.getCachedSpans(key).toList().sortedBy { it.position } }.getOrDefault(emptyList())
    var end = 0L
    for (span in spans) {
        if (span.position > end) break
        end = maxOf(end, span.position + span.length)
    }
    return end
}

class SonaPlaybackService : MediaSessionService() {
    private var mediaSession: MediaSession? = null
    private var playerNotificationManager: PlayerNotificationManager? = null
    private var notificationArtworkUri: Uri? = null
    private var notificationArtwork: Bitmap? = null
    private var loadingArtworkUri: Uri? = null
    private var playbackRequestId = 0
    private var resolvedQuality = "auto"
    private var requestedEffect = ""
    private val artworkLoader by lazy { Coil.imageLoader(this) }
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val radio get() = (application as SonaApplication).personalRadio
    private var radioJob: Job? = null
    private var pendingRadio: RadioChoice? = null
    private var pendingRadioGeneration = -1
    private var skipJob: Job? = null
    private var progressJob: Job? = null
    private var sleepTimerJob: Job? = null
    private val floatingLyricsOverlay by lazy { FloatingLyricsOverlay(this) }
    private var notificationLyricText: String = ""
    private var basePlaybackMetadata: MediaMetadata? = null
    private var appliedBluetoothMetadataKey: String? = null
    private var lastNotificationLyricsEnabled: Boolean? = null
    private var stopAfterCurrent = false
    private lateinit var audioCache: SimpleCache
    private lateinit var cachedDataSourceFactory: CacheDataSource.Factory
    private var completionCacheJob: Job? = null

    override fun onCreate() {
        super.onCreate()
        activeService = this
        AudioCacheStorage.migrateLegacy(this)
        audioCache = SimpleCache(
            AudioCacheStorage.directory(this),
            LeastRecentlyUsedCacheEvictor(readCacheLimitBytes()),
            StandaloneDatabaseProvider(this),
        )
        cachedDataSourceFactory = CacheDataSource.Factory()
            .setCache(audioCache)
            .setUpstreamDataSourceFactory(DefaultDataSource.Factory(this))
            .setFlags(CacheDataSource.FLAG_IGNORE_CACHE_ON_ERROR)
        val player = ExoPlayer.Builder(this)
            .setMediaSourceFactory(DefaultMediaSourceFactory(cachedDataSourceFactory))
            .build()
        player.addListener(
            object : Player.Listener {
                override fun onIsPlayingChanged(value: Boolean) {
                    _isPlaying.value = value
                    updateTimeline(player)
                }

                override fun onPlayerError(error: PlaybackException) {
                    _isPlaying.value = false
                    _playbackError.value = error.localizedMessage ?: "播放失败"
                    pendingRadio?.let { radio.fail(it, "音源加载失败，候选未消耗，可重试") }
                    pendingRadio = null
                    Log.e("SonaPlayback", "Media3 playback failed", error)
                    updateTimeline(player)
                }

                override fun onPlaybackStateChanged(playbackState: Int) {
                    if (playbackState == Player.STATE_READY) {
                        pendingRadio?.let { choice ->
                            if (pendingRadioGeneration == playbackRequestId && radio.commit(choice)) {
                                _loadedSong.value = choice.track.song
                                _currentSongId.value = choice.track.song.id
                                _queue.value = radio.state.value.queue
                                radio.state.value.current?.let { enrichRadioAlbum(it.key, it.song, playbackRequestId) }
                            } else player.pause()
                            pendingRadio = null
                        }
                    }
                    updateTimeline(player)
                    if (playbackState == Player.STATE_ENDED) {
                        cacheCompletedTrack(player.currentMediaItem)
                        pendingRadio?.let {
                            radio.fail(it, "候选音源没有可播放内容，请重试或选择其他歌曲")
                            pendingRadio = null
                            _playbackError.value = "候选音源没有可播放内容"
                            return
                        }
                        if (stopAfterCurrent) {
                            stopAfterCurrent = false
                            _sleepWaitingForTrackEnd.value = false
                            _sleepFinishCurrent.value = false
                            _sleepTimerRemainingMs.value = null
                            _sleepTimerTotalMs.value = null
                        } else {
                            _endedCount.value += 1
                            if (_radioPlayback.value) requestRadio(natural = true)
                            else serviceScope.launch { autoAdvance() }
                        }
                    }
                }

                override fun onTracksChanged(tracks: Tracks) {
                    applyEffectTrack(player, tracks)
                    updateAudioInfo(tracks)
                }

                override fun onPositionDiscontinuity(
                    oldPosition: Player.PositionInfo,
                    newPosition: Player.PositionInfo,
                    reason: Int,
                ) {
                    updateTimeline(player)
                }
            },
        )
        activePlayer = player
        player.playbackParameters = PlaybackParameters(playbackSpeed)
        val notificationPlayer = QueueCommandPlayer(player)
        mediaSession = MediaSession.Builder(this, notificationPlayer)
            .setCallback(
                object : MediaSession.Callback {
                    override fun onConnect(
                        session: MediaSession,
                        controller: MediaSession.ControllerInfo,
                    ): MediaSession.ConnectionResult {
                        val connection = super.onConnect(session, controller)
                        val playerCommands = connection.availablePlayerCommands.buildUpon()
                            .add(Player.COMMAND_SEEK_TO_NEXT)
                            .add(Player.COMMAND_SEEK_TO_NEXT_MEDIA_ITEM)
                            .add(Player.COMMAND_SEEK_TO_PREVIOUS)
                            .add(Player.COMMAND_SEEK_TO_PREVIOUS_MEDIA_ITEM)
                            .build()
                        return MediaSession.ConnectionResult.accept(
                            connection.availableSessionCommands,
                            playerCommands,
                        )
                    }

                    override fun onPlayerCommandRequest(
                        session: MediaSession, controllerInfo: MediaSession.ControllerInfo, playerCommand: Int,
                    ): Int = SessionResult.RESULT_SUCCESS

                    override fun onMediaButtonEvent(
                        session: MediaSession,
                        controllerInfo: MediaSession.ControllerInfo,
                        intent: Intent,
                    ): Boolean {
                        val event = intent.getParcelableExtra<KeyEvent>(Intent.EXTRA_KEY_EVENT) ?: return false
                        if (event.action != KeyEvent.ACTION_DOWN || event.repeatCount != 0) return false
                        return when (event.keyCode) {
                            KeyEvent.KEYCODE_MEDIA_NEXT -> {
                                dispatchNext()
                                true
                            }
                            KeyEvent.KEYCODE_MEDIA_PREVIOUS -> {
                                dispatchPrevious()
                                true
                            }
                            else -> false
                        }
                    }
                },
            )
            .build()
        // Create the channel before the legacy manager, with public media metadata on lock screen.
        (getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager).createNotificationChannel(
            NotificationChannel(NOTIFICATION_CHANNEL_ID, getString(R.string.playback_notification_channel_name),
                NotificationManager.IMPORTANCE_LOW).apply { lockscreenVisibility = Notification.VISIBILITY_PUBLIC },
        )
        val customLyricsActionReceiver = object : PlayerNotificationManager.CustomActionReceiver {
            override fun createCustomActions(context: Context, instanceId: Int): Map<String, NotificationCompat.Action> {
                        fun action(name: String, title: String, requestCode: Int, icon: Int) =
                            NotificationCompat.Action.Builder(
                                icon,
                                title,
                                PendingIntent.getBroadcast(
                                    context,
                                    instanceId + requestCode,
                                    Intent(name).setPackage(context.packageName).putExtra(PlayerNotificationManager.EXTRA_INSTANCE_ID, instanceId),
                                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                                ),
                            ).build()
                        return mapOf(
                            ACTION_ENABLE_FLOATING_LYRICS to action(
                                ACTION_ENABLE_FLOATING_LYRICS, "开启悬浮歌词", 71, R.drawable.ic_floating_lyrics_off,
                            ),
                            ACTION_DISABLE_FLOATING_LYRICS to action(
                                ACTION_DISABLE_FLOATING_LYRICS, "关闭悬浮歌词", 72, R.drawable.ic_floating_lyrics,
                            ),
                        )
                    }

            override fun getCustomActions(player: Player): List<String> = listOf(
                        if ((application as SonaApplication).settingsRepository.settings.value.floatingLyricsEnabled)
                            ACTION_DISABLE_FLOATING_LYRICS else ACTION_ENABLE_FLOATING_LYRICS,
                    )

            override fun onCustomAction(player: Player, action: String, intent: Intent) {
                        when (action) {
                            ACTION_ENABLE_FLOATING_LYRICS -> setFloatingLyricsFromNotification(true)
                            ACTION_DISABLE_FLOATING_LYRICS -> setFloatingLyricsFromNotification(false)
                        }
            }
        }

        playerNotificationManager = PlayerNotificationManager.Builder(
            this,
            NOTIFICATION_ID,
            NOTIFICATION_CHANNEL_ID,
        )
            .setChannelNameResourceId(R.string.playback_notification_channel_name)
            .setMediaDescriptionAdapter(
                object : PlayerNotificationManager.MediaDescriptionAdapter {
                    override fun getCurrentContentTitle(player: Player): CharSequence =
                        if ((application as SonaApplication).settingsRepository.settings.value.showNotificationLyrics &&
                            notificationLyricText.isNotBlank()) notificationLyricText
                        else basePlaybackMetadata?.title ?: player.mediaMetadata.title ?: getString(R.string.app_name)

                    override fun createCurrentContentIntent(player: Player): PendingIntent? {
                        val launchIntent = packageManager.getLaunchIntentForPackage(packageName) ?: return null
                        return PendingIntent.getActivity(
                            this@SonaPlaybackService,
                            0,
                            launchIntent,
                            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                        )
                    }

                    override fun getCurrentContentText(player: Player): CharSequence? {
                        val base = basePlaybackMetadata ?: player.mediaMetadata
                        val artist = base.artist?.toString().orEmpty()
                        val title = base.title?.toString().orEmpty()
                        val album = base.albumTitle?.toString().orEmpty()
                        return if ((application as SonaApplication).settingsRepository.settings.value.showNotificationLyrics &&
                            notificationLyricText.isNotBlank()) {
                            listOf(artist, title).filter(String::isNotBlank).joinToString(" · ")
                        } else {
                            listOf(artist, album).filter(String::isNotBlank).joinToString(" · ")
                        }
                    }

                    override fun getCurrentLargeIcon(
                        player: Player,
                        callback: PlayerNotificationManager.BitmapCallback,
                    ): android.graphics.Bitmap? {
                        val artwork = player.mediaMetadata.artworkUri ?: return null
                        if (artwork == notificationArtworkUri) return notificationArtwork
                        if (artwork == loadingArtworkUri) return notificationArtwork
                        notificationArtworkUri = null
                        notificationArtwork = null
                        loadingArtworkUri = artwork
                        serviceScope.launch {
                            loadArtwork(artwork)?.let { bitmap ->
                                notificationArtworkUri = artwork
                                notificationArtwork = bitmap
                                callback.onBitmap(bitmap)
                                playerNotificationManager?.invalidate()
                            }
                            loadingArtworkUri = null
                        }
                        return null
                    }
                },
            )
            .setNotificationListener(
                object : PlayerNotificationManager.NotificationListener {
                    override fun onNotificationPosted(
                        notificationId: Int,
                        notification: Notification,
                        ongoing: Boolean,
                    ) {
                        // A paused media session still owns the playback notification.
                        // Dropping foreground mode here turns it into a dismissible normal notification.
                        notification.flags = notification.flags or Notification.FLAG_ONGOING_EVENT
                        startForeground(notificationId, notification)
                    }

                    override fun onNotificationCancelled(notificationId: Int, dismissedByUser: Boolean) {
                        if (!dismissedByUser && radioJob?.isActive != true && pendingRadio == null) {
                            stopForeground(true)
                            stopSelf()
                        }
                    }
                },
            )
            .setCustomActionReceiver(customLyricsActionReceiver)
            .build()
            .apply {
                setSmallIcon(R.drawable.ic_stat_sona)
                setMediaSessionToken(requireNotNull(mediaSession).platformToken)
                setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                setUseRewindAction(false)
                setUseFastForwardAction(false)
                setUsePreviousAction(true)
                setUseNextAction(true)
                setUseStopAction(false)
                setUsePreviousActionInCompactView(true)
                setUseNextActionInCompactView(true)
                setUseChronometer(false)
                setPlayer(notificationPlayer)
            }
        progressJob = serviceScope.launch {
            while (isActive) {
                updateTimeline(player)
                updateLyricSurfaces(player)
                delay(120)
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.hasExtra(EXTRA_RADIO_COMMAND) == true) {
            val command = radioCommands.consume(intent.getStringExtra(EXTRA_RADIO_COMMAND),
                (application as SonaApplication).sessionRepository.session()?.userId)
            if (command == null) { stopIfEmpty(); return super.onStartCommand(intent, flags, startId) }
            ensureRadioForeground()
            requestRadio(mode = command.mode, selected = command.key, dislike = command.action == "dislike",
                previous = command.action == "previous", reload = command.action == "reload")
            return super.onStartCommand(intent, flags, startId)
        }
        val url = intent?.getStringExtra(EXTRA_URL)
        if (!url.isNullOrBlank()) {
            radioJob?.cancel()
            pendingRadio = null
            _radioPlayback.value = false
            radio.deactivate()
            _playbackError.value = null
            val requestId = ++playbackRequestId
            val songId = intent.getStringExtra(EXTRA_SONG_ID).orEmpty()
            val title = intent.getStringExtra(EXTRA_TITLE).orEmpty()
            val artist = intent.getStringExtra(EXTRA_ARTIST).orEmpty()
            val album = intent.getStringExtra(EXTRA_ALBUM).orEmpty()
            val startPositionMs = intent.getLongExtra(EXTRA_START_POSITION_MS, 0L).coerceAtLeast(0L)
            val cacheKey = intent.getStringExtra(EXTRA_CACHE_KEY)
                ?.takeIf(String::isNotBlank)
            val artworkUri = intent.getStringExtra(EXTRA_ARTWORK)
                ?.takeIf(String::isNotBlank)
                ?.let(Uri::parse)
            resolvedQuality = intent.getStringExtra(EXTRA_RESOLVED_QUALITY).orEmpty().ifBlank { "auto" }
            requestedEffect = intent.getStringExtra(EXTRA_EFFECT).orEmpty()
            _audioInfo.value = null
            serviceScope.launch {
                when {
                    artworkUri == null -> {
                        notificationArtworkUri = null
                        notificationArtwork = null
                        loadingArtworkUri = null
                    }
                    artworkUri != notificationArtworkUri -> {
                        notificationArtworkUri = null
                        notificationArtwork = null
                        loadingArtworkUri = artworkUri
                        launch {
                            val bitmap = loadArtwork(artworkUri)
                            if (requestId == playbackRequestId && loadingArtworkUri == artworkUri) {
                                notificationArtworkUri = artworkUri
                                notificationArtwork = bitmap
                                loadingArtworkUri = null
                                playerNotificationManager?.invalidate()
                            }
                        }
                    }
                }
                if (requestId != playbackRequestId) return@launch
                val metadata = MediaMetadata.Builder()
                    .setTitle(title)
                    .setDisplayTitle(title)
                    .setArtist(artist)
                    .setAlbumArtist(artist)
                    .setAlbumTitle(album)
                    .setSubtitle(album)
                    .setDescription(album)
                    .apply { artworkUri?.let(::setArtworkUri) }
                    .build()
                basePlaybackMetadata = metadata
                notificationLyricText = ""
                appliedBluetoothMetadataKey = null
                mediaSession?.player?.apply {
                    trackSelectionParameters = trackSelectionParameters.buildUpon()
                        .clearOverridesOfType(C.TRACK_TYPE_AUDIO)
                        .build()
                    _timelinePrepared.value = false
                    _timelineSeekable.value = false
                    _durationMs.value = 0L
                    _positionMs.value = startPositionMs
                    _timelineSongId.value = songId
                    _loadedSong.value = _queue.value.firstOrNull { it.id == songId }
                    setMediaItem(
                        MediaItem.Builder()
                            .setMediaId(cacheKey.orEmpty())
                            .setUri(url)
                            .apply { cacheKey?.let(::setCustomCacheKey) }
                            .setMediaMetadata(metadata)
                            .build(),
                    )
                    if (startPositionMs > 0L) seekTo(startPositionMs)
                    prepare()
                    playerNotificationManager?.invalidate()
                    play()
                }
            }
        }
        return super.onStartCommand(intent, flags, startId)
    }

    private fun updateLyricSurfaces(player: Player) {
        val songId = _timelineSongId.value
        val published = _publishedLyrics.value
        val lines = published?.takeIf { it.songId == songId }?.lines.orEmpty()
        val position = player.currentPosition.coerceAtLeast(0L)
        val line = lines.lastOrNull { it.timeMs <= position }
        val text = line?.text.orEmpty().trim()
        if (text != notificationLyricText) {
            notificationLyricText = text
            playerNotificationManager?.invalidate()
        }
        val settings = (application as SonaApplication).settingsRepository.settings.value
        if (lastNotificationLyricsEnabled != settings.showNotificationLyrics) {
            lastNotificationLyricsEnabled = settings.showNotificationLyrics
            playerNotificationManager?.invalidate()
        }
        if (settings.floatingLyricsEnabled && text.isNotBlank()) {
            floatingLyricsOverlay.show(
                text = text,
                translation = line?.translation,
                romanization = line?.romanization,
                hasTranslation = lines.any { !it.translation.isNullOrBlank() },
                title = basePlaybackMetadata?.title?.toString().orEmpty(),
                isPlaying = player.isPlaying,
                settings = settings,
                onFontSizeDelta = { delta ->
                    (application as SonaApplication).settingsRepository.update {
                        it.copy(floatingLyricsFontSize = (it.floatingLyricsFontSize + delta).coerceIn(14, 32))
                    }
                },
                onColorChange = { color ->
                    (application as SonaApplication).settingsRepository.update {
                        it.copy(floatingLyricsColor = color)
                    }
                },
                onTranslationToggle = {
                    (application as SonaApplication).settingsRepository.update {
                        it.copy(showTranslationLyrics = !it.showTranslationLyrics)
                    }
                },
                onTogglePlayback = { if (player.isPlaying) player.pause() else player.play() },
                onPrevious = { player.seekToPreviousMediaItem() },
                onNext = { player.seekToNextMediaItem() },
                onClose = {
                    (application as SonaApplication).settingsRepository.update { it.copy(floatingLyricsEnabled = false) }
                    floatingLyricsOverlay.hide()
                    playerNotificationManager?.invalidate()
                },
                onLockedChange = { locked ->
                    (application as SonaApplication).settingsRepository.update {
                        it.copy(floatingLyricsLocked = locked)
                    }
                },
            )
        } else {
            floatingLyricsOverlay.hide()
        }

        val base = basePlaybackMetadata
        val metadataKey = if (settings.showBluetoothLyrics && text.isNotBlank()) "lyric:$text" else "song"
        if (base != null && metadataKey != appliedBluetoothMetadataKey && player.mediaItemCount > 0) {
            val metadata = if (metadataKey.startsWith("lyric:")) {
                val artist = base.artist?.toString().orEmpty()
                val title = base.title?.toString().orEmpty()
                val byline = listOf(artist, title).filter(String::isNotBlank).joinToString(" · ")
                base.buildUpon().setTitle(text).setDisplayTitle(text)
                    .setArtist(byline).setAlbumArtist(byline)
                    .setAlbumTitle(base.albumTitle).setSubtitle(title).setDescription(title).build()
            } else base
            val current = player.currentMediaItem
            if (current != null) {
                runCatching {
                    player.replaceMediaItem(
                        player.currentMediaItemIndex,
                        current.buildUpon().setMediaMetadata(metadata).build(),
                    )
                }.onFailure { Log.w("SonaPlayback", "Unable to update Bluetooth lyric metadata", it) }
            }
            appliedBluetoothMetadataKey = metadataKey
        }
    }

    private fun setFloatingLyricsFromNotification(enabled: Boolean) {
        val app = application as SonaApplication
        if (enabled && !floatingLyricsOverlay.hasPermission()) {
            // Keep the requested state. Once the user grants the special access, the service
            // starts rendering on its next lyric tick without requiring a second toggle.
            app.settingsRepository.update { it.copy(floatingLyricsEnabled = true) }
            runCatching {
                startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:$packageName")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            }
            playerNotificationManager?.invalidate()
            return
        }
        app.settingsRepository.update { it.copy(floatingLyricsEnabled = enabled) }
        playerNotificationManager?.invalidate()
        activePlayer?.let(::updateLyricSurfaces)
    }

    private fun ensureRadioForeground() {
        if (activePlayer?.mediaItemCount != 0) return
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.createNotificationChannel(NotificationChannel(NOTIFICATION_CHANNEL_ID,
            getString(R.string.playback_notification_channel_name), NotificationManager.IMPORTANCE_LOW))
        // Starting the foreground service must not wait for network/stream resolution.
        startForeground(NOTIFICATION_ID, Notification.Builder(this, NOTIFICATION_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_sona).setContentTitle("私人 FM")
            .setContentText("正在准备电台…").setOngoing(true).setOnlyAlertOnce(true)
            .setVisibility(Notification.VISIBILITY_PUBLIC)
            .setStyle(Notification.MediaStyle().setMediaSession(requireNotNull(mediaSession).platformToken))
            .build())
    }

    private fun requestRadio(mode: RadioMode? = null, selected: String? = null, dislike: Boolean = false,
                             previous: Boolean = false, natural: Boolean = false, reload: Boolean = false) {
        if (radioJob?.isActive == true || pendingRadio != null) return
        val app = application as SonaApplication
        val accountId = app.sessionRepository.session()?.userId ?: run { stopIfEmpty(); return }
        radio.setAccount(accountId)
        val oldPosition = activePlayer?.currentPosition?.coerceAtLeast(0L) ?: 0L
        val resume = activePlayer?.playWhenReady == true
        val completed = natural || (_durationMs.value > 0L && oldPosition >= _durationMs.value - 2_000L)
        if (dislike && _radioPlayback.value) {
            activePlayer?.pause()
            radio.rejectCurrent(oldPosition, _timelineSongId.value)
        }
        if (natural && _radioPlayback.value) radio.completeCurrent(oldPosition)
        val generation = ++playbackRequestId
        _playbackError.value = null
        radioJob = serviceScope.launch {
            var choice: RadioChoice? = null
            try {
                if (mode != null && mode != radio.state.value.mode && radio.preview(mode, force = true) == null) return@launch
                if (radio.state.value.loading) radio.state.first { !it.loading }
                if (generation != playbackRequestId || app.sessionRepository.session()?.userId != accountId) return@launch
                // Clicking the current disc resumes it, rather than reporting/consuming it twice.
                if (!reload && !dislike && !previous && selected != null && selected == radio.state.value.current?.key &&
                    radio.state.value.canResume && _timelineSongId.value == radio.state.value.current?.song?.id) {
                    activePlayer?.play(); return@launch
                }
                choice = radio.prepare(selected, previous, oldPosition, completed, reload, _timelineSongId.value)
                val pending = choice ?: return@launch
                val song = pending.track.song
                val settings = app.settingsRepository.settings.value
                val cached = withContext(Dispatchers.IO) { findCachedAudio(this@SonaPlaybackService, song.id,
                    settings.audioQuality.apiValue, settings.audioEffect.apiValue) }
                val resolved = cached?.let { ResolvedSongStream(offlineCacheUri(it.cacheKey), it.quality, effect = it.effect) }
                    ?: if (song.hash.isNotBlank()) app.kugouDirectClient.resolveSongUrl(song, settings.audioQuality.apiValue, settings.audioEffect.apiValue)
                    else song.streamUrl?.let { ResolvedSongStream(it, "auto") }
                check(resolved != null) { "此候选暂时无法播放，请重试或选择另一首" }
                if (generation != playbackRequestId || !radio.isPending(pending) || app.sessionRepository.session()?.userId != accountId) return@launch
                val key = cached?.cacheKey ?: "song:${song.id}:${resolved.quality}:${resolved.effect.ifBlank { "original" }}"
                resolvedQuality = resolved.quality
                requestedEffect = resolved.effect
                _audioInfo.value = null
                _timelinePrepared.value = false
                _timelineSeekable.value = false
                _durationMs.value = 0L
                _positionMs.value = if (reload) oldPosition else 0L
                _timelineSongId.value = song.id
                _radioPlayback.value = true
                _loadedSong.value = song
                pendingRadio = pending
                pendingRadioGeneration = generation
                val artwork = song.artworkUrl?.takeIf(String::isNotBlank)?.let(Uri::parse)
                val metadata = MediaMetadata.Builder().setTitle(song.title).setDisplayTitle(song.title)
                    .setArtist(song.artist).setAlbumArtist(song.artist).setAlbumTitle(song.album)
                    .setSubtitle(song.album).setDescription(song.album)
                    .apply { artwork?.let(::setArtworkUri) }.build()
                basePlaybackMetadata = metadata
                notificationLyricText = ""
                appliedBluetoothMetadataKey = null
                activePlayer?.apply {
                    setMediaItem(MediaItem.Builder().setMediaId(key).setUri(resolved.url).setCustomCacheKey(key).setMediaMetadata(metadata).build())
                    if (reload && oldPosition > 0) seekTo(oldPosition)
                    playWhenReady = if (reload) resume else true
                    prepare()
                }
            } catch (error: Exception) {
                choice?.let { radio.fail(it, error.message ?: "电台播放失败") }
                if (error is CancellationException) throw error
                if (generation == playbackRequestId && app.sessionRepository.session()?.userId == accountId)
                    _playbackError.value = error.message ?: "电台播放失败"
            } finally {
                if (generation == playbackRequestId && pendingRadio == null) stopIfEmpty()
            }
        }
    }

    private fun enrichRadioAlbum(key: String, song: Song, generation: Int) {
        if (song.album.isNotBlank() || song.mixSongId <= 0) return
        val app = application as SonaApplication
        val accountId = app.sessionRepository.session()?.userId ?: return
        serviceScope.launch {
            try {
                val enriched = app.kugouDirectClient.enrichRadioAlbum(song)
                if (enriched.album.isBlank() || generation != playbackRequestId || !_radioPlayback.value ||
                    _timelineSongId.value != song.id || app.sessionRepository.session()?.userId != accountId) return@launch
                if (radio.updateCurrentMetadata(key, enriched)) {
                    _loadedSong.value = enriched
                    _queue.value = radio.state.value.queue
                }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                Log.w("SonaPlayback", "Radio album metadata unavailable", error)
            }
        }
    }

    private fun stopIfEmpty() {
        if (activePlayer?.mediaItemCount == 0) {
            stopForeground(true)
            stopSelf()
        }
    }

    // PlayerNotificationManager owns this session's one media notification. Do not let
    // MediaSessionService post a second independently managed notification over it.
    override fun onUpdateNotification(session: MediaSession, startInForegroundRequired: Boolean) = Unit

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? = mediaSession

    override fun onDestroy() {
        radioJob?.cancel()
        pendingRadio = null
        _radioPlayback.value = false
        radio.deactivate()
        _loadedSong.value = null
        playerNotificationManager?.setPlayer(null)
        playerNotificationManager = null
        mediaSession?.run {
            player.release()
            release()
        }
        runCatching { audioCache.release() }
        activePlayer = null
        _timelineSongId.value = null
        _timelinePrepared.value = false
        _timelineSeekable.value = false
        if (activeService === this) activeService = null
        _isPlaying.value = false
        _positionMs.value = 0L
        _durationMs.value = 0L
        _bufferedPositionMs.value = 0L
        mediaSession = null
        progressJob?.cancel()
        floatingLyricsOverlay.hide()
        cancelSleepTimer()
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun updateTimeline(player: Player) {
        _timelineSeekable.value = player.isCurrentMediaItemSeekable
        _timelinePrepared.value = player.playbackState == Player.STATE_READY || player.playbackState == Player.STATE_ENDED
        _positionMs.value = player.currentPosition.coerceAtLeast(0L)
        if (_radioPlayback.value) radio.notePosition(_timelineSongId.value, _positionMs.value)
        _bufferedPositionMs.value = player.bufferedPosition.coerceAtLeast(0L)
        _durationMs.value = player.duration.takeUnless { it == C.TIME_UNSET || it < 0L } ?: 0L
    }

    private suspend fun autoAdvance() {
        val queue = _queue.value
        val currentId = _currentSongId.value ?: return
        if (queue.isEmpty() || kugouClient == null) return
        val mode = _playbackMode.value
        val currentIndex = queue.indexOfFirst { it.id == currentId }.coerceAtLeast(0)
        val nextSong = when (mode) {
            PlaybackMode.SINGLE_LOOP -> queue[currentIndex]
            PlaybackMode.SHUFFLE -> queue[randomQueueIndex(queue.size, currentIndex)]
            PlaybackMode.LIST_LOOP -> queue[(currentIndex + 1).mod(queue.size)]
            PlaybackMode.SEQUENCE -> queue.getOrNull(currentIndex + 1)
        } ?: return
        playSongFromQueue(nextSong, expectedCurrentId = currentId)
    }

    /**
     * System prev/next (notification, lock screen, Bluetooth): advance here in the service
     * so it works while the UI is stopped. The old path only bumped counters consumed by
     * collectAsStateWithLifecycle, which is paused in the background and replays a stale
     * skip on resume — taps did nothing, then a song restarted from 0:00 on return.
     */
    private fun skipBy(offset: Int) {
        if (_radioPlayback.value) return
        val queue = _queue.value
        val currentId = _currentSongId.value ?: return
        if (queue.isEmpty()) return
        val mode = _playbackMode.value
        val index = queue.indexOfFirst { it.id == currentId }.coerceAtLeast(0)
        val target = when (mode) {
            PlaybackMode.SHUFFLE -> queue[randomQueueIndex(queue.size, index)]
            PlaybackMode.SEQUENCE -> queue.getOrNull(index + offset) ?: return
            PlaybackMode.LIST_LOOP,
            PlaybackMode.SINGLE_LOOP,
            -> queue[(index + offset).mod(queue.size)]
        }
        skipJob?.cancel()
        skipJob = serviceScope.launch { playSongFromQueue(target, expectedCurrentId = currentId) }
    }

    /** Resolve + swap one queue song; shared by natural advancement and system skip buttons. */
    private suspend fun playSongFromQueue(nextSong: Song, expectedCurrentId: String?): Boolean {
        val generation = playbackRequestId
        val client = kugouClient ?: return false
        val preferredQuality = _audioQuality.value
        val preferredEffect = _audioEffect.value
        val cachedAudio = withContext(Dispatchers.IO) {
            findCachedAudio(
                context = this@SonaPlaybackService,
                songId = nextSong.id,
                preferredQuality = preferredQuality,
                preferredEffect = preferredEffect,
            )
        }
        val resolved = cachedAudio?.let { cached ->
            ResolvedSongStream(
                url = offlineCacheUri(cached.cacheKey),
                quality = cached.quality,
                effect = cached.effect,
            )
        } ?: runCatching {
            if (nextSong.hash.isNotBlank()) {
                client.resolveSongUrl(nextSong, preferredQuality, preferredEffect)
            } else {
                nextSong.streamUrl?.let { ResolvedSongStream(it, "auto") }
            }
        }.getOrNull() ?: return false
        val cacheKey = cachedAudio?.cacheKey ?: buildString {
            append("song:").append(nextSong.id)
            append(':').append(resolved.quality)
            append(':').append(resolved.effect.ifBlank { "original" })
        }
        if (generation != playbackRequestId || _currentSongId.value != expectedCurrentId ||
            _queue.value.none { it.id == nextSong.id }
        ) return false
        _currentSongId.value = nextSong.id
        val artworkUri = nextSong.artworkUrl?.takeIf(String::isNotBlank)?.let(Uri::parse)
        val metadata = MediaMetadata.Builder()
            .setTitle(nextSong.title)
            .setDisplayTitle(nextSong.title)
            .setArtist(nextSong.artist)
            .setAlbumArtist(nextSong.artist)
            .setAlbumTitle(nextSong.album.ifBlank { nextSong.artist })
            .setSubtitle(nextSong.album)
            .setDescription(nextSong.album)
            .apply { artworkUri?.let(::setArtworkUri) }
            .build()
        basePlaybackMetadata = metadata
        notificationLyricText = ""
        appliedBluetoothMetadataKey = null
        val player = activePlayer ?: return false
        player.trackSelectionParameters = player.trackSelectionParameters.buildUpon()
            .clearOverridesOfType(C.TRACK_TYPE_AUDIO)
            .build()
        _timelinePrepared.value = false
        _timelineSeekable.value = false
        _durationMs.value = 0L
        _positionMs.value = 0L
        _timelineSongId.value = nextSong.id
        _loadedSong.value = nextSong
        player.setMediaItem(
            MediaItem.Builder()
                .setMediaId(cacheKey)
                .setUri(resolved.url)
                .setCustomCacheKey(cacheKey)
                .setMediaMetadata(metadata)
                .build(),
        )
        player.prepare()
        playerNotificationManager?.invalidate()
        player.play()
        return true
    }

    private fun randomQueueIndex(size: Int, currentIndex: Int): Int {
        if (size <= 1) return 0
        var next = Random.nextInt(size)
        if (next == currentIndex) next = (next + 1).mod(size)
        return next
    }

    private suspend fun loadArtwork(uri: Uri): Bitmap? {
        val result = artworkLoader.execute(
            ImageRequest.Builder(this)
                .data(uri)
                .size(512)
                .allowHardware(false)
                .build(),
        )
        return (result as? SuccessResult)?.drawable?.toBitmap(512, 512)
    }

    private fun updateAudioInfo(tracks: Tracks) {
        val format = tracks.groups.firstNotNullOfOrNull { group ->
            if (group.type != C.TRACK_TYPE_AUDIO) return@firstNotNullOfOrNull null
            (0 until group.length)
                .firstOrNull(group::isTrackSelected)
                ?.let(group::getTrackFormat)
        } ?: return
        val mime = format.sampleMimeType.orEmpty()
        val bitrate = format.averageBitrate.takeIf { it > 0 }
        val quality = when {
            format.sampleRate > 48_000 -> "high"
            mime.contains("flac", true) && resolvedQuality == "high" -> "high"
            mime.contains("flac", true) -> "flac"
            bitrate != null && bitrate >= 256_000 -> "320"
            bitrate != null -> "128"
            else -> resolvedQuality
        }
        val label = when (quality) {
            "high" -> "Hi-Res"
            "flac" -> "无损"
            "320" -> "高品"
            "128" -> "标准"
            else -> "当前音轨"
        }
        val formatName = when {
            mime.contains("flac", true) -> "FLAC"
            mime.contains("mpeg", true) -> "MP3"
            mime.contains("mp4a", true) || mime.contains("aac", true) -> "AAC"
            mime.isNotBlank() -> mime.substringAfter('/')
            else -> null
        }
        val detail = buildList {
            formatName?.let(::add)
            format.channelCount.takeIf { it > 0 }?.let { add("$it 声道") }
            format.sampleRate.takeIf { it > 0 }?.let { add("$it Hz") }
            bitrate?.let { add("${it / 1000} kbps") }
        }.joinToString(" · ").ifBlank { "已按实际可用音轨播放" }
        _audioInfo.value = PlaybackAudioInfo(label, detail, quality)
        Log.d("SonaPlayback", "actual audio: $label, $detail (resolved=$resolvedQuality)")
    }

    private fun applyEffectTrack(player: Player, tracks: Tracks) {
        val targetOrdinal = when (requestedEffect) {
            "vocal" -> 1
            "accompaniment" -> 0
            else -> return
        }
        val audioGroups = tracks.groups.filter { it.type == C.TRACK_TYPE_AUDIO }
        val target = audioGroups.firstNotNullOfOrNull { group ->
            targetOrdinal.takeIf { it < group.length }?.let { group to it }
        } ?: audioGroups.getOrNull(targetOrdinal)?.let { it to 0 }
            ?: return
        val (group, trackIndex) = target
        if (group.isTrackSelected(trackIndex)) return
        player.trackSelectionParameters = player.trackSelectionParameters.buildUpon()
            .setOverrideForType(TrackSelectionOverride(group.mediaTrackGroup, trackIndex))
            .build()
    }

    private fun startSleepTimer(durationMs: Long, finishCurrent: Boolean) {
        sleepTimerJob?.cancel()
        stopAfterCurrent = false
        _sleepWaitingForTrackEnd.value = false
        _sleepFinishCurrent.value = finishCurrent
        _sleepTimerTotalMs.value = durationMs
        sleepTimerJob = serviceScope.launch {
            val deadline = SystemClock.elapsedRealtime() + durationMs
            while (isActive) {
                val remaining = (deadline - SystemClock.elapsedRealtime()).coerceAtLeast(0L)
                _sleepTimerRemainingMs.value = remaining
                if (remaining == 0L) break
                delay(minOf(1_000L, remaining))
            }
            val player = activePlayer
            if (finishCurrent && player?.isPlaying == true) {
                stopAfterCurrent = true
                _sleepWaitingForTrackEnd.value = true
            } else {
                player?.pause()
                _sleepFinishCurrent.value = false
            }
            _sleepTimerRemainingMs.value = null
            _sleepTimerTotalMs.value = null
        }
    }

    private fun cancelSleepTimer() {
        sleepTimerJob?.cancel()
        sleepTimerJob = null
        stopAfterCurrent = false
        _sleepTimerRemainingMs.value = null
        _sleepTimerTotalMs.value = null
        _sleepWaitingForTrackEnd.value = false
        _sleepFinishCurrent.value = false
    }

    companion object {
        private const val EXTRA_RADIO_COMMAND = "com.sona.music.extra.RADIO_COMMAND"
        private val radioCommands = RadioCommandGate { SystemClock.elapsedRealtime() }
        const val EXTRA_SONG_ID = "com.sona.music.extra.SONG_ID"
        const val EXTRA_URL = "com.sona.music.extra.URL"
        const val EXTRA_TITLE = "com.sona.music.extra.TITLE"
        const val EXTRA_ARTIST = "com.sona.music.extra.ARTIST"
        const val EXTRA_ALBUM = "com.sona.music.extra.ALBUM"
        const val EXTRA_EFFECT = "com.sona.music.extra.EFFECT"
        const val EXTRA_RESOLVED_QUALITY = "com.sona.music.extra.RESOLVED_QUALITY"
        const val EXTRA_ARTWORK = "com.sona.music.extra.ARTWORK"
        const val EXTRA_CACHE_KEY = "com.sona.music.extra.CACHE_KEY"
        const val EXTRA_START_POSITION_MS = "com.sona.music.extra.START_POSITION_MS"
        private const val NOTIFICATION_ID = 1001
        private const val NOTIFICATION_CHANNEL_ID = "sona_playback"
        private const val ACTION_ENABLE_FLOATING_LYRICS = "com.sona.music.action.ENABLE_FLOATING_LYRICS"
        private const val ACTION_DISABLE_FLOATING_LYRICS = "com.sona.music.action.DISABLE_FLOATING_LYRICS"
        private data class PublishedLyrics(val songId: String, val lines: List<LyricLine>)
        private val _publishedLyrics = MutableStateFlow<PublishedLyrics?>(null)

        fun publishLyrics(songId: String, lines: List<LyricLine>) {
            _publishedLyrics.value = PublishedLyrics(songId, lines)
            activeService?.let { service -> activePlayer?.let { service.updateLyricSurfaces(it) } }
        }

        @Volatile
        private var activePlayer: ExoPlayer? = null
        @Volatile
        private var activeService: SonaPlaybackService? = null

        private val _radioPlayback = MutableStateFlow(false)
        val radioPlayback = _radioPlayback.asStateFlow()
        private val _loadedSong = MutableStateFlow<Song?>(null)
        val loadedSong = _loadedSong.asStateFlow()
        private val _queue = MutableStateFlow<List<Song>>(emptyList())
        private val _currentSongId = MutableStateFlow<String?>(null)
        private val _playbackMode = MutableStateFlow(PlaybackMode.LIST_LOOP)
        private val _audioQuality = MutableStateFlow("320")
        private val _audioEffect = MutableStateFlow("")
        private var kugouClient: KugouDirectClient? = null

        fun setPlaybackContext(
            queue: List<Song>,
            currentSongId: String,
            mode: PlaybackMode,
            quality: String,
            effect: String,
            client: KugouDirectClient,
        ) {
            _queue.value = queue
            _currentSongId.value = currentSongId
            _playbackMode.value = mode
            _audioQuality.value = quality
            _audioEffect.value = effect
            kugouClient = client
        }

        fun startRadio(context: Context, action: String = "play", mode: RadioMode? = null, key: String? = null) {
            val userId = (context.applicationContext as? SonaApplication)?.sessionRepository?.session()?.userId ?: return
            val nonce = radioCommands.issue(userId, action, mode, key)
            ContextCompat.startForegroundService(context, Intent(context, SonaPlaybackService::class.java)
                .putExtra(EXTRA_RADIO_COMMAND, nonce))
        }

        fun exitRadio(pause: Boolean = true) {
            radioCommands.clear()
            val wasRadio = _radioPlayback.value
            if (!wasRadio && activeService?.radioJob?.isActive != true && activeService?.pendingRadio == null) return
            activeService?.let {
                it.playbackRequestId++
                it.radioJob?.cancel()
                it.pendingRadio = null
                if (wasRadio) it.radio.leave(activePlayer?.currentPosition?.coerceAtLeast(0L) ?: 0L, _timelineSongId.value) else it.radio.deactivate()
                if (pause && wasRadio) activePlayer?.pause()
            }
            _radioPlayback.value = false
        }

        private fun dispatchNext() {
            if (_radioPlayback.value) activeService?.requestRadio()
            else activeService?.skipBy(1)
        }
        private fun dispatchPrevious() {
            if (_radioPlayback.value) activeService?.requestRadio(previous = true)
            else activeService?.skipBy(-1)
        }

        fun startSleepTimer(durationMs: Long, finishCurrent: Boolean): Boolean {
            val service = activeService ?: return false
            service.startSleepTimer(durationMs.coerceAtLeast(60_000L), finishCurrent)
            return true
        }

        fun cancelSleepTimer() {
            activeService?.cancelSleepTimer()
        }

        private val _isPlaying = MutableStateFlow(false)
        val isPlaying = _isPlaying.asStateFlow()

        private val _playbackError = MutableStateFlow<String?>(null)
        val playbackError = _playbackError.asStateFlow()

        private val _timelineSongId = MutableStateFlow<String?>(null)
        val timelineSongId = _timelineSongId.asStateFlow()
        private val _timelinePrepared = MutableStateFlow(false)
        val timelinePrepared = _timelinePrepared.asStateFlow()
        private val _timelineSeekable = MutableStateFlow(false)
        val timelineSeekable = _timelineSeekable.asStateFlow()

        private val _positionMs = MutableStateFlow(0L)
        val positionMs = _positionMs.asStateFlow()

        private val _durationMs = MutableStateFlow(0L)
        val durationMs = _durationMs.asStateFlow()

        private val _bufferedPositionMs = MutableStateFlow(0L)
        val bufferedPositionMs = _bufferedPositionMs.asStateFlow()

        private val _audioInfo = MutableStateFlow<PlaybackAudioInfo?>(null)
        val audioInfo = _audioInfo.asStateFlow()

        private val _sleepTimerRemainingMs = MutableStateFlow<Long?>(null)
        val sleepTimerRemainingMs = _sleepTimerRemainingMs.asStateFlow()

        private val _sleepTimerTotalMs = MutableStateFlow<Long?>(null)
        val sleepTimerTotalMs = _sleepTimerTotalMs.asStateFlow()

        private val _sleepWaitingForTrackEnd = MutableStateFlow(false)
        val sleepWaitingForTrackEnd = _sleepWaitingForTrackEnd.asStateFlow()

        private val _sleepFinishCurrent = MutableStateFlow(false)
        val sleepFinishCurrent = _sleepFinishCurrent.asStateFlow()

        private val _endedCount = MutableStateFlow(0)
        val endedCount = _endedCount.asStateFlow()

        /** 全局倍速（0.5×–2.0×），设置变更与播放器重建时都会重放。 */
        @Volatile
        private var playbackSpeed = 1f

        fun setPlaybackSpeed(speed: Float) {
            playbackSpeed = speed.coerceIn(0.5f, 2f)
            activePlayer?.playbackParameters = PlaybackParameters(playbackSpeed)
        }

        fun toggle(): Boolean {
            val player = activePlayer?.takeIf { it.mediaItemCount > 0 } ?: return false
            if (player.isPlaying) player.pause() else player.play()
            return true
        }

        fun toggleRadio(): Boolean {
            val service = activeService ?: return false
            val player = activePlayer ?: return false
            if (!_radioPlayback.value || !service.radio.state.value.canResume || service.radio.state.value.busy ||
                player.playbackState == Player.STATE_ENDED || player.playbackState == Player.STATE_IDLE ||
                _playbackError.value != null || _timelineSongId.value != service.radio.state.value.current?.song?.id) return false
            return toggle()
        }

        fun toggleSong(songId: String): Boolean = if (_timelineSongId.value == songId) toggle() else false

        fun seekToSong(songId: String, positionMs: Long): Boolean {
            val player = activePlayer?.takeIf { it.mediaItemCount > 0 } ?: return false
            if (_timelineSongId.value != songId || (_timelinePrepared.value && !player.isCurrentMediaItemSeekable)) return false
            player.seekTo(positionMs.coerceAtLeast(0L))
            return true
        }

        fun seekTo(positionMs: Long) {
            activePlayer?.seekTo(positionMs.coerceAtLeast(0L))
        }

        fun replayCurrent(): Boolean {
            val player = activePlayer?.takeIf { it.mediaItemCount > 0 } ?: return false
            player.seekTo(0L)
            player.play()
            return true
        }

        fun stop() {
            exitRadio()
            _loadedSong.value = null
            activeService?.let { it.playbackRequestId++ }
            _queue.value = emptyList()
            _currentSongId.value = null
            _timelineSongId.value = null
            _timelinePrepared.value = false
            _timelineSeekable.value = false
            activePlayer?.run {
                stop()
                clearMediaItems()
            }
            _isPlaying.value = false
            _positionMs.value = 0L
            _durationMs.value = 0L
            _bufferedPositionMs.value = 0L
            _audioInfo.value = null
        }

        fun clearAudioCache(context: Context) {
            activeService?.clearAudioCache() ?: runCatching {
                AudioCacheStorage.directory(context).deleteRecursively()
            }
        }

        fun findCachedAudio(
            context: Context,
            songId: String,
            preferredQuality: String,
            preferredEffect: String,
        ): CachedAudioSource? {
            activeService?.let { service ->
                return findCachedAudioIn(
                    cache = service.audioCache,
                    songId = songId,
                    preferredQuality = preferredQuality,
                    preferredEffect = preferredEffect,
                )
            }
            AudioCacheStorage.migrateLegacy(context)
            val directory = AudioCacheStorage.directory(context)
            if (!directory.isDirectory) return null
            val cache = runCatching {
                SimpleCache(
                    directory,
                    NoOpCacheEvictor(),
                    StandaloneDatabaseProvider(context.applicationContext),
                )
            }.getOrNull() ?: return activeService?.let { service ->
                findCachedAudioIn(service.audioCache, songId, preferredQuality, preferredEffect)
            }
            return try {
                findCachedAudioIn(cache, songId, preferredQuality, preferredEffect)
            } finally {
                runCatching { cache.release() }
            }
        }

        fun offlineCacheUri(cacheKey: String): String =
            "https://offline.sona.invalid/audio/${Uri.encode(cacheKey)}"

        private fun findCachedAudioIn(
            cache: Cache,
            songId: String,
            preferredQuality: String,
            preferredEffect: String,
        ): CachedAudioSource? {
            val effect = preferredEffect.ifBlank { "original" }
            val prefix = "song:$songId:"
            val exactKey = "$prefix$preferredQuality:$effect"
            val candidates = cache.keys
                .filter { it.startsWith(prefix) }
                .sortedWith(
                    compareByDescending<String> { it == exactKey }
                        .thenByDescending { it.endsWith(":$effect") }
                        .thenByDescending { it.removePrefix(prefix).startsWith("$preferredQuality:") },
                )
            for (key in candidates) {
                val contentLength = ContentMetadata.getContentLength(cache.getContentMetadata(key))
                val spans = runCatching { cache.getCachedSpans(key).toList().sortedBy { it.position } }.getOrDefault(emptyList())
                val cachedBytes = spans.sumOf { it.length }
                var contiguousBytes = 0L
                for (span in spans) {
                    if (span.position > contiguousBytes) break
                    contiguousBytes = maxOf(contiguousBytes, span.position + span.length)
                }
                val complete = contentLength > 0L && cache.isCached(key, 0L, contentLength)
                Log.i("SonaPlayback", "offline probe key=$key length=$contentLength cached=$cachedBytes contiguous=$contiguousBytes complete=$complete")
                if (!complete) continue
                val parts = key.removePrefix(prefix).split(':', limit = 2)
                return CachedAudioSource(
                    cacheKey = key,
                    quality = parts.getOrNull(0).orEmpty().ifBlank { "auto" },
                    effect = parts.getOrNull(1).orEmpty().ifBlank { "original" },
                )
            }
            return null
        }
    }

    /** Complete any gaps left by streaming, then persist a trustworthy EOF length for offline lookup. */
    private fun cacheCompletedTrack(item: MediaItem?) {
        val local = item?.localConfiguration ?: return
        val key = local.customCacheKey ?: item.mediaId.takeIf(String::isNotBlank) ?: return
        if (local.uri.host == "offline.sona.invalid") return
        val knownLength = ContentMetadata.getContentLength(audioCache.getContentMetadata(key))
        if (knownLength > 0L && audioCache.isCached(key, 0L, knownLength)) return

        completionCacheJob?.cancel()
        completionCacheJob = serviceScope.launch {
            val writer = CacheWriter(
                cachedDataSourceFactory.createDataSource(),
                DataSpec.Builder().setUri(local.uri).setKey(key).setLength(C.LENGTH_UNSET.toLong()).build(),
                null,
                null,
            )
            try {
                withContext(Dispatchers.IO) { writer.cache() }
                val contentLength = ContentMetadata.getContentLength(audioCache.getContentMetadata(key))
                // CacheWriter reaching EOF is the completion signal; only trust the contiguous
                // prefix from byte zero, never its aggregate progress counter as a file length.
                val verifiedEnd = contiguousCachedEnd(audioCache, key)
                if (contentLength <= 0L && verifiedEnd > 0L) {
                    val mutations = ContentMetadataMutations()
                    ContentMetadataMutations.setContentLength(mutations, verifiedEnd)
                    audioCache.applyContentMetadataMutations(key, mutations)
                }
                val finalLength = ContentMetadata.getContentLength(audioCache.getContentMetadata(key))
                val complete = finalLength > 0L && audioCache.isCached(key, 0L, finalLength)
                Log.i("SonaPlayback", "completed cache key=$key length=$finalLength complete=$complete")
            } catch (cancelled: CancellationException) {
                writer.cancel()
                throw cancelled
            } catch (error: Exception) {
                writer.cancel()
                Log.w("SonaPlayback", "Unable to complete offline cache for $key", error)
            }
        }
    }

    private fun readCacheLimitBytes(): Long {
        val megabytes = getSharedPreferences("sona_settings", MODE_PRIVATE)
            .getInt("cache_limit_mb", 1024)
        return CacheMaintenance.audioBudgetBytes(this, megabytes)
    }

    private fun clearAudioCache() {
        runCatching {
            audioCache.keys.toList().forEach { key ->
                audioCache.getCachedSpans(key).toList().forEach(audioCache::removeSpan)
            }
        }
    }

    private class QueueCommandPlayer(player: Player) : ForwardingPlayer(player) {
        private val queueCommands = setOf(
            Player.COMMAND_SEEK_TO_NEXT,
            Player.COMMAND_SEEK_TO_NEXT_MEDIA_ITEM,
            Player.COMMAND_SEEK_TO_PREVIOUS,
            Player.COMMAND_SEEK_TO_PREVIOUS_MEDIA_ITEM,
        )

        override fun getAvailableCommands(): Player.Commands =
            super.getAvailableCommands().buildUpon()
                .add(Player.COMMAND_SEEK_TO_NEXT)
                .add(Player.COMMAND_SEEK_TO_NEXT_MEDIA_ITEM)
                .add(Player.COMMAND_SEEK_TO_PREVIOUS)
                .add(Player.COMMAND_SEEK_TO_PREVIOUS_MEDIA_ITEM)
                .build()

        override fun isCommandAvailable(command: Int): Boolean =
            command in queueCommands || super.isCommandAvailable(command)

        override fun hasNextMediaItem(): Boolean = true

        override fun hasPreviousMediaItem(): Boolean = true

        override fun seekToNextMediaItem() {
            dispatchNext()
        }

        override fun seekToPreviousMediaItem() {
            dispatchPrevious()
        }

        override fun seekToNext() {
            dispatchNext()
        }

        override fun seekToPrevious() {
            dispatchPrevious()
        }
    }
}
