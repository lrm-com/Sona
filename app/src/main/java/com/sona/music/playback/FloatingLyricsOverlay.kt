package com.sona.music.playback

import android.content.Context
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.provider.Settings
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.TextView
import com.sona.music.data.FloatingLyricsColor
import com.sona.music.data.SonaSettings
import kotlin.math.abs
import kotlin.math.roundToInt

/** A transparent, draggable lyric overlay with controls that only appear on touch. */
internal class FloatingLyricsOverlay(context: Context) {
    private val appContext = context.applicationContext
    private val windowManager = appContext.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    private val density = appContext.resources.displayMetrics.density
    private val touchSlop = ViewConfiguration.get(appContext).scaledTouchSlop
    private val root = LinearLayout(appContext).apply {
        orientation = LinearLayout.VERTICAL
        gravity = Gravity.CENTER
        setBackgroundColor(Color.TRANSPARENT)
        clipChildren = false
        clipToPadding = false
    }
    private val label = TextView(appContext).apply {
        gravity = Gravity.CENTER
        maxLines = 2
        setPadding(dp(10), dp(5), dp(10), dp(5))
        setBackgroundColor(Color.TRANSPARENT)
        setShadowLayer(dp(4).toFloat(), 0f, dp(2).toFloat(), 0xCC000000.toInt())
        typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
        contentDescription = "桌面歌词；轻触显示控制，拖动可移动"
    }
    private val toolbar = LinearLayout(appContext).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER
        visibility = View.GONE
        setPadding(0, 0, 0, dp(5))
    }
    private var layoutParams: WindowManager.LayoutParams? = null
    private var isLocked = false
    private var downX = 0f
    private var downY = 0f
    private var startX = 0
    private var startY = 0
    private var hasMoved = false
    private var lastStyle: OverlayStyle? = null
    private var onFontSizeDelta: (Int) -> Unit = {}
    private var onClose: () -> Unit = {}
    private val hideToolbarRunnable = Runnable { toolbar.visibility = View.GONE }

    private data class OverlayStyle(
        val fontSize: Int,
        val color: FloatingLyricsColor,
        val centered: Boolean,
    )

    init {
        root.addView(toolbar, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT,
            LinearLayout.LayoutParams.WRAP_CONTENT,
        ))
        root.addView(label, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT,
            LinearLayout.LayoutParams.WRAP_CONTENT,
        ))
        toolbar.addView(control("A−", "缩小歌词") { onFontSizeDelta(-2) })
        toolbar.addView(control("A+", "放大歌词") { onFontSizeDelta(2) })
        toolbar.addView(control("锁", "锁定或解锁拖动") {
            isLocked = !isLocked
            toolbar.getChildAt(2)?.let { (it as? TextView)?.text = if (isLocked) "移" else "锁" }
        })
        toolbar.addView(control("×", "关闭桌面歌词") { onClose() })
        label.setOnClickListener { showToolbar() }
        label.setOnTouchListener(::handleTouch)
    }

    fun hasPermission(): Boolean = Settings.canDrawOverlays(appContext)

    fun show(
        text: String,
        settings: SonaSettings,
        onFontSizeDelta: (Int) -> Unit,
        onClose: () -> Unit,
    ) {
        if (!hasPermission() || text.isBlank()) {
            hide()
            return
        }
        this.onFontSizeDelta = onFontSizeDelta
        this.onClose = onClose
        if (label.text.toString() != text) label.text = text
        applyStyle(settings)
        if (layoutParams != null) return

        val params = WindowManager.LayoutParams(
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
        runCatching { windowManager.addView(root, params) }
            .onSuccess { layoutParams = params }
            .onFailure { layoutParams = null }
    }

    private fun applyStyle(settings: SonaSettings) {
        val style = OverlayStyle(
            fontSize = settings.floatingLyricsFontSize.coerceIn(14, 32),
            color = settings.floatingLyricsColor,
            centered = settings.floatingLyricsCentered,
        )
        if (style == lastStyle) return
        label.textSize = style.fontSize.toFloat()
        label.setTextColor(style.color.argb)
        label.gravity = if (style.centered) Gravity.CENTER else Gravity.START or Gravity.CENTER_VERTICAL
        lastStyle = style
        layoutParams?.let { runCatching { windowManager.updateViewLayout(root, it) } }
    }

    private fun handleTouch(view: View, event: MotionEvent): Boolean {
        val params = layoutParams ?: return false
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                downX = event.rawX
                downY = event.rawY
                startX = params.x
                startY = params.y
                hasMoved = false
                return true
            }
            MotionEvent.ACTION_MOVE -> {
                val dx = event.rawX - downX
                val dy = event.rawY - downY
                if (abs(dx) > touchSlop || abs(dy) > touchSlop) hasMoved = true
                if (hasMoved && !isLocked) {
                    val screenWidth = appContext.resources.displayMetrics.widthPixels
                    val screenHeight = appContext.resources.displayMetrics.heightPixels
                    params.x = (startX + dx.roundToInt()).coerceIn(-screenWidth / 2, screenWidth / 2 - root.width)
                    params.y = (startY + dy.roundToInt()).coerceIn(0, screenHeight - root.height)
                    runCatching { windowManager.updateViewLayout(root, params) }
                }
                return true
            }
            MotionEvent.ACTION_UP -> {
                if (!hasMoved) showToolbar() else if (toolbar.visibility == View.VISIBLE) scheduleToolbarHide()
                view.performClick()
                return true
            }
            MotionEvent.ACTION_CANCEL -> return true
        }
        return true
    }

    private fun showToolbar() {
        toolbar.visibility = View.VISIBLE
        scheduleToolbarHide()
    }

    private fun scheduleToolbarHide() {
        toolbar.removeCallbacks(hideToolbarRunnable)
        toolbar.postDelayed(hideToolbarRunnable, 4_000L)
    }

    private fun control(text: String, description: String, action: () -> Unit) = TextView(appContext).apply {
        this.text = text
        contentDescription = description
        textSize = 14f
        setTextColor(Color.WHITE)
        gravity = Gravity.CENTER
        minWidth = dp(38)
        minHeight = dp(34)
        setPadding(dp(7), dp(4), dp(7), dp(4))
        background = GradientDrawable().apply {
            setColor(0xCC17181B.toInt())
            cornerRadius = dp(12).toFloat()
        }
        val margin = LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, dp(34)).apply {
            marginStart = dp(3)
            marginEnd = dp(3)
        }
        setOnClickListener {
            action()
            scheduleToolbarHide()
        }
        layoutParams = margin
    }

    fun hide() {
        toolbar.removeCallbacks(hideToolbarRunnable)
        if (layoutParams != null) runCatching { windowManager.removeView(root) }
        layoutParams = null
        lastStyle = null
    }

    private fun dp(value: Int): Int = (value * density).roundToInt()
}
