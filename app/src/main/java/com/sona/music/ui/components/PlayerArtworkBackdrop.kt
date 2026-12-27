// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 lrm-com

package com.sona.music.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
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

/**
 * 播放页的封面派生背景。
 *
 * 结构参照"上取封面色 → 下压黑"的沉浸式播放页：顶部保留封面主色（略微压暗以托住
 * 白色状态栏图标），向下连续掉进纯黑，底部控制区完全落在黑色上。
 *
 * 旧实现的两个问题：
 * 1. 遮罩用的是 `background` 色而不是黑，底部 0.88 的 alpha 把封面色洗成灰底，
 *    整屏读起来是"深灰 + 一点颜色"，而不是"封面色掉进黑里"。
 * 2. 模糊之后没有饱和度补偿，模糊本身会降低色浓度，颜色进一步发灰。
 *
 * 模糊位图来自 [DetailArtwork.blurred]（小图 CPU 三趟盒式模糊），这里只做绘制期的
 * 饱和度补偿，不额外生成位图，滚动与切歌都不会新增分配。
 */
@Composable
internal fun PlayerArtworkBackdrop(artwork: DetailArtwork, modifier: Modifier = Modifier) {
    // 模糊会降低观感色浓度；按经验补 25% 饱和度，接近封面原色的鲜艳度。
    // 显式写出 4x5 矩阵，不依赖 ColorMatrix 的便捷方法在不同 Compose 版本上的行为。
    val saturation = remember {
        val s = 1.25f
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
    Box(modifier.fillMaxSize().background(Color.Black)) {
        artwork.blurred?.let { bitmap ->
            Image(
                bitmap.asImageBitmap(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                colorFilter = saturation,
                modifier = Modifier.fillMaxSize(),
            )
        }
        // 黑色竖直遮罩：顶部只压 0.18（保留封面色），到底部 0.92。
        // 用黑色而不是 background 色，才有"从彩色掉进黑"的过渡，不会出现灰底感。
        Box(
            Modifier.fillMaxSize().background(
                Brush.verticalGradient(
                    0f to Color.Black.copy(alpha = 0.18f),
                    0.40f to Color.Black.copy(alpha = 0.45f),
                    0.72f to Color.Black.copy(alpha = 0.78f),
                    1f to Color.Black.copy(alpha = 0.92f),
                ),
            ),
        )
        // 底部收口到纯黑：控制区、星级、进度条都落在真正的黑色上。
        Box(
            Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.22f)
                .align(Alignment.BottomCenter)
                .background(
                    Brush.verticalGradient(
                        0f to Color.Transparent,
                        1f to Color.Black,
                    ),
                ),
        )
    }
}

/**
 * 播放页顶栏的底衬：把封面色再压暗一档，让标题与状态栏图标在浅色封面上也读得清。
 * 单独抽出来是因为背景本身仍是封面图，派生色需要同一份来源。
 */
internal val PlayerHeaderScrim: Color = Color.Black.copy(alpha = 0.12f)
