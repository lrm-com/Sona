// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 lrm-com

package com.sona.music.ui.theme

import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * M3 Expressive 的组形状（"连接组 / connected run"）：一整块容器只有**外侧**是整组圆角，
 * 相邻两行之间的**内侧**是小圆角，行间留一条发丝缝：
 *
 * ```
 *  ╭───────────────╮  ← 外圈 28dp (R_FULL)
 *  │  row 1        │
 *  ├─────────┬─────┤  ← 内侧 8dp (R_INNER)，缝 3dp (GAP)
 *  │  row 2  │
 *  ├─────────┴─────┤
 *  │  row 3        │
 *  ╰───────────────╯  ← 外圈 28dp
 * ```
 *
 * ★ 取值的唯一依据是 m3e-canvas `lib/tokens.ts`：
 *   `GAP = 3` / `R_FULL = 28` / `R_INNER = 8`，且 `listItem.connect = { outer: R_FULL, inner: R_INNER }`。
 *   —— 第五轮曾按 YunX（16/2）与 Auxio（`m3_shape_corners_large = 16`）把这两个值改小，
 *   并把 28dp 说成"sheet 档"。那条注释是错的：**连接组的外圈就是 28dp**，
 *   28dp 同时是 sheet / dialog / FAB / search bar(pill) 的值，两者并不冲突。
 *   第六轮已按 canvas 回归 28/8/3。
 */
internal object SonaGroupShapes {
    /** 组外侧圆角 = R_FULL（28dp 基线）。 */
    val outerRadius: Dp get() = 28.dp * SonaUi.shapeScaleFactor

    /** 相邻行的内侧圆角 = M3 small（8dp 基线）。 */
    val innerRadius: Dp get() = 8.dp * SonaUi.shapeScaleFactor

    /** 组形状；[minHeight] 会按真实尺寸再夹一次（见 [ClampedRoundedShape]）。 */
    fun itemShape(position: GroupPosition, minHeight: Dp? = null): Shape =
        groupedRowShape(position, minHeight)
}

/**
 * 一个列表项在分组容器中的位置，决定哪一侧用外圈大圆角、哪一侧用内圈小圆角。
 * 必须是 public：`SongRow` / `SettingRow` 是 public 的 Composable，它们的分段位置参数
 * 也必须对外可见，否则 Kotlin 会报 "exposes its internal parameter type"。
 * （其余组形状辅助件保持 internal，不扩大 API 面。）
 */
