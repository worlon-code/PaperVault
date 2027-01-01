package com.worloncode.papervault.feature.library

import androidx.compose.ui.res.stringResource
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.worloncode.papervault.core.model.AppServices
import com.worloncode.papervault.core.ui.MessageState
import com.worloncode.papervault.core.ui.Navigator
import com.worloncode.papervault.core.ui.Page
import com.worloncode.papervault.core.ui.Route

/** Track 06 replaces the placeholder (screens B01 to B69) and adds its sub-routes here. */
@Suppress("UNUSED_PARAMETER")
fun NavGraphBuilder.libraryGraph(navigator: Navigator, services: AppServices) {
    composable(Route.OnPhone) {
        Page(stringResource(R.string.library_title), onBack = { navigator.answer(null) }) {
            MessageState(stringResource(R.string.library_title), "Track 06 builds On Phone.")
        }
    }
    composable(Route.Library) {
        Page(stringResource(R.string.library_title), onBack = navigator::back) {
            MessageState(stringResource(R.string.library_title), "Track 06 builds this.")
        }
    }
}
