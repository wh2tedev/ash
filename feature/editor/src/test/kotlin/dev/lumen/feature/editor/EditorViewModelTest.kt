package dev.lumen.feature.editor

import dev.lumen.core.workspace.LineEnding
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EditorViewModelTest {
    @Test
    fun `engine text updates document revision and dirty state only when text changes`() {
        val viewModel = EditorViewModel()
        val document = OpenDocument(File("sample.kt"), "before", false, 0L, LineEnding.LF)
        viewModel.documents.add(document)

        viewModel.synchronizeText(document, "after", EditorEngineKind.CODE_MIRROR)

        assertEquals("after", document.text)
        assertEquals(1, document.revision)
        assertTrue(document.isDirty)
        assertEquals(EditorEngineKind.CODE_MIRROR, document.lastEditedBy)

        viewModel.synchronizeText(document, "after", EditorEngineKind.CODE_MIRROR)

        assertEquals(1, document.revision)
        assertTrue(document.isDirty)
    }

    @Test
    fun `opening document starts clean at revision zero`() {
        val document = OpenDocument(File("sample.kt"), "text", false, 0L, LineEnding.LF)

        assertFalse(document.isDirty)
        assertEquals(0, document.revision)
    }
}
