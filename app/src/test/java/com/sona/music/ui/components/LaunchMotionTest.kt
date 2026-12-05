package com.sona.music.ui.components

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 开屏/引导动效的纯函数部分：曲线端点与时长常量。
 * 入场曲线在 0 处为 0、1 处为 1（否则元素会"先跳到一半再动"），
 * 且总时长必须覆盖 logo + 文字 + 退场三段，否则会闪一下。
 */
class LaunchMotionTest {
    @Test fun emphasisedCurvesSpanTheFullRange() {
        assertEquals(0f, LaunchMotion.emphasizedDecelerate.transform(0f), 0.001f)
        assertEquals(1f, LaunchMotion.emphasizedDecelerate.transform(1f), 0.001f)
        assertEquals(0f, LaunchMotion.emphasizedAccelerate.transform(0f), 0.001f)
        assertEquals(1f, LaunchMotion.emphasizedAccelerate.transform(1f), 0.001f)
    }

    @Test fun decelerateStartsFasterThanAccelerate() {
        // 入场曲线前段就跑了相当一部分（快速出现、缓慢落位）；退场曲线前段几乎不动。
        assertTrue(LaunchMotion.emphasizedDecelerate.transform(0.25f) > 0.4f)
        assertTrue(LaunchMotion.emphasizedAccelerate.transform(0.25f) < 0.4f)
    }

    @Test fun splashIsLongEnoughForLogoWordAndExit() {
        assertTrue(LaunchMotion.splashMillis >= 560 + 260)
        assertTrue(LaunchMotion.staggerMillis in 40L..120L)
    }
}
