package com.revolutiontech.pelipack.feature.lists

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.revolutiontech.pelipack.core.designsystem.component.ConfirmDialog
import com.revolutiontech.pelipack.core.designsystem.component.EmptyState
import com.revolutiontech.pelipack.core.designsystem.component.PelipackLogo
import com.revolutiontech.pelipack.core.ui.ListSummaryCard
import com.revolutiontech.pelipack.core.ui.LocalSnackbarHostState
import com.revolutiontech.pelipack.core.ui.SelectionTopAppBar

@Composable
internal fun ListsRoute(
    onOpenList: (listId: Long, focusTitle: Boolean) -> Unit,
    onOpenTemplates: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ListsViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var showNewListSheet by rememberSaveable { mutableStateOf(false) }

    ListsScreen(
        uiState = uiState,
        onOpenList = { onOpenList(it, false) },
        onNewList = { showNewListSheet = true },
        onToggleSelection = viewModel::onToggleSelection,
        onClearSelection = viewModel::onClearSelection,
        onArchiveSelection = viewModel::onArchiveSelection,
        onDeleteSelection = viewModel::onDeleteSelection,
        modifier = modifier,
    )
    if (showNewListSheet) {
        NewListSheet(
            onDismiss = { showNewListSheet = false },
            onOpenNewList = onOpenList,
            onOpenTemplates = onOpenTemplates,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ListsScreen(
    uiState: ListsUiState,
    onOpenList: (Long) -> Unit,
    onNewList: () -> Unit,
    onToggleSelection: (Long) -> Unit,
    onClearSelection: () -> Unit,
    onArchiveSelection: () -> Unit,
    onDeleteSelection: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var confirmDelete by rememberSaveable { mutableStateOf(false) }
    BackHandler(enabled = uiState.isSelecting, onBack = onClearSelection)

    Scaffold(
        modifier = modifier,
        topBar = {
            if (uiState.isSelecting) {
                SelectionTopAppBar(selectedCount = uiState.selectedIds.size, onClearSelection = onClearSelection) {
                    IconButton(onClick = onArchiveSelection) {
                        Icon(Icons.Outlined.Archive, contentDescription = stringResource(R.string.lists_archive))
                    }
                    IconButton(onClick = { confirmDelete = true }) {
                        Icon(Icons.Outlined.Delete, contentDescription = stringResource(R.string.lists_delete))
                    }
                }
            } else {
                TopAppBar(title = { Text(stringResource(R.string.lists_title)) })
            }
        },
        floatingActionButton = {
            if (!uiState.isSelecting) {
                val label = stringResource(R.string.lists_new_list)
                ExtendedFloatingActionButton(
                    onClick = onNewList,
                    icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                    text = { Text(label) },
                    // The main action is brand navy (product spec D4), not the default pale primaryContainer.
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    // Material 3 hides the label from accessibility (clearAndSetSemantics), so name the button here.
                    modifier = Modifier.semantics { contentDescription = label },
                )
            }
        },
        snackbarHost = { SnackbarHost(LocalSnackbarHostState.current) },
    ) { padding ->
        when {
            uiState.isLoading -> {
                Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }

            uiState.lists.isEmpty() -> {
                EmptyState(
                    illustration = { PelipackLogo() },
                    title = stringResource(R.string.lists_empty_title),
                    body = stringResource(R.string.lists_empty_body),
                    modifier = Modifier.padding(padding),
                )
            }

            else -> {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 320.dp),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxSize().padding(padding),
                ) {
                    items(uiState.lists, key = { it.id }) { summary ->
                        ListSummaryCard(
                            summary = summary,
                            selected = summary.id in uiState.selectedIds,
                            onClick = {
                                if (uiState.isSelecting) onToggleSelection(summary.id) else onOpenList(summary.id)
                            },
                            onLongClick = { onToggleSelection(summary.id) },
                            modifier = Modifier.animateItem(),
                        )
                    }
                }
            }
        }
    }
    if (confirmDelete) {
        val count = uiState.selectedIds.size
        ConfirmDialog(
            title = pluralStringResource(R.plurals.lists_delete_title, count, count),
            text = stringResource(R.string.lists_delete_text),
            confirmLabel = stringResource(R.string.lists_delete),
            dismissLabel = stringResource(R.string.lists_cancel),
            onConfirm = {
                confirmDelete = false
                onDeleteSelection()
            },
            onDismiss = { confirmDelete = false },
        )
    }
}
