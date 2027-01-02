package com.worloncode.papervault.feature.reader

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.Image
import com.worloncode.papervault.core.design.Chip
import com.worloncode.papervault.core.design.GlassCircle
import com.worloncode.papervault.core.design.GlassSurface
import com.worloncode.papervault.core.design.Panel
import com.worloncode.papervault.core.design.PrimaryButton
import com.worloncode.papervault.core.design.SecondaryButton
import com.worloncode.papervault.core.design.Vault
import com.worloncode.papervault.core.design.pressable
import com.worloncode.papervault.core.model.engine.PageSize
import com.worloncode.papervault.core.model.engine.PdfDocument
import com.worloncode.papervault.core.ui.FileRow
import com.worloncode.papervault.core.ui.Lead
import com.worloncode.papervault.core.ui.Page
import com.worloncode.papervault.core.ui.VaultField
import com.worloncode.papervault.core.ui.VaultRow
import kotlinx.coroutines.CancellationException
import java.util.Locale
import com.worloncode.papervault.core.ui.R as CoreR

// Menus, sheets and dialogs are drawn inside the window, so that the app lock covers them.

/** A panel over the screen. A tap outside it, or Back, dismisses it. */
@Composable
internal fun Overlay(
    title: String?,
    onDismiss: () -> Unit,
    place: Alignment = Alignment.BottomCenter,
    width: Dp? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    BackHandler(onBack = onDismiss)
    val dismiss by rememberUpdatedState(onDismiss)
    Box(
        Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.3f)).pointerInput(Unit) { detectTapGestures { dismiss() } }
            .statusBarsPadding().navigationBarsPadding().imePadding().padding(12.dp),
        contentAlignment = place,
    ) {
        GlassSurface(
            Panel,
            (if (width != null) Modifier.width(width) else Modifier.fillMaxWidth()).heightIn(max = 600.dp)
                .pointerInput(Unit) { detectTapGestures { } },
            fill = Vault.colors.frost,
        ) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (title != null) Text(title, style = Vault.type.title, color = Vault.colors.ink)
                content()
            }
        }
    }
}

internal class MenuItem(val label: Int, val icon: Int, val action: () -> Unit)

/** The viewer menu (screen E02), under its button. */
@Composable
internal fun MenuPanel(items: List<MenuItem>, onDismiss: () -> Unit) {
    Overlay(null, onDismiss, place = Alignment.TopEnd, width = 240.dp) {
        Column(Modifier.verticalScroll(rememberScrollState())) {
            items.forEach { item ->
                Row(
                    Modifier.fillMaxWidth().pressable { onDismiss(); item.action() }.padding(vertical = 12.dp, horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(stringResource(item.label), Modifier.weight(1f), style = Vault.type.body, color = Vault.colors.ink)
                    Icon(painterResource(item.icon), null, Modifier.size(20.dp), tint = Vault.colors.ink)
                }
            }
        }
    }
}

/** Two buttons under a short text. */
@Composable
internal fun AskPanel(title: String, detail: String, confirm: String, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    Overlay(title, onDismiss, place = Alignment.Center) {
        Text(detail, style = Vault.type.body, color = Vault.colors.ink)
        SecondaryButton(stringResource(CoreR.string.cancel), onClick = onDismiss)
        PrimaryButton(confirm, onClick = onConfirm)
    }
}

/** Screen E04. */
@Composable
internal fun GoToPagePanel(pages: Int, current: Int, onGo: (Int) -> Unit, onDismiss: () -> Unit) {
    var text by rememberSaveable { mutableStateOf((current + 1).toString()) }
    val asked = pageAsked(text, pages)
    Overlay(stringResource(R.string.reader_go_to_page), onDismiss, place = Alignment.Center) {
        VaultField(stringResource(R.string.reader_page_field, pages), text, { text = it.filter(Char::isDigit).take(7) })
        SecondaryButton(stringResource(CoreR.string.cancel), onClick = onDismiss)
        PrimaryButton(stringResource(R.string.reader_go), enabled = asked != null) {
            if (asked != null) onGo(asked)
        }
    }
}

/** Screen E05: every page small, the document's bookmarks and the person's own. */
@Composable
internal fun PagesPanel(model: ReaderModel, sizes: List<PageSize>, onPick: (Int) -> Unit, onDismiss: () -> Unit) {
    var tab by rememberSaveable { mutableStateOf(0) }
    Overlay(stringResource(R.string.reader_pages), onDismiss) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(R.string.reader_chip_pages, R.string.reader_chip_bookmarks, R.string.reader_chip_mine).forEachIndexed { i, label ->
                Chip(stringResource(label), tab == i) { tab = i }
            }
        }
        val list = Modifier.fillMaxWidth().heightIn(max = 340.dp)
        when (tab) {
            0 -> {
                val grid = rememberLazyGridState(initialFirstVisibleItemIndex = model.page)
                LazyVerticalGrid(
                    GridCells.Fixed(3), list, grid,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(sizes.size) { i ->
                        Thumbnail(model, i, sizes[i], current = i == model.page) { onPick(i) }
                    }
                }
            }
            1 -> if (model.outline.isEmpty()) {
                Text(stringResource(R.string.reader_no_bookmarks), style = Vault.type.body, color = Vault.colors.inkSoft)
            } else {
                LazyColumn(list) {
                    items(model.outline) { entry ->
                        Text(
                            entry.title,
                            Modifier.fillMaxWidth().pressable(enabled = entry.page != null) { entry.page?.let(onPick) }
                                .padding(start = (entry.level.coerceIn(0, 6) * 16).dp, top = 12.dp, bottom = 12.dp),
                            style = Vault.type.body,
                            color = Vault.colors.ink,
                        )
                    }
                }
            }
            else -> {
                val mine = model.place.bookmarks.filter { it in sizes.indices }
                if (mine.isEmpty()) {
                    Text(stringResource(R.string.reader_no_mine), style = Vault.type.body, color = Vault.colors.inkSoft)
                } else {
                    LazyColumn(list, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(mine) { page -> VaultRow(stringResource(R.string.reader_page, page + 1)) { onPick(page) } }
                    }
                }
            }
        }
        VaultRow(
            stringResource(if (model.page in model.place.bookmarks) R.string.reader_bookmarked else R.string.reader_bookmark_this),
            stringResource(R.string.reader_bookmark_this_detail),
        ) { model.toggleBookmark() }
    }
}

