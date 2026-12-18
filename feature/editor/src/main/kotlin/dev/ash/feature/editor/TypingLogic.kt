// SPDX-License-Identifier: Apache-2.0
// Copyright 2026 wh2tedev

package dev.ash.feature.editor

/** Text analysis behind tag closing and smart dedent. Pure functions, covered by unit tests. */
internal object TagLogic {
    private val VOID = setOf(
        "area", "base", "br", "col", "embed", "hr", "img", "input", "link", "meta", "source", "track", "wbr",
    )
    // Attribute values may hold ">" when quoted, or inside one level of JSX braces.
    private val TAG = Regex("""<(/?)([A-Za-z][\w:.-]*)((?:"[^"]*"|'[^']*'|\{[^{}]*\}|[^<>"'{}])*?)(/?)>""")
    private val COMMENT = Regex("""<!--[\s\S]*?(-->|$)""")
    private val RAW = Regex("""<(script|style)\b[^<>]*>""", RegexOption.IGNORE_CASE)

    private fun isVoid(name: String, markup: Markup) = markup == Markup.HTML && name.lowercase() in VOID

    /** The closing tag to insert when ">" is typed after [before], or null. */
    fun closingTag(before: String, after: String, markup: Markup): String? {
        val text = COMMENT.replace("$before>", "")
        val tag = TAG.findAll(text).lastOrNull()?.takeIf { it.range.last == text.lastIndex } ?: return null
        val (slash, name, _, selfClosing) = tag.destructured
        if (slash.isNotEmpty() || selfClosing.isNotEmpty() || isVoid(name, markup)) return null
        // In JSX, "List<String>" is a type argument, not an element.
        if (markup == Markup.JSX && text.getOrNull(tag.range.first - 1)?.isLetterOrDigit() == true) return null
        if (markup != Markup.JSX) {
            val raw = RAW.findAll(text).lastOrNull()
            // Comparisons inside scripts and styles are not tags.
            if (raw != null && raw.range.last != text.lastIndex &&
                text.indexOf("</${raw.groupValues[1]}", raw.range.last, ignoreCase = true) < 0
            ) return null
        }
        val tags = TAG.findAll(COMMENT.replace("$before>$after", "")).filter { it.groupValues[2] == name }.toList()
        val closers = tags.count { it.groupValues[1] == "/" }
        val openers = tags.count { it.groupValues[1].isEmpty() && it.groupValues[4].isEmpty() }
        return if (closers >= openers) null else "</$name>"
    }

    /** Name of the innermost element still open at the end of [before]. */
    fun openElement(before: String, markup: Markup): String? {
        val open = ArrayList<String>()
        for (tag in TAG.findAll(COMMENT.replace(before, ""))) {
            val (slash, name, _, selfClosing) = tag.destructured
            if (slash.isNotEmpty()) {
                val match = open.lastIndexOf(name)
                if (match >= 0) while (open.size > match) open.removeAt(open.lastIndex)
            } else if (selfClosing.isEmpty() && !isVoid(name, markup)) {
                open.add(name)
            }
        }
        return open.lastOrNull()
    }
}

internal object IndentLogic {
    /** Indentation of the line holding the bracket that [closer] would close, skipping strings and comments. */
    fun openerIndent(before: String, closer: Char, language: CodeLanguage): String? {
        val opener = when (closer) { '}' -> '{'; ')' -> '('; ']' -> '['; else -> return null }
        val stack = ArrayList<String>()
        var lineStart = 0
        var i = 0
        val block = language.blockComment
        while (i < before.length) {
            val c = before[i]
            val line = language.lineComment
            when {
                c == '\n' -> lineStart = i + 1
                line != null && before.startsWith(line, i) -> {
                    i = before.indexOf('\n', i).let { if (it < 0) before.length else it }
                    continue
                }
                block != null && before.startsWith(block.first, i) -> {
                    val end = before.indexOf(block.second, i + block.first.length)
                    i = if (end < 0) before.length else end + block.second.length
                    continue
                }
                c == '"' || c == '\'' || c == '`' -> {
                    var end = i + 1
                    while (end < before.length && before[end] != c && (c == '`' || before[end] != '\n')) {
                        if (before[end] == '\\') end++
                        end++
                    }
                    i = end + 1
                    continue
                }
                c == opener -> stack.add(before.substring(lineStart).takeWhile { it == ' ' || it == '\t' })
                c == closer -> stack.removeLastOrNull()
            }
            i++
        }
        return stack.lastOrNull()
    }
}

internal object CommentLogic {
    /** Comments every line, or uncomments them if all non-blank lines already are. */
    fun toggle(lines: List<String>, language: CodeLanguage): List<String> {
        val line = language.lineComment
        val block = language.blockComment
        val filled = lines.filter { it.isNotBlank() }
        if (filled.isEmpty()) return lines
        if (line != null) {
            if (filled.all { it.trimStart().startsWith(line) }) {
                return lines.map {
                    val at = it.indexOf(line)
                    if (at < 0) it else it.removeRange(at, at + line.length + if (it.getOrNull(at + line.length) == ' ') 1 else 0)
                }
            }
            val indent = filled.minOf { text -> text.takeWhile(Char::isWhitespace).length }
            return lines.map { if (it.isBlank()) it else it.substring(0, indent) + "$line " + it.substring(indent) }
        }
        if (block == null) return lines
        val (open, close) = block
        val commented = lines.first().trimStart().startsWith(open) && lines.last().trimEnd().endsWith(close)
        val result = lines.toMutableList()
        if (commented) {
            result[0] = result[0].replaceFirst(Regex(Regex.escape(open) + " ?"), "")
            val last = result.last()
            val at = last.lastIndexOf(close)
            if (at >= 0) result[result.lastIndex] = last.removeRange(at, at + close.length).trimEnd()
        } else {
            val indent = result[0].takeWhile(Char::isWhitespace)
            result[0] = "$indent$open ${result[0].substring(indent.length)}"
            result[result.lastIndex] = "${result.last()} $close"
        }
        return result
    }
}
