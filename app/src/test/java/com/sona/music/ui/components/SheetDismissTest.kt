package com.sona.music.ui.components

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SheetDismissTest {

    @Test
    fun distanceThresholdDismisses() {
        assertTrue(
            SheetDismissPolicy.shouldDismiss(
                offsetPx = 250f,
                sheetHeightPx = 1000f,
                velocityYPxPerS = 0f,
            ),
        )
        assertFalse(
            SheetDismissPolicy.shouldDismiss(
                offsetPx = 100f,
                sheetHeightPx = 1000f,
                velocityYPxPerS = 0f,
            ),
        )
    }

    @Test
    fun fastDownwardFlingDismissesEvenWhenShort() {
        assertTrue(
            SheetDismissPolicy.shouldDismiss(
                offsetPx = 10f,
                sheetHeightPx = 1000f,
                velocityYPxPerS = 800f,
            ),
        )
    }

    @Test
    fun fastUpwardFlingSnapsOpenEvenWhenFar() {
        assertFalse(
            SheetDismissPolicy.shouldDismiss(
                offsetPx = 800f,
                sheetHeightPx = 1000f,
                velocityYPxPerS = -900f,
            ),
        )
    }

    @Test
    fun openSettleKeepsBelowThreshold() {
        assertTrue(SheetDismissPolicy.shouldOpen(100f, 1000f))
        assertFalse(SheetDismissPolicy.shouldOpen(800f, 1000f))
    }

    @Test
    fun velocityTrackerAveragesRecentSamples() {
        val tracker = DragVelocityTracker(horizonMs = 120)
        tracker.addSample(0, 0f)
        tracker.addSample(50, 25f)
        tracker.addSample(100, 25f)
        val velocity = tracker.velocityPxPerSecond(100)
        // 100ms 内移动 50px ≈ 500px/s
        assertEquals(500.0, velocity.toDouble(), 5.0)
    }

    @Test
    fun velocityTrackerForgetsOldSamples() {
        val tracker = DragVelocityTracker(horizonMs = 100)
        tracker.addSample(0, 500f)
        tracker.addSample(500, 10f)
        val velocity = tracker.velocityPxPerSecond(500)
        // 旧样本超出时间窗，只留下最近一个样本的估算
        assertTrue("velocity $velocity", velocity < 200f)
        tracker.reset()
        assertEquals(0.0, tracker.velocityPxPerSecond(600).toDouble(), 0.0)
    }

    @Test
    fun pullDownPolicyMatchesNestedScrollSigns() {
        // available.y > 0 = 手指向下滑；列表未消耗（在顶部）→ 驱动收起
        assertTrue(SheetPullDownPolicy.shouldDragSheetOnPostScroll(30f, 0f, false))
        // 列表还在滚动（消耗了余量）→ 不收起
        assertFalse(SheetPullDownPolicy.shouldDragSheetOnPostScroll(0f, 30f, false))
        // 手指上滑 → 不收起
        assertFalse(SheetPullDownPolicy.shouldDragSheetOnPostScroll(-30f, 0f, false))
        // 拖动进行中继续跟手
        assertTrue(SheetPullDownPolicy.shouldDragSheetOnPostScroll(30f, 10f, true))
        // 播放页已被拖离原位、上滑优先回位
        assertTrue(SheetPullDownPolicy.shouldRestoreOnPreScroll(-30f, 120f))
        assertFalse(SheetPullDownPolicy.shouldRestoreOnPreScroll(-30f, 0f))
    }
}
