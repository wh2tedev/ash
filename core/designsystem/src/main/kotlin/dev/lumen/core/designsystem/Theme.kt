package dev.lumen.core.designsystem

import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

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

/** Material 3 Expressive theme shared by every module. */
@Composable
fun LumenTheme(darkTheme: Boolean, content: @Composable () -> Unit) {
    MaterialExpressiveTheme(
        colorScheme = if (darkTheme) Dark else Light,
        motionScheme = MotionScheme.expressive(),
        content = content,
    )
}
