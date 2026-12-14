package com.revolutiontech.pelipack.feature.templates

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DragIndicator
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.revolutiontech.pelipack.core.designsystem.component.EmptyState
import com.revolutiontech.pelipack.core.designsystem.component.ReorderableRow
import com.revolutiontech.pelipack.core.designsystem.component.rememberReorderState
import com.revolutiontech.pelipack.core.ui.LocalSnackbarHostState

@Composable
internal fun TemplatesRoute(
    onOpenTemplate: (id: Long, isNew: Boolean) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: TemplatesViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val currentOnOpenTemplate by rememberUpdatedState(onOpenTemplate)
    LaunchedEffect(viewModel) {
        viewModel.eventFlow.collect { event ->
            if (event is TemplatesEvent.OpenTemplate) currentOnOpenTemplate(event.id, event.isNew)
        }
    }
    TemplatesScreen(
        uiState = uiState,
        onOpenTemplate = { onOpenTemplate(it, false) },
        onCreateTemplate = viewModel::onCreateTemplate,
        onDragMove = viewModel::onDragMove,
        onDragStop = viewModel::onDragStop,
        onMove = viewModel::onMove,
        modifier = modifier,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TemplatesScreen(
    uiState: TemplatesUiState,
    onOpenTemplate: (Long) -> Unit,
    onCreateTemplate: () -> Unit,
    onDragMove: (Any, Any) -> Unit,
    onDragStop: () -> Unit,
    onMove: (Long, TemplateMove) -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier,
        topBar = { TopAppBar(title = { Text(stringResource(R.string.templates_title)) }) },
        floatingActionButton = {
            if (uiState.templates.isNotEmpty()) {
                val label = stringResource(R.string.templates_new)
                ExtendedFloatingActionButton(
                    onClick = onCreateTemplate,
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
            uiState.isLoading -> Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }

            uiState.templates.isEmpty() -> EmptyState(
                icon = Icons.Outlined.ContentCopy,
                title = stringResource(R.string.templates_empty_title),
                body = stringResource(R.string.templates_empty_body),
                action = { Button(onClick = onCreateTemplate) { Text(stringResource(R.string.templates_create)) } },
                modifier = Modifier.padding(padding),
            )

            else -> TemplateList(uiState, onOpenTemplate, onDragMove, onDragStop, onMove, padding)
        }
    }
}

@Composable
private fun TemplateList(
    uiState: TemplatesUiState,
    onOpenTemplate: (Long) -> Unit,
    onDragMove: (Any, Any) -> Unit,
    onDragStop: () -> Unit,
    onMove: (Long, TemplateMove) -> Unit,
    padding: PaddingValues,
) {
    val listState = rememberLazyListState()
    val reorderState = rememberReorderState(listState, onDragMove)
    val labels = listOf(
        TemplateMove.UP to stringResource(R.string.templates_move_up),
        TemplateMove.TOP to stringResource(R.string.templates_move_to_top),
        TemplateMove.DOWN to stringResource(R.string.templates_move_down),
        TemplateMove.BOTTOM to stringResource(R.string.templates_move_to_bottom),
    )
    val untitled = stringResource(R.string.templates_untitled)
    LazyColumn(
        state = listState,
        contentPadding = PaddingValues(bottom = 96.dp),
        modifier = Modifier.fillMaxSize().padding(padding),
    ) {
        itemsIndexed(uiState.templates, key = { _, template -> template.id }) { index, template ->
            ReorderableRow(state = reorderState, key = template.id) { isDragging ->
                val isLast = index == uiState.templates.lastIndex
                val actions = labels.filter { (move, _) ->
                    when (move) {
                        TemplateMove.UP, TemplateMove.TOP -> index > 0
                        TemplateMove.DOWN, TemplateMove.BOTTOM -> !isLast
                    }
                }.map { (move, label) -> CustomAccessibilityAction(label) { onMove(template.id, move).let { true } } }
                Surface(
                    tonalElevation = if (isDragging) 4.dp else 0.dp,
                    shadowElevation = if (isDragging) 4.dp else 0.dp,
                ) {
                    ListItem(
                        supportingContent = {
                            val count = template.itemCount
                            Text(pluralStringResource(R.plurals.templates_item_count, count, count))
                        },
                        leadingContent = {
                            Box(Modifier.size(48.dp).dragHandle(onDragStop), contentAlignment = Alignment.Center) {
                                Icon(
                                    Icons.Filled.DragIndicator,
                                    contentDescription = stringResource(R.string.templates_reorder),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        },
                        modifier = Modifier
                            .clickable { onOpenTemplate(template.id) }
                            .semantics { customActions = actions },
                    ) {
                        Text(template.name.ifBlank { untitled })
                    }
                }
                if (!isLast) HorizontalDivider()
            }
        }
    }
}
