package dev.lumen.ide

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import dev.lumen.core.workspace.Workspace
import dev.lumen.feature.editor.EditorEngineKind
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.roundToInt

@Composable
fun SettingsSheet(
    preferences: PreferencesViewModel,
    onDismiss: () -> Unit,
    onEngineSwitch: (EditorEngineKind) -> Unit,
) {
    val context = LocalContext.current
    val version = remember { context.packageManager.getPackageInfo(context.packageName, 0).versionName }
    val settings = preferences.editor
    val update = preferences::updateEditor
    var engineConfirmation by remember { mutableStateOf<EditorEngineKind?>(null) }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text("Settings", style = MaterialTheme.typography.headlineSmall)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ThemeMode.entries.forEach { mode ->
                    FilterChip(
                        selected = preferences.theme == mode,
                        onClick = { preferences.updateTheme(mode) },
                        label = { Text(mode.name.lowercase().replaceFirstChar(Char::uppercase)) },
                    )
                }
            }
            Text("Editor engine")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(EditorEngineKind.CODE_MIRROR, EditorEngineKind.SORA).forEach { engine ->
                    FilterChip(
                        selected = settings.engine == engine,
                        onClick = { if (settings.engine != engine) engineConfirmation = engine },
                        label = { Text(if (engine == EditorEngineKind.CODE_MIRROR) "CodeMirror" else "Sora") },
                    )
                }
            }
            Text("Font size: ${settings.fontSize.roundToInt()} sp")
            Slider(settings.fontSize, { update(settings.copy(fontSize = it.roundToInt().toFloat())) }, valueRange = 10f..24f)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Tab width")
                listOf(2, 4, 8).forEach { width ->
                    FilterChip(settings.tabWidth == width, { update(settings.copy(tabWidth = width)) }, { Text("$width") })
                }
            }
            Toggle("Word wrap", settings.wordWrap) { update(settings.copy(wordWrap = it)) }
            Toggle("Line numbers", settings.lineNumbers) { update(settings.copy(lineNumbers = it)) }
            if (settings.engine == EditorEngineKind.CODE_MIRROR) {
                Text("Sticky scroll is unavailable with CodeMirror.", style = MaterialTheme.typography.bodySmall)
            } else {
                Toggle("Sticky scroll", settings.stickyScroll) { update(settings.copy(stickyScroll = it)) }
            }
            Toggle("Auto save when leaving the app", settings.autoSave) { update(settings.copy(autoSave = it)) }
            Text("Lumen $version", style = MaterialTheme.typography.labelMedium)
        }
    }

    engineConfirmation?.let { nextEngine ->
        AlertDialog(
            onDismissRequest = { engineConfirmation = null },
            title = { Text("Switch editor engine?") },
            text = { Text("Open text and modified status will be kept. The undo history for the previous engine will be reset.") },
            confirmButton = {
                TextButton(onClick = {
                    onEngineSwitch(nextEngine)
                    engineConfirmation = null
                }) { Text("Switch") }
            },
            dismissButton = { TextButton(onClick = { engineConfirmation = null }) { Text("Cancel") } },
        )
    }
}

@Composable
private fun Toggle(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f))
        Switch(checked, onChange)
    }
}

/** "Go to file": filters every project file by name or relative path. */
@Composable
fun QuickOpen(workspace: Workspace, onDismiss: () -> Unit, onOpen: (File) -> Unit) {
    var query by remember { mutableStateOf("") }
    val files by produceState(emptyList<File>(), workspace) {
        value = withContext(Dispatchers.IO) { workspace.allFiles() }
    }
    val matches = remember(files, query) {
        files.asSequence()
            .filter { it.relativeTo(workspace.root).path.contains(query, ignoreCase = true) }
            .sortedBy { !it.name.startsWith(query, ignoreCase = true) }
            .take(60)
            .toList()
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } },
        title = { OutlinedTextField(query, { query = it }, label = { Text("Go to file") }, singleLine = true) },
        text = {
            LazyColumn(Modifier.heightIn(max = 360.dp)) {
                items(matches, key = { it.path }) { file ->
                    Column(Modifier.fillMaxWidth().clickable { onOpen(file) }.padding(vertical = 8.dp)) {
                        Text(file.name)
                        Text(file.relativeTo(workspace.root).path, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        },
    )
}
