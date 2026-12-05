package com.sona.music.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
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

    @Test fun themeShapesTrackTheShapeDial() {
        // material3 的 Shapes 暴露的是 CornerBasedShape，这里取回具体的圆角形状再比较半径。
        val round = sonaShapes(1f).extraLarge as RoundedCornerShape
        val square = sonaShapes(0.35f).extraLarge as RoundedCornerShape
        assertTrue(round.topStart.value > square.topStart.value)
        assertEquals(round.topStart, round.topEnd)
        // 圆角程度 dial 直接缩放半径：round = 28dp 基线。
        assertEquals(28f, round.topStart.value, 0.01f)
    }
}