@Composable
private fun Thumbnail(model: ReaderModel, page: Int, size: PageSize, current: Boolean, onClick: () -> Unit) {
    val width = renderWidth(240, size)
    var image by remember(page) { mutableStateOf(model.cached(page, width)) }
    LaunchedEffect(page) { image = model.render(page, width) }
    Column(Modifier.pressable(onClick = onClick), horizontalAlignment = Alignment.CenterHorizontally) {
        val shape = RoundedCornerShape(10.dp)
        Box(
            Modifier.fillMaxWidth().heightIn(min = 90.dp, max = 150.dp).clip(shape).background(Color.White)
                .border(if (current) 2.dp else 1.dp, if (current) Vault.colors.accent else Vault.colors.line, shape),
            contentAlignment = Alignment.Center,
        ) {
            image?.let { Image(it, null, Modifier.fillMaxWidth(), contentScale = ContentScale.Fit) }
        }
        Text((page + 1).toString(), style = Vault.type.caption, color = Vault.colors.inkSoft)
    }
}

private fun sizeText(bytes: Long?): String? = when {
    bytes == null -> null
    bytes < 1024 -> "$bytes B"
    bytes < 1024 * 1024 -> "${bytes / 1024} KB"
    else -> String.format(Locale.getDefault(), "%.1f MB", bytes / (1024.0 * 1024.0))
}

internal fun fileSize(bytes: Long): String = sizeText(bytes).orEmpty()

/** Screen E06: a tap saves a file, the share icon shares it. */
@Composable
internal fun AttachmentsPanel(model: ReaderModel, onSave: (Int) -> Unit, onShare: (Int) -> Unit, onSaveAll: () -> Unit, onDismiss: () -> Unit) {
    Overlay(stringResource(R.string.reader_attached), onDismiss) {
        LazyColumn(Modifier.fillMaxWidth().heightIn(max = 360.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(model.attachments.size) { i ->
                val file = model.attachments[i]
                FileRow(
                    Lead.Type(file.name.substringAfterLast('.', "").take(4).ifEmpty { "FILE" }),
                    file.name,
                    sizeText(file.size),
                    end = CoreR.drawable.ic_share,
                    endLabel = stringResource(CoreR.string.share),
                    onEnd = { onShare(i) },
                ) { onSave(i) }
            }
        }
        PrimaryButton(stringResource(R.string.reader_save_all), onClick = onSaveAll)
    }
}

/** Screen E20, with the dark reading switch of screen E15. */
@Composable
internal fun ViewPanel(settings: ViewSettings, onChange: (ViewSettings) -> Unit, onDismiss: () -> Unit) {
    Overlay(stringResource(R.string.reader_view), onDismiss) {
        Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(
                ViewMode.Continuous to R.string.reader_view_continuous,
                ViewMode.Single to R.string.reader_view_single,
                ViewMode.Two to R.string.reader_view_two,
            ).forEach { (mode, label) ->
                Choice(stringResource(label), settings.mode == mode) { onChange(settings.copy(mode = mode)) }
            }
            Toggle(stringResource(R.string.reader_dark), settings.dark) { onChange(settings.copy(dark = it)) }
            Toggle(stringResource(R.string.reader_lock_brightness), settings.lockBrightness) { onChange(settings.copy(lockBrightness = it)) }
            Toggle(stringResource(R.string.reader_keep_on), settings.keepScreenOn) { onChange(settings.copy(keepScreenOn = it)) }
        }
    }
}

