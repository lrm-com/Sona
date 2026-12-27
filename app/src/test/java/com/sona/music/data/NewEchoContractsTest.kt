// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 lrm-com

package com.sona.music.data

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.sona.music.model.Playlist
import com.sona.music.model.PlaylistKind
import com.sona.music.model.Song
import kotlinx.coroutines.runBlocking
import okhttp3.*
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import okio.Buffer
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [30, 31, 36])
class NewEchoContractsTest {
    private fun body(request: Request) = JSONObject(Buffer().also { request.body!!.writeTo(it) }.readUtf8())
    private fun fixture(reply: (Request) -> String): Pair<SessionRepository, KugouDirectClient> {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val session = SessionRepository(context, context.getSharedPreferences("test_secrets", Context.MODE_PRIVATE)).also { it.saveSession(KugouSession("fixture-token-only", 7)) }
        val http = OkHttpClient.Builder().addInterceptor { chain -> Response.Builder().request(chain.request())
            .protocol(Protocol.HTTP_1_1).code(200).message("fixture")
            .body(reply(chain.request()).toResponseBody("application/json".toMediaType())).build() }.build()
        return session to KugouDirectClient(session, http)
    }

    @Test fun fmKeepsRawRecommendationMarkAndFeedbackUsesModeAndSeconds() = runBlocking {
        val calls = mutableListOf<Request>()
        val (_, client) = fixture { request -> calls += request
            """{"status":1,"data":[{"songname":"歌曲","hash":"hash","mixsongid":9,"songid":123,"time_length":180,"rec_song_info":{"cur_mark":"server-mark"}}]}""" }
        val result = client.personalRadio(RadioRequest(RadioMode.QUICK, "login"), 7)
        assertEquals("server-mark", result.single().curMark)
        assertEquals("123", result.single().songId)
        client.personalRadio(RadioRequest(RadioMode.QUICK, "garbage", result.single(), 23L, false, 2), 7)
        val last = calls.last()
        assertEquals("/v2/personal_recommend", last.url.encodedPath)
        assertEquals("persnfm.service.kugou.com", last.header("x-router"))
        val json = body(last)
        assertEquals("peak", json.getString("mode")); assertEquals("garbage", json.getString("action"))
        assertEquals(23L, json.getLong("playtime")); assertEquals(0, json.getInt("is_overplay"))
        assertEquals("server-mark", json.getString("cur_mark")); assertEquals(2, json.getInt("remain_songcnt"))
    }

    @Test fun radioAlbumCompletionUsesMixSongIdAndPreservesKnownMetadata() = runBlocking {
        val calls = mutableListOf<Request>()
        val (_, client) = fixture { request -> calls += request
            """{"status":1,"data":[{"album_info":{"album_name":"真实专辑","album_id":42}}]}""" }
        val missing = Song("id", "歌曲", "歌手", "", "3:00", 0, mixSongId = 9)
        val result = client.enrichRadioAlbum(missing)
        assertEquals("真实专辑", result.album)
        assertEquals(42L, result.albumId)
        assertEquals("/kmr/v2/audio", calls.single().url.encodedPath)
        assertEquals(9L, body(calls.single()).getJSONArray("data").getJSONObject(0).getLong("entity_id"))
        assertEquals(result, client.enrichRadioAlbum(missing))
        assertEquals("已有专辑", client.enrichRadioAlbum(missing.copy(album = "已有专辑")).album)
        assertEquals("", client.enrichRadioAlbum(missing.copy(mixSongId = 0)).album)
        assertEquals(1, calls.size)
    }

    @Test fun batchPostKeepsMultipleTitlesAndRejectsAnotherAccountBeforeSending() = runBlocking {
        val calls = mutableListOf<Request>()
        val (session, client) = fixture { calls += it; """{"status":1}""" }
        val target = Playlist("201", "目标", "", 0, PlaylistKind.CREATED, 0, listId = "201", accountUserId = 7)
        val songs = List(2) { Song("$it", "标题，含|符号 $it", "艺人", "专辑", "3:00", 0, hash = "hash$it", mixSongId = it + 1L) }
        assertTrue(client.addPlaylistTracks(target, songs, 7))
        assertEquals("/cloudlist.service/v6/add_song", calls.single().url.encodedPath)
        val data = body(calls.single()).getJSONArray("data")
        assertEquals(2, data.length()); assertEquals(songs[0].title, data.getJSONObject(0).getString("name"))
        assertEquals(2L, data.getJSONObject(1).getLong("mixsongid"))
        session.saveSession(KugouSession("other-fixture", 8))
        assertTrue(runCatching { client.addPlaylistTracks(target, songs, 7) }.isFailure)
        assertEquals(1, calls.size)
    }

    @Test fun profileGradeIsReadOnlyAndDoesNotSendCredentialsOnTheCleartextQuery() = runBlocking {
        val calls = mutableListOf<Request>()
        val (_, client) = fixture { request -> calls += request
            when (request.url.encodedPath) {
                "/v3/get_my_info" -> """{"status":1,"data":{"nickname":"名字","descri":"签名","gender":2,"follows":1,"rtime":1600000000,"duration":10}}"""
                "/v2/get_grade_info" -> """{"status":1,"data":{"p_grade":6,"d_sec":3601,"duration":99999}}"""
                else -> """{"status":1,"data":[]}"""
            }
        }
        val library = client.loadUserLibrary()
        assertEquals("签名", library.account.signature)
        assertEquals(3601L, library.account.profile.listeningSeconds)
        val grade = calls.first { it.url.encodedPath == "/v2/get_grade_info" }
        assertNull(grade.header("Cookie")); assertNull(grade.url.queryParameter("token")); assertNull(grade.url.queryParameter("signature"))
        val json = body(grade)
        assertEquals("10597", json.getString("clientver")); assertFalse(json.has("token"))
        assertFalse(json.has("d_sec")); assertFalse(json.has("diff_sec"))
    }
    @Test fun genuineKrcKeepsUnequalDurationsAndLinesWithoutTagsDoNotInventWordTiming() {
        val (_, client) = fixture { error("parser test must not request the network") }
        val parser = KugouDirectClient::class.java.getDeclaredMethod("parseKrc", String::class.java).apply { isAccessible = true }
        @Suppress("UNCHECKED_CAST")
        val lines = parser.invoke(client, "[1000,1500]<200,300,0>你<500,900,0>好\n[3000,2000]没有逐字标签") as List<com.sona.music.model.LyricLine>
        assertEquals(listOf(300L, 900L), lines[0].words.map { it.durationMs })
        assertEquals(listOf(200L, 500L), lines[0].words.map { it.startOffsetMs })
        assertEquals(1000L, lines[0].timeMs)
        assertFalse(lines[0].wordsEstimated)
        assertTrue(lines[1].wordsEstimated)
        assertTrue(lines[1].words.isEmpty())
        assertEquals("没有逐字标签", lines[1].text)
    }

}
