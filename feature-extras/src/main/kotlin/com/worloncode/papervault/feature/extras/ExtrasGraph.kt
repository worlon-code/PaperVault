package com.worloncode.papervault.feature.extras

import androidx.compose.ui.res.stringResource
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.worloncode.papervault.core.model.AppServices
import com.worloncode.papervault.core.ui.MessageState
import com.worloncode.papervault.core.ui.Navigator
import com.worloncode.papervault.core.ui.Page
import com.worloncode.papervault.core.ui.Route

/** Track 11 replaces the placeholder (screens I01 to I17) and adds its sub-routes here. */
@Suppress("UNUSED_PARAMETER")
fun NavGraphBuilder.extrasGraph(navigator: Navigator, services: AppServices) {
    composable(Route.Extras) {
        Page(stringResource(R.string.extras_title), onBack = navigator::back) {
            MessageState(stringResource(R.string.extras_title), "Track 11 builds this.")
        }
    }
}
