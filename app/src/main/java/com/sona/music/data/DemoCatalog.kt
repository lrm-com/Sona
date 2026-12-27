// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 lrm-com

package com.sona.music.data

import com.sona.music.model.Playlist
import com.sona.music.model.PlaylistKind
import com.sona.music.model.Song

object DemoCatalog {
    val songs = listOf(
        Song("1", "晚风信笺", "Sona Sessions", "沿途", "03:42", 0xFF496A63),
        Song("2", "玻璃海", "林野", "潮汐来信", "04:08", 0xFF49657A),
        Song("3", "候鸟经过", "北岛工作室", "迁徙", "03:27", 0xFF8D5A52),
        Song("4", "凌晨四点", "无眠电台", "城市余温", "04:16", 0xFF575D70),
        Song("5", "日落之后", "橘子海岸", "黄昏公路", "03:55", 0xFF7A6650),
        Song("6", "下一个晴天", "青屿", "晴朗计划", "03:31", 0xFF4B7062),
    )

    val playlists = listOf(
        Playlist("liked", "我喜欢的音乐", "最近常听", 128, PlaylistKind.LIKED, 0xFF9E5060),
        Playlist("p1", "雨天的耳机", "安静、松弛、留一点空白", 36, PlaylistKind.CREATED, 0xFF52657B),
        Playlist("p2", "通勤节拍", "让早高峰短一点", 52, PlaylistKind.CREATED, 0xFF536D5C),
        Playlist("p3", "华语拾光", "收藏歌单", 80, PlaylistKind.COLLECTED, 0xFF78604F),
        Playlist("p4", "独立新声", "收藏歌单", 44, PlaylistKind.COLLECTED, 0xFF67556F),
    )

    val lyrics = listOf(
        "风穿过没有关紧的窗",
        "把远方写成一封信",
        "城市在身后慢慢变轻",
        "我们听见同一场潮汐",
        "别急着说晚安",
        "让旋律再停一会儿",
        "明天会从副歌里醒来",
    )
}

