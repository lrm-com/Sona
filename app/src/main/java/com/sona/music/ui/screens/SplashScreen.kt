// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 lrm-com

package com.sona.music.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.sona.music.ui.theme.effectsDefault
import com.sona.music.ui.theme.effectsFast
import com.sona.music.ui.theme.spatialDefault
import kotlinx.coroutines.delay
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import com.sona.music.R
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.core.graphics.drawable.toBitmap

/**
 * 开屏（冷启动第一屏）。
 *
 * 参考 ebook / YunX 的启动节奏：**先品牌、后内容**，不要在首帧就把半成品界面推给用户。
 * 之前没有开屏 —— 冷启动看到的是顶栏 + 空列表骨架，数据回来再"长出来"，观感像卡了一下。
 *
 * 编排（共 [totalMillis]）：
 * 1. 0ms：标志用 spatial 弹簧从 0.82 弹到 1（带一点过冲，M3E 的手感）；
 * 2. 120ms：应用名 + 一句话标语交错淡入（effects 弹簧）；
 * 3. 结束前 240ms：整屏上浮 + 淡出，然后回调 [onDone] 切到引导或主界面。
 *
 * ★ 这是一个**覆盖整屏**的阶段，而不是叠在已加载界面上的遮罩：冷启动时下面还没有
 *   任何可用内容，先铺满品牌面再一次性切换，比"骨架 → 数据"的两段跳更稳。
 */
@Composable
fun SplashScreen(onDone: () -> Unit) {
    val totalMillis = 720L
    val scale = remember { Animatable(0.82f) }
    val brandAlpha = remember { Animatable(0f) }
    val exit = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        scale.animateTo(1f, spatialDefault())
        delay(60)
        brandAlpha.animateTo(1f, effectsDefault())
        delay((totalMillis - 240).coerceAtLeast(0))
        exit.animateTo(1f, effectsFast())
        onDone()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .testTag("splash"),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(bottom = 32.dp).graphicsLayer {
                // 退出：整体淡出并轻微放大（M3 的"容器退场"读感，而不是硬切）
                alpha = 1f - exit.value
                val s = 1f + exit.value * 0.06f
                scaleX = s
                scaleY = s
            },
        ) {
            // 开屏 logo 与桌面图标一致：直接用应用图标，裁圆角矩形。
            //
            // ★ 不能用 painterResource(R.mipmap.ic_launcher)：API26+ 上该资源解析到
            // adaptive-icon XML，Compose 的 painterResource 只认 Bitmap/Vector 两种
            // drawable，加载自适应图标会在首帧抛异常——正是"打开即闪退"的来源。
            // 这里把 AdaptiveIconDrawable 画进位图再显示，加载失败则回退到
            // 前景 PNG（普通位图资源，painterResource 可靠加载），双重兜底。
            val context = LocalContext.current
            val launcherIcon = remember {
                runCatching {
                    val drawable = androidx.core.content.ContextCompat.getDrawable(
                        context, R.mipmap.ic_launcher,
                    )
                    drawable?.toBitmap(512, 512)?.asImageBitmap()
                }.getOrNull()
            }
            val iconModifier = Modifier
                .size(84.dp)
                .clip(RoundedCornerShape(24.dp))
                .graphicsLayer {
                    scaleX = scale.value
                    scaleY = scale.value
                }
            if (launcherIcon != null) {
                Image(
                    bitmap = launcherIcon,
                    contentDescription = null,
                    contentScale = ContentScale.FillBounds,
                    modifier = iconModifier,
                )
            } else {
                Box(
                    modifier = iconModifier.background(Color(0xFFFFFFFF)),
                    contentAlignment = Alignment.Center,
                ) {
                    Image(
                        painter = painterResource(R.drawable.ic_launcher_foreground),
                        contentDescription = null,
                        contentScale = ContentScale.FillBounds,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
            Text(
                text = "Sona",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier
                    .padding(top = 20.dp)
                    .graphicsLayer { alpha = brandAlpha.value },
            )
            Text(
                text = "听见热爱",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .padding(top = 6.dp)
                    .graphicsLayer { alpha = brandAlpha.value },
            )
        }
        Text(
            text = "GPL-3.0-or-later · 开源音乐播放器",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 40.dp)
                .graphicsLayer { alpha = brandAlpha.value * 0.8f },
        )
    }
}
