// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 lrm-com

package com.sona.music

import android.content.ContentValues
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import android.os.Build
import android.provider.MediaStore
import androidx.activity.ComponentActivity
import androidx.activity.enableEdgeToEdge
import androidx.core.view.WindowCompat
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.rules.TestWatcher
import org.junit.runner.Description
import java.io.File

/** Deterministic, synthetic artwork: no account, network, copyrighted cover, or audio is needed. */
internal fun deviceTestCover(): String {
    val context = InstrumentationRegistry.getInstrumentation().targetContext
    val file = File(context.cacheDir, "device-test-cover.png")
    if (!file.exists()) {
        val bitmap = Bitmap.createBitmap(384, 384, Bitmap.Config.ARGB_8888)
        Canvas(bitmap).apply {
            drawRect(0f, 0f, 384f, 384f, Paint().apply {
                shader = LinearGradient(0f, 0f, 384f, 384f,
                    intArrayOf(0xFFDC9F6E.toInt(), 0xFF956883.toInt(), 0xFF56598C.toInt()), null, Shader.TileMode.CLAMP)
            })
            drawCircle(260f, 115f, 74f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFC6B1A0.toInt() })
        }
        file.outputStream().use { check(bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)) }
        bitmap.recycle()
    }
    return file.toURI().toString()
}

internal fun configureDeviceWindow(activity: ComponentActivity) {
    InstrumentationRegistry.getInstrumentation().runOnMainSync {
        activity.enableEdgeToEdge()
        WindowCompat.getInsetsController(activity.window, activity.window.decorView).apply {
            isAppearanceLightStatusBars = false
            isAppearanceLightNavigationBars = false
        }
    }
}

/** Public media survives the test APK cleanup; CI pulls only this synthetic-test directory. */
internal fun captureDeviceScreen(name: String) {
    val instrumentation = InstrumentationRegistry.getInstrumentation()
    val bitmap = checkNotNull(instrumentation.uiAutomation.takeScreenshot()) { "Device screenshot unavailable" }
    val resolver = instrumentation.targetContext.contentResolver
    val values = ContentValues().apply {
        put(MediaStore.Images.Media.DISPLAY_NAME, "api-${Build.VERSION.SDK_INT}-$name.png")
        put(MediaStore.Images.Media.MIME_TYPE, "image/png")
        put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/Sona-regression")
        put(MediaStore.Images.Media.IS_PENDING, 1)
    }
    val uri = checkNotNull(resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values))
    try {
        checkNotNull(resolver.openOutputStream(uri)).use {
            check(bitmap.compress(Bitmap.CompressFormat.PNG, 100, it))
        }
        resolver.update(uri, ContentValues().apply { put(MediaStore.Images.Media.IS_PENDING, 0) }, null, null)
    } catch (error: Exception) {
        resolver.delete(uri, null, null)
        throw error
    } finally {
        bitmap.recycle()
    }
}

internal class DeviceFailureCapture : TestWatcher() {
    override fun failed(error: Throwable, description: Description) {
        // Do not replace the assertion failure with a secondary screenshot error.
        runCatching { captureDeviceScreen("FAILED-${description.methodName}") }
    }
}
