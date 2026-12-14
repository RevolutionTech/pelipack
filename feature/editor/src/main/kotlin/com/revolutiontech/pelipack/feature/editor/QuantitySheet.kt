package com.revolutiontech.pelipack.feature.editor

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.byValue
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.revolutiontech.pelipack.core.model.QuantityLimits
import com.revolutiontech.pelipack.core.model.QuantityRule
import com.revolutiontech.pelipack.core.ui.quantityRuleDescription
import com.revolutiontech.pelipack.core.ui.quantityRuleLabel
import kotlinx.coroutines.launch

/** "×3" or "1 per day, max 7" after an item's text. Opens the quantity sheet when [onClick] is set. */
@Composable
internal fun QuantityChip(
    quantity: QuantityRule,
    isChecked: Boolean,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val description = quantityRuleDescription(quantity)
    val clickLabel = stringResource(R.string.editor_change_quantity)
    val label = @Composable {
        Text(
            text = quantityRuleLabel(quantity),
            style = MaterialTheme.typography.labelLarge,
            color = if (isChecked) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.tertiary,
            textDecoration = if (isChecked) TextDecoration.LineThrough else null,
        )
    }
    if (onClick == null) {
        Box(modifier = modifier.padding(horizontal = 12.dp).semantics { contentDescription = description }) { label() }
    } else {
        TextButton(
            onClick = onClick,
            modifier = modifier.semantics {
                contentDescription = description
                onClick(label = clickLabel, action = null)
            },
        ) { label() }
    }
}

/** Where the sheet's number applies: a list's plain quantity, or a template's rule (product spec Q-4). */
internal enum class QuantityMode { FIXED, PER_DAY }

/**
 * Sets an item's quantity (product spec Q-4). Lists get a stepper; templates also choose between a
 * fixed quantity and 1 per day up to a maximum. Done applies the change as one undoable step.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun QuantitySheet(
    itemText: String,
    initial: QuantityRule?,
    allowPerDay: Boolean,
    onApply: (QuantityRule?) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    val close = { result: QuantityRule? ->
        scope.launch { sheetState.hide() }.invokeOnCompletion {
            onApply(result)
            onDismiss()
        }
    }
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        QuantitySheetContent(
            itemText = itemText,
            initial = initial,
            allowPerDay = allowPerDay,
            onDone = { close(it) },
            onRemove = { close(null) },
        )
    }
}

@Composable
internal fun QuantitySheetContent(
    itemText: String,
    initial: QuantityRule?,
    allowPerDay: Boolean,
    onDone: (QuantityRule) -> Unit,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var mode by rememberSaveable {
        mutableStateOf(if (initial is QuantityRule.PerDay) QuantityMode.PER_DAY else QuantityMode.FIXED)
    }
    // Each kind keeps its own number, so switching back and forth loses nothing (QD-3).
    var fixed by rememberSaveable { mutableIntStateOf((initial as? QuantityRule.Fixed)?.count ?: 1) }
    var perDayMax by rememberSaveable {
        mutableIntStateOf((initial as? QuantityRule.PerDay)?.max ?: QuantityRule.DEFAULT_PER_DAY_MAX)
    }
    val value = if (mode == QuantityMode.FIXED) fixed else perDayMax
    val setValue = { new: Int ->
        if (mode == QuantityMode.FIXED) fixed = QuantityLimits.clamp(new) else perDayMax = QuantityLimits.clamp(new)
    }
    Column(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(
            text = stringResource(R.string.editor_quantity_title, itemText),
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.semantics { heading() },
        )
        if (allowPerDay) {
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                QuantityMode.entries.forEachIndexed { index, option ->
                    SegmentedButton(
                        selected = mode == option,
                        onClick = { mode = option },
                        shape = SegmentedButtonDefaults.itemShape(index, QuantityMode.entries.size),
                    ) {
                        Text(
                            stringResource(
                                if (option ==
                                    QuantityMode.FIXED
                                ) {
                                    R.string.editor_quantity_fixed
                                } else {
                                    R.string.editor_quantity_per_day
                                },
                            ),
                        )
                    }
                }
            }
        }
        QuantityStepper(
            value = value,
            label = stringResource(
                if (mode == QuantityMode.FIXED) R.string.editor_quantity_label else R.string.editor_quantity_max_label,
            ),
            onValueChange = setValue,
        )
        if (mode == QuantityMode.PER_DAY) {
            Text(
                text = stringResource(R.string.editor_quantity_per_day_hint, perDayMax),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
        ) {
            if (initial != null) {
                TextButton(onClick = onRemove) { Text(stringResource(R.string.editor_quantity_remove)) }
            }
            Button(
                onClick = {
                    onDone(
                        if (mode ==
                            QuantityMode.FIXED
                        ) {
                            QuantityRule.Fixed(fixed)
                        } else {
                            QuantityRule.PerDay(perDayMax)
                        },
                    )
                },
            ) { Text(stringResource(R.string.editor_quantity_done)) }
        }
    }
}

/** − [n] +, where the number can also be typed (product spec Q-4). */
@Composable
private fun QuantityStepper(value: Int, label: String, onValueChange: (Int) -> Unit) {
    val state = rememberTextFieldState(value.toString())
    val digitsOnly = remember { InputTransformation.byValue { _, proposed -> proposed.filter(Char::isDigit).take(2) } }
    SyncNumberField(state = state, value = value, onValueChange = onValueChange)
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterHorizontally),
    ) {
        FilledTonalIconButton(onClick = { onValueChange(value - 1) }, enabled = value > QuantityLimits.MIN) {
            Icon(Icons.Filled.Remove, contentDescription = stringResource(R.string.editor_quantity_decrease))
        }
        OutlinedTextField(
            state = state,
            label = { Text(label) },
            inputTransformation = digitsOnly,
            lineLimits = TextFieldLineLimits.SingleLine,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            textStyle = MaterialTheme.typography.titleLarge.copy(textAlign = TextAlign.Center),
            modifier = Modifier.width(120.dp).heightIn(min = 56.dp),
        )
        FilledTonalIconButton(onClick = { onValueChange(value + 1) }, enabled = value < QuantityLimits.MAX) {
            Icon(Icons.Filled.Add, contentDescription = stringResource(R.string.editor_quantity_increase))
        }
    }
}

/** Typed digits update the value; − and + update the field. An empty field keeps the last value. */
@Composable
private fun SyncNumberField(state: TextFieldState, value: Int, onValueChange: (Int) -> Unit) {
    val currentOnValueChange by rememberUpdatedState(onValueChange)
    LaunchedEffect(value) {
        if (state.text.toString().toIntOrNull() != value) state.setTextAndPlaceCursorAtEnd(value.toString())
    }
    LaunchedEffect(state) {
        snapshotFlow { state.text.toString() }.collect { text ->
            text.toIntOrNull()?.let { if (it in QuantityLimits.range) currentOnValueChange(it) }
        }
    }
}
