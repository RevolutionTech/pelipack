package com.revolutiontech.pelipack.feature.lists

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DateRange
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.revolutiontech.pelipack.core.model.TripDates
import com.revolutiontech.pelipack.core.ui.TripDatesPickerDialog
import com.revolutiontech.pelipack.core.ui.tripDatesLabel
import kotlinx.coroutines.launch

/** The New list sheet (product spec §4.4). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun NewListSheet(
    onDismiss: () -> Unit,
    onOpenNewList: (listId: Long, focusTitle: Boolean) -> Unit,
    onOpenTemplates: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: NewListViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val sheetState =
        rememberBottomSheetState(
            initialValue = SheetValue.Hidden,
            enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
        )
    val scope = rememberCoroutineScope()
    val nameState = rememberTextFieldState()
    val currentOnDismiss by rememberUpdatedState(onDismiss)
    val currentOnOpenNewList by rememberUpdatedState(onOpenNewList)

    LaunchedEffect(viewModel) {
        viewModel.eventFlow.collect { event ->
            if (event is NewListEvent.Created) {
                nameState.clearText()
                sheetState.hide()
                currentOnDismiss()
                currentOnOpenNewList(event.listId, event.focusTitle)
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = {
            viewModel.reset()
            onDismiss()
        },
        sheetState = sheetState,
        modifier = modifier,
    ) {
        NewListContent(
            uiState = uiState,
            nameState = nameState,
            onToggleTemplate = viewModel::onToggleTemplate,
            onTripDatesChange = viewModel::onTripDatesChange,
            onCreate = { viewModel.onCreate(nameState.text.toString()) },
            onOpenTemplates = {
                scope.launch {
                    sheetState.hide()
                    viewModel.reset()
                    onDismiss()
                    onOpenTemplates()
                }
            },
        )
    }
}

@Composable
internal fun NewListContent(
    uiState: NewListUiState,
    nameState: TextFieldState,
    onToggleTemplate: (Long) -> Unit,
    onTripDatesChange: (TripDates?) -> Unit,
    onCreate: () -> Unit,
    onOpenTemplates: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var showDatePicker by rememberSaveable { mutableStateOf(false) }
    if (showDatePicker) {
        TripDatesPickerDialog(
            initial = uiState.tripDates,
            onConfirm = {
                onTripDatesChange(it)
                showDatePicker = false
            },
            onDismiss = { showDatePicker = false },
        )
    }
    Column(
        modifier =
            modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(
            text = stringResource(R.string.lists_new_list),
            style = MaterialTheme.typography.headlineSmall,
            modifier = Modifier.semantics { heading() },
        )
        OutlinedTextField(
            state = nameState,
            label = { Text(stringResource(R.string.lists_name_label)) },
            placeholder = uiState.defaultName.takeIf { it.isNotEmpty() }?.let { { Text(it) } },
            lineLimits = TextFieldLineLimits.SingleLine,
            modifier = Modifier.fillMaxWidth(),
        )
        TripDatesRow(
            tripDates = uiState.tripDates,
            onClick = { showDatePicker = true },
            onClear = { onTripDatesChange(null) },
        )
        if (uiState.templates.isEmpty() && !uiState.isLoading) {
            Text(
                text = stringResource(R.string.lists_no_templates_hint),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            TextButton(onClick = onOpenTemplates) { Text(stringResource(R.string.lists_go_to_templates)) }
        } else {
            Text(
                text = stringResource(R.string.lists_templates_heading),
                style = MaterialTheme.typography.titleSmall,
                modifier = Modifier.semantics { heading() },
            )
            // The template list gives up height first, so the Create button stays on short screens (N-11).
            LazyColumn(modifier = Modifier.fillMaxWidth().weight(1f, fill = false).heightIn(max = 360.dp)) {
                items(uiState.templates, key = { it.id }) { option ->
                    TemplateOptionRow(option = option, onToggle = { onToggleTemplate(option.id) })
                }
            }
            Text(
                text =
                    if (uiState.selectedCount == 0) {
                        stringResource(R.string.lists_blank_list_summary)
                    } else {
                        newListSummary(uiState)
                    },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Button(onClick = onCreate, modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp)) {
            Text(stringResource(R.string.lists_create))
        }
    }
}

/** Optional trip dates (product spec Q-6). */
@Composable
private fun TripDatesRow(tripDates: TripDates?, onClick: () -> Unit, onClear: () -> Unit) {
    ListItem(
        headlineContent = {
            Text(
                if (tripDates == null) {
                    stringResource(R.string.lists_add_trip_dates)
                } else {
                    tripDatesLabel(tripDates)
                },
            )
        },
        supportingContent =
            if (tripDates == null) {
                { Text(stringResource(R.string.lists_trip_dates_hint)) }
            } else {
                null
            },
        leadingContent = { Icon(Icons.Outlined.DateRange, contentDescription = null) },
        trailingContent =
            tripDates?.let {
                {
                    IconButton(onClick = onClear) {
                        Icon(Icons.Outlined.Close, contentDescription = stringResource(R.string.lists_clear_trip_dates))
                    }
                }
            },
        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        modifier =
            Modifier
                .fillMaxWidth()
                .clickable(onClickLabel = stringResource(R.string.lists_trip_dates), onClick = onClick),
    )
}

@Composable
private fun TemplateOptionRow(option: TemplateOption, onToggle: () -> Unit) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .toggleable(value = option.isSelected, role = Role.Checkbox, onValueChange = { onToggle() }),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Checkbox(checked = option.isSelected, onCheckedChange = null)
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = option.name.ifBlank { stringResource(R.string.lists_untitled_template) },
                style = MaterialTheme.typography.bodyLarge,
            )
            Text(
                text = pluralStringResource(R.plurals.lists_item_count, option.itemCount, option.itemCount),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** "12 items and 2 to-dos from 2 templates"; either count is left out when zero (TD-10). */
@Composable
private fun newListSummary(uiState: NewListUiState): String {
    val items = pluralStringResource(R.plurals.lists_item_count, uiState.itemCount, uiState.itemCount)
    val todos = pluralStringResource(R.plurals.lists_todo_count, uiState.todoCount, uiState.todoCount)
    val counts = when {
        uiState.todoCount == 0 -> items
        uiState.itemCount == 0 -> todos
        else -> stringResource(R.string.lists_items_and_todos, items, todos)
    }
    val templates = pluralStringResource(R.plurals.lists_template_count, uiState.selectedCount, uiState.selectedCount)
    return stringResource(R.string.lists_counts_from_templates, counts, templates)
}
