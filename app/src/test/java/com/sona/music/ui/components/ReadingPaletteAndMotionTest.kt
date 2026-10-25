package com.sona.music.ui.components

import androidx.compose.material3.surfaceColorAtElevation
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.dp
import com.sona.music.color.hct.Hct
import org.junit.Assert.*
import org.junit.Test

class ReadingPaletteAndMotionTest {
    @Test fun incomingPageIsVisibleBeforeOutgoingPageCanExposeTheWindow() {
        for (ms in 0..300) {
            assertTrue("coverage at $ms ms", PageMotion.coverageAt(ms) > 0.9f)
        }
    }

    @Test fun readingSurfacesAreSubduedLayeredAndDoNotTintWithElevation() {
        for (seed in listOf(0xffff0000, 0xff00ff00, 0xff0000ff, 0xffffff00, 0xffffffff, 0xff000000, 0xff808080)) {
            val background = detailReadingBackground(seed.toInt())
            val hct = Hct.fromInt(background.toArgb())
            assertTrue("chroma ${hct.chroma}", hct.chroma < 11.0)
            assertTrue("tone ${hct.tone}", hct.tone in 17.5..28.5)
            val scheme = detailReadingScheme(background, Color.White)
            assertEquals(background, scheme.background)
            assertEquals(background, scheme.surfaceColorAtElevation(12.dp))
            val tones = listOf(scheme.surfaceContainerLowest, scheme.background, scheme.surfaceContainerLow,
                scheme.surfaceContainer, scheme.surfaceContainerHigh, scheme.surfaceContainerHighest)
                .map { Hct.fromInt(it.toArgb()).tone }
            assertTrue(tones.zipWithNext().all { (a, b) -> b > a })
        }
    }
}
