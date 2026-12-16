package dev.lumen.core.git

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class GitRepoTest {
    @get:Rule
    val temp = TemporaryFolder()

    private val identity = "Test" to "test@example.com"

    private fun repo() = GitRepo.init(temp.root)

    @Test
    fun `a new file goes from untracked to staged to committed`() {
        val repo = repo()
        File(temp.root, "a.txt").writeText("one\n")

        assertEquals(listOf(Change("a.txt", ChangeKind.UNTRACKED)), repo.status().unstaged)

        repo.stage(repo.status().unstaged)
        assertEquals(listOf(Change("a.txt", ChangeKind.ADDED)), repo.status().staged)

        repo.commit("first", identity = identity)
        assertTrue(repo.status().isClean)
        assertEquals("one\n", repo.headText("a.txt"))
    }

    @Test
    fun `modified deleted and staged states are reported and reversible`() {
        val repo = repo()
        val file = File(temp.root, "a.txt").apply { writeText("one\n") }
        repo.stage(repo.status().unstaged)
        repo.commit("first", identity = identity)

        file.writeText("two\n")
        assertEquals(ChangeKind.MODIFIED, repo.status().unstaged.single().kind)

        repo.stage(repo.status().unstaged)
        assertEquals("two\n", repo.indexText("a.txt"))
        repo.unstage(repo.status().staged)
        assertTrue(repo.status().staged.isEmpty())

        repo.discard(repo.status().unstaged.single())
        assertEquals("one\n", file.readText())

        file.delete()
        assertEquals(ChangeKind.DELETED, repo.status().unstaged.single().kind)
        repo.stage(repo.status().unstaged)
        assertEquals(ChangeKind.DELETED, repo.status().staged.single().kind)
    }

    @Test
    fun `reports the branch and finds a repository from a subfolder`() {
        repo()
        val sub = temp.newFolder("sub")
        assertEquals("main", GitRepo.open(sub)?.status()?.branch)
        assertNull(GitRepo.open(File(temp.root.parentFile, "nowhere-" + System.nanoTime())))
    }
}
