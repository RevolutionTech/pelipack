package com.revolutiontech.pelipack.feature.editor

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.maxLengthTrim
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.outlined.DateRange
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.revolutiontech.pelipack.core.designsystem.component.ConfirmDialog
import com.revolutiontech.pelipack.core.designsystem.component.ReorderState
import com.revolutiontech.pelipack.core.designsystem.component.ReorderableRow
import com.revolutiontech.pelipack.core.designsystem.component.rememberReorderState
import com.revolutiontech.pelipack.core.model.ContentLimits
import com.revolutiontech.pelipack.core.model.ItemType
import com.revolutiontech.pelipack.core.model.QuantityRule
import com.revolutiontech.pelipack.core.model.TripDates
import com.revolutiontech.pelipack.core.ui.LocalSnackbarHostState
import com.revolutiontech.pelipack.core.ui.TripDatesPickerDialog
import com.revolutiontech.pelipack.core.ui.tripDatesLabel

@Composable
internal fun EditorRoute(
    onBack: () -> Unit,
    onOpenList: (Long) -> Unit,
    onOpenTemplate: (Long) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: EditorViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val currentOnBack by rememberUpdatedState(onBack)
    val currentOnOpenList by rememberUpdatedState(onOpenList)
    val currentOnOpenTemplate by rememberUpdatedState(onOpenTemplate)

    LaunchedEffect(viewModel) {
        viewModel.eventFlow.collect { event ->
            when (event) {
                EditorEvent.NavigateBack -> currentOnBack()
                is EditorEvent.OpenList -> currentOnOpenList(event.id)
                is EditorEvent.OpenTemplate -> currentOnOpenTemplate(event.id)
            }
        }
    }
    LaunchedEffect(uiState.isMissing) {
        if (uiState.isMissing) currentOnBack()
    }
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { viewModel.onStop() }

    val actions = remember(viewModel, onBack) {
        EditorActions(
            onBack = onBack,
            onTitleChange = viewModel::onTitleChange,
            onTitleImeAction = viewModel::onTitleImeAction,
            onItemTextChange = viewModel::onItemTextChange,
            onItemFocusChange = viewModel::onItemFocusChange,
            onBackspaceInEmptyItem = viewModel::onBackspaceInEmptyItem,
            onCheckedChange = viewModel::onCheckedChange,
            onDeleteItem = viewModel::onDeleteItem,
            onAddItem = viewModel::onAddItem,
            onAddTodo = viewModel::onAddTodo,
            onItemTypeChange = viewModel::onItemTypeChange,
            onToggleCheckedSection = viewModel::onToggleCheckedSection,
            onDragMove = viewModel::onDragMove,
            onDragStop = viewModel::onDragStop,
            onMoveItem = viewModel::onMoveItem,
            onConsumeFocusRequest = viewModel::onConsumeFocusRequest,
            onUndo = viewModel::onUndo,
            onRedo = viewModel::onRedo,
            onUncheckAll = viewModel::onUncheckAll,
            onSaveAsTemplate = viewModel::onSaveAsTemplate,
            onDuplicate = viewModel::onDuplicate,
            onArchive = viewModel::onArchive,
            onUnarchive = viewModel::onUnarchive,
            onDelete = viewModel::onDelete,
            onQuantityChange = viewModel::onQuantityChange,
            onTripDatesChange = viewModel::onTripDatesChange,
        )
    }
    EditorScreen(uiState = uiState, actions = actions, modifier = modifier)
}

