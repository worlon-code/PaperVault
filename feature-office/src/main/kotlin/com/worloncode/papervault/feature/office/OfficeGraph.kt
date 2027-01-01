package com.worloncode.papervault.feature.office

import androidx.compose.ui.res.stringResource
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.worloncode.papervault.core.model.AppServices
import com.worloncode.papervault.core.ui.MessageState
import com.worloncode.papervault.core.ui.Navigator
import com.worloncode.papervault.core.ui.Page
import com.worloncode.papervault.core.ui.Route

/** Track 10 replaces the placeholder (screens H01 to H21) and adds its sub-routes here. */
@Suppress("UNUSED_PARAMETER")
fun NavGraphBuilder.officeGraph(navigator: Navigator, services: AppServices) {
    composable(Route.Office) {
        Page(stringResource(R.string.office_title), onBack = navigator::back) {
            MessageState(stringResource(R.string.office_title), "Track 10 builds this.")
        }
    }
}
