package com.worloncode.papervault.feature.reader

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import android.graphics.Bitmap
import com.worloncode.papervault.core.design.GlassCircle
import com.worloncode.papervault.core.design.GlassSurface
import com.worloncode.papervault.core.design.Panel
import com.worloncode.papervault.core.design.SecondaryButton
import com.worloncode.papervault.core.design.Vault
import com.worloncode.papervault.core.design.pressable
import com.worloncode.papervault.core.model.AppServices
import com.worloncode.papervault.core.model.engine.PdfEngine
import com.worloncode.papervault.core.ui.MessageState
import com.worloncode.papervault.core.ui.Page
import kotlinx.coroutines.CancellationException
import java.io.File
import com.worloncode.papervault.core.ui.R as CoreR

/** The documents opened lately (screen B42). */
@Composable
internal fun TabsScreen(services: AppServices, onClose: () -> Unit, onOpen: (String) -> Unit, onAdd: () -> Unit) {
    var tabs by remember { mutableStateOf(decodeTabs(services.settings.getString(ReaderModel.TABS_KEY))) }
    fun keep(next: List<String>) {
        tabs = next
        services.settings.putString(ReaderModel.TABS_KEY, encodeTabs(next))
    }
    Page(
        if (tabs.size == 1) stringResource(R.string.reader_open_one) else stringResource(R.string.reader_open_count, tabs.size),
        scroll = false,
        leading = { GlassCircle(painterResource(CoreR.drawable.ic_close), stringResource(R.string.reader_preview_close), onClick = onClose) },
        actions = { GlassCircle(painterResource(CoreR.drawable.ic_add), stringResource(R.string.reader_add), onClick = onAdd) },
    ) {
        if (tabs.isEmpty()) {
            MessageState(stringResource(R.string.reader_nothing_open), action = stringResource(R.string.reader_open_library), onAction = onAdd)
            return@Page
        }
        LazyVerticalGrid(
            GridCells.Fixed(2),
            Modifier.fillMaxWidth().weight(1f),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            items(tabs, key = { it }) { path ->
                Tab(services.pdf, path, onOpen = { onOpen(path) }, onDrop = { keep(tabs - path) })
            }
        }
        SecondaryButton(stringResource(R.string.reader_close_all), Modifier.padding(bottom = 8.dp)) {
            keep(emptyList())
            onClose()
        }
    }
}

@Composable
private fun Tab(engine: PdfEngine, path: String, onOpen: () -> Unit, onDrop: () -> Unit) {
    val name = File(path).name
    GlassSurface(Panel, Modifier.fillMaxWidth().pressable(onClick = onOpen)) {
        Column(Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            val first by produceState<FirstPage>(FirstPage.Waiting, path) { value = firstPage(engine, path) }
            Box(
                Modifier.fillMaxWidth().aspectRatio(0.72f).clip(RoundedCornerShape(14.dp)).background(Color.White),
                contentAlignment = Alignment.Center,
            ) {
                when (val page = first) {
                    is FirstPage.Drawn -> Image(page.image, null, Modifier.fillMaxSize(), contentScale = ContentScale.Fit)
                    FirstPage.Locked -> Icon(
                        painterResource(R.drawable.reader_lock), stringResource(R.string.reader_locked_short), Modifier.size(40.dp), tint = Color.Gray,
                    )
                    FirstPage.Gone -> Icon(painterResource(CoreR.drawable.ic_warning), null, Modifier.size(40.dp), tint = Color.Gray)
                    FirstPage.Waiting -> Unit
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(name, Modifier.weight(1f), style = Vault.type.label, color = Vault.colors.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Icon(
                    painterResource(CoreR.drawable.ic_close),
                    stringResource(R.string.reader_close_tab, name),
                    Modifier.pressable(onClick = onDrop).padding(8.dp).size(18.dp),
                    tint = Vault.colors.inkSoft,
                )
            }
        }
    }
}

private sealed interface FirstPage {
    data object Waiting : FirstPage
    data object Locked : FirstPage
    data object Gone : FirstPage
    class Drawn(val image: ImageBitmap) : FirstPage
}

/** A locked file shows only a lock: no password is tried just to draw a tab. */
private suspend fun firstPage(engine: PdfEngine, path: String): FirstPage = when (val opened = openAt(engine, path)) {
    Opened.Locked -> FirstPage.Locked
    is Opened.Refused -> FirstPage.Gone
    is Opened.Document -> opened.document.use { document ->
        try {
            val page = document.render(0, renderWidth(320, document.size(0)))
            FirstPage.Drawn(Bitmap.createBitmap(page.pixels, page.width, page.height, Bitmap.Config.ARGB_8888).asImageBitmap())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            FirstPage.Gone
        }
    }
}
