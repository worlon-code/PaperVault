package com.worloncode.papervault.feature.extras

import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.worloncode.papervault.core.model.AppServices
import com.worloncode.papervault.core.ui.Navigator
import com.worloncode.papervault.core.ui.Route
import kotlinx.coroutines.launch

internal object ExtrasRoute {
    const val Folders = "extras/folders"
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
}
