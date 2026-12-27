// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 lrm-com

package com.sona.music.data

/** Route names and parameters match EchoMusic's pinned KuGouMusicApi submodule. */
object EchoKugouContract {
    const val REGISTER_DEVICE = "/register/dev"
    const val QR_KEY = "/login/qr/key"
    const val QR_CREATE = "/login/qr/create"
    const val QR_CHECK = "/login/qr/check"
    const val LOGIN_SMS = "/login/cellphone"
    const val USER_DETAIL = "/user/detail"
    const val USER_VIP = "/user/vip/detail"
    const val USER_HISTORY = "/user/history"
    const val USER_PLAYLIST = "/user/playlist"
    const val DAILY_SONGS = "/everyday/recommend"
    const val RECOMMEND_PLAYLISTS = "/playlist/recommend"
    const val PLAYLIST_DETAIL = "/playlist/detail"
    const val PLAYLIST_TRACKS = "/playlist/track/all"
    const val PLAYLIST_TRACKS_NEW = "/playlist/track/all/new"
    const val PLAYLIST_IMPORT_ADD = "/assetservice/import/v1/add_task"
    const val PLAYLIST_IMPORT_STATUS = "/assetservice/import/v1/query_task_status"
    const val PLAYLIST_IMPORT_RESULT = "/pubsongs/v1/query_task"
    const val ALBUM_DETAIL = "/album/detail"
    const val ALBUM_SONGS = "/album/songs"
    const val SONG_URL = "/song/url"
    const val SONG_URL_NEW = "/song/url/new"
    const val LYRIC_SEARCH = "/search/lyric"
    const val LYRIC_DOWNLOAD = "/lyric"
    const val CLAIM_DAY_VIP = "/youth/day/vip"
    const val UPGRADE_DAY_VIP = "/youth/day/vip/upgrade"
}

data class KugouQrTicket(val key: String, val url: String)
data class KugouQrResult(val status: Int, val session: KugouSession?)
data class KugouWxTicket(val uuid: String, val url: String)
data class KugouWxResult(val status: Int, val session: KugouSession?)
data class KugouLoginCandidate(
    val userId: Long,
    val nickname: String,
    val avatarUrl: String,
)

class KugouAccountSelectionRequired(val accounts: List<KugouLoginCandidate>) :
    Exception("请选择要登录的酷狗账号")
data class KugouHomeFeed(
    val songs: List<com.sona.music.model.Song>,
    val playlists: List<com.sona.music.model.Playlist>,
    val usedFallback: Boolean,
)

/** 酷狗排行榜条目（m.kugou.com/rank/list）。 */
data class KugouRank(
    val rankId: Long,
    val name: String,
    val intro: String,
    val updateFrequency: String,
    val coverUrl: String?,
)

data class KugouUserLibrary(
    val account: KugouAccount,
    val playlists: List<com.sona.music.model.Playlist>,
    val historyCount: Int,
    val historySongs: List<com.sona.music.model.Song>,
    val playlistsLoaded: Boolean = true,
    val historyLoaded: Boolean = true,
)

data class ResolvedSongStream(
    val url: String,
    val quality: String,
    val qualityHashes: Map<String, String> = emptyMap(),
    val effect: String = "",
)

internal data class KugouAlbumMetadata(
    val name: String = "",
    val artist: String = "",
    val releaseDate: String = "",
    val description: String = "",
    val artworkUrl: String? = null,
)

/** KuGouMusicApi `artist_audios.js` sort：1=热度，2=最新（接口默认）。 */
enum class ArtistSongSort(val apiValue: Int) { HOT(1), NEW(2) }

/** KuGouMusicApi `artist_detail.js`（POST /kmr/v3/author）歌手详情。 */
data class KugouArtistDetail(
    val name: String = "",
    val artworkUrl: String? = null,
    val songCount: Int = 0,
    val albumCount: Int = 0,
    val fansCount: Int = 0,
    val intro: String = "",
)



data class KugouPlaylistImportTask(
    val id: String,
    val status: Int,
    val name: String = "",
    val playlistId: String = "",
    val totalSongs: Int = 0,
    val importedSongs: Int = 0,
    val missedSongs: Int = 0,
    val message: String = "",
)
