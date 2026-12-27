// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 lrm-com

package com.sona.music.ui.components

import android.graphics.LinearGradient
import android.graphics.RenderEffect as AndroidRenderEffect
import android.graphics.Shader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlin.math.ceil
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * One real content tree, one alpha mask. On API 31+ only small edge strips are blurred;
 * no per-frame bitmap readback, CPU blur or duplicate clickable/accessibility elements.
 * API 26–30 intentionally use the same feathering without pretending RenderEffect works.
 */
@Composable
internal fun Modifier.softEdges(top: Dp = 20.dp, bottom: Dp = 28.dp, blur: Boolean = true): Modifier {
    if (top <= 0.dp && bottom <= 0.dp) return this
    val enableBlur = blur && rememberPlayerMotionEnabled()
    val source = rememberGraphicsLayer()
    val upper = rememberGraphicsLayer()
    val lower = rememberGraphicsLayer()
    // 关键：这里**不能** `clipToBounds()`。羽化蒙版（DstIn 渐变）画在内容之上，越界的内容
    // 本应由渐变淡出；一旦硬裁到视口，交错波里被钉在原位的行、以及逐字高亮抬升的笔锋就会
    // 在视口边缘被切出直边。离屏合成仍保留（蒙版需要独立图层），但不再裁剪内容。
    return Modifier.graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }.drawWithCache {
        val topPx = min(top.toPx().coerceAtLeast(0f), size.height / 4f)
        val bottomPx = min(bottom.toPx().coerceAtLeast(0f), size.height / 4f)
        val radius = 2.5.dp.toPx()
        val gpu = enableBlur && Build.VERSION.SDK_INT >= 31 && size.width > 0 && size.height > 0
        val w = size.width.roundToInt().coerceAtLeast(1)
        val h = size.height.roundToInt().coerceAtLeast(1)
        val topHeight = ceil(topPx + radius * 2f).toInt().coerceIn(1, h)
        val bottomHeight = ceil(bottomPx + radius * 2f).toInt().coerceIn(1, h)
        if (gpu) {
            source.clip = true
            upper.clip = true
            lower.clip = true
            upper.renderEffect = edgeBlur(topHeight.toFloat(), topPx, radius, true)
            lower.renderEffect = edgeBlur(bottomHeight.toFloat(), bottomPx, radius, false)
        }
        val fade = Brush.verticalGradient(
            0f to if (topPx > 0) Color.Transparent else Color.White,
            (topPx / size.height.coerceAtLeast(1f)) to Color.White,
            (1f - bottomPx / size.height.coerceAtLeast(1f)) to Color.White,
            1f to if (bottomPx > 0) Color.Transparent else Color.White,
        )
        onDrawWithContent {
            if (gpu && (topPx > 0f || bottomPx > 0f)) {
                source.record(this, layoutDirection, IntSize(w, h)) { this@onDrawWithContent.drawContent() }
                drawLayer(source)
                if (topPx > 0f) {
                    upper.record(this, layoutDirection, IntSize(w, topHeight)) { drawLayer(source) }
                    drawLayer(upper)
                }
                if (bottomPx > 0f) {
                    lower.record(this, layoutDirection, IntSize(w, bottomHeight)) {
                        translate(top = -(h - bottomHeight).toFloat()) { drawLayer(source) }
                    }
                    translate(top = (h - bottomHeight).toFloat()) { drawLayer(lower) }
                }
            } else drawContent()
            if (topPx > 0f || bottomPx > 0f) drawRect(fade, blendMode = BlendMode.DstIn)
        }
    }
}

@RequiresApi(31)
private fun edgeBlur(height: Float, fadeHeight: Float, radius: Float, top: Boolean): androidx.compose.ui.graphics.RenderEffect {
    val gradient = LinearGradient(0f, if (top) 0f else height - fadeHeight, 0f, if (top) fadeHeight.coerceAtLeast(1f) else height,
        if (top) android.graphics.Color.WHITE else android.graphics.Color.TRANSPARENT,
        if (top) android.graphics.Color.TRANSPARENT else android.graphics.Color.WHITE, Shader.TileMode.CLAMP)
    val blur = AndroidRenderEffect.createBlurEffect(radius, radius, Shader.TileMode.CLAMP)
    val mask = AndroidRenderEffect.createShaderEffect(gradient)
    return AndroidRenderEffect.createBlendModeEffect(blur, mask, android.graphics.BlendMode.DST_IN).asComposeRenderEffect()
}
