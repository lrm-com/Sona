package com.sona.music.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class ThemeMode { SYSTEM, LIGHT, DARK }
enum class LyricAnimationMode { AUTO, OFF }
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
    SKY(0xFF456179, "海空蓝"),
    MINT(0xFF43665B, "薄荷绿"),
    ROSE(0xFF81545D, "玫瑰红"),
    VIOLET(0xFF67587A, "紫藤"),
    JADE(0xFF2F6F68, "青玉"),
    CYAN(0xFF176B75, "湖青"),
    BLUE(0xFF345DA8, "晴蓝"),
    INDIGO(0xFF5360A8, "靛蓝"),
    GRAPE(0xFF7550A8, "葡萄紫"),
    MAGENTA(0xFF98508A, "品红"),
    CORAL(0xFFA6534A, "珊瑚"),
    AMBER(0xFF8B6432, "琥珀"),
    OLIVE(0xFF66722F, "橄榄"),
    FOREST(0xFF3D6F3B, "森林"),
    SLATE(0xFF58616D, "石板"),
    CLAY(0xFF726055, "陶土"),
}

data class SonaSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val dynamicColor: Boolean = true,
    val seedTheme: SeedTheme = SeedTheme.SKY,
    val cacheLimitMb: Int = 1024,
    val autoClaimVip: Boolean = true,
    val playbackMode: PlaybackMode = PlaybackMode.LIST_LOOP,
    val audioQuality: AudioQuality = AudioQuality.HIGH,
    val audioEffect: AudioEffectMode = AudioEffectMode.ORIGINAL,
    val immersivePlayer: Boolean = false,
    val lyricFontSize: Int = 24,
    val lyricFontWeight: Int = 600,
    val lyricCentered: Boolean = false,
    val lyricBlur: Boolean = true,
    val lyricFade: Boolean = false,
    val lyricDistant: Boolean = false,
    val lyricAnimationMode: LyricAnimationMode = LyricAnimationMode.AUTO,
    val showTranslationLyrics: Boolean = true,
    val showRomanizedLyrics: Boolean = false,
    val hideLyricControls: Boolean = false,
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
            .putBoolean("dynamic_color", next.dynamicColor)
            .putString("seed_theme", next.seedTheme.name)
            .putInt("cache_limit_mb", next.cacheLimitMb)
            .putBoolean("auto_claim_vip", next.autoClaimVip)
            .putString("playback_mode", next.playbackMode.name)
            .putString("audio_quality", next.audioQuality.name)
            .putString("audio_effect", next.audioEffect.name)
            .putBoolean("immersive_player", next.immersivePlayer)
            .putInt("lyric_font_size", next.lyricFontSize)
            .putInt("lyric_font_weight", next.lyricFontWeight)
            .putBoolean("lyric_centered", next.lyricCentered)
            .putBoolean("lyric_blur", next.lyricBlur)
            .putBoolean("lyric_fade", next.lyricFade)
            .putBoolean("lyric_distant", next.lyricDistant)
            .putString("lyric_animation_mode", next.lyricAnimationMode.name)
            .putBoolean("show_translation_lyrics", next.showTranslationLyrics)
            .putBoolean("show_romanized_lyrics", next.showRomanizedLyrics)
            .putBoolean("hide_lyric_controls", next.hideLyricControls)
            .putBoolean("wavy_progress", next.wavyProgress)
            .apply()
    }

    fun lastVipClaimDate(userId: Long? = null): String? =
        preferences.getString(vipClaimKey(userId), null)

    fun setLastVipClaimDate(value: String, userId: Long? = null) {
        preferences.edit().putString(vipClaimKey(userId), value).apply()
    }

    private fun vipClaimKey(userId: Long?) =
        userId?.takeIf { it > 0 }?.let { "last_vip_claim_date_$it" } ?: "last_vip_claim_date"

    private fun load() = SonaSettings(
        themeMode = enumValueOrDefault(preferences.getString("theme_mode", null), ThemeMode.SYSTEM),
        dynamicColor = preferences.getBoolean("dynamic_color", true),
        seedTheme = enumValueOrDefault(preferences.getString("seed_theme", null), SeedTheme.SKY),
        cacheLimitMb = preferences.getInt("cache_limit_mb", 1024).coerceIn(256, 8192),
        autoClaimVip = preferences.getBoolean("auto_claim_vip", true),
        playbackMode = enumValueOrDefault(
            preferences.getString("playback_mode", null),
            PlaybackMode.LIST_LOOP,
        ),
        audioQuality = enumValueOrDefault(preferences.getString("audio_quality", null), AudioQuality.HIGH),
        audioEffect = enumValueOrDefault(preferences.getString("audio_effect", null), AudioEffectMode.ORIGINAL),
        immersivePlayer = preferences.getBoolean("immersive_player", false),
        lyricFontSize = preferences.getInt("lyric_font_size", 24),
        lyricFontWeight = preferences.getInt("lyric_font_weight", 600),
        lyricCentered = preferences.getBoolean("lyric_centered", false),
        lyricBlur = preferences.getBoolean("lyric_blur", true),
        lyricFade = preferences.getBoolean("lyric_fade", false),
        lyricDistant = preferences.getBoolean("lyric_distant", false),
        lyricAnimationMode = enumValueOrDefault(
            preferences.getString("lyric_animation_mode", null),
            LyricAnimationMode.AUTO,
        ),
        showTranslationLyrics = preferences.getBoolean("show_translation_lyrics", true),
        showRomanizedLyrics = preferences.getBoolean("show_romanized_lyrics", false),
        hideLyricControls = preferences.getBoolean("hide_lyric_controls", false),
        wavyProgress = preferences.getBoolean("wavy_progress", true),
    )

    private inline fun <reified T : Enum<T>> enumValueOrDefault(value: String?, fallback: T): T =
        runCatching { enumValueOf<T>(value.orEmpty()) }.getOrDefault(fallback)
}
