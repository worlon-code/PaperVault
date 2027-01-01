package com.worloncode.papervault.feature.backup

import android.app.Activity
import android.app.Application
import android.content.ClipData
import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.worloncode.papervault.core.design.GlassSurface
import com.worloncode.papervault.core.design.Panel
import com.worloncode.papervault.core.design.Vault
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.core.content.FileProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.worloncode.papervault.core.model.AppServices
import com.worloncode.papervault.core.model.Progress
import com.worloncode.papervault.core.ui.*
import com.worloncode.papervault.core.design.PrimaryButton
import com.worloncode.papervault.core.design.SecondaryButton
import java.io.File

fun NavGraphBuilder.backupGraph(navigator: Navigator, services: AppServices) {
    composable(Route.Backup) { BackupFlow(navigator, services, false) }
    composable("${Route.Backup}/welcome") { BackupFlow(navigator, services, true) }
}

@Composable
private fun BackupFlow(navigator: Navigator, services: AppServices, welcome: Boolean) {
    val context = LocalContext.current
    val state = viewModel { BackupState(services, context.applicationContext as Application).apply { if (welcome) show(Screen.Welcome) } }
    val locked by services.lock.locked.collectAsState()
    val jobs by services.jobs.jobs.collectAsState()
    val pick = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) state.pick(uri) else state.back()
    }
    val save = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")) { uri ->
        if (uri != null) state.save(uri)
    }
    val consent = rememberLauncherForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { result ->
        state.accept(result.data.takeIf { result.resultCode == Activity.RESULT_OK })
    }
    LaunchedEffect(state.screen, locked) {
        if (!locked && state.screen == Screen.Confirm && state.error == null && state.consent == null) state.connect()
    }
    LaunchedEffect(state.consent, locked) {
        if (locked) return@LaunchedEffect
        state.consent?.let {
            state.consent = null
            services.lock.exemptNextPause()
            consent.launch(it)
        }
    }
    if (locked) return
    val back = {
        when (state.screen) {
            Screen.Home, Screen.Welcome -> navigator.back()
            else -> state.back()
        }
    }
    BackHandler(onBack = back)
    val progress = jobs.firstOrNull { it.id == state.operation }?.progress
    BackupScaffold(
        state = state,
        progress = progress,
        onBack = back,
        onPick = {
            services.lock.exemptNextPause()
            pick.launch(arrayOf("*/*"))
        },
        onSave = {
            services.lock.exemptNextPause()
            save.launch(state.filename)
        },
        onShare = {
            try {
                val folder = File(context.cacheDir, "backup").apply { mkdirs() }
                val file = File(folder, state.filename)
                file.writeBytes(checkNotNull(state.output))
                val uri = FileProvider.getUriForFile(context, "${context.packageName}.backup", file)
                val send = Intent(Intent.ACTION_SEND).apply {
                    type = "application/octet-stream"
                    putExtra(Intent.EXTRA_STREAM, uri)
                    clipData = ClipData.newRawUri(state.filename, uri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                services.lock.exemptNextPause()
                context.startActivity(Intent.createChooser(send, "Share backup"))
            } catch (_: Exception) {
                state.error = "Could not share the backup"
            }
        },
        onStartFresh = { navigator.back() },
    )
}

@Composable
internal fun BackupScaffold(
    state: BackupState,
    progress: Progress?,
    onBack: () -> Unit,
    onPick: () -> Unit,
    onSave: () -> Unit,
    onShare: () -> Unit,
    onStartFresh: () -> Unit,
) {
    Page(
        state.screen.title,
        onBack = onBack,
        actions = {
            if (state.screen == Screen.Drive && state.files.any { it.device != null }) {
                com.worloncode.papervault.core.design.GlassCircle(
                    painterResource(R.drawable.backup_check),
                    "Select backups to delete",
                ) {
                    if (state.removing.isNotEmpty()) {
                        state.authorize(Screen.Delete)
                    } else {
                        val first = state.files.firstOrNull { it.device != null }
                        if (first != null) state.removing = setOf(first)
                    }
                }
            }
        },
    ) {
        val content: @Composable () -> Unit = {
            state.error?.let { Warning(it) }
            when (state.screen) {
                Screen.Welcome -> {
                    StatusIcon(R.drawable.backup_cloud)
                    MessageState("Coming from PDF Manager?", "Restore your backup from Google Drive or a file")
                    PrimaryButton("Restore from Google Drive") { state.show(Screen.Connect) }
                    SecondaryButton("Restore from a file") { state.show(Screen.Pick) }
                    SecondaryButton("Start fresh", onClick = onStartFresh)
                }
                Screen.Home -> Home(state)
                Screen.Pick -> Picker(state, onPick)
                Screen.Create, Screen.Open, Screen.DrivePhrase -> Passphrase(state)
                Screen.Ready -> Ready(onSave = onSave, onShare = onShare)
                Screen.Damaged -> {
                    StatusIcon(R.drawable.backup_warning)
                    MessageState("This backup could not be opened", "Wrong passphrase or corrupted backup", "Try again", state::back)
                }
                Screen.Passwords, Screen.Rename -> PasswordReview(state)
                Screen.Documents, Screen.Choose, Screen.Replace, Screen.Restored -> LibraryReview(state)
                Screen.Working -> {
                    StatusIcon(R.drawable.backup_cloud)
                    MessageState(state.workTitle, "Do not close the app")
                    LoadingState(progress?.current.orEmpty(), progress?.takeIf { it.total > 0 }?.let { it.done.toFloat() / it.total })
                    SecondaryButton("Cancel", onClick = state::back)
                }
                Screen.Summary -> {
                    StatusIcon(R.drawable.backup_done)
                    MessageState("Restore finished")
                    for ((name, message) in state.summary) {
                        val icon = when {
                            message.contains("Could not", ignoreCase = true) -> R.drawable.backup_warning
                            name.contains("Password", ignoreCase = true) -> R.drawable.backup_key
                            name.contains("Document", ignoreCase = true) -> R.drawable.backup_file
                            else -> R.drawable.backup_pen
                        }
                        BackupRow(name, message, icon, trailing = "") {}
                    }
                    PrimaryButton("Done", onClick = state::back)
                }
                else -> DriveScreens(state)
            }
        }
        when (state.screen) {
            Screen.Create, Screen.Ready, Screen.Open, Screen.Rename, Screen.Replace,
            Screen.Signatures, Screen.Delete, Screen.DrivePhrase, Screen.Disconnect -> {
                Dialog(onDismissRequest = onBack) {
                    GlassSurface(Panel, Modifier.fillMaxWidth(), fill = Vault.colors.frost) {
                        Column(
                            Modifier.verticalScroll(rememberScrollState()).padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) { content() }
                    }
                }
            }
            Screen.Parts, Screen.Confirm -> VaultSheet(
                if (state.screen == Screen.Parts) "What to restore" else "Confirm it is you", onBack,
            ) { content() }
            else -> content()
        }
    }
}

private val Screen.title: String
    get() = when (this) {
        Screen.Welcome -> "Bring your data"
        Screen.Home -> "Backup and restore"
        Screen.Create, Screen.Ready -> "Backup"
        Screen.Pick -> "Pick a backup file"
        Screen.Open, Screen.Damaged, Screen.Restored -> "Restore"
        Screen.Passwords, Screen.Rename, Screen.Documents, Screen.Replace -> "Review restore"
        Screen.Choose -> "Choose items"
        else -> "Google Drive"
    }
