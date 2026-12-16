package dev.lumen.core.workspace

import org.junit.Assert.assertEquals
import org.junit.Test

class LineDiffTest {
    private fun lines(text: String) = LineDiff.lines(text)

    @Test
    fun `classifies added, modified and deleted lines`() {
        val old = lines("a\nb\nc\nd\ne\n")
        val new = lines("a\nB\nc\nnew\nd\n")
        val gutter = LineDiff.gutter(old, new)
        assertEquals(listOf(1), gutter.modified)
        assertEquals(listOf(3), gutter.added)
        assertEquals(listOf(4), gutter.deletions) // "e" was removed after the last line
    }

    @Test
    fun `identical texts have no changes`() {
        val text = lines("x\ny\n")
        assertEquals(0, LineDiff.diff(text, text).count { it.kind != LineDiff.Kind.EQUAL })
        assertEquals(emptyList<LineDiff.DiffLine>(), LineDiff.unified(text, text))
    }

    @Test
    fun `unified diff has hunk headers and context`() {
        val old = lines((1..10).joinToString("\n"))
        val new = lines((1..10).joinToString("\n").replace("5", "five"))
        val diff = LineDiff.unified(old, new, context = 1)
        assertEquals("@@ -4,3 +4,3 @@", diff.first().text)
        assertEquals(
            listOf(LineDiff.LineType.CONTEXT, LineDiff.LineType.REMOVE, LineDiff.LineType.ADD, LineDiff.LineType.CONTEXT),
            diff.drop(1).map { it.type },
        )
    }

    @Test
    fun `line endings do not count as changes`() {
        assertEquals(lines("a\r\nb\r\n"), lines("a\nb\n"))
    }
}
