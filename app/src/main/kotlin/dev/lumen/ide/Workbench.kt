package dev.lumen.ide

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.viewmodel.compose.viewModel
import dev.lumen.core.designsystem.LumenIcons
import dev.lumen.core.designsystem.ToolButton
import dev.lumen.feature.editor.CodeMirrorEngine
import dev.lumen.feature.editor.EditorEngine
import dev.lumen.feature.editor.EditorEngineKind
import dev.lumen.feature.editor.SoraEngine
import dev.lumen.feature.editor.EditorTabs
import dev.lumen.feature.editor.EditorViewModel
import dev.lumen.feature.editor.FindBar
import dev.lumen.feature.editor.OpenDocument
import dev.lumen.feature.editor.StatusBar
import dev.lumen.feature.editor.SymbolBar
import dev.lumen.feature.editor.rememberCodeEditor
import dev.lumen.feature.explorer.ExplorerViewModel
import dev.lumen.feature.explorer.FileExplorer
import kotlinx.coroutines.launch
import java.io.File

/** Top-level layout: project explorer beside (tablets) or behind (phones) the editor. */
@Composable
fun Workbench(preferences: PreferencesViewModel, darkTheme: Boolean) {
    val explorer: ExplorerViewModel = viewModel()
    val editors: EditorViewModel = viewModel()
    val context = LocalContext.current
    val workbenchScope = rememberCoroutineScope()
    val sora = rememberCodeEditor()
    val soraEngine = remember(sora) { SoraEngine(sora) }
    val codeMirror = remember(context) { CodeMirrorEngine(context) }
    val engine: EditorEngine = if (preferences.editor.engine == EditorEngineKind.CODE_MIRROR) codeMirror else soraEngine
    SideEffect { editors.textProvider = engine::text }
    var picking by remember { mutableStateOf(false) }
    var settings by remember { mutableStateOf(false) }
    var closingProject by remember { mutableStateOf(false) }

    fun openProject(root: File) {
        if (!root.isDirectory) {
            editors.message = "Folder no longer exists: ${root.path}"
            return
        }
        explorer.open(root)
        preferences.remember(root)
    }

    fun closeProject() {
        editors.documents.toList().forEach { codeMirror.close(it); soraEngine.close(it) }
        codeMirror.closeAll()
        editors.closeAll()
        explorer.close()
    }

    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { if (preferences.editor.autoSave) editors.saveAll() }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { explorer.refresh() }

    when {
        picking -> FolderPicker(onDismiss = { picking = false }) { picking = false; openProject(it) }
        explorer.workspace == null -> WelcomeScreen(
            recent = preferences.recentProjects,
            onOpen = ::openProject,
            onBrowse = { picking = true },
            onSettings = { settings = true },
        )
        else -> BoxWithConstraints(Modifier.fillMaxSize()) {
            val wide = maxWidth >= 840.dp
            val drawer = rememberDrawerState(DrawerValue.Closed)
            val scope = rememberCoroutineScope()
            val tree: @Composable () -> Unit = {
                FileExplorer(
                    viewModel = explorer,
                    activeFile = editors.active?.file,
                    onOpenFile = { editors.open(it); scope.launch { drawer.close() } },
                    onFileMoved = editors::onMoved,
                    onFileDeleted = { file ->
                        editors.documents.filter { it.file.toPath().startsWith(file.toPath()) }.forEach { codeMirror.close(it); soraEngine.close(it) }
                        editors.onDeleted(file)
                    },
                    onCloseProject = {
                        if (editors.documents.any { it.isDirty }) closingProject = true else closeProject()
                    },
                )
            }
            fun openDrawer() {
                scope.launch { drawer.open() }
            }
            val pane: @Composable (Modifier) -> Unit = { modifier ->
                EditorScreen(
                    editors, explorer, engine, preferences, darkTheme,
                    onCloseDocument = { document ->
                        codeMirror.close(document)
                        soraEngine.close(document)
                        editors.close(document)
                    },
                    onToggleExplorer = if (wide) null else ::openDrawer,
                    onSettings = { settings = true },
                    modifier = modifier,
                )
            }
            if (wide) {
                Row(Modifier.fillMaxSize()) {
                    Box(Modifier.width(300.dp)) { tree() }
                    VerticalDivider()
                    pane(Modifier.weight(1f))
                }
            } else {
                BackHandler(enabled = drawer.isOpen) { scope.launch { drawer.close() } }
                ModalNavigationDrawer(
                    drawerState = drawer,
                    // Edge swipes would fight with horizontal scrolling in the editor.
                    gesturesEnabled = drawer.isOpen,
                    drawerContent = { ModalDrawerSheet(Modifier.width(320.dp)) { tree() } },
                ) { pane(Modifier.fillMaxSize()) }
            }
        }
    }

    if (settings) SettingsSheet(
        preferences = preferences,
        onDismiss = { settings = false },
        onEngineSwitch = { next ->
            workbenchScope.launch {
                editors.active?.let { document -> editors.synchronizeText(document, engine.text(document), engine.kind) }
                preferences.updateEditor(preferences.editor.copy(engine = next))
            }
        },
    )

    if (closingProject) {
        Confirm(
            title = "Unsaved changes",
            body = "Closing the project discards them.",
            action = "Discard",
            onDismiss = { closingProject = false },
        ) { closingProject = false; closeProject() }
    }
    editors.conflict?.let { document ->
        AlertDialog(
            onDismissRequest = { editors.conflict = null },
            title = { Text("File changed on disk") },
            text = { Text("${document.file.name} was modified outside Lumen.") },
            confirmButton = {
                TextButton(onClick = { editors.conflict = null; editors.save(document, overwrite = true) }) { Text("Overwrite") }
            },
            dismissButton = {
                TextButton(onClick = {
                    editors.conflict = null
                    codeMirror.close(document)
                    soraEngine.close(document)
                    editors.reload(document)
                }) { Text("Reload from disk") }
            },
        )
    }
    editors.message?.let { message ->
        AlertDialog(
            onDismissRequest = { editors.message = null },
            text = { Text(message) },
            confirmButton = { TextButton(onClick = { editors.message = null }) { Text("OK") } },
        )
    }
}

