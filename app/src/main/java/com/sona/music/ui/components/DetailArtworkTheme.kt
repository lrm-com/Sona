package com.sona.music.ui.components

import android.graphics.Bitmap
import android.util.LruCache
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.produceState
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import com.sona.music.ui.theme.animateColorScheme
import com.sona.music.ui.theme.coverSeedFromBitmap
import com.sona.music.color.hct.Hct
import androidx.palette.graphics.Palette
import coil.imageLoader
import coil.request.ImageRequest
import coil.request.SuccessResult
import coil.size.Precision
import androidx.core.graphics.drawable.toBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Page-scoped artwork, deliberately independent of Monet, settings and the playing song. */
internal data class DetailArtwork(
    val image: Bitmap? = null,
    val blurred: Bitmap? = null,
    val background: Color = Color(0xFF242326),
    val highlight: Color = Color(0xFFE4DDE0),
    // Separate from the player's richer blurred backdrop; both derive from this page's cover.
    val readingBackground: Color = Color(0xFF242326),
    val seedColor: Int? = null,
)

private val detailArtworkCache = object : LruCache<String, DetailArtwork>(16 * 1024 * 1024) {
    override fun sizeOf(key: String, value: DetailArtwork): Int =
        (value.image?.allocationByteCount ?: 0) + (value.blurred?.allocationByteCount ?: 0)
}

internal val LocalDetailArtwork = staticCompositionLocalOf { DetailArtwork() }

/** Keep large surfaces from fighting the cover; use artwork only for contrast-safe accent roles. */
internal fun detailExpressiveScheme(base: ColorScheme, highlight: Color): ColorScheme {
    val image = Hct.fromInt(highlight.toArgb())
    val basePrimary = Hct.fromInt(base.primary.toArgb())
    val hue = if (image.chroma < 5.0) basePrimary.hue else image.hue
    val chroma = if (image.chroma < 5.0) basePrimary.chroma.coerceIn(28.0, 54.0)
        else image.chroma.coerceIn(28.0, 54.0)
    val dark = Hct.fromInt(base.background.toArgb()).tone < 50.0
    fun role(h: Double, c: Double, tone: Double) = Color(Hct.from(h, c, tone).toInt())
    val primary = role(hue, chroma, if (dark) 80.0 else 40.0)
    val primaryContainer = role(hue, chroma.coerceAtMost(36.0), if (dark) 30.0 else 90.0)
    val secondaryHue = hue + 35.0
    val secondary = role(secondaryHue, chroma.coerceAtMost(38.0), if (dark) 78.0 else 42.0)
    val tertiaryHue = hue + 65.0
    val tertiary = role(tertiaryHue, chroma.coerceAtMost(38.0), if (dark) 78.0 else 42.0)
    return base.copy(
        primary = primary,
        onPrimary = role(hue, 5.0, if (dark) 18.0 else 100.0),
        primaryContainer = primaryContainer,
        onPrimaryContainer = role(hue, chroma.coerceAtMost(18.0), if (dark) 94.0 else 10.0),
        secondary = secondary,
        onSecondary = role(secondaryHue, 5.0, if (dark) 18.0 else 100.0),
        secondaryContainer = role(secondaryHue, chroma.coerceAtMost(30.0), if (dark) 30.0 else 90.0),
        onSecondaryContainer = role(secondaryHue, chroma.coerceAtMost(18.0), if (dark) 94.0 else 10.0),
        tertiary = tertiary,
        onTertiary = role(tertiaryHue, 5.0, if (dark) 18.0 else 100.0),
        tertiaryContainer = role(tertiaryHue, chroma.coerceAtMost(30.0), if (dark) 30.0 else 90.0),
        onTertiaryContainer = role(tertiaryHue, chroma.coerceAtMost(18.0), if (dark) 94.0 else 10.0),
    )
}

/** One load per page cover. Coil caches the source; image processing never runs while scrolling. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun DetailArtworkTheme(artworkUrl: String?, content: @Composable () -> Unit) {
    val context = LocalContext.current
    val initial = remember(artworkUrl) { artworkUrl?.let(detailArtworkCache::get) ?: DetailArtwork() }
    val loaded by produceState(artworkUrl to initial, artworkUrl, context) {
        value = artworkUrl to initial
        if (!artworkUrl.isNullOrBlank()) {
            value = artworkUrl to withContext(Dispatchers.IO) {
                detailArtworkCache.get(artworkUrl)?.let { return@withContext it }
                val result = context.imageLoader.execute(
                    ImageRequest.Builder(context)
                        .data(detailArtworkUrl(artworkUrl))
                        .size(1080)
                        .precision(Precision.EXACT)
                        .allowHardware(false)
                        .build(),
                )
                if (result !is SuccessResult) return@withContext DetailArtwork()
                val source = result.drawable.toBitmap(config = Bitmap.Config.ARGB_8888)
                val scale = 96f / maxOf(source.width, source.height)
                val small = Bitmap.createScaledBitmap(
                    source, (source.width * scale).toInt().coerceAtLeast(1),
                    (source.height * scale).toInt().coerceAtLeast(1), true,
                )
                val palette = Palette.from(small)
                    .setRegion(0, small.height / 2, small.width, small.height)
                    .clearFilters().generate()
                val raw = palette.getMutedColor(palette.getDominantColor(0xFF403B3D.toInt()))
                val hct = Hct.fromInt(raw)
                val background = Color(Hct.from(hct.hue, hct.chroma.coerceAtMost(32.0), hct.tone.coerceIn(22.0, 30.0)).toInt())
                val highlight = Color(Hct.from(hct.hue, hct.chroma.coerceAtMost(40.0), 76.0).toInt())
                val readingSeed = Palette.from(small)
                    .setRegion(small.width / 6, small.height * 2 / 3, small.width * 5 / 6, small.height)
                    .clearFilters().generate().getDominantColor(raw)
                DetailArtwork(source, blurDetailBitmap(small), background, highlight, detailReadingBackground(readingSeed), coverSeedFromBitmap(source)).also {
                    detailArtworkCache.put(artworkUrl, it)
                }
            }
        }
    }
    // produceState retains its old value until the new effect runs; never flash the previous cover.
    val artwork = if (loaded.first == artworkUrl) loaded.second else initial
    val baseScheme = MaterialTheme.colorScheme
    val target = remember(baseScheme, artwork.highlight) {
        detailExpressiveScheme(baseScheme, artwork.highlight)
    }
    val colors = animateColorScheme(target, durationMillis = 180)
    CompositionLocalProvider(LocalDetailArtwork provides artwork, LocalContentColor provides colors.onBackground) {
        MaterialExpressiveTheme(colorScheme = colors, content = content)
    }
}

/** Three separable box passes approximate Gaussian blur, including on API 26–30. */
internal fun blurDetailBitmap(source: Bitmap): Bitmap {
    val width = source.width
    val height = source.height
    var pixels = IntArray(width * height)
    source.getPixels(pixels, 0, width, 0, 0, width, height)
    repeat(3) {
        pixels = blurDetailPixels(pixels, width, height, radius = 5)
    }
    return Bitmap.createBitmap(pixels, width, height, Bitmap.Config.ARGB_8888)
}

