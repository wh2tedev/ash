package dev.lumen.ide.workbench

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalFloatingToolbar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.lumen.core.designsystem.LumenIcons
import dev.lumen.core.designsystem.ShapedIcon
import dev.lumen.core.designsystem.TonalToolButton
import dev.lumen.core.designsystem.ToolButton
import dev.lumen.core.settings.EditorSettings
import dev.lumen.feature.editor.CodeEditorView
import dev.lumen.feature.editor.EditorTabs
import dev.lumen.feature.editor.EditorViewModel
import dev.lumen.feature.editor.FindBar
import dev.lumen.feature.editor.OpenDocument
import dev.lumen.feature.editor.SymbolBar
import dev.lumen.feature.editor.documentStatus
import dev.lumen.feature.explorer.ExplorerViewModel
import io.github.rosemoe.sora.widget.CodeEditor

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun EditorPane(
    editors: EditorViewModel,
    explorer: ExplorerViewModel,
    editor: CodeEditor,
    settings: EditorSettings,
    darkTheme: Boolean,
    onToggleExplorer: (() -> Unit)?,
    onSettings: () -> Unit,
    modifier: Modifier,
) {
    var menu by remember { mutableStateOf(false) }
    var finding by remember { mutableStateOf(false) }
    var palette by remember { mutableStateOf(false) }
    var closing by remember { mutableStateOf<OpenDocument?>(null) }
    val document = editors.active
    val typing = WindowInsets.isImeVisible
    editors.editorTick // recompose so status and undo availability stay current
    val canUndo = document != null && editor.canUndo()
    val canRedo = document != null && editor.canRedo()

    fun close(target: OpenDocument) {
        if (target.isDirty) closing = target else editors.close(target)
    }

    BackHandler(enabled = finding) { finding = false }

    Surface(modifier, color = MaterialTheme.colorScheme.surfaceContainer) {
        Column {
            Row(Modifier.fillMaxWidth().padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                if (onToggleExplorer != null) TonalToolButton(LumenIcons.Menu, "Project files", onClick = onToggleExplorer)
                Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                    Text(
                        document?.file?.name ?: explorer.workspace?.name.orEmpty(),
                        style = MaterialTheme.typography.titleMediumEmphasized,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        document?.let { documentStatus(editor, it) } ?: "Lumen",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                }
                ToolButton(LumenIcons.Search, "Search files and commands") { palette = true }
                TonalToolButton(LumenIcons.Save, "Save", document?.isDirty == true) { document?.let { editors.save(it) } }
                Box {
                    ToolButton(LumenIcons.More, "More") { menu = true }
                    DropdownMenu(expanded = menu, onDismissRequest = { menu = false }, shape = MaterialTheme.shapes.large) {
                        fun choose(action: () -> Unit) {
                            menu = false
                            action()
                        }
                        DropdownMenuItem({ Text("Find and replace") }, { choose { finding = true } }, enabled = document != null)
                        DropdownMenuItem({ Text("Save all") }, { choose { editors.saveAll() } })
                        DropdownMenuItem({ Text("Close file") }, { choose { document?.let(::close) } }, enabled = document != null)
                        DropdownMenuItem({ Text("Settings") }, { choose(onSettings) })
                    }
                }
            }
            if (editors.documents.isNotEmpty()) EditorTabs(editors, ::close)

            Surface(
                Modifier.weight(1f).fillMaxWidth(),
                RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
                MaterialTheme.colorScheme.surface,
            ) {
                if (document == null) {
                    Column(
                        Modifier.padding(24.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        ShapedIcon(LumenIcons.File)
                        Text("No file open", style = MaterialTheme.typography.headlineSmallEmphasized)
                        Button(onClick = { palette = true }, shapes = ButtonDefaults.shapes()) { Text("Search files") }
                    }
                } else {
                    Column(Modifier.padding(top = 8.dp)) {
                        if (finding) FindBar(editor) { finding = false }
                        CodeEditorView(editors, editor, document, settings, darkTheme, Modifier.weight(1f).fillMaxWidth())
                        if (typing) {
                            SymbolBar(editor, canUndo, canRedo)
                        } else {
                            HorizontalFloatingToolbar(
                                expanded = true,
                                modifier = Modifier.align(Alignment.CenterHorizontally).padding(8.dp),
                            ) {
                                ToolButton(LumenIcons.Undo, "Undo", canUndo) { editor.undo() }
                                ToolButton(LumenIcons.Redo, "Redo", canRedo) { editor.redo() }
                                ToolButton(LumenIcons.Search, "Find and replace") { finding = !finding }
                                ToolButton(LumenIcons.Command, "Commands") { palette = true }
                            }
                        }
                    }
                }
            }
        }
    }

    val workspace = explorer.workspace
    if (palette && workspace != null) {
        val commands = buildList {
            if (document != null) {
                add(PaletteCommand("Find and replace", LumenIcons.Search) { finding = true })
                add(PaletteCommand("Close file", LumenIcons.Close) { close(document) })
            }
            add(PaletteCommand("Save all", LumenIcons.Save) { editors.saveAll() })
            add(PaletteCommand("Settings", LumenIcons.Settings, onSettings))
        }
        CommandPalette(workspace, commands, onDismiss = { palette = false }, onOpenFile = editors::open)
    }
    closing?.let { target ->
        Confirm("Close ${target.file.name}?", "Unsaved changes will be lost.", "Discard", { closing = null }) {
            closing = null
            editors.close(target)
        }
    }
}

@Composable
internal fun Confirm(title: String, body: String, action: String, onDismiss: () -> Unit, onConfirm: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text(body) },
        confirmButton = { TextButton(onClick = onConfirm) { Text(action) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
