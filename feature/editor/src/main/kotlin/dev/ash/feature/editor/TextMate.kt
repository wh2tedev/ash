// SPDX-License-Identifier: Apache-2.0
// Copyright 2026 wh2tedev

package dev.ash.feature.editor

import android.content.Context
import io.github.rosemoe.sora.langs.textmate.registry.FileProviderRegistry
import io.github.rosemoe.sora.langs.textmate.registry.GrammarRegistry
import io.github.rosemoe.sora.langs.textmate.registry.ThemeRegistry
import io.github.rosemoe.sora.langs.textmate.registry.model.ThemeModel
import io.github.rosemoe.sora.langs.textmate.registry.provider.AssetsFileResolver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.eclipse.tm4e.core.registry.IThemeSource

/** Loads themes and grammars off the main thread. Downloaded grammars load on first use. */
internal object TextMate {
    const val DARK = "ash-dark"
    const val LIGHT = "ash-light"

    private val mutex = Mutex()
    private var ready = false
    private val vendorScopes = HashMap<String, String?>()

    /** Returns the grammar scope for [language], or null to show it as plain text. */
    suspend fun prepare(context: Context, language: CodeLanguage): String? = mutex.withLock {
        withContext(Dispatchers.Default) {
            loadBase(context)
            language.requires.forEach(::loadVendor)
            language.grammar?.let(::loadVendor) ?: language.scope
        }
    }

    private fun loadBase(context: Context) {
        if (ready) return
        val files = FileProviderRegistry.getInstance()
        files.addFileProvider(AssetsFileResolver(context.applicationContext.assets))
        for (name in listOf(DARK, LIGHT)) {
            val path = "textmate/$name.json"
            val source = IThemeSource.fromInputStream(files.tryGetInputStream(path), path, null)
            ThemeRegistry.getInstance().loadTheme(ThemeModel(source, name).apply { isDark = name == DARK })
        }
        GrammarRegistry.getInstance().loadGrammars("textmate/languages.json")
        ready = true
    }

    // A broken or missing grammar only affects its own language.
    private fun loadVendor(name: String): String? = vendorScopes.getOrPut(name) {
        runCatching {
            GrammarRegistry.getInstance().loadGrammars("textmate/vendor/$name.registry.json").first().scopeName
        }.getOrNull()
    }
}
