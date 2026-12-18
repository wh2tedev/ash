// SPDX-License-Identifier: Apache-2.0
// Copyright 2026 wh2tedev

package dev.ash.feature.editor

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.io.File

class TypingLogicTest {
    private fun language(name: String) = CodeLanguage.of(File(name))

    @Test
    fun `closes an opening tag`() {
        assertEquals("</div>", TagLogic.closingTag("<div class=\"a>b\"", "", Markup.HTML))
        assertEquals("</div>", TagLogic.closingTag("<div><div", "</div>", Markup.HTML))
    }

    @Test
    fun `leaves void, closed, script and generic cases alone`() {
        assertNull(TagLogic.closingTag("<br", "", Markup.HTML))
        assertNull(TagLogic.closingTag("<img />", "", Markup.HTML))
        assertNull(TagLogic.closingTag("<p", "</p>", Markup.HTML))
        assertNull(TagLogic.closingTag("<script>if (a <b && c", "</script>", Markup.HTML))
        assertNull(TagLogic.closingTag("const a: List<String", "", Markup.JSX))
    }

    @Test
    fun `finds the innermost open element`() {
        assertEquals("ul", TagLogic.openElement("<div><ul><li>a</li><br>", Markup.HTML))
    }

    @Test
    fun `dedent ignores brackets in strings and comments`() {
        val code = "    if (a) {\n        b(\"}\") // }\n        "
        assertEquals("    ", IndentLogic.openerIndent(code, '}', language("a.kt")))
    }

    @Test
    fun `comment toggling is reversible`() {
        val lines = listOf("  a()", "", "    b()")
        val commented = CommentLogic.toggle(lines, language("a.kt"))
        assertEquals(listOf("  // a()", "", "  //   b()"), commented)
        assertEquals(lines, CommentLogic.toggle(commented, language("a.kt")))
    }
}
