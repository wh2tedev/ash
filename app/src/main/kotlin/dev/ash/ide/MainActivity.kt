// SPDX-License-Identifier: Apache-2.0
// Copyright 2026 wh2tedev

package dev.ash.ide

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.core.view.WindowCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.viewmodel.compose.viewModel
import dev.ash.core.designsystem.AshTheme
import dev.ash.core.settings.ThemeMode

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val model: SettingsViewModel = viewModel()
            val dark = when (model.settings.theme) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.DARK -> true
                ThemeMode.LIGHT -> false
            }
            SideEffect {
                WindowCompat.getInsetsController(window, window.decorView).apply {
                    isAppearanceLightStatusBars = !dark
                    isAppearanceLightNavigationBars = !dark
                }
            }
            AshTheme(darkTheme = dark, dynamicColor = model.settings.dynamicColor) {
                Surface(color = MaterialTheme.colorScheme.surface) {
                    Box(Modifier.safeDrawingPadding()) {
                        var granted by remember { mutableStateOf(hasStorageAccess(this@MainActivity)) }
                        LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
                            granted = hasStorageAccess(this@MainActivity)
                        }
                        if (granted) {
                            AshApp(model, dark)
                        } else {
                            PermissionScreen(onResult = { granted = hasStorageAccess(this@MainActivity) })
                        }
                    }
                }
            }
        }
    }
}
