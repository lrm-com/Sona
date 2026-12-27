// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 lrm-com

package com.sona.music.data

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AuthExpiredDetectionTest {
    @Test
    fun error20018CountsAsExpired() {
        assertTrue(isAuthExpiredPayload(20018, ""))
        assertTrue(isAuthExpiredPayload(AUTH_EXPIRED_ERROR_CODE, ""))
    }

    @Test
    fun expiredMessageCountsAsExpired() {
        assertTrue(isAuthExpiredPayload(0, "登录已过期"))
        assertTrue(isAuthExpiredPayload(152, "token 无效，登录已过期"))
    }

    @Test
    fun healthyPayloadsAreNeverExpired() {
        assertFalse(isAuthExpiredPayload(0, ""))
        assertFalse(isAuthExpiredPayload(0, "success"))
        assertFalse(isAuthExpiredPayload(1, "未登录"))
    }

    @Test
    fun unrelatedErrorCodesAreNotExpired() {
        assertFalse(isAuthExpiredPayload(20010, "get_union_vip 需要会员"))
        assertFalse(isAuthExpiredPayload(152, "Parameter Error"))
        assertFalse(isAuthExpiredPayload(401, ""))
    }

    @Test
    fun rawSubstringMatchesAreIgnored() {
        val duration = 200180L
        assertFalse(isAuthExpiredPayload(0, "duration=$duration"))
    }
}
