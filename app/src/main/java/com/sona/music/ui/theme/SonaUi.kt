package com.sona.music.ui.theme

import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.spring
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp

/** Shared Material 3 Expressive layout, shape and motion tokens. */
internal object SonaUi {
    val pageGutter = 16.dp
    val sectionGap = 12.dp
    val compactGap = 8.dp
    val cardRadius = 20.dp
    val cardShape = RoundedCornerShape(cardRadius)
    val controlShape = RoundedCornerShape(16.dp)
    val sheetShape = RoundedCornerShape(28.dp)
    val expressiveShape = RoundedCornerShape(32.dp)
    val artworkShape = RoundedCornerShape(percent = 12)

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
