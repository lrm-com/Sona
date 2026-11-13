package com.sona.music.ui.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import com.sona.music.ui.theme.SonaUi
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp

/** Lives in the caller's theme (including artwork dialogs). Long press never also plays a row. */
@Composable
internal fun rememberFullNameAction(value: String, label: String = "完整名称"): () -> Unit {
    var visible by remember(value) { mutableStateOf(false) }
    val clipboard = LocalClipboardManager.current
    if (visible) AlertDialog(
        onDismissRequest = { visible = false }, title = { Text(label) },
        text = { SelectionContainer { Column(Modifier.heightIn(max = 320.dp).verticalScroll(rememberScrollState())) { Text(value) } } },
        confirmButton = { TextButton(onClick = { visible = false }) { Text("关闭") } },
        dismissButton = { TextButton(onClick = { clipboard.setText(AnnotatedString(value)); visible = false }) { Text("复制") } },
    )
    return { visible = true }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun Modifier.nameActions(value: String, onClick: () -> Unit): Modifier {
    return nameActions(value, true, onClick)
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun Modifier.nameActions(value: String, enabled: Boolean, onClick: () -> Unit): Modifier {
    val reveal = rememberFullNameAction(value)
    return clip(SonaUi.cardShape).combinedClickable(
        enabled = enabled,
        onClick = onClick,
        onLongClick = reveal,
        onLongClickLabel = "显示完整名称",
    )
}
