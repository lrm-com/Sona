package com.sona.music

import android.app.Application
import com.sona.music.data.CacheMaintenance
import com.sona.music.data.DailyVipCoordinator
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
    val kugouGateway by lazy {
        BuildConfig.KUGOU_GATEWAY_URL.takeIf(String::isNotBlank)?.let { baseUrl ->
            EchoCompatibleKugouGateway(
                baseUrl = baseUrl,
                session = sessionRepository::session,
                device = sessionRepository::device,
            )
        }
    }
    val dailyVipCoordinator by lazy {
        kugouGateway?.let { gateway ->
            DailyVipCoordinator(
                settingsRepository = settingsRepository,
                gateway = gateway,
                session = sessionRepository::session,
            )
        }
    }

    override fun onCreate() {
        super.onCreate()
        CacheMaintenance.trimToLimit(this, settingsRepository.settings.value.cacheLimitMb)
    }
}
