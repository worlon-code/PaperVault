package com.worloncode.papervault.feature.passwords

import androidx.compose.ui.res.stringResource
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.worloncode.papervault.core.model.AppServices
import com.worloncode.papervault.core.ui.MessageState
import com.worloncode.papervault.core.ui.Navigator
import com.worloncode.papervault.core.ui.Page
import com.worloncode.papervault.core.ui.Route

/** Track 04 replaces the placeholder (screens C01 to C18, E16, E24 to E26) and adds its sub-routes here. */
@Suppress("UNUSED_PARAMETER")
fun NavGraphBuilder.passwordsGraph(navigator: Navigator, services: AppServices) {
    composable(Route.Unlock) {
        Page(stringResource(R.string.passwords_title), onBack = { navigator.answer(null) }) {
            MessageState(stringResource(R.string.passwords_title), "Track 04 builds this.")
        }
    }
    composable(Route.Passwords) {
        Page(stringResource(R.string.passwords_title), onBack = navigator::back) {
            MessageState(stringResource(R.string.passwords_title), "Track 04 builds this.")
        }
    }
}
