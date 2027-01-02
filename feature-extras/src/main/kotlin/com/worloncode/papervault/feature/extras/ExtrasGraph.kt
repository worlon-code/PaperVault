package com.worloncode.papervault.feature.extras

import android.content.Intent
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavType
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.worloncode.papervault.core.model.AppServices
import com.worloncode.papervault.core.ui.Navigator
import com.worloncode.papervault.core.ui.Route
import kotlinx.coroutines.launch

internal object ExtrasRoute {
    const val Folders = "extras/folders"
    const val NotePattern = "extras/note/{id}"
    const val TodoPattern = "extras/todo/{id}"
    fun note(id: Long) = "extras/note/$id"
    fun todo(id: Long) = "extras/todo/$id"
}

@Suppress("UNUSED_PARAMETER")
fun NavGraphBuilder.extrasGraph(navigator: Navigator, services: AppServices) {
    composable(Route.Extras) {
        val context = LocalContext.current
        val repo = remember(context) { NotesRepository(NotesDatabase.get(context).dao()) }
        val scope = rememberCoroutineScope()
        val folders by repo.folders.collectAsState(emptyList())
        val notes by repo.activeNotes.collectAsState(emptyList())
        val todoItems by repo.allTodoItems.collectAsState(emptyList())
        NotesHomeScreen(
            folders = folders,
            notes = notes,
            todoItems = todoItems,
            onBack = navigator::back,
            onOpenFolders = { navigator.go(ExtrasRoute.Folders) },
            onOpenNote = { id -> navigator.go(ExtrasRoute.note(id)) },
            onOpenTodo = { id -> navigator.go(ExtrasRoute.todo(id)) },
            onCreateNote = {
                scope.launch {
                    val id = repo.createNote(kind = NoteEntity.KIND_NOTE, tone = "Paper")
                    navigator.go(ExtrasRoute.note(id))
                }
            },
            onCreateTodo = {
                scope.launch {
                    val id = repo.createNote(kind = NoteEntity.KIND_TODO, tone = "Sage")
                    navigator.go(ExtrasRoute.todo(id))
                }
            },
        )
    }
    composable(
        ExtrasRoute.NotePattern,
        arguments = listOf(navArgument("id") { type = NavType.LongType }),
    ) { entry ->
        val id = entry.arguments?.getLong("id") ?: return@composable
        val context = LocalContext.current
        val repo = remember(context) { NotesRepository(NotesDatabase.get(context).dao()) }
        val scope = rememberCoroutineScope()
        val note by repo.observeNote(id).collectAsState(null)
        val current = note ?: return@composable
        NoteEditorScreen(
            note = current,
            onBack = navigator::back,
            onShare = { title, body ->
                val text = listOf(title, body).filter { it.isNotBlank() }.joinToString("\n\n")
                val intent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, text)
                }
                services.lock.exemptNextPause()
                context.startActivity(Intent.createChooser(intent, "Share note"))
            },
            onSave = { title, body -> scope.launch { repo.saveNote(id, title, body) } },
            onDone = { title, body ->
                scope.launch {
                    repo.saveNote(id, title, body)
                    navigator.back()
                }
            },
        )
    }
}
