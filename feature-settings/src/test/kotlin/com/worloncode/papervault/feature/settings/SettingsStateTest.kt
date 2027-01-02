package com.worloncode.papervault.feature.settings

import com.worloncode.papervault.core.model.AppSettings
import com.worloncode.papervault.core.model.SettingsStore
import com.worloncode.papervault.core.model.StartScreen
import com.worloncode.papervault.core.model.ThemeMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

private class FakeSettingsStore(initial: AppSettings = AppSettings()) : SettingsStore {
    private val state = MutableStateFlow(initial)
    private val extras = mutableMapOf<String, String?>()

    override val settings: StateFlow<AppSettings> = state

    override suspend fun update(change: (AppSettings) -> AppSettings) {
        state.value = change(state.value)
    }

    override fun getString(key: String): String? = extras[key]

    override fun putString(key: String, value: String?) {
        if (value == null) extras.remove(key) else extras[key] = value
    }
}

class SettingsStateTest {
    @Test
    fun updatesThemeAccentFontAndStartScreen() = runBlocking {
        val store = FakeSettingsStore()
        val controller = SettingsController(store, this)

        controller.setThemeMode(ThemeMode.Dark)
        controller.setAccentColor(0xFF5E5CE6L)
        controller.setFontSizeAdjustment(-2)
        controller.setStartScreen(StartScreen.Library)
        controller.setAutoCheckUpdates(false)
        kotlinx.coroutines.yield()

        val updated = store.settings.value
        assertEquals(ThemeMode.Dark, updated.themeMode)
        assertEquals(0xFF5E5CE6L, updated.accentColor)
        assertEquals(-2, updated.fontSizeAdjustment)
        assertEquals(StartScreen.Library, updated.startScreen)
        assertEquals(false, updated.autoCheckUpdates)
    }

    @Test
    fun clampsFontSizeAdjustmentToSupportedRange() = runBlocking {
        val store = FakeSettingsStore()
        val controller = SettingsController(store, this)

        controller.setFontSizeAdjustment(-20)
        kotlinx.coroutines.yield()
        assertEquals(SettingsController.MIN_FONT_ADJUST, store.settings.value.fontSizeAdjustment)

        controller.setFontSizeAdjustment(12)
        kotlinx.coroutines.yield()
        assertEquals(SettingsController.MAX_FONT_ADJUST, store.settings.value.fontSizeAdjustment)
    }

    @Test
    fun parsesAndFormatsHexColors() {
        assertEquals(0xFF0A84FFL, parseHexColor("#0A84FF"))
        assertEquals(0xFF0A84FFL, parseHexColor("0a84ff"))
        assertNull(parseHexColor("#00112233"))
        assertNull(parseHexColor("-12345"))
        assertNull(parseHexColor("+12345"))
        assertNull(parseHexColor("#12345"))
        assertNull(parseHexColor("zzzzzz"))
        assertEquals("#0A84FF", formatHexColor(0xFF0A84FFL))
    }

    @Test
    fun formatsStartScreenLabels() {
        assertEquals("Home", startScreenLabel(StartScreen.Home))
        assertEquals("My Library", startScreenLabel(StartScreen.Library))
        assertEquals("On Phone", startScreenLabel(StartScreen.OnPhone))
    }
}

