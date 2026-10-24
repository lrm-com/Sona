package com.sona.music.ui.components

import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.HeartBroken
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.sona.music.data.RadioMode
import com.sona.music.data.RadioState
import com.sona.music.data.RadioTrack

/** Only this card and its cached cover layers move; navigation and the home list stay put. */
@OptIn(ExperimentalMaterial3Api::class, androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
internal fun PersonalRadioCard(
    state: RadioState, playing: Boolean,
    onMode: (RadioMode) -> Unit, onPlay: () -> Unit, onDislike: () -> Unit,
    onSelect: (RadioTrack) -> Unit, onRetry: () -> Unit, onLogin: () -> Unit,
) {
    Surface(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp).testTag("personal-radio"),
        color = MaterialTheme.colorScheme.surfaceContainer, shape = RoundedCornerShape(24.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                RadioMode.entries.forEachIndexed { index, mode ->
                    SegmentedButton(selected = state.mode == mode, onClick = { onMode(mode) },
                        enabled = state.accountId != null && !state.busy,
                        shape = SegmentedButtonDefaults.itemShape(index, RadioMode.entries.size)) { Text(mode.label) }
                }
            }
            Text(state.mode.title, style = MaterialTheme.typography.headlineSmall)
            if (state.accountId == null) {
                Text("登录后按你的口味推荐", color = MaterialTheme.colorScheme.onSurfaceVariant)
                TextButton(onClick = onLogin) { Text("登录收听私人 FM") }
            } else {
                AnimatedContent(targetState = state.display, contentKey = { it?.key }, label = "radio-current",
                    transitionSpec = {
                        (slideInHorizontally(tween(240)) { it / 3 } + fadeIn(tween(200))) togetherWith
                            (slideOutHorizontally(tween(200)) { -it / 3 } + fadeOut(tween(160)))
                    }) { track ->
                    Row(Modifier.fillMaxWidth().heightIn(min = 108.dp), verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        if (track != null) {
                            RadioDisc(track, Modifier.size(104.dp))
                            Column(Modifier.weight(1f).nameActions("${track.song.title}\n${track.song.artist}", !state.busy, onPlay)) {
                                Text(track.song.title, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                Text(track.song.artist, style = MaterialTheme.typography.bodyMedium, maxLines = 1,
                                    overflow = TextOverflow.Ellipsis, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        } else Text(if (state.loading) "正在载入电台…" else "暂无电台预览", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                LazyRow(Modifier.fillMaxWidth().testTag("radio-candidates"), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    items(state.visibleCandidates, key = { it.key }) { track ->
                        Column(Modifier.width(88.dp).animateItem().nameActions(track.song.title, !state.busy) { onSelect(track) },
                            horizontalAlignment = Alignment.CenterHorizontally) {
                            RadioDisc(track, Modifier.size(80.dp))
                            Text(track.song.title, maxLines = 1, overflow = TextOverflow.Ellipsis,
                                style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(top = 4.dp))
                        }
                    }
                }
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    IconButton(onClick = onDislike, enabled = state.display != null && !state.busy) {
                        Icon(Icons.Rounded.HeartBroken, if (state.active) "不喜欢，换下一首" else "换一个电台预览")
                    }
                    Text(if (state.busy) "正在准备…" else if (playing) "正在播放" else "私人 FM",
                        Modifier.weight(1f), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    FilledIconButton(onClick = onPlay, enabled = !state.busy, modifier = Modifier.size(52.dp)) {
                        Icon(if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, if (playing) "暂停电台" else "播放电台")
                    }
                }
                if (state.busy) Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { SonaCircularProgressIndicator(Modifier.size(20.dp)) }
                state.error?.let { error ->
                    Text(error, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    TextButton(onClick = onRetry, enabled = !state.busy) { Text("重试电台") }
                }
            }
        }
    }
}

@Composable
private fun RadioDisc(track: RadioTrack, modifier: Modifier) {
    AlbumArtwork(track.song.accent, modifier.clip(CircleShape), artworkUrl = track.song.artworkUrl, clipCorners = false)
}
