package dev.lumen.feature.explorer

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.lumen.core.designsystem.LumenIcons
import dev.lumen.core.designsystem.NameDialog
import dev.lumen.core.designsystem.ToolButton
import dev.lumen.core.workspace.TreeRow
import java.io.File

private sealed interface Prompt {
    data class NewFile(val parent: File) : Prompt
    data class NewFolder(val parent: File) : Prompt
    data class Rename(val file: File) : Prompt
    data class Delete(val file: File) : Prompt
}

/** Project tree with a toolbar and long-press context actions. */
@Composable
fun FileExplorer(
    viewModel: ExplorerViewModel,
    activeFile: File?,
    onOpenFile: (File) -> Unit,
    onFileMoved: (old: File, new: File) -> Unit,
    onFileDeleted: (File) -> Unit,
    onCloseProject: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val workspace = viewModel.workspace ?: return
    var prompt by remember { mutableStateOf<Prompt?>(null) }

    Column(modifier.fillMaxSize()) {
        Row(Modifier.padding(start = 16.dp, end = 4.dp, top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(
                workspace.name,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            ToolButton(LumenIcons.Close, "Close project", onClick = onCloseProject)
        }
        Row(Modifier.padding(horizontal = 4.dp)) {
            ToolButton(LumenIcons.File, "New file") { prompt = Prompt.NewFile(workspace.root) }
            ToolButton(LumenIcons.Folder, "New folder") { prompt = Prompt.NewFolder(workspace.root) }
            ToolButton(LumenIcons.Refresh, "Refresh", onClick = viewModel::refresh)
            ToolButton(LumenIcons.Collapse, "Collapse all", onClick = viewModel::collapseAll)
            TextButton(onClick = viewModel::toggleHidden) {
                Text(if (viewModel.showHidden) "Hide dotfiles" else "Dotfiles")
            }
        }
        LazyColumn(Modifier.weight(1f)) {
            items(viewModel.rows, key = { it.file.path }) { row ->
                TreeItem(
                    row = row,
                    selected = row.file == activeFile,
                    onClick = { if (row.isDirectory) viewModel.toggle(row) else onOpenFile(row.file) },
                    onPrompt = { prompt = it },
                )
            }
        }
        viewModel.error?.let { message ->
            TextButton(onClick = { viewModel.error = null }, Modifier.fillMaxWidth()) {
                Text(message, color = MaterialTheme.colorScheme.error)
            }
        }
    }

    val dismiss = { prompt = null }
    when (val current = prompt) {
        is Prompt.NewFile -> NameDialog("New file", onDismiss = dismiss) { name ->
            dismiss()
            viewModel.reveal(current.parent)
            viewModel.perform({ createFile(current.parent, name) }, onOpenFile)
        }
        is Prompt.NewFolder -> NameDialog("New folder", onDismiss = dismiss) { name ->
            dismiss()
            viewModel.reveal(current.parent)
            viewModel.perform({ createDirectory(current.parent, name) })
        }
        is Prompt.Rename -> NameDialog("Rename", current.file.name, onDismiss = dismiss) { name ->
            dismiss()
            viewModel.perform({ rename(current.file, name) }) { onFileMoved(current.file, it) }
        }
        is Prompt.Delete -> AlertDialog(
            onDismissRequest = dismiss,
            title = { Text("Delete ${current.file.name}?") },
            text = { Text("This permanently removes it from storage.") },
            confirmButton = {
                TextButton(onClick = {
                    dismiss()
                    viewModel.perform({ delete(current.file) }) { onFileDeleted(current.file) }
                }) { Text("Delete", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = dismiss) { Text("Cancel") } },
        )
        null -> Unit
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun TreeItem(row: TreeRow, selected: Boolean, onClick: () -> Unit, onPrompt: (Prompt) -> Unit) {
    var menu by remember { mutableStateOf(false) }
    val clipboard = LocalClipboardManager.current
    val colors = MaterialTheme.colorScheme

    Box {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(if (selected) colors.secondaryContainer else Color.Transparent)
                .combinedClickable(onClick = onClick, onLongClick = { menu = true })
                .height(40.dp)
                .padding(start = 6.dp + 14.dp * row.depth, end = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (row.isDirectory) {
                val chevron = if (row.isExpanded) LumenIcons.ChevronDown else LumenIcons.ChevronRight
                Icon(chevron, null, Modifier.size(16.dp), colors.onSurfaceVariant)
            } else {
                Spacer(Modifier.width(16.dp))
            }
            Spacer(Modifier.width(6.dp))
            Icon(
                if (row.isDirectory) LumenIcons.Folder else LumenIcons.File,
                null,
                Modifier.size(18.dp),
                if (row.isDirectory) colors.primary else fileTint(row.file.extension),
            )
            Spacer(Modifier.width(8.dp))
            Text(row.label, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodyMedium)
        }
        DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
            fun choose(action: () -> Unit) {
                menu = false
                action()
            }
            if (row.isDirectory) {
                DropdownMenuItem({ Text("New file") }, { choose { onPrompt(Prompt.NewFile(row.file)) } })
                DropdownMenuItem({ Text("New folder") }, { choose { onPrompt(Prompt.NewFolder(row.file)) } })
            }
            DropdownMenuItem({ Text("Rename") }, { choose { onPrompt(Prompt.Rename(row.file)) } })
            DropdownMenuItem({ Text("Copy path") }, { choose { clipboard.setText(AnnotatedString(row.file.path)) } })
            DropdownMenuItem({ Text("Delete") }, { choose { onPrompt(Prompt.Delete(row.file)) } })
        }
    }
}

private fun fileTint(extension: String): Color = when (extension.lowercase()) {
    "kt", "kts" -> Color(0xFFA98BFF)
    "java" -> Color(0xFFE8925A)
    "xml", "html" -> Color(0xFF6FBF73)
    "js", "json" -> Color(0xFFD9B44A)
    "py", "md" -> Color(0xFF5AA9E6)
    else -> Color(0xFF9A99A5)
}
