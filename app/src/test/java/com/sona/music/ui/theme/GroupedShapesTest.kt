package com.sona.music.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 分段列表形状（m3e "外侧大圆角、内侧小圆角"）的纯函数单测：
 * 组首行只有上侧是大圆角、组末行只有下侧是大圆角、中间行四角都是小圆角，
 * 真正的单行则四角全大。之前每行都是独立大圆角卡片，这组断言就是为了锁住那个回归。
 */
class GroupedShapesTest {
    private val outer = 28.dp
    private val inner = 8.dp

    @Test fun singleRowIsRoundedOnAllFourCorners() {
        val shape = groupedItemShape(GroupPosition.SINGLE, outer, inner)
        assertEquals(RoundedCornerShape(outer), shape)
    }

    @Test fun firstRowIsLargeOnTopAndSmallOnBottom() {
        assertEquals(
            RoundedCornerShape(outer, outer, inner, inner),
            groupedItemShape(GroupPosition.FIRST, outer, inner),
        )
    }

    @Test fun middleRowIsSmallOnAllFourCorners() {
        assertEquals(RoundedCornerShape(inner), groupedItemShape(GroupPosition.MIDDLE, outer, inner))
    }

    @Test fun lastRowIsLargeOnBottomOnly() {
        assertEquals(
            RoundedCornerShape(inner, inner, outer, outer),
            groupedItemShape(GroupPosition.LAST, outer, inner),
        )
    }

    @Test fun positionsFollowListIndexAndSize() {
        assertEquals(GroupPosition.SINGLE, GroupPosition.of(0, 1))
        assertEquals(GroupPosition.FIRST, GroupPosition.of(0, 3))
        assertEquals(GroupPosition.MIDDLE, GroupPosition.of(1, 3))
        assertEquals(GroupPosition.LAST, GroupPosition.of(2, 3))
        // 越界/空列表不能抛异常，统一落到"单行"或"末行"。
        assertEquals(GroupPosition.SINGLE, GroupPosition.of(0, 0))
        assertEquals(GroupPosition.LAST, GroupPosition.of(9, 3))
    }

    @Test fun squareShapeScaleNeverProducesInvertedCorners() {
        // 方形档：外半径 28*0.35=9.8dp 仍大于内半径 8*0.35=2.8dp，但即便外半径被压到
        // 内半径以下，也必须夹紧到内半径，不能出现负值/反向四角。
        val corner = groupedItemShape(GroupPosition.FIRST, outer = 2.dp, inner = 8.dp)
        assertEquals(RoundedCornerShape(8.dp, 8.dp, 8.dp, 8.dp), corner)
    }

    /**
     * 取形状在给定尺寸下**夹紧后**的四个角半径（px，左上/右上/右下/左下）。
     *
     * 不能走 `createOutline`：`Outline.Rounded` 内部会 `Path.addRoundRect` → 真实
     * `android.graphics.RectF`，纯 JVM 单测里是 "not mocked" 的桩，一碰就抛
     * `Method set in android.graphics.RectF not mocked`。`ClampedRoundedShape` 因此
     * 把夹紧逻辑单独暴露成 `clampedCornersPx`。
     */
    private fun cornersPx(shape: Shape, w: Float, h: Float): FloatArray = when (shape) {
        is ClampedRoundedShape -> shape.clampedCornersPx(Size(w, h), Density(1f))
        // material3 的 Shapes 档位仍是 RoundedCornerShape；四角相等或对称，逐角换算。
        is RoundedCornerShape -> {
            val density = Density(1f)
            val size = Size(w, h)
            // `CornerSize.toPx(Size, Density)` 拿的是 Density 接收者（Density 的扩展），
            // 不能写成 `with(shape) { topStart.toPx(size) }` —— 那样会去找缺 density 的那个重载。
            floatArrayOf(
                with(density) { shape.topStart.toPx(size) },
                with(density) { shape.topEnd.toPx(size) },
                with(density) { shape.bottomEnd.toPx(size) },
                with(density) { shape.bottomStart.toPx(size) },
            )
        }
        else -> error("unsupported shape $shape")
    }

    private fun topStartPx(shape: Shape, w: Float, h: Float): Float = cornersPx(shape, w, h)[0]

    /**
     * 全圆档（44.8dp）作用在 72dp 高的设置行上：圆角必须被夹到 36dp 以内。
     * 之前没有夹紧，2×44.8 > 72 让 `clip` 的圆角轮廓判为无效 → 空裁剪，整行不可见但
     * 仍占位，表现就是"分组的第一行/最后一行整行消失了"。
     */
    @Test fun fullRoundScaleNeverExceedsHalfTheRowHeight() {
        // 全圆档在 72dp 行上的真实圆角：28dp × 1.6 = 44.8dp。
        val corners = cornersPx(groupedRowShape(GroupPosition.FIRST, minHeight = 72.dp), 800f, 216f)
        val limit = minOf(800f, 216f) / 2f
        corners.forEach { corner ->
            assertTrue("圆角 $corner 超过半高 $limit", corner <= limit + 0.01f)
        }
        // 四个角都必须落在这个上限内，且至少有一侧（外圈那两只）用满了上限。
        assertEquals(108f, corners.maxOrNull()!!, 0.01f)
    }

    /** 40dp 小元素（图标底 / 双色圆）在超大半径下退化成圆形，而不是空轮廓。 */
    @Test fun clampedShapeCollapsesToCircleOnTinyElements() {
        assertEquals(20f, cornersPx(cornerShape(44.8.dp), 40f, 40f).first(), 0.01f)
    }

    /** 超大半径（全圆档卡片 32dp×1.6 ≈ 51dp）在 120dp 元素上也只到半高。 */
    @Test fun oversizedRadiusIsCappedAtHalfTheHeight() {
        assertEquals(60f, cornersPx(cornerShape(51.2.dp), 120f, 120f).first(), 0.01f)
    }

    /** 卡片这类没有高度约束的容器仍按 token 取半径，不被额外夹紧。 */
    @Test fun largeSurfacesKeepTheirTokenRadius() {
        assertEquals(32f, cornersPx(cornerShape(32.dp), 1000f, 400f).first(), 0.01f)
    }

    @Test fun themeShapesTrackTheShapeDial() {
        // material3 的 `Shapes(...)` 形参是 `CornerBasedShape`，所以这几档仍是 RoundedCornerShape。
        // 半径经 cornersPx 读取：新版 compose 的 `CornerSize` 不再暴露 `.value`，
        // 而 `Outline.Rounded` 在 JVM 单测里会打到未 mock 的 RectF。给足够大的盒子，
        // 避免 self-clamping 把半径提前收到半高。
        val round = sonaShapes(1f).extraLarge
        val square = sonaShapes(0.35f).extraLarge
        assertTrue(topStartPx(round, 400f, 400f) > topStartPx(square, 400f, 400f))
        // 圆角程度 dial 直接缩放半径：round = 28dp 基线。
        assertEquals(28f, topStartPx(round, 400f, 400f), 0.01f)
    }
}
