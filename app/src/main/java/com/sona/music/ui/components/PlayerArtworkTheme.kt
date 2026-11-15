package com.sona.music.ui.components

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import com.sona.music.ui.theme.LocalCoverThemeSeed
import com.sona.music.ui.theme.animateColorScheme
import com.sona.music.ui.theme.m3ColorScheme
import com.sona.music.color.hct.Hct

/** Shared by the player backdrop and its queue/actions/properties dialogs. No global settings. */
internal fun playerArtworkColorScheme(background: Color, seed: Color = background): ColorScheme =
    m3ColorScheme(seed, dark = true).copy(
        background = background,
        surface = background,
        onBackground = Color.White,
        onSurface = Color.White,
        onSurfaceVariant = Color.White.copy(alpha = 0.72f),
    )

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun PlayerArtworkTheme(artworkUrl: String?, content: @Composable () -> Unit) {
    DetailArtworkTheme(artworkUrl) {
        val artwork = LocalDetailArtwork.current
        val globalSeed = LocalCoverThemeSeed.current
        val colors = remember(artwork.background, artwork.seedColor, globalSeed) {
            val seed = globalSeed ?: artwork.seedColor
            val background = if (seed == null) artwork.background else {
                val hct = Hct.fromInt(seed)
                Color(Hct.from(hct.hue, hct.chroma.coerceAtMost(32.0), 26.0).toInt())
            }
            playerArtworkColorScheme(background, seed?.let { Color(it) } ?: background)
        }
        val animatedColors = animateColorScheme(colors, durationMillis = 320)
        val typography = MaterialTheme.typography
        MaterialExpressiveTheme(colorScheme = animatedColors, typography = typography) {
            CompositionLocalProvider(LocalContentColor provides Color.White, content = content)
        }
    }
}
