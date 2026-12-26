package com.sona.music.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path

/** Four matching Bézier segments interpolate between a circle and a soft organic shape. */
@Composable
internal fun OrganicBlob(active: Boolean, color: Color, modifier: Modifier = Modifier) {
    val motion = rememberPlayerMotionEnabled()
    val amount by animateFloatAsState(
        targetValue = if (active) 1f else 0f,
        animationSpec = if (motion) spring(dampingRatio = 0.85f, stiffness = 300f) else snap(),
        label = "organicShapeMorph",
    )
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val t = amount.coerceIn(0f, 1f)
        val path = Path().apply {
            moveTo(w * .5f, h * (.04f + .03f * t))
            cubicTo(w * (.75f + .06f * t), h * (.04f - .02f * t), w * (.96f + .02f * t), h * (.25f + .05f * t), w * .96f, h * .5f)
            cubicTo(w * (.96f - .04f * t), h * (.75f + .05f * t), w * (.75f + .02f * t), h * (.96f - .04f * t), w * .5f, h * .96f)
            cubicTo(w * (.25f - .05f * t), h * (.96f + .01f * t), w * (.04f + .03f * t), h * (.75f - .04f * t), w * .04f, h * .5f)
            cubicTo(w * (.04f + .05f * t), h * (.25f - .04f * t), w * (.25f - .02f * t), h * (.04f + .04f * t), w * .5f, h * (.04f + .03f * t))
            close()
        }
        drawPath(path, color)
    }
}
