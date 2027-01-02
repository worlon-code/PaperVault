package com.worloncode.papervault.feature.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.worloncode.papervault.core.design.*
import com.worloncode.papervault.core.model.AppSettings
import com.worloncode.papervault.core.model.StartScreen
import com.worloncode.papervault.core.model.ThemeMode
import com.worloncode.papervault.core.ui.Warning
import com.worloncode.papervault.core.ui.MessageState
import com.worloncode.papervault.core.ui.Warning
import com.worloncode.papervault.core.ui.Page
import kotlin.math.roundToInt

@Composable
internal fun SettingsRow(
    title: String,
    detail: String? = null,
    icon: Int,
    trailing: String? = "›",
    onClick: () -> Unit,
) {
    GlassSurface(
        Panel,
        Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp)
            .pressable(onClick = onClick)
            .semantics { role = Role.Button },
    ) {
        Row(
            Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                Modifier
                    .size(40.dp)
                    .background(Vault.colors.glass, RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(painterResource(icon), null, Modifier.size(20.dp), tint = Vault.colors.ink)
            }
            Column(Modifier.weight(1f)) {
                Text(title, style = Vault.type.bodyStrong, color = Vault.colors.ink)
                if (!detail.isNullOrEmpty()) {
                    Text(detail, style = Vault.type.caption, color = Vault.colors.inkSoft)
                }
            }
            if (trailing != null) {
                Text(trailing, style = Vault.type.body, color = Vault.colors.inkSoft)
            }
        }
    }
}

@Composable
private fun StatusBanner(text: String) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(Panel)
            .background(Candy.Lime.copy(alpha = 0.24f))
            .border(1.dp, Candy.Lime, Panel)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Icon(painterResource(R.drawable.settings_check), null, Modifier.size(18.dp), tint = Vault.colors.ink)
        Text(text, style = Vault.type.bodyStrong, color = Vault.colors.ink)
    }
}

@Composable
private fun SettingsDock(
    onHome: () -> Unit,
    onLibrary: () -> Unit,
    onPasswords: () -> Unit,
    onSettings: () -> Unit,
) {
    GlassSurface(Capsule, Modifier.fillMaxWidth(), fill = Vault.colors.frost) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            DockItem("Home", R.drawable.settings_home, selected = false, onClick = onHome)
            DockItem("Library", R.drawable.settings_folder, selected = false, onClick = onLibrary)
            DockItem("Passwords", R.drawable.settings_key, selected = false, onClick = onPasswords)
            DockItem("Settings", R.drawable.settings_gear, selected = true, onClick = onSettings)
        }
    }
}

@Composable
private fun RowScope.DockItem(
    label: String,
    icon: Int,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val bg = if (selected) Vault.colors.accent else Color.Transparent
    val tint = if (selected) Color.White else Vault.colors.inkSoft
    Column(
        Modifier
            .weight(1f)
            .defaultMinSize(minHeight = 48.dp)
            .clip(Capsule)
            .background(bg)
            .pressable(onClick = onClick)
            .semantics {
                role = Role.Tab
                this.selected = selected
                contentDescription = label
            }
            .padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Icon(painterResource(icon), null, Modifier.size(20.dp), tint = tint)
        Text(label, style = Vault.type.caption, color = tint)
    }
}

