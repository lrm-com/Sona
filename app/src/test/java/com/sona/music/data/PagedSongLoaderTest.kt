// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 lrm-com

package com.sona.music.data

import com.sona.music.model.Song
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PagedSongLoaderTest {
    private fun song(id: Int) = Song(id.toString(), "歌曲$id", "歌手", "专辑", "03:00", 0)

    @Test
    fun loadsEveryPageAndDeduplicates() = runBlocking {
        var snapshot = emptyList<Song>()
        val loader = PagedSongLoader(
            fetchPage = { page, _ ->
                when (page) {
                    1 -> KugouDirectClient.SongPage(listOf(song(1), song(2)), true)
                    2 -> KugouDirectClient.SongPage(listOf(song(2), song(3)), true)
                    else -> KugouDirectClient.SongPage(listOf(song(4)), false)
                }
            },
            onPageLoaded = { songs, _, _ -> snapshot = songs },
        )
        loader.run()
        assertTrue(loader.completed)
        assertEquals(listOf("1", "2", "3", "4"), snapshot.map { it.id })
    }

    @Test
    fun repeatedPageWithMoreFlagIsNotReportedAsComplete() = runBlocking {
        val loader = PagedSongLoader(
            fetchPage = { _, _ -> KugouDirectClient.SongPage(listOf(song(1)), true) },
            onPageLoaded = { _, _, _ -> },
        )
        loader.run()
        assertFalse(loader.completed)
        assertEquals(1, loader.loadedCount)
    }

    @Test
    fun safetyCapDoesNotSilentlyDeclareCompletion() = runBlocking {
        val loader = PagedSongLoader(
            fetchPage = { page, _ -> KugouDirectClient.SongPage(listOf(song(page)), true) },
            maxPages = 2,
            onPageLoaded = { _, _, _ -> },
        )
        loader.run()
        assertFalse(loader.completed)
        assertTrue(loader.lastError != null)
    }

    @Test
    fun cancellationPropagatesWithoutPublishingCompletion() = runBlocking {
        var done = false
        val loader = PagedSongLoader(
            fetchPage = { _, _ -> throw CancellationException("navigation") },
            onPageLoaded = { _, phase, _ -> if (phase == PagedSongLoader.Phase.DONE) done = true },
        )
        try {
            loader.run()
            error("Cancellation should propagate")
        } catch (_: CancellationException) {
            assertFalse(done)
            assertFalse(loader.completed)
        }
    }
}
