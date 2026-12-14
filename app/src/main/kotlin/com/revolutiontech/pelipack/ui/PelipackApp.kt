package com.revolutiontech.pelipack.ui

import androidx.compose.material3.Icon
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfoV2
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteItem
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffold
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffoldDefaults
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteType
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.revolutiontech.pelipack.core.ui.LocalSnackbarHostState
import com.revolutiontech.pelipack.core.ui.SnackbarController
import com.revolutiontech.pelipack.core.ui.SnackbarControllerEffect
import com.revolutiontech.pelipack.feature.archive.navigation.archiveScreen
import com.revolutiontech.pelipack.feature.editor.navigation.EditorDestination
import com.revolutiontech.pelipack.feature.editor.navigation.editorScreen
import com.revolutiontech.pelipack.feature.editor.navigation.navigateToListEditor
import com.revolutiontech.pelipack.feature.editor.navigation.navigateToTemplateEditor
import com.revolutiontech.pelipack.feature.lists.navigation.ListsDestination
import com.revolutiontech.pelipack.feature.lists.navigation.listsScreen
import com.revolutiontech.pelipack.feature.settings.navigation.settingsScreen
import com.revolutiontech.pelipack.feature.templates.navigation.templatesScreen

/**
 * The app's root: an adaptive navigation bar/rail around the NavHost, and the app-wide snackbar
 * host. Feature modules never navigate to each other directly; this is where they are wired up.
 */
@Composable
fun PelipackApp(
    snackbarController: SnackbarController,
    modifier: Modifier = Modifier,
    navController: NavHostController = rememberNavController(),
) {
    val snackbarHostState = remember { SnackbarHostState() }
    SnackbarControllerEffect(snackbarController, snackbarHostState)

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination
    val isTopLevel = TopLevelDestination.entries.any { currentDestination.isRoute(it) }
    val suiteType =
        if (isTopLevel) {
            NavigationSuiteScaffoldDefaults.navigationSuiteType(currentWindowAdaptiveInfoV2())
        } else {
            NavigationSuiteType.None
        }

    CompositionLocalProvider(LocalSnackbarHostState provides snackbarHostState) {
        NavigationSuiteScaffold(
            modifier = modifier,
            navigationSuiteType = suiteType,
            navigationItems = {
                TopLevelDestination.entries.forEach { destination ->
                    val selected = currentDestination.isRoute(destination)
                    NavigationSuiteItem(
                        selected = selected,
                        onClick = { navController.navigateToTopLevel(destination) },
                        icon = {
                            Icon(
                                imageVector = if (selected) destination.selectedIcon else destination.unselectedIcon,
                                contentDescription = null,
                            )
                        },
                        label = { Text(stringResource(destination.label)) },
                        navigationSuiteType = suiteType,
                    )
                }
            },
        ) {
            NavHost(navController = navController, startDestination = ListsDestination) {
                listsScreen(
                    onOpenList = { id, focusTitle -> navController.navigateToListEditor(id, focusTitle) },
                    onOpenTemplates = { navController.navigateToTopLevel(TopLevelDestination.TEMPLATES) },
                )
                templatesScreen(
                    onOpenTemplate = { id, isNew -> navController.navigateToTemplateEditor(id, focusTitle = isNew) },
                )
                archiveScreen(onOpenList = { id -> navController.navigateToListEditor(id) })
                settingsScreen()
                editorScreen(
                    onBack = { navController.popBackStack() },
                    onOpenList = { id ->
                        navController.navigateToListEditor(id) {
                            popUpTo<EditorDestination> { inclusive = true }
                        }
                    },
                    onOpenTemplate = { id ->
                        navController.navigateToTemplateEditor(id) {
                            popUpTo<EditorDestination> { inclusive = true }
                        }
                    },
                )
            }
        }
    }
}

private fun NavDestination?.isRoute(destination: TopLevelDestination): Boolean =
    this?.hierarchy?.any { it.hasRoute(destination.routeClass) } == true

/** Switches tabs, keeping each tab's own back stack (technical spec §5). */
private fun NavHostController.navigateToTopLevel(destination: TopLevelDestination) {
    navigate(destination.route) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}
