package dev.lumen.feature.editor

import android.content.Context
import android.graphics.Typeface
import android.view.ViewGroup
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import dev.lumen.core.settings.EditorSettings
import io.github.rosemoe.sora.event.ContentChangeEvent
import io.github.rosemoe.sora.event.SelectionChangeEvent
import io.github.rosemoe.sora.lang.EmptyLanguage
import io.github.rosemoe.sora.langs.textmate.TextMateColorScheme
import io.github.rosemoe.sora.langs.textmate.TextMateLanguage
import io.github.rosemoe.sora.langs.textmate.registry.ThemeRegistry
import io.github.rosemoe.sora.widget.CodeEditor

/** Creates the single editor view reused by every tab, which keeps memory usage flat. */
@Composable
fun rememberCodeEditor(): CodeEditor {
    val context = LocalContext.current
    val editor = remember(context) { newEditor(context) }
    DisposableEffect(editor) { onDispose { editor.release() } }
    return editor
}

private fun newEditor(context: Context) = CodeEditor(context).apply {
    val mono = Typeface.createFromAsset(context.assets, "fonts/JetBrainsMono-Regular.ttf")
    typefaceText = mono
    typefaceLineNumber = mono
    applyLumenMetrics()
}

@Composable
fun CodeEditorView(
    viewModel: EditorViewModel,
    editor: CodeEditor,
    document: OpenDocument,
    settings: EditorSettings,
    darkTheme: Boolean,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var grammarsReady by remember { mutableStateOf(false) }
    val colors = MaterialTheme.colorScheme

    LaunchedEffect(Unit) {
        runCatching { TextMate.load(context) }
            .onSuccess { grammarsReady = true }
            .onFailure { viewModel.message = "Syntax highlighting unavailable: ${it.message}" }
    }

    DisposableEffect(editor, document) {
        editor.setText(document.content, true, null)
        val line = document.line.coerceIn(0, document.content.lineCount - 1)
        editor.setSelection(line, document.column.coerceIn(0, document.content.getColumnCount(line)))
        val changes = editor.subscribeAlways(ContentChangeEvent::class.java) { event ->
            if (event.action != ContentChangeEvent.ACTION_SET_NEW_TEXT) {
                viewModel.onTextChanged(document)
                viewModel.editorTick++
            }
        }
        val cursor = editor.subscribeAlways(SelectionChangeEvent::class.java) {
            document.line = editor.cursor.leftLine
            document.column = editor.cursor.leftColumn
            viewModel.editorTick++
        }
        onDispose {
            changes.unsubscribe()
            cursor.unsubscribe()
            editor.searcher.stopSearch()
        }
    }

    LaunchedEffect(editor, document, document.language, grammarsReady, darkTheme, colors) {
        if (!grammarsReady) return@LaunchedEffect
        ThemeRegistry.getInstance().setTheme(if (darkTheme) TextMate.DARK else TextMate.LIGHT)
        val scheme = TextMateColorScheme.create(ThemeRegistry.getInstance())
        editor.colorScheme = scheme
        // Painted after attaching, which may reload the theme colors.
        scheme.applyMaterial(colors)
        val scope = document.language.scope
        editor.setEditorLanguage(
            if (scope == null) {
                EmptyLanguage()
            } else {
                val textMate = TextMateLanguage.create(scope, true)
                if (document.language == CodeLanguage.KOTLIN) KotlinSnippetLanguage(textMate) else textMate
            },
        )
    }

    // Applied only when settings change, so pinch zoom is not reset by unrelated recompositions.
    LaunchedEffect(editor, settings) {
        with(editor) {
            setTextSize(settings.fontSize)
            tabWidth = settings.tabWidth
            setWordwrap(settings.wordWrap)
            isLineNumberEnabled = settings.lineNumbers
            props.stickyScroll = settings.stickyScroll
            props.skipClosingPairs = settings.skipClosingPairs
            props.deleteEmptyPairs = settings.deleteEmptyPairs
            props.deleteMultiSpaces = if (settings.blockIndentDelete) -1 else 1
            props.deleteEmptyLineFast = settings.deleteBlankLines
            props.showMinimap = settings.minimap
            invalidate()
        }
    }

    // A short fade hides the swap of text models when changing tabs.
    val fade = remember { Animatable(1f) }
    LaunchedEffect(document) {
        fade.snapTo(0f)
        fade.animateTo(1f, tween(220))
    }

    AndroidView(
        factory = {
            // The view outlives this node (tabs closed, layout switched), so detach it first.
            (editor.parent as? ViewGroup)?.removeView(editor)
            editor
        },
        modifier = modifier.graphicsLayer { alpha = fade.value },
    )
}
