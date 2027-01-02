package com.worloncode.papervault.feature.reader

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.OpenableColumns
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavBackStackEntry
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.worloncode.papervault.core.design.GlassCircle
import com.worloncode.papervault.core.design.GlassSurface
import com.worloncode.papervault.core.design.PrimaryButton
import com.worloncode.papervault.core.design.Vault
import com.worloncode.papervault.core.design.VaultTheme
import com.worloncode.papervault.core.design.Wallpaper
import com.worloncode.papervault.core.model.AppServices
import com.worloncode.papervault.core.model.ThemeMode
import com.worloncode.papervault.core.ui.CurrentActivity
import com.worloncode.papervault.core.ui.LoadingRows
import com.worloncode.papervault.core.ui.MessageHost
import com.worloncode.papervault.core.ui.MessageState
import com.worloncode.papervault.core.ui.Messages
import com.worloncode.papervault.core.ui.Navigator
import com.worloncode.papervault.core.ui.Request
import com.worloncode.papervault.core.ui.ResultEffect
import com.worloncode.papervault.core.ui.RowShape
import com.worloncode.papervault.core.ui.saveChoice
import com.worloncode.papervault.core.ui.saveTargetGraph
import com.worloncode.papervault.core.ui.services
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import com.worloncode.papervault.core.ui.R as CoreR

private const val PREVIEW = "preview"
private const val SAVE = "preview.save"

/** Quick Preview: a PDF another app hands over (screens B43 to B50). */
class QuickPreviewActivity : FragmentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // Before the first frame, so that no picture of the file can be taken.
        if (services.settings.settings.value.secureScreen) window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            window.addFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND)
            window.attributes = window.attributes.apply { blurBehindRadius = 40 }
        }
        val address = intent.data
        val allowed = address != null && acceptableAddress(address.scheme, address.authority, packageName) {
            packageManager.resolveContentProvider(it, 0)?.packageName
        }
        val uri = if (allowed) address else null
        setContent { Root(services, uri, ::finish) }
    }

    override fun onStart() {
        super.onStart()
        CurrentActivity.activity = this
        services.lock.resumed()
    }

    override fun onStop() {
        services.lock.paused()
        super.onStop()
    }
}

private sealed interface Received {
    data object Copying : Received
    data object Failed : Received
    /** [keeps] is true for a file that is already PaperVault's own. */
    data class Here(val path: String, val keeps: Boolean) : Received
}

/** Takes a copy of the file; the sender's address may stop working. */
private class PreviewModel(context: Context, private val services: AppServices, private val uri: Uri?) : ViewModel() {
    var received by mutableStateOf<Received>(Received.Copying)
        private set

    init {
        val app = context.applicationContext
        viewModelScope.launch {
            received = try {
                if (uri == null) Received.Failed else receive(app, uri)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Received.Failed
            }
        }
    }

    private suspend fun receive(app: Context, uri: Uri): Received = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        cleanOld(incomingFolder(app), now)
        cleanOld(outFolder(app), now)
        val name = app.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use {
            if (it.moveToFirst()) it.getString(0) else null
        }
        val folder = newFolder(incomingFolder(app))
        val input = app.contentResolver.openInputStream(uri) ?: throw IOException("Nothing to read")
        val copy = input.use { copyIn(it, folder, safeName(name), copyLimit(app.cacheDir.usableSpace)) { ensureActive() } }
        val own = inLibrary(copy, services.library.all())
        if (own == null) {
            Received.Here(copy.path, keeps = false)
        } else {
            folder.deleteRecursively()
            Received.Here(own, keeps = true)
        }
    }
}

