// SPDX-License-Identifier: Apache-2.0
// Copyright 2026 wh2tedev

package dev.ash.core.workspace

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class WorkspaceTest {
    @get:Rule
    val temp = TemporaryFolder()

    @Test
    fun `folders are listed before files and hidden entries are filtered`() {
        temp.newFile("a.kt")
        temp.newFolder("zeta")
        temp.newFile(".env")

        val names = Workspace(temp.root).list(temp.root, showHidden = false).map { it.name }

        assertEquals(listOf("zeta", "a.kt"), names)
    }

    @Test
    fun `expanded single child folders are compacted`() {
        temp.newFolder("com", "example", "app")
        val workspace = Workspace(temp.root)

        val rows = buildTree(temp.root, setOf(File(temp.root, "com"))) { workspace.list(it, false) }

        assertEquals("com/example/app", rows.single().label)
    }

    @Test
    fun `names cannot escape the project`() {
        assertThrows(IllegalArgumentException::class.java) {
            Workspace(temp.root).createFile(temp.root, "../outside")
        }
    }

    @Test
    fun `writing preserves the byte order mark and line endings`() {
        val file = temp.newFile("a.txt")
        file.writeText("\uFEFFone\r\ntwo")

        val snapshot = TextFiles.read(file)
        TextFiles.write(file, snapshot.text, snapshot.hasBom)

        assertEquals("\uFEFFone\r\ntwo", file.readText())
    }
}
