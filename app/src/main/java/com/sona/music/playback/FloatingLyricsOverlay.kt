package com.sona.music.playback

import android.content.Context
import android.graphics.PixelFormat
import android.graphics.Color as AndroidColor
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.provider.Settings
import android.view.Gravity
import android.view.MotionEvent
import android.view.WindowManager
import android.widget.TextView
import kotlin.math.roundToInt

/** A small, draggable system overlay for the currently timed lyric line. */
internal class FloatingLyricsOverlay(context: Context) {
    private val appContext = context.applicationContext
    private val windowManager = appContext.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    private var view: TextView? = null

    fun hasPermission(): Boolean = Settings.canDrawOverlays(appContext)

    fun show(text: String) {
        if (!hasPermission() || text.isBlank()) {
            hide()
            return
        }
        val existing = view
        if (existing != null) {
            if (existing.text.toString() != text) existing.text = text
            return
        }
        val density = appContext.resources.displayMetrics.density
        val label = TextView(appContext).apply {
            this.text = text
            textSize = 20f
            setTextColor(AndroidColor.WHITE)
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            gravity = Gravity.CENTER
            maxLines = 2
            setPadding((20 * density).roundToInt(), (12 * density).roundToInt(),
                (20 * density).roundToInt(), (12 * density).roundToInt())
            background = GradientDrawable().apply {
                setColor(0xD91A1A1A.toInt())
                cornerRadius = 28 * density
                setStroke((1 * density).roundToInt(), 0x55FFFFFF)
            }
            elevation = 8 * density
        }
        val layout = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            y = (appContext.resources.displayMetrics.heightPixels * .22f).roundToInt()
        }
        var downX = 0f
        var downY = 0f
        var startX = 0
        var startY = 0
        label.setOnTouchListener { _, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    downX = event.rawX
                    downY = event.rawY
                    startX = layout.x
                    startY = layout.y
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    layout.x = startX + (event.rawX - downX).roundToInt()
                    layout.y = startY + (event.rawY - downY).roundToInt()
                    runCatching { windowManager.updateViewLayout(label, layout) }
                    true
                }
                else -> true
            }
        }
        runCatching { windowManager.addView(label, layout) }
            .onSuccess { view = label }
            .onFailure { view = null }
    }

    fun hide() {
        val current = view ?: return
        runCatching { windowManager.removeView(current) }
        view = null
    }
}