@Composable
private fun Root(services: AppServices, uri: Uri?, onClose: () -> Unit) {
    val settings by services.settings.settings.collectAsState()
    val dark = when (settings.themeMode) {
        ThemeMode.System -> isSystemInDarkTheme()
        ThemeMode.Light -> false
        ThemeMode.Dark -> true
    }
    VaultTheme(dark, Color(settings.accentColor), settings.fontSizeAdjustment) {
        val controller = rememberNavController()
        val navigator = remember(controller) { Navigator(controller) }
        val current by controller.currentBackStackEntryAsState()
        val route = current?.destination?.route
        Box(Modifier.fillMaxSize()) {
            // The "where to save" screens are whole screens; the preview lets the other app show through.
            if (route != null && route != PREVIEW) Wallpaper {}
            NavHost(controller, startDestination = PREVIEW) {
                composable(PREVIEW) { entry -> Preview(entry, services, uri, navigator, onClose) }
                saveTargetGraph(navigator, services)
            }
            // The preview says this on its own card; the "where to save" screens need covering.
            val locked by services.lock.locked.collectAsState()
            if (locked && route != null && route != PREVIEW) {
                BackHandler { navigator.answer(null) }
                Wallpaper(Modifier.pointerInput(Unit) { detectTapGestures { } }) { AppLocked() }
            }
            MessageHost(Modifier.align(Alignment.BottomCenter).navigationBarsPadding())
        }
    }
}