@Composable
fun EditorScreen(uiState: EditorUiState, actions: EditorActions, modifier: Modifier = Modifier) {
    var showDeleteDialog by rememberSaveable { mutableStateOf(false) }
    var showDatesPicker by rememberSaveable { mutableStateOf(false) }
    Scaffold(
        modifier = modifier,
        topBar = {
            EditorTopBar(
                uiState = uiState,
                actions = actions,
                onRequestDelete = { showDeleteDialog = true },
                onEditTripDates = { showDatesPicker = true },
            )
        },
        snackbarHost = { SnackbarHost(LocalSnackbarHostState.current) },
    ) { padding ->
        if (uiState.isLoading) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        } else {
            EditorContent(
                uiState = uiState,
                actions = actions,
                contentPadding = padding,
                onEditTripDates = { showDatesPicker = true },
            )
        }
    }
    if (showDatesPicker) {
        TripDatesPickerDialog(
            initial = uiState.tripDates,
            onConfirm = {
                showDatesPicker = false
                actions.onTripDatesChange(it)
            },
            onDismiss = { showDatesPicker = false },
        )
    }
    if (showDeleteDialog) {
        ConfirmDialog(
            title = stringResource(
                if (uiState.isTemplate) R.string.editor_delete_template_title else R.string.editor_delete_list_title,
            ),
            text = stringResource(
                if (uiState.isTemplate) R.string.editor_delete_template_text else R.string.editor_delete_list_text,
            ),
            confirmLabel = stringResource(R.string.editor_delete),
            dismissLabel = stringResource(R.string.editor_cancel),
            onConfirm = {
                showDeleteDialog = false
                actions.onDelete()
            },
            onDismiss = { showDeleteDialog = false },
        )
    }
}

@Composable
private fun EditorContent(
    uiState: EditorUiState,
    actions: EditorActions,
    contentPadding: PaddingValues,
    onEditTripDates: () -> Unit,
) {
    val listState = rememberLazyListState()
    var quantityItemId by rememberSaveable { mutableStateOf<Long?>(null) }
    QuantitySheetHost(
        uiState = uiState,
        itemId = quantityItemId,
        onQuantityChange = actions.onQuantityChange,
        onDismiss = { quantityItemId = null },
    )
    val reorderState = rememberReorderState(listState, actions.onDragMove)
    val readOnly = uiState.isReadOnly
    val showCheckbox = !uiState.isTemplate

    // Bring a field that is about to be focused into view (it may not be composed yet).
    LaunchedEffect(uiState.focusRequest?.token) {
        val target = uiState.focusRequest?.target as? FieldTarget.Item ?: return@LaunchedEffect
        val key: Any = target.id
        if (listState.layoutInfo.visibleItemsInfo.none { it.key == key }) {
            lazyIndexOf(uiState, target.id)?.let { listState.animateScrollToItem(it) }
        }
    }

    val rowActions = RowActions(
        actions = actions,
        showCheckbox = showCheckbox,
        readOnly = readOnly,
        onQuantityClick = { quantityItemId = it },
    )
    LazyColumn(
        state = listState,
        contentPadding = PaddingValues(bottom = 96.dp),
        modifier = Modifier
            .fillMaxSize()
            .padding(contentPadding)
            .consumeWindowInsets(contentPadding)
            .imePadding(),
    ) {
        if (uiState.isArchived) {
            item(key = "archived_banner") { ArchivedBanner(onUnarchive = actions.onUnarchive) }
        }
        item(key = "title") {
            TitleField(
                title = uiState.title,
                isTemplate = uiState.isTemplate,
                readOnly = readOnly,
                focusRequest = uiState.focusRequest,
                onTitleChange = actions.onTitleChange,
                onImeAction = actions.onTitleImeAction,
                onConsumeFocusRequest = actions.onConsumeFocusRequest,
            )
        }
        val tripDates = uiState.tripDates
        if (!uiState.isTemplate && tripDates != null) {
            item(key = "trip_dates") {
                TripDatesLine(tripDates = tripDates, onClick = if (readOnly) null else onEditTripDates)
            }
        }
        if (uiState.hasTodos) {
            item(key = "todo_heading") { SectionHeading(R.string.editor_todo_heading) }
            uncheckedSection(uiState.todoItems, uiState, reorderState, rowActions)
            if (!readOnly) {
                item(key = "add_todo") { AddItemRow(label = R.string.editor_add_todo, onClick = actions.onAddTodo) }
            }
            item(key = "pack_heading") { SectionHeading(R.string.editor_pack_heading) }
        }
        uncheckedSection(uiState.uncheckedItems, uiState, reorderState, rowActions)
        if (!readOnly) {
            item(key = "add_item") { AddItemRow(label = R.string.editor_add_item, onClick = actions.onAddItem) }
        }
        if (uiState.checkedItems.isNotEmpty()) {
            item(key = "checked_header") {
                CheckedHeader(
                    count = uiState.checkedItems.size,
                    expanded = uiState.checkedSectionExpanded,
                    onToggle = actions.onToggleCheckedSection,
                )
            }
            if (uiState.checkedSectionExpanded) {
                items(uiState.checkedItems, key = { it.id }) { item ->
                    EditorRow(
                        item = item,
                        uiState = uiState,
                        rowActions = rowActions,
                        modifier = Modifier.animateItem(),
                    )
                }
            }
        }
    }
}

