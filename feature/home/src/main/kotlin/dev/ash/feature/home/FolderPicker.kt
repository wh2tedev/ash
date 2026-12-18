// SPDX-License-Identifier: Apache-2.0
// Copyright 2026 wh2tedev

package dev.ash.feature.home

import android.os.Environment
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.ash.core.designsystem.GroupedItem
import dev.ash.core.designsystem.AshIcons
import dev.ash.core.designsystem.NameDialog
import dev.ash.core.designsystem.TonalToolButton
import dev.ash.core.designsystem.ToolButton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/** In-app directory browser. It works with real paths, which future build tools require. */
@Composable
fun FolderPicker(onDismiss: () -> Unit, onPicked: (File) -> Unit) {
    val storage = remember { Environment.getExternalStorageDirectory() }
    var directory by remember { mutableStateOf(storage) }
    var creating by remember { mutableStateOf(false) }
    var version by remember { mutableIntStateOf(0) }
    fun goUp() {
        if (directory == storage) onDismiss() else directory = directory.parentFile ?: storage
    }
    BackHandler(onBack = ::goUp)

    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            ToolButton(AshIcons.Back, "Back", onClick = ::goUp)
            Column(Modifier.weight(1f).padding(horizontal = 8.dp)) {
                val title = if (directory == storage) "Internal storage" else directory.name
                Text(title, style = MaterialTheme.typography.titleLargeEmphasized, maxLines = 1)
                Text(directory.path, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            TonalToolButton(AshIcons.Add, "New folder") { creating = true }
        }
        AnimatedContent(
            directory to version,
            Modifier.weight(1f).padding(vertical = 8.dp),
            transitionSpec = {
                val side = if (targetState.first.path.length >= initialState.first.path.length) 1 else -1
                (slideInHorizontally { side * it / 4 } + fadeIn()) togetherWith
                    (slideOutHorizontally { -side * it / 4 } + fadeOut())
            },
            label = "folders",
        ) { target -> FolderList(target.first, target.second) { directory = it } }
        Button(onClick = { onPicked(directory) }, shapes = ButtonDefaults.shapes(), modifier = Modifier.fillMaxWidth()) {
            Text("Open this folder")
        }
    }

    if (creating) {
        NameDialog("New folder", onDismiss = { creating = false }) { name ->
            creating = false
            if ('/' !in name && File(directory, name).mkdir()) version++
        }
    }
}

@Composable
private fun FolderList(directory: File, version: Int, onOpen: (File) -> Unit) {
    val folders by produceState(emptyList<File>(), directory, version) {
        value = withContext(Dispatchers.IO) {
            directory.listFiles().orEmpty()
                .filter { it.isDirectory && !it.name.startsWith(".") }
                .sortedBy { it.name.lowercase() }
        }
    }
    LazyColumn(Modifier.fillMaxSize()) {
        itemsIndexed(folders, key = { _, file -> file.path }) { index, folder ->
            GroupedItem(
                index = index,
                count = folders.size,
                title = folder.name,
                onClick = { onOpen(folder) },
                leading = { Icon(AshIcons.Folder, null, tint = MaterialTheme.colorScheme.primary) },
            )
        }
    }
}
