package com.sona.music.ui.components

import androidx.compose.animation.core.withInfiniteAnimationFrameNanos
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.ResolvedTextDirection
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sona.music.model.LyricLine
import com.sona.music.ui.state.LyricPlaybackClock
import com.sona.music.ui.state.TimedTextRange
import com.sona.music.ui.state.longNoteEmphasis
import com.sona.music.ui.state.lyricWordProgress
import com.sona.music.ui.state.timedTextRanges
import com.sona.music.ui.state.lyricSweepFeather
import kotlinx.coroutines.isActive
import kotlin.math.max
import kotlin.math.min

@Composable
internal fun rememberLyricPosition(positionMs: Long, playing: Boolean, timelineKey: Any? = Unit): State<Long> {
    val clock = remember(timelineKey) { LyricPlaybackClock() }
    val display = remember(timelineKey) { mutableLongStateOf(positionMs) }
    SideEffect {
        val now = System.nanoTime()
        if (clock.update(positionMs, playing, now)) display.longValue = clock.positionAt(now)
    }
    LaunchedEffect(clock, playing) {
        if (playing) while (isActive) withInfiniteAnimationFrameNanos { display.longValue = clock.positionAt(System.nanoTime()) }
    }
    return display
}

internal data class WordRegion(val rect: Rect, val rtl: Boolean)
internal data class LaidOutWord(val timing: TimedTextRange, val regions: List<WordRegion>)

private fun wordRegions(layout: TextLayoutResult, range: TimedTextRange): List<WordRegion> {
    val regions = mutableListOf<WordRegion>()
    var start = range.start
    while (start < range.end) {
        val line = layout.getLineForOffset(start)
        val rtl = layout.getBidiRunDirection(start) == ResolvedTextDirection.Rtl
        var end = start + 1
        while (end < range.end && layout.getLineForOffset(end) == line &&
            (layout.getBidiRunDirection(end) == ResolvedTextDirection.Rtl) == rtl) end++
        var rect = layout.getBoundingBox(start)
        for (offset in start + 1 until end) {
            val b = layout.getBoundingBox(offset)
            rect = Rect(min(rect.left, b.left), min(rect.top, b.top), max(rect.right, b.right), max(rect.bottom, b.bottom))
        }
        if (rect.width > 0f) regions += WordRegion(rect, rtl)
        start = end
    }
    return regions
}

/**
 * The base text owns measurement, wrapping and accessibility. The highlight draws that exact
 * paragraph layout; word progress changes only drawing, never inserts boxes/spaces or reflows it.
 * This is an independent Compose implementation, not a port of BetterLyrics' renderer.
 */
@Composable
internal fun TimedLyricParagraph(
    line: LyricLine,
    position: () -> Long,
    baseColor: Color,
    highlightColor: Color,
    fontSize: Int,
    fontWeight: Int,
    centered: Boolean,
    emphasize: Boolean,
) {
    var layout by remember(line, fontSize, fontWeight, centered) { mutableStateOf<TextLayoutResult?>(null) }
    val ranges = remember(line) { timedTextRanges(line) }
    val words = remember(layout, ranges) {
        layout?.let { measured -> layoutTimedWords(measured, ranges) }.orEmpty()
    }
    Box(Modifier.fillMaxWidth()) {
        Text(line.text, color = if (ranges.isEmpty()) highlightColor else baseColor,
            fontSize = fontSize.sp, lineHeight = (fontSize + 4).sp, fontWeight = FontWeight(fontWeight),
            textAlign = if (centered) TextAlign.Center else TextAlign.Start,
            modifier = Modifier.fillMaxWidth(), onTextLayout = { layout = it })
        Canvas(Modifier.matchParentSize()) {
            val measured = layout ?: return@Canvas
            drawTimedLyricHighlight(measured, words, position() - line.timeMs, highlightColor, emphasize)
        }
    }
}

internal fun layoutTimedWords(layout: TextLayoutResult, ranges: List<TimedTextRange>): List<LaidOutWord> =
    ranges.map { LaidOutWord(it, wordRegions(layout, it)) }

/** Shared production painter: tests render this into a native bitmap, not a window screenshot. */
internal fun DrawScope.drawTimedLyricHighlight(layout: TextLayoutResult, words: List<LaidOutWord>, elapsedMs: Long,
    highlightColor: Color, emphasize: Boolean) {
    for (word in words) {
        val progress = lyricWordProgress(word.timing.word, elapsedMs)
        if (progress <= 0f) continue
        var filled = word.regions.sumOf { it.rect.width.toDouble() }.toFloat() * progress
        val emphasis = if (emphasize && progress < 1f) longNoteEmphasis(word.timing.word, progress) else 0f
        for (region in word.regions) {
            val rect = region.rect
            val amount = filled.coerceIn(0f, rect.width)
            filled -= rect.width
            if (amount <= 0f) continue
            val full = amount >= rect.width - 0.01f
            val edge = if (region.rtl) rect.right - amount else rect.left + amount
            val feather = lyricSweepFeather(rect.width, amount, 1.dp.toPx())
            val lift = 0.8.dp.toPx() * emphasis
            withTransform({
                translate(top = -lift)
                scale(1f + 0.025f * emphasis, 1f + 0.025f * emphasis, pivot = rect.center)
            }) {
                clipRect(rect.left, rect.top, rect.right, rect.bottom) {
                    val transparentHighlight = highlightColor.copy(alpha = 0f)
                    val brush = if (full) SolidColor(highlightColor) else Brush.linearGradient(
                        if (region.rtl) listOf(transparentHighlight, highlightColor) else listOf(highlightColor, transparentHighlight),
                        start = Offset(edge - feather, 0f), end = Offset(edge + feather, 0f))
                    // The layout's base text has alpha=.34. Brush drawing inherits it
                    // unless explicitly overridden: that caused a snap at every word end.
                    drawText(layout, brush = brush, alpha = 1f)
                }
            }
        }
    }
}
