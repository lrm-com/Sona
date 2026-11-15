package com.sona.music.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale

/** The same layered, artwork-derived gradient is used by the player and its expanding morph. */
@Composable
internal fun PlayerArtworkBackdrop(artwork: DetailArtwork, modifier: Modifier = Modifier) {
    val background = androidx.compose.material3.MaterialTheme.colorScheme.background
    Box(modifier.fillMaxSize().background(background)) {
        artwork.blurred?.let { bitmap ->
            Image(
                bitmap.asImageBitmap(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize().alpha(0.8f),
            )
        }
        Box(
            Modifier.fillMaxSize().background(
                Brush.verticalGradient(
                    0f to background.copy(alpha = 0.22f),
                    0.5f to background.copy(alpha = 0.38f),
                    1f to background.copy(alpha = 0.88f),
                ),
            ),
        )
    }
}
