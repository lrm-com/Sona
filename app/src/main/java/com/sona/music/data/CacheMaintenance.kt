package com.sona.music.data

import android.content.Context
import java.io.File

object CacheMaintenance {
    private const val AUDIO_CACHE_DIRECTORY = "sona_audio"
    private const val MIN_AUDIO_BUDGET_BYTES = 1024L * 1024L
    private val imageDirectoryNames = setOf("image_cache", "coil", "coil_cache")
    private val imageExtensions = setOf("jpg", "jpeg", "png", "webp", "gif", "avif")

    fun trimToLimit(context: Context, limitMb: Int) {
        val limitBytes = limitMb.coerceIn(256, 8192).toLong() * 1024L * 1024L
        val files = context.cacheDir.walkTopDown().filter(File::isFile).toList()
        var totalBytes = files.sumOf(File::length)
        if (totalBytes <= limitBytes) return

        val orderedCandidates = files
            .filterNot(::isAudioMetadataFile)
            .sortedWith(
                compareBy<File> { cachePriority(context.cacheDir, it) }
                    .thenBy(File::lastModified),
            )
        for (file in orderedCandidates) {
            if (totalBytes <= limitBytes) break
            val length = file.length()
            if (file.delete()) totalBytes -= length
        }
    }

    fun audioBudgetBytes(context: Context, limitMb: Int): Long {
        val limitBytes = limitMb.coerceIn(256, 8192).toLong() * 1024L * 1024L
        val nonAudioBytes = context.cacheDir.walkTopDown()
            .filter(File::isFile)
            .filterNot {
                it.relativeTo(context.cacheDir).invariantSeparatorsPath.substringBefore('/') == AUDIO_CACHE_DIRECTORY
            }
            .sumOf(File::length)
        return (limitBytes - nonAudioBytes).coerceAtLeast(MIN_AUDIO_BUDGET_BYTES)
    }

    private fun cachePriority(cacheRoot: File, file: File): Int {
        val relative = file.relativeTo(cacheRoot).invariantSeparatorsPath
        val topDirectory = relative.substringBefore('/')
        return when {
            topDirectory == AUDIO_CACHE_DIRECTORY -> 0
            topDirectory in imageDirectoryNames || file.extension.lowercase() in imageExtensions -> 1
            else -> 2
        }
    }

    private fun isAudioMetadataFile(file: File): Boolean {
        if (file.parentFile?.name != AUDIO_CACHE_DIRECTORY) return false
        return !file.name.endsWith(".v2.exo") && !file.name.endsWith(".v3.exo")
    }
}
