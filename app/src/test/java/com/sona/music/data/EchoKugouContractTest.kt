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
        assertEquals("/album/detail", EchoKugouContract.ALBUM_DETAIL)
        assertEquals("/album/songs", EchoKugouContract.ALBUM_SONGS)
    }
}
