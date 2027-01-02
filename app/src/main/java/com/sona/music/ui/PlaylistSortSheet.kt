// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 lrm-com

package com.sona.music.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.sona.music.ui.components.ChoiceRow
import com.sona.music.ui.theme.GroupPosition
import com.sona.music.ui.state.PlaylistSort
import com.sona.music.ui.state.SortDirection
import com.sona.music.ui.components.SonaTextButton

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PlaylistSortSheet(
    selected: PlaylistSort,
    direction: SortDirection,
    onApply: (PlaylistSort, SortDirection) -> Unit,
    onDismiss: () -> Unit,
) {
    var pendingSort by rememberSaveable { mutableStateOf(selected.name) }
    var pendingDirection by rememberSaveable { mutableStateOf(direction.name) }
    val currentSort = PlaylistSort.valueOf(pendingSort)
    val currentDirection = SortDirection.valueOf(pendingDirection)
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
        Text("排序", style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(bottom = 4.dp))
        PlaylistSort.entries.forEachIndexed { index, sort ->
            ChoiceRow(
                title = sort.label,
                selected = currentSort == sort,
                position = GroupPosition.of(index, PlaylistSort.entries.size),
                onClick = { pendingSort = sort.name },
            )
        }
        Text(
            "顺序",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.labelLarge,
            modifier = Modifier.padding(top = 12.dp),
        )
        SingleChoiceSegmentedButtonRow(
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
        ) {
            SortDirection.entries.forEachIndexed { index, item ->
                SegmentedButton(
                    selected = currentDirection == item,
                    onClick = { pendingDirection = item.name },
                    shape = SegmentedButtonDefaults.itemShape(index = index, count = SortDirection.entries.size),
                ) {
                    Text(if (item == SortDirection.ASC) "正序" else "倒序")
                }
            }
        }
        Text(
            "默认按添加时间倒序排列，最新在前。",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(top = 12.dp, bottom = 4.dp),
        )
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 16.dp),
            horizontalArrangement = Arrangement.End,
        ) {
            SonaTextButton(onClick = onDismiss) { Text("取消") }
            SonaTextButton(onClick = { onApply(currentSort, currentDirection) }) { Text("确定") }
        }
    }
}

