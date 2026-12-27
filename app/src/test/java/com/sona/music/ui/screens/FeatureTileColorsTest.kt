// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 lrm-com

package com.sona.music.ui.screens

import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Test

class FeatureTileColorsTest {
    @Test fun selectedColorsUseProvidedThemeAndUnselectedColorsStayNeutral() {
        // Representative palettes supplied by Monet, artwork and manual themes.
        val palettes = listOf(
            lightColorScheme(primary = Color(0xFF405D80), onPrimary = Color.White),
            lightColorScheme(primary = Color(0xFF795234), onPrimary = Color.Black),
            lightColorScheme(primary = Color(0xFF6650A4), onPrimary = Color.Yellow),
        )
        palettes.forEach { scheme ->
            assertEquals(scheme.primary to scheme.onPrimary, featureTileColors(scheme, true))
            assertEquals(Color.White.copy(alpha = 0.09f) to Color.White, featureTileColors(scheme, false))
        }
    }
}
