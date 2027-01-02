package com.worloncode.papervault.core.ui

import android.content.Context
import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.getValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModelProvider
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavHostController
import com.worloncode.papervault.core.model.AppServices
import com.worloncode.papervault.core.model.SaveTarget
import kotlinx.coroutines.flow.first

/** What one feature asks of another. The owner of the screen answers it. */
sealed class Request(val route: String) {
    /** Track 05. Answered with an ArrayList of paths. */
    class PickFiles(extensions: List<String>, many: Boolean, action: String) :
        Request("pickFiles?ext=${Uri.encode(extensions.joinToString(","))}&many=$many&action=${Uri.encode(action)}")

    /** Track 05. Answered with a path. */
    data object PickFolder : Request(Route.PickFolder)

    /** Track 00. Answered with an ArrayList of the file name and [SaveTarget.encode]; read it with [saveChoice]. */
    class PickSaveTarget(suggestedName: String) : Request("pickSaveTarget?name=${Uri.encode(suggestedName)}")

    /**
     * Track 04: after the saved passwords have failed. Answered with the password that opens it, which
     * is never saved: if Android ends the app before the caller has it, ask again.
     */
    class UnlockFile(path: String) : Request("unlock?path=${Uri.encode(path)}")
}

fun SaveTarget.encode(): String = when (this) {
    is SaveTarget.Library -> "library:" + folderId.orEmpty()
    is SaveTarget.Phone -> "phone:$folder"
}

fun decodeSaveTarget(text: String): SaveTarget =
    if (text.startsWith("phone:")) SaveTarget.Phone(text.removePrefix("phone:"))
    else SaveTarget.Library(text.removePrefix("library:").ifEmpty { null })

data class SaveChoice(val name: String, val target: SaveTarget)

fun saveChoice(answer: ArrayList<String>?): SaveChoice? = answer?.let { SaveChoice(it[0], decodeSaveTarget(it[1])) }

class Navigator(private val controller: NavHostController) {
    private var revealed: String? = null

    /**
     * True just after a pop, until the screen underneath has finished coming back. A second tap on the
     * screen that is sliding away must not act on it. A screen sliding in may still answer or ask.
     */
    private val leaving: Boolean
        get() {
            val entry = controller.currentBackStackEntry ?: return true
            return entry.id == revealed && !entry.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)
        }

    fun go(route: String) = controller.navigate(route) { launchSingleTop = true }

    fun back() {
        if (leaving) return
        controller.popBackStack()
        revealed = controller.currentBackStackEntry?.id
    }

    /** Opens the screen that answers [request]. The caller reads the answer with [ResultEffect]. */
    fun ask(request: Request, key: String) {
        // The second half: the asked screen is already current, so this is a second tap.
        val here = controller.currentDestination?.route?.substringBefore('?')
        if (leaving || here == request.route.substringBefore('?')) return
        controller.currentBackStackEntry?.savedStateHandle?.set(PENDING, key)
        controller.navigate(request.route)
    }

    /** Called by the answering screen; pass null for "backed out". */
    fun answer(value: java.io.Serializable?) {
        if (leaving) return
        controller.previousBackStackEntry?.let { caller ->
            // Whatever the unlock screen answers with is a password.
            val secret = if (controller.currentDestination?.route == Route.Unlock) secretOf(caller) else null
            leaveAnswer(caller.savedStateHandle, secret, value)
        }
        back()
    }

    internal companion object {
        const val PENDING = "ask.pending"
        const val RESULT = "ask.result"
        const val SECRET = "ask.secret"
    }
}

/** Runs [onResult] when the caller is shown again after [Navigator.ask] with the same [key]. */
@Composable
fun <T> ResultEffect(entry: NavBackStackEntry, key: String, onResult: (T?) -> Unit) {
    val latest by rememberUpdatedState(onResult)
    LaunchedEffect(entry, key) {
        val state = entry.savedStateHandle
        if (state.get<String>(Navigator.PENDING) == key) {
            // Wait until the screen is fully back, so that onResult may navigate again.
            entry.lifecycle.currentStateFlow.first { it.isAtLeast(Lifecycle.State.RESUMED) }
            state.remove<String>(Navigator.PENDING)
            @Suppress("UNCHECKED_CAST")
            collectAnswer(state, secretOf(entry)) { latest(it as T?) }
        }
    }
}

/** Implemented by the application, so that services, widgets and extra activities find the stores. */
interface ServicesProvider {
    val services: AppServices
}

val Context.services: AppServices get() = (applicationContext as ServicesProvider).services

private fun secretOf(entry: NavBackStackEntry) = ViewModelProvider(entry)[SecretAnswer::class.java]
