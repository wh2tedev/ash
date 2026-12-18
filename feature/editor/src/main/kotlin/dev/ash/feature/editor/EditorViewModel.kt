// SPDX-License-Identifier: Apache-2.0
// Copyright 2026 wh2tedev

package dev.ash.feature.editor

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.ash.core.workspace.TextFiles
import io.github.rosemoe.sora.text.Content
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.security.MessageDigest

/** An open tab. [content] keeps its own undo history while the tab is alive. */
class OpenDocument(file: File, val content: Content, val hasBom: Boolean, internal var diskTime: Long) {
    var file by mutableStateOf(file)
        internal set
    var isDirty by mutableStateOf(false)
        internal set
    internal var revision = 0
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

    /** Where unsaved edits are mirrored so they survive the process being killed. */
    var draftDir: File? = null
    private val draftJobs = mutableMapOf<OpenDocument, Job>()

    private fun draftFile(file: File): File? = draftDir?.resolve(
        MessageDigest.getInstance("SHA-1").digest(file.path.toByteArray()).joinToString("") { "%02x".format(it) },
    )

    private fun scheduleDraft(document: OpenDocument) {
        val target = draftFile(document.file) ?: return
        draftJobs.remove(document)?.cancel()
        draftJobs[document] = viewModelScope.launch {
            delay(1500)
            val text = document.content.toString()
            val header = "${document.file.path}\n${document.diskTime}\n"
            withContext(Dispatchers.IO) {
                runCatching {
                    target.parentFile?.mkdirs()
                    val temp = File(target.path + ".tmp")
                    temp.writeText(header + text)
                    temp.renameTo(target)
                }
            }
        }
    }

    private fun clearDraft(document: OpenDocument) {
        draftJobs.remove(document)?.cancel()
        draftFile(document.file)?.delete()
    }

    /** Returns the draft's text and the disk time it was based on, if it belongs to [file]. */
    private fun readDraft(file: File): Pair<String, Long>? = runCatching {
        val lines = draftFile(file)?.takeIf { it.exists() }?.readText()?.split("\n", limit = 3) ?: return null
        if (lines[0] != file.path) null else lines[2] to lines[1].toLong()
    }.getOrNull()

    /** True while a previous session is loading, so it is not overwritten half way. */
    var restoring = false
        private set

    /** Open tabs with their cursor positions, as (file, line, column). */
    fun positions(): List<Triple<File, Int, Int>> = documents.map { Triple(it.file, it.line, it.column) }

    fun restore(positions: List<Triple<File, Int, Int>>, activeFile: File?) {
        if (positions.isEmpty()) return
        restoring = true
        viewModelScope.launch {
            for ((file, line, column) in positions) {
                // Files deleted or no longer readable since the last session are skipped.
                val snapshot = runCatching { withContext(Dispatchers.IO) { TextFiles.read(file) } }.getOrNull()
                if (snapshot == null || documents.any { it.file == file }) continue
                val draft = withContext(Dispatchers.IO) { readDraft(file) }?.takeIf { it.first != snapshot.text }
                val document = OpenDocument(
                    file, Content(draft?.first ?: snapshot.text), snapshot.hasBom, draft?.second ?: snapshot.lastModified,
                )
                if (draft != null) {
                    document.isDirty = true
                    document.revision = 1
                    message = "Recovered unsaved changes in ${file.name}"
                }
                document.line = line
                document.column = column
                documents.add(document)
            }
            if (active == null) active = documents.firstOrNull { it.file == activeFile } ?: documents.firstOrNull()
            restoring = false
        }
    }

    fun open(file: File) {
        documents.firstOrNull { it.file == file }?.let { active = it; return }
        viewModelScope.launch {
            runCatching { withContext(Dispatchers.IO) { TextFiles.read(file) } }
                .onSuccess { snapshot ->
                    // A second tap may have opened it while we were reading.
                    val document = documents.firstOrNull { it.file == file }
                        ?: OpenDocument(file, Content(snapshot.text), snapshot.hasBom, snapshot.lastModified)
                            .also(documents::add)
                    active = document
                }
                .onFailure { message = it.message ?: "Could not open ${file.name}" }
        }
    }

    internal fun onTextChanged(document: OpenDocument) {
        document.revision++
        document.isDirty = true
        scheduleDraft(document)
    }

    fun save(document: OpenDocument, overwrite: Boolean = false, silent: Boolean = false, onSaved: () -> Unit = {}) {
        viewModelScope.launch {
            saveLock.withLock {
                val text = document.content.toString()
                val revision = document.revision
                val target = document.file
                runCatching {
                    withContext(Dispatchers.IO) {
                        val changed = target.exists() && target.lastModified() != document.diskTime
                        if (changed && !overwrite) null else TextFiles.write(target, text, document.hasBom)
                    }
                }.onSuccess { time ->
                    if (time == null) {
                        if (!silent) conflict = document
                    } else {
                        document.diskTime = time
                        if (document.revision == revision) {
                            document.isDirty = false
                            clearDraft(document)
                        }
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
        clearDraft(document)
        documents.removeAt(index)
        if (active == document) active = documents.getOrNull(index.coerceAtMost(documents.lastIndex))
    }

    fun closeAll() {
        documents.forEach(::clearDraft)
        documents.clear()
        active = null
    }

    fun onMoved(old: File, new: File) = documents.forEach {
        if (it.file.toPath().startsWith(old.toPath())) {
            clearDraft(it)
            it.file = if (it.file == old) new else new.resolve(it.file.relativeTo(old))
        }
    }

    fun onDeleted(file: File) =
        documents.filter { it.file.toPath().startsWith(file.toPath()) }.forEach(::close)
}
