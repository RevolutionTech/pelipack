package com.revolutiontech.pelipack.feature.editor

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.revolutiontech.pelipack.core.data.di.ApplicationScope
import com.revolutiontech.pelipack.core.data.repository.PackingListRepository
import com.revolutiontech.pelipack.core.data.repository.TemplateRepository
import com.revolutiontech.pelipack.core.model.ContentLimits
import com.revolutiontech.pelipack.core.model.ItemType
import com.revolutiontech.pelipack.core.model.NewTemplateItem
import com.revolutiontech.pelipack.core.model.QuantityRule
import com.revolutiontech.pelipack.core.model.TripDates
import com.revolutiontech.pelipack.core.ui.SnackbarController
import com.revolutiontech.pelipack.core.ui.SnackbarRequest
import com.revolutiontech.pelipack.core.ui.UiText
import com.revolutiontech.pelipack.feature.editor.undo.UndoHistory
import com.revolutiontech.pelipack.feature.editor.undo.UndoKind
import com.revolutiontech.pelipack.feature.editor.undo.UndoStep
import com.revolutiontech.pelipack.feature.editor.undo.undoStep
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * The Keep-style checklist editor, for lists and templates (product spec §4.2, T-4).
 *
 * Text being typed lives in [itemDrafts]/[titleDraft] and is written to the database debounced
 * (technical spec §3.2). All other writes, and undo/redo, run one at a time under [writeMutex].
 */
