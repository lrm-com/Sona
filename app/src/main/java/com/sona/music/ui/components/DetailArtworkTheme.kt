package com.sona.music.ui.components

import android.graphics.Bitmap
import android.util.LruCache
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.produceState
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.core.graphics.ColorUtils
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
)

private val detailArtworkCache = object : LruCache<String, DetailArtwork>(16 * 1024 * 1024) {
    override fun sizeOf(key: String, value: DetailArtwork): Int =
        (value.image?.allocationByteCount ?: 0) + (value.blurred?.allocationByteCount ?: 0)
}

internal val LocalDetailArtwork = staticCompositionLocalOf { DetailArtwork() }

/** One load per page cover. Coil caches the source; image processing never runs while scrolling. */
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
                val hsl = FloatArray(3)
                ColorUtils.colorToHSL(raw, hsl)
                hsl[1] = hsl[1].coerceAtMost(0.38f)
                hsl[2] = hsl[2].coerceIn(0.18f, 0.29f)
                val background = Color(ColorUtils.HSLToColor(hsl))
                hsl[1] = hsl[1].coerceAtMost(0.28f)
                hsl[2] = 0.87f
                DetailArtwork(source, blurDetailBitmap(small), background, Color(ColorUtils.HSLToColor(hsl))).also {
                    detailArtworkCache.put(artworkUrl, it)
                }
            }
        }
    }
    // produceState retains its old value until the new effect runs; never flash the previous cover.
    val artwork = if (loaded.first == artworkUrl) loaded.second else initial
    val colors = darkColorScheme(
        primary = artwork.highlight,
        onPrimary = Color(0xFF272226),
        primaryContainer = artwork.background,
        onPrimaryContainer = Color.White,
        secondaryContainer = artwork.background,
        onSecondaryContainer = Color.White,
        secondary = artwork.highlight,
        onSecondary = Color(0xFF272226),
        tertiary = artwork.highlight,
        onTertiary = Color(0xFF272226),
        tertiaryContainer = artwork.background,
        onTertiaryContainer = Color.White,
        surfaceTint = artwork.highlight,
        background = artwork.background,
        onBackground = Color.White,
        surface = artwork.background,
        onSurface = Color.White,
        surfaceVariant = artwork.background,
        onSurfaceVariant = Color(0xFFE0DCDD),
        surfaceDim = artwork.background,
        surfaceBright = artwork.background,
        surfaceContainerLowest = artwork.background,
        surfaceContainerLow = artwork.background,
        surfaceContainer = artwork.background,
        surfaceContainerHigh = artwork.background,
        surfaceContainerHighest = artwork.background,
        outline = Color.White.copy(alpha = 0.32f),
        outlineVariant = Color.White.copy(alpha = 0.16f),
    )
    CompositionLocalProvider(LocalDetailArtwork provides artwork, LocalContentColor provides Color.White) {
        MaterialTheme(colorScheme = colors, content = content)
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

