package dev.lumen.feature.scm

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.lumen.core.workspace.LineDiff.LineType
import java.io.File

/** Unified diff of one file, with line numbers and colored additions and removals. */
@Composable
fun DiffSheet(view: DiffView, onDismiss: () -> Unit, onOpenFile: (File) -> Unit) {
    val added = Color(0xFF3FB950).copy(alpha = 0.18f)
    val removed = Color(0xFFF85149).copy(alpha = 0.18f)
    val scroll = rememberScrollState()

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(Modifier.fillMaxHeight(0.9f)) {
            Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(view.file.name, style = MaterialTheme.typography.titleLargeEmphasized, maxLines = 1)
                    Text(
                        if (view.staged) "Staged changes" else "Changes",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                if (view.file.isFile) TextButton(onClick = { onOpenFile(view.file) }) { Text("Open file") }
            }
            view.note?.let { Text(it, Modifier.padding(horizontal = 20.dp, vertical = 4.dp), color = MaterialTheme.colorScheme.error) }
            if (view.lines.isEmpty()) {
                Text("No textual changes", Modifier.padding(20.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Column(Modifier.horizontalScroll(scroll)) {
                LazyColumn(Modifier.width(1400.dp)) {
                    itemsIndexed(view.lines) { _, line ->
                        val background = when (line.type) {
                            LineType.ADD -> added
                            LineType.REMOVE -> removed
                            LineType.HEADER -> MaterialTheme.colorScheme.secondaryContainer
                            LineType.CONTEXT -> Color.Transparent
                        }
                        Row(Modifier.fillMaxWidth().background(background).padding(horizontal = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            val style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace, fontSize = 12.sp)
                            Text(line.oldNumber?.toString().orEmpty().padStart(4), style = style, color = MaterialTheme.colorScheme.outline)
                            Text(line.newNumber?.toString().orEmpty().padStart(4), style = style, color = MaterialTheme.colorScheme.outline)
                            Text(
                                when (line.type) { LineType.ADD -> "+"; LineType.REMOVE -> "-"; else -> " " } + line.text,
                                style = style,
                                softWrap = false,
                            )
                        }
                    }
                }
            }
        }
    }
}
