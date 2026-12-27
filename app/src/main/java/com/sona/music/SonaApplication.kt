// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 lrm-com

package com.sona.music

import android.app.Application
import android.os.SystemClock
import android.util.Log
import com.sona.music.data.PersonalRadio
import com.sona.music.data.CacheMaintenance
import com.sona.music.data.AudioCacheStorage
import com.sona.music.data.EchoCompatibleKugouGateway
import com.sona.music.data.KugouDirectClient
import com.sona.music.data.OfflineContentRepository
import com.sona.music.data.PlaybackQueueRepository
import com.sona.music.data.SessionRepository
import com.sona.music.data.SettingsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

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
        val startedAt = SystemClock.elapsedRealtime()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            AudioCacheStorage.migrateLegacy(this@SonaApplication)
            offlineContentRepository // Force creation off the UI thread; legacy files migrate on first read/write.
            CacheMaintenance.trimToLimit(this@SonaApplication, settingsRepository.settings.value.cacheLimitMb)
            Log.i("SonaStartup", "cache migration and trim finished in ${SystemClock.elapsedRealtime() - startedAt}ms on IO")
        }
    }
}
