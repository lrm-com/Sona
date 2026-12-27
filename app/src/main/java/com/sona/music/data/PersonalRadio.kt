// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 lrm-com

package com.sona.music.data

import com.sona.music.model.Song
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.atomic.AtomicLong

/** EchoMusic 4a641804 / server 514f870d personal_fm.js. These are recommendation modes, not playback speeds. */
enum class RadioMode(val wire: String, val label: String) {
    HEART("normal", "红心"), NICHE("small", "小众"), QUICK("peak", "速览");
    val title get() = "$label Radio"
    fun next() = entries[(ordinal + 1) % entries.size]
    companion object { fun fromWire(value: String?) = entries.firstOrNull { it.wire == value } ?: HEART }
}

data class RadioRecommendation(val song: Song, val curMark: String = "", val songId: String = "")
data class RadioTrack(val recommendation: RadioRecommendation, val occurrence: Long, val epoch: Long, val mode: RadioMode) {
    val song get() = recommendation.song
    val key get() = "$epoch:$occurrence"
}
data class RadioRequest(
    val mode: RadioMode,
    val action: String = "play",
    val track: RadioRecommendation? = null,
    val playtimeSeconds: Long? = null,
    val overplay: Boolean? = null,
    val remaining: Int = 0,
)
data class RadioChoice(val track: RadioTrack, val operation: Long, val fromHistory: Boolean = false, val reload: Boolean = false,
    val outgoing: RadioTrack? = null, val outgoingPositionMs: Long = 0L, val natural: Boolean = false)
data class RadioState(
    val accountId: Long? = null,
    val mode: RadioMode = RadioMode.HEART,
    val epoch: Long = 0,
    val current: RadioTrack? = null,
    val preview: RadioTrack? = null,
    val buffer: List<RadioTrack> = emptyList(),
    val history: List<RadioTrack> = emptyList(),
    val pending: RadioChoice? = null,
    val active: Boolean = false,
    val loading: Boolean = false,
    val error: String? = null,
    val rejected: String? = null,
    val retryKey: String? = null,
) {
    val busy get() = loading || pending != null
    val display get() = if (active) current ?: preview else preview ?: current
    val canResume get() = active && current != null && current.key != rejected
    val visibleCandidates get() = buffer.filter { it.key != display?.key }.take(3)
    val queue get() = (history + listOfNotNull(current) + buffer).distinctBy { songIdentity(it.song) }.distinctBy { it.song.id }.map { it.song }
}

/** Application-scoped radio state. The playback service commits a candidate only at media READY.
 * No player is created by preview/preload. Mode/account epochs reject late responses; outgoing
 * feedback is associated with an occurrence and its original mode/cur_mark, never a generic Song.
 */
