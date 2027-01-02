package com.worloncode.papervault.feature.passwords

import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.worloncode.papervault.core.model.AppServices
import com.worloncode.papervault.core.ui.Navigator
import com.worloncode.papervault.core.ui.Route

/** Screens C01 to C18, E16 and E24 to E26. */
fun NavGraphBuilder.passwordsGraph(navigator: Navigator, services: AppServices) {
    composable(Route.Unlock) { entry ->
        val path = entry.arguments?.getString("path").orEmpty()
        val model = viewModel { UnlockModel(path, services.passwords as UnlockVault, services.pdf) }
        UnlockScreen(path, navigator, model)
    }
    composable(Route.Passwords) {
        ListScreen(navigator, services.passwords)
    }
    composable("$ITEM_ROUTE/{id}") { entry ->
        val id = entry.arguments?.getString("id")?.toLongOrNull() ?: 0
        DetailScreen(id, navigator, services.passwords as UnlockVault)
    }
}
