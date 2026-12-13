package dev.lumen.feature.editor

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import kotlinx.coroutines.flow.StateFlow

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
