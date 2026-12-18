// SPDX-License-Identifier: Apache-2.0
// Copyright 2026 wh2tedev

package dev.ash.ide

import android.app.Notification
import kotlinx.coroutines.flow.first
import dev.ash.core.designsystem.ToolButton
import dev.ash.core.designsystem.AshIcons
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.Alignment
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.Surface
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.ButtonDefaults
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.Orientation
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.IBinder
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import java.io.File
import android.view.inputmethod.InputMethodManager
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.termux.terminal.TerminalSession
import com.termux.terminal.TerminalSessionClient
import com.termux.view.TerminalView
import com.termux.view.TerminalViewClient
import java.lang.reflect.Proxy

/** Termux's client interfaces are wide; only the named callbacks matter, the rest get defaults. */
private inline fun <reified T> client(crossinline handle: (String, Array<out Any?>) -> Any?): T =
    Proxy.newProxyInstance(T::class.java.classLoader, arrayOf(T::class.java)) { proxy, method, args ->
        when (method.name) {
            "equals" -> proxy === args?.get(0)
            "hashCode" -> System.identityHashCode(proxy)
            "toString" -> T::class.java.name
            else -> handle(method.name, args.orEmpty()) ?: when (method.returnType) {
                Boolean::class.javaPrimitiveType -> false
                Float::class.javaPrimitiveType -> 1f
                else -> null
            }
        }
    } as T

/** Keeps the shell alive while the dialog is closed. */
private object Shell {
    val sessions = mutableStateListOf<TerminalSession>()
    val rootSessions = mutableSetOf<TerminalSession>()
    var current by mutableIntStateOf(0)
    val session get() = sessions.getOrNull(current)
    var view: TerminalView? = null
    var ctrl by mutableStateOf(false)

    fun paste(context: Context) {
        context.getSystemService(ClipboardManager::class.java).primaryClip?.getItemAt(0)
            ?.coerceToText(context)?.let { session?.emulator?.paste(it.toString()) }
    }

    fun remove(context: Context, target: TerminalSession) {
        if (!sessions.remove(target)) return
        rootSessions.remove(target)
        current = current.coerceAtMost(sessions.lastIndex).coerceAtLeast(0)
        if (sessions.isEmpty()) context.stopService(Intent(context, TerminalService::class.java))
    }

    fun open(context: Context, debian: DebianEnvironment, folder: File?, asRoot: Boolean = false) {
        val created = TerminalSession(
        debian.proot,
        context.filesDir.path,
        arrayOf(debian.proot, *debian.shellArguments(folder, asRoot)),
        debian.environment.map { "${it.key}=${it.value}" }.toTypedArray(),
        2000,
        client<TerminalSessionClient> { name, args ->
            when (name) {
                "onTextChanged" -> view?.onScreenUpdated()
                "onSessionFinished" -> remove(context, args[0] as TerminalSession)
                "onCopyTextToClipboard" -> context.getSystemService(ClipboardManager::class.java)
                    .setPrimaryClip(ClipData.newPlainText("Terminal", args[1] as String))
                "onPasteTextFromClipboard" -> paste(context)
            }
            null
        },
    )
        if (asRoot) rootSessions.add(created)
        sessions.add(created)
        current = sessions.lastIndex
        context.startForegroundService(Intent(context, TerminalService::class.java))
    }
}

private val keys = listOf("Esc" to "\u001b", "Tab" to "\t", "←" to "\u001b[D", "↓" to "\u001b[B",
    "↑" to "\u001b[A", "→" to "\u001b[C", "/" to "/", "-" to "-", "|" to "|")