@Composable
private fun Choice(label: String, selected: Boolean, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().pressable(onClick = onClick), verticalAlignment = Alignment.CenterVertically) {
        RadioButton(selected, onClick)
        Text(label, style = Vault.type.body, color = Vault.colors.ink)
    }
}

@Composable
private fun Toggle(label: String, on: Boolean, onChange: (Boolean) -> Unit) {
    GlassSurface(Panel, Modifier.fillMaxWidth()) {
        Row(Modifier.padding(horizontal = 16.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(label, Modifier.weight(1f), style = Vault.type.bodyStrong, color = Vault.colors.ink)
            Switch(on, onChange)
        }
    }
}

/** Screen E22. */
@Composable
internal fun ExportPanel(onExport: (markdown: Boolean) -> Unit, onDismiss: () -> Unit) {
    var markdown by rememberSaveable { mutableStateOf(false) }
    Overlay(stringResource(R.string.reader_export_highlights), onDismiss, place = Alignment.Center) {
        Choice(stringResource(R.string.reader_text), !markdown) { markdown = false }
        Choice(stringResource(R.string.reader_markdown), markdown) { markdown = true }
        SecondaryButton(stringResource(CoreR.string.cancel), onClick = onDismiss)
        PrimaryButton(stringResource(R.string.reader_export)) { onExport(markdown) }
    }
}

/** The voices read aloud can use. */
@Composable
internal fun LanguagePanel(languages: List<Locale>, chosen: Locale?, onPick: (Locale) -> Unit, onDismiss: () -> Unit) {
    Overlay(stringResource(R.string.reader_language), onDismiss) {
        LazyColumn(Modifier.fillMaxWidth().heightIn(max = 420.dp)) {
            items(languages) { locale -> Choice(locale.displayName, locale == chosen) { onPick(locale) } }
        }
    }
}

/** Screen E18: the comments, to read. The engine cannot add or answer one yet. */
@Composable
internal fun CommentsScreen(model: ReaderModel, onBack: () -> Unit, onPick: (Int) -> Unit, onExport: (() -> Unit)?) {
    BackHandler(onBack = onBack)
    Page(stringResource(R.string.reader_comments), onBack = onBack, scroll = false) {
        // Links and form boxes are not comments anyone wrote.
        val comments = model.comments.filter { it.type !in setOf("Link", "Widget", "Popup") }
        if (comments.isEmpty()) {
            Text(stringResource(R.string.reader_no_comments), style = Vault.type.body, color = Vault.colors.inkSoft)
        }
        LazyColumn(Modifier.fillMaxWidth().weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(comments) { comment ->
                VaultRow(
                    comment.author?.takeIf { it.isNotBlank() } ?: comment.type,
                    listOfNotNull(comment.contents?.takeIf { it.isNotBlank() }, stringResource(R.string.reader_page, comment.page + 1))
                        .joinToString(" · "),
                ) { onPick(comment.page) }
            }
        }
        if (onExport != null && model.comments.any { it.type == "Highlight" }) {
            PrimaryButton(stringResource(R.string.reader_export_highlights), Modifier.padding(bottom = 8.dp), onClick = onExport)
        }
    }
}

/** Screen E07: the text alone, flowed to the width of the screen. */
@Composable
internal fun ReadingScreen(document: PdfDocument, from: Int, onBack: () -> Unit, onSettings: (() -> Unit)?) {
    BackHandler(onBack = onBack)
    Page(
        stringResource(R.string.reader_reading_mode),
        onBack = onBack,
        scroll = false,
        actions = {
            if (onSettings != null) {
                GlassCircle(painterResource(R.drawable.reader_gear), stringResource(R.string.reader_settings), onClick = onSettings)
            }
        },
    ) {
        val list = rememberLazyListState(initialFirstVisibleItemIndex = from)
        LazyColumn(Modifier.fillMaxWidth().weight(1f), list, verticalArrangement = Arrangement.spacedBy(12.dp)) {
            items(document.pages) { page ->
                val text by produceState<String?>(null, document, page) {
                    value = try {
                        document.text.paragraphs(page).joinToString("\n\n") { it.text }
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        ""
                    }
                }
                GlassSurface(Panel, Modifier.fillMaxWidth(), fill = Vault.colors.frost) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(stringResource(R.string.reader_page, page + 1), style = Vault.type.caption, color = Vault.colors.inkSoft)
                        text?.let { Text(it, style = Vault.type.body, color = Vault.colors.ink) }
                    }
                }
            }
        }
    }
}
