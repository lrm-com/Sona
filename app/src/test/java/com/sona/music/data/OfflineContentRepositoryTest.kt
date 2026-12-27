// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 lrm-com

package com.sona.music.data

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.sona.music.model.Playlist
import com.sona.music.model.PlaylistKind
import com.sona.music.model.Song
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [30, 31])
class OfflineContentRepositoryTest {
    private val context: Context get() = ApplicationProvider.getApplicationContext()

    @Before fun clearStores() {
        File(context.cacheDir, "sona_content").deleteRecursively()
        File(context.noBackupFilesDir, "sona_content").deleteRecursively()
        File(context.cacheDir, AudioCacheStorage.DIRECTORY_NAME).deleteRecursively()
        AudioCacheStorage.directory(context).deleteRecursively()
    }

    @Test fun playlistSnapshotSurvivesRepositoryRecreationOutsideDisposableCacheDir() {
        val repository = OfflineContentRepository(context)
        val playlist = Playlist("list-1", "Saved", "", 1, PlaylistKind.CREATED, 0L)
        val song = Song("song-1", "A song", "An artist", "An album", "3:00", 0L)

        repository.savePlaylistSongs(7L, playlist, listOf(song))

        assertFalse(File(context.cacheDir, "sona_content").exists())
        assertTrue(File(context.noBackupFilesDir, "sona_content").walkTopDown().any(File::isFile))
        assertEquals(listOf(song), OfflineContentRepository(context).loadPlaylistSongs(7L, playlist))
    }

    @Test fun homeAndSearchSnapshotsPreserveSongPropertiesAcrossRepositoryRecreation() {
        val repository = OfflineContentRepository(context)
        val song = Song("song-2", "A song", "An artist", "An album", "3:00", 0L,
            releaseDate = "2025-06-01", genre = "Jazz", trackNumber = "04")
        val playlist = Playlist("list-2", "Saved", "", 1, PlaylistKind.CREATED, 0L)
        repository.saveHomeFeed(listOf(song), listOf(playlist), usedFallback = true)
        repository.saveSearchContent("SONGS:hello", listOf(song), emptyList())

        val restored = OfflineContentRepository(context)
        assertEquals(listOf(song), restored.loadHomeFeed()?.songs)
        assertEquals(listOf(playlist), restored.loadHomeFeed()?.playlists)
        assertTrue(restored.loadHomeFeed()?.usedFallback == true)
        assertEquals("Jazz", restored.loadSearchContent("SONGS:hello")?.songs?.single()?.genre)
        assertEquals("04", restored.loadSearchContent("SONGS:hello")?.songs?.single()?.trackNumber)
    }

    @Test fun legacyAudioCacheIsMovedAsAnIntactIndexAndSpanDirectory() {
        val legacy = File(context.cacheDir, AudioCacheStorage.DIRECTORY_NAME).apply { mkdirs() }
        File(legacy, "cached_content_index.exi").writeText("index")
        File(legacy, "span.v3.exo").writeText("span")

        AudioCacheStorage.migrateLegacy(context)

        val durable = AudioCacheStorage.directory(context)
        assertEquals("index", File(durable, "cached_content_index.exi").readText())
        assertEquals("span", File(durable, "span.v3.exo").readText())
        assertFalse(legacy.exists())
    }
}