/** What every row needs besides its item; built once per composition of the list. */
private class RowActions(
    val actions: EditorActions,
    val showCheckbox: Boolean,
    val readOnly: Boolean,
    val onQuantityClick: (Long) -> Unit,
)

/** One section's unchecked rows. Drag and the move actions stay inside the section (TD-6). */
private fun LazyListScope.uncheckedSection(
    section: List<EditorItem>,
    uiState: EditorUiState,
    reorderState: ReorderState,
    rowActions: RowActions,
) {
    val readOnly = rowActions.readOnly
    items(section, key = { it.id }) { item ->
        val index = section.indexOf(item)
        ReorderableRow(state = reorderState, key = item.id, enabled = !readOnly) { isDragging ->
            EditorRow(
                item = item,
                uiState = uiState,
                rowActions = rowActions,
                dragHandleModifier = if (readOnly) null else Modifier.dragHandle(rowActions.actions.onDragStop),
                isDragging = isDragging,
                moveActions = if (readOnly) {
                    null
                } else {
                    MoveActions(
                        canMoveUp = index > 0,
                        canMoveDown = index < section.lastIndex,
                        onMove = { rowActions.actions.onMoveItem(item.id, it) },
                    )
                },
            )
        }
    }
}

@Composable
private fun EditorRow(
    item: EditorItem,
    uiState: EditorUiState,
    rowActions: RowActions,
    modifier: Modifier = Modifier,
    dragHandleModifier: Modifier? = null,
    isDragging: Boolean = false,
    moveActions: MoveActions? = null,
) {
    val actions = rowActions.actions
    val otherType = if (item.type == ItemType.TODO) ItemType.PACK else ItemType.TODO
    ChecklistRow(
        item = item,
        showCheckbox = rowActions.showCheckbox,
        readOnly = rowActions.readOnly,
        isFocused = uiState.focusedItemId == item.id,
        focusRequest = uiState.focusRequest,
        onTextChange = { actions.onItemTextChange(item.id, it) },
        onCheckedChange = { actions.onCheckedChange(item.id, it) },
        onFocusChange = { actions.onItemFocusChange(item.id, it) },
        onBackspaceWhenEmpty = { actions.onBackspaceInEmptyItem(item.id) },
        onDelete = { actions.onDeleteItem(item.id) },
        onConsumeFocusRequest = actions.onConsumeFocusRequest,
        modifier = modifier,
        onQuantityClick = { rowActions.onQuantityClick(item.id) },
        onQuantityChange = { actions.onQuantityChange(item.id, it) },
        onTypeChange = { actions.onItemTypeChange(item.id, otherType) },
        dragHandleModifier = dragHandleModifier,
        isDragging = isDragging,
        moveActions = moveActions,
    )
}

/** The archived banner, the title and the trip dates line come before the first item. */
private fun rowsAboveItems(uiState: EditorUiState): Int =
    listOf(uiState.isArchived, true, !uiState.isTemplate && uiState.tripDates != null).count { it }

