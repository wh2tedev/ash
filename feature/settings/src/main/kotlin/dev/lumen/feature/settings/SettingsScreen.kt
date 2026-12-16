package dev.lumen.feature.settings

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LargeFlexibleTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.unit.dp
import dev.lumen.core.designsystem.ChoiceGroup
import dev.lumen.core.designsystem.GroupedItem
import dev.lumen.core.designsystem.LumenIcons
import dev.lumen.core.designsystem.ToolButton
import dev.lumen.core.designsystem.groupShape
import dev.lumen.core.settings.AppSettings
import dev.lumen.core.settings.ThemeMode
import kotlin.math.roundToInt

private class Option(val title: String, val detail: String, val checked: Boolean, val onChange: (Boolean) -> Unit)

@Composable
fun SettingsScreen(settings: AppSettings, version: String, onChange: (AppSettings) -> Unit, onBack: () -> Unit) {
    val scroll = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    val editor = settings.editor
    BackHandler(onBack = onBack)

    Scaffold(
        modifier = Modifier.nestedScroll(scroll.nestedScrollConnection),
        topBar = {
            LargeFlexibleTopAppBar(
                title = { Text("Settings") },
                navigationIcon = { ToolButton(LumenIcons.Back, "Back", onClick = onBack) },
                scrollBehavior = scroll,
            )
        },
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
            Header("Appearance")
            Card(0, 2) {
                Text("Theme")
                ChoiceGroup(ThemeMode.entries, settings.theme, { it.name.lowercase().replaceFirstChar(Char::uppercase) }) {
                    onChange(settings.copy(theme = it))
                }
            }
            Switches(
                listOf(Option("Dynamic color", "Use wallpaper colors (Android 12+)", settings.dynamicColor) {
                    onChange(settings.copy(dynamicColor = it))
                }),
                offset = 1,
            )

            Header("Editor")
            Card(0, 10) {
                Text("Font size · ${editor.fontSize.roundToInt()} sp")
                Slider(
                    value = editor.fontSize,
                    onValueChange = { onChange(settings.copy(editor = editor.copy(fontSize = it.roundToInt().toFloat()))) },
                    valueRange = 10f..24f,
                )
            }
            Card(1, 10) {
                Text("Tab width")
                ChoiceGroup(listOf(2, 4, 8), editor.tabWidth, { "$it" }) {
                    onChange(settings.copy(editor = editor.copy(tabWidth = it)))
                }
            }
            Switches(
                listOf(
                    Option("Word wrap", "Break long lines", editor.wordWrap) { onChange(settings.copy(editor = editor.copy(wordWrap = it))) },
                    Option("Line numbers", "Show the gutter", editor.lineNumbers) { onChange(settings.copy(editor = editor.copy(lineNumbers = it))) },
                    Option("Sticky scroll", "Pin the enclosing scopes", editor.stickyScroll) { onChange(settings.copy(editor = editor.copy(stickyScroll = it))) },
                    Option("Change markers", "Show added, modified and deleted lines from Git", editor.gutterMarks) { onChange(settings.copy(editor = editor.copy(gutterMarks = it))) },
                    Option("Minimap", "Overview of the file on the right", editor.minimap) { onChange(settings.copy(editor = editor.copy(minimap = it))) },
                    Option("Auto save", "Save when leaving the app", editor.autoSave) { onChange(settings.copy(editor = editor.copy(autoSave = it))) },
                    Option("Restore session", "Reopen the last project and tabs", editor.restoreSession) { onChange(settings.copy(editor = editor.copy(restoreSession = it))) },
                    Option("Line action keys", "Comment and move lines from the keyboard bar", editor.lineActionKeys) { onChange(settings.copy(editor = editor.copy(lineActionKeys = it))) },
                ),
                offset = 2,
            )

            Header("Typing")
            Switches(
                listOf(
                    Option("Auto close tags", "Complete HTML, XML and JSX tags", editor.autoCloseTags) {
                        onChange(settings.copy(editor = editor.copy(autoCloseTags = it)))
                    },
                    Option("Smart dedent", "Align } ) ] with their opening line", editor.smartDedent) {
                        onChange(settings.copy(editor = editor.copy(smartDedent = it)))
                    },
                    Option("Skip closing pairs", "Type over an auto inserted ) ] } \" '", editor.skipClosingPairs) {
                        onChange(settings.copy(editor = editor.copy(skipClosingPairs = it)))
                    },
                    Option("Delete empty pairs", "Backspace in () removes both", editor.deleteEmptyPairs) {
                        onChange(settings.copy(editor = editor.copy(deleteEmptyPairs = it)))
                    },
                    Option("Delete by indent", "Backspace removes a whole indent level", editor.blockIndentDelete) {
                        onChange(settings.copy(editor = editor.copy(blockIndentDelete = it)))
                    },
                    Option("Delete blank lines", "One backspace removes an empty line", editor.deleteBlankLines) {
                        onChange(settings.copy(editor = editor.copy(deleteBlankLines = it)))
                    },
                ),
            )
            Header("Git")
            GroupedItem(
                0, 1, "Identity",
                subtitle = if (settings.git.isComplete) "${settings.git.name} <${settings.git.email}>" else "Asked on your first commit",
            )
            Header("About")
            GroupedItem(0, 1, "Lumen", subtitle = "Version $version")
        }
    }
}

@Composable
private fun Header(text: String) {
    Text(
        text,
        Modifier.padding(start = 8.dp, top = 20.dp, bottom = 8.dp),
        style = MaterialTheme.typography.titleSmallEmphasized,
        color = MaterialTheme.colorScheme.primary,
    )
}

@Composable
private fun Card(index: Int, count: Int, content: @Composable () -> Unit) {
    Surface(Modifier.fillMaxWidth().padding(vertical = 1.dp), groupShape(index, count), MaterialTheme.colorScheme.surfaceContainer) {
        Column(Modifier.padding(16.dp)) { content() }
    }
}

/** Renders switches continuing a segmented group that already has [offset] items. */
@Composable
private fun Switches(options: List<Option>, offset: Int = 0) {
    options.forEachIndexed { index, option ->
        GroupedItem(
            index = offset + index,
            count = offset + options.size,
            title = option.title,
            subtitle = option.detail,
            onClick = { option.onChange(!option.checked) },
            trailing = { Switch(option.checked, option.onChange) },
        )
    }
}
