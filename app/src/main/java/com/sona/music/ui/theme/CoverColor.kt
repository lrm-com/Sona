package com.sona.music.ui.theme

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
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
            val hsv = FloatArray(3)
            Color.colorToHSV(swatch.rgb, hsv)
            // 低饱和度/偏暗的封面同样要产出可用的主题色，否则主题永远不切换
            val seedRgb = if (hsv[1] >= 0.16f && hsv[2] in 0.35f..0.92f) {
                swatch.rgb
            } else {
                Color.HSVToColor(
                    floatArrayOf(
                        hsv[0],
                        maxOf(hsv[1], 0.46f),
                        hsv[2].coerceIn(0.55f, 0.85f),
                    ),
                )
            }
            Log.e(
                TAG,
                "raw=#${Integer.toHexString(swatch.rgb)} sat=%.2f val=%.2f pop=${swatch.population} -> seed=#%08x".format(
                    hsv[1], hsv[2], seedRgb,
                ),
            )
            seedRgb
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
