package com.sona.music.ui.components

import android.graphics.Bitmap
import android.util.LruCache
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.core.graphics.drawable.toBitmap
import androidx.palette.graphics.Palette
import coil.imageLoader
import coil.request.ImageRequest
import coil.request.SuccessResult
import com.sona.music.color.hct.Hct
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Immutable
internal data class RadioPalette(
    val top: Color,
    val bottom: Color,
    val glow: Color,
    val foreground: Color,
    val secondary: Color,
    val accent: Color,
    val onAccent: Color,
    val tabRail: Color,
    val selectedTab: Color,
    val control: Color,
    val border: Color,
)

private val radioSeeds = LruCache<String, Int>(32)

/** Tiny, cached artwork sampling. No network API changes, full-size blurs, or audio analysis. */
@Composable
internal fun rememberRadioPalette(artworkUrl: String?): RadioPalette {
    val context = LocalContext.current
    val global = MaterialTheme.colorScheme
    val cached = remember(artworkUrl) { artworkUrl?.let(radioSeeds::get) }
    val loaded by produceState(artworkUrl to cached, artworkUrl, context) {
        value = artworkUrl to cached
        if (!artworkUrl.isNullOrBlank() && cached == null) {
            val seed = try {
                withContext(Dispatchers.IO) {
                    val result = context.imageLoader.execute(ImageRequest.Builder(context)
                        .data(artworkUrl).size(80).allowHardware(false).build()) as? SuccessResult
                    result?.drawable?.toBitmap(config = Bitmap.Config.ARGB_8888)?.let { bitmap ->
                        val palette = Palette.from(bitmap).resizeBitmapArea(80 * 80).maximumColorCount(12).generate()
                        (palette.vibrantSwatch ?: palette.mutedSwatch ?: palette.dominantSwatch)?.rgb
                    }
                }
            } catch (error: Exception) {
                if (error is CancellationException) throw error
                null
            }
            if (seed != null) radioSeeds.put(artworkUrl, seed)
            value = artworkUrl to seed
        }
    }
    val seed = (if (loaded.first == artworkUrl) loaded.second else cached) ?: global.primary.toArgb()
    val dark = global.background.luminance() < .4f
    val target = remember(seed, dark, global.primary) {
        var measured = Hct.fromInt(seed)
        if (measured.chroma < 4) measured = Hct.fromInt(global.primary.toArgb())
        val hue = measured.hue
        fun tone(chroma: Double, lightness: Double) = Color(Hct.from(hue, chroma, lightness).toInt())
        val c = measured.chroma.coerceIn(12.0, 30.0)
        val foreground = if (dark) Color.White else tone(10.0, 12.0)
        RadioPalette(
            top = tone(c.coerceAtMost(24.0), if (dark) 30.0 else 93.0),
            bottom = tone(c.coerceAtMost(20.0), if (dark) 12.0 else 84.0),
            glow = tone(c.coerceAtMost(20.0), if (dark) 60.0 else 99.0).copy(alpha = if (dark) .16f else .30f),
            foreground = foreground,
            secondary = tone(12.0, if (dark) 86.0 else 32.0),
            accent = tone(measured.chroma.coerceIn(30.0, 44.0), if (dark) 73.0 else 40.0),
            onAccent = tone(14.0, if (dark) 10.0 else 98.0),
            tabRail = foreground.copy(alpha = .12f), selectedTab = foreground.copy(alpha = .20f),
            control = foreground.copy(alpha = .09f), border = foreground.copy(alpha = .12f),
        )
    }
    @Composable fun animated(color: Color) = animateColorAsState(color, tween(220), label = "radio-color").value
    return target.copy(top = animated(target.top), bottom = animated(target.bottom), glow = animated(target.glow),
        accent = animated(target.accent), onAccent = animated(target.onAccent),
        foreground = animated(target.foreground), secondary = animated(target.secondary))
}
