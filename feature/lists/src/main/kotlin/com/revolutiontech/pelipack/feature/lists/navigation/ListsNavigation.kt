package com.revolutiontech.pelipack.feature.lists.navigation

import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.revolutiontech.pelipack.feature.lists.ListsRoute
import kotlinx.serialization.Serializable

/** The Lists screen: the app's start destination. */
@Serializable
data object ListsDestination

fun NavGraphBuilder.listsScreen(onOpenList: (listId: Long, focusTitle: Boolean) -> Unit, onOpenTemplates: () -> Unit) {
    composable<ListsDestination> {
        ListsRoute(onOpenList = onOpenList, onOpenTemplates = onOpenTemplates)
    }
}