/** J01: Settings home screen. */
@Composable
internal fun SettingsHomeScreen(
    settings: AppSettings,
    onSearch: () -> Unit,
    onAppearance: () -> Unit,
    onStartScreen: () -> Unit,
    onSaveFilesTo: () -> Unit,
    onReadingAndFiles: () -> Unit,
    onLockAndPrivacy: () -> Unit,
    onSavedPasswords: () -> Unit,
    onSignatures: () -> Unit,
    onBackupAndRestore: () -> Unit,
    onDeveloperTools: () -> Unit,
    onAbout: () -> Unit,
    onHome: () -> Unit,
    onLibrary: () -> Unit,
    onPasswords: () -> Unit,
) {
    Box(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
        Column(
            Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp)
                .padding(bottom = 84.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                "Settings",
                Modifier.padding(top = 10.dp, bottom = 2.dp),
                style = Vault.type.headline,
                color = Vault.colors.ink,
            )
            GlassSurface(
                Panel,
                Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp)
                    .pressable(onClick = onSearch)
                    .semantics {
                        role = Role.Button
                        contentDescription = "Search settings"
                    },
            ) {
                Row(
                    Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(painterResource(R.drawable.settings_search), null, Modifier.size(18.dp), tint = Vault.colors.inkSoft)
                    Text("Search settings", style = Vault.type.body, color = Vault.colors.inkSoft)
                }
            }
            // The lock is not built yet (track 03), so nothing protects the app. Say so.
            Warning("No app lock set")
            SettingsRow("Appearance", "Theme, colour, text, glass, language", R.drawable.settings_eye, onClick = onAppearance)
            SettingsRow("Start screen", startScreenLabel(settings.startScreen), R.drawable.settings_home, onClick = onStartScreen)
            SettingsRow("Save files to", "Download/PaperVault", R.drawable.settings_folder, onClick = onSaveFilesTo)
            SettingsRow("Reading and opening files", null, R.drawable.settings_file, onClick = onReadingAndFiles)
            SettingsRow("Lock and privacy", null, R.drawable.settings_lock, onClick = onLockAndPrivacy)
            SettingsRow("Saved passwords", null, R.drawable.settings_key, onClick = onSavedPasswords)
            SettingsRow("Signatures", null, R.drawable.settings_pen, onClick = onSignatures)
            SettingsRow("Backup and restore", null, R.drawable.settings_cloud, onClick = onBackupAndRestore)
            SettingsRow("Developer tools", "Shown once unlocked", R.drawable.settings_gear, onClick = onDeveloperTools)
            SettingsRow("About", "Version 2.0 (Dev) ●", R.drawable.settings_file, onClick = onAbout)
            Spacer(Modifier.height(8.dp))
        }
        Box(Modifier.align(Alignment.BottomCenter).padding(horizontal = 16.dp, vertical = 10.dp)) {
            SettingsDock(
                onHome = onHome,
                onLibrary = onLibrary,
                onPasswords = onPasswords,
                onSettings = {},
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun AccentSwatchRow(
    selectedColor: Long,
    onSelect: (Long) -> Unit,
) {
    FlowRow(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        SettingsController.PresetAccents.forEachIndexed { index, argb ->
            val isSelected = (selectedColor and 0xFFFFFFL) == (argb and 0xFFFFFFL)
            Box(
                Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .pressable { onSelect(argb) }
                    .semantics {
                        role = Role.RadioButton
                        selected = isSelected
                        contentDescription = "Accent colour ${index + 1}"
                    },
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(Color(argb))
                        .then(
                            if (isSelected) Modifier.border(3.dp, Vault.colors.ink, CircleShape)
                            else Modifier.border(1.dp, Vault.colors.rim, CircleShape),
                        ),
                )
            }
        }
    }
}

/** J03: Appearance screen. */
@Composable
internal fun AppearanceScreen(
    settings: AppSettings,
    onBack: () -> Unit,
    onThemeMode: (ThemeMode) -> Unit,
    onAccentColor: (Long) -> Unit,
    onMoreColors: () -> Unit,
    onFontAdjust: (Int) -> Unit,
    onGlassAndMotion: () -> Unit,
    onLanguage: () -> Unit,
) {
    Page("Appearance", onBack = onBack) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Chip("System", settings.themeMode == ThemeMode.System) { onThemeMode(ThemeMode.System) }
            Chip("Light", settings.themeMode == ThemeMode.Light) { onThemeMode(ThemeMode.Light) }
            Chip("Dark", settings.themeMode == ThemeMode.Dark) { onThemeMode(ThemeMode.Dark) }
        }
        Text("Accent colour", Modifier.padding(top = 6.dp), style = Vault.type.label, color = Vault.colors.inkSoft)
        AccentSwatchRow(settings.accentColor, onAccentColor)
        SecondaryButton("More colours", onClick = onMoreColors)
        Row(Modifier.fillMaxWidth().padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Text size, Smaller to Default", Modifier.weight(1f), style = Vault.type.label, color = Vault.colors.inkSoft)
            Text("${settings.fontSizeAdjustment}", style = Vault.type.caption, color = Vault.colors.inkSoft)
        }
        Slider(
            value = settings.fontSizeAdjustment.toFloat(),
            onValueChange = { onFontAdjust(it.roundToInt()) },
            valueRange = SettingsController.MIN_FONT_ADJUST.toFloat()..SettingsController.MAX_FONT_ADJUST.toFloat(),
            steps = 6,
            modifier = Modifier.fillMaxWidth(),
        )
        GlassSurface(Panel, Modifier.fillMaxWidth()) {
            Row(
                Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    Modifier
                        .size(40.dp)
                        .background(Candy.Tomato.copy(alpha = 0.18f), RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("PDF", style = Vault.type.caption, color = Candy.Tomato)
                }
                Column(Modifier.weight(1f)) {
                    Text("Sample: Bank statement.pdf", style = Vault.type.bodyStrong, color = Vault.colors.ink)
                    Text("240 KB", style = Vault.type.caption, color = Vault.colors.inkSoft)
                }
            }
        }
        // Glass and motion (J05) is not offered until its choices can be saved.
        SettingsRow("Language", "System", R.drawable.settings_file, onClick = onLanguage)
    }
}

