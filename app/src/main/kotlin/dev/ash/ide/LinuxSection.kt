// SPDX-License-Identifier: Apache-2.0
// Copyright 2026 wh2tedev

package dev.ash.ide

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.TextButton
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/** Outlives the screen, so leaving Settings does not interrupt an installation. */
private object LinuxTask {
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    var busy by mutableStateOf(false)
    var status by mutableStateOf("")

    fun start(block: () -> String) {
        if (busy) return
        busy = true
        scope.launch {
            status = runCatching(block).getOrElse {
                if (DebianEnvironment.cancelled) "Installation cancelled." else "Failed: ${it.message}"
            }
            busy = false
        }
    }
}

@Composable
fun LinuxSection() {
    val context = LocalContext.current.applicationContext
    val debian = remember { DebianEnvironment(context) }
    Surface(
        Modifier.fillMaxWidth().padding(bottom = 16.dp),
        MaterialTheme.shapes.extraLarge,
        MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Linux (experimental)", style = MaterialTheme.typography.titleMedium)
            if (!debian.isSupported) {
                Text("Requires a 64-bit ARM device.")
                return@Column
            }
            Text("Debian 13, downloaded only if you install it.")
            var terminal by remember { mutableStateOf(false) }
            var setup by remember { mutableStateOf(false) }
            var userName by remember { mutableStateOf("") }
            var password by remember { mutableStateOf("") }
            if (LinuxTask.busy) LoadingIndicator()
            Button(
                shapes = ButtonDefaults.shapes(),
                enabled = !LinuxTask.busy,
                onClick = {
                    if (debian.isInstalled) terminal = true else setup = true
                },
            ) { Text(if (debian.isInstalled) "Open terminal" else "Install Debian (about 50 MB)") }
            if (LinuxTask.busy) TextButton({ DebianEnvironment.cancel() }) { Text("Cancel") }
            if (setup) {
                val validUser = userName.isEmpty() ||
                    (Regex("[a-z_][a-z0-9_-]{0,31}").matches(userName) && userName != "root" && password.isNotEmpty())
                AlertDialog(
                    onDismissRequest = { setup = false },
                    title = { Text("Set up Debian") },
                    text = {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Optional: create a regular user. Leave the username empty to use root only. Installing packages with apt always needs a root terminal, which stays one tap away.")
                            OutlinedTextField(
                                userName, { userName = it.trim() }, label = { Text("Username") }, singleLine = true,
                                isError = userName.isNotEmpty() && !Regex("[a-z_][a-z0-9_-]{0,31}").matches(userName),
                            )
                            OutlinedTextField(
                                password, { password = it }, label = { Text("Password (also for root)") },
                                singleLine = true, visualTransformation = PasswordVisualTransformation(),
                            )
                        }
                    },
                    confirmButton = {
                        TextButton(enabled = validUser, onClick = {
                            val name = userName.ifEmpty { null }
                            val secret = password
                            setup = false
                            password = ""
                            LinuxTask.start {
                                debian.install(name, secret) { LinuxTask.status = it }
                                "Debian is ready."
                            }
                        }) { Text("Install") }
                    },
                    dismissButton = { TextButton({ setup = false }) { Text("Cancel") } },
                )
            }
            if (terminal) TerminalDialog(debian) { terminal = false }
            MemorySwitch()
            if (LinuxTask.status.isNotEmpty()) Text(LinuxTask.status, style = MaterialTheme.typography.bodySmall)
        }
    }
}
