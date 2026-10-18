package com.sona.music.ui.components

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HeaderCollapsePolicyTest {

    private val range = 400f

    @Test
    fun fingerUpCollapsesHeaderFirst() {
        // available.y < 0 = 手指上滑：优先消耗给头部收起
        assertEquals(-200.0, HeaderCollapsePolicy.consumeCollapse(-200f, 0f, range).toDouble(), 1e-4)
        assertEquals(-50.0, HeaderCollapsePolicy.consumeCollapse(-200f, 350f, range).toDouble(), 1e-4)
        // 头部已完全收起：不再消耗，交给列表滚动
        assertEquals(0.0, HeaderCollapsePolicy.consumeCollapse(-200f, range, range).toDouble(), 1e-4)
        // 手指下滑：不消耗
        assertEquals(0.0, HeaderCollapsePolicy.consumeCollapse(100f, 0f, range).toDouble(), 1e-4)
    }

    @Test
    fun fingerDownAtListTopExpandsHeader() {
        assertEquals(120.0, HeaderCollapsePolicy.consumeExpand(120f, 200f).toDouble(), 1e-4)
        assertEquals(200.0, HeaderCollapsePolicy.consumeExpand(500f, 200f).toDouble(), 1e-4)
        // 已展开：余量交给列表（overscroll）
        assertEquals(0.0, HeaderCollapsePolicy.consumeExpand(120f, 0f).toDouble(), 1e-4)
        // 手指上滑不展开
        assertEquals(0.0, HeaderCollapsePolicy.consumeExpand(-120f, 200f).toDouble(), 1e-4)
    }

    @Test
    fun dragMappingFollowsFingerAndClamps() {
        // 手指上滑（delta<0）→ 收起增大
        assertEquals(30.0, HeaderCollapsePolicy.dragTo(0f, -30f, range).toDouble(), 1e-4)
        // 手指下滑（delta>0）→ 展开
        assertEquals(20.0, HeaderCollapsePolicy.dragTo(50f, 30f, range).toDouble(), 1e-4)
        // 钳制
        assertEquals(0.0, HeaderCollapsePolicy.dragTo(10f, 300f, range).toDouble(), 1e-4)
        assertEquals(range.toDouble(), HeaderCollapsePolicy.dragTo(range - 10f, -300f, range).toDouble(), 1e-4)
    }

    @Test
    fun restoredDeepListForcesCollapse() {
        assertEquals(range.toDouble(), HeaderCollapsePolicy.collapseForRestoredList(3, 0, 0f, range).toDouble(), 1e-4)
        assertEquals(range.toDouble(), HeaderCollapsePolicy.collapseForRestoredList(0, 120, 0f, range).toDouble(), 1e-4)
        assertEquals(15.0, HeaderCollapsePolicy.collapseForRestoredList(0, 0, 15f, range).toDouble(), 1e-4)
        assertTrue(HeaderCollapsePolicy.collapseForRestoredList(0, 0, 0f, range) == 0f)
    }
}
