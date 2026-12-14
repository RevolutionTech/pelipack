package com.packinglist.feature.lists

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
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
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
    onCreate: () -> Unit,
    onOpenTemplates: () -> Unit,
    modifier: Modifier = Modifier,
) {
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
            LazyColumn(modifier = Modifier.fillMaxWidth().heightIn(max = 360.dp)) {
                items(uiState.templates, key = { it.id }) { option ->
                    TemplateOptionRow(option = option, onToggle = { onToggleTemplate(option.id) })
                }
            }
            Text(
                text =
                    if (uiState.selectedCount == 0) {
                        stringResource(R.string.lists_blank_list_summary)
                    } else {
                        pluralStringResource(
                            R.plurals.lists_items_from_templates,
                            uiState.itemCount,
                            uiState.itemCount,
                            pluralStringResource(
                                R.plurals.lists_template_count,
                                uiState.selectedCount,
                                uiState.selectedCount,
                            ),
                        )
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
