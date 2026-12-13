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
import androidx.compose.runtime.collectAsState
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
fun SymbolBar(engine: EditorEngine) {
    Row(
        Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceContainer)
            .horizontalScroll(rememberScrollState()).padding(horizontal = 4.dp),
    ) {
        Key("Tab") { engine.indent() }
        Key("←") { engine.move("ArrowLeft") }
        Key("→") { engine.move("ArrowRight") }
        Key("↑") { engine.move("ArrowUp") }
        Key("↓") { engine.move("ArrowDown") }
        SYMBOLS.forEach { symbol -> Key(symbol) { engine.insert(symbol) } }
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

@Composable
fun FindBar(engine: EditorEngine, onClose: () -> Unit) {
    var query by remember { mutableStateOf("") }
    var replacement by remember { mutableStateOf("") }
    var regex by remember { mutableStateOf(false) }
    var matchCase by remember { mutableStateOf(false) }

    fun search() = engine.search(EditorSearch(query, replacement, regex, matchCase))

    DisposableEffect(engine) { onDispose { engine.search(EditorSearch("", "", regex, matchCase)) } }

    Column(Modifier.background(MaterialTheme.colorScheme.surfaceContainer).padding(horizontal = 8.dp, vertical = 4.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(query, { query = it; search() }, Modifier.weight(1f), label = { Text("Find") }, singleLine = true)
            ToolButton(LumenIcons.Up, "Previous match") { engine.findPrevious() }
            ToolButton(LumenIcons.Down, "Next match") { engine.findNext() }
            ToolButton(LumenIcons.Close, "Close search", onClick = onClose)
        }
        OutlinedTextField(replacement, { replacement = it; search() }, Modifier.fillMaxWidth(), label = { Text("Replace with") }, singleLine = true)
        Row {
            TextButton(onClick = { matchCase = !matchCase; search() }) { Text(if (matchCase) "✓ Match case" else "Match case") }
            TextButton(onClick = { regex = !regex; search() }) { Text(if (regex) "✓ Regex" else "Regex") }
            TextButton(onClick = engine::replaceCurrent) { Text("Replace") }
            TextButton(onClick = engine::replaceAll) { Text("All") }
        }
    }
}

@Composable
fun StatusBar(engine: EditorEngine, document: OpenDocument) {
    val state by engine.state.collectAsState()
    Row(
        Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceContainerLow)
            .padding(horizontal = 12.dp, vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        val style = MaterialTheme.typography.labelSmall
        Text("Ln ${state.line + 1}, Col ${state.column + 1}", style = style)
        Text("${document.language.label} · UTF-8", style = style)
    }
}
