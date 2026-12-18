// SPDX-License-Identifier: Apache-2.0
// Copyright 2026 wh2tedev

package dev.ash.ide.workbench

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import dev.ash.core.designsystem.FileBadge
import dev.ash.core.designsystem.GroupedItem
import dev.ash.core.designsystem.PillField
import dev.ash.core.workspace.Workspace
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

class PaletteCommand(val title: String, val icon: ImageVector, val run: () -> Unit)

private class Result(val title: String, val detail: String?, val command: PaletteCommand?, val file: File?)

/** Search everything: commands and project files in one place, as in IntelliJ. */
@Composable
fun CommandPalette(
    workspace: Workspace,
    commands: List<PaletteCommand>,
    onDismiss: () -> Unit,
    onOpenFile: (File) -> Unit,
) {
    var query by remember { mutableStateOf("") }
    val files by produceState(emptyList<File>(), workspace) {
        value = withContext(Dispatchers.IO) { workspace.allFiles() }
    }
    val matchingCommands = commands.filter { it.title.contains(query, ignoreCase = true) }
        .map { Result(it.title, "Command", it, null) }
    val matchingFiles = remember(files, query) {
        files.asSequence()
            .map { it to it.relativeTo(workspace.root).path }
            .filter { it.second.contains(query, ignoreCase = true) }
            .sortedBy { !it.first.name.startsWith(query, ignoreCase = true) }
            .take(50)
            .map { (file, path) -> Result(file.name, path, null, file) }
            .toList()
    }
    // With an empty query commands come first; while typing, files are the likelier target.
    val results = if (query.isEmpty()) matchingCommands + matchingFiles else matchingFiles + matchingCommands

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(Modifier.fillMaxHeight(0.85f).padding(horizontal = 16.dp)) {
            PillField(query, { query = it }, "Search files and commands", Modifier.fillMaxWidth())
            LazyColumn(Modifier.padding(top = 12.dp)) {
                itemsIndexed(results) { index, result ->
                    GroupedItem(
                        index = index,
                        count = results.size,
                        title = result.title,
                        subtitle = result.detail,
                        onClick = {
                            onDismiss()
                            result.command?.run?.invoke()
                            result.file?.let(onOpenFile)
                        },
                        leading = {
                            result.command?.let { Icon(it.icon, null) }
                            result.file?.let { FileBadge(it.extension) }
                        },
                    )
                }
            }
        }
    }
}
