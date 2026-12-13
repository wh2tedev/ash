package dev.lumen.feature.editor

import java.io.File

/** Maps file names to TextMate grammars. Add a language here and in assets/textmate. */
enum class CodeLanguage(val label: String, val scope: String?, vararg val extensions: String) {
    KOTLIN("Kotlin", "source.kotlin", "kt", "kts"),
    JAVA("Java", "source.java", "java"),
    XML("XML", "text.xml", "xml", "svg"),
    PYTHON("Python", "source.python", "py"),
    JAVASCRIPT("JavaScript", "source.js", "js", "mjs", "cjs"),
    HTML("HTML", "text.html.basic", "html", "htm"),
    MARKDOWN("Markdown", "text.html.markdown", "md"),
    LUA("Lua", "source.lua", "lua"),
    PLAIN("Plain text", null);

    val extension: String get() = extensions.firstOrNull().orEmpty()

    companion object {
        fun of(file: File): CodeLanguage =
            entries.firstOrNull { file.extension.lowercase() in it.extensions } ?: PLAIN
    }
}
