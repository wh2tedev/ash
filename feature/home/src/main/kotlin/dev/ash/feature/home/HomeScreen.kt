// SPDX-License-Identifier: Apache-2.0
// Copyright 2026 wh2tedev

package dev.ash.feature.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.FloatingActionButtonMenu
import androidx.compose.material3.FloatingActionButtonMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.LargeFlexibleTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleFloatingActionButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.unit.dp
import dev.ash.core.designsystem.GroupedItem
import dev.ash.core.designsystem.AshIcons
import dev.ash.core.designsystem.ShapedIcon
import dev.ash.core.designsystem.ToolButton
import java.io.File

/** Start page: recent projects and ways to open one. */
@Composable
fun HomeScreen(recent: List<File>, onOpen: (File) -> Unit, onBrowse: () -> Unit, onSettings: () -> Unit) {
    var menu by remember { mutableStateOf(false) }
    val scroll = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()

    Scaffold(
        modifier = Modifier.nestedScroll(scroll.nestedScrollConnection),
        topBar = {
            LargeFlexibleTopAppBar(
                title = { Text("Ash") },
                subtitle = { Text("Code anywhere") },
                actions = { ToolButton(AshIcons.Settings, "Settings", onClick = onSettings) },
                scrollBehavior = scroll,
            )
        },
        floatingActionButton = {
            FloatingActionButtonMenu(
                expanded = menu,
                button = {
                    ToggleFloatingActionButton(checked = menu, onCheckedChange = { menu = it }) {
                        Icon(
                            if (menu) AshIcons.Close else AshIcons.Add,
                            "Open menu",
                            tint = if (menu) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                    }
                },
            ) {
                FloatingActionButtonMenuItem(
                    onClick = { menu = false; onBrowse() },
                    icon = { Icon(AshIcons.Folder, null) },
                    text = { Text("Open folder") },
                )
                FloatingActionButtonMenuItem(
                    onClick = { menu = false; onSettings() },
                    icon = { Icon(AshIcons.Settings, null) },
                    text = { Text("Settings") },
                )
            }
        },
    ) { padding ->
        LazyColumn(
            Modifier.padding(padding).fillMaxWidth(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 96.dp),
        ) {
            if (recent.isEmpty()) {
                item {
                    Column(
                        Modifier.fillMaxWidth().padding(top = 48.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        ShapedIcon(AshIcons.Folder)
                        Text("No projects yet", style = MaterialTheme.typography.headlineSmallEmphasized)
                        Text("Tap + to open a folder")
                    }
                }
            } else {
                item {
                    Text(
                        "Recent",
                        Modifier.padding(8.dp),
                        style = MaterialTheme.typography.titleSmallEmphasized,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                itemsIndexed(recent, key = { _, file -> file.path }) { index, project ->
                    GroupedItem(
                        modifier = Modifier.animateItem(),
                        index = index,
                        count = recent.size,
                        title = project.name,
                        subtitle = project.path,
                        onClick = { onOpen(project) },
                        leading = { Icon(AshIcons.Folder, null, tint = MaterialTheme.colorScheme.primary) },
                        trailing = { Icon(AshIcons.ChevronRight, null) },
                    )
                }
            }
        }
    }
}
