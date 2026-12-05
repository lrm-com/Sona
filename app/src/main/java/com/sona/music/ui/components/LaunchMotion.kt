package com.sona.music.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * 开屏 / 欢迎页共用的动效曲线。全部按 M3 Expressive 的语义取值：
 * - 大位移/入场用 emphasized decelerate，退场用 emphasized accelerate；
 * - 元素按 [staggerMillis] 交错入场，而不是一起弹；
 * - 循环呼吸/进度环用线性节奏，避免每次重启的顿挫。
 */
internal object LaunchMotion {
    /** m3 emphasized decelerate：入场 cubic-bezier(0.05, 0.7, 0.1, 1)。 */
    val emphasizedDecelerate = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1f)

    /** m3 emphasized accelerate：退场 cubic-bezier(0.3, 0, 0.8, 0.15)。 */
    val emphasizedAccelerate = CubicBezierEasing(0.3f, 0f, 0.8f, 0.15f)

    const val introMillis = 520
    const val staggerMillis = 70L

    /** 开屏动画总时长；动效关闭时立即结束。 */
    const val splashMillis = 1250L
}

/** 交错入场：第 [index] 个元素延迟 `index * staggerMillis`，返回 0..1 的进度。 */
@Composable
internal fun rememberStaggeredEntry(
    index: Int,
    enabled: Boolean = true,
    durationMillis: Int = 420,
    staggerMillis: Long = LaunchMotion.staggerMillis,
): Float {
    val progress = remember { Animatable(if (enabled) 0f else 1f) }
    LaunchedEffect(enabled) {
        if (enabled) {
            if (index > 0) delay(index * staggerMillis)
            progress.animateTo(1f, tween(durationMillis, easing = LaunchMotion.emphasizedDecelerate))
        } else {
            progress.snapTo(1f)
        }
    }
    return progress.value
}

/**
 * 开屏（splash）：与 Android 12+ 的系统 splash 无缝衔接 —— 同一个标志居中、同一底色，
 * 随后径向光晕亮起、品牌字上浮，最后整体淡出。全程 [LaunchMotion.splashMillis]。
 * 动效关闭（系统动画为 0 / 省电）时 [onFinished] 立即回调。
 *
 * 冷启动的第一帧由 themes.xml 的 `windowSplashScreen*` 属性负责，这里只画 Compose 层，
 * 因此不会出现"白屏 → 内容"的闪烁。
 */
@Composable
internal fun SonaSplashScreen(
    enabled: Boolean = true,
    onFinished: () -> Unit,
) {
    val logo = remember { Animatable(0f) }
    val word = remember { Animatable(0f) }
    val exit = remember { Animatable(0f) }
    LaunchedEffect(enabled) {
        if (!enabled) {
            onFinished()
            return@LaunchedEffect
        }
        launch { logo.animateTo(1f, tween(560, easing = LaunchMotion.emphasizedDecelerate)) }
        launch {
            delay(220)
            word.animateTo(1f, tween(420, easing = LaunchMotion.emphasizedDecelerate))
        }
        delay(LaunchMotion.splashMillis - 260)
        exit.animateTo(1f, tween(260, easing = LaunchMotion.emphasizedAccelerate))
        onFinished()
    }
    BoxWithConstraints(
        Modifier
            .fillMaxSize()
            .graphicsLayer { alpha = 1f - exit.value }
            .testTag("sona-splash"),
    ) {
        val accent = MaterialTheme.colorScheme.primary
        val background = MaterialTheme.colorScheme.background
        Canvas(Modifier.fillMaxSize()) {
            drawRect(background)
            // 一层很淡的径向主色光晕，随 logo 一起"点亮"；不是彩色大块。
            val radius = size.minDimension * (0.32f + 0.28f * logo.value)
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(accent.copy(alpha = 0.15f * logo.value), Color.Transparent),
                    center = center,
                    radius = radius,
                ),
                radius = radius,
                center = center,
            )
            // 品牌化的进度弧：从 -90° 起扫，暗示"正在唤醒"。
            val ringRadius = size.minDimension * 0.2f
            if (logo.value > 0f) {
                drawArc(
                    color = accent.copy(alpha = 0.45f * logo.value),
                    startAngle = -90f,
                    sweepAngle = 200f * logo.value,
                    useCenter = false,
                    topLeft = center - Offset(ringRadius, ringRadius),
                    size = Size(ringRadius * 2f, ringRadius * 2f),
                    style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round),
                )
            }
        }
        Column(
            Modifier
                .align(Alignment.Center)
                .graphicsLayer {
                    val scale = 0.86f + 0.14f * logo.value
                    scaleX = scale
                    scaleY = scale
                    alpha = logo.value
                },
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            SonaMark(size = 104.dp)
        }
        val wordOffsetPx = with(LocalDensity.current) { 96.dp.toPx() }
        Column(
            Modifier
                .align(Alignment.Center)
                .graphicsLayer { translationY = wordOffsetPx },
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                "Sona",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.graphicsLayer {
                    alpha = word.value
                    translationY = (1f - word.value) * 12f
                },
            )
            Text(
                "听见热爱",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.graphicsLayer {
                    alpha = word.value * 0.92f
                    translationY = (1f - word.value) * 18f
                },
            )
        }
    }
}

/**
 * Sona 标志：圆角底板 + 三根圆头声波竖条（中间一根用主色强调）。
 * 纯画布绘制，不依赖位图，任何尺寸/密度下都清晰，并且跟随主题 accent。
 */
@Composable
internal fun SonaMark(size: Dp, modifier: Modifier = Modifier) {
    val accent = MaterialTheme.colorScheme.primary
    val container = MaterialTheme.colorScheme.primaryContainer
    val onContainer = MaterialTheme.colorScheme.onPrimaryContainer
    Canvas(modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val radius = w * 0.3f
        drawRoundRect(
            color = container,
            cornerRadius = CornerRadius(radius, radius),
            size = Size(w, h),
        )
        val barWidth = w * 0.13f
        val gap = w * 0.1f
        val centerX = w / 2f
        val heights = listOf(0.34f, 0.62f, 0.44f)
        heights.forEachIndexed { index, ratio ->
            val barHeight = h * ratio
            val left = centerX + (index - 1) * (barWidth + gap) - barWidth / 2f
            drawRoundRect(
                color = if (index == 1) accent else onContainer,
                topLeft = Offset(left, h / 2f - barHeight / 2f),
                size = Size(barWidth, barHeight),
                cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f),
            )
        }
    }
}
