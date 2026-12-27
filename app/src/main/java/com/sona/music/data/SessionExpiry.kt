// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 lrm-com

package com.sona.music.data

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/** Thrown when KuGou reports that the stored login session is no longer valid. */
class KugouAuthExpiredException(message: String = "登录已过期，请重新登录") : Exception(message)

/** KuGou's "login session expired" error code — EchoMusic matches `error_code === 20018`. */
internal const val AUTH_EXPIRED_ERROR_CODE = 20018

/**
 * Mirrors EchoMusic's `checkAuthExpiration` (`request.ts:98-108`): only an already-parsed
 * payload counts, matching `error_code == 20018` or a `msg` containing "登录已过期".
 *
 * No HTTP status check and no raw-text substring scan: both produced false positives that
 * threw away healthy responses (e.g. a `duration: 200180` field matching "20018") and
 * popup-chained the login dialog on every app start.
 */
internal fun isAuthExpiredPayload(errorCode: Int, msg: String): Boolean =
    errorCode == AUTH_EXPIRED_ERROR_CODE || msg.contains("登录已过期")

/**
 * Broadcasts login expiry independently of the call stack.
 *
 * Most KuGou calls in this app are wrapped in runCatching, so an auth failure would
 * otherwise be swallowed and the user would only notice when playback keeps failing.
 *
 * Fires at most once per process: a false positive must not chain-popup until the user
 * gives up and taps "去登录". [reset] re-arms it after a successful login.
 */
object SessionExpiryBus {
    private val _tick = MutableStateFlow(0L)
    val tick: StateFlow<Long> = _tick.asStateFlow()

    private var notified = false

    @Synchronized
    fun notifyExpired() {
        if (notified) return
        notified = true
        _tick.update { it + 1 }
    }

    @Synchronized
    fun reset() {
        notified = false
    }
}
