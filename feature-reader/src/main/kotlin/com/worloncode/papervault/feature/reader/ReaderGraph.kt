package com.worloncode.papervault.feature.reader

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavType
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.worloncode.papervault.core.model.AppServices
import com.worloncode.papervault.core.ui.LoadingState
import com.worloncode.papervault.core.ui.MessageState
import com.worloncode.papervault.core.ui.Messages
import com.worloncode.papervault.core.ui.Navigator
import com.worloncode.papervault.core.ui.Page
import com.worloncode.papervault.core.ui.Request
import com.worloncode.papervault.core.ui.ResultEffect
import com.worloncode.papervault.core.ui.Route
import com.worloncode.papervault.core.ui.saveChoice
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import java.io.File
import com.worloncode.papervault.core.ui.R as CoreR

/** A document opened from the tabs: its own destination, so that Back returns to them. */
private const val TAB = "reader/tab?path={path}"
private const val UNLOCK = "reader.unlock"
private const val SAVE = "reader.save"

/**
 * `reader?path=...` is the viewer (screens E01 to E22); `reader` alone shows the open tabs (B42).
 * Quick Preview (B43 to B50) is its own activity.
 */
fun NavGraphBuilder.readerGraph(navigator: Navigator, services: AppServices) {
    val path = navArgument("path") {
        type = NavType.StringType
        nullable = true
        defaultValue = null
    }
    composable("${Route.Reader}?path={path}", listOf(path)) { entry ->
        val file = entry.arguments?.getString("path")
        if (file == null) {
            TabsScreen(
                services,
                onClose = navigator::back,
                onOpen = { navigator.go("reader/tab?path=${android.net.Uri.encode(it)}") },
                onAdd = { navigator.go(Route.Library) },
            )
        } else {
            DocumentScreen(entry, file, navigator, services)
        }
    }
    composable(TAB, listOf(path)) { entry ->
        DocumentScreen(entry, entry.arguments?.getString("path").orEmpty(), navigator, services)
    }
}

@Composable
private fun DocumentScreen(entry: NavBackStackEntry, path: String, navigator: Navigator, services: AppServices) {
    val model = viewModel(key = path) { ReaderModel(path, services, external = false) }
    val context = LocalContext.current
    val resources = LocalResources.current
    fun unlock() = navigator.ask(Request.UnlockFile(path), UNLOCK)

    ResultEffect<String>(entry, UNLOCK) { password -> if (password != null) model.unlock(password) }
    ResultEffect<ArrayList<String>>(entry, SAVE) { answer ->
        val choice = saveChoice(answer)
        if (choice == null) {
            model.saving = null
        } else {
            model.finishSave(choice) { saved ->
                Messages.show(resources.getString(if (saved) R.string.reader_saved else R.string.reader_save_failed))
            }
        }
    }

    val state = model.state
    if (state == ReaderState.Locked) {
        LaunchedEffect(model) {
            if (!model.asked) {
                model.asked = true
                unlock()
            }
        }
    }
    when (state) {
        is ReaderState.Ready -> Viewer(
            model,
            state,
            Host(
                services,
                onBack = navigator::back,
                askSave = { navigator.ask(Request.PickSaveTarget(it), SAVE) },
                onTool = { navigator.go(Route.tool(it, path)) },
                onSettings = { navigator.go(Route.Settings) },
            ),
        )
        else -> Page(File(path).name, onBack = navigator::back) {
            NotOpen(state, onBack = navigator::back, onPassword = ::unlock)
        }
    }
}

/** Loading (E12), locked, or why the file cannot be shown (E10, E11). */
@Composable
internal fun NotOpen(state: ReaderState, onBack: () -> Unit, onPassword: () -> Unit) {
    when (state) {
        ReaderState.Loading -> {
            MessageState(stringResource(R.string.reader_loading), icon = R.drawable.reader_file)
            LoadingState(stringResource(R.string.reader_page, 1))
        }
        ReaderState.Locked -> MessageState(
            stringResource(R.string.reader_locked),
            action = stringResource(R.string.reader_enter_password),
            icon = R.drawable.reader_lock,
            onAction = onPassword,
        )
        is ReaderState.Failed -> {
            val (title, detail) = when (state.why) {
                Failure.NotFound -> R.string.reader_not_found to R.string.reader_not_found_detail
                Failure.Damaged -> R.string.reader_damaged to R.string.reader_damaged_detail
                Failure.Unreadable -> R.string.reader_unreadable to R.string.reader_unreadable_detail
                Failure.NeedsCertificate -> R.string.reader_certificate to R.string.reader_certificate_detail
                Failure.UnsupportedLock -> R.string.reader_unsupported to null
            }
            MessageState(
                stringResource(title),
                detail?.let { stringResource(it) },
                action = stringResource(CoreR.string.back),
                icon = CoreR.drawable.ic_warning,
                quiet = true,
                onAction = onBack,
            )
        }
        is ReaderState.Ready -> Unit
    }
}
