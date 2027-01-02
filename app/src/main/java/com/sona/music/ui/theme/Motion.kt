// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 lrm-com

package com.sona.music.ui.theme

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.tween
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MotionScheme

/**
 * 全项目动效规格（Material 3 Expressive 弹簧）：位移/尺寸用 spatial，透明度/颜色用 effects。
 *
 * **为什么不直接写 `MaterialTheme.motionScheme`**：它是 `@Composable` 属性，只能出现在
 * composable 作用域里；而 `AnimatedContent` 的 `transitionSpec`、`remember {}` 里的动画等位置
 * 是**普通 lambda**，在那里读它会直接编译失败
 * （`@Composable invocations can only happen from the context of a @Composable function`）。
 * [MotionScheme] 本身是普通对象、取规格的方法也不是 composable，所以这里做成顶层函数：
 * composable 与普通 lambda 都能调用。
 *
 * **单一来源**：[AppMotionScheme] 同时被 [SonaTheme]（`MaterialExpressiveTheme`）与本文件使用，
 * 组件内部动效与页面自定义动效永远同源；改一处即可全局切换风格。
 *
 * **选型约定**：`spatial*` = 位置/尺寸/缩放/旋转；`effects*` = 透明度/颜色。
 * `*Default` = 进入与常规变化；`*Fast` = 退出与小范围变化。
 *
 * ★ 第五轮新增。之前页面转场是手写 tween + cubic-bezier（90/210/300/200ms），
 *   M3E 的位移是弹簧（带轻微回弹、收尾更软），线性 bezier 收尾读起来"顿"，
 *   这是"打开页面很糙"的直接来源之一。
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
internal val AppMotionScheme: MotionScheme = MotionScheme.expressive()

/** 移位/尺寸/缩放/旋转的默认规格（进入）。 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
internal fun <T> spatialDefault(): FiniteAnimationSpec<T> = AppMotionScheme.defaultSpatialSpec()

/** 移位/尺寸/缩放/旋转的快速规格（退出、小范围变化）。 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
internal fun <T> spatialFast(): FiniteAnimationSpec<T> = AppMotionScheme.fastSpatialSpec()

/** 透明度/颜色的默认规格（进入）。 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
internal fun <T> effectsDefault(): FiniteAnimationSpec<T> = AppMotionScheme.defaultEffectsSpec()

/** 透明度/颜色的快速规格（退出、小范围变化）。 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
internal fun <T> effectsFast(): FiniteAnimationSpec<T> = AppMotionScheme.fastEffectsSpec()

/**
 * m3e-canvas 的曲线族与时长刻度（`lib/tokens.ts` / `app/globals.css`）。
 *
 * 与上面 [AppMotionScheme] 的关系：
 *  - **组件内部**（按钮按下、圆角、尺寸、位置）走这里的**曲线**，因为 canvas 就是这么做的：
 *    `cubic-bezier(0.2, 0, 0, 1)`（标准）与 `cubic-bezier(0.32, 0.72, 0, 1)`（expressive 空间）；
 *  - **页面转场**也回到曲线族（第六轮），弹簧只留给手势驱动的位移（拖拽、下滑关闭），
 *    否则同一屏里会出现"一段匀速贴合 + 一段回弹"的两种手感。
 *
 * 时长刻度（canvas 实际用值）：
 *  - 120ms 反馈（按压 / hover / 颜色）
 *  - 160ms 状态层与淡入淡出
 *  - 220ms 圆角变化
 *  - 240ms 位置与几何（expressive 空间曲线）
 *  - 340ms 尺寸 settle（按钮变宽、展开/收起）
 *  - 420ms 长入场
 */
internal object SonaMotion {
    /** M3 标准曲线：`cubic-bezier(0.2, 0, 0, 1)`。 */
    val standard = CubicBezierEasing(0.2f, 0f, 0f, 1f)

    /** M3E 空间曲线：`cubic-bezier(0.32, 0.72, 0, 1)`。 */
    val expressiveSpatial = CubicBezierEasing(0.32f, 0.72f, 0f, 1f)

    const val feedbackMillis = 120
    const val stateMillis = 160
    const val radiusMillis = 220
    const val geometryMillis = 240
    const val settleMillis = 340
    const val enterMillis = 420

    /** 标准曲线 + 指定时长（颜色、透明度、状态层）。 */
    fun <T> standardSpec(millis: Int = stateMillis): FiniteAnimationSpec<T> =
        tween(durationMillis = millis, easing = standard)

    /** 空间曲线 + 指定时长（位置、尺寸、圆角）。 */
    fun <T> spatialSpec(millis: Int = geometryMillis): FiniteAnimationSpec<T> =
        tween(durationMillis = millis, easing = expressiveSpatial)
}
