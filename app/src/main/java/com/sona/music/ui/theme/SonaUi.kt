// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 lrm-com

package com.sona.music.ui.theme

import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.spring
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

/**
 * 分段行相对"分组底板"的左右内缩。裸列表（LazyColumn 里直接排行）用 16dp 页边距；
 * 放进 [com.sona.music.ui.screens.SettingsCard] 这类底板时由底板提供 0dp，
 * 让行铺满底板宽度、只靠 2dp 缝和 tonal 差分组。
 */
val LocalGroupRowInset = staticCompositionLocalOf { 16.dp }

/** Shared Material 3 Expressive layout, shape and motion tokens. */
internal object SonaUi {
    val pageGutter = 16.dp
    val sectionGap = 12.dp
    val compactGap = 8.dp

    /**
     * 歌曲/专辑/歌单列表的外壳边距：行容器到屏幕左右边的距离。
     *
     * 第五轮定稿：**所有列表的内容起点统一 16dp**（= listGutter 4 + rowInset 12），
     * 与 Auxio 首页歌曲行（`item_song.xml`：paddingStart 16dp / paddingEnd 12dp）一致。
     * 之前三类别表各走一套（歌曲 20dp、歌单/专辑 28dp、榜单硬编码 16dp），
     * 跳页时内容会左右"跳一下"。
     *
     * 外壳留 4dp 是给行背景/涟漪一点呼吸边，不让按下高亮贴到屏幕边缘。
     */
    val listGutter = 4.dp

    /** 行内容相对行容器的左右内缩（封面、图标、标题共用这个起点）。 */
    val rowInset = 12.dp

    /** 行内容的实际左边距 = [listGutter] + [rowInset]，列头/骨架/空态必须用同一值。 */
    val listContentInset = listGutter + rowInset

    /**
     * 列表行封面尺寸（歌曲 / 专辑 / 歌单 / 榜单统一）。
     *
     * 取值依据：Auxio 首页歌曲行用 48dp（`Widget.Auxio.Image.Small`），歌单行原本用 58dp；
     * 第五轮取折中 56dp 统一，既保留歌单的视觉重量，又不至于让歌曲行显得臃肿。
     * ★ 封面圆角走 [coverShapeIn]（固定 12dp、按尺寸夹紧），**不用** [artworkShape] 的百分比：
     *   同一个 56dp 封面在两处用两种算法会得到 12dp / 6.7dp 两种圆角，是"圆角不规范"的直接来源。
     */
    val listCoverSize = 56.dp

    /** 列表行封面与文字之间的间距（Auxio: 12dp）。 */
    val listTextGap = 12.dp

    /**
     * 列表行的垂直内边距。
     *
     * Auxio 是 12dp（48dp 封面 → 72dp 行高）；我们统一到 56dp 封面后取 8dp，
     * 行高同样是 56 + 8 × 2 = **72dp**，一屏可视行数不变。
     */
    val listRowVertical = 8.dp

    /**
     * 分段列表在同一分组内的间距（m3e-canvas `GAP = 3`），不含两侧外边距。
     * 只留发丝缝、不放大缝隙 —— 靠形状而不是留白来分组。
     */
    val groupedItemGap = 3.dp

    /**
     * 长列表行（歌曲行）的分段间距：m3e 的 list 是一整条连续的面，行间只有发丝级分隔，
     * 否则一屏十几行会散成一地小卡片。设置/选项这类短列表仍用 [groupedItemGap]。
     */
    val groupedRowGap = 1.dp

    /**
     * 圆角程度 (ShapeScale) 的倍率，作用于所有共享半径 —— m3e `scaleR` 语义：
     * 方形 ×0.35、圆角 ×1、全圆 ×1.6。由 [SonaTheme] 的 SideEffect 写入；
     * [artworkShape] 也读它，所以封面圆角跟着同一个 dial 走。
     *
     * 注意：乘完之后**可能超过元素高度的一半**（全圆档 28dp → 44.8dp），
     * 所以所有形状都要经过 `ClampedRoundedShape` 的运行时夹紧，否则 `clip` 会退化成空裁剪。
     */
    var shapeScaleFactor: Float by mutableStateOf(1f)
        private set

    fun setShapeScale(factor: Float) {
        shapeScaleFactor = factor
    }

    /** 卡片圆角 = 20dp（m3e-canvas `card.radius`）。 */
    val cardRadius: Dp get() = 20.dp * shapeScaleFactor

