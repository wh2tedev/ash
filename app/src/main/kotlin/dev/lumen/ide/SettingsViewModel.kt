package dev.lumen.ide

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import dev.lumen.core.settings.AppSettings
import dev.lumen.core.settings.SettingsRepository
import java.io.File

class SettingsViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = SettingsRepository(application)

    var settings by mutableStateOf(repository.load())
        private set

    fun update(value: AppSettings) {
        settings = value
        repository.save(value)
    }

    fun remember(project: File) {
        update(settings.copy(recentProjects = (listOf(project) + settings.recentProjects.filter { it != project }).take(8)))
    }
}
