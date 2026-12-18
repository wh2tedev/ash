package dev.lumen.ide

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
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
            status = runCatching(block).getOrElse { "Failed: ${it.message}" }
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
            if (LinuxTask.busy) LoadingIndicator()
            Button(
                shapes = ButtonDefaults.shapes(),
                enabled = !LinuxTask.busy,
                onClick = {
                    if (debian.isInstalled) terminal = true else LinuxTask.start {
                        debian.install { LinuxTask.status = it }
                        "Debian is ready."
                    }
                },
            ) { Text(if (debian.isInstalled) "Open terminal" else "Install Debian (about 50 MB)") }
            if (terminal) TerminalDialog(debian) { terminal = false }
            MemorySwitch()
            if (LinuxTask.status.isNotEmpty()) Text(LinuxTask.status, style = MaterialTheme.typography.bodySmall)
        }
    }
}
