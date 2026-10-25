package com.sona.music

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.sona.music.ui.SonaApp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val app = application as SonaApplication
        val settings = app.settingsRepository
        setContent {
            SonaApp(
                settingsRepository = settings,
                sessionRepository = app.sessionRepository,
                kugouClient = app.kugouDirectClient,
                playbackQueueRepository = app.playbackQueueRepository,
                offlineContentRepository = app.offlineContentRepository,
                radio = app.personalRadio,
            )
        }
    }
}