/** J04: Pick a colour dialog over Appearance. */
@Composable
internal fun ColorPickerScreen(
    settings: AppSettings,
    onBack: () -> Unit,
    onApply: (Long) -> Unit,
) {
    var hex by remember(settings.accentColor) { mutableStateOf(formatHexColor(settings.accentColor)) }
    val parsed = parseHexColor(hex)
    Page("Appearance", onBack = onBack) {
        Dialog(onDismissRequest = onBack) {
            GlassSurface(Panel, Modifier.fillMaxWidth(), fill = Vault.colors.frost) {
                Column(
                    Modifier.verticalScroll(rememberScrollState()).padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text("Choose colour", style = Vault.type.title, color = Vault.colors.ink)
                    AccentSwatchRow(parsed ?: settings.accentColor) { chosen ->
                        hex = formatHexColor(chosen)
                    }
                    OutlinedTextField(
                        value = hex,
                        onValueChange = { hex = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("HEX") },
                        singleLine = true,
                        isError = parsed == null,
                        shape = Panel,
                    )
                    SecondaryButton("Cancel", onClick = onBack)
                    PrimaryButton("Apply", enabled = parsed != null) {
                        parsed?.let {
                            onApply(it)
                            onBack()
                        }
                    }
                }
            }
        }
    }
}

