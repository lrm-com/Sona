package com.sona.music.ui.components

/**
 * 共享头部折叠的纯决策（JVM 可测）。
 *
 * 歌手页「歌曲 / 专辑」共享同一段头部折叠（封面位置 + 折叠进度），
 * 列表只保留各自的第二段滚动。手指上滑先收起头部；手指下滑且列表到顶才展开头部。
 * 符号约定与 material3 PullToRefresh 一致：available.y > 0 = 手指向下滑。
 */
object HeaderCollapsePolicy {
    /** 手指上滑（availableY < 0）优先消耗给头部收起；返回应消耗的偏移（≤ 0）。 */
    fun consumeCollapse(availableY: Float, currentPx: Float, rangePx: Float): Float {
        if (availableY >= 0f || rangePx <= 0f) return 0f
        val remaining = (rangePx - currentPx).coerceAtLeast(0f)
        if (remaining <= 0f) return 0f
        return -minOf(-availableY, remaining)
    }

    /** 手指下滑（availableY > 0）且列表到顶时，用余量展开头部；返回应消耗的偏移（≥ 0）。 */
    fun consumeExpand(availableY: Float, currentPx: Float): Float {
        if (availableY <= 0f || currentPx <= 0f) return 0f
        return minOf(availableY, currentPx)
    }

    /** 拖动手势（非嵌套滚动）：把拖动位移映射到折叠偏移，钳制在 [0, rangePx]。 */
    fun dragTo(currentPx: Float, deltaYPx: Float, rangePx: Float): Float =
        (currentPx - deltaYPx).coerceIn(0f, rangePx)

    /** 恢复列表相位后的一致性：列表已滚动则头部必须收起。 */
    fun collapseForRestoredList(listIndex: Int, listOffset: Int, currentPx: Float, rangePx: Float): Float =
        if (listIndex > 0 || listOffset > 0) rangePx else currentPx
}

/**
 * 详情页顶栏，实现 Auxio `DetailFragment.onOffsetChanged` 的两段式曲线：
 * - 后半程 `inRatio = max(ratio-0.5,0)*2`：标题 alpha + 小位移浮入；
 * - 顶栏背景与标题同一条曲线升起，返回键/标题色随之由白色过渡到主题前景色；
 * - 前半程完全透明，滚动中不会给封面蒙上一层白。
 *
 * Auxio 原版要滚到 100% 才显示完，Sona 把两段整体前移：
 * 25% 起标题开始浮入（此时封面还在淡出，不会出现"封面没了顶栏还没来"的空窗），
 * 70% 就完成收口，不再拖到最后一格。
 *
 * 折叠进度在本组件内部订阅，避免整屏随滚动逐帧重组。
 */
