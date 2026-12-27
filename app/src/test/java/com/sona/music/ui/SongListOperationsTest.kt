// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 lrm-com

package com.sona.music.ui

import com.sona.music.model.Song
import com.sona.music.ui.state.PlaylistSort
import com.sona.music.ui.state.SortDirection
import org.junit.Assert.assertEquals
import org.junit.Test

class SongListOperationsTest {
    private fun song(id: String, duration: String) = Song(id, id, "Artist", "Album", duration, 0)

    @Test fun durationSortDoesNotInterpretMalformedValuesAsValidTime() {
        val tracks = listOf(song("long", "1:02:03"), song("bad", "1:x:02"), song("short", "2:30"))
        assertEquals(listOf("bad", "short", "long"), sortSongs(tracks, PlaylistSort.DURATION, SortDirection.ASC).map { it.id })
    }

    @Test fun searchTrimsAndMatchesArtistOrAlbumIgnoringCase() {
        val tracks = listOf(song("first", "1:00"), song("second", "2:00").copy(artist = "Other", album = "Different"))
        assertEquals(listOf("first"), filterByQuery(tracks, " aRTist ").map { it.id })
        assertEquals(tracks, filterByQuery(tracks, "  "))
    }
}
