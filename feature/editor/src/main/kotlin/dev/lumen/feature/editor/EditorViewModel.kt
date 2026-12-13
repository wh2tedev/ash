package dev.lumen.feature.editor

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.lumen.core.workspace.TextFiles
import dev.lumen.core.workspace.LineEnding
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

/** An open tab with engine-neutral text and file metadata. */
class OpenDocument(
    file: File,
    text: String,
    val hasBom: Boolean,
    internal var diskTime: Long,
    val lineEnding: LineEnding,
) {
    val editorId: String = UUID.randomUUID().toString()
    var text by mutableStateOf(text)
        internal set
    var file by mutableStateOf(file)
        internal set
    var isDirty by mutableStateOf(false)
        internal set
    internal var revision = 0
    internal var lastEditedBy: EditorEngineKind? = null
    internal var line = 0
    internal var column = 0

    val language: CodeLanguage get() = CodeLanguage.of(file)
}

class EditorViewModel : ViewModel() {
    val documents = mutableStateListOf<OpenDocument>()
    var active by mutableStateOf<OpenDocument?>(null)
    var message by mutableStateOf<String?>(null)

    /** Set when the file changed on disk (e.g. from Termux) after it was opened. */
    var conflict by mutableStateOf<OpenDocument?>(null)

    /** Bumped on cursor or text changes so toolbars and the status bar recompose. */
    var editorTick by mutableIntStateOf(0)
        internal set

    private val saveLock = Mutex()
    var textProvider: suspend (OpenDocument) -> String = { it.text }

    fun open(file: File) {
        documents.firstOrNull { it.file == file }?.let { active = it; return }
        viewModelScope.launch {
            runCatching { withContext(Dispatchers.IO) { TextFiles.read(file) } }
                .onSuccess { snapshot ->
                    // A second tap may have opened it while we were reading.
                    val document = documents.firstOrNull { it.file == file }
                        ?: OpenDocument(file, snapshot.text, snapshot.hasBom, snapshot.lastModified, snapshot.lineEnding)
                            .also(documents::add)
                    active = document
                }
                .onFailure { message = it.message ?: "Could not open ${file.name}" }
        }
    }

    internal fun onSoraTextChanged(document: OpenDocument, text: String) {
        if (document !in documents || document.text == text) return
        document.text = text
        document.revision++
        document.isDirty = true
        document.lastEditedBy = EditorEngineKind.SORA
        editorTick++
    }

    fun synchronizeText(document: OpenDocument, text: String, source: EditorEngineKind) {
        if (document !in documents || document.text == text) return
        document.text = text
        document.revision++
        document.isDirty = true
        document.lastEditedBy = source
        editorTick++
    }

    fun save(document: OpenDocument, overwrite: Boolean = false, silent: Boolean = false, onSaved: () -> Unit = {}) {
        viewModelScope.launch {
            saveLock.withLock {
                val text = textProvider(document)
                val revision = document.revision
                val target = document.file
                runCatching {
                    withContext(Dispatchers.IO) {
                        val changed = target.exists() && target.lastModified() != document.diskTime
                        if (changed && !overwrite) null else TextFiles.write(target, text, document.hasBom, document.lineEnding)
                    }
                }.onSuccess { time ->
                    if (time == null) {
                        if (!silent) conflict = document
                    } else {
                        document.diskTime = time
                        if (document.revision == revision) document.isDirty = false
                        onSaved()
                    }
                }.onFailure { message = it.message ?: "Could not save ${target.name}" }
            }
        }
    }

    fun saveAll() = documents.filter { it.isDirty }.forEach { save(it, silent = true) }

    /** Discards the buffer and reads the file again. */
    fun reload(document: OpenDocument) {
        val file = document.file
        close(document)
        open(file)
    }

    fun close(document: OpenDocument) {
        val index = documents.indexOf(document)
        if (index < 0) return
        documents.removeAt(index)
        if (active == document) active = documents.getOrNull(index.coerceAtMost(documents.lastIndex))
    }

    fun closeAll() {
        documents.clear()
        active = null
    }

    fun onMoved(old: File, new: File) = documents.forEach {
        if (it.file.toPath().startsWith(old.toPath())) {
            it.file = if (it.file == old) new else new.resolve(it.file.relativeTo(old))
        }
    }

    fun onDeleted(file: File) =
        documents.filter { it.file.toPath().startsWith(file.toPath()) }.forEach(::close)
}
