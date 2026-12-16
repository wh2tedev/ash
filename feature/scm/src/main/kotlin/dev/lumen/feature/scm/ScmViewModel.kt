package dev.lumen.feature.scm

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.lumen.core.git.Change
import dev.lumen.core.git.ChangeKind
import dev.lumen.core.git.GitRepo
import dev.lumen.core.git.GitSupport
import dev.lumen.core.git.RepoStatus
import dev.lumen.core.settings.GitIdentity
import dev.lumen.core.workspace.LineDiff
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File

/** A change opened in the diff viewer. */
class DiffView(val change: Change, val staged: Boolean, val file: File, val lines: List<LineDiff.DiffLine>, val note: String?)

/** State of the Git panel. Operations never overlap, because JGit repositories are not thread safe. */
class ScmViewModel : ViewModel() {
    var status by mutableStateOf<RepoStatus?>(null)
        private set
    var hasRepo by mutableStateOf(false)
        private set
    var busy by mutableStateOf(false)
        private set
    var message by mutableStateOf<String?>(null)
    var commitMessage by mutableStateOf("")
    var amend by mutableStateOf(false)
    var diff by mutableStateOf<DiffView?>(null)
        private set

    /** Bumped when the repository state changes, so change markers are recalculated. */
    var version by mutableIntStateOf(0)
        private set

    private var repo: GitRepo? = null
    private var root: File? = null
    private val lock = Mutex()

    val supported: Boolean get() = GitSupport.isAvailable

    fun open(directory: File) {
        if (!supported || root == directory) return
        root = directory
        run { repo?.close(); repo = GitRepo.open(directory); load() }
    }

    fun refresh() {
        if (supported && root != null) run { load() }
    }

    fun initialize() = run { repo = GitRepo.init(checkNotNull(root)); load() }

    fun stage(changes: List<Change>) = run { repo?.stage(changes); load() }

    fun unstage(changes: List<Change>) = run { repo?.unstage(changes); load() }

    fun discard(change: Change) = run { repo?.discard(change); load() }

    fun commit(identity: GitIdentity, onNeedsIdentity: () -> Unit) {
        val text = commitMessage.trim()
        val current = status ?: return
        if (text.isEmpty() || (current.staged.isEmpty() && !amend)) return
        run {
            val git = repo ?: return@run
            if (!git.hasIdentity() && !identity.isComplete) {
                withContext(Dispatchers.Main) { onNeedsIdentity() }
                return@run
            }
            val id = git.commit(text, amend, identity.takeIf { it.isComplete && !git.hasIdentity() }?.let { it.name to it.email })
            withContext(Dispatchers.Main) {
                commitMessage = ""
                amend = false
                message = "Committed $id"
            }
            load()
        }
    }

    fun toggleAmend(enabled: Boolean) {
        amend = enabled
        if (enabled && commitMessage.isBlank()) run { repo?.lastCommitMessage()?.let { commitMessage = it } }
    }

    /** Text of [file] in the last commit: null outside a repository, empty if the file is new. */
    suspend fun baseText(file: File): String? = withContext(Dispatchers.IO) {
        val git = repo ?: return@withContext null
        val path = relativePath(git, file) ?: return@withContext null
        git.headText(path) ?: ""
    }

    fun showDiff(change: Change, staged: Boolean) = run {
        val git = repo ?: return@run
        val (before, after) = when {
            staged -> (git.headText(change.path) ?: "") to (git.indexText(change.path) ?: "")
            else -> (git.indexText(change.path) ?: git.headText(change.path) ?: "") to
                (File(git.workTree, change.path).takeIf { it.isFile }?.let { runCatching { it.readText() }.getOrNull() } ?: "")
        }
        val lines = LineDiff.unified(LineDiff.lines(before), LineDiff.lines(after))
        val note = if (change.kind == ChangeKind.CONFLICT) "Merge conflicts are not resolved here yet" else null
        withContext(Dispatchers.Main) { diff = DiffView(change, staged, File(git.workTree, change.path), lines, note) }
    }

    fun closeDiff() {
        diff = null
    }

    fun fileOf(change: Change): File? = repo?.let { File(it.workTree, change.path) }

    private fun relativePath(git: GitRepo, file: File): String? {
        val tree = git.workTree.canonicalFile.toPath()
        val target = file.canonicalFile.toPath()
        return if (target.startsWith(tree)) tree.relativize(target).toString().replace(File.separatorChar, '/') else null
    }

    private suspend fun load() {
        val git = repo
        val loaded = runCatching { git?.status() }.getOrNull()
        withContext(Dispatchers.Main) {
            hasRepo = git != null
            status = loaded
            version++
        }
    }

    private fun run(block: suspend () -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            lock.withLock {
                withContext(Dispatchers.Main) { busy = true }
                runCatching { block() }.onFailure {
                    withContext(Dispatchers.Main) { message = it.message ?: "Git operation failed" }
                }
                withContext(Dispatchers.Main) { busy = false }
            }
        }
    }

    override fun onCleared() {
        repo?.close()
    }
}
