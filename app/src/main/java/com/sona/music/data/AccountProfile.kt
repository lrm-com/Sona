// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 lrm-com

package com.sona.music.data

import org.json.JSONObject
import java.time.Instant
import java.time.LocalDate
import java.time.Period
import java.time.ZoneId

/** Optional server facts. Missing is not zero, and missing gender is not "private". */
data class AccountProfile(
    val gender: Int? = null,
    val level: Int? = null,
    val registeredAt: Long? = null,
    val listeningSeconds: Long? = null,
    val following: Long? = null,
    val fans: Long? = null,
    val visitors: Long? = null,
    val province: String = "",
    val city: String = "",
) {
    fun json(): JSONObject = JSONObject().put("gender", gender).put("level", level).put("registeredAt", registeredAt)
        .put("listeningSeconds", listeningSeconds).put("following", following).put("fans", fans)
        .put("visitors", visitors).put("province", province).put("city", city)

    companion object {
        fun fromJson(value: String?): AccountProfile = runCatching {
            val j = JSONObject(value.orEmpty())
            AccountProfile(j.numberOrNull("gender")?.toInt(), j.numberOrNull("level")?.toInt(), j.numberOrNull("registeredAt"),
                j.numberOrNull("listeningSeconds"), j.numberOrNull("following"), j.numberOrNull("fans"),
                j.numberOrNull("visitors"), j.optString("province"), j.optString("city"))
        }.getOrDefault(AccountProfile())
    }
}

internal fun JSONObject.numberOrNull(vararg keys: String): Long? = keys.firstNotNullOfOrNull { key ->
    opt(key)?.takeUnless { it == JSONObject.NULL || it is Boolean }?.toString()?.toDoubleOrNull()
        ?.takeIf { it.isFinite() && it >= 0 && it <= Long.MAX_VALUE.toDouble() }?.toLong()
}

/** Whitelisted profile fields only; grade.duration has a different meaning and is never merged. */
internal fun accountProfile(detail: JSONObject?, grade: JSONObject?, previous: AccountProfile = AccountProfile()): AccountProfile {
    fun records(j: JSONObject?): List<JSONObject> = if (j == null) emptyList() else
        listOfNotNull(j.optJSONObject("data"), j.optJSONObject("info"), j.optJSONObject("user_info"), j)
    val ds = records(detail)
    val gs = records(grade)
    fun number(vararg keys: String) = ds.firstNotNullOfOrNull { it.numberOrNull(*keys) }
    fun text(key: String, fallback: String) = ds.firstNotNullOfOrNull {
        if (!it.has(key) || it.isNull(key)) null else it.optString(key).trim().takeUnless { v -> v == "null" || v == "0" }.orEmpty()
    } ?: fallback
    val seconds = gs.firstNotNullOfOrNull { it.numberOrNull("d_sec") } ?: number("d_sec")
        ?: number("duration")?.takeIf { it <= Long.MAX_VALUE / 60 }?.times(60L)
    return AccountProfile(
        gender = number("gender", "sex")?.toInt()?.takeIf { it in 0..2 } ?: previous.gender,
        level = (gs.firstNotNullOfOrNull { it.numberOrNull("p_grade") } ?: number("p_grade"))?.toInt() ?: previous.level,
        registeredAt = number("rtime")?.takeIf { it > 0 } ?: previous.registeredAt,
        listeningSeconds = seconds ?: previous.listeningSeconds,
        following = number("follows", "follow_count") ?: previous.following,
        fans = number("fans", "fans_count") ?: previous.fans,
        visitors = number("hvisitors") ?: previous.visitors,
        province = text("province", previous.province), city = text("city", previous.city),
    )
}

internal fun accountAge(timestamp: Long?, now: LocalDate = LocalDate.now()): String {
    val start = timestamp?.takeIf { it > 0 }?.let {
        runCatching { Instant.ofEpochSecond(it).atZone(ZoneId.systemDefault()).toLocalDate() }.getOrNull()
    } ?: return "未提供"
    if (start > now) return "未提供"
    val age = Period.between(start, now)
    return when { age.years > 0 -> "${age.years} 年"; age.months > 0 -> "${age.months} 个月"; else -> "${age.days} 天" }
}

internal fun listeningDuration(seconds: Long?): String = when {
    seconds == null || seconds < 0 -> "未提供"
    seconds < 60 -> "$seconds 秒"
    else -> "${seconds / 3600} 小时 ${seconds % 3600 / 60} 分钟"
}
