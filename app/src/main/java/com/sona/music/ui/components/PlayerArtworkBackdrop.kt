// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 lrm-com

package com.sona.music.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import com.sona.music.data.PlayerBackdropStyle

/**
 * 播放页背景（两种风格，设置项 `播放页背景` 可切换，默认 [PlayerBackdropStyle.ORGANIC]）。
 *
 * ORGANIC（新版，"上取封面色 → 下压黑"）：
 * - 用封面的**重度模糊图**打底，而不是纯色 —— 纯色没有结构，看起来只是"深色背景"。
 * - 只叠**一层**连续竖直遮罩。旧实现在渐变之上又平涂了一层 12% 黑给顶栏，
 *   两者交界处出现一条硬边、且顶部整体偏灰（用户反馈的"偏色/色差带"），这里去掉那一层。
 * - 遮罩曲线在顶部保留可读性的同时尽量让封面色透出来：
 *   0.34（状态栏）→ 0.26（标题区，露出颜色）→ 0.34 → 0.60 → 0.84 → 0.97。
 * - 底部 26% 再收口到纯黑：控制区、进度条、星级落在真正的黑色上。
 *
 * CLASSIC（旧版）：封面主色平铺 + 底部渐黑。保留给喜欢干净底的用户。
 */
@Composable
internal fun PlayerArtworkBackdrop(
    artwork: DetailArtwork,
    style: PlayerBackdropStyle = PlayerBackdropStyle.ORGANIC,
    modifier: Modifier = Modifier,
) {
    when (style) {
        PlayerBackdropStyle.ORGANIC -> OrganicBackdrop(artwork, modifier)
        PlayerBackdropStyle.CLASSIC -> ClassicBackdrop(modifier)
    }
}

@Composable
private fun OrganicBackdrop(artwork: DetailArtwork, modifier: Modifier) {
    // 模糊会降低色浓度；补 20% 饱和度。补得太多（>1.3）会让暖色封面整体发黄。
    // 显式写出 4x5 矩阵，不依赖 ColorMatrix 便捷方法在不同 Compose 版本上的行为。
    val saturation = remember {
        val s = 1.20f
        val inv = 1f - s
        val lr = 0.213f
        val lg = 0.715f
        val lb = 0.072f
        ColorFilter.colorMatrix(
            ColorMatrix(
                floatArrayOf(
                    lr * inv + s, lg * inv, lb * inv, 0f, 0f,
                    lr * inv, lg * inv + s, lb * inv, 0f, 0f,
                    lr * inv, lg * inv, lb * inv + s, 0f, 0f,
                    0f, 0f, 0f, 1f, 0f,
                ),
            ),
        )
    }
    Box(modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        artwork.blurred?.let { bitmap ->
            Image(
                bitmap.asImageBitmap(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                colorFilter = saturation,
                modifier = Modifier.fillMaxSize(),
            )
        }
        // 唯一的一层遮罩：顶部压暗托住状态栏/标题，中段回退让封面色透出来，底部掉进黑。
        Box(
            Modifier.fillMaxSize().background(
                Brush.verticalGradient(
                    0f to Color.Black.copy(alpha = 0.34f),
                    0.10f to Color.Black.copy(alpha = 0.26f),
                    0.34f to Color.Black.copy(alpha = 0.34f),
                    0.60f to Color.Black.copy(alpha = 0.60f),
                    0.84f to Color.Black.copy(alpha = 0.84f),
                    1f to Color.Black.copy(alpha = 0.97f),
                ),
            ),
        )
        // 底部收口到纯黑（与控制区等高），避免黑到"将近黑"的半灰。
        Box(
            Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.26f)
                .align(Alignment.BottomCenter)
                .background(Brush.verticalGradient(0f to Color.Transparent, 1f to Color.Black)),
        )
    }
}

@Composable
private fun ClassicBackdrop(modifier: Modifier) {
    Box(
        modifier.fillMaxSize().background(
            Brush.verticalGradient(
                0f to MaterialTheme.colorScheme.background,
                0.55f to MaterialTheme.colorScheme.background,
                1f to Color.Black,
            ),
        ),
    )
}
