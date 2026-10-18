package com.sona.music.ui.components

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import com.sona.music.ui.theme.SonaTypography
import com.sona.music.ui.theme.m3ColorScheme

/** Shared by the player backdrop and its queue/actions/properties dialogs. No global settings. */
internal fun playerArtworkColorScheme(background: Color): ColorScheme =
    m3ColorScheme(background, dark = true).copy(
        background = background,
        surface = background,
        onBackground = Color.White,
        onSurface = Color.White,
        onSurfaceVariant = Color.White.copy(alpha = 0.72f),
    )

@Composable
internal fun PlayerArtworkTheme(artworkUrl: String?, content: @Composable () -> Unit) {
    DetailArtworkTheme(artworkUrl) {
        val artwork = LocalDetailArtwork.current
        val colors = remember(artwork.background) { playerArtworkColorScheme(artwork.background) }
        MaterialTheme(colorScheme = colors, typography = SonaTypography) {
            CompositionLocalProvider(LocalContentColor provides Color.White, content = content)
        }
    }
}
