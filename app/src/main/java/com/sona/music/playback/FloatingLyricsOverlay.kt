// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 lrm-com

package com.sona.music.playback

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.provider.Settings
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import com.sona.music.R
import com.sona.music.data.FloatingLyricsColor
import com.sona.music.data.SonaSettings
import kotlin.math.abs
import kotlin.math.roundToInt

/** A compact control palette in its own window; opening it never reflows the lyric text. */
internal class FloatingLyricsOverlay(context: Context) {
    private val appContext = context.applicationContext
    private val windowManager = appContext.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    private val density = appContext.resources.displayMetrics.density
    private val touchSlop = ViewConfiguration.get(appContext).scaledTouchSlop
    private val maxWidth = (appContext.resources.displayMetrics.widthPixels - dp(24)).coerceAtLeast(dp(1))

    // Keep the lyric window independent from the toolbar window. Its gravity and y coordinate
    // remain unchanged when controls are shown, hidden, or resized.
    private val lyricsRoot = LinearLayout(appContext).apply {
        orientation = LinearLayout.VERTICAL
        gravity = Gravity.CENTER
        setBackgroundColor(Color.TRANSPARENT)
        clipChildren = false
        clipToPadding = false
    }
    private val toolbar = LinearLayout(appContext).apply {
        orientation = LinearLayout.VERTICAL
        gravity = Gravity.CENTER
        setPadding(dp(12), dp(10), dp(12), dp(10))
        background = GradientDrawable(
            GradientDrawable.Orientation.TL_BR,
            intArrayOf(0xF52A303B.toInt(), 0xF2161920.toInt()),
        ).apply {
            cornerRadius = dp(24).toFloat()
            setStroke(dp(1), 0x36FFFFFF)
        }
        elevation = dp(12).toFloat()
    }
    private val caption = TextView(appContext).apply {
        text = "桌面歌词"
        textSize = 10f
        setTextColor(0xFFADB4C2.toInt())
        gravity = Gravity.CENTER_VERTICAL
    }
    private val title = TextView(appContext).apply {
        textSize = 14f
        setTextColor(Color.WHITE)
        typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
        maxLines = 1
        ellipsize = android.text.TextUtils.TruncateAt.END
        gravity = Gravity.CENTER_VERTICAL
    }
    private val lyricText = lyricView(20f, Typeface.create("sans-serif-medium", Typeface.NORMAL)).apply {
        contentDescription = "桌面歌词；轻触显示或收起控制面板，拖动可移动"
    }
    private val translationText = lyricView(15f, Typeface.create("sans-serif", Typeface.NORMAL)).apply {
        contentDescription = "桌面歌词译文"
        visibility = View.GONE
    }
    private val romanizationText = lyricView(14f, Typeface.create("sans-serif", Typeface.NORMAL)).apply {
        contentDescription = "桌面歌词音译"
        visibility = View.GONE
    }

