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

/** Transparent lyric text with a compact, explicitly dismissible SALT-inspired control panel. */
internal class FloatingLyricsOverlay(context: Context) {
    private val appContext = context.applicationContext
    private val windowManager = appContext.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    private val density = appContext.resources.displayMetrics.density
    private val touchSlop = ViewConfiguration.get(appContext).scaledTouchSlop
    private val maxWidth = (appContext.resources.displayMetrics.widthPixels - dp(24)).coerceAtLeast(dp(220))

    private val root = LinearLayout(appContext).apply {
        orientation = LinearLayout.VERTICAL
        gravity = Gravity.CENTER
        setBackgroundColor(Color.TRANSPARENT)
        clipChildren = false
        clipToPadding = false
    }
    private val toolbar = LinearLayout(appContext).apply {
        orientation = LinearLayout.VERTICAL
        visibility = View.GONE
        gravity = Gravity.CENTER
        setPadding(dp(8), dp(7), dp(8), dp(7))
        background = GradientDrawable().apply {
            setColor(0xF7FFFFFF.toInt())
            cornerRadius = dp(20).toFloat()
        }
        elevation = dp(5).toFloat()
    }
    private val title = TextView(appContext).apply {
        textSize = 13f
        setTextColor(0xFF37383B.toInt())
        maxLines = 1
        ellipsize = android.text.TextUtils.TruncateAt.END
        gravity = Gravity.CENTER_VERTICAL
    }
    private val lockButton: TextView
    private val playbackButton: TextView
    private val lyricText = lyricView(20f, Typeface.create("sans-serif-medium", Typeface.NORMAL)).apply {
        contentDescription = "桌面歌词；轻触显示或收起控制面板，拖动可移动"
    }
    private val translationText = lyricView(15f, Typeface.create("sans-serif", Typeface.NORMAL)).apply {
        setTextColor(0xE6FFFFFF.toInt())
        visibility = View.GONE
    }
    private var layoutParams: WindowManager.LayoutParams? = null
    private var locked = false
    private var isPlaying = false
    private var downX = 0f
    private var downY = 0f
    private var startX = 0
    private var startY = 0
    private var hasMoved = false
    private var lastStyle: OverlayStyle? = null
    private var onFontSizeDelta: (Int) -> Unit = {}
    private var onColorChange: (FloatingLyricsColor) -> Unit = {}
    private var onTogglePlayback: () -> Unit = {}
    private var onPrevious: () -> Unit = {}
    private var onNext: () -> Unit = {}
    private var onClose: () -> Unit = {}
    private val hideToolbarRunnable = Runnable { hideToolbar() }

    private data class OverlayStyle(
        val fontSize: Int,
        val color: FloatingLyricsColor,
        val centered: Boolean,
    )

