package com.worloncode.papervault.feature.extras

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.worloncode.papervault.core.design.*
import com.worloncode.papervault.core.ui.MessageState
import com.worloncode.papervault.core.ui.Page
import com.worloncode.papervault.core.ui.VaultSheet
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

internal enum class NotesFilter { All, Notes, Todo }

internal fun toneFor(name: String): Tone = when (name) {
    "Sage" -> Tone.Sage
    "Butter" -> Tone.Butter
    "Lavender" -> Tone.Lavender
    "Sky" -> Tone.Sky
    "Peach" -> Tone.Peach
    "Orchid" -> Tone.Orchid
    "Blush" -> Tone.Blush
    else -> Tone.Paper
}

private val DateFormatter = DateTimeFormatter.ofPattern("d MMM").withZone(ZoneId.systemDefault())

@Composable
internal fun FolderRow(
    name: String,
    detail: String,
    onClick: () -> Unit,
) {
    GlassSurface(
        Panel,
        Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp)
            .pressable(onClick = onClick)
            .semantics {
                role = Role.Button
                contentDescription = "$name, $detail"
            },
    ) {
        Row(
            Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                Modifier
                    .size(40.dp)
                    .background(Vault.colors.glass, RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(painterResource(R.drawable.extras_folder), null, Modifier.size(20.dp), tint = Vault.colors.ink)
            }
            Column(Modifier.weight(1f)) {
                Text(name, style = Vault.type.bodyStrong, color = Vault.colors.ink)
                Text(detail, style = Vault.type.caption, color = Vault.colors.inkSoft)
            }
        }
    }
}

