// SPDX-License-Identifier: Apache-2.0
// Copyright 2026 wh2tedev

package dev.ash.ide

import android.app.Application
import android.app.UiModeManager
import android.os.Build
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import dev.ash.core.settings.AppSettings
import dev.ash.core.settings.Session
import dev.ash.core.settings.SettingsRepository
import dev.ash.core.settings.ThemeMode
import java.io.File

class SettingsViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = SettingsRepository(application)

    var settings by mutableStateOf(repository.load())
        private set

    init {
        applyNightMode(settings.theme)
    }

    fun update(value: AppSettings) {
        settings = value
        repository.save(value)
        applyNightMode(value.theme)
    }

    /** Tells the system which theme we use, so the next splash screen matches it (Android 12+). */
    private fun applyNightMode(theme: ThemeMode) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
        val mode = when (theme) {
            ThemeMode.SYSTEM -> UiModeManager.MODE_NIGHT_AUTO
            ThemeMode.DARK -> UiModeManager.MODE_NIGHT_YES
            ThemeMode.LIGHT -> UiModeManager.MODE_NIGHT_NO
        }
        getApplication<Application>().getSystemService(UiModeManager::class.java).setApplicationNightMode(mode)
    }

    private var sessionTaken = false

    /** The saved session, returned only once per process. */
    fun takeSession(): Session? {
        if (sessionTaken) return null
        sessionTaken = true
        return if (settings.editor.restoreSession) repository.loadSession() else null
    }

    fun saveSession(session: Session?) = repository.saveSession(session)

    fun remember(project: File) {
        update(settings.copy(recentProjects = (listOf(project) + settings.recentProjects.filter { it != project }).take(8)))
    }
}