    init {
        val topRow = LinearLayout(appContext).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        lockButton = control("锁", "锁定拖动") {
            locked = !locked
            lockButton.text = if (locked) "移" else "锁"
        }
        topRow.addView(lockButton, buttonParams())
        topRow.addView(title, LinearLayout.LayoutParams(0, dp(34), 1f).apply {
            marginStart = dp(4)
            marginEnd = dp(4)
        })
        topRow.addView(control("◀|", "上一首") { onPrevious() }, buttonParams(compact = true))
        playbackButton = control("Ⅱ", "播放或暂停") { onTogglePlayback() }
        topRow.addView(playbackButton, buttonParams(compact = true))
        topRow.addView(control("|▶", "下一首") { onNext() }, buttonParams(compact = true))
        topRow.addView(control("⌄", "收起控制面板") { hideToolbar() }, buttonParams())
        topRow.addView(control("×", "关闭桌面歌词") { onClose() }, buttonParams())
        toolbar.addView(topRow, LinearLayout.LayoutParams(maxWidth - dp(16), dp(38)))

        val lowerRow = LinearLayout(appContext).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(1), dp(4), dp(1), 0)
        }
        FloatingLyricsColor.entries.forEach { color ->
            lowerRow.addView(colorSwatch(color), LinearLayout.LayoutParams(dp(30), dp(30)).apply {
                marginEnd = dp(6)
            })
        }
        lowerRow.addView(TextView(appContext).apply {
            text = "A−"
            textSize = 15f
            setTextColor(Color.BLACK)
            gravity = Gravity.CENTER
            contentDescription = "缩小歌词"
            setOnClickListener { onFontSizeDelta(-2); scheduleToolbarHide() }
        }, LinearLayout.LayoutParams(0, dp(34), 1f))
        lowerRow.addView(TextView(appContext).apply {
            text = "A+"
            textSize = 18f
            setTextColor(Color.BLACK)
            gravity = Gravity.CENTER
            contentDescription = "放大歌词"
            setOnClickListener { onFontSizeDelta(2); scheduleToolbarHide() }
        }, LinearLayout.LayoutParams(0, dp(34), 1f))
        toolbar.addView(lowerRow, LinearLayout.LayoutParams(maxWidth - dp(16), dp(38)))
        root.addView(toolbar, LinearLayout.LayoutParams(maxWidth, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
            bottomMargin = dp(8)
        })
        root.addView(lyricText, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT,
        ))
        root.addView(translationText, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT,
        ))
        lyricText.setOnClickListener { toggleToolbar() }
        lyricText.setOnTouchListener(::handleTouch)
    }

    fun hasPermission(): Boolean = Settings.canDrawOverlays(appContext)

    fun show(
        text: String,
        translation: String?,
        title: String,
        isPlaying: Boolean,
        settings: SonaSettings,
        onFontSizeDelta: (Int) -> Unit,
        onColorChange: (FloatingLyricsColor) -> Unit,
        onTogglePlayback: () -> Unit,
        onPrevious: () -> Unit,
        onNext: () -> Unit,
        onClose: () -> Unit,
    ) {
        if (!hasPermission() || text.isBlank()) {
            hide()
            return
        }
        this.onFontSizeDelta = onFontSizeDelta
        this.onColorChange = onColorChange
        this.onTogglePlayback = onTogglePlayback
        this.onPrevious = onPrevious
        this.onNext = onNext
        this.onClose = onClose
        this.isPlaying = isPlaying

        if (lyricText.text.toString() != text) lyricText.text = text
        this.title.text = title
        playbackButton.text = if (isPlaying) "Ⅱ" else "▶"
        val translated = translation?.trim().orEmpty()
        translationText.text = translated
        translationText.visibility = if (settings.showTranslationLyrics && translated.isNotBlank()) View.VISIBLE else View.GONE
        applyStyle(settings)
        if (layoutParams != null) return

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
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
        lyricText.textSize = style.fontSize.toFloat()
        lyricText.setTextColor(style.color.argb)
        lyricText.gravity = if (style.centered) Gravity.CENTER else Gravity.START or Gravity.CENTER_VERTICAL
        translationText.gravity = lyricText.gravity
        lyricText.maxWidth = maxWidth
        translationText.maxWidth = maxWidth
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
                if (hasMoved && !locked) {
                    val screenWidth = appContext.resources.displayMetrics.widthPixels
                    val screenHeight = appContext.resources.displayMetrics.heightPixels
                    val minX = -screenWidth / 2
                    val maxX = (screenWidth / 2 - root.width).coerceAtLeast(minX)
                    val maxY = (screenHeight - root.height).coerceAtLeast(0)
                    params.x = (startX + dx.roundToInt()).coerceIn(minX, maxX)
                    params.y = (startY + dy.roundToInt()).coerceIn(0, maxY)
                    runCatching { windowManager.updateViewLayout(root, params) }
                }
                return true
            }
            MotionEvent.ACTION_UP -> {
                if (!hasMoved) view.performClick() else if (toolbar.visibility == View.VISIBLE) scheduleToolbarHide()
                return true
            }
            MotionEvent.ACTION_CANCEL -> return true
        }
        return true
    }

    private fun toggleToolbar() {
        if (toolbar.visibility == View.VISIBLE) hideToolbar() else {
            toolbar.visibility = View.VISIBLE
            scheduleToolbarHide()
        }
    }

    private fun scheduleToolbarHide() {
        toolbar.removeCallbacks(hideToolbarRunnable)
        toolbar.postDelayed(hideToolbarRunnable, 8_000L)
    }

    private fun hideToolbar() {
        toolbar.removeCallbacks(hideToolbarRunnable)
        toolbar.visibility = View.GONE
    }

    private fun control(text: String, description: String, action: () -> Unit) = TextView(appContext).apply {
        this.text = text
        contentDescription = description
        textSize = 13f
        setTextColor(0xFF202124.toInt())
        gravity = Gravity.CENTER
        minWidth = dp(30)
        minHeight = dp(34)
        setOnClickListener { action(); scheduleToolbarHide() }
    }

    private fun buttonParams(compact: Boolean = false) = LinearLayout.LayoutParams(dp(if (compact) 30 else 34), dp(34))

    private fun colorSwatch(color: FloatingLyricsColor) = View(appContext).apply {
        contentDescription = "歌词颜色${color.label}"
        background = GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(color.argb)
            setStroke(dp(1), 0x30000000)
        }
        setOnClickListener { onColorChange(color); scheduleToolbarHide() }
    }

    private fun lyricView(size: Float, face: Typeface) = TextView(appContext).apply {
        textSize = size
        setTextColor(Color.WHITE)
        typeface = face
        gravity = Gravity.CENTER
        maxLines = 2
        setPadding(dp(10), dp(3), dp(10), dp(3))
        setBackgroundColor(Color.TRANSPARENT)
        setShadowLayer(dp(4).toFloat(), 0f, dp(2).toFloat(), 0xCC000000.toInt())
    }

    fun hide() {
        hideToolbar()
        if (layoutParams != null) runCatching { windowManager.removeView(root) }
        layoutParams = null
        lastStyle = null
    }

    private fun dp(value: Int): Int = (value * density).roundToInt()
}
