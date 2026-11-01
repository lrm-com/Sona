package com.sona.music.data

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.sona.music.model.Playlist
import com.sona.music.model.PlaylistKind
import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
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
class PlaylistWireTest {
    @Test fun writesUseAccountSnapshotEchoRoutesAndTheEncryptedCancelContract() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val session = SessionRepository(context, context.getSharedPreferences("test_secrets", Context.MODE_PRIVATE)).also { it.saveSession(KugouSession("fixture-only-token", 7)) }
        val requests = mutableListOf<Request>()
        val http = OkHttpClient.Builder().addInterceptor { chain ->
            requests += chain.request()
            Response.Builder().request(chain.request()).protocol(Protocol.HTTP_1_1).code(200).message("fixture")
                .body("{\"status\":1}".toResponseBody("application/json".toMediaType())).build()
        }.build()
        val client = KugouDirectClient(session, http)
        val target = Playlist("42", "测试歌单", "", 1, PlaylistKind.CREATED, 0,
            listCreateGid = "collection_3_8_9_0", listCreateUserId = 8, listCreateListId = 9)
        client.collectPlaylist(target, 7)
        val add = requests.single()
        assertEquals("/cloudlist.service/v5/add_list", add.url.encodedPath)
        assertEquals("POST", add.method)
        assertEquals("7", add.url.queryParameter("userid"))
        val buffer = Buffer(); add.body!!.writeTo(buffer)
        val payload = JSONObject(buffer.readUtf8())
        assertEquals(1, payload.getInt("type"))
        assertEquals("collection_3_8_9_0", payload.getString("list_create_gid"))
        client.uncollectPlaylist(target.copy(id = "201", listId = "201", accountUserId = 7, kind = PlaylistKind.COLLECTED), 7)
        val remove = requests.last()
        assertEquals("/v2/delete_list", remove.url.encodedPath)
        assertEquals("cloudlist.service.kugou.com", remove.header("x-router"))
        assertEquals(256, remove.url.queryParameter("p")!!.length)
        assertTrue(remove.body!!.contentType().toString().startsWith("application/x-www-form-urlencoded"))
        val encrypted = Buffer(); remove.body!!.writeTo(encrypted)
        assertFalse(encrypted.readUtf8().contains("listid"))
        session.saveSession(KugouSession("other-fixture-token", 99))
        assertTrue(runCatching { client.collectPlaylist(target, 7) }.isFailure)
        assertEquals(2, requests.size)
    }
}