/** I01: Notes and lists home screen. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun NotesHomeScreen(
    folders: List<NoteFolderEntity>,
    notes: List<NoteEntity>,
    todoItems: List<TodoItemEntity>,
    onBack: () -> Unit,
    onOpenFolders: () -> Unit,
    onOpenNote: (Long) -> Unit,
    onOpenTodo: (Long) -> Unit,
    onCreateNote: () -> Unit,
    onCreateTodo: () -> Unit,
) {
    var filter by remember { mutableStateOf(NotesFilter.All) }
    var pinnedOnly by remember { mutableStateOf(false) }
    var selectedFolderId by remember { mutableStateOf<Long?>(null) }
    var showNewSheet by remember { mutableStateOf(false) }

    val filteredNotes = notes.filter { note ->
        val matchesKind = when (filter) {
            NotesFilter.All -> true
            NotesFilter.Notes -> note.kind == NoteEntity.KIND_NOTE
            NotesFilter.Todo -> note.kind == NoteEntity.KIND_TODO
        }
        val matchesPinned = !pinnedOnly || note.pinned
        val matchesFolder = selectedFolderId == null || note.folderId == selectedFolderId
        matchesKind && matchesPinned && matchesFolder
    }

    Page(
        title = "",
        onBack = onBack,
        actions = {
            GlassCircle(painterResource(R.drawable.extras_plus), "New note or list") {
                showNewSheet = true
            }
        },
    ) {
        Text("Notes", style = Vault.type.headline, color = Vault.colors.ink)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Chip("All", filter == NotesFilter.All) { filter = NotesFilter.All }
            Chip("Notes", filter == NotesFilter.Notes) { filter = NotesFilter.Notes }
            Chip("To-do", filter == NotesFilter.Todo) { filter = NotesFilter.Todo }
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            val folderLabel = selectedFolderId?.let { id ->
                folders.firstOrNull { it.id == id }?.name ?: "Folders ▾"
            } ?: "Folders ▾"
            Chip(folderLabel, selectedFolderId != null) {
                if (selectedFolderId != null) selectedFolderId = null else onOpenFolders()
            }
            Chip("Pinned", pinnedOnly) { pinnedOnly = !pinnedOnly }
        }
        if (selectedFolderId == null) {
            for (folder in folders) {
                val count = notes.count { it.folderId == folder.id }
                FolderRow(folder.name, "$count ${if (count == 1) "note" else "notes"}") {
                    selectedFolderId = folder.id
                }
            }
        }
        if (filteredNotes.isEmpty()) {
            MessageState("No notes yet", "Tap + to create a note or to-do list")
        } else {
            val rows = filteredNotes.chunked(2)
            for (pair in rows) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    for (note in pair) {
                        val cardTone = Vault.colors.tones[toneFor(note.tone)] ?: Vault.colors.tones.getValue(Tone.Paper)
                        val subtitle = if (note.kind == NoteEntity.KIND_TODO) {
                            val items = todoItems.filter { it.listId == note.id }
                            val done = items.count { it.checked }
                            "$done of ${items.size}"
                        } else {
                            DateFormatter.format(Instant.ofEpochMilli(note.updatedAt))
                        }
                        val displayTitle = note.title.ifBlank { if (note.kind == NoteEntity.KIND_TODO) "Untitled list" else "Untitled note" }
                        Box(
                            Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 110.dp)
                                .background(
                                    androidx.compose.ui.graphics.Brush.verticalGradient(listOf(cardTone.top, cardTone.bottom)),
                                    Panel,
                                )
                                .pressable {
                                    if (note.kind == NoteEntity.KIND_TODO) onOpenTodo(note.id) else onOpenNote(note.id)
                                }
                                .semantics {
                                    role = Role.Button
                                    contentDescription = "$displayTitle, $subtitle"
                                }
                                .padding(14.dp),
                        ) {
                            Column(
                                Modifier.align(Alignment.BottomStart),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Text(
                                    displayTitle,
                                    style = Vault.type.bodyStrong,
                                    color = cardTone.ink,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(subtitle, style = Vault.type.caption, color = cardTone.ink.copy(alpha = 0.72f))
                            }
                        }
                    }
                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }
        Spacer(Modifier.height(16.dp))
    }

    if (showNewSheet) {
        VaultSheet("Create", { showNewSheet = false }) {
            com.worloncode.papervault.core.ui.VaultRow("New note", "Plain text note") {
                showNewSheet = false
                onCreateNote()
            }
            com.worloncode.papervault.core.ui.VaultRow("New to-do list", "Checklist or shopping list") {
                showNewSheet = false
                onCreateTodo()
            }
            SecondaryButton("Cancel") { showNewSheet = false }
        }
    }
}

/** I02: Note editor screen. */
@Composable
internal fun NoteEditorScreen(
    note: NoteEntity,
    onBack: () -> Unit,
    onShare: (String, String) -> Unit,
    onSave: (String, String) -> Unit,
    onDone: (String, String) -> Unit,
) {
    var title by rememberSaveable(note.id) { mutableStateOf(note.title) }
    var body by rememberSaveable(note.id) { mutableStateOf(note.body) }

    LaunchedEffect(title, body) {
        if (title != note.title || body != note.body) {
            onSave(title, body)
        }
    }

    Page(
        title = title.ifBlank { "Note" },
        onBack = {
            onSave(title, body)
            onBack()
        },
        actions = {
            GlassCircle(painterResource(R.drawable.extras_share), "Share note") {
                onShare(title, body)
            }
            GlassCircle(painterResource(R.drawable.extras_check), "Done editing") {
                onDone(title, body)
            }
        },
        scroll = false,
    ) {
        GlassSurface(Panel, Modifier.fillMaxWidth().weight(1f), fill = Vault.colors.frost) {
            Column(
                Modifier.fillMaxSize().padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                BasicTextField(
                    value = title,
                    onValueChange = { title = it },
                    modifier = Modifier.fillMaxWidth(),
                    textStyle = Vault.type.title.copy(color = Vault.colors.ink),
                    cursorBrush = SolidColor(Vault.colors.accent),
                    singleLine = true,
                    decorationBox = { inner ->
                        if (title.isEmpty()) Text("Title", style = Vault.type.title, color = Vault.colors.inkSoft)
                        inner()
                    },
                )
                HorizontalDivider(color = Vault.colors.line)
                BasicTextField(
                    value = body,
                    onValueChange = { body = it },
                    modifier = Modifier.fillMaxWidth().weight(1f),
                    textStyle = Vault.type.body.copy(color = Vault.colors.ink),
                    cursorBrush = SolidColor(Vault.colors.accent),
                    decorationBox = { inner ->
                        if (body.isEmpty()) Text("Write a note…", style = Vault.type.body, color = Vault.colors.inkSoft)
                        inner()
                    },
                )
            }
        }
        Spacer(Modifier.height(12.dp))
    }
}

