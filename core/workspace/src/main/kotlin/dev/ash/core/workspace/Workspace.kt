// SPDX-License-Identifier: Apache-2.0
// Copyright 2026 wh2tedev

package dev.ash.core.workspace

import java.io.File
import java.io.IOException

/**
 * A project opened from local storage.
 *
 * All mutations are confined to [root]. Functions block on disk I/O, so call them off the main thread.
 */
class Workspace(val root: File) {
    val name: String get() = root.name.ifEmpty { root.path }

    /** Lists [directory] with folders first, then case-insensitive by name. */
    fun list(directory: File, showHidden: Boolean): List<FileEntry> =
        directory.listFiles().orEmpty()
            .filter { showHidden || !it.name.startsWith(".") }
            .map { FileEntry(it, it.isDirectory) }
            .sortedWith(compareBy<FileEntry> { !it.isDirectory }.thenBy(String.CASE_INSENSITIVE_ORDER) { it.name })

    fun createFile(parent: File, name: String): File = target(parent, name).also {
        if (!it.createNewFile()) throw IOException("Could not create $name")
    }

    fun createDirectory(parent: File, name: String): File = target(parent, name).also {
        if (!it.mkdir()) throw IOException("Could not create $name")
    }

    fun rename(file: File, newName: String): File {
        require(file != root) { "The project root cannot be renamed" }
        val destination = target(checkNotNull(file.parentFile), newName)
        if (!file.renameTo(destination)) throw IOException("Could not rename ${file.name}")
        return destination
    }

    fun delete(file: File) {
        require(file != root && contains(file)) { "Refusing to delete outside the project" }
        deleteTree(file)
    }

    /** Project files for quick open, skipping build output and VCS metadata. */
    fun allFiles(limit: Int = 20_000): List<File> =
        root.walkTopDown()
            .onEnter { it == root || (it.name !in IGNORED && !isSymlink(it)) }
            .filter { it.isFile }
            .take(limit)
            .toList()

    private fun contains(file: File): Boolean {
        // Resolve the parent only, so deleting a symlink removes the link and never its target.
        val parent = file.absoluteFile.parentFile?.canonicalFile ?: return false
        return parent.toPath().startsWith(root.canonicalFile.toPath())
    }

    private fun target(parent: File, name: String): File {
        require(name.isNotBlank() && name != "." && name != ".." && '/' !in name) { "Invalid name" }
        val destination = File(parent, name)
        require(contains(destination)) { "Target is outside the project" }
        if (destination.exists()) throw IOException("$name already exists")
        return destination
    }

    private fun deleteTree(file: File) {
        if (file.isDirectory && !isSymlink(file)) file.listFiles()?.forEach(::deleteTree)
        if (!file.delete()) throw IOException("Could not delete ${file.name}")
    }

    private fun isSymlink(file: File) = java.nio.file.Files.isSymbolicLink(file.toPath())

    companion object {
        private val IGNORED = setOf(".git", ".gradle", "build", "node_modules", ".idea")
    }
}

data class FileEntry(val file: File, val isDirectory: Boolean) {
    val name: String get() = file.name
}
