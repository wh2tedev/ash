// SPDX-License-Identifier: Apache-2.0
// Copyright 2026 wh2tedev

package dev.ash.feature.editor

import android.os.Bundle
import io.github.rosemoe.sora.lang.Language
import io.github.rosemoe.sora.lang.completion.CompletionHelper
import io.github.rosemoe.sora.lang.completion.CompletionPublisher
import io.github.rosemoe.sora.lang.completion.SimpleSnippetCompletionItem
import io.github.rosemoe.sora.lang.completion.SnippetDescription
import io.github.rosemoe.sora.lang.completion.snippet.parser.CodeSnippetParser
import io.github.rosemoe.sora.text.CharPosition
import io.github.rosemoe.sora.text.ContentReference

/** Adds Jetpack Compose and Kotlin live templates on top of a grammar-based language. */
internal class KotlinSnippetLanguage(private val base: Language) : Language by base {
    override fun requireAutoComplete(
        content: ContentReference,
        position: CharPosition,
        publisher: CompletionPublisher,
        extraArguments: Bundle,
    ) {
        val prefix = CompletionHelper.computePrefix(content, position) { Character.isJavaIdentifierPart(it) }
        if (prefix.isNotEmpty()) {
            SNIPPETS.filter { (trigger, _) -> trigger.startsWith(prefix, ignoreCase = true) }
                .forEach { (trigger, body) ->
                    val snippet = SnippetDescription(prefix.length, CodeSnippetParser.parse(body), true)
                    publisher.addItem(SimpleSnippetCompletionItem(trigger, "Live template", snippet))
                }
        }
        base.requireAutoComplete(content, position, publisher, extraArguments)
    }

    private companion object {
        val SNIPPETS = listOf(
            "comp" to "@Composable\nfun \${1:Name}(modifier: Modifier = Modifier) {\n\t\$0\n}",
            "prev" to "@Preview(showBackground = true)\n@Composable\nprivate fun \${1:Name}Preview() {\n\t\$0\n}",
            "remember" to "var \${1:value} by remember { mutableStateOf(\${2:initial}) }\$0",
            "column" to "Column(modifier = \${1:Modifier}) {\n\t\$0\n}",
            "row" to "Row(modifier = \${1:Modifier}) {\n\t\$0\n}",
            "box" to "Box(modifier = \${1:Modifier}) {\n\t\$0\n}",
            "lazy" to "LazyColumn {\n\titems(\${1:list}) { \${2:item} ->\n\t\t\$0\n\t}\n}",
            "effect" to "LaunchedEffect(\${1:Unit}) {\n\t\$0\n}",
            "fun" to "fun \${1:name}(\${2}) {\n\t\$0\n}",
        )
    }
}
