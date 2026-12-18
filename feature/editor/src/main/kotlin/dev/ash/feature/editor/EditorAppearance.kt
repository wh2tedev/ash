// SPDX-License-Identifier: Apache-2.0
// Copyright 2026 wh2tedev

package dev.ash.feature.editor

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import io.github.rosemoe.sora.widget.CodeEditor
import io.github.rosemoe.sora.widget.schemes.EditorColorScheme as Ids

/** Paints the editor chrome (not the syntax) with the app's Material color roles. */
internal fun Ids.applyMaterial(colors: ColorScheme) {
    fun paint(color: Color, vararg ids: Int) = ids.forEach { setColor(it, color.toArgb()) }

    paint(colors.surface, Ids.WHOLE_BACKGROUND, Ids.LINE_NUMBER_BACKGROUND, Ids.MINIMAP_BACKGROUND)
    paint(colors.primary, Ids.SELECTION_INSERT, Ids.SELECTION_HANDLE, Ids.LINE_NUMBER_CURRENT)
    paint(colors.primary.copy(alpha = 0.28f), Ids.SELECTED_TEXT_BACKGROUND)
    paint(colors.surfaceContainerLow, Ids.CURRENT_LINE)
    paint(colors.outline.copy(alpha = 0.65f), Ids.LINE_NUMBER)
    paint(Color.Transparent, Ids.LINE_DIVIDER, Ids.SCROLL_BAR_TRACK)
    paint(colors.outlineVariant, Ids.BLOCK_LINE, Ids.SIDE_BLOCK_LINE, Ids.STICKY_SCROLL_DIVIDER, Ids.COMPLETION_WND_CORNER)
    paint(colors.primary.copy(alpha = 0.6f), Ids.BLOCK_LINE_CURRENT)
    paint(colors.onSurfaceVariant.copy(alpha = 0.35f), Ids.SCROLL_BAR_THUMB, Ids.NON_PRINTABLE_CHAR)
    paint(colors.primary, Ids.SCROLL_BAR_THUMB_PRESSED, Ids.HIGHLIGHTED_DELIMITERS_FOREGROUND, Ids.COMPLETION_WND_TEXT_MATCHED)
    paint(colors.tertiaryContainer, Ids.MATCHED_TEXT_BACKGROUND, Ids.LINE_NUMBER_PANEL)
    paint(colors.onTertiaryContainer, Ids.LINE_NUMBER_PANEL_TEXT)
    paint(colors.surfaceContainerHigh, Ids.COMPLETION_WND_BACKGROUND, Ids.TEXT_ACTION_WINDOW_BACKGROUND)
    paint(colors.onSurface, Ids.COMPLETION_WND_TEXT_PRIMARY, Ids.TEXT_ACTION_WINDOW_ICON_COLOR)
    paint(colors.onSurfaceVariant, Ids.COMPLETION_WND_TEXT_SECONDARY)
    paint(colors.secondaryContainer, Ids.COMPLETION_WND_ITEM_CURRENT)
}

/** Spacing and shapes of the editing area. */
internal fun CodeEditor.applyAshMetrics() {
    val dp = resources.displayMetrics.density
    setLineSpacing(2 * dp, 1.1f)
    setDividerWidth(0f)
    setDividerMargin(6 * dp, 6 * dp)
    setLineNumberMarginLeft(10 * dp)
    setCursorWidth(2.5f * dp)
    setBlockLineWidth(1f)
    props.roundTextBackgroundFactor = 0.4f
}
