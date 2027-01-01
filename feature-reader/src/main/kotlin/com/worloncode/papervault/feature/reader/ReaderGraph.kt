package com.worloncode.papervault.feature.reader

import androidx.compose.ui.res.stringResource
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.worloncode.papervault.core.model.AppServices
import com.worloncode.papervault.core.ui.MessageState
import com.worloncode.papervault.core.ui.Navigator
import com.worloncode.papervault.core.ui.Page
import com.worloncode.papervault.core.ui.Route

/** Track 07 replaces the placeholder (screens E01 to E23, B42 to B50) and adds its sub-routes here. */
@Suppress("UNUSED_PARAMETER")
fun NavGraphBuilder.readerGraph(navigator: Navigator, services: AppServices) {
    composable(Route.Reader) {
        Page(stringResource(R.string.reader_title), onBack = navigator::back) {
            MessageState(stringResource(R.string.reader_title), "Track 07 builds this.")
        }
    }
}