@Composable
fun TerminalPanel(debian: DebianEnvironment, folder: File?, modifier: Modifier, onClose: () -> Unit) {
    val app = LocalContext.current.applicationContext
    val density = LocalDensity.current.density
    var height by rememberSaveable { mutableFloatStateOf(300f) }
    var maximized by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        if (Shell.sessions.isEmpty()) Shell.open(app, debian, folder)
        snapshotFlow { Shell.sessions.size }.first { it == 0 }
        onClose()
    }
    Surface(
        modifier.height(if (maximized) 1000.dp else height.dp),
        RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Column {
            Box(
                Modifier.fillMaxWidth().height(20.dp).draggable(
                    rememberDraggableState { height = (height - it / density).coerceIn(160f, 640f); maximized = false },
                    Orientation.Vertical,
                ),
                Alignment.Center,
            ) { Box(Modifier.size(32.dp, 4.dp).background(MaterialTheme.colorScheme.outline, CircleShape)) }
            Row(Modifier.padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Row(
                    Modifier.weight(1f).horizontalScroll(rememberScrollState()),
                    Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
                ) {
                    Shell.sessions.forEachIndexed { index, session ->
                        val name = if (session in Shell.rootSessions) "root" else "bash"
                        ToggleButton(index == Shell.current, { Shell.current = index }) { Text("$name ${index + 1}") }
                    }
                }
                ToolButton(AshIcons.Add, "New terminal") { Shell.open(app, debian, folder) }
                if (debian.hasUser) ToolButton(AshIcons.Lock, "New root terminal (for apt install)") { Shell.open(app, debian, folder, asRoot = true) }
                ToolButton(AshIcons.Trash, "Kill terminal") {
                    Shell.session?.let { it.finishIfRunning(); Shell.remove(app, it) }
                }
                ToolButton(if (maximized) AshIcons.Down else AshIcons.Up, "Resize panel") { maximized = !maximized }
                ToolButton(AshIcons.Close, "Hide panel", onClick = onClose)
            }
            AndroidView(
                modifier = Modifier.weight(1f).fillMaxWidth().background(Color.Black).padding(horizontal = 4.dp),
                factory = { context ->
                    TerminalView(context, null).also { terminal ->
                        terminal.setTextSize((13 * context.resources.displayMetrics.scaledDensity).toInt())
                        terminal.isFocusable = true
                        terminal.isFocusableInTouchMode = true
                        terminal.setTerminalViewClient(client<TerminalViewClient> { name, _ ->
                            when (name) {
                                "onSingleTapUp" -> {
                                    terminal.requestFocus()
                                    context.getSystemService(InputMethodManager::class.java).showSoftInput(terminal, 0)
                                    null
                                }
                                "readControlKey" -> Shell.ctrl
                                "onCodePoint" -> { Shell.ctrl = false; false }
                                "isTerminalViewSelected" -> true
                                else -> null
                            }
                        })
                        Shell.view = terminal
                    }
                },
                update = { view -> Shell.session?.let { view.attachSession(it); view.onScreenUpdated() } },
                onRelease = { Shell.view = null },
            )
            Row(
                Modifier.horizontalScroll(rememberScrollState()).padding(8.dp),
                Arrangement.spacedBy(4.dp),
            ) {
                ToggleButton(Shell.ctrl, { Shell.ctrl = it }) { Text("Ctrl") }
                FilledTonalButton({ Shell.paste(app) }, shapes = ButtonDefaults.shapes()) { Text("Paste") }
                keys.forEach { (label, code) ->
                    FilledTonalButton({ Shell.session?.write(code) }, shapes = ButtonDefaults.shapes()) { Text(label) }
                }
            }
        }
    }
}

/** Full-screen host, used from Settings. */
@Composable
fun TerminalDialog(debian: DebianEnvironment, onClose: () -> Unit) {
    Dialog(onClose, DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        Box(Modifier.fillMaxSize().systemBarsPadding().imePadding()) {
            TerminalPanel(debian, null, Modifier.fillMaxSize(), onClose)
        }
    }
}

/** Keeps the process, and so the shell, alive while Ash is in the background. */
class TerminalService : Service() {
    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == STOP) {
            Shell.sessions.toList().forEach { it.finishIfRunning() }
            Shell.sessions.clear()
            stopSelf()
            return START_NOT_STICKY
        }
        getSystemService(NotificationManager::class.java)
            .createNotificationChannel(NotificationChannel("terminal", "Terminal", NotificationManager.IMPORTANCE_LOW))
        val stop = PendingIntent.getService(
            this, 0, Intent(this, javaClass).setAction(STOP), PendingIntent.FLAG_IMMUTABLE,
        )
        startForeground(
            2,
            Notification.Builder(this, "terminal")
                .setSmallIcon(android.R.drawable.ic_menu_manage)
                .setContentTitle("Terminal session running")
                .addAction(Notification.Action.Builder(null, "Stop", stop).build())
                .build(),
        )
        return START_NOT_STICKY
    }

    private companion object {
        const val STOP = "dev.ash.ide.STOP_TERMINAL"
    }
}
