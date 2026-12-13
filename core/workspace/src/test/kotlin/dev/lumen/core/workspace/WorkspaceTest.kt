package dev.lumen.core.workspace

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
        TextFiles.write(file, snapshot.text, snapshot.hasBom, snapshot.lineEnding)

        assertEquals("\uFEFFone\r\ntwo", file.readText())
    }

    @Test
    fun `mixed line endings use the majority convention when saved`() {
        val file = temp.newFile("mixed.txt")
        file.writeText("one\r\ntwo\r\nthree\nfour")

        val snapshot = TextFiles.read(file)
        TextFiles.write(file, snapshot.text, snapshot.hasBom, snapshot.lineEnding)

        assertEquals("one\r\ntwo\r\nthree\r\nfour", file.readText())
        assertEquals("one\ntwo\nthree\nfour", snapshot.text)
    }
}
