package com.worloncode.papervault.feature.reader

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.viewModelScope
import com.worloncode.papervault.core.design.Chip
import com.worloncode.papervault.core.design.GlassCircle
import com.worloncode.papervault.core.design.GlassSurface
import com.worloncode.papervault.core.design.Vault
import com.worloncode.papervault.core.design.pressable
import com.worloncode.papervault.core.model.AppServices
import com.worloncode.papervault.core.ui.Messages
import com.worloncode.papervault.core.ui.SearchField
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import com.worloncode.papervault.core.ui.R as CoreR

internal const val VIEW_KEY = "reader.view"

/** What the viewer needs from the screen it is on. */
internal class Host(
    val services: AppServices,
    val onBack: () -> Unit,
    /** Opens "where to save"; the answer goes to [ReaderModel.finishSave]. */
    val askSave: (suggestedName: String) -> Unit,
    /** Null where the app's screens cannot be reached (Quick Preview). */
    val onTool: ((String) -> Unit)?,
    val onSettings: (() -> Unit)?,
)

private enum class Shown { Nothing, Menu, GoTo, Pages, Attachments, Comments, View, Export, Reading, Languages }

private fun Context.activity(): Activity? = generateSequence(this) { (it as? ContextWrapper)?.baseContext }.filterIsInstance<Activity>().firstOrNull()

