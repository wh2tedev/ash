package dev.lumen.feature.editor

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import dev.lumen.core.designsystem.LumenIcons
import dev.lumen.core.designsystem.ToolButton
import io.github.rosemoe.sora.widget.CodeEditor
import io.github.rosemoe.sora.widget.EditorSearcher
import io.github.rosemoe.sora.widget.SelectionMovement

@Composable
fun EditorTabs(viewModel: EditorViewModel, onClose: (OpenDocument) -> Unit) {
    val colors = MaterialTheme.colorScheme
    LazyRow(
        Modifier.fillMaxWidth().background(colors.surfaceContainerLow).padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        items(viewModel.documents, key = { System.identityHashCode(it) }) { document ->
            val selected = document == viewModel.active
            Row(
                Modifier
                    .clip(RoundedCornerShape(if (selected) 18.dp else 10.dp))
                    .background(if (selected) colors.secondaryContainer else Color.Transparent)
                    .clickable { viewModel.active = document }
                    .height(36.dp)
                    .padding(start = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    (if (document.isDirty) "● " else "") + document.file.name,
                    style = MaterialTheme.typography.labelLarge,
                )
                Box(Modifier.clickable { onClose(document) }.size(36.dp), contentAlignment = Alignment.Center) {
                    Icon(LumenIcons.Close, "Close ${document.file.name}", Modifier.size(14.dp))
                }
            }
        }
    }
}

private val SYMBOLS = listOf("{", "}", "(", ")", "=", ".", ",", "\"", ":", "[", "]", "<", ">", "-", "+", "*", "/", "!", "?", "&", "|", "_", "@", "$", ";")

/** Accessory row above the keyboard with keys that are slow to reach on phones. */
@Composable
fun SymbolBar(editor: CodeEditor) {
    Row(
        Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceContainer)
            .horizontalScroll(rememberScrollState()).padding(horizontal = 4.dp),
    ) {
        Key("Tab") { editor.indentOrCommitTab() }
        Key("←") { editor.moveSelection(SelectionMovement.LEFT) }
        Key("→") { editor.moveSelection(SelectionMovement.RIGHT) }
        Key("↑") { editor.moveSelection(SelectionMovement.UP) }
        Key("↓") { editor.moveSelection(SelectionMovement.DOWN) }
        SYMBOLS.forEach { symbol -> Key(symbol) { editor.commitText(symbol, false, true) } }
    }
}

@Composable
private fun Key(label: String, onClick: () -> Unit) {
    Box(
        Modifier.clip(RoundedCornerShape(10.dp)).clickable(onClick = onClick)
            .defaultMinSize(minWidth = 40.dp, minHeight = 44.dp).padding(horizontal = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, style = MaterialTheme.typography.titleSmall)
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

    Column(Modifier.background(MaterialTheme.colorScheme.surfaceContainer).padding(horizontal = 8.dp, vertical = 4.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(query, { query = it; search() }, Modifier.weight(1f), label = { Text("Find") }, singleLine = true)
            ToolButton(LumenIcons.Up, "Previous match") { withResults { gotoPrevious() } }
            ToolButton(LumenIcons.Down, "Next match") { withResults { gotoNext() } }
            ToolButton(LumenIcons.Close, "Close search", onClick = onClose)
        }
        OutlinedTextField(replacement, { replacement = it }, Modifier.fillMaxWidth(), label = { Text("Replace with") }, singleLine = true)
        Row {
            TextButton(onClick = { matchCase = !matchCase; search() }) { Text(if (matchCase) "✓ Match case" else "Match case") }
            TextButton(onClick = { regex = !regex; search() }) { Text(if (regex) "✓ Regex" else "Regex") }
            TextButton(onClick = { withResults { replaceCurrentMatch(replacement) } }) { Text("Replace") }
            TextButton(onClick = { withResults { replaceAll(replacement) } }) { Text("All") }
        }
    }
}

@Composable
fun StatusBar(viewModel: EditorViewModel, editor: CodeEditor, document: OpenDocument) {
    viewModel.editorTick // recompose on cursor movement
    val cursor = editor.cursor
    Row(
        Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceContainerLow)
            .padding(horizontal = 12.dp, vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        val style = MaterialTheme.typography.labelSmall
        Text("Ln ${cursor.leftLine + 1}, Col ${cursor.leftColumn + 1}", style = style)
        Text("${document.language.label} · UTF-8", style = style)
    }
}
