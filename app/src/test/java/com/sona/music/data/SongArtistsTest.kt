// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 lrm-com

package com.sona.music.data

import com.sona.music.model.SongArtist
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SongArtistsTest {
    @Test
    fun readsNestedAuthorsWithoutLosingTheirIdentity() {
        val record = JSONObject("""{"authors":[
            {"base":{"author_id":6743,"author_name":"王菲","avatar":"https://img/{size}/artist.jpg"}},
            {"base":{"author_id":123,"author_name":"歌手乙"}}
        ]}""")
        assertEquals(listOf(6743L, 123L), SongArtists.read(record).map { it.id })
        assertEquals(listOf("王菲", "歌手乙"), SongArtists.read(record).map { it.name })
        assertEquals("https://img/{size}/artist.jpg", SongArtists.read(record).first().artworkUrl)
    }

    @Test
    fun handlesFlatAndAudioInfoShapes() {
        val flat = JSONObject("""{"SingerInfo":[{"id":6743,"name":"王菲"}]}""")
        val nested = JSONObject("""{"audio_info":{"authors":[{"author_id":6743,"author_name":"王菲"}]}}""")
        val direct = JSONObject("""{"base":{"author_id":6743,"author_name":"王菲"}}""")
        assertEquals(listOf(SongArtist(6743, "王菲")), SongArtists.read(flat))
        assertEquals(SongArtists.read(flat), SongArtists.read(nested))
        assertEquals(SongArtists.read(flat), SongArtists.read(direct))
    }

    @Test
    fun preservesMissingIdsWithoutInventingOne() {
        val record = JSONObject("""{"authors":[{"base":{"author_name":"王菲"}}]}""")
        assertEquals(0L, SongArtists.read(record).single().id)
        assertTrue(SongArtists.read(JSONObject("""{"album_id":6743,"author_name":"王菲"}""")).isEmpty())
    }

    @Test
    fun artistsSurviveOfflineAndQueueSerialization() {
        val artists = listOf(SongArtist(6743, "王菲", "https://img/artist.jpg"), SongArtist(123, "歌手乙"))
        val record = JSONObject().put("artists", SongArtists.write(artists))
        assertEquals(artists, SongArtists.read(JSONObject(record.toString())))
        assertTrue(SongArtists.read(JSONObject("""{"artistId":6743}""")).isEmpty())
    }
    @Test
    fun readsPortraitFieldCaseUsedBySearchAndHomeMetadata() {
        val json = JSONObject("""{"Singers":[{"AuthorId":9,"AuthorName":"艺人","Avatar":"https://example/artist.jpg"}]}""")
        assertEquals("https://example/artist.jpg", SongArtists.read(json).single().artworkUrl)
    }

}
