package com.revolutiontech.pelipack.feature.templates.navigation

import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.revolutiontech.pelipack.feature.templates.TemplatesRoute
import kotlinx.serialization.Serializable

@Serializable
data object TemplatesDestination

fun NavGraphBuilder.templatesScreen(onOpenTemplate: (id: Long, isNew: Boolean) -> Unit) {
    composable<TemplatesDestination> {
        TemplatesRoute(onOpenTemplate = onOpenTemplate)
    }
}
