package com.sona.music.ui.theme

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.drawable.BitmapDrawable
import android.util.Log
import androidx.core.graphics.drawable.toBitmap
import androidx.palette.graphics.Palette
import coil.imageLoader
import coil.request.ImageRequest
import coil.request.ErrorResult
import coil.request.SuccessResult
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request

private const val TAG = "CoverTheme"

internal suspend fun extractCoverSeedColor(context: Context, url: String): Int? =
    withContext(Dispatchers.IO) {
        try {
            if (url.isBlank()) {
                Log.e(TAG, "empty url")
                return@withContext null
            }
            val request = ImageRequest.Builder(context)
                .data(url)
                .allowHardware(false)
                .size(320)
                .build()
            val result = context.imageLoader.execute(request)
            Log.e(TAG, "result=${result.javaClass.name}")
            var bitmap: Bitmap? = null
            when (result) {
                is SuccessResult -> {
                    val drawable = result.drawable
                    Log.e(TAG, "success drawable=${drawable?.javaClass?.name}")
                    bitmap = when {
                        drawable == null -> null
                        drawable is BitmapDrawable -> drawable.bitmap
                        else -> runCatching { drawable.toBitmap() }.getOrNull()
                    }
                }
                is ErrorResult -> {
                    val error = result.throwable
                    Log.e(TAG, "load error=${error.javaClass.name} ${error.message}")
                }
            }
            if (bitmap == null) {
                Log.e(TAG, "fallback download for $url")
                bitmap = downloadBitmap(url)
            }
            if (bitmap == null) {
                Log.e(TAG, "bitmap still null")
                return@withContext null
            }
            val palette = Palette.from(bitmap).generate()
            val swatch = palette.vibrantSwatch
                ?: palette.dominantSwatch
                ?: palette.swatches.maxByOrNull { it.population }
            if (swatch == null) {
                Log.e(TAG, "no swatch, count=${palette.swatches.size}")
                return@withContext null
            }
            // Preserve the measured seed. Tonal palettes perform the HCT gamut mapping;
            // forcing HSV saturation here used to invent colors for neutral covers.
            swatch.rgb
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (e: Exception) {
            Log.e(TAG, "extract failed: ${e.javaClass.simpleName} ${e.message}")
            null
        }
    }

private fun downloadBitmap(url: String): Bitmap? = try {
    val request = Request.Builder().url(url).build()
    OkHttpClient().newCall(request).execute().use { response ->
        if (!response.isSuccessful) {
            Log.e(TAG, "download http=${response.code}")
            null
        } else {
            val bytes = response.body?.bytes()
            if (bytes == null) {
                Log.e(TAG, "download empty body")
                null
            } else {
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.also {
                    Log.e(TAG, "download ok ${it.width}x${it.height}")
                }
            }
        }
    }
} catch (e: Exception) {
    Log.e(TAG, "download failed: ${e.javaClass.simpleName} ${e.message}")
    null
}
