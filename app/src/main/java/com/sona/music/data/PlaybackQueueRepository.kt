// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 lrm-com

package com.sona.music.data

import android.content.Context
import com.sona.music.model.Song
import org.json.JSONArray
import org.json.JSONObject

data class PlaybackQueueSnapshot(
    val songs: List<Song>,
    val currentSongId: String?,
)

/** Stores only the queue shape; signed CDN URLs are intentionally not persisted. */
class PlaybackQueueRepository(context: Context) {
    private val preferences = context.getSharedPreferences("sona_playback_queue", Context.MODE_PRIVATE)

    fun load(): PlaybackQueueSnapshot {
        val raw = preferences.getString("songs", null).orEmpty()
        if (raw.isBlank()) return PlaybackQueueSnapshot(emptyList(), null)
        val songs = runCatching {
            val array = JSONArray(raw)
            buildList {
                repeat(array.length()) { index ->
                    val item = array.optJSONObject(index) ?: return@repeat
                    val id = item.optString("id").takeIf(String::isNotBlank) ?: return@repeat
                    add(
                        Song(
                            id = id,
                            title = item.optString("title"),
                            artist = item.optString("artist"),
                            album = item.optString("album"),
                            duration = item.optString("duration"),
                            accent = item.optLong("accent"),
                            hash = item.optString("hash"),
                            qualityHashes = item.optJSONObject("qualityHashes")?.let { qualities ->
                                qualities.keys().asSequence().associateWith(qualities::optString).filterValues(String::isNotBlank)
                            }.orEmpty(),
                            artistId = item.optLong("artistId"),
                            artists = SongArtists.read(item),
                            albumId = item.optLong("albumId"),
                            albumArtist = item.optString("albumArtist"),
                            releaseDate = item.optString("releaseDate"),
                            genre = item.optString("genre"),
                            trackNumber = item.optString("trackNumber"),
                            albumDescription = item.optString("albumDescription"),
                            mixSongId = item.optLong("mixSongId"),
                            artworkUrl = item.optString("artworkUrl").takeIf(String::isNotBlank),
                            addedAt = item.optLong("addedAt"),
                        ),
                    )
                }
            }
        }.getOrDefault(emptyList())
        return PlaybackQueueSnapshot(
            songs = songs,
            currentSongId = preferences.getString("current_song_id", null),
        )
    }

    fun save(songs: List<Song>, currentSongId: String?) {
        if (songs.isEmpty()) {
            clear()
            return
        }
        val array = JSONArray()
        songs.forEach { song ->
            array.put(
                JSONObject()
                    .put("id", song.id)
                    .put("title", song.title)
                    .put("artist", song.artist)
                    .put("album", song.album)
                    .put("duration", song.duration)
                    .put("accent", song.accent)
                    .put("hash", song.hash)
                    .put("qualityHashes", JSONObject(song.qualityHashes))
                    .put("artists", SongArtists.write(song.artists))
                    .put("artistId", song.artistId)
                    .put("albumId", song.albumId)
                    .put("albumArtist", song.albumArtist)
                    .put("releaseDate", song.releaseDate)
                    .put("genre", song.genre)
                    .put("trackNumber", song.trackNumber)
                    .put("albumDescription", song.albumDescription)
                    .put("mixSongId", song.mixSongId)
                    .put("artworkUrl", song.artworkUrl.orEmpty())
                    .put("addedAt", song.addedAt),
            )
        }
        preferences.edit()
            .putString("songs", array.toString())
            .putString("current_song_id", currentSongId)
            .apply()
    }

    fun clear() = preferences.edit().clear().apply()
}
