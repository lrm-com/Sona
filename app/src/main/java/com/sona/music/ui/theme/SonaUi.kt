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

    /** 分段列表（歌曲/设置/歌单行）在同一分组内的间距，不含两侧外边距。 */
    val groupedItemGap = 2.dp

    /**
     * 长列表行（歌曲行）的分段间距：m3e 的 list 是一整条连续的面，行间只有发丝级分隔，
     * 否则一屏十几行会散成一地小卡片。设置/选项这类短列表仍用 [groupedItemGap]。
     */
    val groupedRowGap = 1.dp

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

    /** 分组容器外侧的大圆角（整个列表块的四角）。 */
    val groupOuterRadius: Dp get() = SonaGroupShapes.outerRadius

    /** 分组内相邻行的内侧小圆角。 */
    val groupInnerRadius: Dp get() = SonaGroupShapes.innerRadius

    /** 分段行的形状：首行上大、末行下大、中间四角小。 */
    fun groupedShape(position: GroupPosition): RoundedCornerShape =
        SonaGroupShapes.itemShape(position)

    /** m3e 小控件（chip / 图标按钮）用的胶囊。 */
    val pillShape: RoundedCornerShape get() = RoundedCornerShape(percent = 50)

    /** 给不吃卡片 token 的组件单独按 dial 取值（如电台面板的 24/28dp）。 */
    fun radius(base: Dp): Dp = base * shapeScaleFactor

    /**
     * 列表里的小封面（榜单单封面、推荐封面等 56–96dp 的方形图）用的固定圆角：
     * 比 card 小一档，随 dial 缩放，避免"大图 12%、小图同比例"导致的过圆。
     */
    val coverShape: RoundedCornerShape get() = RoundedCornerShape(radius(12.dp))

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
