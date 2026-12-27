// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 lrm-com

package com.sona.music.data

import android.content.Context
import java.io.File

/** Trims disposable cache files only. Media3 owns and evicts audio spans through its Cache API. */
object CacheMaintenance {
    private const val AUDIO_CACHE_DIRECTORY = AudioCacheStorage.DIRECTORY_NAME
    private const val CONTENT_CACHE_DIRECTORY = "sona_content"
    private const val MIN_AUDIO_BUDGET_BYTES = 1024L * 1024L
    private val imageDirectoryNames = setOf("image_cache", "coil", "coil_cache")
    private val imageExtensions = setOf("jpg", "jpeg", "png", "webp", "gif", "avif")

    fun trimToLimit(context: Context, limitMb: Int) {
        val limitBytes = limitMb.coerceIn(256, 8192).toLong() * 1024L * 1024L
        val files = context.cacheDir.walkTopDown().filter(File::isFile).toList()
        var totalBytes = files.sumOf(File::length)
        val durableBytes = AudioCacheStorage.directory(context).walkTopDown()
            .filter(File::isFile).sumOf(File::length) +
            File(context.noBackupFilesDir, CONTENT_CACHE_DIRECTORY).walkTopDown()
                .filter(File::isFile).sumOf(File::length)
        val temporaryBudget = (limitBytes - durableBytes).coerceAtLeast(0L)
        if (totalBytes <= temporaryBudget) return

        // Never delete SimpleCache span files directly: its index database must be updated by
        // SimpleCache.removeResource/removeSpan, or Media3 can report stale cache hits.
        val orderedCandidates = files
            .filterNot { it.relativeTo(context.cacheDir).invariantSeparatorsPath.substringBefore('/') == AUDIO_CACHE_DIRECTORY }
            .sortedWith(compareBy<File> { cachePriority(context.cacheDir, it) }.thenBy(File::lastModified))
        for (file in orderedCandidates) {
            if (totalBytes <= temporaryBudget) break
            val length = file.length()
            if (file.delete()) totalBytes -= length
        }
    }

    /** Budget passed to Media3's LRU evictor; persistent metadata and disposable files count too. */
    fun audioBudgetBytes(context: Context, limitMb: Int): Long {
        val limitBytes = limitMb.coerceIn(256, 8192).toLong() * 1024L * 1024L
        val disposableBytes = context.cacheDir.walkTopDown()
            .filter(File::isFile)
            .filterNot {
                it.relativeTo(context.cacheDir).invariantSeparatorsPath.substringBefore('/') == AUDIO_CACHE_DIRECTORY
            }
            .sumOf(File::length)
        val contentBytes = File(context.noBackupFilesDir, CONTENT_CACHE_DIRECTORY).walkTopDown()
            .filter(File::isFile).sumOf(File::length)
        return (limitBytes - disposableBytes - contentBytes).coerceAtLeast(MIN_AUDIO_BUDGET_BYTES)
    }

    private fun cachePriority(cacheRoot: File, file: File): Int {
        val relative = file.relativeTo(cacheRoot).invariantSeparatorsPath
        val topDirectory = relative.substringBefore('/')
        return when {
            topDirectory in imageDirectoryNames || file.extension.lowercase() in imageExtensions -> 0
            else -> 1
        }
    }
}
