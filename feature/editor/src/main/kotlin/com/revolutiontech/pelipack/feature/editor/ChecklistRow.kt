package com.revolutiontech.pelipack.feature.editor

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DragIndicator
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.outlined.Numbers
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.revolutiontech.pelipack.core.model.ItemType
import com.revolutiontech.pelipack.core.model.QuantityLimits
import com.revolutiontech.pelipack.core.model.QuantityRule
import com.revolutiontech.pelipack.core.ui.quantityRuleDescription

/** Accessibility moves available for an item (E-33). */
internal data class MoveActions(val canMoveUp: Boolean, val canMoveDown: Boolean, val onMove: (MoveDirection) -> Unit)

/**
 * One checklist line: drag handle, checkbox (lists only), inline text field, quantity (Q-2, Q-3)
 * and, while focused, add-quantity, item menu and delete buttons (product spec E-20 – E-24, Q-4,
 * TD-4). To-dos have no quantity (TD-8).
 */
@Composable
internal fun ChecklistRow(
    item: EditorItem,
    showCheckbox: Boolean,
    readOnly: Boolean,
    isFocused: Boolean,
    focusRequest: FocusRequest?,
    onTextChange: (String) -> Unit,
    onCheckedChange: (Boolean) -> Unit,
    onFocusChange: (Boolean) -> Unit,
    onBackspaceWhenEmpty: () -> Unit,
    onDelete: () -> Unit,
    onConsumeFocusRequest: (Long) -> Unit,
    modifier: Modifier = Modifier,
    onQuantityClick: () -> Unit = {},
    onQuantityChange: (QuantityRule) -> Unit = {},
    onTypeChange: () -> Unit = {},
    dragHandleModifier: Modifier? = null,
    isDragging: Boolean = false,
    moveActions: MoveActions? = null,
) {
    val state = rememberTextFieldState(item.text)
    val focusRequester = remember { FocusRequester() }
    ItemTextSync(
        state = state,
        item = item,
        focusRequester = focusRequester,
        focusRequest = focusRequest,
        onTextChange = onTextChange,
        onConsumeFocusRequest = onConsumeFocusRequest,
    )

    Surface(
        modifier = modifier.fillMaxWidth(),
        tonalElevation = if (isDragging) 4.dp else 0.dp,
        shadowElevation = if (isDragging) 4.dp else 0.dp,
    ) {
        Row(
            modifier = Modifier.heightIn(min = 48.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            DragHandleSlot(showHandle = dragHandleModifier != null, modifier = dragHandleModifier ?: Modifier)
            if (showCheckbox) {
                val text = item.text.ifBlank { stringResource(R.string.editor_item_hint) }
                val description = item.quantity?.let { "$text, ${quantityRuleDescription(it)}" } ?: text
                Checkbox(
                    checked = item.isChecked,
                    // Disabled rather than null when read-only, so TalkBack still announces checked or not (A-2).
                    onCheckedChange = onCheckedChange,
                    enabled = !readOnly,
                    modifier = Modifier.semantics { contentDescription = description },
                )
            }
            val typeLabel = stringResource(
                if (item.type == ItemType.TODO) R.string.editor_make_packing_item else R.string.editor_make_todo,
            )
            ItemTextField(
                state = state,
                isChecked = item.isChecked,
                readOnly = readOnly,
                moveActions = moveActions,
                typeAction = if (readOnly) {
                    null
                } else {
                    CustomAccessibilityAction(typeLabel) {
                        onTypeChange().let { true }
                    }
                },
                quantityActions = item.quantity?.takeIf { !readOnly }?.let { QuantityActions(it, onQuantityChange) },
                onFocusChange = onFocusChange,
                onBackspaceWhenEmpty = onBackspaceWhenEmpty,
                modifier = Modifier
                    .weight(1f)
                    .focusRequester(focusRequester),
            )
            RowEnd(
                item = item,
                editable = !readOnly,
                isFocused = isFocused,
                onQuantityClick = onQuantityClick,
                onDelete = onDelete,
                typeLabel = typeLabel,
                onTypeChange = onTypeChange,
            )
        }
    }
}

/**
 * The quantity (or, while focused, a button to add one), and the focused item's menu and delete
 * button. The quantity button and the menu are hidden for blank items: opening either takes focus,
 * and a blank item is then discarded (E-13).
 */
@Composable
private fun RowEnd(
    item: EditorItem,
    editable: Boolean,
    isFocused: Boolean,
    onQuantityClick: () -> Unit,
    onDelete: () -> Unit,
    typeLabel: String,
    onTypeChange: () -> Unit,
    modifier: Modifier = Modifier,
) = Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
    val quantity = item.quantity
    val canOpenMenus = isFocused && editable && item.text.isNotBlank()
    if (quantity != null) {
        QuantityChip(quantity = quantity, isChecked = item.isChecked, onClick = onQuantityClick.takeIf { editable })
    } else if (canOpenMenus && item.type == ItemType.PACK) {
        IconButton(onClick = onQuantityClick) {
            Icon(Icons.Outlined.Numbers, contentDescription = stringResource(R.string.editor_add_quantity))
        }
    }
    if (canOpenMenus) ItemMenu(typeLabel = typeLabel, onTypeChange = onTypeChange)
    if (isFocused && editable) {
        IconButton(onClick = onDelete) {
            Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.editor_delete_item))
        }
    }
}

