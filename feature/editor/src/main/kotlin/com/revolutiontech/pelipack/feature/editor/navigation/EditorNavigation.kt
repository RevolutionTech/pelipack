package com.revolutiontech.pelipack.feature.editor.navigation

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavOptionsBuilder
import androidx.navigation.compose.composable
import com.revolutiontech.pelipack.feature.editor.EditorRoute
import kotlinx.serialization.Serializable

/**
 * Opens the checklist editor for a list ([isTemplate] = false) or a template. [focusTitle] puts
 * the cursor in the title, for a newly created, untitled checklist (product spec E-14, T-3).
 */
@Serializable
data class EditorDestination(val id: Long, val isTemplate: Boolean, val focusTitle: Boolean = false)

fun NavController.navigateToListEditor(
    listId: Long,
    focusTitle: Boolean = false,
    builder: NavOptionsBuilder.() -> Unit = {},
) = navigate(EditorDestination(listId, isTemplate = false, focusTitle = focusTitle), builder)

fun NavController.navigateToTemplateEditor(
    templateId: Long,
    focusTitle: Boolean = false,
    builder: NavOptionsBuilder.() -> Unit = {},
) = navigate(EditorDestination(templateId, isTemplate = true, focusTitle = focusTitle), builder)

/**
 * The editor destination. [onOpenList] and [onOpenTemplate] open another checklist in place of
 * this one (after Duplicate).
 */
fun NavGraphBuilder.editorScreen(onBack: () -> Unit, onOpenList: (Long) -> Unit, onOpenTemplate: (Long) -> Unit) {
    composable<EditorDestination> {
        EditorRoute(onBack = onBack, onOpenList = onOpenList, onOpenTemplate = onOpenTemplate)
    }
}
