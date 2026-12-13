package dev.lumen.feature.editor

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import io.github.rosemoe.sora.text.Content
import io.github.rosemoe.sora.widget.CodeEditor
import io.github.rosemoe.sora.widget.EditorSearcher
import io.github.rosemoe.sora.widget.SelectionMovement
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class EditorEngineKind { CODE_MIRROR, SORA }

data class EditorEngineState(
    val line: Int = 0,
    val column: Int = 0,
    val canUndo: Boolean = false,
    val canRedo: Boolean = false,
    val revision: Long = 0,
)

data class EditorSearch(
    val query: String,
    val replacement: String,
    val regex: Boolean,
    val matchCase: Boolean,
)

/** Shared editing and view contract used by Workbench chrome and both editor implementations. */
interface EditorEngine {
    val kind: EditorEngineKind
    val state: StateFlow<EditorEngineState>

    @Composable
    fun Surface(
        viewModel: EditorViewModel,
        document: OpenDocument,
        settings: EditorSettings,
        darkTheme: Boolean,
        modifier: Modifier,
    )

    suspend fun text(document: OpenDocument): String
    fun undo()
    fun redo()
    fun insert(text: String)
    fun indent()
    fun move(direction: String)
    fun search(options: EditorSearch)
    fun findNext()
    fun findPrevious()
    fun replaceCurrent()
    fun replaceAll()
    fun close(document: OpenDocument)
}

/** Adapter that keeps all Sora APIs behind the engine boundary. */
class SoraEngine(val editor: CodeEditor) : EditorEngine {
    private val contents = linkedMapOf<String, Content>()
    private val mutableState = MutableStateFlow(EditorEngineState())
    override val state: StateFlow<EditorEngineState> = mutableState.asStateFlow()
    override val kind = EditorEngineKind.SORA
    private var searchOptions = EditorSearch("", "", regex = false, matchCase = false)

    override suspend fun text(document: OpenDocument): String = contents[document.editorId]?.toString() ?: document.text
    fun content(document: OpenDocument): Content {
        val current = contents[document.editorId]
        if (current == null || current.toString() != document.text) {
            return Content(document.text).also { contents[document.editorId] = it }
        }
        return current
    }

    @Composable
    override fun Surface(
        viewModel: EditorViewModel,
        document: OpenDocument,
        settings: EditorSettings,
        darkTheme: Boolean,
        modifier: Modifier,
    ) = CodeEditorView(viewModel, this, document, settings, darkTheme, modifier)

    override fun undo() { editor.undo() }
    override fun redo() { editor.redo() }
    override fun insert(text: String) { editor.commitText(text, false, true) }
    override fun indent() { editor.indentOrCommitTab() }
    override fun move(direction: String) {
        editor.moveSelection(
            when (direction) {
                "ArrowLeft" -> SelectionMovement.LEFT
                "ArrowRight" -> SelectionMovement.RIGHT
                "ArrowUp" -> SelectionMovement.UP
                else -> SelectionMovement.DOWN
            },
        )
    }

    override fun search(options: EditorSearch) {
        searchOptions = options
        if (options.query.isBlank()) editor.searcher.stopSearch()
        else runCatching {
            editor.searcher.search(options.query, EditorSearcher.SearchOptions(!options.matchCase, options.regex))
        }
    }
    override fun findNext() { if (editor.searcher.hasQuery()) runCatching { editor.searcher.gotoNext() } }
    override fun findPrevious() { if (editor.searcher.hasQuery()) runCatching { editor.searcher.gotoPrevious() } }
    override fun replaceCurrent() { if (editor.searcher.hasQuery()) runCatching { editor.searcher.replaceCurrentMatch(searchOptions.replacement) } }
    override fun replaceAll() { if (editor.searcher.hasQuery()) runCatching { editor.searcher.replaceAll(searchOptions.replacement) } }
    override fun close(document: OpenDocument) { contents.remove(document.editorId); editor.searcher.stopSearch() }

    fun updateState(document: OpenDocument) {
        mutableState.value = EditorEngineState(
            line = editor.cursor.leftLine,
            column = editor.cursor.leftColumn,
            canUndo = editor.canUndo(),
            canRedo = editor.canRedo(),
            revision = document.revision.toLong(),
        )
    }
}
