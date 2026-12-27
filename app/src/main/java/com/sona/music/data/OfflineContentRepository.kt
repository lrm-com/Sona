// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 lrm-com

package com.sona.music.data

import android.content.Context
import com.sona.music.model.Playlist
import com.sona.music.model.PlaylistKind
import com.sona.music.model.Song
import java.io.File
import java.security.MessageDigest
import org.json.JSONArray
import org.json.JSONObject

data class CachedUserLibrary(
    val playlists: List<Playlist>,
    val historySongs: List<Song>,
)

data class CachedHomeFeed(val songs: List<Song>, val playlists: List<Playlist>, val usedFallback: Boolean)
data class CachedSearchContent(val songs: List<Song>, val playlists: List<Playlist>)

class OfflineContentRepository(context: Context) {
    private val appContext = context.applicationContext
    private val directory = File(appContext.noBackupFilesDir, "sona_content")

    @Volatile private var migrationChecked = false

    private fun migrateLegacyIfNeeded() {
        if (migrationChecked) return
        synchronized(this) {
            if (migrationChecked) return
            val legacy = File(appContext.cacheDir, "sona_content")
            if (legacy.exists() && !directory.exists()) {
                directory.parentFile?.mkdirs()
                if (!legacy.renameTo(directory)) {
                    runCatching {
                        legacy.copyRecursively(directory, overwrite = false)
                        legacy.deleteRecursively()
                    }.onFailure { directory.deleteRecursively() }
                }
            }
            migrationChecked = true
        }
    }

    fun loadUserLibrary(userId: Long): CachedUserLibrary? =
        readObject(fileFor("library", userId.toString()))?.let { root ->
            CachedUserLibrary(
                playlists = root.optJSONArray("playlists").toPlaylists().map { it.copy(accountUserId = userId) },
                historySongs = root.optJSONArray("historySongs").toSongs(),
            )
        }

    fun saveUserLibrary(userId: Long, playlists: List<Playlist>, historySongs: List<Song>) {
        writeObject(
            fileFor("library", userId.toString()),
            JSONObject()
                .put("playlists", playlists.toJsonArray(::playlistToJson))
                .put("historySongs", historySongs.toJsonArray(::songToJson)),
        )
    }

    fun loadHomeFeed(): CachedHomeFeed? = readObject(fileFor("home", "feed"))?.let { root ->
        CachedHomeFeed(
            songs = root.optJSONArray("songs").toSongs(),
            playlists = root.optJSONArray("playlists").toPlaylists(),
            usedFallback = root.optBoolean("usedFallback"),
        )
    }

    fun saveHomeFeed(songs: List<Song>, playlists: List<Playlist>, usedFallback: Boolean) {
        writeObject(fileFor("home", "feed"), JSONObject()
            .put("songs", songs.toJsonArray(::songToJson))
            .put("playlists", playlists.toJsonArray(::playlistToJson))
            .put("usedFallback", usedFallback))
    }

    fun loadPageSongs(identity: String): List<Song>? =
        readObject(fileFor("page_songs", identity))?.optJSONArray("songs").toSongs()

    fun savePageSongs(identity: String, songs: List<Song>) {
        writeObject(fileFor("page_songs", identity), JSONObject().put("songs", songs.toJsonArray(::songToJson)))
    }

    fun loadSearchContent(identity: String): CachedSearchContent? = readObject(fileFor("search", identity))?.let { root ->
        CachedSearchContent(root.optJSONArray("songs").toSongs(), root.optJSONArray("playlists").toPlaylists())
    }

    fun saveSearchContent(identity: String, songs: List<Song>, playlists: List<Playlist>) {
        writeObject(fileFor("search", identity), JSONObject()
            .put("songs", songs.toJsonArray(::songToJson))
            .put("playlists", playlists.toJsonArray(::playlistToJson)))
    }

    fun loadPlaylistSongs(userId: Long?, playlist: Playlist): List<Song>? =
        readObject(fileFor("playlist", playlistCacheIdentity(userId, playlist)))
            ?.optJSONArray("songs")
            .toSongs()

    fun savePlaylistSongs(userId: Long?, playlist: Playlist, songs: List<Song>) {
        writeObject(
            fileFor("playlist", playlistCacheIdentity(userId, playlist)),
            JSONObject().put("songs", songs.toJsonArray(::songToJson)),
        )
    }

    private fun fileFor(type: String, identity: String): File =
        File(directory, "${type}_${sha256(identity)}.json")

    private fun readObject(file: File): JSONObject? = runCatching {
        migrateLegacyIfNeeded()
        if (!file.isFile) return null
        JSONObject(file.readText(Charsets.UTF_8))
    }.getOrNull()

