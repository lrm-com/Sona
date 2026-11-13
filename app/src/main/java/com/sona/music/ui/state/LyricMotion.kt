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
    private var sampledPosition: Long? = null
    fun update(positionMs: Long, running: Boolean, nowNanos: Long): Boolean {
        val sample = positionMs.coerceAtLeast(0L)
        if (sampledPosition == sample && playing == running) return false
        val projected = positionAt(nowNanos)
        val continuous = running && playing && sampledPosition != null && sample >= sampledPosition!! &&
            kotlin.math.abs(projected - sample) < 250L
        // Normal samples may arrive just behind an already painted frame. Do not rewind the
        // sweep, but never hide a real seek or extrapolate arbitrarily beyond the audio clock.
        anchorMs = if (continuous) maxOf(sample, projected.coerceAtMost(sample + 80L)) else sample
        sampledPosition = sample
        anchorNanos = nowNanos
        playing = running
        return true
    }
    fun positionAt(nowNanos: Long): Long = anchorMs + if (playing) {
        // Don't run arbitrarily far ahead of a stalled/disconnected playback clock.
        ((nowNanos - anchorNanos).coerceAtLeast(0L) / 1_000_000L).coerceAtMost(180L)
    } else 0L
}

internal data class LyricDepth(val alpha: Float, val scale: Float, val blurStep: Int)

internal data class LyricStagger(val delayMs: Long, val offsetDp: Float)

/** A small vertical spring wave: nearby rows react first; distant rows follow in sequence. */
internal fun lyricStagger(lineIndex: Int, activeIndex: Int): LyricStagger {
    val signedDistance = lineIndex - activeIndex
    val distance = kotlin.math.abs(signedDistance).coerceAtMost(8)
    if (distance == 0) return LyricStagger(delayMs = 0L, offsetDp = 0f)
    val offset = (3.5f + distance * 0.75f).coerceAtMost(9.5f)
    return LyricStagger(
        delayMs = distance * 18L,
        offsetDp = if (signedDistance > 0) offset else -offset,
    )
}
internal fun lyricDepth(distance: Float, active: Boolean, browsing: Boolean, fade: Boolean, distant: Boolean, blur: Boolean): LyricDepth {
    if (active) return LyricDepth(1f, 1f, 0)
    val d = distance.coerceIn(0f, 1f)
    // Manual browsing remains readable, but still gets gentle depth rather than abruptly
    // disabling every fade/scale cue when followPlayback turns off.
    val browsingStrength = if (browsing) 0.45f else 1f
    val fadeStrength = if (fade) 0.62f else 0.32f
    val distanceStrength = if (distant) 0.15f else 0.035f
    return LyricDepth(
        alpha = (0.88f - d * fadeStrength * browsingStrength).coerceIn(0.22f, 0.88f),
        scale = 1f - d * distanceStrength * browsingStrength,
        blurStep = if (blur) ((d - 0.20f).coerceAtLeast(0f) * 10f).toInt().coerceIn(0, 8) else 0,
    )
}

internal data class TimedTextRange(val start: Int, val end: Int, val word: LyricWord)

/** Keep the actual paragraph (spaces, punctuation, ligatures, wrapping) intact. No fake timing. */
internal fun timedTextRanges(line: LyricLine): List<TimedTextRange> {
    if (line.wordsEstimated) return emptyList()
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

internal data class LyricGap(val nextIndex: Int, val remainingMs: Long)

/** Only real word endings can establish an instrumental gap; LRC line durations aren't invented. */
internal fun lyricGap(lyrics: List<LyricLine>, positionMs: Long): LyricGap? {
    val nextIndex = lyrics.indexOfFirst { lyricActivationTime(it) > positionMs }
    if (nextIndex < 0) return null
    val next = lyricActivationTime(lyrics[nextIndex])
    val end = if (nextIndex == 0) 0L else {
        val previous = lyrics[nextIndex - 1]
        if (!hasRealWordTiming(previous)) return null
        previous.timeMs + previous.words.maxOf { it.startOffsetMs + it.durationMs.coerceAtLeast(0L) }
    }
    val remaining = next - positionMs
    return LyricGap(nextIndex, remaining).takeIf {
        next - end >= 5_000L && positionMs >= end && remaining >= 600L
    }
}

internal fun lyricGapRemaining(lyrics: List<LyricLine>, positionMs: Long): Long? =
    lyricGap(lyrics, positionMs)?.remainingMs

/** Activation and the relative KRC time origin are deliberately separate. */
internal fun lyricActivationTime(line: LyricLine): Long = line.timeMs +
    if (!line.wordsEstimated) (line.words.firstOrNull()?.startOffsetMs ?: 0L).coerceAtLeast(0L) else 0L

internal fun hasRealWordTiming(line: LyricLine): Boolean = !line.wordsEstimated && line.words.any { it.durationMs > 0L }

/** A narrow feather tapers to zero at word endpoints; timing itself is never flattened. */
internal fun lyricSweepFeather(width: Float, filled: Float, nominal: Float): Float =
    minOf(nominal, width * 0.08f, filled * 0.5f, (width - filled) * 0.5f).coerceAtLeast(0.001f)
