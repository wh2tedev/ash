// SPDX-License-Identifier: Apache-2.0
// Copyright 2026 wh2tedev

package dev.ash.ide.workbench

import androidx.compose.ui.platform.LocalContext
import dev.ash.ide.TerminalPanel
import androidx.compose.material3.FilledTonalButton
import dev.ash.ide.DebianEnvironment
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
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
import androidx.compose.ui.draw.scale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.ash.core.designsystem.AshIcons
import dev.ash.core.designsystem.ShapedIcon
import dev.ash.core.designsystem.TonalToolButton
import dev.ash.core.designsystem.ToolButton
import dev.ash.core.settings.EditorSettings
import dev.ash.feature.editor.CodeEditorView
import dev.ash.feature.editor.EditorTabs
import dev.ash.feature.editor.EditorViewModel
import dev.ash.feature.editor.FindBar
import dev.ash.feature.editor.LineActions
import dev.ash.feature.editor.OpenDocument
import dev.ash.feature.editor.SymbolBar
import dev.ash.feature.editor.documentStatus
import dev.ash.feature.explorer.ExplorerViewModel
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
    var terminal by remember { mutableStateOf(false) }
    val context = LocalContext.current.applicationContext
    val debian = remember { DebianEnvironment(context) }
    var closing by remember { mutableStateOf<OpenDocument?>(null) }
    val document = editors.active
    val typing = WindowInsets.isImeVisible
    val saveScale by animateFloatAsState(
        if (document?.isDirty == true) 1f else 0.9f,
        MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "save",
    )

    fun close(target: OpenDocument) {
        if (target.isDirty) closing = target else editors.close(target)
    }

    BackHandler(enabled = finding) { finding = false }

    Surface(modifier, color = MaterialTheme.colorScheme.surfaceContainer) {
        Column {
            Row(Modifier.fillMaxWidth().padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                if (onToggleExplorer != null) TonalToolButton(AshIcons.Menu, "Project files", onClick = onToggleExplorer)
                Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                    Text(
                        document?.file?.name ?: explorer.workspace?.name.orEmpty(),
                        style = MaterialTheme.typography.titleMediumEmphasized,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Status(editors, editor, document)
                }
                ToolButton(AshIcons.Search, "Search files and commands") { palette = true }
                Box(Modifier.scale(saveScale)) {
                    TonalToolButton(AshIcons.Save, "Save", document?.isDirty == true) { document?.let { editors.save(it) } }
                }
                Box {
                    ToolButton(AshIcons.More, "More") { menu = true }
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
                        ShapedIcon(AshIcons.File)
                        Text("No file open", style = MaterialTheme.typography.headlineSmallEmphasized)
                        Button(onClick = { palette = true }, shapes = ButtonDefaults.shapes()) { Text("Search files") }
                        if (debian.isInstalled) FilledTonalButton({ terminal = true }, shapes = ButtonDefaults.shapes()) { Text("Open terminal") }
                    }
                } else {
                    Column(Modifier.padding(top = 8.dp)) {
                        AnimatedVisibility(
                            finding,
                            enter = expandVertically() + fadeIn(),
                            exit = shrinkVertically() + fadeOut(),
                        ) { FindBar(editor) { finding = false } }
                        CodeEditorView(editors, editor, document, settings, darkTheme, Modifier.weight(1f).fillMaxWidth())
                        AnimatedContent(
                            typing,
                            Modifier.fillMaxWidth(),
                            transitionSpec = {
                                (slideInVertically { it / 2 } + fadeIn()) togetherWith fadeOut()
                            },
                            label = "accessory",
                        ) { keyboardOpen ->
                            if (terminal) {
                                Unit
                            } else if (keyboardOpen) {
                                History(editors, editor) { canUndo, canRedo -> SymbolBar(editor, canUndo, canRedo, document.language.takeIf { settings.lineActionKeys }) }
                            } else {
                                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                                    HorizontalFloatingToolbar(expanded = true, modifier = Modifier.padding(8.dp)) {
                                        History(editors, editor) { canUndo, canRedo ->
                                            ToolButton(AshIcons.Undo, "Undo", canUndo) { editor.undo() }
                                            ToolButton(AshIcons.Redo, "Redo", canRedo) { editor.redo() }
                                        }
                                        ToolButton(AshIcons.Replace, "Find and replace") { finding = !finding }
                                        ToolButton(AshIcons.Command, "Commands") { palette = true }
                                        ToolButton(AshIcons.Code, "Terminal") { if (debian.isInstalled) terminal = true else onSettings() }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            AnimatedVisibility(terminal, enter = expandVertically(), exit = shrinkVertically()) {
                TerminalPanel(debian, explorer.workspace?.root, Modifier.fillMaxWidth()) { terminal = false }
            }
        }
    }

    val workspace = explorer.workspace
    if (palette && workspace != null) {
        val commands = buildList {
            if (document != null) {
                add(PaletteCommand("Find and replace", AshIcons.Search) { finding = true })
                add(PaletteCommand("Toggle comment", AshIcons.Code) { LineActions.toggleComment(editor, document.language) })
                add(PaletteCommand("Move line up", AshIcons.Up) { LineActions.move(editor, -1) })
                add(PaletteCommand("Move line down", AshIcons.Down) { LineActions.move(editor, 1) })
                add(PaletteCommand("Close file", AshIcons.Close) { close(document) })
            }
            add(PaletteCommand("Terminal", AshIcons.Command) { if (debian.isInstalled) terminal = true else onSettings() })
            add(PaletteCommand("Save all", AshIcons.Save) { editors.saveAll() })
            add(PaletteCommand("Settings", AshIcons.Settings, onSettings))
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

// These two read editorTick on their own, so typing does not recompose the whole pane.
@Composable
private fun Status(editors: EditorViewModel, editor: CodeEditor, document: OpenDocument?) {
    editors.editorTick
    Text(
        document?.let { documentStatus(editor, it) } ?: "Ash",
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
    )
}

@Composable
private fun History(editors: EditorViewModel, editor: CodeEditor, content: @Composable (Boolean, Boolean) -> Unit) {
    editors.editorTick
    content(editor.canUndo(), editor.canRedo())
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
