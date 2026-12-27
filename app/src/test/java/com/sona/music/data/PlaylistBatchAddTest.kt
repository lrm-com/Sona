// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 lrm-com

package com.sona.music.data

import com.sona.music.model.Playlist
import com.sona.music.model.PlaylistKind
import com.sona.music.model.Song
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Test

class PlaylistBatchAddTest {
    private fun song(index: Int) = Song("row-$index", "长标题，包含|分隔符 $index", "艺人", "专辑", "3:00", 0,
        hash = "hash-$index", mixSongId = index.toLong() + 1)

    @Test fun batchesUseEncodedPayloadBudgetWithoutDroppingOrRenamingUnicodeTitles() {
        val input = List(100, ::song)
        val batches = playlistBatches(input, 500)
        assertTrue(batches.size > 1)
        assertEquals(input, batches.flatten())
        assertTrue(batches.all { it.isNotEmpty() })
        assertEquals(listOf(input.first()), playlistBatches(listOf(input.first()), 1).flatten())
    }

    @Test fun onlyAccountOwnedAndDefaultPlaylistsAreWritable() {
        val p = Playlist("1", "目标", "", 0, PlaylistKind.CREATED, 0, listId = "1", accountUserId = 7)
        assertTrue(canAddToPlaylist(p, 7))
        assertTrue(canAddToPlaylist(p.copy(kind = PlaylistKind.LIKED), 7))
        assertFalse(canAddToPlaylist(p.copy(accountUserId = 0), 7))
        assertFalse(canAddToPlaylist(p.copy(kind = PlaylistKind.COLLECTED), 7))
        assertFalse(canAddToPlaylist(p, 8))
        assertFalse(canAddToPlaylist(p.copy(source = 2), 7))
    }

    @Test fun duplicateDetectionUsesSongIdentityNotJustSourceRowId() = runTest {
        val input = listOf(song(1), song(1).copy(id = "other-row"), song(2))
        var sent = emptyList<Song>()
        val result = runPlaylistBatch(input, listOf(song(2).copy(id = "other-source")), { true },
            { sent = it; true }, {})
        assertEquals(listOf(song(1)), sent)
        assertEquals(1, result.added.size)
        assertEquals(2, result.existing.size)
        assertTrue(result.retry.isEmpty())
    }

    @Test fun softCancelKeepsConfirmedInflightSuccessAndLeavesUnsentItemsRetryable() = runTest {
        val input = List(90) { song(it).copy(title = "长标题".repeat(35) + it) }
        var continueWork = true
        var calls = 0
        val result = runPlaylistBatch(input, emptyList(), { continueWork }, { calls++; continueWork = false; true }, {})
        assertEquals(1, calls)
        assertTrue(result.added.isNotEmpty())
        assertTrue(result.unprocessed.isNotEmpty())
        assertEquals(input.size, result.total)
        assertTrue(result.failed.isEmpty())
        assertEquals(result.unprocessed, result.retry)
    }

    @Test fun missingIdentifiersAndFailedRequestsAreNotReportedAsSuccess() = runTest {
        val input = listOf(song(0).copy(hash = "", mixSongId = 0), song(1))
        val result = runPlaylistBatch(input, emptyList(), { true }, { error("server rejected") }, {})
        assertTrue(result.added.isEmpty())
        assertEquals(2, result.failed.size)
        assertNotNull(result.error)
    }
}
