// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 lrm-com

package com.sona.music.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import android.os.Build
import android.view.View
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.core.app.ApplicationProvider
import com.sona.music.data.*
import com.sona.music.model.Song
import com.sona.music.ui.theme.SonaTypography
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import kotlin.math.roundToInt

/** Actual production Compose layout, synthetic local album art, no account or network.
 * Software View.draw avoids Robolectric's unsupported Window PixelCopy redraw wait.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [30, 31, 36])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class RadioVisualCaptureTest {
    @get:Rule val compose = createComposeRule()

    private fun artwork(index: Int): String {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val colors = listOf(0xFF49C1CF.toInt() to 0xFF146778.toInt(),
            0xFFF0D5AE.toInt() to 0xFFAF8B64.toInt(), 0xFFF1E7DA.toInt() to 0xFFB89AA9.toInt())[index]
        val image = Bitmap.createBitmap(256, 256, Bitmap.Config.ARGB_8888)
        android.graphics.Canvas(image).apply {
            drawRect(0f, 0f, 256f, 256f, Paint().apply {
                shader = LinearGradient(0f, 0f, 200f, 256f, colors.first, colors.second, Shader.TileMode.CLAMP)
            })
            drawCircle(180f, 65f, 80f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x35FFFFFF })
            drawRect(0f, 185f, 256f, 256f, Paint().apply { color = 0x22000000 })
            drawText("0${index + 1}", 45f, 158f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0xDDFFFFFF.toInt(); textSize = 92f; typeface = android.graphics.Typeface.DEFAULT_BOLD
            })
        }
        val file = File(context.cacheDir, "radio-visual-$index.png")
        file.outputStream().use { image.compress(Bitmap.CompressFormat.PNG, 100, it) }
        image.recycle()
        return file.toURI().toString()
    }

    private fun capture(name: String, expectedWidth: Int) {
        val tracks = List(3) { index -> RadioTrack(RadioRecommendation(
            Song("sample-$index", if (index == 0) "七月七日晴" else "合成封面 ${index + 1}",
                if (index == 0) "许慧欣" else "布局回归样本", "", "3:00", 0,
                hash = "fixture-$index", artworkUrl = artwork(index))), index.toLong(), 1, RadioMode.NICHE) }
        var view: View? = null
        compose.setContent {
            val root = LocalView.current
            SideEffect { view = root }
            MaterialTheme(colorScheme = darkColorScheme(primary = Color(0xFF64B5C9), background = Color(0xFF282B30)), typography = SonaTypography) {
                Box(Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.background).testTag("radio-preview-host")) {
                    PersonalRadioCard(RadioState(accountId = 7, mode = RadioMode.NICHE, current = tracks[0],
                        active = true, buffer = tracks.drop(1)), false, {}, {}, {}, {}, {}, {})
                }
            }
        }
        compose.waitUntil(10_000) {
            compose.onAllNodes(SemanticsMatcher.expectValue(RadioCoverLoaded, true), useUnmergedTree = true)
                .fetchSemanticsNodes().size >= if (expectedWidth >= 600) 3 else 2
        }
        compose.waitForIdle()
        val bounds = compose.onNodeWithTag("radio-preview-host").fetchSemanticsNode().boundsInRoot
        assertEquals(expectedWidth.toFloat(), bounds.width, 1f)
        val bitmap = Bitmap.createBitmap(bounds.width.roundToInt(), bounds.height.roundToInt(), Bitmap.Config.ARGB_8888)
        compose.runOnIdle {
            val canvas = android.graphics.Canvas(bitmap)
            canvas.translate(-bounds.left, -bounds.top)
            checkNotNull(view).draw(canvas)
        }
        // A blank window capture is not a useful visual result; keep an actual paint assertion.
        val samples = IntArray(bitmap.width * bitmap.height)
        bitmap.getPixels(samples, 0, bitmap.width, 0, 0, bitmap.width, bitmap.height)
        assertTrue("The rendered component must contain title/icon/cover ink", samples.count {
            android.graphics.Color.red(it) > 200 && android.graphics.Color.green(it) > 200 && android.graphics.Color.blue(it) > 200
        } > 100)
        if (Build.VERSION.SDK_INT == 31) {
            val directory = System.getenv("GITHUB_WORKSPACE")?.let { File(it, ".artifacts/radio-previews") }
                ?: File("build/radio-previews")
            directory.mkdirs()
            File(directory, "$name.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
            // Checks notices have a 4KiB message / 10 notices-per-step budget. Keep the full
            // PNG artifact, plus a small JPEG for visual inspection through the Checks API.
            val jpeg = java.io.ByteArrayOutputStream()
            var quality = 88
            do {
                jpeg.reset()
                bitmap.compress(Bitmap.CompressFormat.JPEG, quality, jpeg)
                quality -= 8
            } while (jpeg.size() > 25_000 && quality >= 40)
            assertTrue("Preview must fit the bounded inspection channel", jpeg.size() <= 25_000)
            File(directory, "$name.jpg").writeBytes(jpeg.toByteArray())
        }
        bitmap.recycle()
    }

    @Test @Config(qualifiers = "w360dp-h720dp-mdpi")
    fun phonePreview() { capture("radio-phone", 360) }

    @Test @Config(qualifiers = "w840dp-h600dp-mdpi")
    fun widePreview() { capture("radio-wide", 840) }
}
