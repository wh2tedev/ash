package dev.lumen.ide

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntOffset
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.viewmodel.compose.viewModel
import dev.lumen.core.settings.Session
import dev.lumen.core.settings.SessionFile
import dev.lumen.feature.editor.EditorViewModel
import dev.lumen.feature.explorer.ExplorerViewModel
import dev.lumen.feature.home.FolderPicker
import dev.lumen.feature.home.HomeScreen
import dev.lumen.feature.settings.SettingsScreen
import dev.lumen.ide.workbench.Workbench
import java.io.File

private enum class Destination { HOME, PICKER, WORKBENCH, SETTINGS }

/** Navigation between top-level screens and app-wide dialogs. */
@Composable
fun LumenApp(model: SettingsViewModel, darkTheme: Boolean) {
    val explorer: ExplorerViewModel = viewModel()
    val editors: EditorViewModel = viewModel()
    val context = LocalContext.current
    val version = remember { context.packageManager.getPackageInfo(context.packageName, 0).versionName.orEmpty() }
    var picking by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }

    fun openProject(root: File) {
        if (!root.isDirectory) {
            editors.message = "Folder no longer exists: ${root.path}"
            return
        }
        explorer.open(root)
        model.remember(root)
    }

    LaunchedEffect(Unit) {
        val session = model.takeSession() ?: return@LaunchedEffect
        val root = File(session.project)
        if (!root.isDirectory) return@LaunchedEffect
        explorer.open(root)
        editors.restore(
            session.files.map { Triple(File(it.path), it.line, it.column) },
            session.active?.let(::File),
        )
    }

    LifecycleEventEffect(Lifecycle.Event.ON_STOP) {
        if (model.settings.editor.autoSave) editors.saveAll()
        if (!editors.restoring) {
            val session = explorer.workspace?.let { workspace ->
                Session(
                    workspace.root.path,
                    editors.positions().map { (file, line, column) -> SessionFile(file.path, line, column) },
                    editors.active?.file?.path,
                )
            }
            model.saveSession(session)
        }
    }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { explorer.refresh() }

    val destination = when {
        showSettings -> Destination.SETTINGS
        picking -> Destination.PICKER
        explorer.workspace == null -> Destination.HOME
        else -> Destination.WORKBENCH
    }
    val motion = MaterialTheme.motionScheme.defaultSpatialSpec<IntOffset>()
    AnimatedContent(
        destination,
        // Shared axis: going deeper slides forward, going back slides the other way.
        transitionSpec = {
            val side = if (targetState.ordinal > initialState.ordinal) 1 else -1
            (slideInHorizontally(motion) { side * it / 5 } + fadeIn()) togetherWith
                (slideOutHorizontally(motion) { -side * it / 5 } + fadeOut())
        },
        label = "destination",
    ) { target ->
        when (target) {
            Destination.SETTINGS -> SettingsScreen(model.settings, version, model::update) { showSettings = false }
            Destination.PICKER -> FolderPicker(onDismiss = { picking = false }) { picking = false; openProject(it) }
            Destination.HOME -> HomeScreen(
                recent = model.settings.recentProjects,
                onOpen = ::openProject,
                onBrowse = { picking = true },
                onSettings = { showSettings = true },
            )
            Destination.WORKBENCH -> Workbench(
                explorer, editors, model.settings.editor, darkTheme,
                git = model.settings.git,
                onGitIdentity = { model.update(model.settings.copy(git = it)) },
            ) { showSettings = true }
        }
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
                TextButton(onClick = { editors.conflict = null; editors.reload(document) }) { Text("Reload from disk") }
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