    // 形状 token 全部走自夹紧实现（见 SonaShapes.ClampedRoundedShape）：
    // 全圆档 44.8dp 的小卡片 / 48dp 封面之前会被裁成空轮廓。
    val cardShape: Shape get() = cornerShape(cardRadius)
    val controlShape: Shape get() = cornerShape(16.dp * shapeScaleFactor)
    val sheetShape: Shape get() = cornerShape(28.dp * shapeScaleFactor)
    val expressiveShape: Shape get() = cornerShape(32.dp * shapeScaleFactor)
    /** 独立列表项（不连接时）的圆角 = R_FULL（28dp）。 */
    val listItemRadius: Dp get() = 28.dp * shapeScaleFactor

    /** 分组容器外侧的大圆角（整个列表块的四角）。 */
    val groupOuterRadius: Dp get() = SonaGroupShapes.outerRadius

    /** 分组内相邻行的内侧小圆角。 */
    val groupInnerRadius: Dp get() = SonaGroupShapes.innerRadius

    /**
     * 分段行的形状：首行上大、末行下大、中间四角小。
     *
     * [minHeight] 是这个元素的最小高度：圆角会被夹到它的一半以内。小尺寸元素
     * （56dp 选项行、40dp 图标底、38dp 双色圆、24dp 勾选圆）必须传，否则"全圆"档
     * 外半径 44.8dp 会把它们裁成胶囊或直接裁没 —— 这是"切圆角后部分消失"的根因。
     */
    fun groupedShape(position: GroupPosition, minHeight: Dp? = null): Shape =
        groupedRowShape(position, minHeight)

    /**
     * **横向**连接组里第 i 段的形状（按钮组 / 分段控件）。
     *
     * 与 [groupedShape] 的区别只在轴：竖列表的首末行是"上下"取大圆角，
     * 横排的首末段必须是"左右"取大圆角。混用会让一排按钮看起来"啥形状都有"。
     */
    fun horizontalGroupShape(position: GroupPosition): Shape =
        horizontalSegmentShape(position, groupOuterRadius, groupInnerRadius)

    /** 自夹紧的单一半径形状（封面 / 图标底 / 圆点），小元素不会被裁没。 */
    fun shapeOf(radius: Dp, minHeight: Dp? = null): Shape =
        cornerShape(radius, minHeight)

    /** m3e 小控件（chip / 图标按钮）用的胶囊。 */
    /** 胶囊：半径 = 元素高度的一半（由 `ClampedRoundedShape` 按真实尺寸算），永不为负。 */
    val pillShape: Shape get() = cornerShape(999.dp)

    /** 给不吃卡片 token 的组件单独按 dial 取值（如电台面板的 24/28dp）。 */
    fun radius(base: Dp): Dp = base * shapeScaleFactor

    /**
     * 列表里的小封面（榜单单封面、推荐封面等 56–96dp 的方形图）用的固定圆角：
     * 比 card 小一档，随 dial 缩放，避免"大图 12%、小图同比例"导致的过圆。
     */
    val coverShape: Shape get() = cornerShape(radius(12.dp), null)

    /** 小封面（行内 48–58dp 缩略图）：额外按尺寸夹紧。 */
    fun coverShapeIn(minHeight: Dp): Shape = cornerShape(radius(12.dp), minHeight)

    /** 封面圆角随圆角程度缩放：12% 基准 × shapeScaleFactor（方4% ~ 圆19%）。 */
    val artworkShape: RoundedCornerShape
        get() = RoundedCornerShape(percent = (12 * shapeScaleFactor).roundToInt())

    /**
     * 图标尺寸只有四档。之前全仓散落 18/20/22/24/28/32/36/52dp 八种，
     * 同一屏里两个"行内小图标"可能一个 20 一个 22，读起来就是不整齐。
     *
     * - [iconSizeInline]：行内徽标、开关旁的小勾
     * - [iconSizeDefault]：列表行图标、顶栏动作、按钮图标
     * - [iconSizeLarge]：播放页次级控制、封面占位
     * - [iconSizeTransport]：上一首/下一首这类主传输图标
     * - [iconSizeHero]：播放/暂停按钮里的图标
     */
    val iconSizeInline = 18.dp
    val iconSizeDefault = 24.dp
    val iconSizeLarge = 28.dp
    val iconSizeTransport = 36.dp
    val iconSizeHero = 52.dp

    // 时长刻度：只保留这几档。之前 100/120/140/180/220 这些字面量散在各处，
    // 同一类反馈（比如两处淡出）可以一个 120 一个 140，改的时候也不知道该改哪一个。
    const val motionInstantMillis = 100
    const val motionMicroMillis = 120
    const val motionSubtleMillis = 140
    const val motionQuickMillis = 180
    const val motionSettleMillis = 220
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