class PersonalRadio(
    private val fetch: suspend (RadioRequest, Long) -> List<RadioRecommendation>,
    private val account: () -> Long?,
    private val restoreMode: (Long) -> RadioMode = { RadioMode.HEART },
    private val persistMode: (Long, RadioMode) -> Unit = { _, _ -> },
    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate),
) {
    private val lock = Any()
    private val ids = AtomicLong()
    private var operation = 0L
    private var lastPlayedPositionMs = 0L
    private var refillJob: Deferred<Unit>? = null
    private var refillEpoch = -1L
    private val feedback = linkedSetOf<String>()
    private val rejectedSongs = linkedSetOf<String>()
    private val mutable = MutableStateFlow(RadioState())
    val state = mutable.asStateFlow()

    fun setAccount(userId: Long?) = synchronized(lock) {
        if (mutable.value.accountId == userId) return@synchronized
        operation++
        feedback.clear()
        rejectedSongs.clear()
        lastPlayedPositionMs = 0L
        refillJob?.cancel()
        refillJob = null
        mutable.value = RadioState(accountId = userId, mode = userId?.let(restoreMode) ?: RadioMode.HEART,
            epoch = mutable.value.epoch + 1)
    }

    fun deactivate() = synchronized(lock) {
        operation++
        mutable.value = mutable.value.copy(active = false, pending = null, loading = false,
            preview = if (mutable.value.current?.key == mutable.value.rejected) mutable.value.buffer.firstOrNull()
                else mutable.value.current ?: mutable.value.preview)
    }

    fun leave(positionMs: Long, timelineSongId: String? = null) {
        mutable.value.current?.takeIf { mutable.value.active && it.key != mutable.value.rejected }?.let {
            report(it, "play", if (timelineSongId == null || timelineSongId == it.song.id) positionMs else lastPlayedPositionMs, false)
        }
        deactivate()
    }

    private fun current(epoch: Long, userId: Long) = mutable.value.epoch == epoch &&
        mutable.value.accountId == userId && account() == userId

    private fun wrap(songs: List<RadioRecommendation>, epoch: Long, mode: RadioMode): List<RadioTrack> =
        songs.filter { (it.song.hash.isNotBlank() || !it.song.streamUrl.isNullOrBlank()) && songIdentity(it.song) !in rejectedSongs }
            .distinctBy { songIdentity(it.song) }.distinctBy { it.song.id }.map { RadioTrack(it, ids.incrementAndGet(), epoch, mode) }

    suspend fun preview(mode: RadioMode = mutable.value.mode, force: Boolean = false): RadioTrack? {
        val userId = account() ?: return null
        setAccount(userId)
        val token: Long
        val epoch: Long
        val previous: RadioState
        synchronized(lock) {
            previous = mutable.value
            if (!force && mode == previous.mode && previous.buffer.isNotEmpty()) return previous.preview ?: previous.buffer.first()
            token = ++operation
            epoch = previous.epoch + 1
            mutable.value = previous.copy(mode = mode, epoch = epoch, loading = true, pending = null, error = null)
        }
        return try {
            val result = wrap(fetch(RadioRequest(mode, action = "login"), userId), epoch, mode)
            synchronized(lock) {
                if (!current(epoch, userId) || token != operation) return null
                check(result.isNotEmpty()) { "暂时没有可播放的电台推荐" }
                mutable.value = mutable.value.copy(preview = result.first(), buffer = result,
                    history = if (previous.mode == mode) previous.history else emptyList(), loading = false, error = null, retryKey = null)
                persistMode(userId, mode)
                result.first()
            }
        } catch (error: Exception) {
            synchronized(lock) {
                if (current(epoch, userId) && token == operation) {
                    // Restore coherent old mode/data, but don't undo a newer transport action.
                    mutable.value = previous.copy(loading = false, pending = null, error = if (error is CancellationException) null else error.message ?: "电台加载失败")
                }
            }
            if (error is CancellationException) throw error
            null
        }
    }

    private fun report(track: RadioTrack, action: String, positionMs: Long, natural: Boolean) {
        val snapshot = mutable.value
        val userId = snapshot.accountId ?: return
        if (account() != userId) return
        synchronized(lock) {
            if (action == "play" && "${track.key}:garbage" in feedback) return
            if (!feedback.add("${track.key}:$action")) return
            while (feedback.size > 128) feedback.remove(feedback.first())
        }
        scope.launch {
            try {
                val result = fetch(RadioRequest(track.mode, action, track.recommendation,
                    positionMs.coerceAtLeast(0L) / 1000L, action != "garbage" && natural,
                    if (mutable.value.mode == track.mode) mutable.value.buffer.size.coerceAtLeast(0) else 0), userId)
                synchronized(lock) {
                    if (current(snapshot.epoch, userId) && mutable.value.mode == track.mode) append(result)
                }
            } catch (error: Exception) {
                if (error is CancellationException) throw error
                synchronized(lock) {
                    if (current(snapshot.epoch, userId)) mutable.value = mutable.value.copy(
                        error = if (action == "garbage") "已跳过，偏好反馈未确认；不会重复上报" else "电台反馈未确认，现有候选仍可播放")
                }
            }
        }
    }

    /** Stop disliked audio in the service immediately; lack of a next candidate must not replay it. */
    fun notePosition(songId: String?, positionMs: Long) = synchronized(lock) {
        if (mutable.value.current?.song?.id == songId) lastPlayedPositionMs = positionMs.coerceAtLeast(0L)
    }

    fun completeCurrent(positionMs: Long) {
        mutable.value.current?.takeIf { mutable.value.active && it.key != mutable.value.rejected }?.let { report(it, "play", positionMs, true) }
    }

    fun rejectCurrent(positionMs: Long, timelineSongId: String? = null) {
        val track = synchronized(lock) {
            val s = mutable.value
            if (!s.active || !s.canResume) return
            val track = s.current ?: return
            rejectedSongs += songIdentity(track.song)
            while (rejectedSongs.size > 128) rejectedSongs.remove(rejectedSongs.first())
            mutable.value = s.copy(rejected = track.key, history = s.history.filterNot { sameSong(it.song, track.song) },
                buffer = s.buffer.filterNot { sameSong(it.song, track.song) })
            track
        }
        report(track, "garbage", if (timelineSongId == null || timelineSongId == track.song.id) positionMs else lastPlayedPositionMs, false)
    }

    suspend fun prepare(selectedKey: String? = null, previous: Boolean = false, positionMs: Long = 0L,
                        natural: Boolean = false, reload: Boolean = false, timelineSongId: String? = null): RadioChoice? {
        val userId = account() ?: return null
        setAccount(userId)
        if (mutable.value.busy) return null
        if (mutable.value.buffer.isEmpty() && !previous && !reload) {
            if (mutable.value.active) {
                val epoch = mutable.value.epoch
                synchronized(lock) { mutable.value = mutable.value.copy(loading = true, error = null) }
                try { refillTask()?.await() } finally {
                    synchronized(lock) { if (mutable.value.epoch == epoch) mutable.value = mutable.value.copy(loading = false) }
                }
                if (mutable.value.epoch != epoch) return null
                if (mutable.value.buffer.isEmpty()) {
                    synchronized(lock) { mutable.value = mutable.value.copy(error = "暂无下一首电台推荐，请稍后重试") }
                    return null
                }
            } else if (preview(force = true) == null) return null
        }
        val choice: RadioChoice
        synchronized(lock) {
            val s = mutable.value
            if (s.busy || s.accountId != userId) return null
            val wanted = selectedKey ?: s.retryKey.takeIf { !previous && !natural && !reload }
            val track = when {
                reload -> s.current?.takeIf { s.canResume }
                previous -> s.history.lastOrNull()
                wanted != null -> (s.buffer + s.history + listOfNotNull(s.current)).firstOrNull { it.key == wanted }
                else -> s.buffer.firstOrNull { it.key != s.rejected }
            } ?: return null
            if (track.key == s.rejected) return null
            val outgoing = s.current?.takeIf { s.active && !reload && it.key != track.key }
            choice = RadioChoice(track, ++operation, previous || s.history.any { it.key == track.key }, reload,
                outgoing, if (timelineSongId == null || outgoing?.song?.id == timelineSongId) positionMs else lastPlayedPositionMs, natural)
            mutable.value = s.copy(pending = choice, error = null, retryKey = null)
        }
        return choice
    }

    fun isPending(choice: RadioChoice): Boolean = synchronized(lock) {
        mutable.value.pending == choice && operation == choice.operation && account() == mutable.value.accountId
    }

    fun commit(choice: RadioChoice): Boolean = synchronized(lock) {
        if (!isPending(choice)) return false
        val s = mutable.value
        val old = s.current
        val history = when {
            choice.reload || old?.key == choice.track.key -> s.history
            choice.fromHistory -> s.history.takeWhile { it.key != choice.track.key }
            old != null && old.key != s.rejected && old.mode == s.mode -> (s.history + old).takeLast(30)
            else -> s.history
        }
        val forward = if (choice.fromHistory && old != null && old.key != s.rejected) listOf(old) else emptyList()
        val selected = if (choice.fromHistory || (!choice.reload && old?.key == choice.track.key))
            choice.track.copy(occurrence = ids.incrementAndGet()) else choice.track
        mutable.value = s.copy(current = selected, preview = selected, active = true, pending = null, retryKey = null, history = history,
            buffer = (forward + s.buffer).filterNot { sameSong(it.song, selected.song) }.distinctBy { songIdentity(it.song) }, rejected = null)
        if (!choice.reload) lastPlayedPositionMs = 0L
        choice.outgoing?.let { report(it, "play", choice.outgoingPositionMs, choice.natural) }
        prefetch()
        true
    }

    /** Update only the committed occurrence; never mutate a pending transport choice. */
    fun updateCurrentMetadata(key: String, song: com.sona.music.model.Song): Boolean = synchronized(lock) {
        val state = mutable.value
        val current = state.current ?: return false
        if (current.key != key || current.song.id != song.id || current.song.mixSongId != song.mixSongId) return false
        val updated = current.copy(recommendation = current.recommendation.copy(song = song))
        mutable.value = state.copy(current = updated, preview = if (state.preview?.key == key) updated else state.preview)
        true
    }

    fun fail(choice: RadioChoice, message: String) = synchronized(lock) {
        if (isPending(choice)) mutable.value = mutable.value.copy(pending = null, error = message, retryKey = choice.track.key)
    }

    private fun append(recommendations: List<RadioRecommendation>) {
        val s = mutable.value
        val excluded = listOfNotNull(s.current, s.pending?.track).map { songIdentity(it.song) }.toSet()
        // A feedback response can arrive while a stream is resolving. Keep the pending
        // candidate in the existing buffer until commit; only dedupe the incoming additions.
        val additions = wrap(recommendations, s.epoch, s.mode).filter { songIdentity(it.song) !in excluded }
        val next = (s.buffer + additions).filter { songIdentity(it.song) !in rejectedSongs }
            .distinctBy { songIdentity(it.song) }.distinctBy { it.song.id }.take(40)
        mutable.value = s.copy(buffer = next, preview = if (s.active) s.preview else next.firstOrNull() ?: s.preview)
    }

    private fun refillTask(): Deferred<Unit>? = synchronized(lock) {
        val snapshot = mutable.value
        val userId = snapshot.accountId ?: return null
        refillJob?.takeIf { !it.isCompleted && refillEpoch == snapshot.epoch }?.let { return it }
        refillEpoch = snapshot.epoch
        scope.async(start = CoroutineStart.LAZY) {
            try {
                val result = fetch(RadioRequest(snapshot.mode, remaining = snapshot.buffer.size), userId)
                synchronized(lock) { if (current(snapshot.epoch, userId)) append(result) }
            } catch (error: Exception) {
                if (error is CancellationException) throw error
                synchronized(lock) { if (current(snapshot.epoch, userId)) mutable.value = mutable.value.copy(error = "下一批电台推荐加载失败，可重试") }
            }
        }.also { refillJob = it }
    }

    fun prefetch() {
        if (mutable.value.buffer.size < 3) refillTask()?.start()
    }

    fun keyForSong(songId: String): String? = with(mutable.value) {
        (buffer + history + listOfNotNull(current)).firstOrNull { it.song.id == songId }?.key
    }
    fun close() { scope.cancel() }
}
