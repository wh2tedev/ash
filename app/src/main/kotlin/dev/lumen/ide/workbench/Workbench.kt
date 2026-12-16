package dev.lumen.ide.workbench

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Surface
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.activity.compose.BackHandler
import dev.lumen.core.designsystem.ChoiceGroup
import dev.lumen.core.settings.EditorSettings
import dev.lumen.core.settings.GitIdentity
import dev.lumen.feature.scm.ScmPanel
import dev.lumen.feature.scm.ScmViewModel
import java.io.File
import dev.lumen.feature.editor.EditorViewModel
import dev.lumen.feature.editor.rememberCodeEditor
import dev.lumen.feature.explorer.ExplorerViewModel
import dev.lumen.feature.explorer.FileExplorer
import kotlinx.coroutines.launch

private enum class SidePanel(val label: String) { FILES("Files"), GIT("Git") }

/** Project explorer beside (tablets) or behind (phones) the editor. */
@Composable
fun Workbench(
    explorer: ExplorerViewModel,
    editors: EditorViewModel,
    settings: EditorSettings,
    darkTheme: Boolean,
    git: GitIdentity,
    onGitIdentity: (GitIdentity) -> Unit,
    onSettings: () -> Unit,
) {
    val editor = rememberCodeEditor()
    val scm: ScmViewModel = viewModel()
    var panel by remember { mutableStateOf(SidePanel.FILES) }
    val changes = scm.status?.let { it.staged.size + it.unstaged.size + it.conflicts.size } ?: 0

    LaunchedEffect(explorer.workspace?.root) { explorer.workspace?.root?.let(scm::open) }
    LaunchedEffect(editors.saveTick) { scm.refresh() }
    var closingProject by remember { mutableStateOf(false) }

    fun closeProject() {
        editors.closeAll()
        explorer.close()
    }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val wide = maxWidth >= 840.dp
        val drawer = rememberDrawerState(DrawerValue.Closed)
        val scope = rememberCoroutineScope()
        fun openDrawer() {
            scope.launch { drawer.open() }
        }
        val openFile: (File) -> Unit = { editors.open(it); scope.launch { drawer.close() } }
        val tree: @Composable () -> Unit = {
            Column(Modifier.fillMaxSize()) {
                if (scm.supported) {
                    Box(Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp)) {
                        ChoiceGroup(
                            SidePanel.entries,
                            panel,
                            { if (it == SidePanel.GIT && changes > 0) "Git · $changes" else it.label },
                        ) { panel = it }
                    }
                }
                if (panel == SidePanel.GIT && scm.supported) {
                    ScmPanel(scm, git, onGitIdentity, openFile, Modifier.weight(1f))
                } else {
                    FileExplorer(
                        viewModel = explorer,
                        activeFile = editors.active?.file,
                        onOpenFile = openFile,
                        onFileMoved = editors::onMoved,
                        onFileDeleted = editors::onDeleted,
                        onCloseProject = {
                            if (editors.documents.any { it.isDirty }) closingProject = true else closeProject()
                        },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
        val pane: @Composable (Modifier) -> Unit = { modifier ->
            EditorPane(
                editors, explorer, editor, settings, darkTheme,
                onToggleExplorer = if (wide) null else ::openDrawer,
                onSettings = onSettings,
                gutterBase = scm::baseText,
                gutterKey = scm.version,
                modifier = modifier,
            )
        }
        if (wide) {
            Row(Modifier.fillMaxSize()) {
                Surface(
                    Modifier.width(320.dp).padding(8.dp),
                    RoundedCornerShape(28.dp),
                    MaterialTheme.colorScheme.surfaceContainerLow,
                ) { tree() }
                pane(Modifier.weight(1f))
            }
        } else {
            BackHandler(enabled = drawer.isOpen) { scope.launch { drawer.close() } }
            ModalNavigationDrawer(
                drawerState = drawer,
                // Edge swipes would fight with horizontal scrolling in the editor.
                gesturesEnabled = drawer.isOpen,
                drawerContent = { ModalDrawerSheet(Modifier.width(330.dp)) { tree() } },
            ) { pane(Modifier.fillMaxSize()) }
        }
    }

    if (closingProject) {
        Confirm("Unsaved changes", "Closing the project discards them.", "Discard", { closingProject = false }) {
            closingProject = false
            closeProject()
        }
    }
}
