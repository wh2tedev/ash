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
    val gutterMarks: Boolean = true,
    val autoCloseTags: Boolean = true,
    val smartDedent: Boolean = true,
    val lineActionKeys: Boolean = true,
    val restoreSession: Boolean = true,
)

data class GitIdentity(val name: String = "", val email: String = "") {
    val isComplete: Boolean get() = name.isNotBlank() && email.isNotBlank()
}

data class AppSettings(
    val theme: ThemeMode = ThemeMode.SYSTEM,
    val dynamicColor: Boolean = true,
    val editor: EditorSettings = EditorSettings(),
    val git: GitIdentity = GitIdentity(),
    val recentProjects: List<File> = emptyList(),
)

data class SessionFile(val path: String, val line: Int, val column: Int)

/** What was open when the app was last left. */
data class Session(val project: String, val files: List<SessionFile>, val active: String?)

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
                gutterMarks = store.getBoolean("gutterMarks", editor.gutterMarks),
                autoCloseTags = store.getBoolean("autoCloseTags", editor.autoCloseTags),
                smartDedent = store.getBoolean("smartDedent", editor.smartDedent),
                lineActionKeys = store.getBoolean("lineActionKeys", editor.lineActionKeys),
                restoreSession = store.getBoolean("restoreSession", editor.restoreSession),
            ),
            git = GitIdentity(store.getString("gitName", "").orEmpty(), store.getString("gitEmail", "").orEmpty()),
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
            .putBoolean("gutterMarks", editor.gutterMarks)
            .putString("gitName", settings.git.name)
            .putString("gitEmail", settings.git.email)
            .putBoolean("autoCloseTags", editor.autoCloseTags)
            .putBoolean("smartDedent", editor.smartDedent)
            .putBoolean("lineActionKeys", editor.lineActionKeys)
            .putBoolean("restoreSession", editor.restoreSession)
            .putString("recent", settings.recentProjects.joinToString("\n") { it.path })
            .apply()
    }

    fun loadSession(): Session? {
        val project = store.getString("session.project", null) ?: return null
        val files = store.getString("session.files", "").orEmpty().split('\n').mapNotNull { row ->
            val parts = row.split('\t', limit = 3)
            if (parts.size < 3) return@mapNotNull null
            SessionFile(parts[2], parts[0].toIntOrNull() ?: 0, parts[1].toIntOrNull() ?: 0)
        }
        return Session(project, files, store.getString("session.active", null))
    }

    fun saveSession(session: Session?) {
        store.edit()
            .putString("session.project", session?.project)
            .putString("session.files", session?.files?.joinToString("\n") { "${it.line}\t${it.column}\t${it.path}" })
            .putString("session.active", session?.active)
            .apply()
    }
}
