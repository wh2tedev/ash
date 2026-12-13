package dev.lumen.feature.explorer

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.lumen.core.workspace.FileEntry
import dev.lumen.core.workspace.TreeRow
import dev.lumen.core.workspace.Workspace
import dev.lumen.core.workspace.buildTree
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/** Holds the project tree state. Disk access happens off the main thread. */
class ExplorerViewModel : ViewModel() {
    var workspace by mutableStateOf<Workspace?>(null)
        private set
    var rows by mutableStateOf<List<TreeRow>>(emptyList())
        private set
    var showHidden by mutableStateOf(false)
        private set
    var loading by mutableStateOf(false)
        private set
    var error by mutableStateOf<String?>(null)

    private var expanded = emptySet<File>()
    private var refreshJob: Job? = null

    fun open(root: File) {
        if (workspace?.root == root) return
        workspace = Workspace(root)
        expanded = emptySet()
        rows = emptyList()
        refresh()
    }

    fun close() {
        refreshJob?.cancel()
        workspace = null
        rows = emptyList()
    }

    fun toggle(row: TreeRow) {
        expanded = if (row.isExpanded) expanded - row.anchor else expanded + row.anchor
        refresh()
    }

    fun collapseAll() {
        expanded = emptySet()
        refresh()
    }

    fun toggleHidden() {
        showHidden = !showHidden
        refresh()
    }

    fun refresh() {
        val current = workspace ?: return
        val open = expanded
        val hidden = showHidden
        refreshJob?.cancel()
        refreshJob = viewModelScope.launch {
            loading = true
            rows = withContext(Dispatchers.IO) {
                val cache = HashMap<File, List<FileEntry>>()
                buildTree(current.root, open) { dir -> cache.getOrPut(dir) { current.list(dir, hidden) } }
            }
            loading = false
        }
    }

    /** Runs a mutating file operation, then refreshes. Failures surface through [error]. */
    fun <T> perform(operation: Workspace.() -> T, onSuccess: (T) -> Unit = {}) {
        val current = workspace ?: return
        viewModelScope.launch {
            runCatching { withContext(Dispatchers.IO) { current.operation() } }
                .onSuccess(onSuccess)
                .onFailure { error = it.message ?: "File operation failed" }
            refresh()
        }
    }

    fun reveal(directory: File) {
        expanded = expanded + directory
    }
}
