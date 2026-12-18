// SPDX-License-Identifier: Apache-2.0
// Copyright 2026 wh2tedev

package dev.ash.feature.editor

import io.github.rosemoe.sora.widget.CodeEditor

/** Line based commands. Line separators stay where they were, so CRLF files remain CRLF. */
object LineActions {
    private fun selection(editor: CodeEditor): IntRange {
        val cursor = editor.cursor
        // A selection ending at column 0 does not include that line.
        val end = if (cursor.isSelected && cursor.rightColumn == 0) cursor.rightLine - 1 else cursor.rightLine
        return cursor.leftLine..end.coerceAtLeast(cursor.leftLine)
    }

    private fun lines(editor: CodeEditor, range: IntRange) = range.map { editor.text.getLine(it).toString() }

    private fun write(editor: CodeEditor, range: IntRange, lines: List<String>) {
        val text = buildString {
            lines.forEachIndexed { index, line ->
                append(line)
                if (index < lines.lastIndex) append(editor.text.getLine(range.first + index).lineSeparator.content)
            }
        }
        editor.text.replace(range.first, 0, range.last, editor.text.getColumnCount(range.last), text)
    }

    fun toggleComment(editor: CodeEditor, language: CodeLanguage) {
        val range = selection(editor)
        val old = lines(editor, range)
        val new = CommentLogic.toggle(old, language)
        if (new == old) return
        val line = editor.cursor.leftLine
        val column = editor.cursor.leftColumn
        val shift = new[line - range.first].length - old[line - range.first].length
        write(editor, range, new)
        editor.setSelection(line, (column + shift).coerceIn(0, editor.text.getColumnCount(line)))
    }

    /** Moves the selected lines one step up ([delta] = -1) or down (1). */
    fun move(editor: CodeEditor, delta: Int) {
        val range = selection(editor)
        val target = if (delta < 0) range.first - 1 else range.last + 1
        if (target < 0 || target >= editor.text.lineCount) return
        val line = editor.cursor.leftLine
        val column = editor.cursor.leftColumn
        val block = lines(editor, range)
        val other = editor.text.getLine(target).toString()
        if (delta < 0) {
            write(editor, target..range.last, block + other)
        } else {
            write(editor, range.first..target, listOf(other) + block)
        }
        editor.setSelection(line + delta, column.coerceAtMost(editor.text.getColumnCount(line + delta)))
    }
}
