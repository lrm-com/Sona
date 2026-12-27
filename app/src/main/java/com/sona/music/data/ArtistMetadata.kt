// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 lrm-com

package com.sona.music.data

import com.sona.music.model.Song
import com.sona.music.model.SongArtist
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.sync.withPermit

/** Public metadata only. A canceled screen must not cancel another consumer's shared lookup. */
internal class ArtistMetadataCache(
    private val loader: suspend (Long) -> KugouArtistDetail?,
    private val now: () -> Long = System::currentTimeMillis,
    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO),
) {
    private data class Entry(val value: KugouArtistDetail?, val expiresAt: Long, val failure: Exception? = null)
    private val cache = LinkedHashMap<Long, Entry>(32, 0.75f, true)
    private val pending = mutableMapOf<Long, Deferred<KugouArtistDetail?>>()
    private val lock = Mutex()
    private val concurrency = Semaphore(3)

    suspend fun invalidate(id: Long) { lock.withLock { cache.remove(id) } }

    suspend fun get(id: Long): KugouArtistDetail? {
        if (id <= 0) return null
        val task = lock.withLock {
            cache[id]?.takeIf { it.expiresAt > now() }?.let { entry -> entry.failure?.let { throw it }; return entry.value }
            pending.getOrPut(id) {
                scope.async(start = CoroutineStart.LAZY) {
                    try {
                        val result = concurrency.withPermit { loader(id) }
                        lock.withLock {
                            // Empty success has a shorter lifetime than a real portrait.
                            cache[id] = Entry(result, now() + if (result?.artworkUrl.isNullOrBlank()) 15 * 60_000L else 24 * 60 * 60_000L)
                            while (cache.size > 256) cache.remove(cache.keys.first())
                        }
                        result
                    } catch (failure: Exception) {
                        if (failure is CancellationException) throw failure
                        lock.withLock {
                            cache[id] = Entry(null, now() + 30_000L, failure)
                            while (cache.size > 256) cache.remove(cache.keys.first())
                        }
                        throw failure
                    } finally {
                        lock.withLock { pending.remove(id) }
                    }
                }
            }
        }
        task.start()
        return task.await()
    }
}

/** Structured identities win over splitting display names (e.g. a band named AC/DC). */
internal fun songArtistIdentities(song: Song): List<SongArtist> {
    if (song.artists.isNotEmpty()) return song.artists.distinctBy {
        if (it.id > 0) "id:${it.id}" else "name:${it.name.lowercase()}"
    }
    val names = song.artist.split(" / ", "/", "、", "，", ",", "&", "＆", " feat. ", " ft. ")
        .map(String::trim).filter(String::isNotBlank).distinct()
    return names.map { SongArtist(if (names.size == 1) song.artistId else 0L, it) }
}

internal suspend fun completeArtistPortraits(
    song: Song,
    resolve: suspend (Song) -> Song,
    detail: suspend (Long) -> KugouArtistDetail?,
): List<SongArtist> = songArtistIdentities(song).map { original ->
    if (!original.artworkUrl.isNullOrBlank()) return@map original
    try {
        val identity = if (original.id > 0) original else {
            val resolved = resolve(song.copy(artist = original.name, artistId = 0L))
            resolved.artists.firstOrNull { it.id == resolved.artistId && it.id > 0 }
                ?: original.copy(id = resolved.artistId)
        }
        if (!identity.artworkUrl.isNullOrBlank()) identity else {
            val portrait = detail(identity.id)?.artworkUrl
            identity.copy(artworkUrl = portrait?.takeIf(String::isNotBlank))
        }
    } catch (error: Exception) {
        if (error is CancellationException) throw error
        original // Partial failure never replaces another artist's successful portrait.
    }
}
