package com.sona.music.ui.components

/**
 * 完整播放页下滑收起的判定逻辑（纯函数，JVM 可测）。
 *
 * 与迷你播放器上滑打开对应：跟手下拉，松手按「距离 + 速度」收起或回弹。
 * 只关闭界面，不暂停音乐。
 */
object SheetDismissPolicy {
    /** 位移超过屏幕高度的该比例即收起。 */
    const val DISMISS_DISTANCE_FRACTION = 0.22f

    /** 打开方向：偏移超过屏幕高度的该比例才保留打开，否则回弹关闭。 */
    const val OPEN_KEEP_FRACTION = 0.72f

    /** 默认松手速度阈值（dp/s，调用方按密度换算成 px/s 传入）。 */
    const val DISMISS_VELOCITY_DP_PER_SECOND = 600f

    /**
     * 收起决策：快速下滑（正速度）即使距离短也收起；快速上滑（负速度）
     * 即使距离长也回弹；其余情况按距离判定。
     */
    fun shouldDismiss(
        offsetPx: Float,
        sheetHeightPx: Float,
        velocityYPxPerS: Float,
        dismissDistanceFraction: Float = DISMISS_DISTANCE_FRACTION,
        dismissVelocityPxPerS: Float = 0f,
    ): Boolean {
        if (sheetHeightPx <= 0f) return true
        if (velocityYPxPerS > dismissVelocityPxPerS) {
            // 快速下甩：距离再短也收起
            return true
        }
        if (velocityYPxPerS < -dismissVelocityPxPerS) return false
        return offsetPx >= sheetHeightPx * dismissDistanceFraction.coerceIn(0f, 1f)
    }

    /** 打开方向的松手决策：滑过 [OPEN_KEEP_FRACTION] 屏高则完全打开。 */
    fun shouldOpen(
        offsetPx: Float,
        sheetHeightPx: Float,
        openKeepFraction: Float = OPEN_KEEP_FRACTION,
    ): Boolean = if (sheetHeightPx <= 0f) true else offsetPx < sheetHeightPx * openKeepFraction.coerceIn(0f, 1f)
}

/**
 * 拖动速度估计（纯逻辑）：保留最近 [horizonMs] 的增量样本，
 * 松手时按位移/时间求平均速度（px/s）。比瞬时抖动稳定。
 */
class DragVelocityTracker(private val horizonMs: Long = 120L) {
    private data class Sample(val timeMs: Long, val deltaPx: Float)

    private val samples = ArrayDeque<Sample>()

    fun addSample(timeMs: Long, deltaPx: Float) {
        samples.addLast(Sample(timeMs, deltaPx))
        prune(timeMs)
    }

    private fun prune(nowMs: Long) {
        while (samples.isNotEmpty() && nowMs - samples.first().timeMs > horizonMs) {
            samples.removeFirst()
        }
    }

    /** 最近时间窗内的平均速度；没有样本返回 0。 */
    fun velocityPxPerSecond(nowMs: Long = samples.lastOrNull()?.timeMs ?: 0L): Float {
        prune(nowMs)
        if (samples.size < 2) return samples.lastOrNull()?.let { it.deltaPx * 1000f / horizonMs } ?: 0f
        val first = samples.first()
        val last = samples.last()
        val elapsed = last.timeMs - first.timeMs
        if (elapsed <= 0L) return 0f
        var total = 0f
        for (sample in samples) total += sample.deltaPx
        return total * 1000f / elapsed
    }

    fun reset() {
        samples.clear()
    }
}

/**
 * 列表到顶后继续下拉 → 驱动播放页收起的嵌套滚动判定（纯函数）。
 *
 * Compose nested scroll 符号约定（与 material3 PullToRefresh 一致）：
 * `available.y > 0` = 手指向下滑。
 *
 * - 列表无法继续向上滚（在顶部）且向下滑动的余量大于 0：交给收起手势；
 * - 播放页已被拖离原位、用户上滑时，优先把播放页拖回原位。
 */
object SheetPullDownPolicy {
    fun shouldDragSheetOnPostScroll(
        availableYPx: Float,
        consumedYPx: Float,
        sheetDraggingOrMoved: Boolean,
    ): Boolean {
        if (availableYPx <= 0f) return false
        if (sheetDraggingOrMoved) return true
        return consumedYPx == 0f
    }

    fun shouldRestoreOnPreScroll(availableYPx: Float, sheetOffsetPx: Float): Boolean =
        availableYPx < 0f && sheetOffsetPx > 0f
}
