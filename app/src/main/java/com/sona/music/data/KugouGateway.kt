package com.sona.music.data

import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey

import android.content.Context
import android.util.Base64
import android.util.Log
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import org.json.JSONArray
import java.time.LocalDate
import java.io.ByteArrayOutputStream
import java.util.UUID
import java.math.BigInteger
import java.security.MessageDigest
import java.security.KeyFactory
import java.security.spec.X509EncodedKeySpec
import java.util.zip.Inflater
import javax.crypto.Cipher
import javax.crypto.spec.IvParameterSpec
import javax.crypto.spec.SecretKeySpec
import kotlin.math.abs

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
    const val ALBUM_DETAIL = "/album/detail"
    const val ALBUM_SONGS = "/album/songs"
    const val SONG_URL = "/song/url"
    const val SONG_URL_NEW = "/song/url/new"
    const val LYRIC_SEARCH = "/search/lyric"
    const val LYRIC_DOWNLOAD = "/lyric"
    const val CLAIM_DAY_VIP = "/youth/day/vip"
    const val UPGRADE_DAY_VIP = "/youth/day/vip/upgrade"
}

data class KugouSession(
    val token: String,
    val userId: Long,
    val t1: String = "",
    val vipToken: String = "",
)

data class KugouAccount(
    val userId: Long,
    val nickname: String,
    val avatarUrl: String = "",
    val vipLabel: String = "",
    val level: Int = 0,
    val signature: String = "",
    val profile: AccountProfile = AccountProfile(),
    val tvip: KugouVipMembership = KugouVipMembership("tvip", "畅听会员"),
    val svip: KugouVipMembership = KugouVipMembership("svip", "概念会员"),
)

data class KugouVipMembership(
    val productType: String,
    val displayName: String,
    val active: Boolean = false,
    val beginTime: String = "",
    val endTime: String = "",
)

data class KugouDevice(
    val dfid: String,
    val mid: String,
    val guid: String,
    val dev: String,
    val mac: String = "02:00:00:00:00:00",
)

class SessionRepository internal constructor(context: Context, private val testSecretPreferences: SharedPreferences?) {
    constructor(context: Context) : this(context, null)
    private val preferences = context.getSharedPreferences("sona_kugou_session", Context.MODE_PRIVATE)
    private val appContext = context.applicationContext
    private val secrets: SharedPreferences by lazy {
        val secure = testSecretPreferences ?: EncryptedSharedPreferences.create(
            appContext, "sona_session_secrets",
            MasterKey.Builder(appContext).setKeyScheme(MasterKey.KeyScheme.AES256_GCM).build(),
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM,
        )
        // Commit encrypted values before deleting the legacy copy. A failed write must not
        // silently destroy a valid existing session or leave a plaintext fallback in use.
        val oldToken = preferences.getString("token", null)
        if (oldToken != null) {
            if (!secure.contains("token")) {
                check(secure.edit().putString("token", oldToken)
                    .putString("t1", preferences.getString("t1", ""))
                    .putString("vip_token", preferences.getString("vip_token", "")).commit())
            }
            check(preferences.edit().remove("token").remove("t1").remove("vip_token").commit())
        }
        secure
    }

    fun session(): KugouSession? {
        val token = secrets.getString("token", null)?.takeIf(String::isNotBlank) ?: return null
        val userId = preferences.getLong("user_id", 0L).takeIf { it > 0 } ?: return null
        return KugouSession(
            token = token,
            userId = userId,
            t1 = secrets.getString("t1", "").orEmpty(),
            vipToken = secrets.getString("vip_token", "").orEmpty(),
        )
    }

    fun radioMode(userId: Long): RadioMode = RadioMode.fromWire(preferences.getString("radio_mode_$userId", null))
    fun saveRadioMode(userId: Long, mode: RadioMode) { preferences.edit().putString("radio_mode_$userId", mode.wire).apply() }

    fun device(): KugouDevice? {
        val dfid = preferences.getString("dfid", null)?.takeIf(String::isNotBlank) ?: return null
        val mid = preferences.getString("mid", null)?.takeIf(String::isNotBlank) ?: return null
        val guid = preferences.getString("guid", null)?.takeIf(String::isNotBlank) ?: return null
        val dev = preferences.getString("dev", null)?.takeIf(String::isNotBlank) ?: return null
        return KugouDevice(dfid = dfid, mid = mid, guid = guid, dev = dev)
    }

    fun account(): KugouAccount? {
        val userId = preferences.getLong("account_user_id", 0L).takeIf { it > 0 } ?: return null
        return KugouAccount(
            userId = userId,
            nickname = preferences.getString("nickname", "酷狗用户").orEmpty().ifBlank { "酷狗用户" },
            avatarUrl = preferences.getString("avatar_url", "").orEmpty(),
            vipLabel = preferences.getString("vip_label", "").orEmpty(),
            level = preferences.getInt("level", 0),
            signature = preferences.getString("signature", "").orEmpty(),
            profile = AccountProfile.fromJson(preferences.getString("profile", null)),
            tvip = loadVip("tvip", "畅听会员"),
            svip = loadVip("svip", "概念会员"),
        )
    }

    fun ensureDevice(): KugouDevice {
        device()?.let { return it }
        val guid = UUID.randomUUID().toString()
        val next = KugouDevice(
            dfid = "-",
            mid = BigInteger(md5(guid), 16).toString(),
            guid = guid,
            dev = buildString {
                repeat(10) { append("1234567890ABCDEFGHIJKLMNOPQRSTUVWXYZ".random()) }
            },
        )
        saveDevice(next)
        return next
    }

    fun saveSession(value: KugouSession) {
        if (preferences.getLong("user_id", 0L) != value.userId) clearSession()
        check(secrets.edit().putString("token", value.token)
            .putString("t1", value.t1).putString("vip_token", value.vipToken).commit())
        preferences.edit().putLong("user_id", value.userId).apply()
    }

    fun saveDevice(value: KugouDevice) {
        preferences.edit()
            .putString("dfid", value.dfid)
            .putString("mid", value.mid)
            .putString("guid", value.guid)
            .putString("dev", value.dev)
            .apply()
    }

    fun saveAccount(value: KugouAccount) {
        if (session()?.userId != value.userId) return
        preferences.edit()
            .putLong("account_user_id", value.userId)
            .putString("nickname", value.nickname)
            .putString("avatar_url", value.avatarUrl)
            .putString("vip_label", value.vipLabel)
            .putInt("level", value.level)
            .putString("signature", value.signature)
            .putString("profile", value.profile.json().toString())
            .putBoolean("tvip_active", value.tvip.active)
            .putString("tvip_begin", value.tvip.beginTime)
            .putString("tvip_end", value.tvip.endTime)
            .putBoolean("svip_active", value.svip.active)
            .putString("svip_begin", value.svip.beginTime)
            .putString("svip_end", value.svip.endTime)
            .apply()
    }

    fun clearSession() {
        check(secrets.edit().remove("token").remove("t1").remove("vip_token").commit())
        preferences.edit()
            .remove("token")
            .remove("user_id")
            .remove("t1")
            .remove("vip_token")
            .remove("account_user_id")
            .remove("nickname")
            .remove("avatar_url")
            .remove("vip_label")
            .remove("level")
            .remove("signature")
            .remove("profile")
            .remove("tvip_active")
            .remove("tvip_begin")
            .remove("tvip_end")
            .remove("svip_active")
            .remove("svip_begin")
            .remove("svip_end")
            .apply()
    }

    fun clear() = preferences.edit().clear().apply()