/** An open document (screens E01 to E22). */
@Composable
internal fun Viewer(model: ReaderModel, ready: ReaderState.Ready, host: Host) {
    val context = LocalContext.current
    val resources = LocalResources.current
    val services = host.services
    val scope = rememberCoroutineScope()
    val document = ready.document
    val file = remember(model.path) { File(model.path) }
    val locked = document.info.passwordLocked || document.info.certificateLocked

    var settings by remember { mutableStateOf(viewSettings(services.settings.getString(VIEW_KEY))) }
    var shown by rememberSaveable { mutableStateOf(Shown.Nothing) }
    var link by rememberSaveable { mutableStateOf<String?>(null) }
    // What to do once the person accepts that an unlocked copy leaves the reader.
    var warning by remember { mutableStateOf<Pair<Int, () -> Unit>?>(null) }
    fun careful(verb: Int, action: () -> Unit) {
        if (locked) warning = verb to action else action()
    }

    fun text(id: Int) = resources.getString(id)
    val done: (Boolean) -> Unit = { Messages.show(text(if (it) R.string.reader_saved else R.string.reader_save_failed)) }

    val readAloud = remember(document) {
        ReadAloud(context, document, model.viewModelScope, onPage = { model.goTo(it) }, onProblem = { Messages.show(resources.getString(it)) })
    }
    DisposableEffect(readAloud) { onDispose { readAloud.close() } }
    // Files made to be handed out are kept for a day at most.
    LaunchedEffect(Unit) { withContext(Dispatchers.IO) { cleanOld(outFolder(context), System.currentTimeMillis()) } }
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { readAloud.stop() }

    val view = LocalView.current
    DisposableEffect(view, settings.keepScreenOn) {
        view.keepScreenOn = settings.keepScreenOn
        onDispose { view.keepScreenOn = false }
    }
    DisposableEffect(settings.lockBrightness) {
        val window = context.activity()?.window
        fun brightness(value: Float) {
            window?.let { it.attributes = it.attributes.apply { screenBrightness = value } }
        }
        if (settings.lockBrightness) {
            val now = Settings.System.getInt(context.contentResolver, Settings.System.SCREEN_BRIGHTNESS, 128)
            brightness((now / 255f).coerceIn(0.05f, 1f))
        }
        onDispose { brightness(-1f) }
    }

    fun save() {
        if (model.hasCopy) {
            model.saveAgain(done)
        } else {
            model.saving = Saving.Copy
            host.askSave(model.name)
        }
    }

    fun share(view: Boolean = false) {
        scope.launch {
            if (!handOut(context, services.lock, file, view)) {
                Messages.show(text(if (view) R.string.reader_no_app else R.string.reader_share_failed))
            }
        }
    }

    fun shareAttachment(index: Int) {
        scope.launch {
            val folder = outFolder(context)
            val copy = model.copyAttachment(index, folder)
            if (copy == null || !handOut(context, services.lock, copy, view = false)) {
                Messages.show(text(R.string.reader_share_failed))
            }
        }
    }

    fun selected(action: (String) -> Unit) {
        scope.launch {
            model.selectedText()?.let(action)
            model.clearSelection()
        }
    }

    /** A tap on a page: follow a link, open a comment's marker, or drop the selection. */
    fun tapped(page: Int, x: Float, y: Float) {
        if (model.selection != null) return model.clearSelection()
        val hit = model.linksOf(page).firstOrNull { x >= it.rect.left && x <= it.rect.right && y >= it.rect.top && y <= it.rect.bottom }
        val target = hit?.page
        val address = hit?.uri
        val note = model.comments.any {
            it.page == page && it.type == "Text" && x >= it.rect.left && x <= it.rect.left + 24 && y >= it.rect.top && y <= it.rect.top + 24
        }
        when {
            target != null -> model.goTo(target, hit?.top ?: 0f)
            address != null && opensOutside(address) -> link = address
            note -> shown = Shown.Comments
        }
    }

    // Back undoes one step first. Panels, drawn later, come before these.
    BackHandler(enabled = readAloud.active) { readAloud.stop() }
    BackHandler(enabled = model.finding) { model.endFind() }
    BackHandler(enabled = model.selection != null) { model.clearSelection() }

    when (shown) {
        Shown.Comments -> {
            CommentsScreen(
                model,
                onBack = { shown = Shown.Nothing },
                onPick = {
                    model.goTo(it)
                    shown = Shown.Nothing
                },
                onExport = if (document.info.canCopy) ({ shown = Shown.Export }) else null,
            )
            return
        }
        Shown.Reading -> {
            ReadingScreen(document, model.page, onBack = { shown = Shown.Nothing }, onSettings = host.onSettings)
            return
        }
        else -> Unit
    }

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().imePadding().padding(horizontal = 12.dp)) {
            Row(
                Modifier.fillMaxWidth().padding(vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                GlassCircle(painterResource(CoreR.drawable.ic_back), stringResource(CoreR.string.back), onClick = host.onBack)
                Text(
                    if (model.finding) stringResource(R.string.reader_find_hint) else model.name,
                    Modifier.weight(1f), style = Vault.type.title, color = Vault.colors.ink, maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
                if (model.finding) {
                    GlassCircle(painterResource(CoreR.drawable.ic_close), stringResource(R.string.reader_preview_close)) { model.endFind() }
                } else {
                    GlassCircle(painterResource(CoreR.drawable.ic_search), stringResource(R.string.reader_search)) {
                        readAloud.stop()
                        model.startFind()
                    }
                    GlassCircle(painterResource(CoreR.drawable.ic_more), stringResource(R.string.reader_more)) { shown = Shown.Menu }
                }
            }
            if (model.finding) {
                val count = when {
                    model.query.isBlank() -> null
                    model.hits.isNotEmpty() -> stringResource(R.string.reader_find_count, model.query, model.hit + 1, model.hits.size)
                    model.searching -> stringResource(R.string.reader_find_searching)
                    else -> stringResource(R.string.reader_find_none)
                }
                SearchField(model.query, model::find, stringResource(R.string.reader_find_hint), Modifier.padding(bottom = 8.dp))
                if (count != null) {
                    Text(count, Modifier.padding(bottom = 6.dp), style = Vault.type.caption, color = Vault.colors.ink)
                }
            }
            model.continuedAt?.let { at ->
                Row(Modifier.padding(bottom = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Chip(stringResource(R.string.reader_continued, at + 1), false) { model.continuedAt = null }
                    Chip(stringResource(R.string.reader_first_page), false) {
                        model.continuedAt = null
                        model.goTo(0)
                    }
                }
            }
            Box(Modifier.fillMaxWidth().weight(1f)) {
                Pages(
                    model, ready.sizes, settings.mode,
                    PageLook(settings.dark, readAloud.speaking, ::tapped),
                )
                GlassSurface(
                    RoundedCornerShape(50),
                    Modifier.align(Alignment.BottomEnd).padding(8.dp).pressable { shown = Shown.GoTo },
                    fill = Vault.colors.frost,
                ) {
                    Text(
                        stringResource(R.string.reader_page_of, model.page + 1, document.pages),
                        Modifier.padding(horizontal = 12.dp, vertical = 6.dp), style = Vault.type.label, color = Vault.colors.ink,
                    )
                }
            }
            when {
                model.selection != null -> Dock {
                    if (document.info.canCopy) {
                        DockItem(CoreR.drawable.ic_copy, R.string.reader_copy) {
                            careful(R.string.reader_do_copy) {
                                selected {
                                    copyText(context, it, sensitive = locked)
                                    Messages.show(text(R.string.reader_copied))
                                }
                            }
                        }
                        DockItem(CoreR.drawable.ic_share, R.string.reader_translate) {
                            careful(R.string.reader_do_translate) {
                                selected { if (!translate(context, services.lock, it)) Messages.show(text(R.string.reader_no_app)) }
                            }
                        }
                    }
                    DockItem(R.drawable.reader_play, R.string.reader_read_from_here) {
                        careful(R.string.reader_do_read) {
                            model.selection?.let { readAloud.start(it.page, it.start) }
                            model.clearSelection()
                        }
                    }
                }
                model.finding -> Dock {
                    DockItem(CoreR.drawable.ic_back, R.string.reader_previous) { model.step(-1) }
                    DockItem(R.drawable.reader_play, R.string.reader_next) { model.step(1) }
                }
                readAloud.active -> {
                    Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(0.75f to "0.75", 1f to "1", 1.5f to "1.5").forEach { (speed, label) ->
                            Chip(stringResource(R.string.reader_speed, label), readAloud.speed == speed) { readAloud.changeSpeed(speed) }
                        }
                        Chip((readAloud.language?.displayLanguage ?: stringResource(R.string.reader_language)) + " ▾", false) {
                            shown = Shown.Languages
                        }
                    }
                    Dock {
                        DockItem(R.drawable.reader_back15, R.string.reader_back_15) { readAloud.skip(-1) }
                        if (readAloud.playing) DockItem(R.drawable.reader_pause, R.string.reader_pause) { readAloud.pause() }
                        else DockItem(R.drawable.reader_play, R.string.reader_play) { readAloud.resume() }
                        DockItem(R.drawable.reader_play, R.string.reader_forward_15) { readAloud.skip(1) }
                        DockItem(CoreR.drawable.ic_close, R.string.reader_stop) { readAloud.stop() }
                    }
                }
                else -> Dock {
                    DockItem(CoreR.drawable.ic_share, CoreR.string.share) { share() }
                    DockItem(R.drawable.reader_save, R.string.reader_save) { save() }
                    val tool = host.onTool
                    if (settings.dark) {
                        DockItem(R.drawable.reader_light, R.string.reader_light_pages) {
                            settings = settings.copy(dark = false)
                            services.settings.putString(VIEW_KEY, settings.encoded())
                        }
                        if (tool != null) DockItem(R.drawable.reader_grid, R.string.reader_tools) { tool("all") }
                    } else if (tool != null) {
                        DockItem(R.drawable.reader_sign, R.string.reader_sign) { tool("sign") }
                        DockItem(R.drawable.reader_fill, R.string.reader_fill) { tool("fill") }
                        DockItem(R.drawable.reader_grid, R.string.reader_all_tools) { tool("all") }
                    }
                }
            }
        }

        fun close() {
            shown = Shown.Nothing
        }
        when (shown) {
            Shown.Menu -> MenuPanel(
                buildList {
                    add(MenuItem(R.string.reader_save, R.drawable.reader_file) { save() })
                    add(MenuItem(CoreR.string.share, CoreR.drawable.ic_share) { share() })
                    if (document.info.canPrint) {
                        add(
                            MenuItem(R.string.reader_print, R.drawable.reader_print) {
                                careful(R.string.reader_do_print) {
                                    val tooLong = text(R.string.reader_print_too_long)
                                    if (!printDocument(context, services.lock, model.name, document, model.path, model.viewModelScope, tooLong)) {
                                        Messages.show(text(R.string.reader_no_app))
                                    }
                                }
                            },
                        )
                    }
                    add(
                        MenuItem(R.string.reader_read_aloud, R.drawable.reader_play) {
                            careful(R.string.reader_do_read) {
                                model.endFind()
                                model.clearSelection()
                                readAloud.start(model.page)
                            }
                        },
                    )
                    add(MenuItem(R.string.reader_pages, R.drawable.reader_grid) { shown = Shown.Pages })
                    if (model.attachments.isNotEmpty()) {
                        add(MenuItem(R.string.reader_attached, R.drawable.reader_file) { shown = Shown.Attachments })
                    }
                    add(MenuItem(R.string.reader_comments, R.drawable.reader_sign) { shown = Shown.Comments })
                    add(MenuItem(R.string.reader_view, R.drawable.reader_eye) { shown = Shown.View })
                    add(MenuItem(R.string.reader_reading_mode, R.drawable.reader_eye) { shown = Shown.Reading })
                    add(MenuItem(R.string.reader_open_with, CoreR.drawable.ic_share) { share(view = true) })
                    val tool = host.onTool
                    if (tool != null && document.info.passwordLocked) {
                        add(MenuItem(R.string.reader_remove_password, R.drawable.reader_lock) { tool("password") })
                    }
                },
                ::close,
            )
            Shown.GoTo -> GoToPagePanel(document.pages, model.page, onGo = { model.goTo(it); close() }, onDismiss = ::close)
            Shown.Pages -> PagesPanel(model, ready.sizes, onPick = { model.goTo(it); close() }, onDismiss = ::close)
            Shown.Attachments -> AttachmentsPanel(
                model,
                onSave = { index ->
                    careful(R.string.reader_do_save) {
                        model.saving = Saving.Attachment(index)
                        host.askSave(safeName(model.attachments[index].name, "file", null))
                    }
                },
                onShare = { index -> careful(R.string.reader_do_share) { shareAttachment(index) } },
                onSaveAll = {
                    careful(R.string.reader_do_save) {
                        model.saving = Saving.AllAttachments
                        host.askSave(safeName(model.attachments.first().name, "file", null))
                    }
                },
                onDismiss = ::close,
            )
            Shown.View -> ViewPanel(
                settings,
                onChange = {
                    settings = it
                    services.settings.putString(VIEW_KEY, it.encoded())
                },
                onDismiss = ::close,
            )
            Shown.Export -> ExportPanel(
                onExport = { markdown ->
                    close()
                    careful(R.string.reader_do_export) {
                        model.saving = Saving.Highlights(markdown)
                        host.askSave(model.name.substringBeforeLast('.') + " highlights." + if (markdown) "md" else "txt")
                    }
                },
                onDismiss = ::close,
            )
            Shown.Languages -> LanguagePanel(
                readAloud.languages(), readAloud.language,
                onPick = { readAloud.changeLanguage(it); close() },
                onDismiss = ::close,
            )
            Shown.Nothing, Shown.Comments, Shown.Reading -> Unit
        }
        link?.let { address ->
            AskPanel(
                stringResource(R.string.reader_open_link), address, stringResource(CoreR.string.open),
                onConfirm = {
                    link = null
                    if (!openLink(context, services.lock, address)) Messages.show(text(R.string.reader_no_app))
                },
                onDismiss = { link = null },
            )
        }
        warning?.let { (verb, action) ->
            AskPanel(
                stringResource(R.string.reader_unlocked_copy),
                stringResource(R.string.reader_unlocked_copy_detail, stringResource(verb)),
                stringResource(R.string.reader_continue),
                onConfirm = {
                    warning = null
                    action()
                },
                onDismiss = { warning = null },
            )
        }
    }
}

@Composable
private fun Dock(content: @Composable () -> Unit) {
    GlassSurface(RoundedCornerShape(30.dp), Modifier.fillMaxWidth().padding(vertical = 10.dp)) {
        Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), horizontalArrangement = Arrangement.SpaceEvenly) { content() }
    }
}

@Composable
private fun DockItem(icon: Int, label: Int, onClick: () -> Unit) {
    val words = stringResource(label)
    Column(Modifier.pressable(onClick = onClick).padding(horizontal = 6.dp, vertical = 4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(painterResource(icon), null, Modifier.size(20.dp), tint = Vault.colors.ink)
        Text(words, style = Vault.type.caption, color = Vault.colors.ink)
    }
}
