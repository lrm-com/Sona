// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 lrm-com

package com.sona.music.data

import android.content.Context
import android.os.Build
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class ThemeMode { SYSTEM, LIGHT, DARK }
enum class ThemeColorSource(val label: String) {
    MONET("莫奈"),
    MANUAL("手动"),
    COVER("封面"),
}
enum class LyricAnimationMode { AUTO, OFF }
enum class FloatingLyricsColor(val argb: Int, val label: String) {
    // Literal values: this picker is independent of the theme seed presets below.
    SKY(0xFF0B6BA8.toInt(), "海空蓝"),
    MINT(0xFF00997A.toInt(), "薄荷绿"),
    ROSE(0xFFC2185B.toInt(), "玫瑰红"),
    VIOLET(0xFF7B4DE0.toInt(), "紫藤"),
    JADE(0xFF0B8F73.toInt(), "青玉"),
    CYAN(0xFF00838F.toInt(), "湖青"),
    BLUE(0xFF2F63E0.toInt(), "晴蓝"),
    INDIGO(0xFF4A5BC9.toInt(), "靛蓝"),
    GRAPE(0xFF8B3FD1.toInt(), "葡萄紫"),
    MAGENTA(0xFFC9268C.toInt(), "品红"),
    CORAL(0xFFD9534F.toInt(), "珊瑚"),
    AMBER(0xFFC46B00.toInt(), "琥珀"),
    OLIVE(0xFF778500.toInt(), "橄榄"),
    FOREST(0xFF2F8F45.toInt(), "森林"),
    SLATE(0xFF4C6072.toInt(), "石板"),
    CLAY(0xFFA75F3F.toInt(), "陶土"),
    WHITE(0xFFFFFFFF.toInt(), "白色"),
    GREEN(0xFF00B967.toInt(), "绿"),
    RED(0xFFE53935.toInt(), "红");

    companion object {
        val themeOptions = entries.filterNot { it == GREEN || it == RED }
    }
}
enum class PlaybackMode { SEQUENCE, LIST_LOOP, SINGLE_LOOP, SHUFFLE }

/** 播放页背景风格：都依赖封面派生色，只是绘制方式不同。 */
enum class PlayerBackdropStyle(val label: String) {
    /** 新版：封面重模糊图 + 单层连续遮罩，颜色有结构感。 */
    ORGANIC("动态模糊"),

    /** 旧版：封面主色平铺，底部渐黑。 */
    CLASSIC("纯色渐变"),
}
enum class AudioQuality(val apiValue: String, val label: String) {
    STANDARD("128", "标准"),
    HIGH("320", "高品"),
    LOSSLESS("flac", "无损"),
    HI_RES("high", "Hi-Res"),
}
enum class AudioEffectMode(val apiValue: String, val label: String) {
    ORIGINAL("", "原声"),
    PIANO("piano", "钢琴"),
    VOCAL("vocal", "人声"),
    ACCOMPANIMENT("accompaniment", "伴奏"),
    SUBWOOFER("subwoofer", "骨笛"),
    ANCIENT("ancient", "尤克里里"),
    SURNAY("surnay", "唢呐"),
    DJ("dj", "DJ"),
    VIPER_TAPE("viper_tape", "蝰蛇母带"),
    VIPER_ATMOS("viper_atmos", "蝰蛇全景声"),
    VIPER_CLEAR("viper_clear", "蝰蛇超清"),
}

val AudioEffectMode.kugouQuality: String
    get() = when (this) {
        AudioEffectMode.VOCAL,
        AudioEffectMode.ACCOMPANIMENT,
        -> "acappella"
        else -> apiValue
    }

val AudioEffectMode.canGenerateFromOriginal: Boolean
    get() = this in setOf(
        AudioEffectMode.PIANO,
        AudioEffectMode.VOCAL,
        AudioEffectMode.ACCOMPANIMENT,
        AudioEffectMode.SUBWOOFER,
        AudioEffectMode.ANCIENT,
        AudioEffectMode.SURNAY,
        AudioEffectMode.DJ,
    )
