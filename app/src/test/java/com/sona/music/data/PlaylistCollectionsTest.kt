// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 lrm-com

package com.sona.music.data

import com.sona.music.model.Playlist
import com.sona.music.model.PlaylistKind
import java.util.Base64
import org.junit.Assert.*
import org.junit.Test

class PlaylistCollectionsTest {
    private val public = Playlist("42", "歌单", "推荐", 5, PlaylistKind.CREATED, 0,
        listCreateGid = "collection-42", listCreateUserId = 8, listCreateListId = 9)
    private val saved = public.copy(id = "201", listId = "201", accountUserId = 7, kind = PlaylistKind.COLLECTED)

    @Test fun publicKindIsNotOwnershipAndCollectionUsesSourceIdentity() {
        assertFalse(isOwnOrSystemPlaylist(public, 7))
        assertEquals(saved, collectedPlaylist(public, listOf(saved), 7))
        assertNull(collectedPlaylist(public, listOf(saved), 99))
        assertNull(collectedPlaylist(public.copy(listCreateUserId = 7), listOf(saved), 7))
        assertFalse(samePlaylistIdentity(public.copy(listCreateGid = "", globalCollectionId = "", listCreateUserId = 2),
            saved.copy(listCreateGid = "", globalCollectionId = "", listCreateUserId = 3), 7))
    }

    @Test fun mutationBodiesFollowEchoWithoutDeletingThePublicPlaylist() {
        val add = CloudPlaylistProtocol.addBody(public, 7, "fixture-token")
        assertEquals(1, add.getInt("type"))
        assertEquals(1, add.getInt("source"))
        assertEquals("collection-42", add.getString("list_create_gid"))
        assertEquals(8, add.getInt("list_create_userid"))
        assertEquals(201, CloudPlaylistProtocol.deleteBody(saved, 7).getInt("listid"))
        for (unsafe in listOf(public, saved.copy(accountUserId = 99), saved.copy(listCreateUserId = 7),
            saved.copy(kind = PlaylistKind.LIKED), saved.copy(kind = PlaylistKind.CREATED, listCreateUserId = 0), saved.copy(source = 2), saved.copy(listId = ""))) {
            assertTrue(runCatching { CloudPlaylistProtocol.deleteBody(unsafe, 7) }.isFailure)
        }
    }

    @Test fun encryptedDeletionPayloadUsesRawCiphertextResponseAndSixCharacterNonce() {
        val text = CloudPlaylistProtocol.deleteBody(saved, 7).toString()
        val encoded = CloudPlaylistProtocol.encrypt(text, "abc123")
        assertEquals(text, CloudPlaylistProtocol.decrypt(Base64.getDecoder().decode(encoded), "abc123"))
        assertNotEquals(encoded, CloudPlaylistProtocol.encrypt(text, "xyz789"))
        repeat(20) { assertTrue(CloudPlaylistProtocol.nonce().matches(Regex("[a-z0-9]{6}"))) }
    }
}
