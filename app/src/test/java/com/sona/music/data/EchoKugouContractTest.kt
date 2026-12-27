// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 lrm-com

package com.sona.music.data

import org.junit.Assert.assertEquals
import org.junit.Test

class EchoKugouContractTest {
    @Test
    fun vipRoutesMatchEchoMusicContract() {
        assertEquals("/youth/day/vip", EchoKugouContract.CLAIM_DAY_VIP)
        assertEquals("/youth/day/vip/upgrade", EchoKugouContract.UPGRADE_DAY_VIP)
    }

    @Test
    fun playlistAndAlbumRoutesMatchEchoMusicContract() {
        assertEquals("/playlist/detail", EchoKugouContract.PLAYLIST_DETAIL)
        assertEquals("/playlist/track/all", EchoKugouContract.PLAYLIST_TRACKS)
        assertEquals("/playlist/track/all/new", EchoKugouContract.PLAYLIST_TRACKS_NEW)
        assertEquals("/assetservice/import/v1/add_task", EchoKugouContract.PLAYLIST_IMPORT_ADD)
        assertEquals("/assetservice/import/v1/query_task_status", EchoKugouContract.PLAYLIST_IMPORT_STATUS)
        assertEquals("/pubsongs/v1/query_task", EchoKugouContract.PLAYLIST_IMPORT_RESULT)
        assertEquals("/album/detail", EchoKugouContract.ALBUM_DETAIL)
        assertEquals("/album/songs", EchoKugouContract.ALBUM_SONGS)
    }
}
