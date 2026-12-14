package com.revolutiontech.pelipack.ui

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Luggage
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Luggage
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.ui.graphics.vector.ImageVector
import com.revolutiontech.pelipack.R
import com.revolutiontech.pelipack.feature.archive.navigation.ArchiveDestination
import com.revolutiontech.pelipack.feature.lists.navigation.ListsDestination
import com.revolutiontech.pelipack.feature.settings.navigation.SettingsDestination
import com.revolutiontech.pelipack.feature.templates.navigation.TemplatesDestination
import kotlin.reflect.KClass

/** The four destinations in the navigation bar or rail (product spec §3). */
enum class TopLevelDestination(
    val route: Any,
    val routeClass: KClass<*>,
    @param:StringRes val label: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
) {
    LISTS(ListsDestination, ListsDestination::class, R.string.nav_lists, Icons.Filled.Luggage, Icons.Outlined.Luggage),
    TEMPLATES(
        TemplatesDestination,
        TemplatesDestination::class,
        R.string.nav_templates,
        Icons.Filled.ContentCopy,
        Icons.Outlined.ContentCopy,
    ),
    ARCHIVE(
        ArchiveDestination,
        ArchiveDestination::class,
        R.string.nav_archive,
        Icons.Filled.Inventory2,
        Icons.Outlined.Inventory2,
    ),
    SETTINGS(
        SettingsDestination,
        SettingsDestination::class,
        R.string.nav_settings,
        Icons.Filled.Settings,
        Icons.Outlined.Settings,
    ),
}
