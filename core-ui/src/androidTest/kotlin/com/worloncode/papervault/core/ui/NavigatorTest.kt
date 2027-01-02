package com.worloncode.papervault.core.ui

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class NavigatorTest {
    @get:Rule
    val compose = createComposeRule()

    private lateinit var controller: NavHostController
    private lateinit var navigator: Navigator
    private var got: String? = null

    private fun show(onFolder: (Navigator) -> Unit = {}) {
        compose.setContent {
            controller = rememberNavController()
            navigator = Navigator(controller)
            NavHost(controller, startDestination = "home") {
                composable("home") { }
                composable("caller") { entry ->
                    ResultEffect<String>(entry, "folder") { got = it; onFolder(navigator) }
                }
                composable(Route.PickFolder) { }
                composable("unlock?path={path}") { }
            }
        }
        compose.runOnIdle { navigator.go("caller") }
        compose.waitForIdle()
    }

    private val route get() = controller.currentDestination?.route

    @Test
    fun oneAnswerCanLeadStraightToTheNextQuestion() {
        show { it.ask(Request.UnlockFile("a.pdf"), "unlock") }
        compose.runOnIdle { navigator.ask(Request.PickFolder, "folder") }
        compose.waitForIdle()
        compose.runOnIdle { navigator.answer("Download") }
        compose.waitForIdle()
        compose.runOnIdle {
            assertEquals("Download", got)
            assertEquals("unlock?path={path}", route)
        }
    }

    @Test
    fun aPasswordReachesTheCallerWithoutBeingSaved() {
        show()
        compose.runOnIdle { navigator.ask(Request.UnlockFile("a.pdf"), "folder") }
        compose.waitForIdle()
        compose.runOnIdle {
            navigator.answer("hunter2")
            val state = controller.currentBackStackEntry!!.savedStateHandle
            assertEquals(false, state.keys().any { state.get<Any>(it) == "hunter2" })
        }
        compose.waitForIdle()
        compose.runOnIdle { assertEquals("hunter2", got) }
    }

    @Test
    fun aSecondTapOnTheLeavingScreenDoesNothing() {
        show()
        compose.runOnIdle {
            navigator.ask(Request.PickFolder, "folder")
            navigator.ask(Request.PickFolder, "folder")
        }
        compose.waitForIdle()
        compose.runOnIdle {
            navigator.answer("Download")
            navigator.answer(null)
            navigator.back()
        }
        compose.waitForIdle()
        compose.runOnIdle {
            assertEquals("Download", got)
            assertEquals("caller", route)
        }
    }
}
