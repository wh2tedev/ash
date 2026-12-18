// SPDX-License-Identifier: Apache-2.0
// Copyright 2026 wh2tedev

package dev.ash.core.designsystem

import androidx.compose.ui.unit.Dp
import androidx.compose.material3.ripple
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

@Composable
fun ToolButton(icon: ImageVector, description: String, enabled: Boolean = true, onClick: () -> Unit) {
    IconButton(onClick = onClick, shapes = IconButtonDefaults.shapes(), enabled = enabled) {
        Icon(icon, contentDescription = description)
    }
}

/** Emphasized icon action with expressive press morphing. */
@Composable
fun TonalToolButton(icon: ImageVector, description: String, enabled: Boolean = true, onClick: () -> Unit) {
    FilledTonalIconButton(onClick = onClick, shapes = IconButtonDefaults.shapes(), enabled = enabled) {
        Icon(icon, contentDescription = description)
    }
}

/** Connected button group for picking one of a few options. */
@Composable
fun <T> ChoiceGroup(options: List<T>, selected: T, label: (T) -> String, onSelect: (T) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween)) {
        options.forEachIndexed { index, option ->
            ToggleButton(
                checked = option == selected,
                onCheckedChange = { onSelect(option) },
                modifier = Modifier.weight(1f),
                shapes = when (index) {
                    0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                    options.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                    else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                },
            ) { Text(label(option), maxLines = 1) }
        }
    }
}

/** Corner shape for item [index] of a segmented list: large outside, small between items. */
fun groupShape(index: Int, count: Int): Shape {
    val top = if (index == 0) 24.dp else 6.dp
    val bottom = if (index == count - 1) 24.dp else 6.dp
    return RoundedCornerShape(top, top, bottom, bottom)
}

@Composable
fun GroupedItem(
    index: Int,
    count: Int,
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    onClick: (() -> Unit)? = null,
    titleColor: Color = Color.Unspecified,
    leading: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val spec = MaterialTheme.motionScheme.fastSpatialSpec<Dp>()
    // Expressive press feedback: every corner of the pressed item relaxes to the same radius.
    val top by animateDpAsState(if (pressed) 12.dp else if (index == 0) 24.dp else 6.dp, spec, label = "top")
    val bottom by animateDpAsState(if (pressed) 12.dp else if (index == count - 1) 24.dp else 6.dp, spec, label = "bottom")
    Surface(
        modifier = modifier.fillMaxWidth().padding(vertical = 1.dp),
        shape = RoundedCornerShape(top, top, bottom, bottom),
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Row(
            (if (onClick != null) Modifier.clickable(interaction, ripple(), onClick = onClick) else Modifier)
                .heightIn(min = 64.dp)
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            leading?.invoke()
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, color = titleColor)
                if (subtitle != null) {
                    Text(
                        subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            trailing?.invoke()
        }
    }
}

/** Icon inside one of the Material expressive shapes. */
@Composable
fun ShapedIcon(icon: ImageVector, modifier: Modifier = Modifier) {
    Box(
        modifier.size(96.dp).clip(MaterialShapes.Cookie9Sided.toShape())
            .background(MaterialTheme.colorScheme.primaryContainer),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, null, Modifier.size(40.dp), MaterialTheme.colorScheme.onPrimaryContainer)
    }
}

/** Colored language badge used by the tree, tabs and command palette. */
@Composable
fun FileBadge(extension: String, modifier: Modifier = Modifier) {
    val (text, tint) = when (extension.lowercase()) {
        "kt", "kts" -> "K" to Color(0xFF9D7CFF)
        "java" -> "J" to Color(0xFFE07B45)
        "xml", "html" -> "<>" to Color(0xFF4FA860)
        "js", "mjs", "cjs", "jsx" -> "JS" to Color(0xFFC79A1F)
        "ts", "tsx" -> "TS" to Color(0xFF3D7FD1)
        "c", "h" -> "C" to Color(0xFF5C7CC9)
        "cpp", "hpp", "cc" -> "C+" to Color(0xFF5C7CC9)
        "cs" -> "C#" to Color(0xFF8A5FBF)
        "go" -> "Go" to Color(0xFF00A0C6)
        "rs" -> "Rs" to Color(0xFFC0703A)
        "php" -> "P" to Color(0xFF7A80B8)
        "rb" -> "Rb" to Color(0xFFC94C4C)
        "swift" -> "Sw" to Color(0xFFE8663D)
        "dart" -> "D" to Color(0xFF2F9FD0)
        "css", "scss", "less" -> "#" to Color(0xFF4C7FD6)
        "sh", "bash" -> "\$" to Color(0xFF6E9E4F)
        "sql" -> "Q" to Color(0xFF3F9C8F)
        "yml", "yaml", "ini", "properties" -> "≡" to Color(0xFF9C8AA5)
        "gradle", "groovy" -> "G" to Color(0xFF4A9A9A)
        "py" -> "Py" to Color(0xFF3D8FD1)
        "md" -> "M" to Color(0xFF2FA4A4)
        "json", "toml" -> "{}" to Color(0xFFC77D9D)
        else -> "·" to Color(0xFF8A8996)
    }
    Box(
        modifier.size(22.dp).clip(RoundedCornerShape(7.dp)).background(tint.copy(alpha = 0.18f)),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, color = tint, style = MaterialTheme.typography.labelSmall, maxLines = 1)
    }
}

/** Pill shaped text field. */
@Composable
fun PillField(value: String, onValueChange: (String) -> Unit, placeholder: String, modifier: Modifier = Modifier) {
    TextField(
        value,
        onValueChange,
        modifier,
        placeholder = { Text(placeholder) },
        singleLine = true,
        shape = CircleShape,
        colors = TextFieldDefaults.colors(
            focusedIndicatorColor = Color.Transparent,
            unfocusedIndicatorColor = Color.Transparent,
        ),
    )
}

/** Single-field dialog used for naming files and folders. */
@Composable
fun NameDialog(title: String, initial: String = "", onDismiss: () -> Unit, onConfirm: (String) -> Unit) {
    var value by remember { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { OutlinedTextField(value, { value = it }, singleLine = true) },
        confirmButton = {
            TextButton(onClick = { onConfirm(value.trim()) }, enabled = value.isNotBlank()) { Text("OK") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