/** The focused item's menu (⋮): change its type (product spec TD-4). */
@Composable
private fun ItemMenu(typeLabel: String, onTypeChange: () -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { expanded = true }) {
            Icon(Icons.Filled.MoreVert, contentDescription = stringResource(R.string.editor_item_options))
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            DropdownMenuItem(
                text = { Text(typeLabel) },
                onClick = {
                    expanded = false
                    onTypeChange()
                },
            )
        }
    }
}

/** Keeps the field and the ViewModel in step, and applies focus requests aimed at this item. */
@Composable
private fun ItemTextSync(
    state: TextFieldState,
    item: EditorItem,
    focusRequester: FocusRequester,
    focusRequest: FocusRequest?,
    onTextChange: (String) -> Unit,
    onConsumeFocusRequest: (Long) -> Unit,
) {
    val currentItemText by rememberUpdatedState(item.text)
    val currentOnTextChange by rememberUpdatedState(onTextChange)
    val currentOnConsumeFocusRequest by rememberUpdatedState(onConsumeFocusRequest)

    // Text can change from outside the field (undo, redo, Enter splitting this item).
    LaunchedEffect(item.text) {
        if (state.text.toString() != item.text) state.setTextAndPlaceCursorAtEnd(item.text)
    }
    // Report the user's edits. A newline means Enter or a multi-line paste: the ViewModel splits it.
    LaunchedEffect(state) {
        snapshotFlow { state.text.toString() }.collect { text ->
            if (text == currentItemText) return@collect
            currentOnTextChange(text)
            if ('\n' in text) {
                val split = LineSplit.of(text)
                state.edit {
                    replace(0, length, split.keptText)
                    selection = TextRange(split.keptCursor)
                }
            }
        }
    }
    LaunchedEffect(focusRequest?.token) {
        val request = focusRequest ?: return@LaunchedEffect
        if (request.target != FieldTarget.Item(item.id)) return@LaunchedEffect
        withFrameNanos { } // Wait until the field is attached before focusing it.
        val cursor = (request.cursor ?: state.text.length).coerceIn(0, state.text.length)
        state.edit { selection = TextRange(cursor) }
        focusRequester.requestFocus()
        currentOnConsumeFocusRequest(request.token)
    }
}

