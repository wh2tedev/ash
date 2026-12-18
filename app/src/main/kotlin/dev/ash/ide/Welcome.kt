// SPDX-License-Identifier: Apache-2.0
// Copyright 2026 wh2tedev

package dev.ash.ide

import android.os.Environment
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.unit.dp
import dev.ash.core.designsystem.AshIcons
import dev.ash.core.designsystem.NameDialog
import dev.ash.core.designsystem.ToolButton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

@Composable
fun WelcomeScreen(recent: List<File>, onOpen: (File) -> Unit, onBrowse: () -> Unit, onSettings: () -> Unit) {
    Column(Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Ash", style = MaterialTheme.typography.displaySmall, modifier = Modifier.weight(1f))
            ToolButton(AshIcons.More, "Settings", onClick = onSettings)
        }
        Text("Code anywhere.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        Button(onClick = onBrowse, Modifier.fillMaxWidth()) { Text("Open folder") }
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(recent, key = { it.path }) { project ->
                ProjectCard(project.name, project.path) { onOpen(project) }
            }
        }
    }
}

@Composable
private fun ProjectCard(title: String, subtitle: String?, onClick: () -> Unit) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(Modifier.clickable(onClick = onClick).padding(16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Icon(AshIcons.Folder, null, tint = MaterialTheme.colorScheme.primary)
            Column {
                Text(title, style = MaterialTheme.typography.titleMedium)
                if (subtitle != null) Text(subtitle, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

/** In-app directory browser. It works with real paths, which future build tools require. */
@Composable
fun FolderPicker(onDismiss: () -> Unit, onPicked: (File) -> Unit) {
    val storage = remember { Environment.getExternalStorageDirectory() }
    var directory by remember { mutableStateOf(storage) }
    var creating by remember { mutableStateOf(false) }
    var version by remember { mutableIntStateOf(0) }
    val folders by produceState(emptyList<File>(), directory, version) {
        value = withContext(Dispatchers.IO) {
            directory.listFiles().orEmpty()
                .filter { it.isDirectory && !it.name.startsWith(".") }
                .sortedBy { it.name.lowercase() }
        }
    }
    fun goUp() {
        if (directory == storage) onDismiss() else directory = directory.parentFile ?: storage
    }
    BackHandler(onBack = ::goUp)

    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            ToolButton(AshIcons.Back, "Back", onClick = ::goUp)
            Text(directory.path, Modifier.weight(1f), style = MaterialTheme.typography.titleSmall)
            ToolButton(AshIcons.Add, "New folder") { creating = true }
        }
        LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            items(folders, key = { it.path }) { folder -> ProjectCard(folder.name, null) { directory = folder } }
        }
        Button(onClick = { onPicked(directory) }, Modifier.fillMaxWidth()) { Text("Open this folder") }
    }

    if (creating) {
        NameDialog("New folder", onDismiss = { creating = false }) { name ->
            creating = false
            if ('/' !in name && File(directory, name).mkdir()) version++
        }
    }
}
