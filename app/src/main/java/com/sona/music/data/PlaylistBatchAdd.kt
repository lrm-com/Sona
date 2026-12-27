// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 lrm-com

package com.sona.music.data

import com.sona.music.model.Playlist
import com.sona.music.model.PlaylistKind
import com.sona.music.model.Song
import kotlinx.coroutines.CancellationException

internal fun songIdentity(song: Song): String = when {
    song.mixSongId > 0 -> "mix:${song.mixSongId}"
    song.hash.isNotBlank() -> "hash:${song.hash.lowercase()}"
    else -> "id:${song.id}"
}

internal fun sameSong(a: Song, b: Song): Boolean =
    (a.mixSongId > 0 && a.mixSongId == b.mixSongId) ||
        (a.hash.isNotBlank() && a.hash.equals(b.hash, true)) ||
        (a.mixSongId == 0L && b.mixSongId == 0L && a.hash.isBlank() && b.hash.isBlank() && a.id == b.id)

internal fun canAddToPlaylist(playlist: Playlist, userId: Long?): Boolean = userId != null &&
    playlist.accountUserId == userId && playlist.source == 1 && playlist.listId.toLongOrNull()?.let { it > 0 } == true &&
    (playlist.kind == PlaylistKind.LIKED || playlist.kind == PlaylistKind.CREATED)

/** EchoMusic's frontend uses a 4000 encoded-character batching budget, not a 100-song limit. */
internal fun playlistBatches(songs: List<Song>, budget: Int = 4000): List<List<Song>> {
    val result = mutableListOf<List<Song>>()
    var current = mutableListOf<Song>()
    var length = 0
    for (song in songs) {
        val payload = "${song.title}|${song.hash}|${song.albumId}|${song.mixSongId}"
        val size = payload.toByteArray(Charsets.UTF_8).fold(0) { total, byte ->
            val char = (byte.toInt() and 0xff).toChar()
            total + if (char in 'a'..'z' || char in 'A'..'Z' || char in '0'..'9' || char in "-_.!~*'()") 1 else 3
        }
        if (current.isNotEmpty() && length + 1 + size > budget) {
            result += current.toList(); current = mutableListOf(); length = 0
        }
        length += size + if (current.isEmpty()) 0 else 1
        current += song
    }
    if (current.isNotEmpty()) result += current.toList()
    return result
}

internal data class BatchAddReport(
    val added: List<Song> = emptyList(),
    val existing: List<Song> = emptyList(),
    val failed: List<Song> = emptyList(),
    val unprocessed: List<Song> = emptyList(),
    val error: String? = null,
) {
    val done get() = added.size + existing.size + failed.size
    val total get() = done + unprocessed.size
    val retry get() = failed + unprocessed
    val summary get() = "已提交 ${added.size} · 已存在 ${existing.size} · 失败 ${failed.size} · 未处理 ${unprocessed.size}"
}

internal suspend fun runPlaylistBatch(
    songs: List<Song>,
    existing: List<Song>,
    canContinue: () -> Boolean,
    send: suspend (List<Song>) -> Boolean,
    publish: (BatchAddReport) -> Unit,
): BatchAddReport {
    val unique = mutableListOf<Song>()
    val duplicates = mutableListOf<Song>()
    val invalid = mutableListOf<Song>()
    for (song in songs) {
        when {
            existing.any { sameSong(it, song) } || unique.any { sameSong(it, song) } -> duplicates += song
            song.hash.isBlank() && song.mixSongId <= 0 -> invalid += song
            else -> unique += song
        }
    }
    var report = BatchAddReport(existing = duplicates, failed = invalid, unprocessed = unique,
        error = if (invalid.isEmpty()) null else "部分歌曲缺少酷狗标识，未提交")
    publish(report)
    for (batch in playlistBatches(unique)) {
        if (!canContinue()) break
        var message: String? = null
        val accepted = try { send(batch) } catch (error: Exception) {
            if (error is CancellationException) throw error
            message = error.message ?: "提交失败"
            false
        }
        // A soft cancel never turns an acknowledged in-flight write into an unprocessed one.
        report = report.copy(
            added = if (accepted) report.added + batch else report.added,
            failed = if (accepted) report.failed else report.failed + batch,
            unprocessed = report.unprocessed.drop(batch.size),
            error = message ?: report.error,
        )
        publish(report)
    }
    return report
}
