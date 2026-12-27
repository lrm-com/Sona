// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 lrm-com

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
import androidx.compose.ui.graphics.lerp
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
internal fun PlayerArtworkTheme(
    artworkUrl: String?,
    transitionProgress: Float? = null,
    content: @Composable () -> Unit,
) {
    DetailArtworkTheme(artworkUrl) {
        val globalColors = MaterialTheme.colorScheme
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
        val animatedColors = transitionProgress?.let { progress ->
            lerpColorScheme(globalColors, colors, progress.coerceIn(0f, 1f))
        } ?: animateColorScheme(colors, durationMillis = 320)
        val typography = MaterialTheme.typography
        MaterialExpressiveTheme(colorScheme = animatedColors, typography = typography) {
            CompositionLocalProvider(LocalContentColor provides Color.White, content = content)
        }
    }
}

private fun lerpColorScheme(from: ColorScheme, to: ColorScheme, fraction: Float): ColorScheme = to.copy(
    primary = lerp(from.primary, to.primary, fraction),
    onPrimary = lerp(from.onPrimary, to.onPrimary, fraction),
    primaryContainer = lerp(from.primaryContainer, to.primaryContainer, fraction),
    onPrimaryContainer = lerp(from.onPrimaryContainer, to.onPrimaryContainer, fraction),
    inversePrimary = lerp(from.inversePrimary, to.inversePrimary, fraction),
    secondary = lerp(from.secondary, to.secondary, fraction),
    onSecondary = lerp(from.onSecondary, to.onSecondary, fraction),
    secondaryContainer = lerp(from.secondaryContainer, to.secondaryContainer, fraction),
    onSecondaryContainer = lerp(from.onSecondaryContainer, to.onSecondaryContainer, fraction),
    tertiary = lerp(from.tertiary, to.tertiary, fraction),
    onTertiary = lerp(from.onTertiary, to.onTertiary, fraction),
    tertiaryContainer = lerp(from.tertiaryContainer, to.tertiaryContainer, fraction),
    onTertiaryContainer = lerp(from.onTertiaryContainer, to.onTertiaryContainer, fraction),
    background = lerp(from.background, to.background, fraction),
    onBackground = lerp(from.onBackground, to.onBackground, fraction),
    surface = lerp(from.surface, to.surface, fraction),
    onSurface = lerp(from.onSurface, to.onSurface, fraction),
    surfaceVariant = lerp(from.surfaceVariant, to.surfaceVariant, fraction),
    onSurfaceVariant = lerp(from.onSurfaceVariant, to.onSurfaceVariant, fraction),
    inverseSurface = lerp(from.inverseSurface, to.inverseSurface, fraction),
    inverseOnSurface = lerp(from.inverseOnSurface, to.inverseOnSurface, fraction),
    error = lerp(from.error, to.error, fraction),
    onError = lerp(from.onError, to.onError, fraction),
    errorContainer = lerp(from.errorContainer, to.errorContainer, fraction),
    onErrorContainer = lerp(from.onErrorContainer, to.onErrorContainer, fraction),
    outline = lerp(from.outline, to.outline, fraction),
    outlineVariant = lerp(from.outlineVariant, to.outlineVariant, fraction),
    scrim = lerp(from.scrim, to.scrim, fraction),
    surfaceBright = lerp(from.surfaceBright, to.surfaceBright, fraction),
    surfaceDim = lerp(from.surfaceDim, to.surfaceDim, fraction),
    surfaceContainer = lerp(from.surfaceContainer, to.surfaceContainer, fraction),
    surfaceContainerHigh = lerp(from.surfaceContainerHigh, to.surfaceContainerHigh, fraction),
    surfaceContainerHighest = lerp(from.surfaceContainerHighest, to.surfaceContainerHighest, fraction),
    surfaceContainerLow = lerp(from.surfaceContainerLow, to.surfaceContainerLow, fraction),
    surfaceContainerLowest = lerp(from.surfaceContainerLowest, to.surfaceContainerLowest, fraction),
    surfaceTint = lerp(from.surfaceTint, to.surfaceTint, fraction),
)