/** m3e-canvas baseline seed set: seven schemes; `zh` is the display name in the picker. */
enum class SeedTheme(val argb: Long, val label: String, val zh: String) {
    PURPLE(0xFF6750A4, "Purple", "紫"),
    BLUE(0xFF0061A4, "Blue", "蓝"),
    GREEN(0xFF3F6833, "Green", "绿"),
    CORAL(0xFFA32E1F, "Coral", "珊瑚"),
    AMBER(0xFF8F5600, "Amber", "琥珀"),
    TEAL(0xFF00696E, "Teal", "青色"),
    MONO(0xFF777777, "Mono", "单色"),
}

/** 圆角程度: scales every shared SonaUi radius (m3e scaleR semantics; artwork excluded). */
enum class ShapeScale(val factor: Float, val label: String) {
    SQUARE(0.35f, "方形"),
    ROUND(1f, "圆角"),
    FULL(1.6f, "全圆"),
}

data class SonaSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val themeColorSource: ThemeColorSource = ThemeColorSource.MONET,
    val seedTheme: SeedTheme = SeedTheme.PURPLE,
    /**
     * 手动配色里的"自定义种子色"（`0xAARRGGBB`），null 表示用 [seedTheme] 里的预设。
     *
     * 只持久化这**一个**种子色，而不是把整套 token 都存下来：`m3ColorScheme`
     * 用 HCT 从一个种子派生 primary/secondary/tertiary 与各级 surface 容器，
     * 存一整套反而会和算法版本脱钩（改了派生规则后旧值不再自洽）。
     * 高级选项里的逐 token 微调同理 —— 它是"看当前派生结果"的只读展示，
     * 要改就改种子色，不入库。
     */
    val customSeedArgb: Int? = null,
    val shapeScale: ShapeScale = ShapeScale.ROUND,
    val amoledBackground: Boolean = false,
    val cacheLimitMb: Int = 1024,
    val autoClaimVip: Boolean = true,
    val playbackMode: PlaybackMode = PlaybackMode.LIST_LOOP,
    val audioQuality: AudioQuality = AudioQuality.HIGH,
    val audioEffect: AudioEffectMode = AudioEffectMode.ORIGINAL,
    /** 全局播放倍速，0.5×–2.0×；FM 电台同受其影响（peak 模式不与倍速混用）。 */
    val playbackSpeed: Float = 1f,
    val playerBackdropStyle: PlayerBackdropStyle = PlayerBackdropStyle.ORGANIC,
    val immersivePlayer: Boolean = false,
    val keepScreenOn: Boolean = false,
    val lyricFontSize: Int = 24,
    val lyricFontWeight: Int = 600,
    val lyricCentered: Boolean = false,
    val lyricBlur: Boolean = true,
    val lyricFade: Boolean = true,
    val lyricDistant: Boolean = true,
    val lyricAnimationMode: LyricAnimationMode = LyricAnimationMode.AUTO,
    val lyricInterleaved: Boolean = false,
    val lyricStaggeredScroll: Boolean = false,
    val showTranslationLyrics: Boolean = true,
    val showRomanizedLyrics: Boolean = false,
    val hideLyricControls: Boolean = false,
    /** 歌词行过滤正则：匹配到的行被隐藏（通知/悬浮歌词同步）；空串＝不过滤。 */
    val lyricFilterRegex: String = "",
    val showNotificationLyrics: Boolean = false,
    val showBluetoothLyrics: Boolean = false,
    val floatingLyricsEnabled: Boolean = false,
    val floatingLyricsFontSize: Int = 20,
    val floatingLyricsColor: FloatingLyricsColor = FloatingLyricsColor.WHITE,
    val floatingLyricsCentered: Boolean = true,
    val floatingLyricsLocked: Boolean = false,
    val wavyProgress: Boolean = true,
    /** 首次启动引导页（条款/个性化/默认项）完成后置真。 */
    val onboarded: Boolean = false,
)

class SettingsRepository(context: Context) {
    private val preferences = context.getSharedPreferences("sona_settings", Context.MODE_PRIVATE)
    private val _settings = MutableStateFlow(load())
    val settings: StateFlow<SonaSettings> = _settings.asStateFlow()

