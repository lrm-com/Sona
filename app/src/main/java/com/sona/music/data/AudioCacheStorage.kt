// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 lrm-com

package com.sona.music.data

import android.content.Context
import java.io.File

/** Durable on-device audio cache. Android may reclaim cacheDir without warning. */
object AudioCacheStorage {
    const val DIRECTORY_NAME = "sona_audio"

    fun directory(context: Context): File = File(context.filesDir, DIRECTORY_NAME)

    /** Move the legacy Media3 cache as one unit so its index and span files remain consistent. */
    @Synchronized
    fun migrateLegacy(context: Context) {
        val legacy = File(context.cacheDir, DIRECTORY_NAME)
        val durable = directory(context)
        if (!legacy.exists() || durable.exists()) return
        durable.parentFile?.mkdirs()
        if (!legacy.renameTo(durable)) {
            runCatching {
                legacy.copyRecursively(durable, overwrite = false)
                legacy.deleteRecursively()
            }.onFailure {
                // Keep the complete legacy directory if copying could not finish.
                durable.deleteRecursively()
            }
        }
    }
}
