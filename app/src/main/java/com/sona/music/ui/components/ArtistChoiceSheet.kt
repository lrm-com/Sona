// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 lrm-com

package com.sona.music.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.sona.music.data.songArtistIdentities
import com.sona.music.model.Song
import com.sona.music.model.SongArtist

@Composable
internal fun ArtistChoiceSheet(song: Song, onSelect: (SongArtist) -> Unit, onDismiss: () -> Unit) {
    val artists = songArtistIdentities(song)
    val height = (LocalConfiguration.current.screenHeightDp.dp * 0.85f).coerceAtLeast(160.dp)
    Column(Modifier.fillMaxWidth().heightIn(max = height).navigationBarsPadding()) {
        Text("艺术家", style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp))
        LazyColumn(Modifier.weight(1f, fill = false).fillMaxWidth().testTag("artist-choice-list"),
            contentPadding = PaddingValues(bottom = 8.dp)) {
            itemsIndexed(artists, key = { index, artist -> "${artist.id}:${artist.name}:$index" }) { _, artist ->
                Row(Modifier.fillMaxWidth().nameActions(artist.name) { onSelect(artist) }
                    .padding(horizontal = 16.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    ArtistAvatar(artist.artworkUrl, Modifier.size(48.dp))
                    Text(artist.name, style = MaterialTheme.typography.titleLarge, maxLines = 1,
                        overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(start = 16.dp).weight(1f))
                }
            }
        }
        Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp), horizontalArrangement = Arrangement.End) {
            SonaTextButton(onClick = onDismiss) { Text("取消") }
        }
    }
}