/** The drag handle, or an empty slot of the same size so text stays aligned (read-only, checked section). */
@Composable
private fun DragHandleSlot(showHandle: Boolean, modifier: Modifier = Modifier) {
    if (showHandle) {
        Box(modifier = modifier.size(48.dp), contentAlignment = Alignment.Center) {
            Icon(
                imageVector = Icons.Filled.DragIndicator,
                contentDescription = stringResource(R.string.editor_reorder),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    } else {
        Box(modifier.size(48.dp))
    }
}

@Composable
private fun ItemTextField(
    state: TextFieldState,
    isChecked: Boolean,
    readOnly: Boolean,
    moveActions: MoveActions?,
    typeAction: CustomAccessibilityAction?,
    quantityActions: QuantityActions?,
    onFocusChange: (Boolean) -> Unit,
    onBackspaceWhenEmpty: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val moveLabels = MoveLabels.current()
    val increaseLabel = stringResource(R.string.editor_quantity_increase)
    val decreaseLabel = stringResource(R.string.editor_quantity_decrease)
    // onFocusChanged also fires once on first composition with "not focused". Report only real
    // changes: the ViewModel reads focus loss as "the user left this item" and discards it if blank
    // (E-13), which would delete every item just added before it could be focused.
    val hasFocus = remember { BooleanArray(1) }
    val textColor =
        if (isChecked) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface
    BasicTextField(
        state = state,
        readOnly = readOnly,
        textStyle = MaterialTheme.typography.bodyLarge.copy(
            color = textColor,
            textDecoration = if (isChecked) TextDecoration.LineThrough else null,
        ),
        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
        modifier = modifier
            .padding(vertical = 12.dp, horizontal = 4.dp)
            .onFocusChanged {
                if (it.isFocused != hasFocus[0]) {
                    hasFocus[0] = it.isFocused
                    onFocusChange(it.isFocused)
                }
            }
            .onPreviewKeyEvent { event ->
                val isBackspace = event.type == KeyEventType.KeyDown && event.key == Key.Backspace
                val handled = isBackspace && state.text.isEmpty() && !readOnly
                if (handled) onBackspaceWhenEmpty()
                handled
            }.semantics {
                customActions = moveActions?.let(moveLabels::actionsFor).orEmpty() +
                    listOfNotNull(typeAction) +
                    quantityActions?.actions(increaseLabel, decreaseLabel).orEmpty()
            },
        decorator = { innerTextField ->
            Box {
                if (state.text.isEmpty()) {
                    Text(
                        text = stringResource(R.string.editor_item_hint),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                innerTextField()
            }
        },
    )
}

/** TalkBack actions to change a quantity without opening the sheet (product spec Q-12). */
internal data class QuantityActions(val quantity: QuantityRule, val onChange: (QuantityRule) -> Unit) {
    fun actions(increase: String, decrease: String): List<CustomAccessibilityAction> = buildList {
        val value = quantity.value
        if (value <
            QuantityLimits.MAX
        ) {
            add(CustomAccessibilityAction(increase) { onChange(quantity.withValue(value + 1)).let { true } })
        }
        if (value >
            QuantityLimits.MIN
        ) {
            add(CustomAccessibilityAction(decrease) { onChange(quantity.withValue(value - 1)).let { true } })
        }
    }
}

/** Localized labels for the accessibility move actions. */
internal class MoveLabels(
    private val up: String,
    private val down: String,
    private val top: String,
    private val bottom: String,
) {
    fun actionsFor(actions: MoveActions): List<CustomAccessibilityAction> = buildList {
        if (actions.canMoveUp) {
            add(CustomAccessibilityAction(up) { actions.onMove(MoveDirection.UP).let { true } })
            add(CustomAccessibilityAction(top) { actions.onMove(MoveDirection.TOP).let { true } })
        }
        if (actions.canMoveDown) {
            add(CustomAccessibilityAction(down) { actions.onMove(MoveDirection.DOWN).let { true } })
            add(CustomAccessibilityAction(bottom) { actions.onMove(MoveDirection.BOTTOM).let { true } })
        }
    }

    companion object {
        @Composable
        fun current() = MoveLabels(
            up = stringResource(R.string.editor_move_up),
            down = stringResource(R.string.editor_move_down),
            top = stringResource(R.string.editor_move_to_top),
            bottom = stringResource(R.string.editor_move_to_bottom),
        )
    }
}