@HiltViewModel
class EditorViewModel @Inject constructor(
    private val savedStateHandle: SavedStateHandle,
    private val lists: PackingListRepository,
    private val templates: TemplateRepository,
    private val snackbar: SnackbarController,
    @param:ApplicationScope private val appScope: CoroutineScope,
) : ViewModel() {
    // Arguments of EditorDestination, read by name so this class has no navigation dependency.
    private val id: Long = checkNotNull(savedStateHandle["id"]) { "Missing checklist id" }
    private val isTemplate: Boolean = savedStateHandle["isTemplate"] ?: false

    private val store: ChecklistStore =
        if (isTemplate) TemplateChecklistStore(id, templates) else ListChecklistStore(id, lists)

    private val history = UndoHistory()
    private val writeMutex = Mutex()
    private val events = Channel<EditorEvent>(Channel.BUFFERED)
    val eventFlow: Flow<EditorEvent> = events.receiveAsFlow()

    private val source: StateFlow<Source> = store.observe()
        .map { Source.Loaded(it) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, Source.Loading)

    private val itemDrafts = MutableStateFlow<Map<Long, String>>(emptyMap())
    private val titleDraft = MutableStateFlow<String?>(null)
    private val dirtyItems = mutableSetOf<Long>()
    private var titleDirty = false
    private var persistJob: Job? = null

    private var openEdit: OpenEdit? = null
    private var openEditTimer: Job? = null

    private val dragOrder = MutableStateFlow<List<Long>?>(null)
    private var draggingId: Long? = null
    private var dragStartOrder: List<Long> = emptyList()

    private val focus = MutableStateFlow(
        FocusState(
            focusedItemId = null,
            request = if (savedStateHandle["focusTitle"] ?: false) FocusRequest(FieldTarget.Title, null, 0) else null,
        ),
    )
    private var nextFocusToken = 1L

    /** An empty item just added, so its undo step can be dropped if it's discarded unused. */
    private var pendingBlankAdd: Pair<Long, UndoStep>? = null
    private var snackbarVisible = false
    private var isDeleted = false

    val uiState: StateFlow<EditorUiState> = combine(
        source,
        itemDrafts,
        titleDraft,
        dragOrder,
        combine(focus, history.canUndo, history.canRedo, ::Interaction),
    ) { source, drafts, title, drag, interaction ->
        buildState(source, drafts, title, drag, interaction)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), EditorUiState(isTemplate = isTemplate))

    init {
        // Keep the optimistic drag order until the database shows the same order, to avoid flicker.
        viewModelScope.launch {
            source.collect {
                val drag = dragOrder.value
                if (draggingId == null && drag != null && drag == uncheckedIds()) dragOrder.value = null
            }
        }
    }

    // region Text editing

    fun onTitleChange(text: String) {
        if (isReadOnly()) return
        beginEdit(FieldTarget.Title)
        titleDraft.value = text.replace("\n", " ").take(ContentLimits.MAX_NAME_LENGTH)
        titleDirty = true
        schedulePersist()
    }

    /** Enter in the title moves to the first item, or adds one if there are none. */
    fun onTitleImeAction() {
        val first = uncheckedIds().firstOrNull()
        if (first == null) onAddItem() else requestFocus(FieldTarget.Item(first), cursor = null)
    }

    fun onItemTextChange(itemId: Long, text: String) {
        if (isReadOnly()) return
        if ('\n' in text) {
            splitItem(itemId, text)
            return
        }
        beginEdit(FieldTarget.Item(itemId))
        itemDrafts.update { it + (itemId to text.take(ContentLimits.MAX_ITEM_LENGTH)) }
        dirtyItems += itemId
        schedulePersist()
    }

    /** Enter (E-11) or a multi-line paste (E-12) in an item; [LineSplit] decides the result. */
    private fun splitItem(itemId: Long, raw: String) {
        closeOpenEdit()
        val split = LineSplit.of(raw)
        val kept = split.keptText
        val target = FieldTarget.Item(itemId)
        val before = currentText(target)
        // New lines are of the same type as the item they come from (product spec TD-5).
        val type = typeOf(itemId)
        itemDrafts.update { it + (itemId to kept) }
        dirtyItems -= itemId
        launchWrite {
            if (kept != before) store.updateItemText(itemId, kept)
            if (split.newTexts.isEmpty()) {
                if (kept != before) pushStep(textStep(target, before, kept))
                return@launchWrite
            }
            val newIds = if (split.insertAbove) {
                // The item keeps its ID, text and focus, so earlier undo steps still point at it.
                store.insertItemsBefore(beforeItemId = itemId, texts = split.newTexts, type = type)
                    .also { requestFocus(target, cursor = 0) }
            } else {
                store.insertItems(afterItemId = itemId, texts = split.newTexts, type = type)
                    .also { requestFocus(FieldTarget.Item(it.last()), cursor = if (split.isEnter) 0 else null) }
            }
            var removed: List<ChecklistItem> = emptyList()
            val step = undoStep(
                UndoKind.ADD_ITEMS,
                undo = {
                    removed = snapshotItems(newIds)
                    store.deleteItems(newIds.toSet())
                    setTextNow(target, before)
                },
                redo = {
                    setTextNow(target, kept)
                    store.restoreItems(removed)
                },
            )
            pushStep(step)
            if (split.isEnter && split.newTexts.single().isBlank()) pendingBlankAdd = newIds.single() to step
        }
    }

    fun onItemFocusChange(itemId: Long, focused: Boolean) {
        if (focused) {
            focus.update { it.copy(focusedItemId = itemId) }
            return
        }
        if (focus.value.focusedItemId == itemId) focus.update { it.copy(focusedItemId = null) }
        if (openEdit?.target == FieldTarget.Item(itemId)) closeOpenEdit()
        val item = currentItems().firstOrNull { it.id == itemId } ?: return
        launchWrite {
            if (item.text.isBlank() && !isReadOnly()) discardBlankItem(itemId) else flushTextLocked()
        }
    }

    /** Backspace in an empty item deletes it and moves to the previous one (E-23). */
    fun onBackspaceInEmptyItem(itemId: Long) {
        if (isReadOnly() || currentText(FieldTarget.Item(itemId)).isNotEmpty()) return
        val state = uiState.value
        val unchecked = state.todoItems + state.uncheckedItems
        val section = if (state.checkedItems.any { it.id == itemId }) state.checkedItems else unchecked
        val index = section.indexOfFirst { it.id == itemId }
        val previous = section.getOrNull(index - 1)
        launchWrite {
            deleteItemLocked(itemId, showSnackbar = false)
            requestFocus(previous?.let { FieldTarget.Item(it.id) } ?: FieldTarget.Title, cursor = null)
        }
    }

    fun onConsumeFocusRequest(token: Long) {
        focus.update { if (it.request?.token == token) it.copy(request = null) else it }
        savedStateHandle["focusTitle"] = false
    }

    // endregion

    // region Item actions

    fun onAddItem() = addBlankItem(ItemType.PACK)

    /** TD-3: an empty to-do at the end of the unchecked to-dos, focused. */
    fun onAddTodo() = addBlankItem(ItemType.TODO)

    private fun addBlankItem(type: ItemType) {
        if (isReadOnly()) return
        launchWrite {
            closeOpenEdit()
            val ids = store.insertItems(afterItemId = null, texts = listOf(""), type = type)
            requestFocus(FieldTarget.Item(ids.single()), cursor = null)
            val step = store.addItemsStep(ids, snapshot = ::snapshotItems)
            pushStep(step)
            pendingBlankAdd = ids.single() to step
        }
    }

    fun onCheckedChange(itemId: Long, checked: Boolean) {
        if (isReadOnly()) return
        launchWrite {
            closeOpenEdit()
            store.setChecked(itemId, checked)
            pushStep(
                undoStep(
                    UndoKind.CHECK,
                    undo = { store.setChecked(itemId, !checked) },
                    redo = { store.setChecked(itemId, checked) },
                ),
            )
        }
    }

    /** E-40: uncheck everything; each item returns to its original position. */
    fun onUncheckAll() {
        if (isReadOnly()) return
        launchWrite {
            closeOpenEdit()
            val checkedIds = currentItems().filter { it.isChecked }.map { it.id }
            if (checkedIds.isEmpty()) return@launchWrite
            store.setCheckedStates(checkedIds.associateWith { false })
            val step = undoStep(
                UndoKind.UNCHECK_ALL,
                undo = { store.setCheckedStates(checkedIds.associateWith { true }) },
                redo = { store.setCheckedStates(checkedIds.associateWith { false }) },
            )
            pushStep(step)
            showUndoSnackbar(UiText.Plural(R.plurals.editor_unchecked_items, checkedIds.size), step)
        }
    }

    fun onDeleteItem(itemId: Long) {
        if (isReadOnly()) return
        launchWrite { deleteItemLocked(itemId, showSnackbar = true) }
    }

    /** Makes an item a to-do or a packing item (product spec TD-4); undo restores type, place and quantity. */
    fun onItemTypeChange(itemId: Long, type: ItemType) {
        if (isReadOnly()) return
        launchWrite {
            closeOpenEdit()
            flushTextLocked()
            val items = currentItems()
            val item = items.firstOrNull { it.id == itemId } ?: return@launchWrite
            if (item.type == type) return@launchWrite
            store.setItemType(itemId, type)
            pushStep(store.typeStep(items.map { it.id }, item, type))
        }
    }

    /** Sets or removes an item's quantity (product spec Q-4, Q-5). To-dos have none (TD-8). */
    fun onQuantityChange(itemId: Long, quantity: QuantityRule?) {
        if (isReadOnly() || typeOf(itemId) == ItemType.TODO) return
        launchWrite {
            closeOpenEdit()
            val before = currentItems().firstOrNull { it.id == itemId }?.quantity
            val after = if (isTemplate) quantity else quantity?.let { QuantityRule.Fixed(it.value) }
            if (before == after) return@launchWrite
            store.setQuantity(itemId, after)
            pushStep(store.quantityStep(itemId, before, after))
        }
    }

    /** Changes a list's trip dates. Items and quantities stay as they are (product spec Q-9a). */
    fun onTripDatesChange(tripDates: TripDates?) {
        if (isTemplate || isReadOnly()) return
        launchWrite {
            closeOpenEdit()
            val before = checklist()?.tripDates
            if (before == tripDates) return@launchWrite
            store.setTripDates(tripDates)
            pushStep(store.tripDatesStep(before, tripDates))
        }
    }

    fun onToggleCheckedSection() {
        val expanded = uiState.value.checkedSectionExpanded
        launchWrite { store.setCheckedSectionExpanded(!expanded) }
    }

    // endregion

    // region Reordering

    /** Called continuously while dragging: [fromKey] is moving over [toKey]. */
    fun onDragMove(fromKey: Any, toKey: Any) {
        val from = fromKey as? Long ?: return
        val to = toKey as? Long ?: return
        val order = (dragOrder.value ?: uncheckedIds()).toMutableList()
        val fromIndex = order.indexOf(from)
        val toIndex = order.indexOf(to)
        // A drag stays within its section (TD-6, D-10).
        if (fromIndex < 0 || toIndex < 0 || typeOf(from) != typeOf(to)) return
        if (draggingId == null) {
            closeOpenEdit()
            draggingId = from
            dragStartOrder = currentItems().map { it.id }
        }
        order.add(toIndex, order.removeAt(fromIndex))
        dragOrder.value = order
    }

    /** E-34: the new order is saved when the drag ends. */
    fun onDragStop() {
        val moved = draggingId ?: return
        draggingId = null
        val order = dragOrder.value ?: return
        if (order == uncheckedIds()) {
            dragOrder.value = null
            return
        }
        val beforeId = order.getOrNull(order.indexOf(moved) + 1)
        val previousOrder = dragStartOrder
        launchWrite {
            store.moveItem(moved, beforeId)
            pushStep(store.reorderStep(previousOrder, moved, beforeId))
        }
    }

    fun onMoveItem(itemId: Long, direction: MoveDirection) {
        if (isReadOnly()) return
        launchWrite {
            closeOpenEdit()
            // Moves stay within the item's section: "Move to top" of a packing item means the top of
            // the packing items (TD-6).
            val type = typeOf(itemId)
            val order = checklist()?.items.orEmpty().filter { !it.isChecked && it.type == type }.map { it.id }
            val index = order.indexOf(itemId)
            if (index < 0) return@launchWrite
            val canMove = when (direction) {
                MoveDirection.UP, MoveDirection.TOP -> index > 0
                MoveDirection.DOWN, MoveDirection.BOTTOM -> index < order.lastIndex
            }
            if (!canMove) return@launchWrite
            val beforeId = when (direction) {
                MoveDirection.UP -> order[index - 1]
                MoveDirection.DOWN -> order.getOrNull(index + 2)
                MoveDirection.TOP -> order.first()
                MoveDirection.BOTTOM -> null
            }
            val previousOrder = currentItems().map { it.id }
            store.moveItem(itemId, beforeId)
            pushStep(store.reorderStep(previousOrder, itemId, beforeId))
        }
    }

    // endregion

    // region Undo / redo

    fun onUndo() {
        launchWrite {
            closeOpenEdit()
            flushTextLocked()
            dismissSnackbar()
            history.undo()
        }
    }

    fun onRedo() {
        launchWrite {
            closeOpenEdit()
            flushTextLocked()
            dismissSnackbar()
            history.redo()
        }
    }

    // endregion

    // region Checklist actions

    fun onArchive() {
        if (isTemplate) return
        launchWrite {
            flushTextLocked()
            lists.setArchived(setOf(id), archived = true)
            snackbar.show(
                SnackbarRequest(
                    message = UiText.Res(R.string.editor_list_archived),
                    actionLabel = UiText.Res(R.string.editor_undo),
                    onAction = { lists.setArchived(setOf(id), archived = false) },
                ),
            )
            events.send(EditorEvent.NavigateBack)
        }
    }

    fun onUnarchive() {
        if (isTemplate) return
        launchWrite {
            lists.setArchived(setOf(id), archived = false)
            snackbar.show(
                SnackbarRequest(
                    message = UiText.Res(R.string.editor_list_unarchived),
                    actionLabel = UiText.Res(R.string.editor_undo),
                    onAction = { lists.setArchived(setOf(id), archived = true) },
                ),
            )
        }
    }

    /** Deletes the checklist. The screen closes when the state reports it missing. */
    fun onDelete() {
        launchWrite {
            isDeleted = true
            if (isTemplate) templates.delete(id) else lists.delete(setOf(id))
        }
    }

    /** Lists: an unchecked copy (E-45, A-5). Templates: a copy of the template (T-5). */
    fun onDuplicate() {
        launchWrite {
            closeOpenEdit()
            flushTextLocked()
            if (isTemplate) {
                events.send(EditorEvent.OpenTemplate(templates.duplicate(id)))
            } else {
                events.send(EditorEvent.OpenList(lists.duplicate(id, uncheckAll = true)))
            }
        }
    }

    /** E-42: a new template from all of the list's items, in order; quantities become fixed (Q-10). */
    fun onSaveAsTemplate() {
        if (isTemplate) return
        launchWrite {
            closeOpenEdit()
            flushTextLocked()
            templates.createWithItems(
                currentText(FieldTarget.Title),
                currentItems().map { NewTemplateItem(it.text, it.quantity, it.type) },
            )
            snackbar.show(SnackbarRequest(UiText.Res(R.string.editor_template_saved)))
        }
    }

    /** Called when the screen stops (E-22): nothing typed may be lost. */
    fun onStop() {
        launchWrite {
            closeOpenEdit()
            flushTextLocked()
        }
    }

    override fun onCleared() {
        closeOpenEdit()
        if (isDeleted) return
        val drafts = itemDrafts.value
        val dirty = dirtyItems.toSet()
        val title = titleDraft.value.takeIf { titleDirty }
        val blankIds = if (isReadOnly()) {
            emptySet()
        } else {
            currentItems().filter { it.text.isBlank() }.map { it.id }.toSet()
        }
        // The ViewModel's scope is gone; finish pending writes in the app scope (E-13, E-22).
        appScope.launch {
            dirty.forEach { itemId -> drafts[itemId]?.let { store.updateItemText(itemId, it) } }
            title?.let { store.rename(it) }
            if (blankIds.isNotEmpty()) store.deleteItems(blankIds)
        }
    }

    // endregion

    // region Internals

    private fun launchWrite(block: suspend () -> Unit): Job = viewModelScope.launch { writeMutex.withLock { block() } }

    private fun schedulePersist() {
        persistJob?.cancel()
        persistJob = viewModelScope.launch {
            delay(PERSIST_DEBOUNCE_MS)
            launchWrite { flushTextLocked() }
        }
    }

    private suspend fun flushTextLocked() {
        val items = dirtyItems.toList()
        dirtyItems.clear()
        items.forEach { itemId -> itemDrafts.value[itemId]?.let { store.updateItemText(itemId, it) } }
        if (titleDirty) {
            titleDirty = false
            store.rename(titleDraft.value.orEmpty())
        }
    }

    /** Starts (or continues) one undoable burst of typing in [target] (E-52). */
    private fun beginEdit(target: FieldTarget) {
        if (openEdit?.target != target) {
            closeOpenEdit()
            openEdit = OpenEdit(target, currentText(target))
            dismissSnackbar()
        }
        openEditTimer?.cancel()
        openEditTimer = viewModelScope.launch {
            delay(TYPING_PAUSE_MS)
            closeOpenEdit()
        }
    }

    private fun closeOpenEdit() {
        val edit = openEdit ?: return
        openEdit = null
        openEditTimer?.cancel()
        val after = currentText(edit.target)
        if (after == edit.before) return
        // Typing into the item just added is part of adding it (scenario 4): the add step's undo
        // snapshots the item, text included, so one Undo removes it and Redo brings it back typed.
        val pending = pendingBlankAdd
        val isFirstTextOfNewItem = pending != null &&
            edit.target == FieldTarget.Item(pending.first) &&
            edit.before.isBlank() &&
            history.latest === pending.second
        if (!isFirstTextOfNewItem) pushStep(textStep(edit.target, edit.before, after))
    }

    private fun textStep(target: FieldTarget, before: String, after: String) = undoStep(
        if (target == FieldTarget.Title) UndoKind.RENAME else UndoKind.EDIT_TEXT,
        undo = { setTextNow(target, before) },
        redo = { setTextNow(target, after) },
    )

    private suspend fun setTextNow(target: FieldTarget, text: String) {
        when (target) {
            FieldTarget.Title -> {
                titleDraft.value = text
                titleDirty = false
                store.rename(text)
            }

            is FieldTarget.Item -> {
                itemDrafts.update { it + (target.id to text) }
                dirtyItems -= target.id
                store.updateItemText(target.id, text)
            }
        }
    }

    private suspend fun deleteItemLocked(itemId: Long, showSnackbar: Boolean) {
        closeOpenEdit()
        val item = currentItems().firstOrNull { it.id == itemId } ?: return
        store.deleteItems(setOf(itemId))
        dirtyItems -= itemId
        val step = undoStep(
            UndoKind.DELETE_ITEMS,
            undo = { store.restoreItems(listOf(item)) },
            redo = { store.deleteItems(setOf(itemId)) },
        )
        pushStep(step)
        if (showSnackbar) showUndoSnackbar(UiText.Res(R.string.editor_item_deleted), step)
    }

    /** E-13: blank items are discarded without an undo step of their own. */
    private suspend fun discardBlankItem(itemId: Long) {
        val item = currentItems().firstOrNull { it.id == itemId } ?: return
        if (item.text.isNotBlank()) return
        store.deleteItems(setOf(itemId))
        dirtyItems -= itemId
        val pending = pendingBlankAdd
        if (pending != null && pending.first == itemId && history.latest === pending.second) {
            history.discardLatest()
        }
        pendingBlankAdd = null
    }

    private fun pushStep(step: UndoStep) {
        history.push(step)
        pendingBlankAdd = null
        dismissSnackbar()
    }

    private fun showUndoSnackbar(message: UiText, step: UndoStep) {
        snackbar.show(
            SnackbarRequest(
                message = message,
                actionLabel = UiText.Res(R.string.editor_undo),
                onAction = {
                    launchWrite {
                        if (history.latest === step) {
                            snackbarVisible = false
                            history.undo()
                        }
                    }
                },
            ),
        )
        snackbarVisible = true
    }

    private fun dismissSnackbar() {
        if (snackbarVisible) {
            snackbar.dismiss()
            snackbarVisible = false
        }
    }

    private fun requestFocus(target: FieldTarget, cursor: Int?) {
        focus.update { it.copy(request = FocusRequest(target, cursor, nextFocusToken++)) }
    }

    private fun checklist(): Checklist? = (source.value as? Source.Loaded)?.checklist

    private fun isReadOnly(): Boolean = checklist()?.isArchived == true

    /** Items in global order, with unsaved text applied. */
    private fun currentItems(): List<ChecklistItem> = checklist()?.items.orEmpty().map { item ->
        itemDrafts.value[item.id]?.let { item.copy(text = it) } ?: item
    }

    private fun snapshotItems(ids: List<Long>): List<ChecklistItem> = currentItems().filter { it.id in ids }

    private fun typeOf(itemId: Long): ItemType =
        checklist()?.items?.firstOrNull { it.id == itemId }?.type ?: ItemType.PACK

    private fun uncheckedIds(): List<Long> = checklist()?.items.orEmpty().filter { !it.isChecked }.map { it.id }

    private fun currentText(target: FieldTarget): String = when (target) {
        FieldTarget.Title -> titleDraft.value ?: checklist()?.title.orEmpty()

        is FieldTarget.Item ->
            itemDrafts.value[target.id]
                ?: checklist()?.items?.firstOrNull { it.id == target.id }?.text.orEmpty()
    }

    private fun buildState(
        source: Source,
        drafts: Map<Long, String>,
        title: String?,
        drag: List<Long>?,
        interaction: Interaction,
    ): EditorUiState {
        if (source !is Source.Loaded) return EditorUiState(isTemplate = isTemplate)
        val checklist = source.checklist
            ?: return EditorUiState(isLoading = false, isMissing = true, isTemplate = isTemplate)
        val items = checklist.items.map {
            EditorItem(it.id, drafts[it.id] ?: it.text, it.isChecked, it.quantity, it.type)
        }
        var unchecked = items.filter { !it.isChecked }
        if (drag != null && drag.toSet() == unchecked.map { it.id }.toSet()) {
            val byId = unchecked.associateBy { it.id }
            unchecked = drag.map(byId::getValue)
        }
        return EditorUiState(
            isLoading = false,
            isTemplate = isTemplate,
            title = title ?: checklist.title,
            isArchived = checklist.isArchived,
            todoItems = unchecked.filter { it.type == ItemType.TODO },
            uncheckedItems = unchecked.filter { it.type == ItemType.PACK },
            checkedItems = items.filter { it.isChecked },
            checkedSectionExpanded = checklist.checkedSectionExpanded,
            focusedItemId = interaction.focus.focusedItemId,
            focusRequest = interaction.focus.request,
            canUndo = interaction.canUndo && !checklist.isArchived,
            canRedo = interaction.canRedo && !checklist.isArchived,
            tripDates = checklist.tripDates,
        )
    }

    private sealed interface Source {
        data object Loading : Source

        data class Loaded(val checklist: Checklist?) : Source
    }

    /** Focus and undo availability, which change together far more often than the list itself. */
    private data class Interaction(val focus: FocusState, val canUndo: Boolean, val canRedo: Boolean)

    private data class OpenEdit(val target: FieldTarget, val before: String)

    private data class FocusState(val focusedItemId: Long?, val request: FocusRequest?)

    private companion object {
        const val PERSIST_DEBOUNCE_MS = 300L
        const val TYPING_PAUSE_MS = 1_000L
        const val STOP_TIMEOUT_MS = 5_000L
    }

    // endregion
}