public enum class GroupPosition {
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
internal fun groupedItemShape(position: GroupPosition, outer: Dp, inner: Dp): CornerBasedShape {
    val big = if (outer > inner) outer else inner
    return when (position) {
        GroupPosition.SINGLE -> RoundedCornerShape(big)
        GroupPosition.FIRST -> RoundedCornerShape(big, big, inner, inner)
        GroupPosition.MIDDLE -> RoundedCornerShape(inner)
        GroupPosition.LAST -> RoundedCornerShape(inner, inner, big, big)
    }
}

/**
 * **横向**连接组的形状（M3E segmented button / 按钮组）。
 *
 * `GroupPosition` 描述的是**竖向列表**里的位置：`FIRST` 是"上侧大圆角、下侧小圆角"。
 * 把它直接用到横排按钮上，得到的是"顶上两个角大、底下两个角小"——
 * 一排三个按钮里，外侧两块看起来各是半圆半方，中间那块近似方角，
 * 于是「显示模式」那一排读起来就是"啥形状都有"。这不是圆角档位的问题，是轴用错了。
 *
 * 横向的正确切法：
 * ```
 *  ╭──────┬──────┬──────╮     首段：左侧外圈、右侧内圈
 *  │ 系统 │ 浅色 │ 深色 │     中间：四角内圈
 *  ╰──────┴──────┴──────╯     末段：左侧内圈、右侧外圈
 * ```
 * 半径仍走 [ClampedRoundedShape]，48dp 高的按钮不会因为 28dp 外圈越界。
 */
internal fun horizontalSegmentShape(position: GroupPosition, outer: Dp, inner: Dp): Shape {
    val big = if (outer > inner) outer else inner
    return when (position) {
        GroupPosition.SINGLE -> ClampedRoundedShape(big)
        //              左上      右上      右下      左下
        GroupPosition.FIRST -> ClampedRoundedShape(big, inner, inner, big)
        GroupPosition.MIDDLE -> ClampedRoundedShape(inner)
        GroupPosition.LAST -> ClampedRoundedShape(inner, big, big, inner)
    }
}

/**
 * 自夹紧圆角形状：**在 layout 拿到真实尺寸那一刻**把每个角夹到 `min(宽, 高) / 2` 以内。
 *
 * 为什么必须有它（截图里的"部分消失"）：全圆档外圈半径 = 28dp × 1.6 = 44.8dp，而设置行
 * 只有 72dp 高 —— 2×44.8 > 72，圆角矩形的半径超过半高后，底层的轮廓（RenderNode outline）
 * 会被判为无效，`clip` 退化成**空裁剪**：整行内容不可见，但布局高度照样占着，于是页面上
 * 留下"一块和行高等高、里面什么都没有"的空白。
 *
 * 这正是截图里消失的永远是**分组首行/末行**（显示模式与圆角、主题色、在线播放音质）而
 * 中间行（AMOLED、音效、亮屏、波浪进度条）安然无恙的原因 —— 只有首末行用外圈半径。
 *
 * 这里不再依赖调用方估行高，而是按真实尺寸钳制，任何档位（方形 9.8dp / 圆角 28dp /
 * 全圆 44.8dp）都不会越界；[minHeight] 只作为额外的可选上限。
 */
internal class ClampedRoundedShape(
    private val topStart: Dp,
    private val topEnd: Dp = topStart,
    private val bottomEnd: Dp = topStart,
    private val bottomStart: Dp = topStart,
    private val minHeight: Dp? = null,
) : Shape {
    /**
     * 夹紧后四个角的半径（px，顺序：左上、右上、右下、左下）。
     *
     * 单独抽出来是为了可测：`Outline.Rounded` 内部会 `Path.addRoundRect` → 真实
     * `android.graphics.RectF`，在纯 JVM 单测里是 "not mocked" 的桩，一碰就抛异常。
     */
    fun clampedCornersPx(size: Size, density: Density): FloatArray {
        if (!size.width.isFinite() || !size.height.isFinite() || size.width <= 0f || size.height <= 0f) {
            return floatArrayOf(0f, 0f, 0f, 0f)
        }
        val half = minOf(size.width, size.height) / 2f
        val extraCap = minHeight?.let { with(density) { it.toPx() } / 2f } ?: Float.MAX_VALUE
        // 严格小于半高、预留 1px：半径**等于**半高时，个别 Skia 版本的 roundRect
        // 轮廓会退化为空路径，表现为"切到全圆档后整行消失"（实机截图里的首行）。
        val cap = (minOf(half, extraCap) - 1f).coerceAtLeast(0f)
        fun Dp.px(): Float {
            val v = with(density) { toPx() }
            return if (v.isFinite()) v.coerceIn(0f, cap) else 0f
        }
        return floatArrayOf(topStart.px(), topEnd.px(), bottomEnd.px(), bottomStart.px())
    }

    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        // 任何情况下都不返回空轮廓：尺寸/半径非法时回退到矩形，
        // 最坏情况是"没有圆角"，而不是"整块内容被裁没"。
        fun rectangleOutline(): Outline.Rounded = Outline.Rounded(
            RoundRect(0f, 0f, size.width, size.height, CornerRadius(0f)),
        )
        if (!size.width.isFinite() || !size.height.isFinite() || size.width <= 0f || size.height <= 0f) {
            return rectangleOutline()
        }
        val c = clampedCornersPx(size, density)
        if (c.any { !it.isFinite() }) return rectangleOutline()
        return Outline.Rounded(
            RoundRect(
                left = 0f,
                top = 0f,
                right = size.width,
                bottom = size.height,
                topLeftCornerRadius = CornerRadius(c[0]),
                topRightCornerRadius = CornerRadius(c[1]),
                bottomRightCornerRadius = CornerRadius(c[2]),
                bottomLeftCornerRadius = CornerRadius(c[3]),
            ),
        )
    }
}

