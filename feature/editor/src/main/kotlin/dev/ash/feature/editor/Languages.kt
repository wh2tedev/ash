// SPDX-License-Identifier: Apache-2.0
// Copyright 2026 wh2tedev

package dev.ash.feature.editor

import java.io.File

/** Tag syntax a language uses, which decides how tags are auto closed. */
enum class Markup { NONE, HTML, XML, JSX }

/**
 * A supported language. Grammars with a [scope] ship in the repository; those with a [grammar] name
 * are downloaded by scripts/fetch-grammars.sh and loaded on first use.
 */
data class CodeLanguage(
    val id: String,
    val label: String,
    val extensions: List<String>,
    val fileNames: List<String> = emptyList(),
    val lineComment: String? = null,
    val blockComment: Pair<String, String>? = null,
    val markup: Markup = Markup.NONE,
    val scope: String? = null,
    val grammar: String? = null,
    val requires: List<String> = emptyList(),
) {
    companion object {
        val PLAIN = CodeLanguage("plain", "Plain text", emptyList())

        val ALL = listOf(
            CodeLanguage("kotlin", "Kotlin", listOf("kt", "kts"), lineComment = "//", blockComment = "/*" to "*/", scope = "source.kotlin"),
            CodeLanguage("java", "Java", listOf("java"), lineComment = "//", blockComment = "/*" to "*/", scope = "source.java"),
            CodeLanguage("xml", "XML", listOf("xml", "svg", "xsd", "plist"), blockComment = "<!--" to "-->", markup = Markup.XML, scope = "text.xml"),
            CodeLanguage("html", "HTML", listOf("html", "htm", "xhtml"), blockComment = "<!--" to "-->", markup = Markup.HTML, scope = "text.html.basic", requires = listOf("css")),
            CodeLanguage("javascript", "JavaScript", listOf("js", "mjs", "cjs"), lineComment = "//", blockComment = "/*" to "*/", scope = "source.js"),
            CodeLanguage("python", "Python", listOf("py", "pyw", "pyi"), lineComment = "#", scope = "source.python"),
            CodeLanguage("markdown", "Markdown", listOf("md", "markdown"), blockComment = "<!--" to "-->", scope = "text.html.markdown"),
            CodeLanguage("lua", "Lua", listOf("lua"), lineComment = "--", blockComment = "--[[" to "]]", scope = "source.lua"),
            CodeLanguage("typescript", "TypeScript", listOf("ts", "mts", "cts"), lineComment = "//", blockComment = "/*" to "*/", grammar = "typescript"),
            CodeLanguage("tsx", "TSX", listOf("tsx"), lineComment = "//", blockComment = "/*" to "*/", markup = Markup.JSX, grammar = "tsx"),
            CodeLanguage("jsx", "JSX", listOf("jsx"), lineComment = "//", blockComment = "/*" to "*/", markup = Markup.JSX, grammar = "jsx"),
            CodeLanguage("json", "JSON", listOf("json"), grammar = "json"),
            CodeLanguage("jsonc", "JSON with comments", listOf("jsonc", "json5"), lineComment = "//", blockComment = "/*" to "*/", grammar = "jsonc"),
            CodeLanguage("css", "CSS", listOf("css"), blockComment = "/*" to "*/", grammar = "css"),
            CodeLanguage("scss", "SCSS", listOf("scss"), lineComment = "//", blockComment = "/*" to "*/", grammar = "scss", requires = listOf("css")),
            CodeLanguage("less", "Less", listOf("less"), lineComment = "//", blockComment = "/*" to "*/", grammar = "less", requires = listOf("css")),
            CodeLanguage("c", "C", listOf("c", "h"), lineComment = "//", blockComment = "/*" to "*/", grammar = "c"),
            CodeLanguage("cpp", "C++", listOf("cpp", "cc", "cxx", "hpp", "hh", "hxx", "ino"), lineComment = "//", blockComment = "/*" to "*/", grammar = "cpp", requires = listOf("c", "cpp-macro")),
            CodeLanguage("csharp", "C#", listOf("cs", "csx"), lineComment = "//", blockComment = "/*" to "*/", grammar = "csharp"),
            CodeLanguage("go", "Go", listOf("go"), lineComment = "//", blockComment = "/*" to "*/", grammar = "go"),
            CodeLanguage("rust", "Rust", listOf("rs"), lineComment = "//", blockComment = "/*" to "*/", grammar = "rust"),
            CodeLanguage("php", "PHP", listOf("php", "phtml"), lineComment = "//", blockComment = "/*" to "*/", markup = Markup.HTML, grammar = "php", requires = listOf("css")),
            CodeLanguage("ruby", "Ruby", listOf("rb", "rake", "gemspec"), fileNames = listOf("Gemfile", "Rakefile"), lineComment = "#", grammar = "ruby"),
            CodeLanguage("swift", "Swift", listOf("swift"), lineComment = "//", blockComment = "/*" to "*/", grammar = "swift"),
            CodeLanguage("dart", "Dart", listOf("dart"), lineComment = "//", blockComment = "/*" to "*/", grammar = "dart"),
            CodeLanguage("shellscript", "Shell", listOf("sh", "bash", "zsh"), fileNames = listOf(".bashrc", ".zshrc", ".profile", "gradlew"), lineComment = "#", grammar = "shellscript"),
            CodeLanguage("sql", "SQL", listOf("sql"), lineComment = "--", blockComment = "/*" to "*/", grammar = "sql"),
            CodeLanguage("yaml", "YAML", listOf("yml", "yaml"), lineComment = "#", grammar = "yaml"),
            CodeLanguage("toml", "TOML", listOf("toml"), lineComment = "#", grammar = "toml"),
            CodeLanguage("ini", "INI", listOf("ini", "cfg", "conf", "properties"), fileNames = listOf(".editorconfig", ".gitconfig"), lineComment = "#", grammar = "ini"),
            CodeLanguage("groovy", "Groovy", listOf("groovy", "gradle"), fileNames = listOf("Jenkinsfile"), lineComment = "//", blockComment = "/*" to "*/", grammar = "groovy"),
            CodeLanguage("docker", "Dockerfile", listOf("dockerfile"), fileNames = listOf("Dockerfile"), lineComment = "#", grammar = "docker"),
            CodeLanguage("make", "Makefile", listOf("mk"), fileNames = listOf("Makefile", "makefile"), lineComment = "#", grammar = "make"),
            CodeLanguage("cmake", "CMake", listOf("cmake"), fileNames = listOf("CMakeLists.txt"), lineComment = "#", grammar = "cmake"),
            CodeLanguage("vue", "Vue", listOf("vue"), blockComment = "<!--" to "-->", markup = Markup.HTML, grammar = "vue", requires = listOf("css", "typescript", "scss")),
            CodeLanguage("svelte", "Svelte", listOf("svelte"), blockComment = "<!--" to "-->", markup = Markup.HTML, grammar = "svelte", requires = listOf("css", "typescript")),
            CodeLanguage("powershell", "PowerShell", listOf("ps1", "psm1"), lineComment = "#", grammar = "powershell"),
            CodeLanguage("r", "R", listOf("r"), lineComment = "#", grammar = "r"),
            CodeLanguage("scala", "Scala", listOf("scala", "sbt"), lineComment = "//", blockComment = "/*" to "*/", grammar = "scala"),
            CodeLanguage("perl", "Perl", listOf("pl", "pm"), lineComment = "#", grammar = "perl"),
            CodeLanguage("objective-c", "Objective-C", listOf("m"), lineComment = "//", blockComment = "/*" to "*/", grammar = "objective-c"),
            CodeLanguage("graphql", "GraphQL", listOf("graphql", "gql"), lineComment = "#", grammar = "graphql"),
            CodeLanguage("proto", "Protocol Buffers", listOf("proto"), lineComment = "//", blockComment = "/*" to "*/", grammar = "proto"),
            CodeLanguage("diff", "Diff", listOf("diff", "patch"), grammar = "diff"),
            CodeLanguage("zig", "Zig", listOf("zig"), lineComment = "//", grammar = "zig"),
            CodeLanguage("elixir", "Elixir", listOf("ex", "exs"), lineComment = "#", grammar = "elixir"),
            CodeLanguage("haskell", "Haskell", listOf("hs"), lineComment = "--", blockComment = "{-" to "-}", grammar = "haskell"),
        )

        fun of(file: File): CodeLanguage =
            ALL.firstOrNull { file.name in it.fileNames }
                ?: ALL.firstOrNull { file.extension.lowercase() in it.extensions }
                ?: PLAIN
    }
}
