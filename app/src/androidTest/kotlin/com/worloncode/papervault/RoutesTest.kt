package com.worloncode.papervault

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class RoutesTest {
    @get:Rule val rule = createAndroidComposeRule<MainActivity>()

    /** A new install shows the first-start screen over Home; Back closes it. */
    @Before
    fun closeFirstStart() {
        if (rule.onAllNodesWithText("All your documents").fetchSemanticsNodes().isEmpty()) return
        rule.activityRule.scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        rule.waitForIdle()
    }

    private fun opens(link: String, placeholder: String) {
        rule.onNodeWithText(link).performScrollTo().performClick()
        rule.onNodeWithText(placeholder).assertIsDisplayed()
        rule.activityRule.scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        rule.waitForIdle()
    }

    @Test
    fun everyLinkOnHomeOpensItsScreen() {
        opens("Files", "Track 05 builds this.")
        opens("Reader", "Track 07 builds this.")
        opens("PDF tools", "Track 08 builds this.")
        opens("Scan", "Track 09 builds this.")
        opens("Word, Excel, PowerPoint", "Track 10 builds this.")
        opens("Notes and more", "Track 11 builds this.")
        opens("Backup and restore", "File on this phone")
    }

    @Test
    fun theBottomBarOpensEachTab() {
        // Passwords and Settings are real screens now: "No passwords yet" needs a clean install.
        for ((tab, shown) in listOf("Library" to "Track 06 builds this.", "Passwords" to "No passwords yet", "Settings" to "Appearance")) {
            rule.onAllNodesWithText(tab).onFirst().performClick()
            // The password list is read from the database first, which Compose does not wait for.
            rule.waitUntil(5_000) { rule.onAllNodesWithText(shown).fetchSemanticsNodes().isNotEmpty() }
            rule.onNodeWithText(shown).assertIsDisplayed()
        }
    }
}