/**
 * 把圆角值夹紧到 [minHeight] 的一半以内。
 *
 * 这是"切换圆角程度后部分元素消失"的直接修复：`RoundedCornerShape` 不做任何钳制，
 * 当外半径（全圆档 28×1.6 = 44.8dp）大于元素高度的一半时，`clip` 出来的轮廓会退化 ——
 * 56dp 的选项行变胶囊、40dp 的图标底 / 36dp 的双色圆被裁成圆点、24dp 的勾选圆直接消失，
 * 边界上的描边与文字也跟着被吃掉。按"可用高度的一半 − 0.5dp 余量"兜底，任何档位都不会越界。
 *
 * [minHeight] 传 null 表示没有高度约束（整页卡片、弹层等），此时按原值使用。
 */
internal fun clampCorner(radius: Dp, minHeight: Dp?): Dp {
    if (minHeight == null || minHeight <= 0.dp) return radius
    val limit = (minHeight - 0.5.dp) / 2
    return if (radius > limit) limit.coerceAtLeast(0.dp) else radius
}

/**
 * 分段列表行的圆角：外/内半径按真实尺寸夹紧（见 [ClampedRoundedShape]）。
 * [minHeight] 是可选的额外上限（少数知道精确行高的调用方可以传）。
 */
internal fun groupedRowShape(position: GroupPosition, minHeight: Dp?): Shape {
    val outer = clampCorner(SonaGroupShapes.outerRadius, minHeight)
    val inner = clampCorner(SonaGroupShapes.innerRadius, minHeight)
    val big = if (outer > inner) outer else inner
    return when (position) {
        GroupPosition.SINGLE -> ClampedRoundedShape(big)
        GroupPosition.FIRST -> ClampedRoundedShape(big, big, inner, inner, minHeight)
        GroupPosition.MIDDLE -> ClampedRoundedShape(inner)
        GroupPosition.LAST -> ClampedRoundedShape(inner, inner, big, big, minHeight)
    }
}

/** 任意半径的圆角形状（卡片 / 封面 / 小圆点通用），按真实尺寸自夹紧。 */
internal fun cornerShape(radius: Dp, minHeight: Dp? = null): Shape =
    ClampedRoundedShape(clampCorner(radius, minHeight))

/**
 * m3 1.4 的 `Shapes` 增加了 expressive 档位（largeIncreased / extraLargeIncreased /
 * extraExtraLarge）。SonaTheme 之前**没有传 Shapes**，于是 material3 自带组件全部
 * 落在基线档，与 `SonaUi` 的自定义圆角 token 两套并存 —— 这既是"有些组件圆、有些方"的
 * 根源，也让"圆角程度"dial 无法作用于 material3 自带组件。这个函数把同一套半径喂给
 * material3，保证两者永远一致。
 *
 * 8 个具名参数里 `largeIncreased` / `extraLargeIncreased` / `extraExtraLarge` 三档在
 * material3 1.4.0-alpha17 上仍是 `@ExperimentalMaterial3ExpressiveApi`，所以这里显式 opt-in；
 * 用 `@OptIn` 而不是把函数本身标成实验 API，调用方（SonaTheme / 单测）就不用跟着标注。
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
internal fun sonaShapes(scale: Float): Shapes = Shapes(
    // material3 的 `Shapes(...)` 形参类型是 `CornerBasedShape`，装不下自定义 `Shape`，
    // 所以这里保留 `RoundedCornerShape`：`ClampedRoundedShape` 的夹紧只作用于
    // `SonaUi` 的自定义 token 与分段列表行（那才是全圆档被裁没的地方）。
    extraSmall = RoundedCornerShape(4.dp * scale),
    small = RoundedCornerShape(8.dp * scale),
    medium = RoundedCornerShape((12.dp * scale).coerceAtMost(20.dp)),
    large = RoundedCornerShape((16.dp * scale).coerceAtMost(28.dp)),
    largeIncreased = RoundedCornerShape((20.dp * scale).coerceAtMost(36.dp)),
    extraLarge = RoundedCornerShape((28.dp * scale).coerceAtMost(56.dp)),
    extraLargeIncreased = RoundedCornerShape((32.dp * scale).coerceAtMost(56.dp)),
    extraExtraLarge = RoundedCornerShape((48.dp * scale).coerceAtMost(64.dp)),
)
// 注意：`full` / `none` 两档在 material3 1.4.0-alpha17 的 `Shapes` 构造里还不存在
// （它们来自更新的 expressive 分支），所以这里只喂它认识的 8 档。胶囊与直角分别用
// `SonaUi.pillShape` 和 `Shapes()` 的默认档位表达。
