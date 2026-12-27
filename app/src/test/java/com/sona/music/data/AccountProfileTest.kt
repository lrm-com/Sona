// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 lrm-com

package com.sona.music.data

import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

class AccountProfileTest {
    @Test fun nullFactsAreNotManufacturedZerosOrPrivateGender() {
        val empty = accountProfile(null, null)
        assertNull(empty.gender); assertNull(empty.following); assertNull(empty.listeningSeconds)
        assertEquals("未提供", listeningDuration(null))
        assertEquals("未提供", accountAge(null))
        val zero = accountProfile(JSONObject("""{"gender":0,"follows":0,"duration":0,"p_grade":0}"""), null)
        assertEquals(0, zero.gender); assertEquals(0L, zero.following); assertEquals(0L, zero.listeningSeconds)
        assertEquals(0, zero.level)
    }

    @Test fun gradeSecondsWinButUnrelatedGradeDurationNeverOverwritesProfileMinutes() {
        val detail = JSONObject("""{"data":{"duration":90,"gender":2,"fans":4,"hvisitors":16,"province":"广东","city":"佛山"}}""")
        assertEquals(5_400L, accountProfile(detail, null).listeningSeconds)
        val profile = accountProfile(detail, JSONObject("""{"data":{"d_sec":3601,"duration":999999,"p_grade":6}}"""))
        assertEquals(3_601L, profile.listeningSeconds)
        assertEquals("1 小时 0 分钟", listeningDuration(profile.listeningSeconds))
        assertEquals(6, profile.level)
        assertEquals(profile, AccountProfile.fromJson(profile.json().toString()))
        assertEquals(5_400L, accountProfile(detail, JSONObject("""{"data":{"duration":999999}}""")).listeningSeconds)
    }

    @Test fun registrationUsesEpochSecondsAndCalendarYears() {
        val date = LocalDate.of(2020, 10, 25)
        val seconds = date.atStartOfDay(ZoneId.systemDefault()).toEpochSecond()
        assertEquals("5 年", accountAge(seconds, LocalDate.of(2026, 10, 24)))
        assertEquals("6 年", accountAge(seconds, LocalDate.of(2026, 10, 25)))
        assertEquals("未提供", accountAge(seconds, LocalDate.of(2019, 1, 1)))
    }
}
