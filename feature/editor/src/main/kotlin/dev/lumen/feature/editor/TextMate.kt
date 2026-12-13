package dev.lumen.feature.editor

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

/** One-time loading of grammars and themes, off the main thread. */
internal object TextMate {
    const val DARK = "lumen-dark"
    const val LIGHT = "lumen-light"

    private val mutex = Mutex()
    private var loaded = false

    suspend fun load(context: Context) = mutex.withLock {
        if (loaded) return@withLock
        withContext(Dispatchers.Default) {
            val files = FileProviderRegistry.getInstance()
            files.addFileProvider(AssetsFileResolver(context.applicationContext.assets))
            for (name in listOf(DARK, LIGHT)) {
                val path = "textmate/$name.json"
                val source = IThemeSource.fromInputStream(files.tryGetInputStream(path), path, null)
                ThemeRegistry.getInstance().loadTheme(ThemeModel(source, name).apply { isDark = name == DARK })
            }
            GrammarRegistry.getInstance().loadGrammars("textmate/languages.json")
        }
        loaded = true
    }
}
