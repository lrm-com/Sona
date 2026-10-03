package com.sona.music.data

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/** Thrown when KuGou reports that the stored login session is no longer valid. */
class KugouAuthExpiredException(message: String = "登录已过期，请重新登录") : Exception(message)

/**
 * Broadcasts login expiry independently of the call stack.
 *
 * Most KuGou calls in this app are wrapped in runCatching, so an auth failure would
 * otherwise be swallowed and the user would only notice when playback keeps failing.
 */
object SessionExpiryBus {
    private const val THROTTLE_MS = 5_000L

    private val _tick = MutableStateFlow(0L)
    val tick: StateFlow<Long> = _tick.asStateFlow()

    private var lastNotifiedAt = 0L

    @Synchronized
    fun notifyExpired() {
        val now = System.currentTimeMillis()
        if (now - lastNotifiedAt < THROTTLE_MS) return
        lastNotifiedAt = now
        _tick.update { it + 1 }
    }
}
