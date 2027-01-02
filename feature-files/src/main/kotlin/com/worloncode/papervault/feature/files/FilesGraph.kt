package com.worloncode.papervault.feature.files

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.worloncode.papervault.core.model.AppServices
import com.worloncode.papervault.core.ui.*

internal enum class Mode { Manage, Files, Folder }

fun NavGraphBuilder.filesGraph(navigator: Navigator, services: AppServices) {
    composable(Route.PickFolder) { FilesPage(navigator, services, Mode.Folder) }
    composable(Route.PickFiles) { entry ->
        val args = entry.arguments
        val allowed = args?.getString("ext").orEmpty().split(',')
        val many = args?.getString("many").toBoolean()
        FilesPage(navigator, services, Mode.Files, allowed, many, args?.getString("action").orEmpty())
    }
    composable(Route.Files) { FilesPage(navigator, services, Mode.Manage) }
}

@Composable
private fun FilesPage(
    navigator: Navigator,
    services: AppServices,
    mode: Mode,
    extensions: List<String> = emptyList(),
    many: Boolean = true,
    action: String = "",
) {
    val context = LocalContext.current
    val locked by services.lock.locked.collectAsState()
    fun permitted() = if (Build.VERSION.SDK_INT >= 30) Environment.isExternalStorageManager()
        else context.checkSelfPermission(Manifest.permission.WRITE_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED
    var access by remember { mutableStateOf(permitted()) }
    val request = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        access = permitted()
    }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { access = permitted() }
    val close = { if (mode == Mode.Manage) navigator.back() else navigator.answer(null) }
    if (locked) return
    if (!access) {
        BackHandler(onBack = close)
        Page("Files", onBack = close) {
            MessageState("Storage permission required", "Turn on \"All files access\" so your files can be listed",
                "Open Android settings", com.worloncode.papervault.core.ui.R.drawable.ic_folder) {
                services.lock.exemptNextPause()
                if (Build.VERSION.SDK_INT >= 30) {
                    val intent = Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
                        Uri.parse("package:${context.packageName}"))
                    try {
                        context.startActivity(intent)
                    } catch (_: android.content.ActivityNotFoundException) {
                        context.startActivity(Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION))
                    }
                } else {
                    request.launch(arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE, Manifest.permission.WRITE_EXTERNAL_STORAGE))
                }
            }
        }
        return
    }
    BrowserScreen(navigator, services, mode, extensions, many, action, close)
}