/** J05: Glass and motion screen. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun GlassAndMotionScreen(onBack: () -> Unit) {
    var style by remember { mutableStateOf("Default") }
    var frost by remember { mutableStateOf("50%") }
    var motion by remember { mutableStateOf("Calm") }
    var haptics by remember { mutableStateOf(true) }
    Page("Glass and motion", onBack = onBack) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("Default", "Frosted", "Crystal", "Clean").forEach { option ->
                Chip(option, style == option) { style = option }
            }
        }
        OutlinedTextField(
            value = frost,
            onValueChange = { frost = it },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Frost") },
            singleLine = true,
            shape = Panel,
        )
        OutlinedTextField(
            value = motion,
            onValueChange = { motion = it },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Motion") },
            singleLine = true,
            shape = Panel,
        )
        GlassSurface(
            Panel,
            Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 48.dp)
                .pressable { haptics = !haptics }
                .semantics {
                    role = Role.Switch
                    contentDescription = "Haptics"
                },
        ) {
            Row(
                Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    Modifier
                        .size(40.dp)
                        .background(Vault.colors.glass, RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(painterResource(R.drawable.settings_star), null, Modifier.size(20.dp), tint = Vault.colors.ink)
                }
                Text("Haptics", Modifier.weight(1f), style = Vault.type.bodyStrong, color = Vault.colors.ink)
                Switch(checked = haptics, onCheckedChange = null)
            }
        }
    }
}

/** J06: Start screen picker. */
@Composable
internal fun StartScreenPickerScreen(
    settings: AppSettings,
    onBack: () -> Unit,
    onSelect: (StartScreen) -> Unit,
) {
    Page("Start screen", onBack = onBack) {
        listOf(StartScreen.Home, StartScreen.Library, StartScreen.OnPhone).forEach { screen ->
            val isSelected = settings.startScreen == screen
            val label = startScreenLabel(screen)
            GlassSurface(
                Panel,
                Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp)
                    .pressable { onSelect(screen) }
                    .semantics {
                        role = Role.RadioButton
                        selected = isSelected
                        contentDescription = label
                    },
            ) {
                Row(
                    Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    RadioButton(selected = isSelected, onClick = null)
                    Text(label, style = Vault.type.bodyStrong, color = Vault.colors.ink)
                }
            }
        }
    }
}

/** J10: About screen. */
@Composable
internal fun AboutScreen(
    settings: AppSettings,
    onBack: () -> Unit,
    onCheckUpdates: () -> Unit,
    onCheckOnStartup: (Boolean) -> Unit,
    onLicences: () -> Unit,
) {
    Page("About", onBack = onBack) {
        Box(Modifier.fillMaxWidth().padding(top = 20.dp), contentAlignment = Alignment.Center) {
            GlassSurface(Capsule, Modifier.size(92.dp), contentAlignment = Alignment.Center) {
                Icon(painterResource(R.drawable.settings_lock), null, Modifier.size(42.dp), tint = Vault.colors.ink)
            }
        }
        MessageState("PaperVault", "Version 2.0, tap 5 times for developer mode")
        SettingsRow("Check for updates", null, R.drawable.settings_undo, onClick = onCheckUpdates)
        GlassSurface(
            Panel,
            Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 48.dp)
                .pressable { onCheckOnStartup(!settings.autoCheckUpdates) }
                .semantics {
                    role = Role.Switch
                    contentDescription = "Check on startup"
                },
        ) {
            Row(
                Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    Modifier
                        .size(40.dp)
                        .background(Vault.colors.glass, RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(painterResource(R.drawable.settings_play), null, Modifier.size(20.dp), tint = Vault.colors.ink)
                }
                Text("Check on startup", Modifier.weight(1f), style = Vault.type.bodyStrong, color = Vault.colors.ink)
                Switch(checked = settings.autoCheckUpdates, onCheckedChange = null)
            }
        }
        SettingsRow("Open-source licences", null, R.drawable.settings_file, onClick = onLicences)
        Text(
            "Your data is encrypted and stays on this phone unless you share it or back it up.",
            Modifier.padding(top = 4.dp),
            style = Vault.type.caption,
            color = Vault.colors.inkSoft,
        )
    }
}

/** J11: Open-source licences screen. */
@Composable
internal fun LicencesScreen(onBack: () -> Unit) {
    Page("Licences", onBack = onBack) {
        SettingsRow("Artefact", "MIT or Apache-2.0", R.drawable.settings_file, trailing = null) {}
        SettingsRow("Plus Jakarta Sans", "OFL-1.1", R.drawable.settings_file, trailing = null) {}
        SettingsRow("AndroidLiquidGlass", "Apache-2.0", R.drawable.settings_file, trailing = null) {}
    }
}

