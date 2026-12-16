package dev.lumen.feature.scm

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.lumen.core.designsystem.FileBadge
import dev.lumen.core.designsystem.LumenIcons
import dev.lumen.core.designsystem.PillField
import dev.lumen.core.designsystem.ShapedIcon
import dev.lumen.core.designsystem.TonalToolButton
import dev.lumen.core.designsystem.ToolButton
import dev.lumen.core.git.Change
import dev.lumen.core.git.ChangeKind
import dev.lumen.core.git.RepoStatus
import dev.lumen.core.settings.GitIdentity
import java.io.File

/** Source control tab: branch, grouped changes and the commit box. */
@Composable
fun ScmPanel(
    model: ScmViewModel,
    identity: GitIdentity,
    onIdentity: (GitIdentity) -> Unit,
    onOpenFile: (File) -> Unit,
    modifier: Modifier = Modifier,
) {
    var needsIdentity by remember { mutableStateOf(false) }
    var discarding by remember { mutableStateOf<Change?>(null) }
    val status = model.status

    Column(modifier.fillMaxSize().padding(horizontal = 8.dp)) {
        if (model.busy) LinearProgressIndicator(Modifier.fillMaxWidth()) else Box(Modifier.height(4.dp))
        if (!model.hasRepo || status == null) {
            Empty(model)
        } else {
            Header(status, onRefresh = model::refresh)
            LazyColumn(Modifier.weight(1f)) {
                section("Conflicts", status.conflicts, null, model, onOpenFile) { discarding = it }
                section("Staged changes", status.staged, "Unstage all", model, onOpenFile, staged = true) { discarding = it }
                section("Changes", status.unstaged, "Stage all", model, onOpenFile) { discarding = it }
                if (status.isClean) item {
                    Text(
                        "Working tree clean",
                        Modifier.fillMaxWidth().padding(24.dp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            CommitBox(model, status) { model.commit(identity) { needsIdentity = true } }
        }
    }

    model.message?.let { text ->
        AlertDialog(
            onDismissRequest = { model.message = null },
            text = { Text(text) },
            confirmButton = { TextButton(onClick = { model.message = null }) { Text("OK") } },
        )
    }
    discarding?.let { change ->
        AlertDialog(
            onDismissRequest = { discarding = null },
            title = { Text("Discard changes?") },
            text = {
                Text(
                    if (change.kind == ChangeKind.UNTRACKED) "${change.path} will be deleted." else "Changes to ${change.path} will be lost.",
                )
            },
            confirmButton = {
                TextButton(onClick = { model.discard(change); discarding = null }) {
                    Text("Discard", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = { TextButton(onClick = { discarding = null }) { Text("Cancel") } },
        )
    }
    if (needsIdentity) IdentityDialog(identity, onDismiss = { needsIdentity = false }) {
        needsIdentity = false
        onIdentity(it)
        model.commit(it) {}
    }
    model.diff?.let { DiffSheet(it, onDismiss = model::closeDiff, onOpenFile = { file -> model.closeDiff(); onOpenFile(file) }) }
}

@Composable
private fun Empty(model: ScmViewModel) {
    Column(
        Modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        ShapedIcon(LumenIcons.Branch)
        Text("No repository", style = MaterialTheme.typography.titleLargeEmphasized)
        Text("Start tracking this project with Git.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        Button(onClick = model::initialize, shapes = ButtonDefaults.shapes()) { Text("Initialize repository") }
    }
}

@Composable
private fun Header(status: RepoStatus, onRefresh: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(start = 8.dp, top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Surface(shape = CircleShape, color = MaterialTheme.colorScheme.secondaryContainer) {
            Row(Modifier.padding(horizontal = 12.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                androidx.compose.material3.Icon(LumenIcons.Branch, null, Modifier.height(18.dp))
                Text(
                    " " + status.branch + if (status.detached) " (detached)" else "",
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (status.ahead > 0 || status.behind > 0) {
                    Text("  ↑${status.ahead} ↓${status.behind}", style = MaterialTheme.typography.labelMedium)
                }
            }
        }
        Box(Modifier.weight(1f))
        ToolButton(LumenIcons.Refresh, "Refresh", onClick = onRefresh)
    }
}

private fun androidx.compose.foundation.lazy.LazyListScope.section(
    title: String,
    changes: List<Change>,
    bulkLabel: String?,
    model: ScmViewModel,
    onOpenFile: (File) -> Unit,
    staged: Boolean = false,
    onDiscard: (Change) -> Unit,
) {
    if (changes.isEmpty()) return
    item(key = "header-$title") {
        Row(Modifier.fillMaxWidth().padding(start = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(
                "$title · ${changes.size}",
                Modifier.weight(1f),
                style = MaterialTheme.typography.titleSmallEmphasized,
                color = MaterialTheme.colorScheme.primary,
            )
            if (bulkLabel != null) {
                TextButton(onClick = { if (staged) model.unstage(changes) else model.stage(changes) }) { Text(bulkLabel) }
            }
        }
    }
    items(changes, key = { "$title/${it.path}" }) { change ->
        ChangeRow(
            change = change,
            staged = staged,
            onClick = { model.showDiff(change, staged) },
            onToggle = { if (staged) model.unstage(listOf(change)) else model.stage(listOf(change)) },
            onDiscard = { onDiscard(change) },
            onOpen = { model.fileOf(change)?.let(onOpenFile) },
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ChangeRow(
    change: Change,
    staged: Boolean,
    onClick: () -> Unit,
    onToggle: () -> Unit,
    onDiscard: () -> Unit,
    onOpen: () -> Unit,
) {
    val name = change.path.substringAfterLast('/')
    val folder = change.path.substringBeforeLast('/', "")
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .combinedClickable(onClick = onClick, onLongClick = if (staged) onOpen else onDiscard)
            .padding(start = 8.dp)
            .height(52.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        FileBadge(name.substringAfterLast('.', ""))
        Column(Modifier.weight(1f)) {
            Text(name, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (folder.isNotEmpty()) {
                Text(
                    folder,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        val (letter, color) = badge(change.kind)
        Text(letter, color = color, style = MaterialTheme.typography.labelLarge)
        ToolButton(if (staged) LumenIcons.Remove else LumenIcons.Add, if (staged) "Unstage" else "Stage", onClick = onToggle)
    }
}

private fun badge(kind: ChangeKind): Pair<String, Color> = when (kind) {
    ChangeKind.ADDED -> "A" to Color(0xFF3FB950)
    ChangeKind.MODIFIED -> "M" to Color(0xFF4C9AFF)
    ChangeKind.DELETED -> "D" to Color(0xFFF85149)
    ChangeKind.UNTRACKED -> "U" to Color(0xFF3FB950)
    ChangeKind.CONFLICT -> "!" to Color(0xFFE3A008)
}

@Composable
private fun CommitBox(model: ScmViewModel, status: RepoStatus, onCommit: () -> Unit) {
    Surface(
        Modifier.fillMaxWidth().padding(vertical = 8.dp).animateContentSize(),
        RoundedCornerShape(24.dp),
        MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            PillField(model.commitMessage, { model.commitMessage = it }, "Message", Modifier.fillMaxWidth())
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(model.amend, { model.toggleAmend(!model.amend) }, { Text("Amend") })
                Box(Modifier.weight(1f))
                Button(
                    onClick = onCommit,
                    enabled = model.commitMessage.isNotBlank() && (status.staged.isNotEmpty() || model.amend),
                    shapes = ButtonDefaults.shapes(),
                ) { Text(if (model.amend) "Amend commit" else "Commit") }
            }
        }
    }
}

@Composable
private fun IdentityDialog(initial: GitIdentity, onDismiss: () -> Unit, onConfirm: (GitIdentity) -> Unit) {
    var name by remember { mutableStateOf(initial.name) }
    var email by remember { mutableStateOf(initial.email) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Who are you?") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Git records this name and email in your commits.")
                OutlinedTextField(name, { name = it }, label = { Text("Name") }, singleLine = true)
                OutlinedTextField(email, { email = it }, label = { Text("Email") }, singleLine = true)
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(GitIdentity(name.trim(), email.trim())) }, enabled = name.isNotBlank() && email.isNotBlank()) {
                Text("Save")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
