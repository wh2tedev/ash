// SPDX-License-Identifier: Apache-2.0
// Copyright 2026 wh2tedev

package dev.ash.core.designsystem

import android.os.Build
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

private val Dark = darkColorScheme(
    primary = Color(0xFFB4C5FF),
    onPrimary = Color(0xFF17295E),
    primaryContainer = Color(0xFF304076),
    onPrimaryContainer = Color(0xFFDCE1FF),
    secondaryContainer = Color(0xFF3A3F52),
    onSecondaryContainer = Color(0xFFDDE1F9),
    tertiary = Color(0xFFE5BAD8),
    background = Color(0xFF131316),
    surface = Color(0xFF131316),
    onSurface = Color(0xFFE4E2E9),
    onSurfaceVariant = Color(0xFFC6C5D0),
    surfaceContainerLow = Color(0xFF1A1B1F),
    surfaceContainer = Color(0xFF1F1F24),
    surfaceContainerHigh = Color(0xFF29292F),
    surfaceContainerHighest = Color(0xFF34343A),
    outlineVariant = Color(0xFF34343C),
)

private val Light = lightColorScheme(
    primary = Color(0xFF485A93),
    primaryContainer = Color(0xFFDCE1FF),
    onPrimaryContainer = Color(0xFF00164C),
    secondaryContainer = Color(0xFFDDE1F9),
    background = Color(0xFFFBF8FF),
    surface = Color(0xFFFBF8FF),
    surfaceContainerLow = Color(0xFFF5F2FA),
    surfaceContainer = Color(0xFFEFEDF4),
    surfaceContainerHigh = Color(0xFFE9E7EF),
    outlineVariant = Color(0xFFD5D3DE),
)

/** Material 3 Expressive theme, using wallpaper colors on Android 12+ when [dynamicColor] is on. */
@Composable
fun AshTheme(darkTheme: Boolean, dynamicColor: Boolean, content: @Composable () -> Unit) {
    val context = LocalContext.current
    val colors = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S ->
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        darkTheme -> Dark
        else -> Light
    }
    MaterialExpressiveTheme(colorScheme = colors, motionScheme = MotionScheme.expressive(), content = content)
}