    fun update(transform: (SonaSettings) -> SonaSettings) {
        val next = transform(_settings.value)
        _settings.value = next
        preferences.edit()
            .putString("theme_mode", next.themeMode.name)
            .putString("theme_color_source", next.themeColorSource.name)
            .putBoolean("dynamic_color", next.themeColorSource == ThemeColorSource.MONET)
            .putString("seed_theme", next.seedTheme.name)
            .putInt("custom_seed_argb", next.customSeedArgb ?: 0)
            .putString("shape_scale", next.shapeScale.name)
            .putBoolean("amoled_background", next.amoledBackground)
            .putInt("cache_limit_mb", next.cacheLimitMb)
            .putBoolean("auto_claim_vip", next.autoClaimVip)
            .putString("playback_mode", next.playbackMode.name)
            .putString("audio_quality", next.audioQuality.name)
            .putString("audio_effect", next.audioEffect.name)
            .putFloat("playback_speed", next.playbackSpeed.coerceIn(0.5f, 2f))
            .putString("player_backdrop_style", next.playerBackdropStyle.name)
            .putBoolean("immersive_player", next.immersivePlayer)
            .putBoolean("keep_screen_on", next.keepScreenOn)
            .putInt("lyric_font_size", next.lyricFontSize)
            .putInt("lyric_font_weight", next.lyricFontWeight)
            .putBoolean("lyric_centered", next.lyricCentered)
            .putBoolean("lyric_blur", next.lyricBlur)
            .putBoolean("lyric_fade", next.lyricFade)
            .putBoolean("lyric_distant", next.lyricDistant)
            .putString("lyric_animation_mode", next.lyricAnimationMode.name)
            .putBoolean("lyric_interleaved", next.lyricInterleaved)
            .putBoolean("lyric_staggered_scroll", next.lyricStaggeredScroll)
            .putBoolean("show_translation_lyrics", next.showTranslationLyrics)
            .putBoolean("show_romanized_lyrics", next.showRomanizedLyrics)
            .putBoolean("hide_lyric_controls", next.hideLyricControls)
            .putString("lyric_filter_regex", next.lyricFilterRegex)
            .putBoolean("show_notification_lyrics", next.showNotificationLyrics)
            .putBoolean("show_bluetooth_lyrics", next.showBluetoothLyrics)
            .putBoolean("floating_lyrics_enabled", next.floatingLyricsEnabled)
            .putInt("floating_lyrics_font_size", next.floatingLyricsFontSize.coerceIn(14, 32))
            .putString("floating_lyrics_color", next.floatingLyricsColor.name)
            .putBoolean("floating_lyrics_centered", next.floatingLyricsCentered)
            .putBoolean("floating_lyrics_locked", next.floatingLyricsLocked)
            .putBoolean("wavy_progress", next.wavyProgress)
            .putBoolean("onboarded", next.onboarded)
            .apply()
    }

    fun lastVipClaimDate(userId: Long? = null): String? =
        preferences.getString(vipClaimKey(userId), null)

    fun setLastVipClaimDate(value: String, userId: Long? = null) {
        preferences.edit().putString(vipClaimKey(userId), value).apply()
    }

    fun vipClaimAttemptDate(userId: Long? = null): String? =
        preferences.getString(vipClaimAttemptDateKey(userId), null)

    fun vipClaimAttemptCount(userId: Long? = null): Int =
        preferences.getInt(vipClaimAttemptCountKey(userId), 0)

    /** Counted on every attempt, success or not, so a failing day cannot retry forever. */
    fun recordVipClaimAttempt(date: String, userId: Long? = null) {
        val count = if (vipClaimAttemptDate(userId) == date) vipClaimAttemptCount(userId) + 1 else 1
        preferences.edit()
            .putString(vipClaimAttemptDateKey(userId), date)
            .putInt(vipClaimAttemptCountKey(userId), count)
            .apply()
    }

    fun clearVipClaimAttempt(userId: Long? = null) {
        preferences.edit()
            .remove(vipClaimAttemptDateKey(userId))
            .remove(vipClaimAttemptCountKey(userId))
            .apply()
    }

    private fun vipClaimKey(userId: Long?) =
        userId?.takeIf { it > 0 }?.let { "last_vip_claim_date_$it" } ?: "last_vip_claim_date"

    private fun vipClaimAttemptDateKey(userId: Long?) =
        userId?.takeIf { it > 0 }?.let { "vip_claim_attempt_date_$it" } ?: "vip_claim_attempt_date"

    private fun vipClaimAttemptCountKey(userId: Long?) =
        userId?.takeIf { it > 0 }?.let { "vip_claim_attempt_count_$it" } ?: "vip_claim_attempt_count"

