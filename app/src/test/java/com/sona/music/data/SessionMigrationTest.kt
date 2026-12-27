// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 lrm-com

package com.sona.music.data

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [30, 31, 36])
class SessionMigrationTest {
    @Test fun legacyTokensAreMovedAndLogoutRemovesBothCopies() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val legacy = context.getSharedPreferences("sona_kugou_session", Context.MODE_PRIVATE)
        val secret = context.getSharedPreferences("migration_fixture", Context.MODE_PRIVATE)
        legacy.edit().clear().putLong("user_id", 7L).putString("token", "legacy")
            .putString("t1", "t1").putString("vip_token", "vip").commit()
        secret.edit().clear().commit()
        val repository = SessionRepository(context, secret)
        assertEquals("legacy", repository.session()?.token)
        assertEquals("vip", repository.session()?.vipToken)
        assertFalse(legacy.contains("token"))
        assertFalse(legacy.contains("vip_token"))
        repository.clearSession()
        assertNull(repository.session())
        assertFalse(secret.contains("token"))
        repository.saveSession(KugouSession("next-token", 8L))
        repository.clear()
        assertNull(repository.session())
        assertFalse(secret.contains("token"))
    }
}
