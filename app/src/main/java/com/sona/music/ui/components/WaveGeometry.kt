package com.sona.music.ui.components

import kotlin.math.PI
import kotlin.math.sin

/**
 * 波浪进度条几何。
 *
 * 行为参数参考 Auxio 的波长/振幅/速度与播放↔暂停过渡（暂停时振幅收平、
 * 相位保持，布局不跳），但实现是自有正弦几何，未复制任何 GPL 代码。
 *
 * 全屏进度条与滑块真实轨道共用同一套几何：已播/未播是同一条连续波形的
 * 两段裁剪（而不是两条各自起相位的波），叠加后不会错位。
 *
 * 纯函数，可在 JVM 上单测。
 */
object WaveGeometry {
    /** 全屏进度条：波长 26dp、振幅 1.6dp、线宽 5dp、波速 11dp/s。 */
    const val FULL_WAVELENGTH_DP = 26f
    const val FULL_AMPLITUDE_DP = 1.6f
    const val FULL_STROKE_DP = 5f
    const val FULL_SPEED_DP_PER_SECOND = 11f

    /** 迷你播放器：更细、更小、纵向占用更低（波长 12dp、振幅 0.7dp、线宽 2.5dp）。 */
    const val MINI_WAVELENGTH_DP = 12f
    const val MINI_AMPLITUDE_DP = 0.7f
    const val MINI_STROKE_DP = 2.5f
    const val MINI_SPEED_DP_PER_SECOND = 7f

    /** 播放↔暂停的振幅过渡时长（毫秒）。 */
    const val AMPLITUDE_ANIM_MS = 380

    /**
     * 振幅包络：轨道两端逐渐收平，避免波峰被端点裁剪，
     * 并让暂停时的直线与端点自然衔接。
     */
    fun amplitudeEnvelope(xPx: Float, totalWidthPx: Float, wavelengthPx: Float): Float {
        if (totalWidthPx <= 0f || wavelengthPx <= 0f) return 0f
        val edge = (wavelengthPx / 2f).coerceAtMost(totalWidthPx / 2f)
        if (edge <= 0f) return 1f
        return when {
            xPx < edge -> smoothStep(xPx / edge)
            xPx > totalWidthPx - edge -> smoothStep((totalWidthPx - xPx) / edge)
            else -> 1f
        }
    }

    private fun smoothStep(t: Float): Float {
        val v = t.coerceIn(0f, 1f)
        return v * v * (3f - 2f * v)
    }

    /**
     * 波形纵向偏移（不含振幅）：以 [phasePx] 为相位的连续正弦。
     * 同一 x 在任何裁剪段里取值一致，保证已播/未播衔接不跳。
     */
    fun offset(xPx: Float, phasePx: Float, wavelengthPx: Float): Float {
        if (wavelengthPx <= 0f) return 0f
        return sin((xPx + phasePx) * 2f * PI.toFloat() / wavelengthPx)
    }

    /** 单点纵向位移（px）：offset × 包络 × 振幅。 */
    fun displacementY(
        xPx: Float,
        totalWidthPx: Float,
        amplitudePx: Float,
        wavelengthPx: Float,
        phasePx: Float,
    ): Float {
        return offset(xPx, phasePx, wavelengthPx) *
            amplitudeEnvelope(xPx, totalWidthPx, wavelengthPx) * amplitudePx
    }

    /**
     * 播放推进后的相位：速度 [speedPxPerSecond] 按时间积分，
     * 相位取模波长避免长时间播放精度漂移。
     */
    fun advancePhase(phasePx: Float, deltaMs: Long, speedPxPerSecond: Float, wavelengthPx: Float): Float {
        if (wavelengthPx <= 0f) return phasePx
        val moved = phasePx + speedPxPerSecond * (deltaMs.coerceAtLeast(0L) / 1000f)
        val wrapped = moved % wavelengthPx
        return if (wrapped < 0f) wrapped + wavelengthPx else wrapped
    }

    /** 目标振幅倍率：播放 1、暂停 0（过渡由 Compose 动画完成）。 */
    fun targetAmplitudeScale(isPlaying: Boolean): Float = if (isPlaying) 1f else 0f

    /**
     * 采样全部波形 Y 位移，供绘图与测试共用。
     * [sampleCount] 个采样点覆盖 0..widthPx（含端点）。
     */
    fun sampleDisplacements(
        widthPx: Float,
        amplitudePx: Float,
        wavelengthPx: Float,
        phasePx: Float,
        sampleCount: Int,
    ): FloatArray {
        require(sampleCount >= 2) { "sampleCount must be >= 2" }
        return FloatArray(sampleCount) { index ->
            val x = widthPx * index / (sampleCount - 1)
            displacementY(x, widthPx, amplitudePx, wavelengthPx, phasePx)
        }
    }

    /**
     * 已播/未播两段的裁剪边界：滑块拇指把轨道切成
     * [0, playedEndPx] 与 [inactiveStartPx, widthPx]（中间留缝）。
     * 两段共用同一条波形，只裁剪不重起相位。
     */
    fun clipRanges(
        widthPx: Float,
        thumbCenterPx: Float,
        gapPx: Float,
    ): Pair<Float, Float> {
        val playedEnd = (thumbCenterPx - gapPx).coerceIn(0f, widthPx)
        val inactiveStart = (thumbCenterPx + gapPx).coerceIn(0f, widthPx)
        return playedEnd to inactiveStart
    }
}