/** The LazyColumn index of [itemId], following the rows EditorContent emits; null if not shown. */
private fun lazyIndexOf(uiState: EditorUiState, itemId: Long): Int? {
    val addRow = if (uiState.isReadOnly) 0 else 1
    // Each section: the rows before it, then its items. Mirrors EditorContent's order.
    val sections = buildList {
        var base = rowsAboveItems(uiState)
        if (uiState.hasTodos) {
            add(base + 1 to uiState.todoItems) // after the To do heading
            base += 1 + uiState.todoItems.size + addRow + 1 // Add to-do, Pack heading
        }
        add(base to uiState.uncheckedItems)
        base += uiState.uncheckedItems.size + addRow + 1 // Add item, checked header
        if (uiState.checkedSectionExpanded) add(base to uiState.checkedItems)
    }
    return sections.firstNotNullOfOrNull { (start, items) ->
        items.indexOfFirst { it.id == itemId }.takeIf { it >= 0 }?.let { start + it }
    }
}

/** Shows the quantity sheet for [itemId], if it is still there and the checklist is editable. */
@Composable
private fun QuantitySheetHost(
    uiState: EditorUiState,
    itemId: Long?,
    onQuantityChange: (Long, QuantityRule?) -> Unit,
    onDismiss: () -> Unit,
) {
    val item = uiState.allItems.firstOrNull { it.id == itemId }
    if (item == null || uiState.isReadOnly || item.type == ItemType.TODO) return
    QuantitySheet(
        itemText = item.text,
        initial = item.quantity,
        allowPerDay = uiState.isTemplate,
        onApply = { onQuantityChange(item.id, it) },
        onDismiss = onDismiss,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EditorTopBar(
    uiState: EditorUiState,
    actions: EditorActions,
    onRequestDelete: () -> Unit,
    onEditTripDates: () -> Unit,
) {
    var menuExpanded by remember { mutableStateOf(false) }
    TopAppBar(
        title = {},
        navigationIcon = {
            IconButton(onClick = actions.onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.editor_back))
            }
        },
        actions = {
            if (!uiState.isReadOnly && !uiState.isLoading) {
                IconButton(onClick = actions.onUndo, enabled = uiState.canUndo) {
                    Icon(Icons.AutoMirrored.Filled.Undo, contentDescription = stringResource(R.string.editor_undo))
                }
                IconButton(onClick = actions.onRedo, enabled = uiState.canRedo) {
                    Icon(Icons.AutoMirrored.Filled.Redo, contentDescription = stringResource(R.string.editor_redo))
                }
            }
            Box {
                IconButton(onClick = { menuExpanded = true }, enabled = !uiState.isLoading) {
                    Icon(Icons.Filled.MoreVert, contentDescription = stringResource(R.string.editor_more))
                }
                DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                    val close = { action: () -> Unit ->
                        {
                            menuExpanded = false
                            action()
                        }
                    }
                    when {
                        uiState.isTemplate -> {
                            MenuItem(R.string.editor_add_todo, close(actions.onAddTodo))
                            MenuItem(R.string.editor_duplicate, close(actions.onDuplicate))
                        }

                        uiState.isArchived -> {
                            MenuItem(R.string.editor_unarchive, close(actions.onUnarchive))
                            MenuItem(R.string.editor_duplicate_as_new, close(actions.onDuplicate))
                        }

                        else -> {
                            MenuItem(R.string.editor_add_todo, close(actions.onAddTodo))
                            MenuItem(
                                R.string.editor_uncheck_all,
                                close(actions.onUncheckAll),
                                enabled = uiState.checkedItems.isNotEmpty(),
                            )
                            MenuItem(
                                if (uiState.tripDates ==
                                    null
                                ) {
                                    R.string.editor_add_trip_dates
                                } else {
                                    R.string.editor_change_trip_dates
                                },
                                close(onEditTripDates),
                            )
                            MenuItem(R.string.editor_save_as_template, close(actions.onSaveAsTemplate))
                            MenuItem(R.string.editor_duplicate, close(actions.onDuplicate))
                            MenuItem(R.string.editor_archive, close(actions.onArchive))
                        }
                    }
                    MenuItem(R.string.editor_delete, close(onRequestDelete))
                }
            }
        },
    )
}

@Composable
private fun MenuItem(label: Int, onClick: () -> Unit, enabled: Boolean = true) {
    DropdownMenuItem(text = { Text(stringResource(label)) }, onClick = onClick, enabled = enabled)
}

