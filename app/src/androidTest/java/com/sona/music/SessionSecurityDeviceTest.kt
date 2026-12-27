// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 lrm-com

package com.sona.music

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.sona.music.data.KugouSession
import com.sona.music.data.SessionRepository
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith

/** Real Android Keystore and migration, using test-only synthetic credentials. */
@RunWith(AndroidJUnit4::class)
class SessionSecurityDeviceTest {
    @Test fun migratesLegacyCredentialsAndStoresNoPlaintextInEitherPreferencesFile() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repository = SessionRepository(context)
        repository.clearSession()
        val legacy = context.getSharedPreferences("sona_kugou_session", Context.MODE_PRIVATE)
        legacy.edit().putString("token", "fixture-legacy-token").putString("t1", "fixture-t1")
            .putString("vip_token", "fixture-vip-token").putLong("user_id", 7L).commit()
        try {
            val migrated = SessionRepository(context).session()!!
            assertEquals("fixture-legacy-token", migrated.token)
            assertEquals("fixture-vip-token", migrated.vipToken)
            assertFalse(legacy.contains("token"))
            assertFalse(legacy.contains("vip_token"))
            val raw = context.getSharedPreferences("sona_session_secrets", Context.MODE_PRIVATE).all.toString()
            assertFalse(raw.contains("fixture-legacy-token"))
            assertFalse(raw.contains("fixture-vip-token"))
            repository.saveSession(KugouSession("fixture-new-token", 7))
            assertEquals("fixture-new-token", SessionRepository(context).session()?.token)
        } finally {
            repository.clearSession()
        }
    }
}