    private fun writeObject(file: File, value: JSONObject) {
        runCatching {
            migrateLegacyIfNeeded()
            directory.mkdirs()
            val temporary = File(file.parentFile, "${file.name}.tmp")
            temporary.writeText(value.toString(), Charsets.UTF_8)
            if (file.exists()) file.delete()
            if (!temporary.renameTo(file)) {
                file.writeText(value.toString(), Charsets.UTF_8)
                temporary.delete()
            }
        }
    }

    private fun playlistCacheIdentity(userId: Long?, playlist: Playlist): String = buildString {
        append(userId ?: 0L)
        append(':').append(playlist.id)
        append(':').append(playlist.listId)
        append(':').append(playlist.globalCollectionId)
    }

    private fun sha256(value: String): String = MessageDigest.getInstance("SHA-256")
        .digest(value.toByteArray(Charsets.UTF_8))
        .joinToString("") { byte -> "%02x".format(byte) }

    private fun songToJson(song: Song): JSONObject = JSONObject()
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
        .put("addedAt", song.addedAt)

    private fun songFromJson(item: JSONObject): Song? {
        val id = item.optString("id").takeIf(String::isNotBlank) ?: return null
        return Song(
            id = id,
            title = item.optString("title"),
            artist = item.optString("artist"),
            album = item.optString("album"),
            duration = item.optString("duration"),
            accent = item.optLong("accent"),
            hash = item.optString("hash"),
            qualityHashes = item.optJSONObject("qualityHashes")?.let { qualities ->
                qualities.keys().asSequence()
                    .associateWith(qualities::optString)
                    .filterValues(String::isNotBlank)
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
        )
    }

    private fun playlistToJson(playlist: Playlist): JSONObject = JSONObject()
        .put("id", playlist.id)
        .put("title", playlist.title)
        .put("subtitle", playlist.subtitle)
        .put("songCount", playlist.songCount)
        .put("kind", playlist.kind.name)
        .put("accent", playlist.accent)
        .put("artworkUrl", playlist.artworkUrl.orEmpty())
        .put("description", playlist.description)
        .put("createdAt", playlist.createdAt)
        .put("updatedAt", playlist.updatedAt)
        .put("createdDate", playlist.createdDate)
        .put("updatedDate", playlist.updatedDate)
        .put("creatorName", playlist.creatorName)
        .put("tags", JSONArray(playlist.tags))
        .put("playCount", playlist.playCount)
        .put("collectCount", playlist.collectCount)
        .put("listId", playlist.listId)
        .put("globalCollectionId", playlist.globalCollectionId)
        .put("listCreateGid", playlist.listCreateGid)
        .put("listCreateUserId", playlist.listCreateUserId)
        .put("listCreateListId", playlist.listCreateListId)
        .put("source", playlist.source)
        .put("accountUserId", playlist.accountUserId)

    private fun playlistFromJson(item: JSONObject): Playlist? {
        val id = item.optString("id").takeIf(String::isNotBlank) ?: return null
        return Playlist(
            id = id,
            title = item.optString("title"),
            subtitle = item.optString("subtitle"),
            songCount = item.optInt("songCount"),
            kind = runCatching { PlaylistKind.valueOf(item.optString("kind")) }
                .getOrDefault(PlaylistKind.CREATED),
            accent = item.optLong("accent"),
            artworkUrl = item.optString("artworkUrl").takeIf(String::isNotBlank),
            description = item.optString("description"),
            createdAt = item.optLong("createdAt"),
            updatedAt = item.optLong("updatedAt"),
            createdDate = item.optString("createdDate"),
            updatedDate = item.optString("updatedDate"),
            creatorName = item.optString("creatorName"),
            tags = item.optJSONArray("tags").toStrings(),
            playCount = item.optLong("playCount"),
            collectCount = item.optLong("collectCount"),
            listId = item.optString("listId"),
            globalCollectionId = item.optString("globalCollectionId"),
            listCreateGid = item.optString("listCreateGid"),
            listCreateUserId = item.optLong("listCreateUserId"),
            listCreateListId = item.optLong("listCreateListId"),
            source = item.optInt("source", 1),
            accountUserId = item.optLong("accountUserId"),
        )
    }

    private fun JSONArray?.toSongs(): List<Song> = buildList {
        val array = this@toSongs ?: return@buildList
        repeat(array.length()) { index -> array.optJSONObject(index)?.let(::songFromJson)?.let(::add) }
    }

    private fun JSONArray?.toPlaylists(): List<Playlist> = buildList {
        val array = this@toPlaylists ?: return@buildList
        repeat(array.length()) { index -> array.optJSONObject(index)?.let(::playlistFromJson)?.let(::add) }
    }

    private fun JSONArray?.toStrings(): List<String> = buildList {
        val array = this@toStrings ?: return@buildList
        repeat(array.length()) { index -> array.optString(index).takeIf(String::isNotBlank)?.let(::add) }
    }

    private fun <T> List<T>.toJsonArray(mapper: (T) -> JSONObject): JSONArray =
        JSONArray().also { array -> forEach { array.put(mapper(it)) } }
}
