// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 lrm-com

package com.sona.music.ui.state

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.isActive

internal enum class LoadStatus { IDLE, LOADING, READY, FAILED, CANCELLED }

/** A successful empty value is READY too. Partial/cancelled/failed values are never cache hits. */
internal data class LoadSnapshot<T>(
    val data: T? = null,
    val status: LoadStatus = LoadStatus.IDLE,
    val error: String? = null,
) {
    val loading get() = status == LoadStatus.LOADING
    val initialLoading get() = data == null && status in setOf(LoadStatus.IDLE, LoadStatus.LOADING, LoadStatus.CANCELLED)
    val complete get() = status == LoadStatus.READY
}

/**
 * In-memory, page-instance-owned request state. Tokens protect every publication, not just
 * the final result: a cancelled HTTP call, refresh or account change cannot resurrect old data.
 * All mutations happen on the UI dispatcher. Only explicit invalidation changes [revision].
 */
internal class RetainedLoad<T> {
    var snapshot by mutableStateOf(LoadSnapshot<T>())
        private set
    var revision by mutableStateOf(0)
        private set
    private var generation = 0L
    private var holdVisibleDuringRequest = false

    fun begin(): Long? {
        if (snapshot.status !in setOf(LoadStatus.IDLE, LoadStatus.CANCELLED)) return null
        val token = ++generation
        // Refresh/resume is transactional: never shrink a retained 500-row list back to the
        // first 100 rows (which would clamp its scroll position). Fresh loads still stream pages.
        holdVisibleDuringRequest = snapshot.data != null
        snapshot = snapshot.copy(status = LoadStatus.LOADING, error = null)
        return token
    }

    fun publish(token: Long, value: T) {
        if (accepts(token) && !holdVisibleDuringRequest) snapshot = LoadSnapshot(value, LoadStatus.LOADING)
    }

    fun succeed(token: Long, value: T) {
        if (accepts(token)) snapshot = LoadSnapshot(value, LoadStatus.READY)
    }

    fun fail(token: Long, error: Throwable) {
        if (accepts(token)) snapshot = snapshot.copy(
            status = LoadStatus.FAILED,
            error = error.message?.takeIf { it.isNotBlank() } ?: "加载失败，请重试",
        )
    }

    fun cancel(token: Long) {
        if (accepts(token)) {
            snapshot = snapshot.copy(status = LoadStatus.CANCELLED, error = null)
            generation++ // even a non-cooperative late callback is no longer accepted
        }
    }

    fun cancelActive() {
        if (snapshot.loading) cancel(generation)
    }

    fun invalidate(clear: Boolean = false) {
        generation++
        snapshot = LoadSnapshot(data = if (clear) null else snapshot.data)
        revision++
    }

    fun accepts(token: Long) = generation == token && snapshot.status == LoadStatus.LOADING

    suspend fun load(block: suspend (publish: (T) -> Unit) -> T) {
        val token = begin() ?: return
        val requestContext = currentCoroutineContext()
        try {
            val value = block { partial ->
                // A cancelled request's callback may still be invoked by a third-party client.
                if (requestContext.isActive) publish(token, partial)
            }
            currentCoroutineContext().ensureActive()
            succeed(token, value)
        } catch (cancelled: CancellationException) {
            cancel(token)
            throw cancelled
        } catch (error: Exception) {
            currentCoroutineContext().ensureActive()
            fail(token, error)
        } finally {
            if (accepts(token)) cancel(token)
        }
    }
}

/** Unlike runCatching, cancellation is control flow, never a visible network failure. */
internal suspend inline fun <T> cancellableResult(block: () -> T): Result<T> = try {
    val value = block()
    currentCoroutineContext().ensureActive()
    Result.success(value)
} catch (cancelled: CancellationException) {
    throw cancelled
} catch (error: Exception) {
    currentCoroutineContext().ensureActive()
    Result.failure(error)
}
