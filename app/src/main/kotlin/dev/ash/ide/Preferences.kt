// SPDX-License-Identifier: Apache-2.0
// Copyright 2026 wh2tedev

package dev.ash.ide

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import dev.ash.feature.editor.EditorSettings
import java.io.File

enum class ThemeMode { SYSTEM, DARK, LIGHT }

/** App-wide preferences, persisted in SharedPreferences. */
class PreferencesViewModel(application: Application) : AndroidViewModel(application) {
    private val store = application.getSharedPreferences("ash", 0)

    var theme by mutableStateOf(
        ThemeMode.entries.firstOrNull { it.name == store.getString("theme", null) } ?: ThemeMode.SYSTEM,
    )
        private set

    var editor by mutableStateOf(
        EditorSettings().let { defaults ->
            EditorSettings(
                fontSize = store.getFloat("fontSize", defaults.fontSize),
                tabWidth = store.getInt("tabWidth", defaults.tabWidth),
                wordWrap = store.getBoolean("wordWrap", defaults.wordWrap),
                lineNumbers = store.getBoolean("lineNumbers", defaults.lineNumbers),
                stickyScroll = store.getBoolean("stickyScroll", defaults.stickyScroll),
                autoSave = store.getBoolean("autoSave", defaults.autoSave),
                skipClosingPairs = store.getBoolean("skipClosingPairs", defaults.skipClosingPairs),
            )
        },
    )
        private set

    var recentProjects by mutableStateOf(
        store.getString("recent", "").orEmpty().split('\n').filter { it.isNotEmpty() }.map(::File),
    )
        private set

    fun updateTheme(mode: ThemeMode) {
        theme = mode
        store.edit().putString("theme", mode.name).apply()
    }

    fun updateEditor(settings: EditorSettings) {
        editor = settings
        store.edit()
            .putFloat("fontSize", settings.fontSize)
            .putInt("tabWidth", settings.tabWidth)
            .putBoolean("wordWrap", settings.wordWrap)
            .putBoolean("lineNumbers", settings.lineNumbers)
            .putBoolean("stickyScroll", settings.stickyScroll)
            .putBoolean("autoSave", settings.autoSave)
            .putBoolean("skipClosingPairs", settings.skipClosingPairs)
            .apply()
    }

    fun remember(project: File) {
        recentProjects = (listOf(project) + recentProjects.filter { it != project }).take(8)
        store.edit().putString("recent", recentProjects.joinToString("\n") { it.path }).apply()
    }
}
