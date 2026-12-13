package dev.lumen.core.designsystem

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

/** Small outline icon set, drawn in-house to avoid shipping a large icon library. */
object LumenIcons {
    val Menu = icon("M4 6h16 M4 12h16 M4 18h16")
    val Undo = icon("M9 14L4 9l5-5 M4 9h10a6 6 0 0 1 0 12h-3")
    val Redo = icon("M15 14l5-5-5-5 M20 9H10a6 6 0 0 0 0 12h3")
    val Save = icon("M5 3h11l5 5v13H3V3z M8 3v5h7 M7 21v-7h10v7")
    val Search = icon("M11 4a7 7 0 1 0 0 14a7 7 0 1 0 0-14 M16 16l5 5")
    val More = icon("M12 5h.01 M12 12h.01 M12 19h.01")
    val Close = icon("M6 6l12 12 M18 6L6 18")
    val Folder = icon("M3 6h6l2 2h10v11H3z")
    val File = icon("M6 3h8l5 5v13H6z M14 3v5h5")
    val ChevronRight = icon("M9 6l6 6-6 6")
    val ChevronDown = icon("M6 9l6 6 6-6")
    val Up = icon("M12 19V5 M5 12l7-7 7 7")
    val Down = icon("M12 5v14 M5 12l7 7 7-7")
    val Back = icon("M19 12H5 M12 5l-7 7 7 7")
    val Add = icon("M12 5v14 M5 12h14")
    val Refresh = icon("M20 11a8 8 0 1 0-2 6 M20 4v7h-7")
    val Collapse = icon("M7 4l5 5 5-5 M7 20l5-5 5 5")

    val Settings = icon("M4 7h10 M18 7h2 M16 5v4 M4 17h4 M12 17h8 M10 15v4")
    val Command = icon("M5 7l5 5-5 5 M13 17h6")
    val Edit = icon("M4 20h4L19 9l-4-4L4 16z M13 7l4 4")
    val Copy = icon("M9 9h11v11H9z M5 15H4V4h11v1")
    val Trash = icon("M4 7h16 M9 7V4h6v3 M6 7l1 13h10l1-13")
    val Eye = icon("M2 12s4-7 10-7 10 7 10 7-4 7-10 7S2 12 2 12z M12 9a3 3 0 1 0 0 6a3 3 0 1 0 0-6")

    private fun icon(path: String): ImageVector =
        ImageVector.Builder(defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f)
            .addPath(
                pathData = addPathNodes(path),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.8f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            )
            .build()
}
