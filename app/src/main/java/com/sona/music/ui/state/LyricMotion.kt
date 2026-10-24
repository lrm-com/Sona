package com.sona.music.ui.state

import com.sona.music.model.LyricLine
import com.sona.music.model.LyricWord
import kotlin.math.sin
import kotlin.math.PI

/** Interpolate between player samples; a pause/seek replaces the anchor immediately. */
internal class LyricPlaybackClock {
    private var anchorMs = 0L
    private var anchorNanos = 0L
    private var playing = false
    fun update(positionMs: Long, running: Boolean, nowNanos: Long) {
        anchorMs = positionMs.coerceAtLeast(0L)
        anchorNanos = nowNanos
        playing = running
    }
    fun positionAt(nowNanos: Long): Long = anchorMs + if (playing) {
        // Don't run arbitrarily far ahead of a stalled/disconnected playback clock.
        ((nowNanos - anchorNanos).coerceAtLeast(0L) / 1_000_000L).coerceAtMost(180L)
    } else 0L
}

internal data class LyricDepth(val alpha: Float, val scale: Float, val blurStep: Int)
internal fun lyricDepth(distance: Float, active: Boolean, browsing: Boolean, fade: Boolean, distant: Boolean, blur: Boolean): LyricDepth {
    if (active) return LyricDepth(1f, 1f, 0)
    if (browsing) return LyricDepth(0.88f, 1f, 0)
    val d = distance.coerceIn(0f, 1f)
    return LyricDepth(
        alpha = (0.74f - d * if (fade) 0.50f else 0.28f).coerceAtLeast(0.24f),
        scale = 1f - d * if (distant) 0.12f else 0.035f,
        blurStep = if (blur) ((d - 0.30f).coerceAtLeast(0f) * 6f).toInt().coerceIn(0, 4) else 0,
    )
}

internal data class TimedTextRange(val start: Int, val end: Int, val word: LyricWord)

/** Keep the actual paragraph (spaces, punctuation, ligatures, wrapping) intact. No fake timing. */
internal fun timedTextRanges(line: LyricLine): List<TimedTextRange> {
    var cursor = 0
    val result = mutableListOf<TimedTextRange>()
    for (word in line.words) {
        val text = word.text.trim()
        if (text.isEmpty()) continue
        val start = line.text.indexOf(text, cursor)
        if (start < 0) return emptyList()
        val end = start + text.length
        result += TimedTextRange(start, end, word)
        cursor = end
    }
    return result
}

internal fun lyricWordProgress(word: LyricWord, elapsedMs: Long): Float =
    ((elapsedMs - word.startOffsetMs).toFloat() / word.durationMs.coerceAtLeast(1L)).coerceIn(0f, 1f)

internal fun longNoteEmphasis(word: LyricWord, progress: Float): Float =
    if (word.durationMs < 900L) 0f else sin(PI * progress.coerceIn(0f, 1f)).toFloat().coerceAtLeast(0f)

/** Only real word endings can establish an instrumental gap; LRC line durations aren't invented. */
internal fun lyricGapRemaining(lyrics: List<LyricLine>, positionMs: Long): Long? {
    val nextIndex = lyrics.indexOfFirst { it.timeMs > positionMs }
    if (nextIndex < 0) return null
    val next = lyrics[nextIndex].timeMs
    val end = if (nextIndex == 0) 0L else {
        val previous = lyrics[nextIndex - 1]
        if (previous.words.isEmpty()) return null
        previous.timeMs + previous.words.maxOf { it.startOffsetMs + it.durationMs.coerceAtLeast(0L) }
    }
    return (next - positionMs).takeIf { next - end >= 5_000L && positionMs >= end && it >= 600L }
}
