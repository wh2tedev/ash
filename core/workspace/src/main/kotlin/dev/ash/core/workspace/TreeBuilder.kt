// SPDX-License-Identifier: Apache-2.0
// Copyright 2026 wh2tedev

package dev.ash.core.workspace

import java.io.File

/**
 * One visible row of the project tree.
 *
 * [label] differs from the file name when empty intermediate folders are compacted
 * (`com/example/app`), as IntelliJ does for packages.
 */
data class TreeRow(
    val file: File,
    val label: String,
    val depth: Int,
    val isDirectory: Boolean,
    val isExpanded: Boolean,
    /** Folder that owns the expanded state: the first one of a compacted chain. */
    val anchor: File = file,
)

/** Flattens the expanded part of a tree into rows suitable for a lazy list. */
fun buildTree(root: File, expanded: Set<File>, children: (File) -> List<FileEntry>): List<TreeRow> {
    val rows = mutableListOf<TreeRow>()

    fun visit(directory: File, depth: Int) {
        for (entry in children(directory)) {
            var file = entry.file
            var label = entry.name
            val isOpen = entry.isDirectory && file in expanded
            var openTarget = entry.file
            if (isOpen) {
                while (true) {
                    val only = children(openTarget).singleOrNull()?.takeIf { it.isDirectory } ?: break
                    openTarget = only.file
                    label += "/" + only.name
                }
                file = openTarget
            }
            rows += TreeRow(file, label, depth, entry.isDirectory, isOpen, anchor = entry.file)
            // Expansion is tracked on the first folder of a compacted chain.
            if (isOpen) visit(openTarget, depth + 1)
        }
    }

    visit(root, 0)
    return rows
}