    private fun loadVip(type: String, name: String) = KugouVipMembership(
        productType = type,
        displayName = name,
        active = preferences.getBoolean("${type}_active", false),
        beginTime = preferences.getString("${type}_begin", "").orEmpty(),
        endTime = preferences.getString("${type}_end", "").orEmpty(),
    )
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

private data class KugouAlbumMetadata(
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

/** Native implementation of EchoMusic's QR login and lite song URL requests. */
class KugouDirectClient(
    private val sessionRepository: SessionRepository,
    private val client: OkHttpClient = OkHttpClient.Builder().build(),
) {
    private val device get() = sessionRepository.ensureDevice()
    private val loginCandidateHints = mutableMapOf<Long, KugouLoginCandidate>()

    suspend fun createQrTicket(): KugouQrTicket = withContext(Dispatchers.IO) {
        val qrcode = request(
            baseUrl = "https://login-user.kugou.com",
            path = "/v2/qrcode",
            customParams = mapOf(
                "appid" to "1001",
                "type" to "1",
                "plat" to "4",
                "qrcode_txt" to "https://h5.kugou.com/apps/loginQRCode/html/index.html?appid=3116&",
                "srcappid" to "2919",
            ),
            signType = SignType.WEB,
        )
        val data = qrcode.optJSONObject("data") ?: error("酷狗未返回二维码")
        val key = data.optString("qrcode").ifBlank { data.optString("key") }
        check(key.isNotBlank()) { "酷狗二维码 key 为空" }
        KugouQrTicket(
            key = key,
            url = "https://h5.kugou.com/apps/loginQRCode/html/index.html?qrcode=$key",
        )
    }

    suspend fun checkQr(ticket: KugouQrTicket): KugouQrResult = withContext(Dispatchers.IO) {
        val body = request(
            baseUrl = "https://login-user.kugou.com",
            path = "/v2/get_userinfo_qrcode",
            customParams = mapOf("plat" to "4", "appid" to "3116", "srcappid" to "2919", "qrcode" to ticket.key),
            signType = SignType.WEB,
        )
        val data = body.optJSONObject("data")
        val status = data?.optInt("status", body.optInt("status", 0)) ?: body.optInt("status", 0)
        val session = if (status == 4 && data != null) {
            KugouSession(
                token = data.optString("token"),
                userId = data.optLong("userid"),
                t1 = data.optString("t1"),
                vipToken = data.optString("vip_token"),
            ).also {
                sessionRepository.saveSession(it)
                sessionRepository.saveAccount(
                    KugouAccount(
                        userId = it.userId,
                        nickname = firstString(data, "username", "nickname", "name").ifBlank { "酷狗用户" },
                        avatarUrl = normalizeCover(firstString(data, "pic", "avatar", "headimg")).orEmpty(),
                        vipLabel = firstString(data, "vip_type", "vip_label"),
                    ),
                )
            }
        } else null
        KugouQrResult(status, session)
    }

    suspend fun sendSmsCode(mobile: String) = withContext(Dispatchers.IO) {
        require(mobile.matches(Regex("^1\\d{10}$"))) { "请输入正确的手机号" }
        val body = JSONObject()
            .put("businessid", 5)
            .put("mobile", mobile)
            .put("plat", 3)
            .toString()
        request(
            baseUrl = "http://login.user.kugou.com",
            path = "/v7/send_mobile_code",
            customParams = emptyMap(),
            signType = SignType.ANDROID,
            method = "POST",
            body = body,
        )
    }

    suspend fun loginBySms(mobile: String, code: String, userId: Long? = null): KugouSession = withContext(Dispatchers.IO) {
        require(mobile.matches(Regex("^1\\d{10}$"))) { "请输入正确的手机号" }
        require(code.isNotBlank()) { "请输入验证码" }
        val now = System.currentTimeMillis()
        val tempKey = randomString(16).lowercase()
        val encryptedParams = aesEncrypt(
            JSONObject().put("mobile", mobile).put("code", code).toString(),
            md5(tempKey).take(32),
            md5(tempKey).takeLast(16),
        )
        val body = loginEnvelope(now).apply {
            put("plat", 1)
            put("support_multi", 1)
            put("clienttime_ms", now)
            put("mobile", "${mobile.take(2)}*****${mobile.takeLast(1)}")
            put("key", signParamsKey(now))
            put("pk", rsaRawEncrypt(JSONObject().put("clienttime_ms", now).put("key", tempKey).toString()).uppercase())
            put("params", encryptedParams)
            put("dfid", device.dfid.ifBlank { randomString(24) })
            put("dev", device.dev)
            put("gitversion", "5f0b7c4")
            if (userId != null) put("userid", userId)
        }.toString()
        val response = request(
            baseUrl = "https://loginserviceretry.kugou.com",
            path = "/v7/login_by_verifycode",
            customParams = emptyMap(),
            signType = SignType.ANDROID,
            method = "POST",
            body = body,
            headers = mapOf(
                "support-calm" to "1",
                "User-Agent" to "Android16-1070-11440-130-0-LOGIN-wifi",
            ),
            acceptedErrorCodes = setOf(34175),
        )
        if (response.optInt("error_code") == 34175) {
            val infoList = response.optJSONObject("data")?.optJSONArray("info_list")
            val accounts = buildList {
                if (infoList != null) repeat(infoList.length()) { index ->
                    val item = infoList.optJSONObject(index) ?: return@repeat
                    val candidateUserId = item.optLong("userid")
                    if (candidateUserId > 0) {
                        add(
                            KugouLoginCandidate(
                                userId = candidateUserId,
                                nickname = firstString(item, "nickname", "username").ifBlank { "酷狗用户" },
                                avatarUrl = normalizeCover(firstString(item, "pic", "avatar")).orEmpty(),
                            ),
                        )
                    }
                }
            }
            loginCandidateHints.putAll(accounts.associateBy { it.userId })
            throw KugouAccountSelectionRequired(accounts)
        }
        saveEncryptedLogin(
            response.optJSONObject("data") ?: error("酷狗未返回登录数据"),
            tempKey,
            userId?.let(loginCandidateHints::remove),
        )
    }

    suspend fun createWxTicket(): KugouWxTicket = withContext(Dispatchers.IO) {
        val access = rawGetJson(
            "https://api.weixin.qq.com/cgi-bin/token",
            mapOf("appid" to WX_APP_ID, "secret" to WX_SECRET, "grant_type" to "client_credential"),
        ).optString("access_token").ifBlank { error("微信 access_token 获取失败") }
        val sdkTicket = rawGetJson(
            "https://api.weixin.qq.com/cgi-bin/ticket/getticket",
            mapOf("access_token" to access, "type" to "2"),
        ).optString("ticket").ifBlank { error("微信 sdk_ticket 获取失败") }
        val timestamp = System.currentTimeMillis().toString()
        val nonce = md5(randomString(16))
        val signature = sha1("appid=$WX_APP_ID&noncestr=$nonce&sdk_ticket=$sdkTicket&timestamp=$timestamp")
        val connect = rawGetJson(
            "https://open.weixin.qq.com/connect/sdk/qrconnect",
            mapOf(
                "appid" to WX_APP_ID,
                "noncestr" to nonce,
                "timestamp" to timestamp,
                "scope" to "snsapi_userinfo",
                "signature" to signature,
            ),
        )
        check(connect.optInt("errcode", -1) == 0) { connect.optString("errmsg", "微信二维码创建失败") }
        val uuid = connect.optString("uuid").ifBlank { error("微信二维码 uuid 为空") }
        KugouWxTicket(uuid, "https://open.weixin.qq.com/connect/confirm?uuid=$uuid")
    }

    suspend fun checkWx(ticket: KugouWxTicket): KugouWxResult = withContext(Dispatchers.IO) {
        val response = rawGetJson(
            "https://long.open.weixin.qq.com/connect/l/qrconnect",
            mapOf("f" to "json", "uuid" to ticket.uuid, "_" to System.currentTimeMillis().toString()),
        )
        val status = response.optInt("wx_errcode", response.optInt("status", 408))
        val session = if (status == 405) {
            response.optString("wx_code").takeIf(String::isNotBlank)?.let { loginByOpenPlatBlocking(it) }
        } else null
        KugouWxResult(status, session)
    }

    suspend fun resolveSongUrl(
        song: com.sona.music.model.Song,
        quality: String = "128",
        effect: String = "",
    ): ResolvedSongStream? =
        withContext(Dispatchers.IO) {
            if (song.hash.isBlank()) return@withContext null
            val availableHashes = song.qualityHashes + runCatching {
                requestPrivilegeQualityHashes(song)
            }.onFailure {
                Log.d("SonaKugou", "privilege lite unavailable for ${song.id}", it)
            }.getOrDefault(emptyMap())
            val enrichedSong = song.copy(qualityHashes = availableHashes)
            if (effect.isNotBlank()) {
                val effectMode = AudioEffectMode.entries.firstOrNull { it.apiValue == effect }
                val apiQuality = effectMode?.kugouQuality ?: effect
                val effectHashes = listOfNotNull(
                    availableHashes[apiQuality],
                    availableHashes[effect],
                    song.hash.takeIf(String::isNotBlank),
                ).distinct()
                effectHashes.forEach { effectHash ->
                    resolveBasicSongUrl(enrichedSong, apiQuality, effectHash)?.let {
                        return@withContext ResolvedSongStream(it, quality, availableHashes, effect)
                    }
                }
            }
            qualityFallbackOrder(quality).forEach { candidate ->
                val qualityHash = enrichedSong.hashForQuality(candidate) ?: return@forEach
                resolveBasicSongUrl(enrichedSong, candidate, qualityHash)?.let {
                    return@withContext ResolvedSongStream(it, candidate, availableHashes)
                }
            }
            resolvePrivilegedSongUrl(enrichedSong)?.let {
                ResolvedSongStream(it, inferQualityFromUrl(it), availableHashes)
            }
        }

    private fun requestPrivilegeQualityHashes(song: com.sona.music.model.Song): Map<String, String> {
        val response = request(
            baseUrl = "https://gateway.kugou.com",
            path = "/v2/get_res_privilege/lite",
            customParams = emptyMap(),
            signType = SignType.ANDROID,
            method = "POST",
            body = JSONObject()
                .put("appid", LITE_APP_ID)
                .put("area_code", 1)
                .put("behavior", "play")
                .put("clientver", LITE_CLIENT_VERSION)
                .put("need_hash_offset", 1)
                .put("relate", 1)
                .put("support_verify", 1)
                .put(
                    "resource",
                    JSONArray().put(
                        JSONObject()
                            .put("type", "audio")
                            .put("page_id", 0)
                            .put("hash", song.hash.lowercase())
                            .put("album_id", song.albumId),
                    ),
                )
                .put(
                    "qualities",
                    JSONArray(listOf("128", "320", "flac", "high", "viper_atmos", "viper_tape", "viper_clear", "super", "multitrack")),
                )
                .toString(),
            headers = mapOf(
                "x-router" to "media.store.kugou.com",
                "content-type" to "application/json",
            ),
        )
        val source = response.optJSONArray("data")?.optJSONObject(0)
            ?: response.optJSONObject("data")
            ?: response
        return extractQualityHashes(source, source.optJSONObject("audio_info")).also {
            Log.d("SonaKugou", "privilege lite ${song.id}: ${it.keys.sorted()}")
        }
    }

    private fun resolveBasicSongUrl(song: com.sona.music.model.Song, quality: String, qualityHash: String): String? {
        val requestQuality = if (quality in MAGIC_EFFECT_QUALITIES) "magic_$quality" else quality
        val params = linkedMapOf(
            "album_id" to song.albumId.toString(),
            "area_code" to "1",
            "hash" to qualityHash.lowercase(),
            "ssa_flag" to "is_fromtrack",
            "version" to "11430",
            "page_id" to "967177915",
            "quality" to requestQuality,
            "album_audio_id" to song.mixSongId.toString(),
            "behavior" to "play",
            "pid" to "411",
            "cmd" to "26",
            "pidversion" to "3001",
            "IsFreePart" to "0",
            "ppage_id" to "356753938,823673182,967485191",
            "cdnBackup" to "1",
            "module" to "",
            "clientver" to "11430",
        )
        params["key"] = md5("${qualityHash.lowercase()}185672dd44712f60bb1736df5a377e82${LITE_APP_ID}${device.mid}${sessionRepository.session()?.userId ?: 0}")
        params["dfid"] = randomString(24)
        return runCatching {
            val response = request(
                baseUrl = "https://gateway.kugou.com",
                path = "/v5/url",
                customParams = params,
                signType = SignType.ANDROID,
                headers = mapOf("x-router" to "trackercdn.kugou.com"),
            )
            extractPlayableUrls(response).firstOrNull()
        }.onFailure { Log.d("SonaKugou", "quality $requestQuality unavailable for ${song.id}", it) }.getOrNull()
    }

    private fun qualityFallbackOrder(preferred: String): List<String> = when (preferred) {
        "high" -> listOf("high", "flac", "320", "128")
        "flac" -> listOf("flac", "320", "128")
        "320" -> listOf("320", "128")
        else -> listOf("128")
    }

    private fun inferQualityFromUrl(url: String): String =
        if (url.substringBefore('?').endsWith(".flac", true)) "flac" else "auto"

    private fun com.sona.music.model.Song.hashForQuality(quality: String): String? = when (quality) {
        "128" -> hash.takeIf(String::isNotBlank)
        else -> qualityHashes[quality]?.takeIf(String::isNotBlank)
    }

    suspend fun loadUserLibrary(): KugouUserLibrary = withContext(Dispatchers.IO) {
        val session = sessionRepository.session() ?: error("请先登录酷狗账号")
        val previous = sessionRepository.account()?.takeIf { it.userId == session.userId }
        val detail = runCatching { requestUserDetail(session) }
            .onFailure { Log.w("SonaKugou", "user detail failed", it) }
            .getOrNull()
        val vip = runCatching { requestUserVip() }
            .onFailure { Log.w("SonaKugou", "user vip failed", it) }
            .getOrNull()

        val grade = runCatching { requestGradeInfo(session.userId) }.getOrElse {
            if (it is CancellationException) throw it
            Log.w("SonaKugou", "grade query unavailable", it)
            null
        }
        check(sessionRepository.session()?.userId == session.userId) { "账号已切换" }

        val profile = accountProfile(detail, grade, previous?.profile ?: AccountProfile())
        val account = KugouAccount(
            userId = session.userId,
            nickname = findFirstString(detail, "nickname", "username", "user_name", "name")
                .ifBlank { previous?.nickname.orEmpty() }
                .ifBlank { "酷狗用户" },
            avatarUrl = normalizeCover(
                findFirstString(detail, "pic", "user_pic", "avatar", "headimg", "head_portrait")
                    .ifBlank { previous?.avatarUrl.orEmpty() },
            ).orEmpty(),
            vipLabel = findFirstString(vip, "vip_name", "vip_label", "product_name", "name")
                .ifBlank { previous?.vipLabel.orEmpty() },
            level = profile.level ?: findFirstLong(detail, "p_grade", "level", "user_level").toInt()
                .takeIf { it > 0 } ?: previous?.level ?: 0,
            signature = findFirstString(detail, "descri", "signature", "description", "intro")
                .ifBlank { previous?.signature.orEmpty() },
            profile = profile,
            tvip = extractVipMembership(vip, "tvip", "畅听会员") ?: previous?.tvip
                ?: KugouVipMembership("tvip", "畅听会员"),
            svip = extractVipMembership(vip, "svip", "概念会员") ?: previous?.svip
                ?: KugouVipMembership("svip", "概念会员"),
        )
        // Fetch only. The active UI request commits this account snapshot after cancellation
        // checks, so a slower canceled refresh cannot overwrite newer cached profile data.

        val playlistsResult = runCatching { requestUserPlaylists(session) }
            .onFailure { Log.w("SonaKugou", "user playlists failed", it) }
        val historyResult = runCatching { requestHistorySongs(session) }
            .onFailure { Log.w("SonaKugou", "user history failed", it) }
        val playlists = playlistsResult.getOrDefault(emptyList())
        val historySongs = historyResult.getOrDefault(emptyList())
        KugouUserLibrary(
            account = account,
            playlists = playlists,
            historyCount = historySongs.size,
            historySongs = historySongs,
            playlistsLoaded = playlistsResult.isSuccess,
            historyLoaded = historyResult.isSuccess,
        )
    }

    /** EchoMusic user_grade_info.js query mode only: no d_sec/diff_sec reporting. */
    private fun requestGradeInfo(userId: Long): JSONObject {
        val now = System.currentTimeMillis() / 1000L
        val version = "10597"
        val body = JSONObject().put("mid", device.mid).put("type", 1).put("uuid", device.guid).put("userid", userId)
            .put("p", rsaRawEncrypt(JSONObject().put("clienttime", now).put("userid", userId).toString()).uppercase())
            .put("appid", LITE_APP_ID).put("clientver", version).put("clienttime", now)
            .put("key", md5("${LITE_APP_ID}LnT6xpN3khm36zse0QzvmgTZ3waWdRSA$version$now"))
        return request(baseUrl = "http://userinfo.user.kugou.com", path = "/v2/get_grade_info",
            customParams = mapOf("dfid" to device.dfid), signType = SignType.NONE, method = "POST",
            body = body.toString(), clearDefaultParams = true, omitCredentials = true, clienttime = now,
            headers = mapOf("Content-Type" to "text/plain; charset=ISO-8859-1",
                "User-Agent" to "Android15-1070-$version-201-0-get_user_grade_info-wifi",
                "KG-THash" to java.security.SecureRandom().nextInt(0x10000000).toString(16).padStart(7, '0')))
    }

    private fun requestUserDetail(session: KugouSession): JSONObject {
        val now = System.currentTimeMillis() / 1000L
        val encrypted = rsaRawEncrypt(
            JSONObject().put("token", session.token).put("clienttime", now).toString(),
        ).uppercase()
        return request(
            baseUrl = "https://gateway.kugou.com",
            path = "/v3/get_my_info",
            customParams = mapOf("plat" to "1"),
            signType = SignType.ANDROID,
            method = "POST",
            body = JSONObject()
                .put("visit_time", now)
                .put("usertype", 1)
                .put("p", encrypted)
                .put("userid", session.userId)
                .toString(),
            headers = mapOf("x-router" to "usercenter.kugou.com"),
        )
    }

    private fun requestUserVip(): JSONObject = request(
        baseUrl = "https://kugouvip.kugou.com",
        path = "/v1/get_union_vip",
        customParams = mapOf("busi_type" to "concept"),
        signType = SignType.ANDROID,
    )

    suspend fun claimDailyVip(day: String): String = withContext(Dispatchers.IO) {
        val session = sessionRepository.session() ?: error("请先登录酷狗账号")
        val claimed = request(
            baseUrl = "https://gateway.kugou.com",
            path = "/youth/v1/recharge/receive_vip_listen_song",
            customParams = mapOf("source_id" to "90139", "receive_day" to day),
            signType = SignType.ANDROID,
            method = "POST",
            headers = mapOf("content-type" to "application/x-www-form-urlencoded"),
            allowBusinessError = true,
        )
        val claimMessage = findFirstString(claimed, "error_msg", "msg", "message", "error")
        val errorCode = claimed.optInt("error_code", 0)
        val claimSucceeded = claimed.optInt("status", 1) != 0 && errorCode == 0
        val alreadyClaimed = errorCode == ALREADY_CLAIMED_ERROR_CODE ||
            listOf("已领取", "重复", "领取过", "already").any { claimMessage.contains(it, true) }
        Log.e(
            "SonaVip",
            "claim day=$day code=$errorCode status=${claimed.optString("status")} msg='$claimMessage'",
        )
        if (!claimSucceeded && !alreadyClaimed) {
            error(claimMessage.ifBlank { "VIP 领取失败 (code=$errorCode)" })
        }
        runCatching {
            request(
                baseUrl = "https://gateway.kugou.com",
                path = "/youth/v1/listen_song/upgrade_vip_reward",
                customParams = mapOf("kugouid" to session.userId.toString(), "ad_type" to "1"),
                signType = SignType.ANDROID,
                method = "POST",
            )
        }.onFailure { Log.w("SonaKugou", "upgrade daily vip failed", it) }
        if (claimSucceeded) claimMessage.ifBlank { "领取完成" } else "今日已领取"
    }

    private fun requestUserPlaylists(session: KugouSession): List<com.sona.music.model.Playlist> {
        val all = linkedMapOf<String, com.sona.music.model.Playlist>()
        var page = 1
        do {
            val response = request(
                baseUrl = "https://gateway.kugou.com", path = "/v7/get_all_list",
                customParams = mapOf("plat" to "1", "userid" to session.userId.toString(), "token" to session.token),
                signType = SignType.ANDROID, method = "POST",
                body = JSONObject().put("userid", session.userId).put("token", session.token)
                    .put("total_ver", 979).put("type", 2).put("page", page).put("pagesize", 100).toString(),
                headers = mapOf("x-router" to "cloudlist.service.kugou.com"), sessionSnapshot = session,
            )
            val records = extractList(response)
            val oldSize = all.size
            records.mapNotNull { mapUserPlaylist(it, session.userId) }.forEach { all[it.id] = it }
            if (records.size < 100) break
            check(all.size > oldSize && page < 100) { "收藏列表尚未加载完整，请稍后重试" }
            page++
        } while (true)
        return all.values.toList()
    }

    private fun requestHistorySongs(session: KugouSession): List<com.sona.music.model.Song> {
        val response = request(
            baseUrl = "https://gateway.kugou.com",
            path = "/playhistory/v1/get_songs",
            customParams = emptyMap(),
            signType = SignType.ANDROID,
            method = "POST",
            body = JSONObject()
                .put("token", session.token)
                .put("userid", session.userId)
                .put("source_classify", "app")
                .put("to_subdivide_sr", 1)
                .toString(),
        )
        val songs = extractList(response).mapNotNull(::mapHistorySong).distinctBy { it.id }
        Log.d("SonaKugou", "Kugou history returned ${songs.size} songs; keys=${response.keys().asSequence().toList()}")
        return songs
    }

    private fun resolvePrivilegedSongUrl(song: com.sona.music.model.Song): String? {
        val session = sessionRepository.session()
        val now = System.currentTimeMillis()
        val dfid = randomString(24)
        val hash = song.hash.lowercase()
        val body = JSONObject()
            .put("area_code", "1")
            .put("behavior", "play")
            .put("qualities", JSONArray(listOf("128", "320", "flac", "high", "multitrack", "viper_atmos", "viper_tape", "viper_clear", "super")))
            .put(
                "resource",
                JSONObject()
                    .put("album_audio_id", song.mixSongId)
                    .put("collect_list_id", "3")
                    .put("collect_time", now)
                    .put("hash", hash)
                    .put("id", 0)
                    .put("page_id", 1)
                    .put("type", "audio"),
            )
            .put("token", session?.token.orEmpty())
            .put(
                "tracker_param",
                JSONObject()
                    .put("all_m", 1)
                    .put("auth", "")
                    .put("is_free_part", 0)
                    .put("key", md5("${hash}185672dd44712f60bb1736df5a377e82${LITE_APP_ID}${device.mid}${session?.userId ?: 0}"))
                    .put("module_id", 0)
                    .put("need_climax", 1)
                    .put("need_xcdn", 1)
                    .put("open_time", "")
                    .put("pid", "411")
                    .put("pidversion", "3001")
                    .put("priv_vip_type", "6")
                    .put("viptoken", session?.vipToken.orEmpty()),
            )
            .put("userid", (session?.userId ?: 0).toString())
            .put("vip", 0)
            .toString()
        val response = runCatching {
            request(
                baseUrl = "http://tracker.kugou.com",
                path = "/v6/priv_url",
                customParams = mapOf("dfid" to dfid),
                signType = SignType.ANDROID,
                method = "POST",
                body = body,
            )
        }.onFailure { Log.w("SonaKugou", "v6 song url failed", it) }.getOrNull() ?: return null
        return extractPlayableUrls(response).firstOrNull()
    }

    suspend fun loadHomeFeed(): KugouHomeFeed = withContext(Dispatchers.IO) {
        var usedFallback = false
        val songs = runCatching { recommendSongs() }.getOrElse {
            usedFallback = true
            searchSongs("热门歌曲")
        }.ifEmpty {
            usedFallback = true
            searchSongs("热门歌曲")
        }
        val playlists = runCatching { recommendPlaylists() }.getOrDefault(emptyList())
        KugouHomeFeed(songs = songs, playlists = playlists, usedFallback = usedFallback)
    }

    suspend fun recommendSongs(): List<com.sona.music.model.Song> = withContext(Dispatchers.IO) {
        val response = request(
            baseUrl = "https://gateway.kugou.com",
            path = "/everyday_song_recommend",
            customParams = mapOf("platform" to "ios"),
            signType = SignType.ANDROID,
            method = "POST",
            headers = mapOf("x-router" to "everydayrec.service.kugou.com"),
        )
        extractList(response).mapNotNull(::mapSong).distinctBy { it.id }
    }

    /** EchoMusic personal_fm.js: feedback and recommendation retrieval share this route. */
    suspend fun personalRadio(radioRequest: RadioRequest, expectedUserId: Long): List<RadioRecommendation> = withContext(Dispatchers.IO) {
        val session = requireCollectionSession(expectedUserId)
        require(radioRequest.action in setOf("login", "play", "garbage", "click_red", "cancel_red"))
        val now = System.currentTimeMillis()
        val body = JSONObject().put("appid", LITE_APP_ID.toInt()).put("clienttime", now).put("mid", device.mid)
            .put("action", radioRequest.action).put("recommend_source_locked", 0).put("song_pool_id", 0)
            .put("callerid", 0).put("m_type", 1).put("platform", "ios").put("area_code", 1)
            .put("remain_songcnt", radioRequest.remaining.coerceAtLeast(0)).put("clientver", LITE_CLIENT_VERSION.toInt())
            .put("is_overplay", if (radioRequest.overplay == true) 1 else 0).put("mode", radioRequest.mode.wire)
            .put("fakem", "ca981cfc583a4c37f28d2d49000013c16a0a").put("key", signParamsKey(now))
            .put("userid", session.userId).put("kguid", session.userId).put("token", session.token)
        radioRequest.track?.let { track ->
            if (track.song.hash.isNotBlank()) body.put("hash", track.song.hash)
            if (track.songId.isNotBlank()) body.put("songid", track.songId)
            if (track.curMark.isNotBlank()) body.put("cur_mark", track.curMark)
            radioRequest.playtimeSeconds?.let { body.put("playtime", it.coerceAtLeast(0L)) }
        }
        val response = request(baseUrl = "https://gateway.kugou.com", path = "/v2/personal_recommend",
            customParams = emptyMap(), signType = SignType.ANDROID, method = "POST", body = body.toString(),
            headers = mapOf("x-router" to "persnfm.service.kugou.com"), sessionSnapshot = session)
        extractList(response).mapNotNull { record ->
            val song = mapSong(record) ?: return@mapNotNull null
            val info = record.optJSONObject("rec_song_info")
            val base = record.optJSONObject("base")
            RadioRecommendation(song,
                firstString(info, "cur_mark", "curMark").ifBlank { firstString(record, "cur_mark", "curMark") },
                firstString(record, "songid", "song_id").ifBlank { firstString(base, "songid", "song_id") }
                    .ifBlank { firstLong(record, "audio_id").takeIf { it > 0 }?.toString().orEmpty() }
                    .ifBlank { song.mixSongId.takeIf { it > 0 }?.toString().orEmpty() }
                    .ifBlank { song.id.takeIf { it.all(Char::isDigit) }.orEmpty() })
        }.distinctBy { songIdentity(it.song) }
    }

    private val radioAlbumCache = java.util.concurrent.ConcurrentHashMap<Long, Pair<String, Long>>()

    /** A radio recommendation can omit album_info. Lookup is optional and never blocks playback. */
    suspend fun enrichRadioAlbum(song: com.sona.music.model.Song): com.sona.music.model.Song = withContext(Dispatchers.IO) {
        if (song.album.isNotBlank() || song.mixSongId <= 0) return@withContext song
        val cached = radioAlbumCache[song.mixSongId]
        val albumData = cached ?: run {
            val response = request(
                baseUrl = "https://gateway.kugou.com", path = "/kmr/v2/audio",
                customParams = emptyMap(), signType = SignType.ANDROID, method = "POST",
                body = JSONObject().put("data", JSONArray().put(JSONObject().put("entity_id", song.mixSongId)))
                    .put("fields", "album_info,base").toString(),
                headers = mapOf("x-router" to "openapi.kugou.com", "KG-TID" to "238"),
            )
            val record = extractList(response).singleOrNull() ?: return@withContext song
            val album = record.optJSONObject("album_info") ?: record.optJSONObject("albuminfo")
            val base = record.optJSONObject("base")
            val name = firstString(album, "album_name", "albumname", "name")
                .ifBlank { firstString(record, "AlbumName", "album_name", "albumname") }
                .ifBlank { firstString(base, "album_name", "albumname") }
            if (name.isBlank()) return@withContext song
            val id = firstLong(album, "id", "album_id", "albumid").takeIf { it > 0 }
                ?: firstLong(record, "album_id", "albumid").takeIf { it > 0 }
                ?: firstLong(base, "album_id", "albumid")
            (name to id).also {
                if (radioAlbumCache.size >= 512) radioAlbumCache.clear()
                radioAlbumCache[song.mixSongId] = it
            }
        }
        song.copy(album = albumData.first, albumId = song.albumId.takeIf { it > 0 } ?: albumData.second)
    }

    suspend fun personalFmSongs(): List<com.sona.music.model.Song> = personalRadio(RadioRequest(RadioMode.HEART),
        sessionRepository.session()?.userId ?: error("请先登录")).map { it.song }

    suspend fun searchSongs(keyword: String): List<com.sona.music.model.Song> = withContext(Dispatchers.IO) {
        val response = request(
            baseUrl = "https://gateway.kugou.com",
            path = "/v3/search/song",
            customParams = mapOf(
                "albumhide" to "0",
                "iscorrection" to "1",
                "keyword" to keyword,
                "nocollect" to "0",
                "page" to "1",
                "pagesize" to "30",
                "platform" to "AndroidFilter",
            ),
            signType = SignType.ANDROID,
            headers = mapOf("x-router" to "complexsearch.kugou.com"),
        )
        extractList(response).mapNotNull(::mapSong).distinctBy { it.id }
    }

    /** 专辑分类搜索（KuGouMusicApi `search.js` type=album → /v1/search/album）。 */
    suspend fun searchAlbumResults(keyword: String): List<com.sona.music.model.Song> =
        withContext(Dispatchers.IO) {
            val response = request(
                baseUrl = "https://gateway.kugou.com",
                path = "/v1/search/album",
                customParams = mapOf(
                    "category" to "1",
                    "iscorrection" to "1",
                    "keyword" to keyword,
                    "page" to "1",
                    "pagesize" to "20",
                    "platform" to "AndroidFilter",
                    "sorttype" to "0",
                ),
                signType = SignType.ANDROID,
                headers = mapOf("x-router" to "complexsearch.kugou.com"),
            )
            extractList(response).mapNotNull(::mapAlbumSearchResult).distinctBy { it.albumId }
        }

    /** 艺术家分类搜索（KuGouMusicApi `search.js` type=author → /v1/search/author）。 */
    suspend fun searchArtistResults(keyword: String): List<com.sona.music.model.Song> =
        withContext(Dispatchers.IO) {
            val response = request(
                baseUrl = "https://gateway.kugou.com",
                path = "/v1/search/author",
                customParams = mapOf(
                    "albumhide" to "0",
                    "iscorrection" to "1",
                    "keyword" to keyword,
                    "nocollect" to "0",
                    "page" to "1",
                    "pagesize" to "20",
                    "platform" to "AndroidFilter",
                ),
                signType = SignType.ANDROID,
                headers = mapOf("x-router" to "complexsearch.kugou.com"),
            )
            extractList(response).mapNotNull(::mapArtistSearchResult).distinctBy { it.artistId to it.artist }
        }

    /** 歌单分类搜索（KuGouMusicApi `search.js` type=special → /v1/search/special）。 */
    suspend fun searchPlaylistResults(keyword: String): List<com.sona.music.model.Playlist> =
        withContext(Dispatchers.IO) {
            val response = request(
                baseUrl = "https://gateway.kugou.com",
                path = "/v1/search/special",
                customParams = mapOf(
                    "albumhide" to "0",
                    "iscorrection" to "1",
                    "keyword" to keyword,
                    "nocollect" to "0",
                    "page" to "1",
                    "pagesize" to "20",
                    "platform" to "AndroidFilter",
                ),
                signType = SignType.ANDROID,
                headers = mapOf("x-router" to "complexsearch.kugou.com"),
            )
            extractList(response).mapNotNull(::mapPlaylist).distinctBy { it.id }
        }

    private fun mapAlbumSearchResult(record: JSONObject): com.sona.music.model.Song? {
        val albumId = firstLong(record, "albumid", "album_id", "album_audio_id")
        val albumName = firstString(record, "albumname", "album_name", "name")
        if (albumId <= 0 || albumName.isBlank()) return null
        val artist = firstString(record, "singername", "author_name", "singer_name", "album_author", "artist_name", "singer")
        val key = "album-$albumId"
        return com.sona.music.model.Song(
            id = key,
            title = albumName,
            artist = artist,
            album = albumName,
            duration = "",
            accent = paletteColor(key),
            albumId = albumId,
            artistId = firstLong(record, "singerid", "author_id"),
            albumArtist = artist,
            releaseDate = normalizeDate(firstString(record, "publish_date", "publishtime", "publish_time")),
            albumDescription = firstString(record, "intro", "album_intro", "description"),
            artworkUrl = normalizeCover(
                firstString(
                    record,
                    "sizable_cover",
                    "imgurl",
                    "cover",
                    "pic",
                    "img",
                    "cd_url",
                    "sizable_avatar",
                ),
            ),
        )
    }

    private fun mapArtistSearchResult(record: JSONObject): com.sona.music.model.Song? {
        // 酷狗 /v1/search/author 返回的是 AuthorId/AuthorName/Avatar（见 EchoMusic mapArtistMeta）。
        val artistId = firstLong(record, "AuthorId", "author_id", "singerid", "singer_id", "id")
        val name = firstString(record, "AuthorName", "author_name", "singername", "name", "artist_name", "singer_name")
        if (name.isBlank()) return null
        val key = if (artistId > 0) "artist-$artistId" else "artist-${name.hashCode()}"
        return com.sona.music.model.Song(
            id = key,
            title = name,
            artist = name,
            album = "",
            duration = "",
            accent = paletteColor(key),
            artistId = artistId,
            artworkUrl = normalizeCover(
                firstString(
                    record,
                    "Avatar",
                    "sizable_avatar",
                    "avatar",
                    "imgurl",
                    "pic",
                    "image",
                    "photo",
                    "singer_img",
                    "sizable_cover",
                ),
            ),
        )
    }

    /** 分页结果：hasMore 用于滚动加载更多。 */
    data class SongPage(val songs: List<com.sona.music.model.Song>, val hasMore: Boolean)

    private val albumMetadataCache = java.util.concurrent.ConcurrentHashMap<Long, KugouAlbumMetadata>()
    private val playlistTrackSources = java.util.concurrent.ConcurrentHashMap<String, PlaylistTrackSource>()

    private enum class PlaylistTrackSource { PUBLIC, USER }

    private fun com.sona.music.model.Song.matchesArtist(name: String): Boolean {
        if (name.isBlank()) return true
        if (artist.equals(name, true)) return true
        return artist.split("/", "、", ",", "&", "＆", "|", "；", ";")
            .any { it.trim().equals(name, true) }
    }

    private val resolvedArtistCache = java.util.concurrent.ConcurrentHashMap<String, com.sona.music.model.SongArtist>()

    /** Resolve identity once before either artist tab can issue requests. Never substitute song search. */
    suspend fun resolveArtist(song: com.sona.music.model.Song): com.sona.music.model.Song = withContext(Dispatchers.IO) {
        val name = song.artist.trim()
        require(name.isNotBlank() && name != "未知歌手") { "缺少可识别的歌手信息" }
        val known = song.artists.singleOrNull { it.name.equals(name, true) && it.id > 0 }
        if (known != null) return@withContext song.copy(artistId = known.id)
        if (song.artistId > 0) return@withContext if (song.id.startsWith("artist-") && song.artists.isEmpty()) {
            song.copy(artists = listOf(com.sona.music.model.SongArtist(song.artistId, name, song.artworkUrl)))
        } else song
        val cacheKey = "${song.mixSongId}:$name"
        resolvedArtistCache[cacheKey]?.let { return@withContext song.copy(artistId = it.id, artists = song.artists + it) }
        var authors = song.artists
        if (song.mixSongId > 0) {
            try {
                // EchoMusic api/music.ts getSongMetadata -> server module/krm_audio.js.
                val response = request(
                    baseUrl = "https://gateway.kugou.com",
                    path = "/kmr/v2/audio",
                    customParams = emptyMap(),
                    signType = SignType.ANDROID,
                    method = "POST",
                    body = JSONObject()
                        .put("data", JSONArray().put(JSONObject().put("entity_id", song.mixSongId)))
                        .put("fields", "album_info,base,authors.base").toString(),
                    headers = mapOf("x-router" to "openapi.kugou.com", "KG-TID" to "238"),
                )
                authors = extractList(response).flatMap(SongArtists::read).map {
                    it.copy(artworkUrl = normalizeCover(it.artworkUrl.orEmpty()))
                }
            } catch (error: Exception) {
                if (error is CancellationException) throw error
                Log.w("SonaKugou", "Artist metadata resolution failed; trying exact author search", error)
            }
        }
        val author = authors.singleOrNull { it.id > 0 && it.name.equals(name, true) }
            ?: searchArtistResults(name).filter { it.artistId > 0 && it.artist.trim().equals(name, true) }
                .distinctBy { it.artistId }.singleOrNull()?.let {
                    com.sona.music.model.SongArtist(it.artistId, it.artist, it.artworkUrl)
                }
            ?: error("无法确定“$name”的歌手身份，请稍后重试")
        if (resolvedArtistCache.size >= 512) resolvedArtistCache.clear()
        resolvedArtistCache[cacheKey] = author
        song.copy(artistId = author.id, artists = authors.filterNot { it.name.equals(author.name, true) } + author)
    }

    suspend fun loadArtistSongPage(
        song: com.sona.music.model.Song,
        page: Int,
        pageSize: Int = 100,
        sort: ArtistSongSort = ArtistSongSort.HOT,
    ): SongPage = withContext(Dispatchers.IO) {
        require(song.artistId > 0) { "尚未解析歌手身份，请重试" }
        // EchoMusic server@ba3645f: artist_audios_new.js. Unlike v1 this includes authors[].base.
        val response = request(
            baseUrl = "https://gateway.kugou.com",
            path = "/openapi/kmr/v2/audio_group/author",
            customParams = mapOf(
                "author_id" to song.artistId.toString(),
                "area_code" to "all",
                "sort" to sort.apiValue.toString(),
                "page" to page.toString(),
                "pagesize" to pageSize.coerceIn(1, 100).toString(),
                "replace_api_version" to "1",
                "mvdata_need" to "1",
                "show_audio_honor" to "1",
                "show_audio_tag" to "1",
                "replace_need" to "1",
            ),
            signType = SignType.ANDROID,
            headers = mapOf("kg-tid" to "36"),
        )
        val records = extractList(response)
        val songs = records.mapNotNull(::mapSong).distinctBy { it.id }
        SongPage(songs, hasMoreRecords(response, records, page, pageSize.coerceIn(1, 100)))
    }

    /** 歌手专辑列表（KuGouMusicApi `artist_albums.js` → POST /kmr/v1/author/albums）。 */
    suspend fun loadArtistAlbumPage(
        song: com.sona.music.model.Song,
        page: Int,
        pageSize: Int = 30,
    ): SongPage = withContext(Dispatchers.IO) {
        require(song.artistId > 0) { "尚未解析歌手身份，请重试" }
        val body = JSONObject()
            .put("author_id", song.artistId)
            .put("pagesize", pageSize)
            .put("page", page)
            .put("sort", 1)
            .put("category", 1)
            .put("area_code", "all")
            .toString()
        val response = request(
            baseUrl = "https://gateway.kugou.com",
            path = "/kmr/v1/author/albums",
            customParams = emptyMap(),
            signType = SignType.ANDROID,
            method = "POST",
            body = body,
            headers = mapOf("x-router" to "openapi.kugou.com", "kg-tid" to "36"),
        )
        val records = extractList(response)
        val albums = records.mapNotNull(::mapAlbumSearchResult)
            .map { album -> if (album.artist.isBlank()) album.copy(artist = song.artist) else album }
            .distinctBy { it.albumId }
        SongPage(albums, hasMoreRecords(response, records, page, pageSize))
    }

    /**
     * 是否还有下一页。
     *
     * 以前用 `已映射条数 >= pageSize` 判断，一旦有记录映射失败或被去重，
     * 第一页就会被误判成"没有更多"，歌手页于是只显示一屏就停住。
     * 优先用接口返回的 `total` 推算，缺 total 时才退回条数判断。
     */
    private fun hasMoreRecords(root: JSONObject, records: List<JSONObject>, page: Int, pageSize: Int): Boolean {
        if (records.isEmpty()) return false
        if (records.size >= pageSize) return true
        val total = root.optLong("total", 0L).takeIf { it > 0 }
            ?: root.optJSONObject("data")?.optLong("total", 0L)?.takeIf { it > 0 }
            ?: 0L
        if (total <= 0) return false
        return page.toLong() * pageSize < total
    }

    private val artistMetadata = ArtistMetadataCache(::requestArtistDetail)

    suspend fun enrichArtistPortraits(song: com.sona.music.model.Song): List<com.sona.music.model.SongArtist> =
        completeArtistPortraits(song, ::resolveArtist, ::loadArtistDetail)

    suspend fun loadArtistDetail(artistId: Long): KugouArtistDetail? = artistMetadata.get(artistId)

    suspend fun refreshArtistDetail(artistId: Long): KugouArtistDetail? {
        artistMetadata.invalidate(artistId)
        return artistMetadata.get(artistId)
    }

    /** 歌手详情（KuGouMusicApi `artist_detail.js` → POST /kmr/v3/author）。 */
    private suspend fun requestArtistDetail(artistId: Long): KugouArtistDetail? = withContext(Dispatchers.IO) {
        if (artistId <= 0) return@withContext null
        val response = request(
                baseUrl = "https://gateway.kugou.com",
                path = "/kmr/v3/author",
                customParams = emptyMap(),
                signType = SignType.ANDROID,
                method = "POST",
                body = JSONObject().put("author_id", artistId).toString(),
                headers = mapOf("x-router" to "openapi.kugou.com", "kg-tid" to "36"),
            )
        val detail = extractFirstObject(response) ?: return@withContext null
        val intro = when (val longIntro = detail.opt("long_intro")) {
            is JSONArray -> (0 until longIntro.length()).mapNotNull { index ->
                longIntro.optJSONObject(index)?.optString("content").orEmpty().takeIf(String::isNotBlank)
            }.joinToString("\n\n")
            else -> firstString(detail, "long_intro", "intro", "profile")
        }
        KugouArtistDetail(
            name = firstString(detail, "AuthorName", "author_name", "singername", "name"),
            artworkUrl = normalizeCover(
                firstString(detail, "sizable_avatar", "Avatar", "imgurl", "pic", "avatar", "image"),
            ),
            songCount = firstLong(detail, "AudioCount", "song_count", "songcount", "audio_count", "song_num").toInt(),
            albumCount = firstLong(detail, "AlbumCount", "album_count", "albumcount", "album_num").toInt(),
            fansCount = firstLong(detail, "FansNum", "fansnums", "fanscount", "fans_count", "fans_num").toInt(),
            intro = intro,
        )
    }

    suspend fun loadAlbumSongPage(
        song: com.sona.music.model.Song,
        page: Int,
        pageSize: Int = 30,
    ): SongPage = withContext(Dispatchers.IO) {
        if (song.albumId <= 0) {
            if (page > 1) return@withContext SongPage(emptyList(), false)
            return@withContext SongPage(searchAlbumTracks(song), false)
        }
        val metadata = if (page <= 1) {
            runCatching { loadAlbumMetadata(song.albumId) }
                .onFailure { Log.w("SonaKugou", "album detail endpoint failed", it) }
                .getOrNull()
                ?.also { albumMetadataCache[song.albumId] = it }
        } else {
            albumMetadataCache[song.albumId]
        }
        val records = runCatching { albumAudioRecords(song.albumId, page, pageSize) }
            .onFailure { Log.w("SonaKugou", "album endpoint failed; using Kugou search fallback", it) }
            .getOrNull()
        if (records.isNullOrEmpty()) {
            if (page <= 1) return@withContext SongPage(searchAlbumTracks(song), false)
            return@withContext SongPage(emptyList(), false)
        }
        val songs = records.mapNotNull(::mapSong)
            .distinctBy { it.id }
            .map { it.withAlbumMetadata(metadata ?: KugouAlbumMetadata()) }
        SongPage(songs, songs.isNotEmpty() && records.size >= pageSize)
    }

    /** 搜索兜底：只保留同名专辑，且优先同艺术家，避免不同歌手的同名专辑混入。 */
    private suspend fun searchAlbumTracks(song: com.sona.music.model.Song): List<com.sona.music.model.Song> {
        val searched = searchSongs("${song.artist} ${song.album}")
        val albumMatched = searched.filter { it.album.equals(song.album, true) }
        val artistMatched = albumMatched.filter {
            it.matchesArtist(song.artist) || it.albumArtist.equals(song.artist, true)
        }
        return artistMatched.ifEmpty { albumMatched }.ifEmpty { searched }
    }

    private fun loadAlbumMetadata(albumId: Long): KugouAlbumMetadata {
        val response = request(
            baseUrl = "https://gateway.kugou.com",
            path = "/kmr/v2/albums",
            customParams = emptyMap(),
            signType = SignType.ANDROID,
            method = "POST",
            body = JSONObject()
                .put("data", JSONArray().put(JSONObject().put("album_id", albumId)))
                .put("is_buy", 0)
                .put(
                    "fields",
                    "album_id,album_name,publish_date,sizable_cover,intro,language,is_publish,heat,type,quality,authors,exclusive,author_name,trans_param",
                )
                .toString(),
            headers = mapOf("x-router" to "openapi.kugou.com", "kg-tid" to "255"),
        )
        val detail = extractFirstObject(response) ?: return KugouAlbumMetadata()
        return KugouAlbumMetadata(
            name = firstString(detail, "album_name", "albumname", "name"),
            artist = firstArtistName(detail).ifBlank {
                firstString(detail, "author_name", "singername", "singer_name", "singer")
            },
            releaseDate = normalizeDate(firstString(detail, "publish_date", "publish_time", "publishtime")),
            description = firstString(detail, "intro", "album_intro", "description", "desc"),
            artworkUrl = normalizeCover(firstString(detail, "sizable_cover", "pic", "img", "cover")),
        )
    }

    private fun albumAudioRecords(albumId: Long, page: Int, pageSize: Int): List<JSONObject> {
        val response = request(
            baseUrl = "https://gateway.kugou.com",
            path = "/v1/album_audio/lite",
            customParams = emptyMap(),
            signType = SignType.ANDROID,
            method = "POST",
            body = JSONObject()
                .put("album_id", albumId)
                .put("is_buy", "")
                .put("page", page)
                .put("pagesize", pageSize)
                .toString(),
            headers = mapOf("x-router" to "openapi.kugou.com", "kg-tid" to "255"),
        )
        return extractList(response)
    }

    private fun com.sona.music.model.Song.withAlbumMetadata(
        metadata: KugouAlbumMetadata?,
    ): com.sona.music.model.Song {
        metadata ?: return this
        return copy(
            album = album.ifBlank { metadata.name },
            albumArtist = albumArtist.ifBlank { metadata.artist },
            releaseDate = releaseDate.takeIf { normalizeDate(it).isNotBlank() } ?: metadata.releaseDate,
            albumDescription = albumDescription.ifBlank { metadata.description },
            artworkUrl = artworkUrl ?: metadata.artworkUrl,
        )
    }

    suspend fun loadPlaylistSongs(playlist: com.sona.music.model.Playlist): List<com.sona.music.model.Song> =
        withContext(Dispatchers.IO) {
            val session = sessionRepository.session()
            val queryId = playlistTrackQueryId(playlist)
            val publicResult = runCatching { loadPublicPlaylistTrackPages(queryId) }
                .onFailure { Log.w("SonaKugou", "playlist tracks failed", it) }
            val publicTracks = publicResult.getOrDefault(emptyList())
            if (publicTracks.size > 1 && (playlist.songCount <= 1 || publicTracks.size >= playlist.songCount)) {
                return@withContext publicTracks
            }

            val listId = playlist.listId.ifBlank { playlist.id }
            val userResult = if (session != null && listId.isNotBlank()) {
                runCatching { loadUserPlaylistTrackPages(listId, session) }
                    .onFailure { Log.w("SonaKugou", "user playlist tracks failed", it) }
            } else null
            val userTracks = userResult?.getOrDefault(emptyList()).orEmpty()
            if (publicTracks.isEmpty() && userTracks.isEmpty() && publicResult.isFailure && userResult?.isFailure != false) {
                throw (userResult?.exceptionOrNull() ?: publicResult.exceptionOrNull() ?: error("歌单加载失败"))
            }
            if (userTracks.size > publicTracks.size) userTracks else publicTracks
        }

    suspend fun loadPlaylistSongPage(
        playlist: com.sona.music.model.Playlist,
        page: Int,
        pageSize: Int = 200,
    ): SongPage = withContext(Dispatchers.IO) {
        val session = sessionRepository.session()
        val queryId = playlistTrackQueryId(playlist)
        val knownSource = playlistTrackSources[queryId]
        if (page <= 1 && knownSource == null) {
            val publicRecords = runCatching {
                extractPlaylistTrackList(publicPlaylistPage(queryId, 1, pageSize))
            }.getOrElse { error -> if (session == null) throw error else emptyList() }
            val userRecords = if (session != null) {
                runCatching {
                    extractPlaylistTrackList(
                        userPlaylistPage(playlist.listId.ifBlank { playlist.id }, session, 1, pageSize),
                    )
                }.getOrDefault(emptyList())
            } else {
                emptyList()
            }
            if (publicRecords.isEmpty() && userRecords.isEmpty()) error("歌单加载失败")
            val source = choosePlaylistTrackSource(playlist, publicRecords.size, userRecords.size, userRecords.isNotEmpty())
            playlistTrackSources[queryId] = source
            val records = if (source == PlaylistTrackSource.USER) userRecords else publicRecords
            val songs = records.mapNotNull(::mapSong)
            return@withContext SongPage(songs, songs.isNotEmpty() && records.size >= pageSize)
        }
        val source = knownSource ?: PlaylistTrackSource.PUBLIC
        val records = if (source == PlaylistTrackSource.USER && session != null) {
            extractPlaylistTrackList(userPlaylistPage(playlist.listId.ifBlank { playlist.id }, session, page, pageSize))
        } else {
            extractPlaylistTrackList(publicPlaylistPage(queryId, page, pageSize))
        }
        val songs = records.mapNotNull(::mapSong)
        SongPage(songs, songs.isNotEmpty() && records.size >= pageSize)
    }

    private fun choosePlaylistTrackSource(
        playlist: com.sona.music.model.Playlist,
        publicSize: Int,
        userSize: Int,
        hasUser: Boolean,
    ): PlaylistTrackSource = when {
        publicSize > 1 && playlist.songCount > 1 && publicSize >= playlist.songCount -> PlaylistTrackSource.PUBLIC
        hasUser && userSize > publicSize -> PlaylistTrackSource.USER
        publicSize > 0 -> PlaylistTrackSource.PUBLIC
        else -> PlaylistTrackSource.USER
    }

    private fun publicPlaylistPage(id: String, page: Int, pageSize: Int): JSONObject = request(
        baseUrl = "https://gateway.kugou.com",
        path = "/pubsongs/v2/get_other_list_file_nofilt",
        customParams = mapOf(
            "area_code" to "1",
            "begin_idx" to ((page - 1) * pageSize).toString(),
            "plat" to "1",
            "type" to "1",
            "mode" to "1",
            "personal_switch" to "1",
            "extend_fields" to "abtags,hot_cmt,popularization",
            "pagesize" to pageSize.toString(),
            "global_collection_id" to id,
        ),
        signType = SignType.ANDROID,
    )

    private fun userPlaylistPage(listId: String, session: KugouSession, page: Int, pageSize: Int): JSONObject = request(
        baseUrl = "https://gateway.kugou.com",
        path = "/v4/get_list_all_file",
        customParams = emptyMap(),
        signType = SignType.ANDROID,
        method = "POST",
        body = JSONObject()
            .put("listid", listId)
            .put("userid", session.userId)
            .put("area_code", 1)
            .put("show_relate_goods", 0)
            .put("pagesize", pageSize)
            .put("allplatform", 1)
            .put("show_cover", 1)
            .put("type", 0)
            .put("token", session.token)
            .put("page", page)
            .toString(),
        headers = mapOf("x-router" to "cloudlist.service.kugou.com"),
    )

    private fun loadPublicPlaylistTrackPages(id: String): List<com.sona.music.model.Song> =
        loadPlaylistTrackPages("public playlist") { page, pageSize -> publicPlaylistPage(id, page, pageSize) }

    private fun loadUserPlaylistTrackPages(
        listId: String,
        session: KugouSession,
    ): List<com.sona.music.model.Song> = loadPlaylistTrackPages("user playlist") { page, pageSize ->
        userPlaylistPage(listId, session, page, pageSize)
    }

    private fun loadPlaylistTrackPages(
        label: String,
        fetchPage: (page: Int, pageSize: Int) -> JSONObject,
    ): List<com.sona.music.model.Song> {
        val pageSize = 200
        val songs = mutableListOf<com.sona.music.model.Song>()
        val seen = mutableSetOf<String>()
        for (page in 1..50) {
            val response = try {
                fetchPage(page, pageSize)
            } catch (error: Exception) {
                if (error is CancellationException || songs.isEmpty()) throw error
                Log.w("SonaKugou", "$label page $page failed after ${songs.size} songs", error)
                break
            }
            val records = extractPlaylistTrackList(response)
            if (records.isEmpty()) break
            val previousSize = songs.size
            records.mapNotNull(::mapSong).forEach { song ->
                if (seen.add(song.id)) songs.add(song)
            }
            if (records.size < pageSize || songs.size == previousSize) break
        }
        return songs
    }

    /**
     * 对歌单添加歌曲（KuGouMusicApi `playlist_tracks_add.js`）。
     *
     * @return 是否被服务端接受；HTTP/签名/登录过期异常向上抛出。
     */
    suspend fun addPlaylistTracks(playlist: com.sona.music.model.Playlist, songs: List<com.sona.music.model.Song>, expectedUserId: Long): Boolean = withContext(Dispatchers.IO) {
        val session = requireCollectionSession(expectedUserId)
        require(canAddToPlaylist(playlist, session.userId)) { "只能添加到当前账号可写的歌单" }
        require(songs.isNotEmpty()) { "未选择歌曲" }
        val now = System.currentTimeMillis() / 1000L
        val data = JSONArray().apply { songs.forEach { song ->
            put(JSONObject().put("number", 1).put("name", song.title).put("hash", song.hash)
                .put("size", 0).put("sort", 0).put("timelen", 0).put("bitrate", 0)
                .put("album_id", song.albumId).put("mixsongid", song.mixSongId))
        } }
        val response = request(baseUrl = "https://gateway.kugou.com", path = "/cloudlist.service/v6/add_song",
            customParams = mapOf("last_time" to now.toString(), "last_area" to "gztx", "userid" to session.userId.toString(), "token" to session.token),
            signType = SignType.ANDROID, method = "POST", sessionSnapshot = session, clienttime = now,
            body = JSONObject().put("userid", session.userId).put("token", session.token).put("listid", playlist.listId)
                .put("list_ver", 0).put("type", 0).put("slow_upload", 1).put("scene", "false;null").put("data", data).toString())
        response.optInt("status", 0) == 1
    }

    /** Full, validated snapshot for duplicate detection; a partial read is not an empty playlist. */
    suspend fun playlistSongsForAdd(playlist: com.sona.music.model.Playlist): List<com.sona.music.model.Song> {
        val all = mutableListOf<com.sona.music.model.Song>()
        val seen = mutableSetOf<String>()
        var page = 1
        do {
            val result = loadPlaylistSongPage(playlist, page++, 200)
            val added = result.songs.filter { seen.add(songIdentity(it)) }
            all += added
            check(!result.hasMore || (added.isNotEmpty() && page <= 250)) { "歌单尚未完整读取，无法安全检查重复歌曲" }
        } while (result.hasMore)
        return all
    }

    suspend fun userPlaylistCollections(expectedUserId: Long): List<com.sona.music.model.Playlist> = withContext(Dispatchers.IO) {
        val session = requireCollectionSession(expectedUserId)
        requestUserPlaylists(session)
    }

    private fun requireCollectionSession(expectedUserId: Long): KugouSession {
        val session = sessionRepository.session() ?: error("请先登录酷狗账号")
        check(session.userId == expectedUserId) { "账号已切换，请重试" }
        return session
    }

    suspend fun collectPlaylist(playlist: com.sona.music.model.Playlist, expectedUserId: Long) = withContext(Dispatchers.IO) {
        val session = requireCollectionSession(expectedUserId)
        val body = CloudPlaylistProtocol.addBody(playlist, session.userId, session.token)
        val result = request(
            baseUrl = "https://gateway.kugou.com", path = "/cloudlist.service/v5/add_list",
            customParams = emptyMap(), signType = SignType.ANDROID, method = "POST", body = body.toString(),
            sessionSnapshot = session,
        )
        check(result.optInt("status", 0) == 1) { "收藏未被服务端确认，请稍后刷新重试" }
    }

    suspend fun uncollectPlaylist(record: com.sona.music.model.Playlist, expectedUserId: Long) = withContext(Dispatchers.IO) {
        val session = requireCollectionSession(expectedUserId)
        val plain = CloudPlaylistProtocol.deleteBody(record, session.userId)
        val nonce = CloudPlaylistProtocol.nonce()
        val now = System.currentTimeMillis() / 1000L
        val result = request(
            baseUrl = "https://gateway.kugou.com", path = "/v2/delete_list",
            customParams = mapOf("clienttime" to now.toString(), "key" to signParamsKey(now),
                "last_area" to "gztx", "last_time" to now.toString(),
                "p" to CloudPlaylistProtocol.portrait(nonce, session.userId, session.token, LITE_RSA_PUBLIC_KEY)),
            signType = SignType.ANDROID, method = "POST",
            body = CloudPlaylistProtocol.encrypt(plain.toString(), nonce),
            headers = mapOf("x-router" to "cloudlist.service.kugou.com", "Content-Type" to "application/x-www-form-urlencoded"),
            clienttime = now, sessionSnapshot = session,
            responseDecoder = { CloudPlaylistProtocol.decrypt(it, nonce) },
        )
        check(result.optInt("status", 0) == 1) { "取消收藏未被服务端确认" }
    }

    suspend fun playlistCollectionMetadata(playlist: com.sona.music.model.Playlist): com.sona.music.model.Playlist = withContext(Dispatchers.IO) {
        if (playlist.accountUserId > 0) return@withContext playlist
        val session = sessionRepository.session()
        val id = playlist.listCreateGid.ifBlank { playlist.globalCollectionId }.ifBlank { playlist.id }
        val result = request(
            baseUrl = "https://gateway.kugou.com", path = "/v3/get_list_info", customParams = emptyMap(),
            signType = SignType.ANDROID, method = "POST", headers = mapOf("x-router" to "pubsongs.kugou.com"),
            body = JSONObject().put("data", JSONArray().put(JSONObject().put("global_collection_id", id)))
                .put("userid", session?.userId ?: 0L).put("token", session?.token.orEmpty()).toString(),
        )
        val metadata = extractList(result).firstOrNull()?.let(::mapPlaylist) ?: error("未能获取歌单来源信息")
        metadata.copy(artworkUrl = metadata.artworkUrl ?: playlist.artworkUrl,
            listCreateGid = metadata.listCreateGid.ifBlank { id })
    }

    private fun playlistTrackQueryId(playlist: com.sona.music.model.Playlist): String =
        playlist.listCreateGid.ifBlank { playlist.listId.ifBlank { playlist.id } }

    suspend fun loadLyrics(song: com.sona.music.model.Song): List<com.sona.music.model.LyricLine> =
        withContext(Dispatchers.IO) {
            val durationMs = durationSeconds(song.duration) * 1000L
            val keywords = listOf(
                "${song.artist} - ${song.title}",
                song.title,
            ).map { it.trim() }.filter { it.isNotBlank() }.distinct()
            val candidate = keywords.firstNotNullOfOrNull { keyword ->
                val search = request(
                    baseUrl = "https://lyrics.kugou.com",
                    path = "/search",
                    customParams = mapOf(
                        "ver" to "1",
                        "man" to "yes",
                        "client" to "pc",
                        "keyword" to keyword,
                        "duration" to durationMs.toString(),
                        "hash" to song.hash,
                    ),
                    signType = SignType.NONE,
                    clearDefaultParams = true,
                )
                val candidates = extractList(search)
                    .ifEmpty { search.optJSONObject("candidates")?.optJSONArray("list").asObjectList() }
                candidates.minByOrNull { item ->
                    val itemDuration = firstLong(item, "duration", "time")
                    if (durationMs > 0L && itemDuration > 0L) abs(itemDuration - durationMs) else 0L
                }
            }
                ?: error("暂时没有找到歌词")
            val id = firstString(candidate, "id", "candidateid")
            val accessKey = firstString(candidate, "accesskey", "access_key")
            check(id.isNotBlank() && accessKey.isNotBlank()) { "歌词参数为空" }
            val krc = runCatching { downloadLyric(id, accessKey, "krc") }.getOrNull()
            val krcLines = krc?.let(::parseKrc).orEmpty()
            if (krcLines.isNotEmpty()) return@withContext krcLines

            val lrc = runCatching { downloadLyric(id, accessKey, "lrc") }.getOrNull().orEmpty()
            parseLrc(lrc).ifEmpty { error("暂无歌词") }
        }

    suspend fun recommendPlaylists(): List<com.sona.music.model.Playlist> = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis() / 1000L
        val special = JSONObject()
            .put("withtag", 1)
            .put("withsong", 1)
            .put("sort", 1)
            .put("ugc", 1)
            .put("is_selected", 0)
            .put("withrecommend", 1)
            .put("area_code", 1)
            .put("categoryid", 0)
        val body = JSONObject()
            .put("appid", LITE_APP_ID.toInt())
            .put("mid", device.mid)
            .put("clientver", LITE_CLIENT_VERSION.toInt())
            .put("platform", "android")
            .put("clienttime", now)
            .put("userid", sessionRepository.session()?.userId ?: 0)
            .put("module_id", 1)
            .put("page", 1)
            .put("pagesize", 30)
            .put("key", md5("${LITE_APP_ID}LnT6xpN3khm36zse0QzvmgTZ3waWdRSA${LITE_CLIENT_VERSION}$now"))
            .put("special_recommend", special)
            .put("req_multi", 1)
            .put("retrun_min", 5)
            .put("return_special_falg", 1)
            .toString()
        val response = request(
            baseUrl = "https://gateway.kugou.com",
            path = "/v2/special_recommend",
            customParams = emptyMap(),
            signType = SignType.ANDROID,
            method = "POST",
            body = body,
            headers = mapOf("x-router" to "specialrec.service.kugou.com"),
            clienttime = now,
        )
        extractList(response).mapNotNull(::mapPlaylist).distinctBy { it.id }
    }

    private enum class SignType { WEB, ANDROID, NONE }

    private fun request(
        baseUrl: String,
        path: String,
        customParams: Map<String, String>,
        signType: SignType,
        method: String = "GET",
        body: String = "",
        headers: Map<String, String> = emptyMap(),
        acceptedErrorCodes: Set<Int> = emptySet(),
        clearDefaultParams: Boolean = false,
        allowBusinessError: Boolean = false,
        clienttime: Long? = null,
        sessionSnapshot: KugouSession? = null,
        responseDecoder: ((ByteArray) -> String)? = null,
        omitCredentials: Boolean = false,
    ): JSONObject {
        // 酷狗校验 query 与 body 的 clienttime 必须一致；跨秒会导致 "err signature"，
        // 所以携带 clienttime/key 的 POST body 要把同一秒传进来。
        val now = (clienttime ?: (System.currentTimeMillis() / 1000L)).toString()
        val session = if (omitCredentials) null else sessionSnapshot ?: sessionRepository.session()
        val requestDfid = customParams["dfid"]?.takeIf(String::isNotBlank) ?: device.dfid
        val baseParams = linkedMapOf<String, String>().apply {
            if (!clearDefaultParams) {
                put("dfid", requestDfid)
                put("mid", device.mid)
                put("uuid", "-")
                put("appid", LITE_APP_ID)
                put("clientver", LITE_CLIENT_VERSION)
                put("clienttime", now)
                session?.let {
                    put("token", it.token)
                    put("userid", it.userId.toString())
                }
            }
        }
        val params = baseParams.apply { putAll(customParams) }
        val signature = when (signType) {
            SignType.WEB -> md5("NVPh5oo715z5DIWAeQlhMDsWXXQV4hwt" + sortedWebParams(params) + "NVPh5oo715z5DIWAeQlhMDsWXXQV4hwt")
            SignType.ANDROID -> md5("LnT6xpN3khm36zse0QzvmgTZ3waWdRSA" + sortedAndroidParams(params) + body + "LnT6xpN3khm36zse0QzvmgTZ3waWdRSA")
            SignType.NONE -> null
        }
        if (signature != null) params["signature"] = signature
        val url = baseUrl.toHttpUrl().newBuilder().addPathSegments(path.trimStart('/')).apply {
            params.forEach { (key, value) -> addQueryParameter(key, value) }
        }.build()
        val request = Request.Builder().url(url).apply {
            header("User-Agent", "Android15-1070-11083-46-0-DiscoveryDRADProtocol-wifi")
            header("dfid", requestDfid)
            header("clienttime", params["clienttime"] ?: now)
            header("mid", device.mid)
            if (!omitCredentials) buildCookie(session, requestDfid).takeIf(String::isNotBlank)?.let { header("Cookie", it) }
            header("kg-rc", "1")
            header("kg-thash", "5d816a0")
            header("kg-rec", "1")
            header("kg-rf", "B9EDA08A64250DEFFBCADDEE00F8F25F")
            headers.forEach { (key, value) -> header(key, value) }
        }.method(
            method,
            when {
                method == "GET" || method == "HEAD" -> null
                body.isBlank() -> ByteArray(0).toRequestBody(null)
                else -> body.toRequestBody(headers.entries.firstOrNull { it.key.equals("Content-Type", true) }?.value?.toMediaType() ?: JSON_MEDIA_TYPE)
            },
        ).build()
        client.newCall(request).execute().use { response ->
            val bytes = response.body?.bytes() ?: ByteArray(0)
            // Cloud-list deletion returns encrypted binary, including encrypted business errors.
            val raw = bytes.toString(Charsets.UTF_8)
            val text = if (responseDecoder != null && !raw.trimStart().startsWith("{")) responseDecoder(bytes) else raw
            val parsed = runCatching { JSONObject(text) }.getOrNull()
            if (session != null && parsed != null && detectAuthExpired(parsed)) {
                Log.w(
                    "SonaAuth",
                    "expire-hit path=$path http=${response.code} " +
                        "errorCode=${parsed.optInt("error_code", 0)} msg=${parsed.optString("msg").take(80)}",
                )
                SessionExpiryBus.notifyExpired()
                throw KugouAuthExpiredException()
            }
            check(response.isSuccessful) { "酷狗请求失败 ${response.code}: $text" }
            val json = parsed ?: JSONObject(text)
            val errorCode = json.optInt("error_code", 0)
            check(
                allowBusinessError ||
                (json.optInt("status", 1) != 0 && errorCode == 0) ||
                    (json.optString("status") == "success" && errorCode == 0) ||
                    errorCode in acceptedErrorCodes,
            ) { "酷狗业务错误: $text" }
            return json
        }
    }

    /** See [isAuthExpiredPayload]. Runs only on an already-parsed body; healthy payloads never reach it. */
    private fun detectAuthExpired(json: JSONObject): Boolean =
        isAuthExpiredPayload(json.optInt("error_code", 0), json.optString("msg"))

    private fun sortedWebParams(params: Map<String, String>) = params.entries.sortedBy { it.key }.joinToString("") { "${it.key}=${it.value}" }
    private fun sortedAndroidParams(params: Map<String, String>) = params.entries.sortedBy { it.key }.joinToString("") { "${it.key}=${it.value}" }

    private fun extractList(root: JSONObject): List<JSONObject> {
        val data = root.optJSONObject("data")
        val info = root.optJSONObject("info")
        val songs = data?.optJSONObject("songs")
        val candidates = listOfNotNull(
            root.optJSONArray("data"),
            data?.optJSONArray("special_list"),
            data?.optJSONArray("list"),
            data?.optJSONArray("info"),
            data?.optJSONArray("song_list"),
            data?.optJSONArray("songlist"),
            data?.optJSONArray("history"),
            data?.optJSONArray("records"),
            data?.optJSONArray("play_history"),
            data?.optJSONArray("songs"),
            data?.optJSONArray("lists"),
            data?.optJSONArray("candidates"),
            songs?.optJSONArray("list"),
            songs?.optJSONArray("songs"),
            info?.optJSONArray("list"),
            info?.optJSONArray("songs"),
            root.optJSONArray("special_list"),
            root.optJSONArray("list"),
            root.optJSONArray("info"),
            root.optJSONArray("song_list"),
            root.optJSONArray("songlist"),
            root.optJSONArray("history"),
            root.optJSONArray("records"),
            root.optJSONArray("play_history"),
            root.optJSONArray("songs"),
            root.optJSONArray("lists"),
            root.optJSONArray("candidates"),
        )
        val array = candidates.firstOrNull() ?: return emptyList()
        return buildList {
            repeat(array.length()) { index -> array.optJSONObject(index)?.let(::add) }
        }
    }

    private fun extractFirstObject(root: JSONObject): JSONObject? {
        val record = root.optJSONObject("data") ?: root.optJSONObject("info") ?: root
        val listCandidates = listOf(
            record.optJSONArray("list"),
            record.optJSONArray("info"),
            record.optJSONArray("data"),
            record.optJSONArray("song_list"),
            record.optJSONArray("songs"),
        )
        for (candidate in listCandidates) {
            candidate?.optJSONObject(0)?.let { return it }
        }
        return record
    }

    private fun extractPlaylistTrackList(root: JSONObject): List<JSONObject> {
        val keys = listOf("data", "info", "list", "lists", "songs", "songlist", "items")
        fun findArray(value: Any?, depth: Int): JSONArray? {
            if (depth > 4) return null
            return when (value) {
                is JSONArray -> value
                is JSONObject -> {
                    for (key in keys) {
                        if (!value.has(key)) continue
                        findArray(value.opt(key), depth + 1)?.let { return it }
                    }
                    null
                }
                else -> null
            }
        }
        return findArray(root, 0).asObjectList()
    }

    private fun JSONArray?.asObjectList(): List<JSONObject> {
        val array = this ?: return emptyList()
        return buildList {
            repeat(array.length()) { index -> array.optJSONObject(index)?.let(::add) }
        }
    }

    private fun mapSong(record: JSONObject): com.sona.music.model.Song? {
        val nestedInfo = record.optJSONObject("info")
        val source = nestedInfo?.takeIf {
            firstString(record, "SongName", "FileName", "songname", "audio_name", "filename", "name").isBlank() &&
                firstString(it, "SongName", "FileName", "songname", "audio_name", "filename", "name").isNotBlank()
        } ?: record
        val artists = SongArtists.read(source).map { it.copy(artworkUrl = normalizeCover(it.artworkUrl.orEmpty())) }
        val base = source.optJSONObject("base")
        val audio = source.optJSONObject("audio_info")
        val album = source.optJSONObject("album_info") ?: source.optJSONObject("albuminfo")
        val trans = source.optJSONObject("trans_param")
            ?: source.optJSONObject("copyright")?.optJSONObject("trans_param_departed")
        val rawTitle = firstString(source, "SongName", "FileName", "songname", "audio_name", "filename", "name")
            .ifBlank { firstString(base, "audio_name", "songname") }
            .ifBlank { firstString(audio, "audio_name", "filename", "songname", "name") }
        if (rawTitle.isBlank()) return null
        val parsedFromTitle = parseFilename(rawTitle)
        val artist = artists.joinToString(", ") { it.name }
            .ifBlank { firstArtistName(source) }
            .ifBlank { audio?.let(::firstArtistName).orEmpty() }
            .ifBlank { firstString(source, "SingerName", "author_name", "singername", "singer", "AuthorName") }
            .ifBlank { firstString(base, "author_name", "AuthorName") }
            .ifBlank { firstString(audio, "author_name", "singername") }
            .ifBlank { parsedFromTitle.first }
            .ifBlank { "未知歌手" }
        val hash = firstString(source, "FileHash", "hash", "hash_128")
            .ifBlank { firstString(base, "hash", "hash_128") }
            .ifBlank { firstString(audio, "hash", "hash_128") }
        val mixId = firstLong(source, "MixSongID", "mixsongid", "album_audio_id").takeIf { it > 0 }
            ?: firstLong(base, "mixsongid", "album_audio_id").takeIf { it > 0 }
            ?: firstLong(audio, "album_audio_id", "mixsongid").takeIf { it > 0 }
        // audio_id is not album_audio_id: never send it to the metadata completion endpoint.
        val id = mixId ?: firstLong(source, "audio_id", "Audioid").takeIf { it > 0 }
            ?: firstLong(base, "audio_id").takeIf { it > 0 }
            ?: firstLong(audio, "audio_id").takeIf { it > 0 }
        val durationSeconds = firstLong(source, "Duration", "time_length").takeIf { it > 0 }
            ?: (firstLong(source, "timelen", "timelength", "duration").takeIf { it > 0 }
                ?: firstLong(audio, "timelength", "duration_128", "duration")) / 1000L
        val albumName = firstString(source, "AlbumName", "album_name", "albumname")
            .ifBlank { firstString(album, "album_name", "albumname", "name") }
            .ifBlank { firstString(base, "album_name", "albumname") }
            .ifBlank { firstString(audio, "album_name", "albumname") }
        val albumArtist = firstString(source, "album_author_name", "album_singer", "album_artist", "album_author")
            .ifBlank { firstString(album, "author_name", "singername", "singer", "artist_name") }
            .ifBlank { artist }
        val releaseDate = normalizeDate(
            firstString(source, "publish_time", "publish_date", "publishtime", "release_date", "releaseDate", "publish")
                .ifBlank { firstString(album, "publish_time", "publish_date", "publishtime", "release_date", "time") },
        )
        val albumDescription = firstString(
            album,
            "intro",
            "description",
            "album_intro",
            "desc",
            "brief",
            "recommend_reason",
        ).ifBlank {
            firstString(source, "album_intro", "intro", "description", "desc")
        }
        val cover = firstString(source, "Image", "album_sizable_cover", "sizable_cover", "cover", "pic", "img")
            .ifBlank { firstString(trans, "union_cover") }
            .ifBlank { firstString(album, "sizable_cover", "cover") }
            .ifBlank { firstString(audio, "img", "cover", "sizable_cover") }
        val stableId = id?.toString() ?: hash.takeIf(String::isNotBlank) ?: "$artist-$rawTitle"
        return com.sona.music.model.Song(
            id = stableId,
            title = cleanupSongText(parsedFromTitle.second.ifBlank { rawTitle.substringAfter(" - ", rawTitle) }),
            artist = cleanupSongText(artist),
            album = albumName,
            duration = formatDuration(durationSeconds),
            accent = paletteColor(stableId),
            hash = hash,
            qualityHashes = extractQualityHashes(source, audio),
            artists = artists,
            artistId = artists.firstOrNull { it.id > 0 }?.id
                ?: firstLong(source, "author_id", "AuthorId", "singer_id", "singerid").takeIf { it > 0 }
                ?: firstLong(audio, "author_id", "AuthorId", "singer_id", "singerid"),
            albumId = firstLong(source, "AlbumID", "AlbumId", "album_id", "albumid")
                .takeIf { it > 0 }
                ?: firstLong(album, "id", "album_id", "albumid").takeIf { it > 0 }
                ?: firstLong(base, "album_id", "albumid").takeIf { it > 0 }
                ?: firstLong(audio, "album_id", "albumid"),
            albumArtist = cleanupSongText(albumArtist),
            releaseDate = releaseDate,
            albumDescription = albumDescription,
            mixSongId = mixId ?: 0,
            artworkUrl = normalizeCover(cover),
            addedAt = firstTimestamp(record, "add_time", "addtime", "collect_time", "collecttime", "listen_time", "last_play_time", "lastplaytime")
                .takeIf { it > 0 }
                ?: firstTimestamp(source, "add_time", "addtime", "collect_time", "collecttime", "listen_time", "last_play_time", "lastplaytime"),
        )
    }

    private fun mapHistorySong(record: JSONObject): com.sona.music.model.Song? {
        val song = mapSong(record.optJSONObject("info") ?: record) ?: return null
        val playedAt = firstTimestamp(
            record,
            "ot",
            "play_time",
            "played_time",
            "last_play_time",
            "listen_time",
            "time",
        )
        return song.copy(addedAt = playedAt)
    }

    private fun mapPlaylist(record: JSONObject): com.sona.music.model.Playlist? {
        val extra = record.optJSONObject("extra")
        val id = firstString(record, "specialid", "listid", "global_collection_id", "id")
            .ifBlank { firstString(extra, "specialid", "global_collection_id") }
        val title = firstString(record, "specialname", "special_name", "name", "title")
        if (id.isBlank() || title.isBlank()) return null
        val cover = firstString(record, "flexible_cover", "pic", "imgurl", "img", "image_url", "cover", "sizable_cover")
        return com.sona.music.model.Playlist(
            id = id,
            title = title,
            subtitle = firstString(record, "intro", "description", "recommend_reason", "publishtime").ifBlank { "酷狗推荐歌单" },
            songCount = firstLong(record, "songcount", "song_count", "count").toInt(),
            kind = if (record.optInt("is_def") in 1..2 || record.optInt("is_default") == 1)
                com.sona.music.model.PlaylistKind.LIKED else com.sona.music.model.PlaylistKind.CREATED,
            accent = paletteColor(id),
            artworkUrl = normalizeCover(cover),
            description = firstString(record, "intro", "description", "recommend_reason", "special_desc", "desc"),
            createdAt = firstLong(record, "ctime", "create_time", "createtime", "add_time", "publishtime"),
            updatedAt = firstLong(record, "mtime", "update_time", "updatetime", "modify_time"),
            createdDate = normalizeDate(firstString(record, "publishtime", "publish_time", "create_date", "createdate")),
            updatedDate = normalizeDate(firstString(record, "update_date", "updatedate", "modify_date")),
            creatorName = firstString(record, "nickname", "username", "user_name", "author_name", "list_create_username"),
            tags = firstStringList(record, "tags", "tag", "tagname", "tag_names", "class_name").take(4),
            playCount = firstLong(record, "play_count", "playcount", "play_cnt", "total_play_count", "heat"),
            collectCount = firstLong(record, "collect_count", "collectcount", "collect_num", "collectcnt"),
            listId = firstString(record, "listid", "specialid").ifBlank { firstString(extra, "specialid") },
            globalCollectionId = firstString(record, "global_collection_id", "gid").ifBlank { firstString(extra, "global_collection_id", "global_special_id", "specialid") },
            listCreateGid = firstString(record, "list_create_gid", "global_collection_id", "gid", "specialid")
                .ifBlank { firstString(extra, "global_collection_id", "global_special_id", "specialid") },
            listCreateUserId = firstLong(record, "list_create_userid", "userid", "suid")
                .takeIf { it > 0 } ?: firstLong(extra, "list_create_userid"),
            listCreateListId = firstLong(record, "list_create_listid", "specialid"),
            source = firstLong(record, "source").takeIf { it > 0 }?.toInt() ?: 1,
        )
    }

    private fun mapUserPlaylist(record: JSONObject, userId: Long): com.sona.music.model.Playlist? {
        val id = firstString(record, "listid", "specialid", "global_collection_id", "id")
        val title = firstString(record, "name", "specialname", "title")
        if (id.isBlank() || title.isBlank()) return null
        val creatorId = firstLong(record, "list_create_userid", "userid")
        val source = record.optInt("source", 1)
        val isDefault = record.optInt("is_def") in 1..2 || record.optInt("is_default") == 1
        val kind = when {
            isDefault -> com.sona.music.model.PlaylistKind.LIKED
            source == 2 -> com.sona.music.model.PlaylistKind.FAVORITE
            creatorId == userId -> com.sona.music.model.PlaylistKind.CREATED
            else -> com.sona.music.model.PlaylistKind.COLLECTED
        }
        val description = firstString(record, "intro", "description", "list_intro", "special_desc", "desc")
        return com.sona.music.model.Playlist(
            id = id,
            title = title,
            subtitle = firstString(record, "intro", "description", "nickname", "list_create_username")
                .ifBlank { when (kind) {
                    com.sona.music.model.PlaylistKind.LIKED -> "我喜欢"
                    com.sona.music.model.PlaylistKind.CREATED -> "创建歌单"
                    com.sona.music.model.PlaylistKind.FAVORITE -> "收藏"
                    com.sona.music.model.PlaylistKind.COLLECTED -> "收藏歌单"
                } },
            songCount = firstLong(record, "song_count", "songcount", "count").toInt(),
            kind = kind,
            accent = paletteColor(id),
            artworkUrl = normalizeCover(firstString(record, "pic", "imgurl", "img", "cover")),
            description = description,
            createdAt = firstLong(record, "ctime", "create_time", "createtime", "list_create_time", "add_time"),
            updatedAt = firstLong(record, "mtime", "update_time", "updatetime", "modify_time", "list_update_time"),
            createdDate = normalizeDate(firstString(record, "create_date", "createdate", "list_create_date")),
            updatedDate = normalizeDate(firstString(record, "update_date", "updatedate", "list_update_date")),
            creatorName = firstString(record, "nickname", "username", "user_name", "list_create_username"),
            tags = firstStringList(record, "tags", "tag", "tagname", "tag_names", "class_name").take(4),
            playCount = firstLong(record, "play_count", "playcount", "play_cnt", "list_play_count", "heat"),
            collectCount = firstLong(record, "collect_count", "collectcount", "collect_num", "collectcnt"),
            listId = firstString(record, "listid", "specialid"),
            globalCollectionId = firstString(record, "global_collection_id", "gid", "specialid"),
            listCreateGid = firstString(record, "list_create_gid"),
            listCreateUserId = firstLong(record, "list_create_userid"),
            listCreateListId = firstLong(record, "list_create_listid"),
            source = source,
            accountUserId = userId,
        )
    }

    private fun firstStringList(record: JSONObject?, vararg keys: String): List<String> {
        if (record == null) return emptyList()
        for (key in keys) {
            val array = record.optJSONArray(key)
            if (array != null && array.length() > 0) {
                return buildList {
                    repeat(array.length()) { index ->
                        val item = array.opt(index)
                        val value = when (item) {
                            is JSONObject -> firstString(item, "name", "tag_name", "tagname", "title")
                            else -> item?.toString().orEmpty()
                        }.trim()
                        if (value.isNotBlank() && value != "null") add(value)
                    }
                }.distinct()
            }
            val raw = record.optString(key).trim()
            if (raw.isNotBlank() && raw != "null") {
                return raw.split(",", "，", "/", "、", "|")
                    .map { it.trim() }
                    .filter { it.isNotBlank() }
                    .distinct()
            }
        }
        return emptyList()
    }

    private fun firstString(record: JSONObject?, vararg keys: String): String {
        if (record == null) return ""
        for (key in keys) {
            val value = record.optString(key).trim()
            if (value.isNotBlank() && value != "null") return value
        }
        return ""
    }

    private fun normalizeDate(value: String): String {
        val raw = value.trim()
        if (raw.isBlank() || raw == "0" || raw.equals("null", ignoreCase = true) || raw.startsWith("0000-")) return ""
        Regex("""\d{4}[-/.]\d{1,2}[-/.]\d{1,2}""").find(raw)?.value?.let {
            return it.replace('/', '-').replace('.', '-')
        }
        Regex("""\d{4}[-/.]\d{1,2}""").find(raw)?.value?.let {
            return it.replace('/', '-').replace('.', '-')
        }
        Regex("""^\d{10}$""").find(raw)?.value?.toLongOrNull()?.let { seconds ->
            return java.time.Instant.ofEpochSecond(seconds)
                .atZone(java.time.ZoneId.systemDefault())
                .toLocalDate()
                .toString()
        }
        Regex("""^\d{13}$""").find(raw)?.value?.toLongOrNull()?.let { milliseconds ->
            return java.time.Instant.ofEpochMilli(milliseconds)
                .atZone(java.time.ZoneId.systemDefault())
                .toLocalDate()
                .toString()
        }
        return raw
    }

    private fun firstLong(record: JSONObject?, vararg keys: String): Long {
        if (record == null) return 0
        for (key in keys) {
            val value = record.optLong(key, 0)
            if (value > 0) return value
        }
        return 0
    }

    private fun firstTimestamp(record: JSONObject?, vararg keys: String): Long {
        if (record == null) return 0
        for (key in keys) {
            val raw = record.opt(key)?.toString()?.trim().orEmpty()
            if (raw.isBlank() || raw == "0" || raw.equals("null", ignoreCase = true)) continue
            raw.toLongOrNull()?.takeIf { it > 0 }?.let { value ->
                return if (value >= 100_000_000_000L) value / 1000L else value
            }
            val normalized = raw.replace('/', '-').replace('.', '-')
            val dateTime = listOf(
                java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"),
                java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"),
            ).firstNotNullOfOrNull { formatter ->
                runCatching { java.time.LocalDateTime.parse(normalized, formatter) }.getOrNull()
            }
            if (dateTime != null) return dateTime.atZone(java.time.ZoneId.systemDefault()).toEpochSecond()
            runCatching { java.time.LocalDate.parse(normalized) }.getOrNull()?.let { date ->
                return date.atStartOfDay(java.time.ZoneId.systemDefault()).toEpochSecond()
            }
        }
        return 0
    }

    private fun extractQualityHashes(record: JSONObject, audio: JSONObject?): Map<String, String> = buildMap {
        fun add(quality: String, value: String) {
            if (value.isNotBlank()) put(quality, value)
        }
        val goods = record.optJSONArray("relate_goods") ?: record.optJSONArray("relateGoods")
            ?: audio?.optJSONArray("relate_goods") ?: audio?.optJSONArray("relateGoods")
        if (goods != null) repeat(goods.length()) { index ->
            val item = goods.optJSONObject(index) ?: return@repeat
            val info = item.optJSONObject("info")
            val rawQuality = firstString(item, "quality", "Quality", "q")
                .ifBlank { firstString(info, "quality", "Quality", "q") }
                .lowercase()
            val level = firstLong(item, "level", "quality_level", "qualityLevel")
                .takeIf { it > 0 } ?: firstLong(info, "level", "quality_level", "qualityLevel")
            val quality = when {
                rawQuality in setOf("320", "hq") || level == 4L -> "320"
                rawQuality in setOf("flac", "sq") || level == 5L -> "flac"
                rawQuality in setOf("high", "hires", "hi-res", "res") || level == 6L -> "high"
                else -> rawQuality
            }
            add(quality, firstString(item, "hash", "Hash").ifBlank { firstString(info, "hash", "Hash") })
        }
        add("320", firstString(record, "hash_320").ifBlank { firstString(audio, "hash_320") })
        add("flac", firstString(record, "hash_flac").ifBlank { firstString(audio, "hash_flac") })
        add("high", firstString(record, "hash_high").ifBlank { firstString(audio, "hash_high") })
        add("320", firstString(record.optJSONObject("HQ"), "Hash", "hash"))
        add("flac", firstString(record.optJSONObject("SQ"), "Hash", "hash"))
        add("high", firstString(record.optJSONObject("Res") ?: record.optJSONObject("HiRes"), "Hash", "hash"))
    }

    private fun findFirstString(root: Any?, vararg keys: String): String {
        fun find(value: Any?): String {
            when (value) {
                is JSONObject -> {
                    for (key in keys) {
                        firstString(value, key).takeIf(String::isNotBlank)?.let { return it }
                    }
                    value.keys().forEach { key -> find(value.opt(key)).takeIf(String::isNotBlank)?.let { return it } }
                }
                is JSONArray -> repeat(value.length()) { index ->
                    find(value.opt(index)).takeIf(String::isNotBlank)?.let { return it }
                }
            }
            return ""
        }
        return find(root)
    }

    private fun findFirstLong(root: Any?, vararg keys: String): Long {
        fun find(value: Any?): Long {
            when (value) {
                is JSONObject -> {
                    for (key in keys) value.optLong(key, 0).takeIf { it > 0 }?.let { return it }
                    value.keys().forEach { key -> find(value.opt(key)).takeIf { it > 0 }?.let { return it } }
                }
                is JSONArray -> repeat(value.length()) { index ->
                    find(value.opt(index)).takeIf { it > 0 }?.let { return it }
                }
            }
            return 0
        }
        return find(root)
    }

    private fun extractVipMembership(
        root: JSONObject?,
        productType: String,
        displayName: String,
    ): KugouVipMembership? {
        fun find(value: Any?): JSONObject? {
            when (value) {
                is JSONObject -> {
                    if (value.optString("product_type").equals(productType, ignoreCase = true)) return value
                    value.keys().forEach { key -> find(value.opt(key))?.let { return it } }
                }
                is JSONArray -> repeat(value.length()) { index -> find(value.opt(index))?.let { return it } }
            }
            return null
        }
        val item = find(root) ?: return null
        return KugouVipMembership(
            productType = productType,
            displayName = displayName,
            active = item.optInt("is_vip", 0) == 1,
            beginTime = item.optString("vip_begin_time"),
            endTime = item.optString("vip_end_time"),
        )
    }

    private fun firstArtistName(record: JSONObject): String {
        val arrays = listOf("Singers", "authors", "singerinfo").mapNotNull(record::optJSONArray)
        for (array in arrays) {
            val names = buildList {
                repeat(array.length()) { index ->
                    val item = array.optJSONObject(index) ?: return@repeat
                    firstString(item, "name", "AuthorName", "author_name", "singername", "singer").takeIf(String::isNotBlank)?.let(::add)
                }
            }
            if (names.isNotEmpty()) return names.joinToString(", ")
        }
        return ""
    }

    private fun parseFilename(value: String): Pair<String, String> {
        val clean = cleanupSongText(value)
        val split = listOf(" - ", "-").firstNotNullOfOrNull { marker ->
            clean.split(marker, limit = 2).takeIf { it.size == 2 && it[0].isNotBlank() && it[1].isNotBlank() }
        }
        return if (split != null) split[0].trim() to split[1].trim() else "" to clean
    }

    private fun cleanupSongText(value: String): String {
        val trimmed = value.trim()
        val extensions = listOf(".mp3", ".flac", ".wav", ".aac", ".m4a", ".ape")
        return extensions.fold(trimmed) { current, extension ->
            if (current.endsWith(extension, ignoreCase = true)) current.dropLast(extension.length) else current
        }.trim()
    }

    private fun buildCookie(session: KugouSession?, dfid: String = device.dfid): String = buildList {
        session?.let {
            add("token=${it.token}")
            add("userid=${it.userId}")
            if (it.t1.isNotBlank()) add("t1=${it.t1}")
            if (it.vipToken.isNotBlank()) add("vip_token=${it.vipToken}")
        }
        add("dfid=$dfid")
        add("KUGOU_API_MID=${device.mid}")
        add("KUGOU_API_GUID=${device.guid}")
        add("KUGOU_API_DEV=${device.dev}")
        add("KUGOU_API_MAC=${device.mac}")
    }.joinToString(";")

    /**
     * 专辑接口有时返回的是裸文件名（如 `cover: "20260319101420611881.jpg"`），
     * 直接交给 Coil 只会得到一张永远加载不出来的图，这里只保留真正的 URL。
     */
    private fun normalizeCover(value: String): String? = value
        .trim()
        .takeIf(String::isNotBlank)
        ?.replace("{size}", "400")
        ?.replace("http://", "https://")
        ?.replace("c1.kgimg.com", "imge.kugou.com")
        ?.let { if (it.startsWith("//")) "https:$it" else it }
        ?.takeIf { it.startsWith("https://") }

    private fun formatDuration(seconds: Long): String {
        val safe = seconds.coerceAtLeast(0)
        return "%02d:%02d".format(safe / 60, safe % 60)
    }

    private fun durationSeconds(value: String): Long {
        val parts = value.split(':').mapNotNull { it.toLongOrNull() }
        return when (parts.size) {
            2 -> parts[0] * 60 + parts[1]
            3 -> parts[0] * 3600 + parts[1] * 60 + parts[2]
            else -> 0
        }
    }

    private fun downloadLyric(id: String, accessKey: String, format: String): String {
        val lyric = request(
            baseUrl = "https://lyrics.kugou.com",
            path = "/download",
            customParams = mapOf(
                "ver" to "1",
                "client" to "pc",
                "id" to id,
                "accesskey" to accessKey,
                "fmt" to format,
                "charset" to "utf8",
            ),
            signType = SignType.NONE,
            clearDefaultParams = true,
        )
        val encoded = lyric.optString("content")
        check(encoded.isNotBlank()) { "暂无歌词" }
        val contentType = lyric.optInt("contenttype", -1)
        return if (format == "lrc" || contentType != 0) {
            String(Base64.decode(encoded, Base64.DEFAULT), Charsets.UTF_8)
        } else {
            decodeKrc(encoded)
        }
    }

    private fun parseLrc(value: String): List<com.sona.music.model.LyricLine> {
        val timeTag = Regex("\\[(\\d{1,2}):(\\d{1,2})(?:[.:](\\d{1,3}))?]")
        val parsed = value.lineSequence().flatMap { raw ->
            val tags = timeTag.findAll(raw).toList()
            val text = raw.replace(timeTag, "").trim()
            if (text.isBlank()) emptySequence() else tags.asSequence().map { match ->
                val minutes = match.groupValues[1].toLongOrNull() ?: 0L
                val seconds = match.groupValues[2].toLongOrNull() ?: 0L
                val fraction = match.groupValues.getOrNull(3).orEmpty()
                val millis = when (fraction.length) {
                    0 -> 0L
                    1 -> fraction.toLong() * 100
                    2 -> fraction.toLong() * 10
                    else -> fraction.take(3).toLong()
                }
                com.sona.music.model.LyricLine((minutes * 60 + seconds) * 1000 + millis, text)
            }
        }.sortedBy { it.timeMs }.toList()
        return parsed.groupBy { it.timeMs }.map { (timeMs, lines) ->
            com.sona.music.model.LyricLine(
                timeMs = timeMs,
                text = lines.first().text,
                translation = lines.drop(1).firstOrNull()?.text,
            )
        }.sortedBy { it.timeMs }
    }

    private fun parseKrc(value: String): List<com.sona.music.model.LyricLine> {
        val content = value
            .replace("\uFEFF", "")
            .replace("&apos;", "'")
            .replace("&quot;", "\"")
            .replace("&amp;", "&")
            .trim()
        if (content.isBlank()) return emptyList()

        val sourceLines = content.lineSequence().toList()
        val languageLyrics = sourceLines
            .firstOrNull { it.startsWith("[language:") }
            ?.let(::decodeKrcLanguageLine)
        val krcLine = Regex("^\\[(\\d+),(\\d+)](.*)$")
        val wordTag = Regex("<(\\d+),(\\d+),\\d+>([^<]*)")
        val parsed = mutableListOf<com.sona.music.model.LyricLine>()

        sourceLines.forEach { source ->
            val match = krcLine.find(source) ?: return@forEach
            val lineStart = match.groupValues[1].toLongOrNull() ?: 0L
            val lineDuration = match.groupValues[2].toLongOrNull() ?: 0L
            val body = match.groupValues[3]
            val words = wordTag.findAll(body).mapNotNull { word ->
                val text = word.groupValues[3]
                if (text.isBlank()) return@mapNotNull null
                com.sona.music.model.LyricWord(
                    text = text,
                    startOffsetMs = word.groupValues[1].toLongOrNull() ?: 0L,
                    durationMs = (word.groupValues[2].toLongOrNull() ?: 0L).coerceAtLeast(1L),
                )
            }.toMutableList()
            val estimated = words.isEmpty()
            val text = if (estimated) body.replace(Regex("<.*?>"), "").trim() else words.joinToString("") { it.text }.trim()
            if (text.isBlank()) return@forEach
            parsed += com.sona.music.model.LyricLine(
                timeMs = lineStart, text = text, words = words, wordsEstimated = estimated,
            )
        }

        return parsed.mapIndexed { index, line ->
            val translated = languageLyrics?.translation?.optJSONArray(index)
                ?.takeIf { it.length() > 0 }
                ?.optString(0)
                ?.trim()
                ?.takeIf(String::isNotBlank)
            val romanized = languageLyrics?.romanization?.optJSONArray(index)
                ?.takeIf { it.length() > 0 }
                ?.let { array ->
                    buildString {
                        for (itemIndex in 0 until array.length()) {
                            append(array.optString(itemIndex))
                        }
                    }.trim()
                }
                ?.takeIf(String::isNotBlank)
            val cleanLine = listOfNotNull(translated, romanized)
                .fold(line) { current, secondary -> stripTrailingSecondaryText(current, secondary) }
            cleanLine.copy(translation = translated, romanization = romanized)
        }.filter { it.text.isNotBlank() }.sortedBy { it.timeMs }
    }

    private fun stripTrailingSecondaryText(
        line: com.sona.music.model.LyricLine,
        secondary: String,
    ): com.sona.music.model.LyricLine {
        var remaining = secondary.replace(Regex("\\s+"), "")
        val words = line.words.toMutableList()
        while (remaining.isNotEmpty() && words.isNotEmpty()) {
            val last = words.last()
            val compact = last.text.replace(Regex("\\s+"), "")
            if (compact.isBlank()) {
                words.removeAt(words.lastIndex)
            } else if (remaining.endsWith(compact)) {
                remaining = remaining.dropLast(compact.length)
                words.removeAt(words.lastIndex)
            } else {
                break
            }
        }
        return if (words.size == line.words.size) line else line.copy(
            text = words.joinToString("") { it.text }.trim(),
            words = words,
        )
    }

    private data class KrcLanguageLines(
        val translation: JSONArray? = null,
        val romanization: JSONArray? = null,
    )

    private fun decodeKrcLanguageLine(line: String): KrcLanguageLines? = runCatching {
        val encoded = line.removePrefix("[language:").removeSuffix("]")
            .replace(Regex("[^A-Za-z0-9+/=]"), "")
        val padding = (4 - encoded.length % 4) % 4
        val decoded = String(Base64.decode(encoded + "=".repeat(padding), Base64.DEFAULT), Charsets.UTF_8)
        val root = JSONObject(decoded)
        val content = root.optJSONArray("content") ?: return@runCatching null
        var translation: JSONArray? = null
        var romanization: JSONArray? = null
        for (index in 0 until content.length()) {
            val section = content.optJSONObject(index) ?: continue
            when (section.optInt("type")) {
                0 -> romanization = section.optJSONArray("lyricContent")
                1 -> translation = section.optJSONArray("lyricContent")
            }
        }
        KrcLanguageLines(translation = translation, romanization = romanization)
    }.getOrNull()

    private fun decodeKrc(value: String): String {
        val encrypted = Base64.decode(value, Base64.DEFAULT)
        if (encrypted.size <= 4) return ""
        val key = byteArrayOf(64, 71, 97, 119, 94, 50, 116, 71, 81, 54, 49, 45, -50, -46, 110, 105)
        val payload = encrypted.copyOfRange(4, encrypted.size)
        payload.indices.forEach { index -> payload[index] = (payload[index].toInt() xor key[index % key.size].toInt()).toByte() }
        val inflater = Inflater()
        inflater.setInput(payload)
        val output = ByteArray(16 * 1024)
        return runCatching {
            val stream = ByteArrayOutputStream()
            while (!inflater.finished()) {
                val count = inflater.inflate(output)
                if (count <= 0) break
                stream.write(output, 0, count)
            }
            String(stream.toByteArray(), Charsets.UTF_8)
        }.getOrDefault("").also { inflater.end() }
    }

    private fun paletteColor(key: String): Long {
        val colors = longArrayOf(0xFF496A63, 0xFF49657A, 0xFF8D5A52, 0xFF575D70, 0xFF7A6650, 0xFF4B7062)
        return colors[(key.hashCode() and Int.MAX_VALUE) % colors.size]
    }

    private fun extractPlayableUrls(value: Any?): List<String> = buildList {
        fun visit(node: Any?) {
            when (node) {
                is JSONObject -> node.keys().forEach { key -> visit(node.opt(key)) }
                is JSONArray -> repeat(node.length()) { visit(node.opt(it)) }
                is String -> if (
                    (node.startsWith("https://") || node.startsWith("http://")) &&
                    !node.contains(".jpg") && !node.contains(".png")
                ) add(node)
            }
        }
        visit(value)
    }.distinct()

    private fun loginEnvelope(now: Long): JSONObject {
        val t2 = aesEncrypt(
            "${device.guid}|0f607264fc6318a92b9e13c65db7cd3c|${device.mac}|${device.dev}|$now",
            LITE_T2_KEY,
            LITE_T2_IV,
        )
        val t1 = aesEncrypt("|$now", LITE_T1_KEY, LITE_T1_IV)
        return JSONObject().put("t1", t1).put("t2", t2)
    }

    private fun saveEncryptedLogin(
        data: JSONObject,
        tempKey: String,
        accountHint: KugouLoginCandidate? = null,
    ): KugouSession {
        val decrypted = data.optString("secu_params").takeIf(String::isNotBlank)?.let {
            runCatching { JSONObject(aesDecrypt(it, md5(tempKey).take(32), md5(tempKey).takeLast(16))) }.getOrNull()
        }
        val token = decrypted?.optString("token").orEmpty().ifBlank { data.optString("token") }
        val userId = decrypted?.optLong("userid", 0)?.takeIf { it > 0 } ?: data.optLong("userid")
        check(token.isNotBlank() && userId > 0) { data.optString("error", data.optString("msg", "酷狗登录失败")) }
        val session = KugouSession(
            token = token,
            userId = userId,
            t1 = decrypted?.optString("t1").orEmpty().ifBlank { data.optString("t1") },
            vipToken = decrypted?.optString("vip_token").orEmpty().ifBlank { data.optString("vip_token") },
        )
        sessionRepository.saveSession(session)
        sessionRepository.saveAccount(
            KugouAccount(
                userId = userId,
                nickname = firstString(data, "username", "nickname", "name")
                    .ifBlank { accountHint?.nickname.orEmpty() }
                    .ifBlank { "酷狗用户" },
                avatarUrl = normalizeCover(
                    firstString(data, "pic", "avatar", "headimg").ifBlank { accountHint?.avatarUrl.orEmpty() },
                ).orEmpty(),
                vipLabel = firstString(data, "vip_type", "vip_label"),
            ),
        )
        return session
    }

    private fun loginByOpenPlatBlocking(code: String): KugouSession {
        val oauth = rawGetJson(
            "https://api.weixin.qq.com/sns/oauth2/access_token",
            mapOf(
                "secret" to WX_SECRET,
                "appid" to WX_APP_ID,
                "code" to code,
                "grant_type" to "authorization_code",
            ),
        )
        val accessToken = oauth.optString("access_token").ifBlank { error("微信授权信息获取失败") }
        val openId = oauth.optString("openid").ifBlank { error("微信 openid 为空") }
        val now = System.currentTimeMillis()
        val tempKey = randomString(16).lowercase()
        val encryptedParams = aesEncrypt(
            JSONObject().put("access_token", accessToken).toString(),
            md5(tempKey).take(32),
            md5(tempKey).takeLast(16),
        )
        val body = loginEnvelope(now).apply {
            put("dev", device.dev)
            put("force_login", 1)
            put("partnerid", 36)
            put("clienttime_ms", now)
            put("t3", "MCwwLDAsMCwwLDAsMCwwLDA=")
            put("openid", openId)
            put("params", encryptedParams)
            put("pk", rsaRawEncrypt(JSONObject().put("clienttime_ms", now).put("key", tempKey).toString()).uppercase())
        }.toString()
        val response = request(
            baseUrl = "https://gateway.kugou.com",
            path = "/v6/login_by_openplat",
            customParams = emptyMap(),
            signType = SignType.ANDROID,
            method = "POST",
            body = body,
            headers = mapOf("x-router" to "login.user.kugou.com"),
        )
        return saveEncryptedLogin(response.optJSONObject("data") ?: error("酷狗未返回登录数据"), tempKey)
    }

    private fun rawGetJson(url: String, params: Map<String, String>): JSONObject {
        val target = url.toHttpUrl().newBuilder().apply {
            params.forEach { (key, value) -> addQueryParameter(key, value) }
        }.build()
        val request = Request.Builder().url(target).header("User-Agent", "Mozilla/5.0").build()
        client.newCall(request).execute().use { response ->
            val body = response.body?.string().orEmpty()
            check(response.isSuccessful) { "请求失败 ${response.code}: $body" }
            return JSONObject(body)
        }
    }

    private fun aesEncrypt(value: String, key: String, iv: String): String {
        val cipher = Cipher.getInstance("AES/CBC/PKCS5Padding")
        cipher.init(
            Cipher.ENCRYPT_MODE,
            SecretKeySpec(key.toByteArray(Charsets.UTF_8), "AES"),
            IvParameterSpec(iv.toByteArray(Charsets.UTF_8)),
        )
        return cipher.doFinal(value.toByteArray(Charsets.UTF_8)).toHex()
    }

    private fun aesDecrypt(value: String, key: String, iv: String): String {
        val cipher = Cipher.getInstance("AES/CBC/PKCS5Padding")
        cipher.init(
            Cipher.DECRYPT_MODE,
            SecretKeySpec(key.toByteArray(Charsets.UTF_8), "AES"),
            IvParameterSpec(iv.toByteArray(Charsets.UTF_8)),
        )
        return cipher.doFinal(value.hexToBytes()).toString(Charsets.UTF_8)
    }

    private fun rsaRawEncrypt(value: String): String {
        val keyBytes = Base64.decode(LITE_RSA_PUBLIC_KEY, Base64.DEFAULT)
        val publicKey = KeyFactory.getInstance("RSA").generatePublic(X509EncodedKeySpec(keyBytes))
        val keyLength = 128
        val input = value.toByteArray(Charsets.UTF_8)
        require(input.size <= keyLength) { "RSA 登录参数过长" }
        val padded = ByteArray(keyLength)
        input.copyInto(padded)
        val cipher = Cipher.getInstance("RSA/ECB/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, publicKey)
        return cipher.doFinal(padded).toHex()
    }

    private fun signParamsKey(value: Long): String =
        md5("${LITE_APP_ID}LnT6xpN3khm36zse0QzvmgTZ3waWdRSA${LITE_CLIENT_VERSION}$value")

    private fun randomString(length: Int): String = buildString {
        val alphabet = "1234567890ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz"
        repeat(length) { append(alphabet.random()) }
    }

    private companion object {
        /** Returned by `receive_vip_listen_song` when today's claim already went through. */
        const val ALREADY_CLAIMED_ERROR_CODE = 131001
        const val LITE_APP_ID = "3116"
        const val LITE_CLIENT_VERSION = "11440"
        const val WX_APP_ID = "wx72b795aca60ad321"
        const val WX_SECRET = "33e486041e5e25729a4e3d2da7502f9a"
        const val LITE_T2_KEY = "fd14b35e3f81af3817a20ae7adae7020"
        const val LITE_T2_IV = "17a20ae7adae7020"
        const val LITE_T1_KEY = "5e4ef500e9597fe004bd09a46d8add98"
        const val LITE_T1_IV = "04bd09a46d8add98"
        val MAGIC_EFFECT_QUALITIES = setOf("piano", "acappella", "subwoofer", "ancient", "dj", "surnay")
        const val LITE_RSA_PUBLIC_KEY = "MIGfMA0GCSqGSIb3DQEBAQUAA4GNADCBiQKBgQDECi0Np2UR87scwrvTr72L6oO01rBbbBPriSDFPxr3Z5syug0O24QyQO8bg27+0+4kBzTBTBOZ/WWU0WryL1JSXRTXLgFVxtzIY41Pe7lPOgsfTCn5kZcvKhYKJesKnnJDNr5/abvTGf+rHG3YRwsCHcQ08/q6ifSioBszvb3QiwIDAQAB"
        val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()
    }
}

private fun md5(value: String): String = md5(value.toByteArray(Charsets.UTF_8)).toHex()
private fun md5(value: ByteArray): ByteArray = MessageDigest.getInstance("MD5").digest(value)
private fun sha1(value: String): String = MessageDigest.getInstance("SHA-1")
    .digest(value.toByteArray(Charsets.UTF_8))
    .toHex()
private fun ByteArray.toHex() = joinToString("") { "%02x".format(it) }
private fun String.hexToBytes(): ByteArray = chunked(2).map { it.toInt(16).toByte() }.toByteArray()

interface KugouGateway {
    suspend fun get(path: String, parameters: Map<String, String> = emptyMap()): String
    suspend fun claimDayVip(day: String): String =
        get(EchoKugouContract.CLAIM_DAY_VIP, mapOf("receive_day" to day))
    suspend fun upgradeDayVip(): String = get(EchoKugouContract.UPGRADE_DAY_VIP)
}

/**
 * Client for a self-hosted EchoMusic-compatible KuGouMusicApi endpoint. Direct official API calls
 * require EchoMusic's Android signing/encryption utilities and are intentionally not approximated.
 */
class EchoCompatibleKugouGateway(
    baseUrl: String,
    private val session: () -> KugouSession?,
    private val device: () -> KugouDevice?,
    private val client: OkHttpClient = OkHttpClient(),
) : KugouGateway {
    private val base = baseUrl.trimEnd('/').toHttpUrl()

    override suspend fun get(path: String, parameters: Map<String, String>): String =
        withContext(Dispatchers.IO) {
            val url = base.newBuilder().addPathSegments(path.trimStart('/')).apply {
                parameters.forEach { (key, value) -> addQueryParameter(key, value) }
            }.build()
            val request = Request.Builder().url(url).apply {
                buildAuthHeader(session(), device()).takeIf(String::isNotBlank)?.let {
                    header("Authorization", it)
                }
            }.build()
            client.newCall(request).execute().use { response ->
                val body = response.body?.string().orEmpty()
                check(response.isSuccessful) { "Kugou gateway ${response.code}: $body" }
                body
            }
        }

    internal fun buildAuthHeader(session: KugouSession?, device: KugouDevice?): String = buildList {
        session?.let {
            add("token=${it.token}")
            add("userid=${it.userId}")
            if (it.t1.isNotBlank()) add("t1=${it.t1}")
            if (it.vipToken.isNotBlank()) add("vip_token=${it.vipToken}")
        }
        device?.let {
            add("dfid=${it.dfid}")
            add("KUGOU_API_MID=${it.mid}")
            add("KUGOU_API_GUID=${it.guid}")
            add("KUGOU_API_DEV=${it.dev}")
            add("KUGOU_API_MAC=${it.mac}")
        }
    }.joinToString(";")
}

