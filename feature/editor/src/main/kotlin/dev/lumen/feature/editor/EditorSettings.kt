package dev.lumen.feature.editor

/** User preferences applied to the code editor. */
data class EditorSettings(
    val engine: EditorEngineKind = EditorEngineKind.CODE_MIRROR,
    val fontSize: Float = 14f,
    val tabWidth: Int = 4,
    val wordWrap: Boolean = false,
    val lineNumbers: Boolean = true,
    val stickyScroll: Boolean = true,
    val autoSave: Boolean = true,
)
