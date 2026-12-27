// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 lrm-com

package com.sona.music.model

data class SongArtist(val id: Long, val name: String, val artworkUrl: String? = null)

data class Song(
    val id: String,
    val title: String,
    val artist: String,
    val album: String,
    val duration: String,
    val accent: Long,
    val hash: String = "",
    val qualityHashes: Map<String, String> = emptyMap(),
    val artistId: Long = 0,
    val albumId: Long = 0,
    val albumArtist: String = "",
    val releaseDate: String = "",
    val genre: String = "",
    val trackNumber: String = "",
    val albumDescription: String = "",
    val mixSongId: Long = 0,
    val streamUrl: String? = null,
    val artworkUrl: String? = null,
    val addedAt: Long = 0,
    val artists: List<SongArtist> = emptyList(),
)

data class LyricLine(
    val timeMs: Long,
    val text: String,
    val translation: String? = null,
    val romanization: String? = null,
    val words: List<LyricWord> = emptyList(),
    val wordsEstimated: Boolean = false,
)

/**
 * 按正则隐藏歌词行（匹配主文本的行整行消失，翻译/罗马音随行隐藏）。
 * 空规则或无效正则 → 原样返回，界面把无效规则标注为“暂不过滤”。
 */
fun filterLyricLines(lines: List<LyricLine>, regex: String): List<LyricLine> {
    if (regex.isBlank() || lines.isEmpty()) return lines
    val filter = runCatching { Regex(regex) }.getOrNull() ?: return lines
    return lines.filterNot { filter.containsMatchIn(it.text) }
}

data class LyricWord(
    val text: String,
    val startOffsetMs: Long,
    val durationMs: Long,
)

enum class PlaylistKind { LIKED, CREATED, FAVORITE, COLLECTED }

data class Playlist(
    val id: String,
    val title: String,
    val subtitle: String,
    val songCount: Int,
    val kind: PlaylistKind,
    val accent: Long,
    val artworkUrl: String? = null,
    val description: String = "",
    val createdAt: Long = 0,
    val updatedAt: Long = 0,
    val createdDate: String = "",
    val updatedDate: String = "",
    val creatorName: String = "",
    val tags: List<String> = emptyList(),
    val playCount: Long = 0,
    val collectCount: Long = 0,
    val listId: String = "",
    val globalCollectionId: String = "",
    val listCreateGid: String = "",
    val listCreateUserId: Long = 0,
    val listCreateListId: Long = 0,
    val source: Int = 1,
    // Only user-library records carry an account-local list ID that is safe to mutate.
    val accountUserId: Long = 0L,
)

data class UserProfile(
    val id: Long,
    val nickname: String,
    val level: Int,
    val vipLabel: String?,
)