@Composable
private fun EditorScreen(
    editors: EditorViewModel,
    explorer: ExplorerViewModel,
    engine: EditorEngine,
    preferences: PreferencesViewModel,
    darkTheme: Boolean,
    onCloseDocument: (OpenDocument) -> Unit,
    onToggleExplorer: (() -> Unit)?,
    onSettings: () -> Unit,
    modifier: Modifier,
) {
    var menu by remember { mutableStateOf(false) }
    var finding by remember { mutableStateOf(false) }
    var quickOpen by remember { mutableStateOf(false) }
    var closing by remember { mutableStateOf<OpenDocument?>(null) }
    val document = editors.active
    val engineState by engine.state.collectAsState()
    editors.editorTick

    BackHandler(enabled = finding) { finding = false }

    Column(modifier) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            if (onToggleExplorer != null) ToolButton(LumenIcons.Menu, "Project files", onClick = onToggleExplorer)
            Text(
                document?.file?.name ?: explorer.workspace?.name.orEmpty(),
                Modifier.weight(1f).padding(start = 8.dp),
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            ToolButton(LumenIcons.Undo, "Undo", document != null && engineState.canUndo) { engine.undo() }
            ToolButton(LumenIcons.Redo, "Redo", document != null && engineState.canRedo) { engine.redo() }
            ToolButton(LumenIcons.Save, "Save", document?.isDirty == true) { document?.let { editors.save(it) } }
            Box {
                ToolButton(LumenIcons.More, "More") { menu = true }
                DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                    fun choose(action: () -> Unit) {
                        menu = false
                        action()
                    }
                    DropdownMenuItem({ Text("Go to file") }, { choose { quickOpen = true } })
                    DropdownMenuItem({ Text("Find and replace") }, { choose { finding = true } }, enabled = document != null)
                    DropdownMenuItem({ Text("Save all") }, { choose { editors.saveAll() } })
                    DropdownMenuItem({ Text("Settings") }, { choose(onSettings) })
                }
            }
        }
        if (editors.documents.isNotEmpty()) {
            EditorTabs(editors) { if (it.isDirty) closing = it else onCloseDocument(it) }
        }
        if (document == null) {
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("No file open", style = MaterialTheme.typography.titleLarge)
                    TextButton(onClick = { quickOpen = true }) { Text("Go to file") }
                }
            }
        } else {
            if (finding) FindBar(engine) { finding = false }
            engine.Surface(editors, document, preferences.editor, darkTheme, Modifier.weight(1f).fillMaxWidth())
            SymbolBar(engine)
            StatusBar(engine, document)
        }
    }

    val workspace = explorer.workspace
    if (quickOpen && workspace != null) {
        QuickOpen(workspace, onDismiss = { quickOpen = false }) { quickOpen = false; editors.open(it) }
    }
    closing?.let { target ->
        Confirm("Close ${target.file.name}?", "Unsaved changes will be lost.", "Discard", { closing = null }) {
            closing = null
            onCloseDocument(target)
        }
    }
}

@Composable
private fun Confirm(title: String, body: String, action: String, onDismiss: () -> Unit, onConfirm: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text(body) },
        confirmButton = { TextButton(onClick = onConfirm) { Text(action) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
