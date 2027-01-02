package com.worloncode.papervault.feature.extras

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.view.WindowCompat
import com.worloncode.papervault.core.design.VaultTheme
import com.worloncode.papervault.core.design.Wallpaper

/**
 * Debug-only preview for notes & to-do screens in light and dark mode.
 * Launch: adb shell am start -n com.worloncode.papervault/com.worloncode.papervault.feature.extras.NotesPreviewActivity --es id I01 --ez dark false
 */
class NotesPreviewActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val id = intent.getStringExtra("id") ?: "I01"
        val dark = intent.getBooleanExtra("dark", false)
        WindowCompat.getInsetsController(window, window.decorView).isAppearanceLightStatusBars = !dark

        val now = System.currentTimeMillis()
        val sampleFolders = listOf(
            NoteFolderEntity(1, "Work notes", now),
        )
        val sampleNotes = listOf(
            NoteEntity(1, 1, "Thought", "Quick note", NoteEntity.KIND_NOTE, "Paper", pinned = true, updatedAt = now),
            NoteEntity(2, null, "Shopping", "", NoteEntity.KIND_TODO, "Sage", pinned = false, updatedAt = now - 86_400_000L),
            NoteEntity(3, 1, "Meeting", "Agenda", NoteEntity.KIND_NOTE, "Butter", pinned = false, updatedAt = now - 86_400_000L),
        )
        val sampleTodos = listOf(
            TodoItemEntity(1, 2, "Vegetables", checked = true, sortOrder = 0),
            TodoItemEntity(2, 2, "Fruit", checked = true, sortOrder = 1),
            TodoItemEntity(3, 2, "Milk", checked = false, sortOrder = 2),
        )

        setContent {
            VaultTheme(dark = dark) {
                Wallpaper {
                    when (id) {
                        "I01" -> NotesHomeScreen(
                            folders = sampleFolders,
                            notes = sampleNotes,
                            todoItems = sampleTodos,
                            onBack = {},
                            onOpenFolders = {},
                            onOpenNote = {},
                            onOpenTodo = {},
                            onCreateNote = {},
                            onCreateTodo = {},
                        )
                        "I02" -> NoteEditorScreen(
                            note = sampleNotes[2].copy(body = "Agenda\n• Review Q1 budget\n• Confirm delivery dates"),
                            onBack = {},
                            onShare = { _, _ -> },
                            onSave = { _, _ -> },
                            onDone = { _, _ -> },
                        )
                    }
                }
            }
        }
    }
}

