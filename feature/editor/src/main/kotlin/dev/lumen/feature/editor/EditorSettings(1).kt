package dev.lumen.feature.editor

/** User preferences applied to the code editor. */
data class EditorSettings(
    val fontSize: Float = 14f,
    val tabWidth: Int = 4,
    val wordWrap: Boolean = false,
    val lineNumbers: Boolean = true,
    val stickyScroll: Boolean = true,
    val autoSave: Boolean = true,
    val skipClosingPairs: Boolean = true,
)
