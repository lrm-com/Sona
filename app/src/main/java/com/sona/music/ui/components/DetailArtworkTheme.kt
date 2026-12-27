// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 lrm-com

package com.sona.music.ui.components

import android.graphics.Bitmap
import android.util.LruCache
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.produceState
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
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

/** One load per page cover. Coil caches the source; image processing never runs while scrolling. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun DetailArtworkTheme(artworkUrl: String?, content: @Composable () -> Unit) {
    val context = LocalContext.current
    var previousArtwork by remember { mutableStateOf(DetailArtwork()) }
    val initial = remember(artworkUrl, previousArtwork) { artworkUrl?.let(detailArtworkCache::get) ?: previousArtwork }
    val loaded by produceState(artworkUrl to initial, artworkUrl, context) {
        value = artworkUrl to initial
        if (!artworkUrl.isNullOrBlank()) {
            val nextArtwork = withContext(Dispatchers.IO) {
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
                // 96px 的模糊图放全屏只剩色块，没有结构；160px 才看得出"封面的形状"。
                val scale = 160f / maxOf(source.width, source.height)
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
            previousArtwork = nextArtwork
            value = artworkUrl to nextArtwork
        }
    }
    // Keep the last cover palette while the next one resolves, then animate to its new scheme.
    val artwork = if (loaded.first == artworkUrl) loaded.second else initial
    // Detail pages use the app's normal scheme. Artwork stays in the hero/backdrop only;
    // it must not recolor page controls or make light-theme surfaces unexpectedly dark.
    val colors = animateColorScheme(MaterialTheme.colorScheme, durationMillis = 180)
    val typography = MaterialTheme.typography
    CompositionLocalProvider(LocalDetailArtwork provides artwork, LocalContentColor provides colors.onBackground) {
        MaterialExpressiveTheme(colorScheme = colors, typography = typography, content = content)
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

