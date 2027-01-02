package com.worloncode.papervault

import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.worloncode.papervault.core.design.Capsule
import com.worloncode.papervault.core.design.Fluid
import com.worloncode.papervault.core.design.GlassSurface
import com.worloncode.papervault.core.design.PrimaryButton
import com.worloncode.papervault.core.design.Vault
import com.worloncode.papervault.core.design.pressable
import com.worloncode.papervault.core.model.AppServices
import com.worloncode.papervault.core.model.StartScreen
import com.worloncode.papervault.core.ui.MessageHost
import com.worloncode.papervault.core.ui.saveTargetGraph
import com.worloncode.papervault.core.ui.Navigator
import com.worloncode.papervault.core.ui.Page
import com.worloncode.papervault.core.ui.Route
import com.worloncode.papervault.core.ui.VaultRow
import com.worloncode.papervault.feature.backup.backupGraph
import com.worloncode.papervault.feature.extras.extrasGraph
import com.worloncode.papervault.feature.files.filesGraph
import com.worloncode.papervault.feature.library.libraryGraph
import com.worloncode.papervault.feature.lock.LockModule
import com.worloncode.papervault.feature.lock.lockGraph
import com.worloncode.papervault.feature.office.officeGraph
import com.worloncode.papervault.feature.passwords.passwordsGraph
import com.worloncode.papervault.feature.reader.readerGraph
import com.worloncode.papervault.feature.scan.scanGraph
import com.worloncode.papervault.feature.settings.settingsGraph
import com.worloncode.papervault.feature.tools.toolsGraph

private val tabs = listOf(
    Route.Home to R.string.tab_home,
    Route.Library to R.string.tab_library,
    Route.Passwords to R.string.tab_passwords,
    Route.Settings to R.string.tab_settings,
)

@Composable
fun AppNavigation(services: AppServices, asked: String?, onAsked: () -> Unit) {
    val controller = rememberNavController()
    val navigator = remember(controller) { Navigator(controller) }
    val current by controller.currentBackStackEntryAsState()
    val route = current?.destination?.route?.substringBefore('?')
    val start = remember {
        when (services.settings.settings.value.startScreen) {
            StartScreen.Home -> Route.Home
            StartScreen.Library -> Route.Library
            StartScreen.OnPhone -> Route.OnPhone
        }
    }
    LaunchedEffect(asked) {
        if (asked != null) {
            navigator.go(asked)
            onAsked()
        }
    }
    val activity = LocalActivity.current
    var leaving by rememberSaveable { mutableStateOf(false) }
    // Back with nothing underneath asks before leaving (A10). Before the NavHost, so that a
    // screen's own Back handling comes first.
    BackHandler(enabled = current != null && controller.previousBackStackEntry == null) { leaving = true }
    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            NavHost(
                controller,
                startDestination = start,
                // On a tab the bar below has taken the navigation bar's space, so pages must not add it again.
                modifier = Modifier.fillMaxWidth().weight(1f)
                    .then(if (tabs.any { it.first == route }) Modifier.consumeWindowInsets(WindowInsets.navigationBars) else Modifier),
                enterTransition = { slideInHorizontally(Fluid.push()) { it } + fadeIn(Fluid.fade()) },
                exitTransition = { fadeOut(Fluid.fade()) },
                popEnterTransition = { fadeIn(Fluid.fade()) },
                popExitTransition = { slideOutHorizontally(Fluid.pop()) { it } + fadeOut(Fluid.fade()) },
            ) {
                composable(Route.Home) { Home(navigator) }
                saveTargetGraph(navigator, services)
                lockGraph(navigator, services)
                settingsGraph(navigator, services)
                passwordsGraph(navigator, services)
                libraryGraph(navigator, services)
                filesGraph(navigator, services)
                readerGraph(navigator, services)
                toolsGraph(navigator, services)
                scanGraph(navigator, services)
                officeGraph(navigator, services)
                backupGraph(navigator, services)
                extrasGraph(navigator, services)
            }
            if (tabs.any { it.first == route }) BottomBar(route, navigator)
        }
        MessageHost(Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 72.dp))
        LockModule.FirstStart(navigator, asked != null)
        if (leaving) {
            LockModule.LeaveDialog(onStay = { leaving = false }) {
                leaving = false
                services.lock.lockNow()
                activity?.moveTaskToBack(true)
            }
        }
    }
}

@Composable
private fun BottomBar(route: String?, navigator: Navigator) {
    GlassSurface(Capsule, Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 16.dp, vertical = 8.dp)) {
        Row(Modifier.fillMaxWidth().padding(6.dp), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
            tabs.forEach { (to, name) ->
                val selected = to == route
                Text(
                    stringResource(name),
                    Modifier.pressable { navigator.go(to) }.padding(horizontal = 12.dp, vertical = 12.dp),
                    style = Vault.type.label,
                    color = if (selected) Vault.colors.accent else Vault.colors.ink,
                )
            }
        }
    }
}

/** A plain Home until track 06 draws screen B01 (it takes this route over in its own graph). */
@Composable
private fun Home(navigator: Navigator) {
    Page(stringResource(R.string.app_name)) {
        listOf(
            Route.Files to "Files", Route.Reader to "Reader", Route.Tools to "PDF tools", Route.Scan to "Scan",
            Route.Office to "Word, Excel, PowerPoint", Route.Extras to "Notes and more", Route.Backup to "Backup and restore",
        ).forEach { (route, name) -> VaultRow(name) { navigator.go(route) } }
        PrimaryButton("Welcome") { navigator.go(Route.Welcome) }
        Text(stringResource(R.string.contact), style = Vault.type.caption, color = Vault.colors.inkSoft)
    }
}
