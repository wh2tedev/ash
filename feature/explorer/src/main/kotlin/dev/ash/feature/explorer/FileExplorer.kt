// SPDX-License-Identifier: Apache-2.0
// Copyright 2026 wh2tedev

package dev.ash.feature.explorer

import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.ripple
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.ModalBottomSheet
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.ash.core.designsystem.FileBadge
import dev.ash.core.designsystem.GroupedItem
import dev.ash.core.designsystem.AshIcons
import dev.ash.core.designsystem.NameDialog
import dev.ash.core.designsystem.TonalToolButton
import dev.ash.core.designsystem.ToolButton
import dev.ash.core.workspace.TreeRow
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

    var actions by remember { mutableStateOf<TreeRow?>(null) }

    Column(modifier.fillMaxSize().padding(horizontal = 8.dp)) {
        Row(Modifier.padding(start = 12.dp, top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    workspace.name,
                    style = MaterialTheme.typography.titleLargeEmphasized,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text("Project", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
            }
            ToolButton(AshIcons.Close, "Close project", onClick = onCloseProject)
        }
        Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
            TonalToolButton(AshIcons.NewFile, "New file") { prompt = Prompt.NewFile(workspace.root) }
            TonalToolButton(AshIcons.NewFolder, "New folder") { prompt = Prompt.NewFolder(workspace.root) }
            TonalToolButton(AshIcons.Refresh, "Refresh", onClick = viewModel::refresh)
            TonalToolButton(AshIcons.Collapse, "Collapse all", onClick = viewModel::collapseAll)
            TonalToolButton(AshIcons.Eye, "Show or hide dotfiles", onClick = viewModel::toggleHidden)
        }
        Box(Modifier.weight(1f)) {
            LazyColumn(Modifier.fillMaxSize()) {
                items(viewModel.rows, key = { it.file.path }) { row ->
                    TreeItem(
                        modifier = Modifier.animateItem(),
                        row = row,
                        selected = row.file == activeFile,
                        onClick = { if (row.isDirectory) viewModel.toggle(row) else onOpenFile(row.file) },
                        onLongClick = { actions = row },
                    )
                }
            }
            if (viewModel.loading && viewModel.rows.isEmpty()) LoadingIndicator(Modifier.align(Alignment.Center))
        }
        viewModel.error?.let { message ->
            TextButton(onClick = { viewModel.error = null }, Modifier.fillMaxWidth()) {
                Text(message, color = MaterialTheme.colorScheme.error)
            }
        }
    }

    actions?.let { row ->
        ActionSheet(row, onDismiss = { actions = null }) { actions = null; prompt = it }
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
private fun TreeItem(modifier: Modifier, row: TreeRow, selected: Boolean, onClick: () -> Unit, onLongClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val guide = colors.outlineVariant

    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val turn by animateFloatAsState(if (row.isExpanded) 90f else 0f, MaterialTheme.motionScheme.defaultSpatialSpec(), label = "chevron")
    val corner by animateDpAsState(if (selected || pressed) 22.dp else 10.dp, MaterialTheme.motionScheme.fastSpatialSpec(), label = "rowShape")
    val fill by animateColorAsState(
        if (selected) colors.secondaryContainer else Color.Transparent,
        MaterialTheme.motionScheme.fastEffectsSpec(),
        label = "rowColor",
    )

    Row(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(corner))
            .background(fill)
            .combinedClickable(interaction, ripple(), onClick = onClick, onLongClick = onLongClick)
            .height(44.dp)
            .drawBehind {
                // Indent guides, one per ancestor.
                repeat(row.depth) { level ->
                    val x = (16.dp + 16.dp * level).toPx()
                    drawLine(guide, Offset(x, 0f), Offset(x, size.height), 1.dp.toPx())
                }
            }
            .padding(start = 8.dp + 16.dp * row.depth, end = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (row.isDirectory) {
            Icon(AshIcons.ChevronRight, null, Modifier.size(16.dp).rotate(turn), colors.onSurfaceVariant)
            Spacer(Modifier.width(6.dp))
            Icon(AshIcons.Folder, null, Modifier.size(20.dp), colors.primary)
        } else {
            Spacer(Modifier.width(22.dp))
            FileBadge(row.file.extension)
        }
        Spacer(Modifier.width(10.dp))
        Text(row.label, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodyLarge)
    }
}

/** Context actions as a bottom sheet: easier to reach than a popup menu on a phone. */
@Composable
private fun ActionSheet(row: TreeRow, onDismiss: () -> Unit, onPrompt: (Prompt) -> Unit) {
    val clipboard = LocalClipboardManager.current
    val actions = buildList<Triple<String, ImageVector, () -> Unit>> {
        if (row.isDirectory) {
            add(Triple("New file", AshIcons.File) { onPrompt(Prompt.NewFile(row.file)) })
            add(Triple("New folder", AshIcons.Folder) { onPrompt(Prompt.NewFolder(row.file)) })
        }
        add(Triple("Rename", AshIcons.Edit) { onPrompt(Prompt.Rename(row.file)) })
        add(Triple("Copy path", AshIcons.Copy) { clipboard.setText(AnnotatedString(row.file.path)); onDismiss() })
        add(Triple("Delete", AshIcons.Trash) { onPrompt(Prompt.Delete(row.file)) })
    }
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(Modifier.padding(start = 16.dp, end = 16.dp, bottom = 24.dp)) {
            Text(row.label, Modifier.padding(8.dp), style = MaterialTheme.typography.titleLargeEmphasized)
            actions.forEachIndexed { index, (title, icon, action) ->
                val tint = if (title == "Delete") MaterialTheme.colorScheme.error else Color.Unspecified
                GroupedItem(index, actions.size, title, onClick = action, titleColor = tint, leading = { Icon(icon, null, tint = if (tint == Color.Unspecified) LocalContentColor.current else tint) })
            }
        }
    }
}
