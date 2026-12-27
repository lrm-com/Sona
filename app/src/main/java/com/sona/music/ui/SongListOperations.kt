// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 lrm-com

package com.sona.music.ui

import com.sona.music.data.PlaybackMode
import com.sona.music.model.Song
import com.sona.music.ui.state.PlaylistSort
import com.sona.music.ui.state.SortDirection
import kotlin.random.Random

internal fun sanitizeSongMetadata(song: Song): Song {
    fun clean(value: String): String {
        val extensions = listOf(".mp3", ".flac", ".wav", ".aac", ".m4a", ".ape")
        return extensions.fold(value.trim()) { current, extension ->
            if (current.endsWith(extension, ignoreCase = true)) current.dropLast(extension.length) else current
        }.trim()
    }
    val cleanTitle = clean(song.title)
    val parsed = listOf(" - ", "-").firstNotNullOfOrNull { marker ->
        cleanTitle.split(marker, limit = 2).takeIf { it.size == 2 && it[0].isNotBlank() && it[1].isNotBlank() }
    }
    val artist = when {
        song.artist != "Unknown artist" && song.artist.isNotBlank() -> clean(song.artist)
        parsed != null -> clean(parsed[0])
        else -> song.artist
    }
    val title = parsed?.let { clean(it[1]) } ?: cleanTitle
    return song.copy(title = title, artist = artist)
}

internal fun PlaybackMode.next(): PlaybackMode = when (this) {
    PlaybackMode.SEQUENCE -> PlaybackMode.LIST_LOOP
    PlaybackMode.LIST_LOOP -> PlaybackMode.SINGLE_LOOP
    PlaybackMode.SINGLE_LOOP -> PlaybackMode.SHUFFLE
    PlaybackMode.SHUFFLE -> PlaybackMode.SEQUENCE
}

internal fun randomQueueIndex(size: Int, currentIndex: Int): Int {
    if (size <= 1) return 0
    var next = Random.nextInt(size)
    if (next == currentIndex) next = (next + 1).mod(size)
    return next
}

internal val PlaylistSort.label: String
    get() = when (this) {
        PlaylistSort.ADDED_DATE -> "添加时间"
        PlaylistSort.NAME -> "名称"
        PlaylistSort.ARTIST -> "艺术家"
        PlaylistSort.ALBUM -> "专辑"
        PlaylistSort.DURATION -> "时长"
    }

internal fun PlaylistSort.labelFor(direction: SortDirection): String =
    "$label - ${if (direction == SortDirection.DESC) "倒序" else "正序"}"

internal fun parseDurationForSort(value: String): Long {
    val parts = value.split(':').map { it.toLongOrNull() ?: return 0L }
    if (parts.any { it < 0 } || parts.drop(1).any { it >= 60 }) return 0L
    return when (parts.size) {
        2 -> parts[0] * 60 + parts[1]
        3 -> parts[0] * 3600 + parts[1] * 60 + parts[2]
        else -> 0L
    }
}

internal fun sortSongs(songs: List<Song>, sort: PlaylistSort, direction: SortDirection): List<Song> {
    val ascending = when (sort) {
        PlaylistSort.ADDED_DATE -> if (songs.none { it.addedAt > 0 }) songs.asReversed() else songs.sortedBy { it.addedAt }
        PlaylistSort.NAME -> songs.sortedBy { it.title.lowercase() }
        PlaylistSort.ARTIST -> songs.sortedBy { it.artist.lowercase() }
        PlaylistSort.ALBUM -> songs.sortedBy { it.album.lowercase() }
        PlaylistSort.DURATION -> songs.sortedBy { parseDurationForSort(it.duration) }
    }
    return if (direction == SortDirection.ASC) ascending else ascending.asReversed()
}

/** 详情页列表内搜索：匹配标题 / 歌手 / 专辑。 */
internal fun filterByQuery(songs: List<Song>, query: String): List<Song> {
    val clean = query.trim()
    if (clean.isEmpty()) return songs
    return songs.filter { song ->
        song.title.contains(clean, true) ||
            song.artist.contains(clean, true) ||
            song.album.contains(clean, true)
    }
}

internal fun splitArtistNames(value: String): List<String> =
    value
        .split(" / ", "/", "、", "，", ",", "&", " feat. ", " ft. ")
        .map { it.trim() }
        .filter { it.isNotBlank() }
        .distinct()
        .ifEmpty { listOf(value.ifBlank { "未知歌手" }) }

