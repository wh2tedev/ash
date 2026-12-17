package dev.lumen.ide

import android.content.Context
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
private inline fun <reified T> client(crossinline handle: (String) -> Any?): T =
    Proxy.newProxyInstance(T::class.java.classLoader, arrayOf(T::class.java)) { proxy, method, args ->
        when (method.name) {
            "equals" -> proxy === args?.get(0)
            "hashCode" -> System.identityHashCode(proxy)
            "toString" -> T::class.java.name
            else -> handle(method.name) ?: when (method.returnType) {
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

    fun session(context: Context, debian: DebianEnvironment): TerminalSession = session ?: TerminalSession(
        debian.proot,
        context.filesDir.path,
        arrayOf(debian.proot, *debian.shellArguments()),
        debian.environment.map { "${it.key}=${it.value}" }.toTypedArray(),
        2000,
        client<TerminalSessionClient> { name ->
            when (name) {
                "onTextChanged" -> view?.onScreenUpdated()
                "onSessionFinished" -> session = null
            }
            null
        },
    ).also { session = it }
}

private val keys = listOf("Esc" to "\u001b", "Tab" to "\t", "←" to "\u001b[D", "↓" to "\u001b[B",
    "↑" to "\u001b[A", "→" to "\u001b[C", "/" to "/", "-" to "-", "|" to "|")

@Composable
fun TerminalDialog(debian: DebianEnvironment, onClose: () -> Unit) {
    Dialog(onClose, DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        Column(Modifier.fillMaxSize().background(Color.Black).systemBarsPadding().imePadding()) {
            Row(Modifier.horizontalScroll(rememberScrollState())) {
                TextButton(onClose) { Text("Close") }
                TextButton({ Shell.ctrl = !Shell.ctrl }) { Text(if (Shell.ctrl) "CTRL ●" else "Ctrl") }
                keys.forEach { (label, code) -> TextButton({ Shell.session?.write(code) }) { Text(label) } }
            }
            AndroidView(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                factory = { context ->
                    TerminalView(context, null).also { terminal ->
                        terminal.setTextSize((13 * context.resources.displayMetrics.scaledDensity).toInt())
                        terminal.isFocusable = true
                        terminal.isFocusableInTouchMode = true
                        terminal.setTerminalViewClient(client<TerminalViewClient> { name ->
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
                        terminal.attachSession(Shell.session(context.applicationContext, debian))
                        terminal.requestFocus()
                    }
                },
                onRelease = { Shell.view = null },
            )
        }
    }
}
