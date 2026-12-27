// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 lrm-com

package com.sona.music.data

import com.sona.music.model.Playlist
import com.sona.music.model.PlaylistKind
import java.security.KeyFactory
import java.security.MessageDigest
import java.security.SecureRandom
import java.security.spec.X509EncodedKeySpec
import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.spec.IvParameterSpec
import javax.crypto.spec.SecretKeySpec
import org.json.JSONObject

internal fun isOwnOrSystemPlaylist(playlist: Playlist, userId: Long?): Boolean =
    playlist.kind == PlaylistKind.LIKED ||
        (userId != null && (playlist.listCreateUserId == userId ||
            (playlist.accountUserId == userId && playlist.kind == PlaylistKind.CREATED)))

/** Public collection IDs and account-local list IDs are different namespaces. */
internal fun samePlaylistIdentity(a: Playlist, b: Playlist, userId: Long): Boolean {
    if (a.accountUserId == userId && b.accountUserId == userId &&
        a.listId.isNotBlank() && a.listId == b.listId) return true
    val ag = setOf(a.listCreateGid, a.globalCollectionId).filter(String::isNotBlank)
    val bg = setOf(b.listCreateGid, b.globalCollectionId).filter(String::isNotBlank)
    if (ag.any { it in bg }) return true
    return a.listCreateUserId > 0 && a.listCreateUserId == b.listCreateUserId &&
        a.listCreateListId > 0 && a.listCreateListId == b.listCreateListId
}

internal fun collectedPlaylist(target: Playlist, library: List<Playlist>, userId: Long?): Playlist? {
    if (userId == null || isOwnOrSystemPlaylist(target, userId)) return null
    return library.firstOrNull {
        it.accountUserId == userId && it.source == 1 && !isOwnOrSystemPlaylist(it, userId) &&
            samePlaylistIdentity(target, it, userId)
    }
}

internal fun collectionKey(playlist: Playlist): String =
    playlist.listCreateGid.ifBlank { playlist.globalCollectionId }.ifBlank {
        "${playlist.listCreateUserId}:${playlist.listCreateListId}:${playlist.id}"
    }

/** EchoMusic 4a641804 / server 514f870d: playlist_add.js, playlist_del.js, util/crypto.js.
 * Independent JCA implementation of the wire protocol; no remote code is bundled.
 */
internal object CloudPlaylistProtocol {
    fun addBody(playlist: Playlist, userId: Long, token: String): JSONObject {
        require(userId > 0 && token.isNotBlank()) { "请先登录酷狗账号" }
        require(!isOwnOrSystemPlaylist(playlist, userId)) { "不能重复收藏自己的歌单" }
        require(playlist.source == 1) { "此入口仅支持收藏歌单" }
        val gid = playlist.listCreateGid.ifBlank { playlist.globalCollectionId }
        require(gid.isNotBlank() || (playlist.listCreateUserId > 0 && playlist.listCreateListId > 0)) { "歌单来源信息不完整，请刷新后重试" }
        return JSONObject().put("userid", userId).put("token", token).put("total_ver", 0)
            .put("name", playlist.title).put("type", 1).put("source", 1).put("is_pri", 0)
            .put("list_create_gid", gid).put("from_shupinmv", 0).apply {
                if (playlist.listCreateUserId > 0) put("list_create_userid", playlist.listCreateUserId)
                if (playlist.listCreateListId > 0) put("list_create_listid", playlist.listCreateListId)
            }
    }

    fun deleteBody(collected: Playlist, userId: Long): JSONObject {
        require(collected.accountUserId == userId && !isOwnOrSystemPlaylist(collected, userId) && collected.source == 1) {
            "只能移除当前账号收藏的歌单"
        }
        val localId = collected.listId.toLongOrNull()?.takeIf { it > 0 } ?: error("缺少当前账号的收藏记录 ID")
        return JSONObject().put("listid", localId).put("total_ver", 0).put("type", 1)
    }

    /**
     * 删除自建歌单：EchoMusic `playlist_del.js` 对“取消收藏 / 删除”发同一份
     * `{listid, total_ver:0, type:1}`（端点同为 /v2/delete_list），这里只换校验口径——
     * 仅限当前账号创建的歌单（我喜欢/默认收藏不可删）。
     */
    fun ownDeleteBody(owned: Playlist, userId: Long): JSONObject {
        require(owned.accountUserId == userId && owned.kind == PlaylistKind.CREATED) {
            "只能删除当前账号创建的歌单"
        }
        val localId = owned.listId.toLongOrNull()?.takeIf { it > 0 }
            ?: owned.listCreateListId.takeIf { it > 0 }
            ?: error("缺少歌单 ID，请刷新后重试")
        return JSONObject().put("listid", localId).put("total_ver", 0).put("type", 1)
    }

    fun nonce(): String {
        val alphabet = "0123456789abcdefghijklmnopqrstuvwxyz"
        val random = SecureRandom()
        return buildString { repeat(6) { append(alphabet[random.nextInt(alphabet.length)]) } }
    }

    private fun cipher(mode: Int, nonce: String): Cipher {
        val digest = MessageDigest.getInstance("MD5").digest(nonce.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it.toInt() and 0xff) }
        return Cipher.getInstance("AES/CBC/PKCS5Padding").apply {
            init(mode, SecretKeySpec(digest.take(16).toByteArray(Charsets.UTF_8), "AES"),
                IvParameterSpec(digest.drop(16).toByteArray(Charsets.UTF_8)))
        }
    }

    fun encrypt(plain: String, nonce: String): String = Base64.getEncoder()
        .encodeToString(cipher(Cipher.ENCRYPT_MODE, nonce).doFinal(plain.toByteArray(Charsets.UTF_8)))

    fun decrypt(response: ByteArray, nonce: String): String =
        cipher(Cipher.DECRYPT_MODE, nonce).doFinal(response).toString(Charsets.UTF_8)

    fun portrait(nonce: String, userId: Long, token: String, publicKey: String): String {
        val key = KeyFactory.getInstance("RSA").generatePublic(X509EncodedKeySpec(Base64.getDecoder().decode(publicKey)))
        val cipher = Cipher.getInstance("RSA/ECB/PKCS1Padding").apply { init(Cipher.ENCRYPT_MODE, key) }
        val text = JSONObject().put("aes", nonce).put("uid", userId).put("token", token).toString()
        return cipher.doFinal(text.toByteArray(Charsets.UTF_8)).joinToString("") { "%02X".format(it.toInt() and 0xff) }
    }
}
