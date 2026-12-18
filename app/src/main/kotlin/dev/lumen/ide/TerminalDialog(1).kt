package dev.lumen.ide

import android.app.Notification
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
    var session: TerminalSession? = null
    var view: TerminalView? = null
    var ctrl by mutableStateOf(false)

    fun paste(context: Context) {
        context.getSystemService(ClipboardManager::class.java).primaryClip?.getItemAt(0)
            ?.coerceToText(context)?.let { session?.emulator?.paste(it.toString()) }
    }

    fun session(context: Context, debian: DebianEnvironment, folder: File?): TerminalSession = session ?: TerminalSession(
        debian.proot,
        context.filesDir.path,
        arrayOf(debian.proot, *debian.shellArguments(folder)),
        debian.environment.map { "${it.key}=${it.value}" }.toTypedArray(),
        2000,
        client<TerminalSessionClient> { name, args ->
            when (name) {
                "onTextChanged" -> view?.onScreenUpdated()
                "onSessionFinished" -> {
                    session = null
                    context.stopService(Intent(context, TerminalService::class.java))
                }
                "onCopyTextToClipboard" -> context.getSystemService(ClipboardManager::class.java)
                    .setPrimaryClip(ClipData.newPlainText("Terminal", args[1] as String))
                "onPasteTextFromClipboard" -> paste(context)
            }
            null
        },
    ).also {
        session = it
        context.startForegroundService(Intent(context, TerminalService::class.java))
    }
}

private val keys = listOf("Esc" to "\u001b", "Tab" to "\t", "←" to "\u001b[D", "↓" to "\u001b[B",
    "↑" to "\u001b[A", "→" to "\u001b[C", "/" to "/", "-" to "-", "|" to "|")

@Composable
fun TerminalDialog(debian: DebianEnvironment, folder: File? = null, onClose: () -> Unit) {
    val app = LocalContext.current.applicationContext
    Dialog(onClose, DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        Column(Modifier.fillMaxSize().background(Color.Black).systemBarsPadding().imePadding()) {
            Row(Modifier.background(MaterialTheme.colorScheme.surfaceContainer)
                .horizontalScroll(rememberScrollState()).padding(horizontal = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                TextButton(onClose) { Text("Close") }
                TextButton({ Shell.ctrl = !Shell.ctrl }) { Text(if (Shell.ctrl) "CTRL ●" else "Ctrl") }
                FilledTonalButton({ Shell.paste(app) }) { Text("Paste") }
                keys.forEach { (label, code) -> TextButton({ Shell.session?.write(code) }) { Text(label) } }
            }
            AndroidView(
                modifier = Modifier.weight(1f).fillMaxWidth(),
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
                        terminal.attachSession(Shell.session(context.applicationContext, debian, folder))
                        terminal.requestFocus()
                    }
                },
                onRelease = { Shell.view = null },
            )
        }
    }
}

/** Keeps the process, and so the shell, alive while Lumen is in the background. */
class TerminalService : Service() {
    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == STOP) {
            Shell.session?.finishIfRunning()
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
        const val STOP = "dev.lumen.ide.STOP_TERMINAL"
    }
}
