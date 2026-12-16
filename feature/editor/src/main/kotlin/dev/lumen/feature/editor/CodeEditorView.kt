package dev.lumen.feature.editor

import android.content.Context
import android.graphics.Typeface
import android.util.SparseIntArray
import android.view.ViewGroup
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import dev.lumen.core.settings.EditorSettings
import dev.lumen.core.workspace.LineDiff
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.withContext
import java.io.File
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
    gutterBase: suspend (File) -> String?,
    gutterKey: Int,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val colors = MaterialTheme.colorScheme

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

    LaunchedEffect(editor, document, document.language, darkTheme, colors) {
        val language = document.language
        val scope = runCatching { TextMate.prepare(context, language) }
            .onFailure { viewModel.message = "Syntax highlighting unavailable: ${it.message}" }
            .getOrNull()
        ThemeRegistry.getInstance().setTheme(if (darkTheme) TextMate.DARK else TextMate.LIGHT)
        runCatching {
            val scheme = TextMateColorScheme.create(ThemeRegistry.getInstance())
            editor.colorScheme = scheme
            // Painted after attaching, which may reload the theme colors.
            scheme.applyMaterial(colors)
        }
        val textMate = scope?.let { runCatching { TextMateLanguage.create(it, true) }.getOrNull() }
        editor.setEditorLanguage(
            when {
                textMate == null -> EmptyLanguage()
                language.id == "kotlin" -> KotlinSnippetLanguage(textMate)
                else -> textMate
            },
        )
    }

    // Tag closing and smart dedent run inside the editor as the user types.
    SideEffect { editor.typingAssistant = LumenTypingAssistant(document.language, settings) }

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

    GutterMarks(editor, document, settings.gutterMarks, gutterBase, gutterKey, viewModel.saveTick)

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

private const val MAX_MARKED_LINES = 20_000
private val ADDED = 0xFF3FB950.toInt()
private val MODIFIED = 0xFF4C9AFF.toInt()
private val DELETED = 0xFFF85149.toInt()

/** Keeps the gutter marks in sync with the difference between the buffer and the last commit. */
@Composable
private fun GutterMarks(
    editor: CodeEditor,
    document: OpenDocument,
    enabled: Boolean,
    base: suspend (File) -> String?,
    key: Int,
    saveTick: Int,
) {
    LaunchedEffect(editor, document, enabled, key, saveTick) {
        editor.setGutterMarks(null, null)
        val baseLines = if (enabled) base(document.file)?.let(LineDiff::lines) else null
        if (baseLines == null || baseLines.size > MAX_MARKED_LINES) return@LaunchedEffect
        var first = true
        snapshotFlow { document.revision }.collectLatest {
            // Typing restarts this block, so the diff only runs once the user pauses.
            if (!first) delay(350)
            first = false
            val current = LineDiff.lines(document.content.toString())
            if (current.size > MAX_MARKED_LINES) return@collectLatest
            val gutter = withContext(Dispatchers.Default) { LineDiff.gutter(baseLines, current) }
            val changes = SparseIntArray()
            gutter.added.forEach { changes.put(it, ADDED) }
            gutter.modified.forEach { changes.put(it, MODIFIED) }
            val deletions = SparseIntArray()
            gutter.deletions.forEach { deletions.put(it, DELETED) }
            editor.setGutterMarks(changes, deletions)
        }
    }
}
