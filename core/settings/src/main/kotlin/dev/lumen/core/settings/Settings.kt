package dev.lumen.core.settings

import android.content.Context
import java.io.File

enum class ThemeMode { SYSTEM, DARK, LIGHT }

data class EditorSettings(
    val fontSize: Float = 14f,
    val tabWidth: Int = 4,
    val wordWrap: Boolean = false,
    val lineNumbers: Boolean = true,
    val stickyScroll: Boolean = true,
    val minimap: Boolean = false,
    val skipClosingPairs: Boolean = true,
    val deleteEmptyPairs: Boolean = true,
    val blockIndentDelete: Boolean = true,
    val deleteBlankLines: Boolean = true,
    val autoSave: Boolean = true,
)

data class AppSettings(
    val theme: ThemeMode = ThemeMode.SYSTEM,
    val dynamicColor: Boolean = true,
    val editor: EditorSettings = EditorSettings(),
    val recentProjects: List<File> = emptyList(),
)

/** Persists [AppSettings] in SharedPreferences. */
class SettingsRepository(context: Context) {
    private val store = context.applicationContext.getSharedPreferences("lumen", Context.MODE_PRIVATE)

    fun load(): AppSettings {
        val base = AppSettings()
        val editor = base.editor
        return AppSettings(
            theme = ThemeMode.entries.firstOrNull { it.name == store.getString("theme", null) } ?: base.theme,
            dynamicColor = store.getBoolean("dynamicColor", base.dynamicColor),
            editor = EditorSettings(
                fontSize = store.getFloat("fontSize", editor.fontSize),
                tabWidth = store.getInt("tabWidth", editor.tabWidth),
                wordWrap = store.getBoolean("wordWrap", editor.wordWrap),
                lineNumbers = store.getBoolean("lineNumbers", editor.lineNumbers),
                stickyScroll = store.getBoolean("stickyScroll", editor.stickyScroll),
                minimap = store.getBoolean("minimap", editor.minimap),
                skipClosingPairs = store.getBoolean("skipClosingPairs", editor.skipClosingPairs),
                deleteEmptyPairs = store.getBoolean("deleteEmptyPairs", editor.deleteEmptyPairs),
                blockIndentDelete = store.getBoolean("blockIndentDelete", editor.blockIndentDelete),
                deleteBlankLines = store.getBoolean("deleteBlankLines", editor.deleteBlankLines),
                autoSave = store.getBoolean("autoSave", editor.autoSave),
            ),
            recentProjects = store.getString("recent", "").orEmpty()
                .split('\n').filter { it.isNotEmpty() }.map(::File),
        )
    }

    fun save(settings: AppSettings) {
        val editor = settings.editor
        store.edit()
            .putString("theme", settings.theme.name)
            .putBoolean("dynamicColor", settings.dynamicColor)
            .putFloat("fontSize", editor.fontSize)
            .putInt("tabWidth", editor.tabWidth)
            .putBoolean("wordWrap", editor.wordWrap)
            .putBoolean("lineNumbers", editor.lineNumbers)
            .putBoolean("stickyScroll", editor.stickyScroll)
            .putBoolean("minimap", editor.minimap)
            .putBoolean("skipClosingPairs", editor.skipClosingPairs)
            .putBoolean("deleteEmptyPairs", editor.deleteEmptyPairs)
            .putBoolean("blockIndentDelete", editor.blockIndentDelete)
            .putBoolean("deleteBlankLines", editor.deleteBlankLines)
            .putBoolean("autoSave", editor.autoSave)
            .putString("recent", settings.recentProjects.joinToString("\n") { it.path })
            .apply()
    }
}
