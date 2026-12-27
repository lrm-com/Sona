// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 lrm-com

package com.sona.music.data

import com.sona.music.model.SongArtist
import org.json.JSONArray
import org.json.JSONObject

/** EchoMusic mappers: author arrays may be flat or wrapped in authors[].base. */
internal object SongArtists {
    fun read(record: JSONObject): List<SongArtist> {
        val sources = listOfNotNull(record, record.optJSONObject("audio_info"), record.optJSONObject("base"), record.optJSONObject("extra"))
        for (source in sources) {
            for (key in listOf("artists", "authors", "singers", "Singers", "SingerInfo", "singerinfo")) {
                val array = source.optJSONArray(key) ?: continue
                val artists = (0 until array.length()).mapNotNull { index ->
                    val raw = array.optJSONObject(index) ?: return@mapNotNull null
                    val base = raw.optJSONObject("base") ?: raw
                    val name = text(base, "author_name", "AuthorName", "singername", "name", "singer")
                    val id = number(base, "author_id", "AuthorId", "singerid", "singer_id", "id")
                        .takeIf { it > 0 } ?: number(raw, "author_id", "id")
                    if (name.isBlank()) null else SongArtist(id, name, text(base, "avatar", "Avatar", "sizable_avatar", "singer_img", "imgurl", "pic", "artworkUrl").ifBlank {
                        text(raw, "avatar", "Avatar", "sizable_avatar", "singer_img", "imgurl", "pic", "artworkUrl")
                    }.takeIf { it.isNotBlank() })
                }.distinctBy { it.id to it.name }
                if (artists.isNotEmpty()) return artists
            }
        }
        for (source in sources) {
            val id = number(source, "author_id", "AuthorId", "singer_id", "singerid")
            val name = text(source, "author_name", "AuthorName", "SingerName", "singername", "singer")
            if (id > 0 && name.isNotBlank()) return listOf(SongArtist(id, name, text(source, "avatar", "Avatar", "sizable_avatar", "singer_img", "imgurl", "pic", "artworkUrl").takeIf { it.isNotBlank() }))
        }
        return emptyList()
    }

    fun write(artists: List<SongArtist>): JSONArray = JSONArray().apply {
        artists.forEach { artist ->
            put(JSONObject().put("id", artist.id).put("name", artist.name).put("artworkUrl", artist.artworkUrl.orEmpty()))
        }
    }

    private fun text(record: JSONObject, vararg keys: String): String = keys.asSequence()
        .map { record.optString(it).trim() }.firstOrNull { it.isNotBlank() && it != "null" }.orEmpty()

    private fun number(record: JSONObject, vararg keys: String): Long = keys.asSequence()
        .map { record.optLong(it, 0L) }.firstOrNull { it > 0 } ?: 0L
}