/** Nothing of the file is shown or saved while PaperVault is locked. */
@Composable
private fun AppLocked() {
    val context = androidx.compose.ui.platform.LocalContext.current
    MessageState(
        stringResource(R.string.reader_preview_app_locked),
        action = stringResource(R.string.reader_preview_open_app),
        icon = R.drawable.reader_lock,
    ) {
        context.packageManager.getLaunchIntentForPackage(context.packageName)?.let {
            context.startActivity(it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
    }
}

@Composable
private fun Preview(entry: NavBackStackEntry, services: AppServices, uri: Uri?, navigator: Navigator, onClose: () -> Unit) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val resources = LocalResources.current
    val locked by services.lock.locked.collectAsState()
    val incoming = viewModel { PreviewModel(context, services, uri) }
    val received = incoming.received

    // Nothing is opened, and no saved password tried, while the app is locked.
    var unlockedOnce by remember { mutableStateOf(!locked) }
    LaunchedEffect(locked) { if (!locked) unlockedOnce = true }
    val model = if (received is Received.Here && unlockedOnce) {
        viewModel(key = received.path) { ReaderModel(received.path, services, external = true, keeps = received.keeps) }
    } else {
        null
    }
    var full by rememberSaveable { mutableStateOf(false) }

    // The answer is kept until the file is open again: the app lock may have come on meanwhile.
    var answered by rememberSaveable { mutableStateOf<ArrayList<String>?>(null) }
    ResultEffect<ArrayList<String>>(entry, SAVE) { answered = it }
    LaunchedEffect(model, answered) {
        val choice = saveChoice(answered)
        if (choice != null && model != null) {
            answered = null
            model.finishSave(choice) { saved ->
                Messages.show(resources.getString(if (saved) R.string.reader_saved else R.string.reader_save_failed))
            }
        }
    }

    if (locked) {
        Card(onClose, onFull = {}) { AppLocked() }
        return
    }

    val state = model?.state
    if (full && model != null && state is ReaderState.Ready) {
        BackHandler { full = false }
        Wallpaper {
            Viewer(
                model,
                state,
                Host(
                    services,
                    onBack = { full = false },
                    askSave = { navigator.ask(Request.PickSaveTarget(it), SAVE) },
                    onTool = null,
                    onSettings = null,
                ),
            )
        }
        return
    }

    Card(onClose, onFull = { if (state is ReaderState.Ready) full = true }) {
        when {
            received == Received.Failed || state is ReaderState.Failed -> {
                MessageState(
                    stringResource(R.string.reader_preview_cannot),
                    stringResource(R.string.reader_damaged_detail),
                    action = stringResource(R.string.reader_preview_close),
                    icon = CoreR.drawable.ic_warning,
                    onAction = onClose,
                )
            }
            model != null && state == ReaderState.Locked -> AskPassword(model.wrongPassword, model::unlock)
            model != null && state is ReaderState.Ready -> FirstLook(model, state, services, navigator, onOpen = { full = true })
            else -> LoadingRows(4)
        }
    }
}

/** The card over the other app. Drag its top down to close, up to open the file fully. */
@Composable
private fun Card(onClose: () -> Unit, onFull: () -> Unit, content: @Composable () -> Unit) {
    val close by rememberUpdatedState(onClose)
    val open by rememberUpdatedState(onFull)
    Box(Modifier.fillMaxSize().pointerInput(Unit) { detectTapGestures { close() } }, contentAlignment = Alignment.BottomCenter) {
        Wallpaper(
            Modifier.fillMaxHeight(0.84f).clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                .pointerInput(Unit) { detectTapGestures { } },
        ) {
            Column(Modifier.fillMaxSize().navigationBarsPadding().imePadding().padding(horizontal = 16.dp)) {
                Column(
                    Modifier.fillMaxWidth().pointerInput(Unit) {
                        var moved = 0f
                        val far = 110.dp.toPx()
                        detectVerticalDragGestures(
                            onDragStart = { moved = 0f },
                            onDragEnd = {
                                if (moved > far) close() else if (moved < -far) open()
                            },
                        ) { change, by ->
                            change.consume()
                            moved += by
                        }
                    }.padding(vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(Modifier.width(44.dp).height(5.dp).clip(RoundedCornerShape(50)).background(Vault.colors.inkSoft))
                    Text(stringResource(R.string.reader_preview), style = Vault.type.title, color = Vault.colors.ink)
                }
                content()
            }
        }
    }
}

/** Screens B43 and B47: the first page, what the file is, and "Open". */
@Composable
private fun FirstLook(model: ReaderModel, ready: ReaderState.Ready, services: AppServices, navigator: Navigator, onOpen: () -> Unit) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val resources = LocalResources.current
    val scope = rememberCoroutineScope()
    val file = remember(model.path) { File(model.path) }
    var menu by rememberSaveable { mutableStateOf(false) }
    var image by remember { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(model) { ready.sizes.firstOrNull()?.let { image = model.render(0, renderWidth(1000, it)) } }

    fun hand(view: Boolean) {
        scope.launch {
            if (!handOut(context, services.lock, file, view)) {
                Messages.show(resources.getString(if (view) R.string.reader_no_app else R.string.reader_share_failed))
            }
        }
    }

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().padding(bottom = 12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                image?.let { Image(it, null, Modifier.fillMaxSize(), contentScale = ContentScale.Fit) } ?: LoadingRows(4)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        model.name.substringBeforeLast('.'),
                        style = Vault.type.bodyStrong, color = Vault.colors.ink, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    )
                    val size = fileSize(file.length())
                    val pages = ready.document.pages
                    Text(
                        if (pages == 1) stringResource(R.string.reader_preview_detail_one, size)
                        else stringResource(R.string.reader_preview_detail, pages, size),
                        style = Vault.type.caption, color = Vault.colors.inkSoft,
                    )
                }
                GlassCircle(painterResource(CoreR.drawable.ic_more), stringResource(R.string.reader_more)) { menu = true }
            }
            PrimaryButton(stringResource(CoreR.string.open), onClick = onOpen)
        }
        if (menu) {
            MenuPanel(
                listOf(
                    MenuItem(CoreR.string.share, CoreR.drawable.ic_share) { hand(false) },
                    MenuItem(R.string.reader_preview_save_copy, R.drawable.reader_file) {
                        model.saving = Saving.Copy
                        navigator.ask(Request.PickSaveTarget(model.name), SAVE)
                    },
                    MenuItem(R.string.reader_open_with, R.drawable.reader_eye) { hand(true) },
                ),
            ) { menu = false }
        }
    }
}

/** Screen B48. The password stays out of anything Android saves. */
@Composable
private fun AskPassword(wrong: Boolean, onUnlock: (String) -> Unit) {
    var password by remember { mutableStateOf("") }
    fun unlock() {
        if (password.isNotEmpty()) onUnlock(password)
    }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        MessageState(
            stringResource(R.string.reader_preview_enter),
            stringResource(if (wrong) R.string.reader_preview_wrong else R.string.reader_preview_failed_saved),
            icon = R.drawable.reader_lock,
        )
        GlassSurface(RowShape, Modifier.fillMaxWidth()) {
            BasicTextField(
                password,
                { password = it },
                Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 10.dp),
                textStyle = Vault.type.body.copy(color = Vault.colors.ink),
                singleLine = true,
                cursorBrush = SolidColor(Vault.colors.accent),
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { unlock() }),
                decorationBox = { field ->
                    Column {
                        Text(stringResource(R.string.reader_preview_password), style = Vault.type.caption, color = Vault.colors.inkSoft)
                        field()
                    }
                },
            )
        }
        PrimaryButton(stringResource(R.string.reader_preview_unlock), onClick = ::unlock)
    }
}
