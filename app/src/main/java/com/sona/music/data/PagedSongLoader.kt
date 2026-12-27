// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 lrm-com

package com.sona.music.data

import android.util.Log
import com.sona.music.model.Song
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope

/**
 * echomusic `src/renderer/utils/PagedSongLoader.ts` 的 Kotlin 对应：
 * 先拉取第一页立即渲染，再并发补齐剩余页、按歌曲 id 去重追加，
 * 短页/空页/无新增即停止，最多 [maxPages] 页。
 */
class PagedSongLoader(
    private val fetchPage: suspend (page: Int, pageSize: Int) -> KugouDirectClient.SongPage,
    private val pageSize: Int = 200,
    private val concurrency: Int = 2,
    private val maxPages: Int = 50,
    private val onPageLoaded: (songs: List<Song>, phase: Phase, error: Throwable?) -> Unit,
) {
    enum class Phase { FIRST, REMAINING, DONE, FAILED }

    private val songs = mutableListOf<Song>()
    private val seen = mutableSetOf<String>()

    @Volatile
    private var aborted = false

    @Volatile
    private var failed = false

    /** 最近一次分页失败的异常（首页失败时用于展示错误）。 */
    @Volatile
    var lastError: Throwable? = null
        private set

    val loadedCount: Int get() = songs.size

    /** 是否所有分页都成功拉取（可用于决定是否写缓存）。 */
    val completed: Boolean get() = !failed && !aborted

    fun abort() {
        aborted = true
    }

    suspend fun run() {
        try {
            val first = fetch(1)
            if (aborted) return
            val page = first.getOrNull()
            if (page == null) {
                Log.w("SonaPagedLoader", "first page failed", first.exceptionOrNull())
                lastError = first.exceptionOrNull()
                fail()
                return
            }
            append(page.songs)
            emit(Phase.FIRST)
            if (!page.hasMore) {
                emit(Phase.DONE)
                return
            }
            loadRemaining()
            if (!aborted) emit(if (failed) Phase.FAILED else Phase.DONE)
        } catch (cancellation: CancellationException) {
            aborted = true
            throw cancellation
        }
    }

    private suspend fun loadRemaining() {
        var nextPage = 2
        while (!aborted && nextPage <= maxPages) {
            val batch = generateSequence(nextPage) { it + 1 }
                .take(concurrency)
                .takeWhile { it <= maxPages }
                .toList()
            if (batch.isEmpty()) return

            val results = coroutineScope {
                batch.map { page -> async { page to fetch(page) } }.awaitAll()
            }
            if (aborted) return

            for ((_, result) in results) {
                val page = result.getOrNull()
                if (page == null) {
                    Log.w("SonaPagedLoader", "page load failed; keeping ${songs.size} songs", result.exceptionOrNull())
                    lastError = result.exceptionOrNull()
                    fail()
                    return
                }
                val added = append(page.songs)
                if (aborted) return
                emit(Phase.REMAINING)
                if (!page.hasMore) return
                if (page.songs.isEmpty() || added == 0) {
                    lastError = IllegalStateException("分页未返回新增内容，列表尚未加载完整")
                    fail()
                    return
                }
            }
            nextPage += batch.size
        }
        if (!aborted) {
            lastError = IllegalStateException("已达到分页安全上限，列表尚未加载完整")
            fail()
        }
    }

    private suspend fun fetch(page: Int): Result<KugouDirectClient.SongPage> = try {
        Result.success(fetchPage(page, pageSize))
    } catch (cancellation: CancellationException) {
        throw cancellation
    } catch (error: Exception) {
        Result.failure(error)
    }

    private fun append(items: List<Song>): Int {
        var added = 0
        items.forEach { song ->
            if (seen.add(song.id)) {
                songs.add(song)
                added++
            }
        }
        return added
    }

    private fun fail() {
        failed = true
        emit(Phase.FAILED)
    }

    private fun emit(phase: Phase) {
        if (aborted && phase != Phase.FAILED) return
        onPageLoaded(songs.toList(), phase, lastError)
    }
}
