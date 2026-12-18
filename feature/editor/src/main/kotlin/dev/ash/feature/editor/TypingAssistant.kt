// SPDX-License-Identifier: Apache-2.0
// Copyright 2026 wh2tedev

package dev.ash.feature.editor

import dev.ash.core.settings.EditorSettings
import io.github.rosemoe.sora.widget.CodeEditor
import io.github.rosemoe.sora.widget.TypingAssistant

/** How far back the analysis looks, which bounds the cost of a keystroke in huge files. */
private const val LOOK_BEHIND = 200_000

/** Closes markup tags and re-indents closing brackets while typing. */
internal class AshTypingAssistant(
    private val language: CodeLanguage,
    private val settings: EditorSettings,
) : TypingAssistant {

    override fun onType(editor: CodeEditor, text: CharSequence): Boolean {
        if (text.length != 1 || editor.cursor.isSelected) return false
        val typed = text[0]
        val markup = language.markup
        return when {
            settings.autoCloseTags && markup != Markup.NONE && typed == '>' -> closeTag(editor)
            settings.autoCloseTags && markup != Markup.NONE && typed == '/' -> completeEndTag(editor)
            settings.autoCloseTags && markup != Markup.NONE && typed == '\n' -> openTagBody(editor)
            settings.smartDedent && markup == Markup.NONE && typed in "})]" -> dedent(editor, typed)
            else -> false
        }
    }

    private fun before(editor: CodeEditor): String {
        val index = editor.cursor.left
        return editor.text.substring((index - LOOK_BEHIND).coerceAtLeast(0), index)
    }

    private fun after(editor: CodeEditor): String {
        val index = editor.cursor.left
        return editor.text.substring(index, (index + LOOK_BEHIND).coerceAtMost(editor.text.length))
    }

    private fun closeTag(editor: CodeEditor): Boolean {
        val closing = TagLogic.closingTag(before(editor), after(editor), language.markup) ?: return false
        editor.commitText(">", false, false)
        val line = editor.cursor.leftLine
        val column = editor.cursor.leftColumn
        editor.text.insert(line, column, closing)
        editor.setSelection(line, column)
        return true
    }

    private fun completeEndTag(editor: CodeEditor): Boolean {
        val before = before(editor)
        if (!before.endsWith("<")) return false
        val name = TagLogic.openElement(before.dropLast(1), language.markup) ?: return false
        editor.commitText("/$name>", false, false)
        return true
    }

    /** Enter between an opening and a closing tag leaves an indented empty line between them. */
    private fun openTagBody(editor: CodeEditor): Boolean {
        val line = editor.cursor.leftLine
        val content = editor.text.getLine(line).toString()
        val column = editor.cursor.leftColumn
        val head = content.substring(0, column)
        if (!head.endsWith(">") || head.endsWith("/>") || !content.substring(column).startsWith("</")) return false
        val indent = content.takeWhile { it == ' ' || it == '\t' }
        val unit = if ('\t' in indent) "\t" else " ".repeat(editor.tabWidth)
        editor.commitText("\n$indent$unit\n$indent", false, false)
        editor.setSelection(line + 1, indent.length + unit.length)
        return true
    }

    private fun dedent(editor: CodeEditor, closer: Char): Boolean {
        val line = editor.cursor.leftLine
        val column = editor.cursor.leftColumn
        val head = editor.text.getLine(line).toString().substring(0, column)
        if (head.isEmpty() || head.isNotBlank()) return false
        val indent = IndentLogic.openerIndent(before(editor), closer, language) ?: return false
        if (indent == head) return false
        editor.text.replace(line, 0, line, column, indent)
        editor.setSelection(line, indent.length)
        editor.commitText(closer.toString(), false, false)
        return true
    }
}