    private lateinit var lockButton: ImageButton
    private lateinit var playbackButton: ImageButton
    private lateinit var translationButton: LinearLayout
    private lateinit var translationIcon: ImageView
    private lateinit var translationLabel: TextView
    private var lyricsParams: WindowManager.LayoutParams? = null
    private var toolbarParams: WindowManager.LayoutParams? = null
    private var locked = false
    private var downX = 0f
    private var downY = 0f
    private var startX = 0
    private var startY = 0
    private var hasMoved = false
    private var lastStyle: OverlayStyle? = null
    private var onFontSizeDelta: (Int) -> Unit = {}
    private var onColorChange: (FloatingLyricsColor) -> Unit = {}
    private val swatchDots = mutableMapOf<FloatingLyricsColor, View>()
    private var onTranslationToggle: () -> Unit = {}
    private var onLockedChange: (Boolean) -> Unit = {}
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
        buildToolbar()
        lyricsRoot.addView(lyricText, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT,
        ))
        lyricsRoot.addView(translationText, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT,
        ))
        lyricsRoot.addView(romanizationText, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT,
        ))
        lyricText.setOnClickListener { toggleToolbar() }
        translationText.setOnClickListener { toggleToolbar() }
        lyricText.setOnTouchListener(::handleTouch)
        translationText.setOnTouchListener(::handleTouch)
    }

    private fun buildToolbar() {
        val contentWidth = (maxWidth - dp(24)).coerceAtLeast(dp(200))
        val header = LinearLayout(appContext).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val labels = LinearLayout(appContext).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_VERTICAL
        }
        labels.addView(caption, LinearLayout.LayoutParams(-1, dp(16)))
        labels.addView(title, LinearLayout.LayoutParams(-1, dp(24)))
        header.addView(labels, LinearLayout.LayoutParams(0, dp(48), 1f).apply {
            marginStart = dp(4)
            marginEnd = dp(4)
        })
        lockButton = iconButton(R.drawable.ic_lyrics_lock, "锁定桌面歌词位置") {
            locked = !locked
            updateLockButton()
            onLockedChange(locked)
        }
        updateLockButton()
        header.addView(lockButton, buttonParams())
        header.addView(iconButton(R.drawable.ic_lyrics_close, "关闭桌面歌词") { onClose() }, buttonParams())
        toolbar.addView(header, LinearLayout.LayoutParams(contentWidth, dp(48)))

        val transport = LinearLayout(appContext).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        transport.addView(iconButton(R.drawable.ic_lyrics_previous, "上一首") { onPrevious() }, buttonParams())
        playbackButton = iconButton(R.drawable.ic_lyrics_pause, "播放或暂停", prominent = true) { onTogglePlayback() }
        transport.addView(playbackButton, buttonParams(prominent = true))
        transport.addView(iconButton(R.drawable.ic_lyrics_next, "下一首") { onNext() }, buttonParams())
        translationIcon = ImageView(appContext).apply {
            setImageResource(R.drawable.ic_lyrics_translate)
            scaleType = ImageView.ScaleType.CENTER_INSIDE
        }
        translationLabel = TextView(appContext).apply {
            text = "译文"
            textSize = 12f
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            gravity = Gravity.CENTER_VERTICAL
        }
        translationButton = LinearLayout(appContext).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            setPadding(dp(8), 0, dp(10), 0)
            contentDescription = "显示桌面歌词翻译"
            isClickable = true
            isFocusable = true
            addView(translationIcon, LinearLayout.LayoutParams(dp(20), dp(20)))
            addView(translationLabel, LinearLayout.LayoutParams(-2, -1).apply { marginStart = dp(4) })
            setOnClickListener { onTranslationToggle(); scheduleToolbarHide() }
        }
        transport.addView(translationButton, LinearLayout.LayoutParams(0, dp(40), 1f).apply {
            marginStart = dp(4)
        })
        toolbar.addView(transport, LinearLayout.LayoutParams(contentWidth, dp(52)))

        toolbar.addView(View(appContext).apply {
            setBackgroundColor(0x24FFFFFF)
        }, LinearLayout.LayoutParams(contentWidth, dp(1)).apply {
            topMargin = dp(4)
            bottomMargin = dp(6)
        })
        toolbar.addView(TextView(appContext).apply {
            text = "歌词样式"
            textSize = 11f
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            setTextColor(0xFFADB4C2.toInt())
            gravity = Gravity.CENTER_VERTICAL
        }, LinearLayout.LayoutParams(contentWidth, dp(18)))
        val palette = LinearLayout(appContext).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        FloatingLyricsColor.themeOptions.forEach { color ->
            palette.addView(colorSwatch(color), LinearLayout.LayoutParams(dp(38), dp(40)))
        }
        toolbar.addView(HorizontalScrollView(appContext).apply {
            isHorizontalScrollBarEnabled = false
            addView(palette, ViewGroup.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(40)))
        }, LinearLayout.LayoutParams(contentWidth, dp(42)))
        val fontOptions = LinearLayout(appContext).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        fontOptions.addView(textButton("A−", "缩小歌词") {
            onFontSizeDelta(-2)
            scheduleToolbarHide()
        }, LinearLayout.LayoutParams(0, dp(40), 1f))
        fontOptions.addView(textButton("A+", "放大歌词") {
            onFontSizeDelta(2)
            scheduleToolbarHide()
        }, LinearLayout.LayoutParams(0, dp(40), 1f))
        toolbar.addView(fontOptions, LinearLayout.LayoutParams(contentWidth, dp(42)))
    }

    fun hasPermission(): Boolean = Settings.canDrawOverlays(appContext)

    fun show(
        text: String,
        translation: String?,
        romanization: String?,
        hasTranslation: Boolean,
        title: String,
        isPlaying: Boolean,
        settings: SonaSettings,
        onFontSizeDelta: (Int) -> Unit,
        onColorChange: (FloatingLyricsColor) -> Unit,
        onTranslationToggle: () -> Unit,
        onTogglePlayback: () -> Unit,
        onPrevious: () -> Unit,
        onNext: () -> Unit,
        onClose: () -> Unit,
        onLockedChange: (Boolean) -> Unit,
    ) {
        if (!hasPermission() || text.isBlank()) {
            hide()
            return
        }
        this.onFontSizeDelta = onFontSizeDelta
        this.onColorChange = onColorChange
        this.onTranslationToggle = onTranslationToggle
        this.onLockedChange = onLockedChange
        this.onTogglePlayback = onTogglePlayback
        this.onPrevious = onPrevious
        this.onNext = onNext
        this.onClose = onClose
        if (locked != settings.floatingLyricsLocked) {
            locked = settings.floatingLyricsLocked
            updateLockButton()
        }

        if (lyricText.text.toString() != text) lyricText.text = text
        this.title.text = title.ifBlank { "桌面歌词" }
        playbackButton.setImageResource(if (isPlaying) R.drawable.ic_lyrics_pause else R.drawable.ic_lyrics_play)
        playbackButton.contentDescription = if (isPlaying) "暂停播放" else "继续播放"
        val translated = translation?.trim().orEmpty()
        val romanized = romanization?.trim().orEmpty()
        translationText.text = translated
        romanizationText.text = romanized
        translationText.visibility = if (settings.showTranslationLyrics && translated.isNotBlank()) View.VISIBLE else View.GONE
        romanizationText.visibility = if (settings.showRomanizedLyrics && romanized.isNotBlank()) View.VISIBLE else View.GONE
        translationButton.visibility = if (hasTranslation) View.VISIBLE else View.GONE
        translationButton.contentDescription = if (settings.showTranslationLyrics) "隐藏桌面歌词翻译" else "显示桌面歌词翻译"
        translationButton.background = rippleBackground(rounded = true, selected = settings.showTranslationLyrics)
        val translationTint = if (settings.showTranslationLyrics) BLUE else MUTED
        translationIcon.imageTintList = ColorStateList.valueOf(translationTint)
        translationLabel.setTextColor(if (settings.showTranslationLyrics) Color.WHITE else 0xFFADB4C2.toInt())
        applyStyle(settings)
        ensureLyricsWindow()
        if (toolbarParams != null) updateToolbarPosition()
    }

    private fun ensureLyricsWindow() {
        if (lyricsParams != null) return
        val params = windowParams().apply {
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            y = (appContext.resources.displayMetrics.heightPixels * .22f).roundToInt()
        }
        runCatching { windowManager.addView(lyricsRoot, params) }
            .onSuccess { lyricsParams = params }
            .onFailure { lyricsParams = null }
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
        translationText.setTextColor(withAlpha(style.color.argb, 0xD8))
        romanizationText.setTextColor(withAlpha(style.color.argb, 0xBC))
        lyricText.gravity = if (style.centered) Gravity.CENTER else Gravity.START or Gravity.CENTER_VERTICAL
        translationText.gravity = lyricText.gravity
        romanizationText.gravity = lyricText.gravity
        lyricText.maxWidth = maxWidth
        translationText.maxWidth = maxWidth
        romanizationText.maxWidth = maxWidth
        swatchDots.forEach { (color, dot) ->
            dot.background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(color.argb)
                val selected = color == style.color
                setStroke(dp(if (selected) 2 else 1), if (selected) BLUE else 0x55000000)
            }
        }
        lastStyle = style
    }

    private fun handleTouch(view: View, event: MotionEvent): Boolean {
        val params = lyricsParams ?: return false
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
                    val halfWindow = lyricsRoot.width / 2
                    val minX = -screenWidth / 2 + halfWindow
                    val maxX = screenWidth / 2 - halfWindow
                    params.x = (startX + dx.roundToInt()).coerceIn(minX, maxX)
                    params.y = startY + dy.roundToInt()
                        .coerceIn(0, (screenHeight - lyricsRoot.height).coerceAtLeast(0))
                    runCatching { windowManager.updateViewLayout(lyricsRoot, params) }
                    if (toolbarParams != null) updateToolbarPosition()
                }
                return true
            }
            MotionEvent.ACTION_UP -> {
                if (!hasMoved) view.performClick() else if (toolbarParams != null) scheduleToolbarHide()
                return true
            }
            MotionEvent.ACTION_CANCEL -> return true
        }
        return true
    }

    private fun toggleToolbar() {
        if (toolbarParams != null) hideToolbar() else showToolbar()
    }

    private fun showToolbar() {
        if (lyricsParams == null || !hasPermission()) return
        toolbar.visibility = View.VISIBLE
        toolbar.visibility = View.INVISIBLE
        toolbar.measure(
            View.MeasureSpec.makeMeasureSpec(maxWidth, View.MeasureSpec.AT_MOST),
            View.MeasureSpec.makeMeasureSpec(appContext.resources.displayMetrics.heightPixels, View.MeasureSpec.AT_MOST),
        )
        val params = windowParams().apply {
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            x = lyricsParams?.x ?: 0
        }
        toolbarParams = params
        updateToolbarPosition()
        toolbar.visibility = View.VISIBLE
        runCatching { windowManager.addView(toolbar, params) }
            .onFailure { toolbarParams = null; toolbar.visibility = View.GONE }
            .onSuccess { scheduleToolbarHide() }
    }

    private fun updateToolbarPosition() {
        val lyricWindow = lyricsParams ?: return
        val params = toolbarParams ?: return
        toolbar.measure(
            View.MeasureSpec.makeMeasureSpec(maxWidth, View.MeasureSpec.AT_MOST),
            View.MeasureSpec.makeMeasureSpec(appContext.resources.displayMetrics.heightPixels, View.MeasureSpec.AT_MOST),
        )
        params.x = lyricWindow.x
        val above = lyricWindow.y - toolbar.measuredHeight - dp(8)
        params.y = if (above >= 0) above else (lyricWindow.y + lyricsRoot.height + dp(8))
            .coerceAtMost((appContext.resources.displayMetrics.heightPixels - toolbar.measuredHeight).coerceAtLeast(0))
        runCatching {
            if (toolbar.isAttachedToWindow) windowManager.updateViewLayout(toolbar, params)
        }
    }

    private fun scheduleToolbarHide() {
        toolbar.removeCallbacks(hideToolbarRunnable)
        toolbar.postDelayed(hideToolbarRunnable, 8_000L)
    }

    private fun hideToolbar() {
        toolbar.removeCallbacks(hideToolbarRunnable)
        toolbarParams?.let { runCatching { windowManager.removeView(toolbar) } }
        toolbarParams = null
        toolbar.visibility = View.GONE
    }

    private fun updateLockButton() {
        lockButton.setImageResource(if (locked) R.drawable.ic_lyrics_lock else R.drawable.ic_lyrics_unlock)
        lockButton.contentDescription = if (locked) "解除位置锁定" else "锁定桌面歌词位置"
        lockButton.imageTintList = ColorStateList.valueOf(if (locked) BLUE else Color.WHITE)
    }

    private fun iconButton(
        icon: Int,
        description: String,
        prominent: Boolean = false,
        action: () -> Unit,
    ): ImageButton = ImageButton(appContext).apply {
        setImageResource(icon)
        contentDescription = description
        scaleType = ImageView.ScaleType.CENTER
        imageTintList = ColorStateList.valueOf(Color.WHITE)
        background = rippleBackground(rounded = true, prominent = prominent)
        minimumWidth = dp(40)
        minimumHeight = dp(40)
        setPadding(dp(9), dp(9), dp(9), dp(9))
        setOnClickListener { action(); if (description != "关闭桌面歌词") scheduleToolbarHide() }
    }

    private fun textButton(text: String, description: String, action: () -> Unit) = TextView(appContext).apply {
        this.text = text
        contentDescription = description
        textSize = if (text == "A+") 17f else 15f
        setTextColor(Color.WHITE)
        gravity = Gravity.CENTER
        minimumWidth = dp(40)
        minimumHeight = dp(40)
        background = rippleBackground(rounded = true)
        setOnClickListener { action() }
    }

    private fun colorSwatch(color: FloatingLyricsColor) = FrameLayout(appContext).apply {
        contentDescription = "歌词颜色${color.label}"
        isClickable = true
        isFocusable = true
        background = rippleBackground(rounded = false)
        val dot = View(appContext).apply {
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(color.argb)
                setStroke(dp(1), 0x55000000)
            }
        }
        swatchDots[color] = dot
        addView(dot, FrameLayout.LayoutParams(dp(22), dp(22), Gravity.CENTER))
        setOnClickListener { onColorChange(color); scheduleToolbarHide() }
    }

    private fun rippleBackground(
        rounded: Boolean,
        selected: Boolean = false,
        prominent: Boolean = false,
    ): RippleDrawable {
        val background = GradientDrawable().apply {
            if (rounded) cornerRadius = dp(14).toFloat() else shape = GradientDrawable.OVAL
            val fill = when {
                prominent -> BLUE
                selected -> 0x442868E8
                rounded -> 0x20FFFFFF
                else -> Color.TRANSPARENT
            }
            setColor(fill)
        }
        val mask = GradientDrawable().apply {
            if (rounded) cornerRadius = dp(14).toFloat() else shape = GradientDrawable.OVAL
            setColor(Color.WHITE)
        }
        return RippleDrawable(ColorStateList.valueOf(0x33FFFFFF), background, mask)
    }

    private fun withAlpha(color: Int, alpha: Int): Int =
        Color.argb(alpha, Color.red(color), Color.green(color), Color.blue(color))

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

    private fun windowParams() = WindowManager.LayoutParams(
        WindowManager.LayoutParams.WRAP_CONTENT,
        WindowManager.LayoutParams.WRAP_CONTENT,
        WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
        WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
        PixelFormat.TRANSLUCENT,
    )

    fun hide() {
        hideToolbar()
        lyricsParams?.let { runCatching { windowManager.removeView(lyricsRoot) } }
        lyricsParams = null
        lastStyle = null
    }

    private fun buttonParams(prominent: Boolean = false) =
        LinearLayout.LayoutParams(dp(if (prominent) 48 else 44), dp(if (prominent) 48 else 44)).apply {
            if (prominent) {
                val margin = dp(2)
                setMargins(margin, 0, margin, 0)
            }
        }

    private fun dp(value: Int): Int = (value * density).roundToInt()

    private companion object {
        const val INK = 0xFF242832.toInt()
        const val MUTED = 0xFF777D88.toInt()
        const val BLUE = 0xFF2868E8.toInt()
    }
}