@Composable
private fun TitleField(
    title: String,
    isTemplate: Boolean,
    readOnly: Boolean,
    focusRequest: FocusRequest?,
    onTitleChange: (String) -> Unit,
    onImeAction: () -> Unit,
    onConsumeFocusRequest: (Long) -> Unit,
) {
    val state = rememberTextFieldState(title)
    val focusRequester = remember { FocusRequester() }
    val currentTitle by rememberUpdatedState(title)
    val currentOnTitleChange by rememberUpdatedState(onTitleChange)
    val currentOnConsumeFocusRequest by rememberUpdatedState(onConsumeFocusRequest)
    LaunchedEffect(title) {
        if (state.text.toString() != title) state.setTextAndPlaceCursorAtEnd(title)
    }
    LaunchedEffect(state) {
        snapshotFlow { state.text.toString() }.collect { if (it != currentTitle) currentOnTitleChange(it) }
    }
    LaunchedEffect(focusRequest?.token) {
        val request = focusRequest ?: return@LaunchedEffect
        if (request.target != FieldTarget.Title) return@LaunchedEffect
        withFrameNanos { }
        state.edit { selection = TextRange(length) }
        focusRequester.requestFocus()
        currentOnConsumeFocusRequest(request.token)
    }
    val hint = stringResource(if (isTemplate) R.string.editor_template_name_hint else R.string.editor_title_hint)
    BasicTextField(
        state = state,
        readOnly = readOnly,
        lineLimits = TextFieldLineLimits.SingleLine,
        inputTransformation = InputTransformation.maxLengthTrim(ContentLimits.MAX_NAME_LENGTH),
        textStyle = MaterialTheme.typography.headlineSmall.copy(color = MaterialTheme.colorScheme.onSurface),
        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
        keyboardOptions = KeyboardOptions(
            capitalization = KeyboardCapitalization.Sentences,
            imeAction = ImeAction.Next,
        ),
        onKeyboardAction = { onImeAction() },
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .focusRequester(focusRequester)
            .semantics { heading() },
        decorator = { inner ->
            Box {
                if (state.text.isEmpty()) {
                    Text(
                        text = hint,
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                inner()
            }
        },
    )
}

/** The list's trip dates under its title (product spec Q-9, Q-9a). Read-only when archived. */
@Composable
private fun TripDatesLine(tripDates: TripDates, onClick: (() -> Unit)?) {
    val clickModifier = onClick?.let {
        Modifier.clickable(onClickLabel = stringResource(R.string.editor_change_trip_dates), onClick = it)
    } ?: Modifier
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .then(clickModifier)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(
            imageVector = Icons.Outlined.DateRange,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = tripDatesLabel(tripDates),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun SectionHeading(label: Int) {
    Text(
        text = stringResource(label),
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.tertiary,
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 4.dp)
            .semantics { heading() },
    )
}

@Composable
private fun AddItemRow(label: Int, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(start = 48.dp, end = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Box(Modifier.size(48.dp), contentAlignment = Alignment.Center) {
            Icon(Icons.Filled.Add, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Text(
            text = stringResource(label),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun CheckedHeader(count: Int, expanded: Boolean, onToggle: () -> Unit) {
    Column {
        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clickable(
                    role = Role.Button,
                    onClickLabel = stringResource(
                        if (expanded) R.string.editor_hide_checked else R.string.editor_show_checked,
                    ),
                    onClick = onToggle,
                )
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Icon(
                imageVector = if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = pluralStringResource(R.plurals.editor_checked_items, count, count),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun ArchivedBanner(onUnarchive: () -> Unit) {
    Surface(
        color = MaterialTheme.colorScheme.secondaryContainer,
        modifier = Modifier.fillMaxWidth().padding(16.dp),
        shape = MaterialTheme.shapes.medium,
    ) {
        Row(
            modifier = Modifier.padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(Icons.Outlined.Inventory2, contentDescription = null)
            Text(
                text = stringResource(R.string.editor_archived_banner),
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.weight(1f),
            )
            TextButton(onClick = onUnarchive) { Text(stringResource(R.string.editor_unarchive)) }
        }
    }
}