    private fun load() = SonaSettings(
        themeMode = enumValueOrDefault(preferences.getString("theme_mode", null), ThemeMode.SYSTEM),
        themeColorSource = enumValueOrDefault(
            preferences.getString("theme_color_source", null),
            when {
                !preferences.getBoolean("dynamic_color", true) -> ThemeColorSource.MANUAL
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> ThemeColorSource.MONET
                else -> ThemeColorSource.MANUAL
            },
        ),
        seedTheme = enumValueOrDefault(preferences.getString("seed_theme", null), SeedTheme.PURPLE),
        // 0 当作"没有自定义种子"：SharedPreferences 没有 nullable Int。
        customSeedArgb = preferences.getInt("custom_seed_argb", 0).takeIf { it != 0 },
        shapeScale = enumValueOrDefault(preferences.getString("shape_scale", null), ShapeScale.ROUND),
        amoledBackground = preferences.getBoolean("amoled_background", false),
        cacheLimitMb = preferences.getInt("cache_limit_mb", 1024).coerceIn(256, 8192),
        autoClaimVip = preferences.getBoolean("auto_claim_vip", true),
        playbackMode = enumValueOrDefault(
            preferences.getString("playback_mode", null),
            PlaybackMode.LIST_LOOP,
        ),
        audioQuality = enumValueOrDefault(preferences.getString("audio_quality", null), AudioQuality.HIGH),
        audioEffect = enumValueOrDefault(preferences.getString("audio_effect", null), AudioEffectMode.ORIGINAL),
        playbackSpeed = preferences.getFloat("playback_speed", 1f).coerceIn(0.5f, 2f),
        playerBackdropStyle = enumValueOrDefault(
            preferences.getString("player_backdrop_style", null),
            PlayerBackdropStyle.ORGANIC,
        ),
        immersivePlayer = preferences.getBoolean("immersive_player", false),
        keepScreenOn = preferences.getBoolean("keep_screen_on", false),
        lyricFontSize = preferences.getInt("lyric_font_size", 24),
        lyricFontWeight = preferences.getInt("lyric_font_weight", 600),
        lyricCentered = preferences.getBoolean("lyric_centered", false),
        lyricBlur = preferences.getBoolean("lyric_blur", true),
        lyricFade = preferences.getBoolean("lyric_fade", true),
        lyricDistant = preferences.getBoolean("lyric_distant", true),
        lyricAnimationMode = enumValueOrDefault(
            preferences.getString("lyric_animation_mode", null),
            LyricAnimationMode.AUTO,
        ),
        lyricInterleaved = preferences.getBoolean("lyric_interleaved", false),
        lyricStaggeredScroll = preferences.getBoolean("lyric_staggered_scroll", false),
        showTranslationLyrics = preferences.getBoolean("show_translation_lyrics", true),
        showRomanizedLyrics = preferences.getBoolean("show_romanized_lyrics", false),
        hideLyricControls = preferences.getBoolean("hide_lyric_controls", false),
        lyricFilterRegex = preferences.getString("lyric_filter_regex", null).orEmpty(),
        showNotificationLyrics = preferences.getBoolean("show_notification_lyrics", false),
        showBluetoothLyrics = preferences.getBoolean("show_bluetooth_lyrics", false),
        floatingLyricsEnabled = preferences.getBoolean("floating_lyrics_enabled", false),
        floatingLyricsFontSize = preferences.getInt("floating_lyrics_font_size", 20).coerceIn(14, 32),
        floatingLyricsColor = when (preferences.getString("floating_lyrics_color", null)) {
            "GREEN" -> FloatingLyricsColor.MINT
            "RED" -> FloatingLyricsColor.ROSE
            else -> enumValueOrDefault(
                preferences.getString("floating_lyrics_color", null), FloatingLyricsColor.WHITE,
            )
        },
        floatingLyricsCentered = preferences.getBoolean("floating_lyrics_centered", true),
        floatingLyricsLocked = preferences.getBoolean("floating_lyrics_locked", false),
        wavyProgress = preferences.getBoolean("wavy_progress", true),
        onboarded = preferences.getBoolean("onboarded", false),
    )

    private inline fun <reified T : Enum<T>> enumValueOrDefault(value: String?, fallback: T): T =
        runCatching { enumValueOf<T>(value.orEmpty()) }.getOrDefault(fallback)
}
