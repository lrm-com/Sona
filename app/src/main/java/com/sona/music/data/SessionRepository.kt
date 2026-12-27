// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 lrm-com

package com.sona.music.data

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import java.math.BigInteger
import java.util.UUID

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

    fun clear() {
        clearSession()
        preferences.edit().clear().apply()
    }

    private fun loadVip(type: String, name: String) = KugouVipMembership(
        productType = type,
        displayName = name,
        active = preferences.getBoolean("${type}_active", false),
        beginTime = preferences.getString("${type}_begin", "").orEmpty(),
        endTime = preferences.getString("${type}_end", "").orEmpty(),
    )
}
