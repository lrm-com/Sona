package com.sona.music

import android.app.Application
import com.sona.music.data.PersonalRadio
import com.sona.music.data.CacheMaintenance
import com.sona.music.data.AudioCacheStorage
import com.sona.music.data.EchoCompatibleKugouGateway
import com.sona.music.data.KugouDirectClient
import com.sona.music.data.OfflineContentRepository
import com.sona.music.data.PlaybackQueueRepository
import com.sona.music.data.SessionRepository
import com.sona.music.data.SettingsRepository

class SonaApplication : Application() {
    val settingsRepository by lazy { SettingsRepository(this) }
    val sessionRepository by lazy { SessionRepository(this) }
    val playbackQueueRepository by lazy { PlaybackQueueRepository(this) }
    val offlineContentRepository by lazy { OfflineContentRepository(this) }
    val kugouDirectClient by lazy { KugouDirectClient(sessionRepository) }
    val personalRadio by lazy { PersonalRadio(kugouDirectClient::personalRadio,
        { sessionRepository.session()?.userId }, sessionRepository::radioMode, sessionRepository::saveRadioMode) }
    val kugouGateway by lazy {
        BuildConfig.KUGOU_GATEWAY_URL.takeIf(String::isNotBlank)?.let { baseUrl ->
            EchoCompatibleKugouGateway(
                baseUrl = baseUrl,
                session = sessionRepository::session,
                device = sessionRepository::device,
            )
        }
    }

    override fun onCreate() {
        super.onCreate()
        AudioCacheStorage.migrateLegacy(this)
        offlineContentRepository // Migrate the old cacheDir snapshot before disposable-cache trimming.
        CacheMaintenance.trimToLimit(this, settingsRepository.settings.value.cacheLimitMb)
    }
}
