// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 lrm-com

package com.sona.music.data

import com.sona.music.model.Song
import com.sona.music.model.SongArtist
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Test

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class ArtistMetadataTest {
    private val song = Song("home", "track", "艺人", "album", "3:00", 0, artistId = 9)

    @Test fun knownHomeArtistIdWithoutPhotoIsCompletedWithoutBlockingOrReplacingAlbumArt() = runTest {
        var identities = 0
        val complete = completeArtistPortraits(song.copy(artworkUrl = "album.jpg"),
            { identities++; it }, { id -> assertEquals(9L, id); KugouArtistDetail(artworkUrl = "person.jpg") })
        assertEquals(0, identities)
        assertEquals(listOf(SongArtist(9, "艺人", "person.jpg")), complete)
        assertEquals("album.jpg", song.copy(artworkUrl = "album.jpg").artworkUrl)
    }

    @Test fun structuredNamesAndMultiArtistPartialFailureKeepTheirIdentities() = runTest {
        val input = song.copy(artist = "AC/DC, 第二位", artists = listOf(SongArtist(1, "AC/DC"), SongArtist(2, "第二位")))
        assertEquals(2, songArtistIdentities(input).size)
        val output = completeArtistPortraits(input, { error("already identified") }, {
            if (it == 2L) error("offline") else KugouArtistDetail(artworkUrl = "one.jpg")
        })
        assertEquals("one.jpg", output[0].artworkUrl)
        assertEquals(input.artists[1], output[1])
    }

    @Test fun simultaneousConsumersShareLookupAndEmptySuccessExpires() = runTest {
        var time = 0L
        var calls = 0
        val gate = CompletableDeferred<Unit>()
        val cache = ArtistMetadataCache({ calls++; gate.await(); null }, { time }, backgroundScope)
        val a = async { cache.get(9) }; val b = async { cache.get(9) }
        runCurrent()
        assertEquals(1, calls)
        gate.complete(Unit)
        assertNull(a.await()); assertNull(b.await())
        assertNull(cache.get(9)); assertEquals(1, calls)
        time = 16 * 60_000L
        assertNull(cache.get(9)); assertEquals(2, calls)
        cache.invalidate(9)
        assertNull(cache.get(9)); assertEquals(3, calls)
    }
    @Test fun sameNameCollaboratorsRemainDifferentPeople() = runTest {
        val input = song.copy(artists = listOf(SongArtist(1, "同名"), SongArtist(2, "同名")))
        val output = completeArtistPortraits(input, { error("already identified") }, {
            KugouArtistDetail(artworkUrl = "person-$it.jpg")
        })
        assertEquals(listOf(1L, 2L), output.map { it.id })
        assertEquals(listOf("person-1.jpg", "person-2.jpg"), output.map { it.artworkUrl })
    }

}
