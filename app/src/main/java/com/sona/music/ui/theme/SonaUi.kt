package com.sona.music.ui.theme

import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.spring
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

/** Shared Material 3 Expressive layout, shape and motion tokens. */
internal object SonaUi {
    val pageGutter = 16.dp
    val sectionGap = 12.dp
    val compactGap = 8.dp

    /**
     * 圆角程度 (ShapeScale) multiplier applied to every shared radius — m3e `scaleR`
     * semantics: square x0.35, round x1, full x1.6. Written by [SonaTheme]'s SideEffect;
     * [artworkShape] reads it too so cover corners track the same dial.
     */
    var shapeScaleFactor: Float by mutableStateOf(1f)
        private set

    fun setShapeScale(factor: Float) {
        shapeScaleFactor = factor
    }

    val cardRadius: Dp get() = 20.dp * shapeScaleFactor
    val cardShape: RoundedCornerShape get() = RoundedCornerShape(cardRadius)
    val controlShape: RoundedCornerShape get() = RoundedCornerShape(16.dp * shapeScaleFactor)
    val sheetShape: RoundedCornerShape get() = RoundedCornerShape(28.dp * shapeScaleFactor)
    val expressiveShape: RoundedCornerShape get() = RoundedCornerShape(32.dp * shapeScaleFactor)
    val listItemRadius: Dp get() = 28.dp * shapeScaleFactor

    /** 封面圆角随圆角程度缩放：12% 基准 × shapeScaleFactor（方4% ~ 圆19%）。 */
    val artworkShape: RoundedCornerShape
        get() = RoundedCornerShape(percent = (12 * shapeScaleFactor).roundToInt())

    const val motionShortMillis = 160
    const val motionStandardMillis = 240
    const val motionEmphasizedMillis = 360
    const val staggerStepMillis = 28

    // Motion springs — material3 ExpressiveMotionTokens / StandardMotionTokens.
    // Spatial springs move things (headers, pills, sheets); the effects spring only
    // fades/scales and stays critically damped. Expressive is the default for large
    // spatial motion, fast for small snappy parts, standard where liveliness would read
    // as instability (e.g. controls the finger tracks).
    val expressiveSpatialSpring: SpringSpec<Float> = spring(dampingRatio = 0.8f, stiffness = 380f)
    val standardSpatialSpring: SpringSpec<Float> = spring(dampingRatio = 0.9f, stiffness = 700f)
    val fastSpatialSpring: SpringSpec<Float> = spring(dampingRatio = 0.6f, stiffness = 800f)
    val effectsSpring: SpringSpec<Float> = spring(dampingRatio = 1.0f, stiffness = 1600f)
}
