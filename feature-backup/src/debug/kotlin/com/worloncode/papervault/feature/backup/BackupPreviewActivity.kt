package com.worloncode.papervault.feature.backup

import android.app.Application
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.view.WindowCompat
import com.worloncode.papervault.core.backup.DriveBackup
import com.worloncode.papervault.core.backup.DriveFile
import com.worloncode.papervault.core.backup.PasswordPlan
import com.worloncode.papervault.core.backup.SavedPassword
import com.worloncode.papervault.core.design.VaultTheme
import com.worloncode.papervault.core.design.Wallpaper
import com.worloncode.papervault.core.model.BackupParts
import com.worloncode.papervault.core.model.PasswordEntry
import com.worloncode.papervault.core.model.Progress
import com.worloncode.papervault.core.ui.services
import java.time.Instant

/**
 * Debug-only preview for screens that cannot be reached without live Drive sign-in.
 * Launch: adb shell am start -n com.worloncode.papervault/com.worloncode.papervault.feature.backup.BackupPreviewActivity --es id D13 --ez dark false
 */
class BackupPreviewActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val id = intent.getStringExtra("id") ?: "D07"
        val dark = intent.getBooleanExtra("dark", false)
        WindowCompat.getInsetsController(window, window.decorView).isAppearanceLightStatusBars = !dark
        val services = applicationContext.services
        val state = BackupState(services, applicationContext as Application).apply {
            populate(this, id, services)
        }
        val progress = if (id == "D15") Progress(70, 100, "Checking the upload") else null
        setContent {
            VaultTheme(dark) {
                Wallpaper {
                    BackupScaffold(
                        state = state,
                        progress = progress,
                        onBack = state::back,
                        onPick = {},
                        onSave = {},
                        onShare = {},
                        onStartFresh = {},
                    )
                }
            }
        }
    }

    private fun populate(state: BackupState, id: String, services: com.worloncode.papervault.core.model.AppServices) {
        val sampleRows = listOf(
            SavedPassword(PasswordEntry(1, "Email"), "secret-1"),
            SavedPassword(PasswordEntry(2, "Wi-Fi"), "secret-2"),
        )
        val samplePlan = PasswordPlan(services.passwords, sampleRows).apply {
            conflicts[0] = "Mail"
            conflicts[1] = "Router"
        }
        val sampleFiles = listOf(
            DriveBackup(DriveFile("f1", "papervault-2027-01-02.ppdfcloud", 1_200_000L), Instant.parse("2027-01-02T09:10:00Z"), "This phone", true),
            DriveBackup(DriveFile("f2", "papervault-2026-12-28.ppdfcloud", 1_100_000L), Instant.parse("2026-12-28T18:00:00Z"), "This phone", true),
            DriveBackup(DriveFile("f3", "papervault-2026-12-20.ppdfcloud", 900_000L), Instant.parse("2026-12-20T12:30:00Z"), "Other phone (old app)", false),
        )
        when (id) {
            "D07" -> {
                state.passwordPlan = samplePlan
                state.choices[1] = "Router (2)"
                state.show(Screen.Passwords)
            }
            "D08" -> {
                state.passwordPlan = samplePlan
                state.renameIndex = 0
                state.choices[0] = "Bank statement (2)"
                state.show(Screen.Rename)
            }
            "D13" -> {
                state.account = "name@example.com"
                state.files = sampleFiles
                state.choosing = true
                state.removing = setOf(sampleFiles.first())
                state.show(Screen.Drive)
            }
            "D14" -> {
                state.account = "name@example.com"
                state.includeOwn = true
                state.includeDrawn = true
                state.show(Screen.Signatures)
            }
            "D15" -> {
                state.account = "name@example.com"
                state.workTitle = "Backing up"
                state.show(Screen.Working)
            }
            "D16" -> {
                state.account = "name@example.com"
                state.cloud = BackupParts(
                    documents = byteArrayOf(1),
                    passwords = byteArrayOf(2),
                    signature = byteArrayOf(3),
                    certificate = byteArrayOf(4),
                    drawn = byteArrayOf(5),
                )
                state.parts = setOf("Documents and settings", "Passwords", "Digital signature")
                state.show(Screen.Parts)
            }
            "D17" -> {
                state.account = "name@example.com"
                state.summary = listOf(
                    "Passwords" to "12 restored",
                    "Documents" to "42 added",
                    "Digital signature" to "Could not be restored",
                )
                state.show(Screen.Summary)
            }
            "D18" -> {
                state.account = "name@example.com"
                state.files = sampleFiles.take(2) + listOf(sampleFiles[2])
                state.removing = setOf(sampleFiles[0], sampleFiles[2])
                state.show(Screen.Delete)
            }
            "D19" -> {
                state.account = "name@example.com"
                state.show(Screen.Offline)
            }
            "D22" -> {
                state.account = "name@example.com"
                state.selected = sampleFiles.first()
                state.show(Screen.DrivePhrase)
            }
            "D23" -> {
                state.account = "name@example.com"
                state.show(Screen.Disconnect)
            }
            "A03" -> {
                state.show(Screen.Welcome)
            }
        }
    }
}

