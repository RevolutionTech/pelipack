package com.revolutiontech.pelipack.feature.archive.navigation

import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.revolutiontech.pelipack.feature.archive.ArchiveRoute
import kotlinx.serialization.Serializable

@Serializable
data object ArchiveDestination

fun NavGraphBuilder.archiveScreen(onOpenList: (Long) -> Unit) {
    composable<ArchiveDestination> {
        ArchiveRoute(onOpenList = onOpenList)
    }
}
