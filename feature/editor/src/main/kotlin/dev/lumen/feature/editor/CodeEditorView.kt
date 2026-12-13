package dev.lumen.feature.editor

import android.content.Context
import android.graphics.Typeface
import android.view.ViewGroup
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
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
import io.github.rosemoe.sora.widget.schemes.EditorColorScheme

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
    val background = MaterialTheme.colorScheme.surface.toArgb()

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

    LaunchedEffect(editor, document, document.language, grammarsReady, darkTheme, background) {
        if (!grammarsReady) return@LaunchedEffect
        ThemeRegistry.getInstance().setTheme(if (darkTheme) TextMate.DARK else TextMate.LIGHT)
        editor.colorScheme = TextMateColorScheme.create(ThemeRegistry.getInstance()).apply {
            setColor(EditorColorScheme.WHOLE_BACKGROUND, background)
            setColor(EditorColorScheme.LINE_NUMBER_BACKGROUND, background)
        }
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

    AndroidView(
        factory = {
            // The view outlives this node (tabs closed, layout switched), so detach it first.
            (editor.parent as? ViewGroup)?.removeView(editor)
            editor
        },
        modifier = modifier,
        update = {
            it.setTextSize(settings.fontSize)
            it.tabWidth = settings.tabWidth
            it.setWordwrap(settings.wordWrap)
            it.isLineNumberEnabled = settings.lineNumbers
            it.props.stickyScroll = settings.stickyScroll
            it.props.skipClosingPairs = settings.skipClosingPairs
            it.props.deleteEmptyPairs = settings.deleteEmptyPairs
            it.props.deleteMultiSpaces = if (settings.blockIndentDelete) -1 else 1
            it.props.deleteEmptyLineFast = settings.deleteBlankLines
            it.props.showMinimap = settings.minimap
            it.invalidate()
        },
    )
}
