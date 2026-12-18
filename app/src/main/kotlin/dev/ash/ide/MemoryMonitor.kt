// SPDX-License-Identifier: Apache-2.0
// Copyright 2026 wh2tedev

package dev.ash.ide

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import android.os.Debug
import android.os.Process
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.*
import java.io.File

/** Shows memory use while the app process is alive. */
private object MemoryMonitor {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var job: Job? = null
    var enabled by mutableStateOf(false)
        private set

    fun set(context: Context, on: Boolean) {
        enabled = on
        job?.cancel()
        val manager = context.getSystemService(NotificationManager::class.java)
        if (!on) return manager.cancel(1)
        manager.createNotificationChannel(NotificationChannel("memory", "Memory usage", NotificationManager.IMPORTANCE_LOW))
        job = scope.launch {
            while (isActive) {
                val terminal = otherProcesses() / 1024
                val text = "App ${Debug.getPss() / 1024} MB" + if (terminal > 0) " · Terminal $terminal MB" else ""
                manager.notify(1, Notification.Builder(context, "memory")
                    .setSmallIcon(android.R.drawable.ic_menu_info_details)
                    .setContentTitle("Ash memory").setContentText(text)
                    .setOngoing(true).setOnlyAlertOnce(true).build())
                delay(3000)
            }
        }
    }

    /** Resident KB of the other processes visible to this app: the shell and its children. */
    private fun otherProcesses(): Long = File("/proc").listFiles().orEmpty()
        .filter { it.name.toIntOrNull()?.let { pid -> pid != Process.myPid() } == true }
        .sumOf { dir ->
            runCatching {
                File(dir, "status").readLines().first { it.startsWith("VmRSS:") }.filter(Char::isDigit).toLong()
            }.getOrDefault(0L)
        }
}

@Composable
fun MemorySwitch() {
    val context = LocalContext.current.applicationContext
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        if (it) MemoryMonitor.set(context, true)
    }
    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
        Text("Memory notification")
        Switch(MemoryMonitor.enabled, { on ->
            if (on && Build.VERSION.SDK_INT >= 33) permission.launch(Manifest.permission.POST_NOTIFICATIONS)
            else MemoryMonitor.set(context, on)
        })
    }
}
