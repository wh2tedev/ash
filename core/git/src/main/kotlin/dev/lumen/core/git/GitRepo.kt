package dev.lumen.core.git

import android.os.Build
import org.eclipse.jgit.api.Git
import org.eclipse.jgit.diff.RawText
import org.eclipse.jgit.lib.BranchTrackingStatus
import org.eclipse.jgit.lib.PersonIdent
import org.eclipse.jgit.lib.Repository
import org.eclipse.jgit.storage.file.FileRepositoryBuilder
import org.eclipse.jgit.treewalk.TreeWalk
import java.io.File

/** JGit 7 needs Java 17 library APIs, which Android only has from version 14. */
object GitSupport {
    val isAvailable: Boolean get() = Build.VERSION.SDK_INT >= 34
}

enum class ChangeKind { ADDED, MODIFIED, DELETED, UNTRACKED, CONFLICT }

/** A changed file. [path] is relative to the repository root. */
data class Change(val path: String, val kind: ChangeKind)

data class RepoStatus(
    val branch: String,
    val detached: Boolean,
    val ahead: Int,
    val behind: Int,
    val hasUpstream: Boolean,
    val staged: List<Change>,
    val unstaged: List<Change>,
    val conflicts: List<Change>,
) {
    val isClean: Boolean get() = staged.isEmpty() && unstaged.isEmpty() && conflicts.isEmpty()
}

/** A local Git repository. Every call blocks on disk I/O, so use it off the main thread. */
class GitRepo private constructor(private val repository: Repository) : AutoCloseable {
    val workTree: File get() = repository.workTree

    fun status(): RepoStatus {
        val status = Git.wrap(repository).status().call()
        fun changes(paths: Set<String>, kind: ChangeKind) = paths.map { Change(it, kind) }
        val tracking = repository.branch?.let { BranchTrackingStatus.of(repository, it) }
        return RepoStatus(
            branch = repository.branch ?: "HEAD",
            detached = repository.fullBranch?.startsWith("refs/heads/") != true,
            ahead = tracking?.aheadCount ?: 0,
            behind = tracking?.behindCount ?: 0,
            hasUpstream = tracking != null,
            staged = (changes(status.added, ChangeKind.ADDED) + changes(status.changed, ChangeKind.MODIFIED) +
                changes(status.removed, ChangeKind.DELETED)).sortedBy { it.path },
            unstaged = (changes(status.modified, ChangeKind.MODIFIED) + changes(status.missing, ChangeKind.DELETED) +
                changes(status.untracked, ChangeKind.UNTRACKED)).sortedBy { it.path },
            conflicts = changes(status.conflicting, ChangeKind.CONFLICT).sortedBy { it.path },
        )
    }

    fun stage(changes: List<Change>) {
        val git = Git.wrap(repository)
        val (deleted, others) = changes.partition { it.kind == ChangeKind.DELETED }
        if (others.isNotEmpty()) git.add().apply { others.forEach { addFilepattern(it.path) } }.call()
        if (deleted.isNotEmpty()) git.rm().apply { deleted.forEach { addFilepattern(it.path) } }.call()
    }

    fun unstage(changes: List<Change>) {
        if (changes.isEmpty()) return
        Git.wrap(repository).reset().apply { changes.forEach { addPath(it.path) } }.call()
    }

    /** Throws away the working tree version. Untracked files are deleted. */
    fun discard(change: Change) {
        if (change.kind == ChangeKind.UNTRACKED) {
            File(workTree, change.path).delete()
        } else {
            Git.wrap(repository).checkout().addPath(change.path).call()
        }
    }

    fun hasIdentity(): Boolean {
        val config = repository.config
        return !config.getString("user", null, "name").isNullOrBlank() &&
            !config.getString("user", null, "email").isNullOrBlank()
    }

    /** @return the abbreviated id of the new commit. */
    fun commit(message: String, amend: Boolean = false, identity: Pair<String, String>? = null): String {
        val command = Git.wrap(repository).commit()
            .setMessage(message)
            .setAmend(amend)
            .setAllowEmpty(amend)
            .setNoVerify(true) // hooks are not supported
        if (identity != null) {
            val person = PersonIdent(identity.first, identity.second)
            command.setCommitter(person)
            if (!amend) command.setAuthor(person)
        }
        return command.call().abbreviate(7).name()
    }

    /** Text of [path] in the last commit, or null if it is not there or is binary or too large. */
    fun headText(path: String): String? {
        val tree = repository.resolve("HEAD^{tree}") ?: return null
        return TreeWalk.forPath(repository, path, tree)?.use { walk -> read(walk.getObjectId(0)) }
    }

    /** Text of [path] in the index (staged version). */
    fun indexText(path: String): String? =
        repository.readDirCache().getEntry(path)?.objectId?.let(::read)

    fun lastCommitMessage(): String? =
        runCatching { Git.wrap(repository).log().setMaxCount(1).call().firstOrNull()?.fullMessage?.trim() }.getOrNull()

    private fun read(id: org.eclipse.jgit.lib.ObjectId): String? = runCatching {
        val bytes = repository.open(id).getBytes(MAX_BYTES)
        if (RawText.isBinary(bytes)) null else bytes.toString(Charsets.UTF_8)
    }.getOrNull()

    override fun close() = repository.close()

    companion object {
        private const val MAX_BYTES = 4 * 1024 * 1024

        /** Opens the repository containing [directory], looking in parent folders too. */
        fun open(directory: File): GitRepo? = runCatching {
            val builder = FileRepositoryBuilder().findGitDir(directory)
            if (builder.gitDir == null) null else GitRepo(builder.build())
        }.getOrNull()

        fun init(directory: File): GitRepo =
            GitRepo(Git.init().setDirectory(directory).setInitialBranch("main").call().repository)
    }
}
