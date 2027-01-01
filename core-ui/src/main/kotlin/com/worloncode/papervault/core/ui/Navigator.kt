package com.worloncode.papervault.core.ui

import android.content.Context
import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.getValue
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavHostController
import com.worloncode.papervault.core.model.AppServices
import com.worloncode.papervault.core.model.SaveTarget

/** What one feature asks of another. The owner of the screen answers it. */
sealed class Request(val route: String) {
    /** Track 05. Answered with an ArrayList of paths. */
    class PickFiles(extensions: List<String>, many: Boolean, action: String) :
        Request("pickFiles?ext=${Uri.encode(extensions.joinToString(","))}&many=$many&action=${Uri.encode(action)}")

    /** Track 05. Answered with a path. */
    data object PickFolder : Request(Route.PickFolder)

    /** Track 00. Answered with [SaveTarget.encode]. */
    class PickSaveTarget(suggestedName: String) : Request("pickSaveTarget?name=${Uri.encode(suggestedName)}")

    /** Track 04: after the saved passwords have failed. Answered with the password that opens it. */
    class UnlockFile(path: String) : Request("unlock?path=${Uri.encode(path)}")
}

fun SaveTarget.encode(): String = when (this) {
    is SaveTarget.Library -> "library:" + folderId.orEmpty()
    is SaveTarget.Phone -> "phone:$folder"
}

fun decodeSaveTarget(text: String): SaveTarget =
    if (text.startsWith("phone:")) SaveTarget.Phone(text.removePrefix("phone:"))
    else SaveTarget.Library(text.removePrefix("library:").ifEmpty { null })

class Navigator(private val controller: NavHostController) {
    fun go(route: String) = controller.navigate(route) { launchSingleTop = true }

    fun back() {
        controller.popBackStack()
    }

    /** Opens the screen that answers [request]. The caller reads the answer with [ResultEffect]. */
    fun ask(request: Request, key: String) {
        controller.currentBackStackEntry?.savedStateHandle?.set(PENDING, key)
        controller.navigate(request.route)
    }

    /** Called by the answering screen; pass null for "backed out". */
    fun answer(value: java.io.Serializable?) {
        controller.previousBackStackEntry?.savedStateHandle?.set(RESULT, value)
        back()
    }

    internal companion object {
        const val PENDING = "ask.pending"
        const val RESULT = "ask.result"
    }
}

/** Runs [onResult] when the caller is shown again after [Navigator.ask] with the same [key]. */
@Composable
fun <T> ResultEffect(entry: NavBackStackEntry, key: String, onResult: (T?) -> Unit) {
    val latest by rememberUpdatedState(onResult)
    LaunchedEffect(entry, key) {
        val state = entry.savedStateHandle
        if (state.get<String>(Navigator.PENDING) == key) {
            state.remove<String>(Navigator.PENDING)
            latest(state.remove<T>(Navigator.RESULT))
        }
    }
}

/** Implemented by the application, so that services, widgets and extra activities find the stores. */
interface ServicesProvider {
    val services: AppServices
}

val Context.services: AppServices get() = (applicationContext as ServicesProvider).services
