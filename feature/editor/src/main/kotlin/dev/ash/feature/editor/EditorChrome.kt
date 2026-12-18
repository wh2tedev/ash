// SPDX-License-Identifier: Apache-2.0
// Copyright 2026 wh2tedev

package dev.ash.feature.editor

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Surface
import androidx.compose.material3.ripple
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import dev.ash.core.designsystem.FileBadge
import dev.ash.core.designsystem.AshIcons
import dev.ash.core.designsystem.PillField
import dev.ash.core.designsystem.ToolButton
import io.github.rosemoe.sora.widget.CodeEditor
import io.github.rosemoe.sora.widget.EditorSearcher
import io.github.rosemoe.sora.widget.SelectionMovement

@Composable
fun EditorTabs(viewModel: EditorViewModel, onClose: (OpenDocument) -> Unit) {
    val colors = MaterialTheme.colorScheme
    val list = rememberLazyListState()
    val activeIndex = viewModel.documents.indexOf(viewModel.active)
    LaunchedEffect(activeIndex) { if (activeIndex >= 0) list.animateScrollToItem(activeIndex) }

    LazyRow(
        state = list,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        items(viewModel.documents, key = { System.identityHashCode(it) }) { document ->
            val selected = document == viewModel.active
            val corner by animateDpAsState(if (selected) 20.dp else 10.dp, MaterialTheme.motionScheme.fastSpatialSpec(), label = "tabShape")
            val tabColor by animateColorAsState(
                if (selected) colors.secondaryContainer else colors.surfaceContainerHigh,
                MaterialTheme.motionScheme.fastEffectsSpec(),
                label = "tabColor",
            )
            Row(
                Modifier
                    .animateItem()
                    .animateContentSize()
                    .clip(RoundedCornerShape(corner))
                    .background(tabColor)
                    .clickable { viewModel.active = document }
                    .height(40.dp)
                    .padding(start = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FileBadge(document.file.extension)
                Text(document.file.name, style = MaterialTheme.typography.labelLarge)
                Box(Modifier.clickable { onClose(document) }.size(36.dp), contentAlignment = Alignment.Center) {
                    if (document.isDirty) {
                        Box(Modifier.size(8.dp).clip(CircleShape).background(colors.primary))
                    } else {
                        Icon(AshIcons.Close, "Close ${document.file.name}", Modifier.size(14.dp))
                    }
                }
            }
        }
    }
}

private val SYMBOLS = listOf("{", "}", "(", ")", "=", ".", ",", "\"", ":", "[", "]", "<", ">", "-", "+", "*", "/", "!", "?", "&", "|", "_", "@", "$", ";")

/** Keyboard accessory: history pinned at the start, then keys that are slow to reach on phones. */
@Composable
fun SymbolBar(editor: CodeEditor, canUndo: Boolean, canRedo: Boolean, lineActions: CodeLanguage?) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ToolButton(AshIcons.Undo, "Undo", canUndo) { editor.undo() }
        ToolButton(AshIcons.Redo, "Redo", canRedo) { editor.redo() }
        Row(Modifier.weight(1f).horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Key("Tab") { editor.indentOrCommitTab() }
            if (lineActions != null) {
                Key("//") { LineActions.toggleComment(editor, lineActions) }
                Key("Line ↑") { LineActions.move(editor, -1) }
                Key("Line ↓") { LineActions.move(editor, 1) }
            }
            Key("←") { editor.moveSelection(SelectionMovement.LEFT) }
            Key("→") { editor.moveSelection(SelectionMovement.RIGHT) }
            Key("↑") { editor.moveSelection(SelectionMovement.UP) }
            Key("↓") { editor.moveSelection(SelectionMovement.DOWN) }
            SYMBOLS.forEach { symbol -> Key(symbol) { editor.commitText(symbol, false, true) } }
        }
    }
}

@Composable
private fun Key(label: String, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val corner by animateDpAsState(if (pressed) 20.dp else 10.dp, MaterialTheme.motionScheme.fastSpatialSpec(), label = "keyShape")
    Box(
        Modifier.clip(RoundedCornerShape(corner))
            .background(MaterialTheme.colorScheme.surfaceContainerHighest)
            .clickable(interactionSource = interaction, indication = ripple(), onClick = onClick)
            .defaultMinSize(minWidth = 40.dp, minHeight = 44.dp).padding(horizontal = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, style = MaterialTheme.typography.titleMedium)
    }
}

/** Find and replace panel backed by Sora's searcher. */
@Composable
fun FindBar(editor: CodeEditor, onClose: () -> Unit) {
    var query by remember { mutableStateOf("") }
    var replacement by remember { mutableStateOf("") }
    var regex by remember { mutableStateOf(false) }
    var matchCase by remember { mutableStateOf(false) }

    fun search() {
        if (query.isEmpty()) {
            editor.searcher.stopSearch()
        } else {
            // An incomplete regular expression is expected while typing.
            runCatching { editor.searcher.search(query, EditorSearcher.SearchOptions(!matchCase, regex)) }
        }
    }

    // Results arrive asynchronously, so navigation is only valid once a match is found.
    fun withResults(action: EditorSearcher.() -> Unit) {
        if (editor.searcher.hasQuery()) runCatching { editor.searcher.action() }
    }

    DisposableEffect(editor) { onDispose { editor.searcher.stopSearch() } }

    Surface(
        Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
        RoundedCornerShape(28.dp),
        MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Column(Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                PillField(query, { query = it; search() }, "Find", Modifier.weight(1f))
                ToolButton(AshIcons.Up, "Previous match") { withResults { gotoPrevious() } }
                ToolButton(AshIcons.Down, "Next match") { withResults { gotoNext() } }
                ToolButton(AshIcons.Close, "Close search", onClick = onClose)
            }
            PillField(replacement, { replacement = it }, "Replace with", Modifier.fillMaxWidth())
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(matchCase, { matchCase = !matchCase; search() }, { Text("Match case") })
                FilterChip(regex, { regex = !regex; search() }, { Text("Regex") })
                TextButton(onClick = { withResults { replaceCurrentMatch(replacement) } }) { Text("Replace") }
                TextButton(onClick = { withResults { replaceAll(replacement) } }) { Text("Replace all") }
            }
        }
    }
}

/** One line summary of the cursor position and language. */
fun documentStatus(editor: CodeEditor, document: OpenDocument): String {
    val cursor = editor.cursor
    return "${document.language.label} · Ln ${cursor.leftLine + 1}, Col ${cursor.leftColumn + 1}"
}
