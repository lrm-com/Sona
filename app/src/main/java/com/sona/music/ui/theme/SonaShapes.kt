package com.sona.music.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

/**
 * Material 3 Expressive 的组形状（"分段列表"）：一整块容器只有**外侧**是整体大圆角，
 * 相邻两行之间的**内侧**是小圆角：
 *
 * ```
 *  ╭───────────────╮  ← 外圈大圆角 (extraLarge)
 *  │  row 1        │
 *  ├─────────┬─────┤  ← 相邻处小圆角 (small)
 *  │  row 2  │
 *  ├─────────┴─────┤
 *  │  row 3        │
 *  ╰───────────────╯  ← 外圈大圆角
 * ```
 *
 * 之前设置/列表给**每一行**独立 card 圆角 + 行缝，视觉上是"一串药丸叠罗汉"，与截图的
 * "一整块大圆角板 + 内侧小圆角"不一致。分段列表统一走 [SonaGroupShapes.itemShape]。
 */
internal object SonaGroupShapes {
    /** 组外侧圆角 = extraLarge（28dp 基线）。 */
    val outerRadius: Dp get() = 28.dp * SonaUi.shapeScaleFactor

    /** 相邻行的内侧圆角 = small（8dp 基线）。 */
    val innerRadius: Dp get() = 8.dp * SonaUi.shapeScaleFactor

    fun itemShape(position: GroupPosition): RoundedCornerShape =
        groupedItemShape(position, outerRadius, innerRadius)
}

/** 一个列表项在分组容器中的位置，决定哪一侧用外圈大圆角、哪一侧用内圈小圆角。 */
internal enum class GroupPosition {
    /** 组里只有一行：四角都是外侧大圆角。 */
    SINGLE,

    /** 组首行：上侧大圆角、下侧小圆角（与下一行贴合）。 */
    FIRST,

    /** 组中间行：四角都是内侧小圆角。 */
    MIDDLE,

    /** 组末行：上侧小圆角、下侧大圆角。 */
    LAST;

    companion object {
        fun of(index: Int, count: Int): GroupPosition = when {
            count <= 1 -> SINGLE
            index <= 0 -> FIRST
            index >= count - 1 -> LAST
            else -> MIDDLE
        }
    }
}

/**
 * 纯函数版本（固定单测）：首行上大、末行下大、中间四角小。外半径小于内半径时按内半径
 * 夹紧，避免"方形"档出现反向圆角。
 */
internal fun groupedItemShape(position: GroupPosition, outer: Dp, inner: Dp): RoundedCornerShape {
    val big = if (outer > inner) outer else inner
    return when (position) {
        GroupPosition.SINGLE -> RoundedCornerShape(big)
        GroupPosition.FIRST -> RoundedCornerShape(big, big, inner, inner)
        GroupPosition.MIDDLE -> RoundedCornerShape(inner)
        GroupPosition.LAST -> RoundedCornerShape(inner, inner, big, big)
    }
}

/**
 * m3 1.4 的 `Shapes` 增加了 expressive 档位（largeIncreased / extraLargeIncreased /
 * extraExtraLarge / none）。SonaTheme 之前**没有传 Shapes**，于是 material3 自带组件全部
 * 落在基线档，与 `SonaUi` 的自定义圆角 token 两套并存 —— 这既是"有些组件圆、有些方"的
 * 根源，也让"圆角程度"dial 无法作用于 material3 自带组件。这个函数把同一套半径喂给
 * material3，保证两者永远一致。
 */
internal fun sonaShapes(scale: Float): Shapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp * scale),
    small = RoundedCornerShape(8.dp * scale),
    medium = RoundedCornerShape(12.dp * scale),
    large = RoundedCornerShape(16.dp * scale),
    largeIncreased = RoundedCornerShape(20.dp * scale),
    extraLarge = RoundedCornerShape(28.dp * scale),
    extraLargeIncreased = RoundedCornerShape(32.dp * scale),
    extraExtraLarge = RoundedCornerShape(48.dp * scale),
    full = RoundedCornerShape(percent = 50),
    none = SquareShape,
)

/** 直角形状：`none` 档位（m3e 的 none 就是真直角）。 */
private val SquareShape: Shape = object : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline =
        Outline.Rounded(
            RoundRect(
                left = 0f, top = 0f, right = size.width, bottom = size.height,
                cornerRadius = CornerRadius.Zero,
            ),
        )
}
