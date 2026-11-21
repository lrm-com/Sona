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
    SKY(com.sona.music.data.SeedTheme.SKY.argb.toInt(), "海空蓝"),
    MINT(com.sona.music.data.SeedTheme.MINT.argb.toInt(), "薄荷绿"),
    ROSE(com.sona.music.data.SeedTheme.ROSE.argb.toInt(), "玫瑰红"),
    VIOLET(com.sona.music.data.SeedTheme.VIOLET.argb.toInt(), "紫藤"),
    JADE(com.sona.music.data.SeedTheme.JADE.argb.toInt(), "青玉"),
    CYAN(com.sona.music.data.SeedTheme.CYAN.argb.toInt(), "湖青"),
    BLUE(com.sona.music.data.SeedTheme.BLUE.argb.toInt(), "晴蓝"),
    INDIGO(com.sona.music.data.SeedTheme.INDIGO.argb.toInt(), "靛蓝"),
    GRAPE(com.sona.music.data.SeedTheme.GRAPE.argb.toInt(), "葡萄紫"),
    MAGENTA(com.sona.music.data.SeedTheme.MAGENTA.argb.toInt(), "品红"),
    CORAL(com.sona.music.data.SeedTheme.CORAL.argb.toInt(), "珊瑚"),
    AMBER(com.sona.music.data.SeedTheme.AMBER.argb.toInt(), "琥珀"),
    OLIVE(com.sona.music.data.SeedTheme.OLIVE.argb.toInt(), "橄榄"),
    FOREST(com.sona.music.data.SeedTheme.FOREST.argb.toInt(), "森林"),
    SLATE(com.sona.music.data.SeedTheme.SLATE.argb.toInt(), "石板"),
    CLAY(com.sona.music.data.SeedTheme.CLAY.argb.toInt(), "陶土"),
    WHITE(0xFFFFFFFF.toInt(), "白色"),
    GREEN(0xFF00B967.toInt(), "绿"),
    RED(0xFFE53935.toInt(), "红");

    companion object {
        val themeOptions = entries.filterNot { it == GREEN || it == RED }
    }
}
enum class PlaybackMode { SEQUENCE, LIST_LOOP, SINGLE_LOOP, SHUFFLE }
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
enum class SeedTheme(val argb: Long, val label: String) {
    SKY(0xFF0B6BA8, "海空蓝"),
    MINT(0xFF00997A, "薄荷绿"),
    ROSE(0xFFC2185B, "玫瑰红"),
    VIOLET(0xFF7B4DE0, "紫藤"),
    JADE(0xFF0B8F73, "青玉"),
    CYAN(0xFF00838F, "湖青"),
    BLUE(0xFF2F63E0, "晴蓝"),
    INDIGO(0xFF4A5BC9, "靛蓝"),
    GRAPE(0xFF8B3FD1, "葡萄紫"),
    MAGENTA(0xFFC9268C, "品红"),
    CORAL(0xFFD9534F, "珊瑚"),
    AMBER(0xFFC46B00, "琥珀"),
    OLIVE(0xFF778500, "橄榄"),
    FOREST(0xFF2F8F45, "森林"),
    SLATE(0xFF4C6072, "石板"),
    CLAY(0xFFA75F3F, "陶土"),
}

data class SonaSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val themeColorSource: ThemeColorSource = ThemeColorSource.MONET,
    val seedTheme: SeedTheme = SeedTheme.SKY,
    val amoledBackground: Boolean = false,
    val cacheLimitMb: Int = 1024,
    val autoClaimVip: Boolean = true,
    val playbackMode: PlaybackMode = PlaybackMode.LIST_LOOP,
    val audioQuality: AudioQuality = AudioQuality.HIGH,
    val audioEffect: AudioEffectMode = AudioEffectMode.ORIGINAL,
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
    val showNotificationLyrics: Boolean = false,
    val showBluetoothLyrics: Boolean = false,
    val floatingLyricsEnabled: Boolean = false,
    val floatingLyricsFontSize: Int = 20,
    val floatingLyricsColor: FloatingLyricsColor = FloatingLyricsColor.WHITE,
    val floatingLyricsCentered: Boolean = true,
    val floatingLyricsLocked: Boolean = false,
    val wavyProgress: Boolean = true,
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
            .putBoolean("amoled_background", next.amoledBackground)
            .putInt("cache_limit_mb", next.cacheLimitMb)
            .putBoolean("auto_claim_vip", next.autoClaimVip)
            .putString("playback_mode", next.playbackMode.name)
            .putString("audio_quality", next.audioQuality.name)
            .putString("audio_effect", next.audioEffect.name)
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
            .putBoolean("show_notification_lyrics", next.showNotificationLyrics)
            .putBoolean("show_bluetooth_lyrics", next.showBluetoothLyrics)
            .putBoolean("floating_lyrics_enabled", next.floatingLyricsEnabled)
            .putInt("floating_lyrics_font_size", next.floatingLyricsFontSize.coerceIn(14, 32))
            .putString("floating_lyrics_color", next.floatingLyricsColor.name)
            .putBoolean("floating_lyrics_centered", next.floatingLyricsCentered)
            .putBoolean("floating_lyrics_locked", next.floatingLyricsLocked)
            .putBoolean("wavy_progress", next.wavyProgress)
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
        seedTheme = enumValueOrDefault(preferences.getString("seed_theme", null), SeedTheme.SKY),
        amoledBackground = preferences.getBoolean("amoled_background", false),
        cacheLimitMb = preferences.getInt("cache_limit_mb", 1024).coerceIn(256, 8192),
        autoClaimVip = preferences.getBoolean("auto_claim_vip", true),
        playbackMode = enumValueOrDefault(
            preferences.getString("playback_mode", null),
            PlaybackMode.LIST_LOOP,
        ),
        audioQuality = enumValueOrDefault(preferences.getString("audio_quality", null), AudioQuality.HIGH),
        audioEffect = enumValueOrDefault(preferences.getString("audio_effect", null), AudioEffectMode.ORIGINAL),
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
    )

    private inline fun <reified T : Enum<T>> enumValueOrDefault(value: String?, fallback: T): T =
        runCatching { enumValueOf<T>(value.orEmpty()) }.getOrDefault(fallback)
}
