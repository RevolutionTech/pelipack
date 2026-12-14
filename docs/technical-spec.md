# Pelipack — Technical Specification

Status: Draft v1 · Last updated: 2026-12-14

This document covers how the app in [product-spec.md](product-spec.md) is
built. Requirement IDs (E-3, N-6, …) refer to the product spec.

---

## 1. Technology choices

| Concern | Choice | Notes |
|---|---|---|
| Language | Kotlin 2.4, JVM target 17 (build runs on JDK 21) | No Java sources. Kotlin stays on 2.4.x until Hilt's metadata reader supports 2.5. |
| UI | Jetpack Compose + Material 3, Compose BOM | No XML layouts, no Fragments. |
| Adaptive UI | `material3-adaptive-navigation-suite` | Bottom bar or navigation rail, chosen by window size class. |
| Architecture | Single Activity, MVVM with unidirectional data flow | Follows the official Android architecture guide. |
| Navigation | Navigation Compose with **type-safe** `@Serializable` routes | |
| DI | Hilt (with KSP) | `androidx.hilt:hilt-lifecycle-viewmodel-compose` (`hiltViewModel()`) for ViewModels. |
| Persistence | Room (KSP), schema export on | The single source of truth. |
| Preferences | None in v1 | Per-list collapse state is stored in Room, and seeding uses a DB callback (§4). Add DataStore when app-level settings first appear. |
| Async | Coroutines + Flow | `StateFlow` for UI state. |
| Drag and drop | [`sh.calvin.reorderable`](https://github.com/Calvin-LL/Reorderable) | Compose `LazyColumn` reordering. Kept behind a small wrapper in `core:designsystem` so it can be swapped. |
| Build | Gradle Kotlin DSL, version catalog (`gradle/libs.versions.toml`), convention plugins in `build-logic/` | |
| Static analysis | Android Lint (warnings as errors), Detekt (+ compose rules), ktlint (CLI, run as Gradle tasks `ktlintCheck`/`ktlintFormat`) | ktlint reads `.editorconfig`. |
| Tests | JUnit 4, kotlinx-coroutines-test, Turbine, Truth, Robolectric, Compose UI test, Room testing, Roborazzi (screenshots) | |
| Performance | R8 full mode for release; Baseline Profiles (`:baselineprofile` module) planned | |
| SDK levels | `minSdk 26`; `compileSdk 37` (minor 2) and `targetSdk 37` | Bump targetSdk within 3 months of each stable release. |

**Dependency policy:** every dependency is declared in the version catalog.
Use AndroidX or Kotlin first-party libraries where they exist. Adding a
third-party library needs a one-line justification in the PR. Renovate (or
Dependabot) opens weekly update PRs.

---

## 2. Repository layout and modules

```
packing-list/
├── AGENTS.md                     # Instructions for coding agents (and humans)
├── README.md
├── docs/
│   ├── product-spec.md
│   ├── technical-spec.md
│   └── adr/                      # Architecture Decision Records (NNNN-title.md)
├── gradle/libs.versions.toml
├── build-logic/convention/       # Convention plugins (android-app, android-library, compose, hilt, room, feature, jvm-library)
├── app/                          # Application, MainActivity, NavHost, top-level scaffold
├── core/
│   ├── model/                    # Pure Kotlin domain models (no Android deps)
│   ├── database/                 # Room DB, entities, DAOs, migrations, schemas/
│   ├── data/                     # Repositories (interfaces + implementations), use cases
│   ├── designsystem/             # Theme, reusable components (reorder wrapper, EmptyState, ConfirmDialog …)
│   ├── ui/                       # Shared non-design UI helpers (snackbar/undo controller, preview data)
│   └── testing/                  # Fakes, test rules, test data builders
├── feature/
│   ├── lists/                    # Lists screen + New list sheet
│   ├── editor/                   # Shared checklist editor (list mode & template mode)
│   ├── templates/                # Templates screen
│   └── archive/                  # Archive screen
├── baselineprofile/              # planned
└── .github/workflows/ci.yml
```

### 2.1 Dependency rules

```
app ──► feature:* ──► core:data ──► core:database ──► core:model
              │            └──────────────────────────► core:model
              ├──► core:designsystem
              └──► core:ui
```

- `feature:*` modules MUST NOT depend on each other. Cross-feature navigation goes through route objects that `app` wires up. Each feature exposes `fun NavGraphBuilder.xxxScreen(...)` and `fun NavController.navigateToXxx(...)`.
- `feature:*` MUST NOT depend on `core:database`. Only `core:data` sees Room entities.
- `core:model` is a pure Kotlin/JVM module.
- These rules are enforced by the module graph itself, and by a Gradle check (for example `dependency-analysis` or a simple custom task) in CI.

The editor is one feature module with a `mode: List | Template` parameter.
This keeps a single implementation of the Keep-style interactions (T-4).

---

## 3. Architecture

### 3.1 Layers

| Layer | Contains | Rules |
|---|---|---|
| UI | Composables (stateless where possible), `ScreenRoute` composables that collect a ViewModel | Screens take `UiState` + lambdas. Only the `*Route` composable knows about the ViewModel. |
| Presentation | `@HiltViewModel` classes | Expose a single `StateFlow<XxxUiState>` built with `stateIn(viewModelScope, WhileSubscribed(5_000), initial)`. Take user intents as functions (`onItemChecked(id, checked)`). One-off events (snackbars) go through a `Channel`/`SharedFlow` collected with `LaunchedEffect`, or are modeled as state that is consumed. |
| Domain | Use cases in `core:data/.../domain` | Only for logic shared or non-trivial: `CreateListFromTemplatesUseCase`, `MoveItemUseCase`, `UncheckAllUseCase`. Single `operator fun invoke`. |
| Data | Repository interfaces + `Offline*Repository` implementations | Return `Flow<T>` for reads and `suspend` functions for writes. Map entities to models at this boundary. Multi-row writes run in `withTransaction`. |

### 3.2 State and process death

- UI state comes from Room flows, so the database is the source of truth.
- **Text editing:** the text currently being typed lives in Compose `TextFieldState` (or `TextFieldValue`) owned by the ViewModel, keyed by item ID. Changes are written to Room **debounced (300 ms)** and are flushed immediately on focus change, `onStop` (via `Lifecycle`), and navigation away. This prevents a write per keystroke and avoids cursor jumps from Room round trips (E-22).
- The focused item ID and the pending "focus this new item" request go in `SavedStateHandle`.
- The undo history (§6.5) is held in the ViewModel. It is fine for it to be lost on process death.

### 3.3 Threading

- Room DAOs are `suspend` or `Flow`-returning. No `allowMainThreadQueries`.
- Inject dispatchers with a `@Dispatcher(IO)` qualifier, never hard-coded, so tests can replace them.

---

## 4. Data model

### 4.1 Domain models (`core:model`)

```kotlin
data class PackingList(
    val id: Long,
    val name: String,
    val items: List<ListItem>,          // ordered by position
    val isArchived: Boolean,
    val checkedSectionExpanded: Boolean,
    val createdAt: Instant,
    val updatedAt: Instant,
    val archivedAt: Instant?,
)
data class ListItem(val id: Long, val text: String, val isChecked: Boolean, val position: Int,
                    val quantity: Int? = null,                 // null = no quantity (Q-1)
                    val type: ItemType = ItemType.PACK)        // §4.7; to-dos have no quantity

enum class ItemType { TODO, PACK }                             // declaration order = display order

data class Template(val id: Long, val name: String, val position: Int, val items: List<TemplateItem>)
data class TemplateItem(val id: Long, val text: String, val position: Int,
                        val quantity: QuantityRule? = null, val type: ItemType = ItemType.PACK)

/** Product spec §4.6. Resolved into a plain number when a list is created, never stored on lists. */
sealed interface QuantityRule {
    data class Fixed(val count: Int) : QuantityRule
    data class PerDay(val max: Int) : QuantityRule      // 1 per day, up to max
    fun resolve(days: Int): Int
}

/** Fri–Sun is 2 days; a same-day trip, like no dates, is 1 day (Q-7). */
data class TripDates(val start: LocalDate, val end: LocalDate) { val days: Int }

data class ListSummary(val id: Long, val name: String, val checkedCount: Int, val totalCount: Int,
                       val previewItems: List<ItemPreview>, val updatedAt: Instant, val archivedAt: Instant?,
                       val tripDates: TripDates?,
                       val openTodoCount: Int)   // counts, preview and "Packed" cover packing items only (TD-11)
```

`PackingList` also has `tripDates: TripDates?`. Quantities are limited to 1–99 (`QuantityLimits`).
Dates are `java.time.LocalDate`, available from minSdk 26.

Use `kotlin.time.Instant` (or `kotlinx-datetime`), with a `Clock` injected for tests.

### 4.2 Room schema (`core:database`)

```
packing_list
  id               INTEGER PK AUTOINCREMENT
  name             TEXT NOT NULL DEFAULT ''
  created_at       INTEGER NOT NULL      -- epoch millis
  updated_at       INTEGER NOT NULL
  archived_at      INTEGER NULL          -- null = active
  checked_expanded INTEGER NOT NULL DEFAULT 1
  trip_start       INTEGER NULL          -- epoch day; both null = no dates (v2)
  trip_end         INTEGER NULL          -- epoch day (v2)
  INDEX(archived_at, updated_at)

list_item
  id          INTEGER PK AUTOINCREMENT
  list_id     INTEGER NOT NULL REFERENCES packing_list(id) ON DELETE CASCADE
  text        TEXT NOT NULL
  is_checked  INTEGER NOT NULL DEFAULT 0
  position    INTEGER NOT NULL          -- global order within the list (checked + unchecked)
  quantity    INTEGER NULL              -- null = no quantity (v2); always null for to-dos
  type        TEXT NOT NULL DEFAULT 'PACK'  -- 'PACK' | 'TODO' (v3)
  INDEX(list_id, position)

template
  id          INTEGER PK AUTOINCREMENT
  name        TEXT NOT NULL DEFAULT ''
  position    INTEGER NOT NULL          -- template order
  created_at  INTEGER NOT NULL
  updated_at  INTEGER NOT NULL
  INDEX(position)

template_item
  id           INTEGER PK AUTOINCREMENT
  template_id  INTEGER NOT NULL REFERENCES template(id) ON DELETE CASCADE
  text           TEXT NOT NULL
  position       INTEGER NOT NULL
  quantity_kind  TEXT NULL             -- 'FIXED' | 'PER_DAY'; null = no quantity (v2)
  quantity_value INTEGER NULL          -- the fixed count, or the per-day maximum (v2)
  type           TEXT NOT NULL DEFAULT 'PACK'  -- 'PACK' | 'TODO' (v3)
  INDEX(template_id, position)
```

- `exportSchema = true`. Schemas are committed under `core/database/schemas/`.
- Every schema change needs a version bump and an `AutoMigration`, or a manual `Migration` with a test (§9). **Destructive fallback is forbidden.**
- **Version history.** 1: initial schema. 2: item quantities and trip dates, as nullable columns only (`AutoMigration(1, 2)`). 3: item type, a NOT NULL column with default `'PACK'`, so every existing item becomes a packing item and no row is rewritten (`AutoMigration(2, 3)`). `MigrationTest` covers 1 → 2, 2 → 3 and 1 → 3 (an install still on 0.1.x updates straight to v3).
- Quantity kinds and item types are stored as stable strings, never enum ordinals; an unknown type reads as `PACK`.
- `setType(id, 'TODO')` also clears the item's quantity in the same statement (TD-8). Values the mappers cannot read (an unknown kind, a value outside 1–99, a half-set or reversed date pair) read as "no quantity" or "no dates", so a bad row never crashes the app.
- Any write to a list or its items updates `packing_list.updated_at` in the same transaction.
- First-launch seeding (T-9) runs through a `RoomDatabase.Callback.onCreate`, so it can only happen once.

### 4.3 Repositories (`core:data`)

```kotlin
interface PackingListRepository {
    fun observeActiveSummaries(): Flow<List<ListSummary>>
    fun observeArchivedSummaries(): Flow<List<ListSummary>>
    fun observeList(id: Long): Flow<PackingList?>
    suspend fun createList(name: String, itemTexts: List<String>): Long
    suspend fun rename(id: Long, name: String)
    suspend fun setArchived(ids: Set<Long>, archived: Boolean)
    suspend fun delete(ids: Set<Long>)
    suspend fun duplicate(id: Long, uncheckAll: Boolean = true): Long
    suspend fun setCheckedSectionExpanded(id: Long, expanded: Boolean)

    suspend fun insertItems(listId: Long, afterItemId: Long?, texts: List<String>): List<Long>
    suspend fun updateItemText(itemId: Long, text: String)
    suspend fun setChecked(itemId: Long, checked: Boolean)
    suspend fun setCheckedStates(listId: Long, states: Map<Long, Boolean>) // used by uncheck-all + undo
    suspend fun moveItem(listId: Long, itemId: Long, beforeItemId: Long?)  // null = after last unchecked
    suspend fun deleteItems(listId: Long, itemIds: Set<Long>)
    suspend fun restoreItems(listId: Long, items: List<ListItem>)          // undo
    suspend fun setOrder(listId: Long, orderedItemIds: List<Long>)         // undo/redo of moves
}

interface TemplateRepository {
    fun observeTemplates(): Flow<List<Template>>      // in template order, with items
    fun observeTemplate(id: Long): Flow<Template?>
    suspend fun create(name: String = "", itemTexts: List<String> = emptyList()): Long
    suspend fun rename(id: Long, name: String)
    suspend fun move(id: Long, beforeTemplateId: Long?)
    suspend fun duplicate(id: Long): Long
    suspend fun delete(id: Long)
    // item operations mirror PackingListRepository (insert/update/move/delete/restore)
}
```

---

## 5. Navigation

```kotlin
@Serializable data object ListsDestination
@Serializable data object TemplatesDestination
@Serializable data object ArchiveDestination
// One editor for lists and templates; focusTitle is set for a new, empty checklist (E-14, T-3).
@Serializable data class EditorDestination(val id: Long, val isTemplate: Boolean, val focusTitle: Boolean = false)
```

- The three top-level routes keep their own back stacks (`saveState`/`restoreState`).
- The New list sheet is a `ModalBottomSheet` owned by the Lists screen, not a destination. It creates the list through `CreateListFromTemplatesUseCase`, closes, then navigates to `EditorDestination(newId, isTemplate = false)`.
- The editor reads its arguments from `SavedStateHandle` by name and talks to lists or templates through a small `ChecklistStore` adapter, so the same ViewModel serves both modes.
- Snackbars that must outlive a screen (Archive from the editor, E-43) go through an app-level `SnackbarController` in `core:ui` that the root `Scaffold` observes.

---

## 6. Key algorithms

### 6.1 Item ordering (Keep semantics)

Each list keeps **one global order** (`position`, dense `0..n-1`) over all
items, checked and unchecked. The editor shows
`unchecked = items.filter { !it.isChecked }` and
`checked = items.filter { it.isChecked }`, both sorted by `position`.

- **Check or uncheck** changes only `is_checked`. `position` is untouched, so an unchecked item reappears exactly where it was in the global order (E-3, E-40).
- **Move** (`moveItem(itemId, beforeItemId)`): remove the item from the global order, then insert it directly before `beforeItemId`. If `beforeItemId` is null, insert it directly after the last unchecked item. Then renumber every position densely, `0..n-1`, in one transaction. A list has at most a few hundred rows, so a full renumber is cheap and avoids fractional-index drift.
- **Insert after X** (Enter, E-11): insert directly after X in the global order and renumber. **Add item** (E-10): insert after the last unchecked item.
- The UI applies drag moves optimistically to a local copy during the drag and calls `moveItem` once, on drop (E-34).
- Templates use the same algorithm without the checked state. Template order (`template.position`) uses the same move-and-renumber approach.
- **Types (§4.7).** Every result keeps **all to-dos before all packing items**: each `ItemOrdering` function takes the set of to-do IDs and ends with `normalize`, a stable partition (to-dos first, each type in its own relative order). Moves and inserts stay within the item's type; an anchor of the other type (or none) falls back to "after the last unchecked item of this type", or the start of the type's region. `changeType` removes the item and puts it after the last to-do (→ to-do) or before the first packing item (→ packing item); the repository writes the type and the order in one transaction. Undo of a type change restores the type, then the full previous order with `setOrder`, then any dropped quantity.
- The editor shows unchecked to-dos, unchecked packing items and checked items (to-dos first) as three slices of the same global order, and passes only the dragged item's own section to the drag logic, so a drag can't cross sections (TD-6).

Unit tests MUST cover: move to top, move to bottom, move across interleaved checked items, check → move others → uncheck (product spec scenario 2), uncheck-all restoring the original order, and that every operation (moves to every target, type changes) keeps to-dos first.

### 6.2 Create list from templates (N-6 – N-10)

```kotlin
class CreateListFromTemplatesUseCase(
    private val templates: TemplateRepository,
    private val lists: PackingListRepository,
) {
    suspend operator fun invoke(selectedIds: Set<Long>, name: String): Long {
        val selected = templates.observeTemplates().first()      // already in template order
            .filter { it.id in selectedIds }
        val texts = selected
            .flatMap { t -> t.items.sortedBy { it.position }.map { it.text } }
            .distinctBy(::mergeKey)                               // N-7: first occurrence wins
        val finalName = name.trim().ifEmpty { selected.joinToString(" + ") { it.name.trim() }.trim() }
        return lists.createList(finalName, texts)                 // one transaction
    }
}

/** Key used to detect duplicate items across templates (N-7). */
internal fun mergeKey(text: String): String =
    text.trim().replace(Regex("\\s+"), " ").lowercase(Locale.ROOT)
```

With quantities (§4.6), the use case also takes optional `TripDates`, and
`mergedItems(templates, days)` returns `NewListItem(text, quantity)`s: each
template rule is resolved for the trip (Q-7), and duplicates keep the first
text and position and the largest quantity (Q-8). The list stores the dates
and plain numbers only, so later template edits never change it.

With to-dos (§4.7), `mergedItems` runs once per `ItemType` in declaration order (to-dos first), each
time over all selected templates in template order, so the result is ordered by type, then template
order, then item order (TD-9). Duplicates are merged **per type**; to-dos never get a quantity. The New
list sheet counts packing items and to-dos from the same result (TD-10).

The order comes from template order, never from selection order. Item text is
copied, not referenced (T-6). The merge rule (N-7) lives only in `mergeKey`, and
the New list sheet uses the same function for its live item count (N-4).
Unit tests MUST cover: matches across templates, matches inside one template,
case and whitespace variants, and that the first spelling and position are kept.

### 6.3 Uncheck all (E-40)

1. The ViewModel snapshots `Map<itemId, isChecked>` for the list.
2. It calls `setCheckedStates(listId, all → false)` in one transaction.
3. It pushes an `UndoStep` (§6.5) whose undo calls `setCheckedStates(listId, snapshot)` and whose redo sets all to false, then shows the snackbar "Unchecked *n* items · Undo".

### 6.4 Multi-line paste (E-12)

The item `TextField` uses an input transformation that intercepts inserted
text containing `\n`. The first line stays in the current item; the remaining
non-blank lines go to `insertItems(afterItemId = current)`; focus moves to
the last inserted item.

### 6.5 Undo history (E-50 – E-55)

The editor uses the command pattern. The history is plain Kotlin in
`feature:editor` (no Android dependencies) so it is unit-testable.

```kotlin
interface UndoStep {
    val kind: UndoKind            // enum; the UI maps it to a string resource ("Item deleted")
    suspend fun undo()
    suspend fun redo()
}

class UndoHistory(private val capacity: Int = 50) {
    val canUndo: StateFlow<Boolean>
    val canRedo: StateFlow<Boolean>
    fun push(step: UndoStep)     // clears redo; drops the oldest step above capacity
    suspend fun undo()
    suspend fun redo()
}
```

- Each ViewModel intent that changes data builds a step **before** writing. The step captures what it needs to reverse the change: the previous text, the previous checked states, the deleted `ListItem`s (with positions), or the previous order as a list of IDs. Then it performs the write and pushes the step.
- `undo()`/`redo()` call the normal repository methods (`restoreItems`, `setCheckedStates`, `deleteItems`, `updateItemText`, a `setOrder(listId, ids)` that writes positions from a full ID order). Reverting an order this way is exact, even across checked items.
- **Typing coalescing (E-52):** an `EditTextStep(itemId, before, after)` stays open while the user types in the same field. It closes on a 1 s pause, focus change or any other intent. An open step is first flushed to Room (§3.2), then pushed. The first text typed into an item that was just added (the add step is still the latest) is folded into the add step instead, so one Undo removes the new item (scenario 4). An item added and left blank is discarded together with its add step (E-13).
- Operations run on a single `Mutex` so that a fast undo tap can't interleave with a pending write.
- If an item that a step refers to no longer exists (because it was removed by an earlier undo), the step is a no-op and is discarded.
- The history is scoped to the editor's ViewModel, so it is cleared when the user leaves the editor (E-53).
- Unit tests MUST cover: each step type round-trips (undo then redo gives the original state), coalescing of typing, the capacity limit, redo being cleared by a new change, and product spec scenario 4.

---

## 7. UI implementation notes

- `core:designsystem` provides `PackingListTheme` and the reorder wrapper (`rememberReorderState`, `ReorderableRow`, `dragHandle`/`longPressDragHandle`). Feature modules MUST NOT import `sh.calvin.reorderable` directly. `ChecklistRow` (drag handle, checkbox, text field, delete button) lives in `feature:editor`, its only user.
- Use stable `key = item.id` in `LazyColumn` so animations and focus survive reorders. Use `Modifier.animateItem()`.
- Mark UI state classes `@Immutable` (or use `kotlinx.collections.immutable`) to keep recomposition minimal. Verify with Compose compiler reports in CI (optional job).
- Every screen-level composable has `@Preview`s (light, dark, large font) using fake data from `core:ui`. These previews are also Roborazzi screenshot tests.
- Use `enableEdgeToEdge()` in `MainActivity`; scaffolds handle insets with `Modifier.imePadding()` where the editor needs it.
- No hard-coded strings or dimensions in composables: use `stringResource`, `pluralStringResource` and theme tokens.

---

## 8. Build, tooling and CI

- **Convention plugins** (`build-logic/convention`): `packinglist.android.application`, `.android.library`, `.android.library.compose`, `.android.feature` (applies library + compose + hilt + common feature deps), `.android.room`, `.hilt`, `.jvm.library`. Module build files should be a few lines each.
- **App ID:** `com.packinglist`, from before the app was named Pelipack. It MUST NOT change: Android treats a new app ID as a different app, so users would get a second, empty app and their lists would stay in the old one. Kotlin packages and module names keep the old name too; renaming them changes nothing users see.
- **Build types:** `debug` (applicationIdSuffix `.debug`) and `release` (R8 full mode, shrinkResources; baseline profile once the module exists). Release signing reads the key from a gitignored `keystore.properties` at the repository root (`storeFile`, `storePassword`, `keyAlias`, `keyPassword`) or from the environment variables `PACKINGLIST_KEYSTORE`, `PACKINGLIST_KEYSTORE_PASSWORD`, `PACKINGLIST_KEY_ALIAS` and `PACKINGLIST_KEY_PASSWORD`; **never** from committed files. Without them the release APK is unsigned. Every release MUST be signed with the same key: Android refuses an update signed with another key, and the only way out is to uninstall, which deletes the user's data.
- **Versioning:** `versionName` is semantic (`1.2.0`); `versionCode` increases with every release and never goes down. Keep `CHANGELOG.md` up to date.
- **CI** (`.github/workflows/ci.yml`, on every PR and push to `main`):
  1. `./gradlew ktlintCheck detekt`
  2. `./gradlew lint` (warnings as errors, with a baseline only if strictly needed)
  3. `./gradlew test` (unit + Robolectric)
  4. `./gradlew verifyRoborazziDebug` (screenshot tests)
  5. `./gradlew assembleRelease` (builds with R8 to catch keep-rule problems)
  6. In a parallel `device-tests` job: the end-to-end tests on emulators at API 26 (minSdk) and API 35 (`./gradlew :app:connectedDebugAndroidTest`).
  7. Planned: baseline profile generation (nightly).
- Gradle configuration cache and build cache are enabled.

---

## 9. Testing strategy

| Level | Location | What |
|---|---|---|
| Unit (JVM) | `*/src/test` | Use cases, ordering algorithm (§6.1), ViewModels (with fake repositories from `core:testing`, `MainDispatcherRule`, Turbine). |
| DAO / repository | `core:database/src/test` (Robolectric) or `androidTest` | Every DAO query; cascade deletes; `updated_at` bumps; transactions are atomic. |
| Migration | `core:database/src/test` (Robolectric, so `./gradlew test` and CI run it) | `MigrationTestHelper` for every schema version from 1 to current: build the old schema with real rows, migrate, validate, and read every row back through the DAOs. The exported schemas are test assets. |
| UI (Compose) | `feature:*/src/test` (Robolectric) | Screen behavior from the acceptance scenarios: check/uncheck movement, Enter creates an item, Backspace deletes an empty one, uncheck all + undo, picker ordering. |
| Screenshot | Roborazzi | Each screen in light, dark and 200% font. |
| End-to-end | `app/src/sharedTest` (runs as Robolectric `test` and device `androidTest`) | The real app with Hilt and an on-disk Room database, fresh per test, driven through visible text and accessibility labels (`PackingListRobot`). Covers acceptance scenarios 1–4 and 6–8 plus key L-, N-, E-, T- and A- requirements. Scenario 5 (process death) needs a device and is not automated yet. |

Rules:
- Use **fakes, not mocks**, for repositories. Fakes live in `core:testing`.
- Every bug fix comes with a test that fails without the fix.
- Coverage is not a gate, but `core:data` domain logic should be close to fully covered.

---

## 10. Delivery milestones

| # | Milestone | Contents |
|---|---|---|
| M0 | Skeleton | Modules, convention plugins, theme, CI green, empty screens, navigation. |
| M1 | Lists & editor | Room schema v1, Lists screen, list editor (E-1 – E-34), autosave. |
| M2 | Bulk & undo | Uncheck all, undo/redo history, archive/delete from editor. |
| M3 | Templates | Templates screen + reorder, template editor (reusing the editor), seeding. |
| M4 | New list flow | Picker sheet, `CreateListFromTemplatesUseCase`, save as template. |
| M5 | Archive | Archive screen, read-only editor mode, unarchive, duplicate. |
| M6 | Polish & release | Accessibility pass, screenshots, baseline profile, Play listing, 1.0.0. |

---

## 11. Architecture Decision Records

Record significant decisions in `docs/adr/` using the short Nygard format
(Context / Decision / Consequences). Start with:

- ADR-0001: Single global item order with dense renumbering (§6.1).
- ADR-0002: Lists from templates are copies, not references (T-6).
- ADR-0003: Shared editor module for lists and templates.
- ADR-0004: Local-only storage with no network permission in v1.
- ADR-0005: Quantity rules are resolved when a list is created, not stored on lists.
- ADR-0006: Item type as a column, with to-dos first in the one global order.
