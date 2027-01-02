package com.worloncode.papervault

import android.os.Bundle
import androidx.activity.enableEdgeToEdge
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.fragment.app.FragmentActivity
import com.worloncode.papervault.core.design.Chip
import com.worloncode.papervault.core.design.PrimaryButton
import com.worloncode.papervault.core.design.Vault
import com.worloncode.papervault.core.design.VaultTheme
import com.worloncode.papervault.core.design.Wallpaper
import com.worloncode.papervault.core.model.LibraryItem
import com.worloncode.papervault.core.ui.*

/** adb shell am start -n com.worloncode.papervault/.GalleryActivity --es id M01 --ez dark false */
class GalleryActivity : FragmentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val id = intent.getStringExtra("id") ?: "M01"
        val dark = intent.getBooleanExtra("dark", false)
        WindowCompat.getInsetsController(window, window.decorView).isAppearanceLightStatusBars = !dark
        setContent { VaultTheme(dark) { Wallpaper { Screen(id) } } }
    }
}

@Composable
private fun BoxScope.Bottom(content: @Composable () -> Unit) {
    Box(Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(16.dp).padding(bottom = 56.dp)) { content() }
}

/** The drawings show a sheet; drawn in place here so that it can be photographed with its screen. */
@Composable
private fun BoxScope.Sheet(title: String, content: @Composable () -> Unit) {
    Box(Modifier.fillMaxSize().background(Color(0x550B1026)))
    Column(
        Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(10.dp)
            .clip(RoundedCornerShape(32.dp)).background(Vault.colors.frost).padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(Modifier.align(Alignment.CenterHorizontally).size(48.dp, 5.dp).clip(RoundedCornerShape(3.dp)).background(Vault.colors.inkSoft))
        Text(title, style = Vault.type.title, color = Vault.colors.ink)
        content()
    }
}

@Composable
private fun Screen(id: String) = Box(Modifier.fillMaxSize()) {
    val row = @Composable { name: String, detail: String -> FileRow(Lead.Type("PDF"), name, detail, end = com.worloncode.papervault.core.ui.R.drawable.ic_more) }
    when (id) {
        "F35" -> {
            Page("Statement.pdf", onBack = {}) {}
            Sheet("Save file") { SaveFileChoices({}, {}, {}) }
        }
        "F38" -> {
            Page("Statement.pdf", onBack = {}) { Paper() }
            Sheet("Saved copy") { SavedChoices("Statement_filled.pdf", "App library · Bank", {}, {}) }
        }
        "F56" -> {
            Page("Statement.pdf", onBack = {}) {}
            Sheet("Select destination folder") {
                val folders = listOf(LibraryItem("bank", "Bank", true), LibraryItem("home", "Home", true))
                LibraryDestination("Statement_filled.pdf", {}, folders, "bank", {}, {}, {})
            }
        }
        "F57" -> PhoneDestination(
            "Statement_filled.pdf", {}, listOf("Internal storage", "Download"),
            listOf(FolderEntry("a", "Invoices", 4), FolderEntry("b", "Tax", 1)), {}, {}, {}, {}, {},
        )
        "M01" -> {
            Page("My Library", onBack = {}) { row("Statement March.pdf", "240 KB") }
            Bottom { Toast("Saved to app library", action = "Open") }
        }
        "M02" -> {
            Page("My Library", onBack = {}) { row("Statement April.pdf", "251 KB") }
            Bottom { Toast("Moved to Recently deleted", action = "Undo") }
        }
        "M03" -> Page("My Library", onBack = {}) {
            SearchField("", {}, "Search my library")
            LoadingRows(6)
        }
        "M04" -> {
            Page("My Library", onBack = {}) {
                LoadingState("Syncing...", 0.45f)
                FileRow(Lead.Folder, "Downloads (synced)", "42 items", end = com.worloncode.papervault.core.ui.R.drawable.ic_more)
            }
            Bottom { Toast("Sync completed") }
        }
        "M05" -> Page("My Library", onBack = {}) {
            SearchField("zzz", {}, "Search my library")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Chip("PDF", true) {}
                Chip("This week", false) {}
            }
            MessageState("No files match these filters", action = "Clear filters", icon = com.worloncode.papervault.core.ui.R.drawable.ic_search, quiet = true)
        }
        "M06" -> {
            Page("Passwords", onBack = {}) {
                FileRow(Lead.Symbol(com.worloncode.papervault.core.ui.R.drawable.ic_key), "Bank statement", "tags: Banking", end = com.worloncode.papervault.core.ui.R.drawable.ic_copy)
            }
            Bottom { Toast("Password copied to clipboard") }
        }
        "M07" -> Page("Statement.pdf", onBack = {}) {
            Warning("Not enough space to save the copy")
            Paper()
            PrimaryButton("Try again") {}
        }
    }
}

/** A stand-in for a page of a document. */
@Composable
private fun Paper() {
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Color.White).padding(22.dp), Arrangement.spacedBy(20.dp)) {
        Text("Account statement", style = Vault.type.bodyStrong, color = Color(0xFF222222))
        repeat(11) { i -> Box(Modifier.fillMaxWidth(if (i % 3 == 2) 0.7f else 1f).height(7.dp).background(Color(0x22000000))) }
    }
}
