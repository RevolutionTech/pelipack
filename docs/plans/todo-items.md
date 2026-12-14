# Plan: to-do items

Status: **proposal, not started.** Once the decisions in §2 are settled, the requirements in §3 go
into `product-spec.md` and the design in §4 into `technical-spec.md`, and this file is deleted.

## 1. Goal

A list or template item is either a **packing item** (the default, as today) or a **to-do**:
something to do before leaving, such as "Renew passport" or "Water the plants".

- To-dos come **first**, in lists and in templates.
- A new list is ordered by **item type, then template order, then each template's own order**.
  With templates A = [a1, todo-a] and B = [b1, todo-b], a list from both is
  [todo-a, todo-b, a1, b1].
- To-dos are treated slightly differently from packing items. §2 proposes how.

## 2. Decisions to confirm

Each has a recommendation, which the rest of this plan assumes.

| # | Question | Recommendation |
|---|---|---|
| TD-D1 | How do to-dos look in the editor? | A **"To do" section** above the packing items, with a heading, the same rows and checkboxes, and its own **"Add to-do"** row. The section is shown only when the checklist has to-dos, so lists without them look exactly as they do today. The packing items get a **"Pack"** heading only when there are to-dos. |
| TD-D2 | How does the user add the first to-do, or turn an item into one? | **"Add to-do"** in the editor's overflow menu adds an empty to-do and focuses it. The focused item shows an **item menu** (⋮) with **"Make to-do"** or **"Make packing item"**, also offered as TalkBack actions. A converted to-do goes to the end of the to-dos; a converted packing item goes to the top of the packing items. |
| TD-D3 | Can an item be dragged between the two sections? | **No.** Dragging reorders within a section, as checked and unchecked items already work. Changing type is an explicit action (TD-D2), so a drag can't change type by accident. |
| TD-D4 | Where do checked to-dos go? | Into the existing **checked section** at the bottom (E-2), above checked packing items. That keeps one "*n* checked items" header and Keep's behavior. Unchecking returns a to-do to its place among the to-dos. |
| TD-D5 | Do to-dos have quantities? | **No.** The quantity button and sheet are hidden for to-dos. Making a packing item with a quantity a to-do **drops the quantity**; Undo restores both. |
| TD-D6 | How do list cards count to-dos? | "*n* of *m* packed" and the **Packed** state (L-2, L-3) count **packing items only**. A list with open to-dos shows a second line, "*k* to-dos left". The preview shows unchecked packing items, as now. |
| TD-D7 | Is a to-do a duplicate of a packing item with the same text (N-7)? | **No.** Duplicates are merged **per type**: two "Book taxi" to-dos merge, but a "Passport" to-do (renew it) and a "Passport" packing item stay separate. |
| TD-D8 | Seeded templates? | **International** gets two to-dos: "Check passport expiry" and "Tell your bank you're travelling", so new users see the feature. Existing installs are not changed. |

## 3. Product requirements (draft for product spec §4.7)

| ID | Requirement |
|---|---|
| TD-1 | Every list and template item has a **type**: packing item (default) or to-do. Existing items, and items added with "Add item", are packing items. |
| TD-2 | In the list and template editors, to-dos MUST appear **before** packing items, in a **"To do"** section with a heading. The section, and the "Pack" heading over packing items, are shown only when there is at least one to-do (TD-D1). |
| TD-3 | The To do section MUST have an **"Add to-do"** row, and the overflow menu MUST offer **"Add to-do"**, which adds an empty to-do at the end of the unchecked to-dos and focuses it (like E-10). |
| TD-4 | The focused item MUST offer **"Make to-do"** / **"Make packing item"** through an item menu (⋮) and as TalkBack actions. This is an undoable step (E-52). |
| TD-5 | Enter, splitting and multi-line paste (E-11, E-12) create items of the **same type** as the item they start in. |
| TD-6 | Drag and the TalkBack move actions (E-30 – E-33, T-2) reorder only **within** a section. "Move to top" in the packing section means the top of the packing items. |
| TD-7 | Checked to-dos go to the checked section, above checked packing items, and return to their place among the to-dos when unchecked (E-3). **Uncheck all** (E-40) unchecks both types. |
| TD-8 | To-dos have **no quantity** (TD-D5). |
| TD-9 | **Creating a list** (N-6): items are ordered by **type** (to-dos first), then **template order**, then each template's own order. Duplicates are merged per type (TD-D7); the first occurrence keeps its text and position within its type. |
| TD-10 | The New list sheet summary (N-4) counts both types: "12 items and 2 to-dos from 2 templates". |
| TD-11 | List cards: progress and the Packed state count packing items only; open to-dos show as "*k* to-dos left" (TD-D6). |
| TD-12 | Types are kept by Duplicate (E-45, A-5), Save as template (E-42), Undo/Redo, and restore after delete (E-50). Archived lists show both sections read-only (A-2). |
| TD-13 | TalkBack announces the section headings. Rows read as today: the heading says which section the user is in. |

New acceptance scenarios:

1. **Type first, then template order.** Templates in order: Essentials = [Phone, *to-do* Charge power bank],
   International = [Passport, *to-do* Check passport expiry]. A list from International and Essentials shows
   To do: [Charge power bank, Check passport expiry], then Pack: [Phone, Passport].
2. **Converting.** In that list the user makes "Passport" a to-do. It appears last in the To do section.
   Undo puts it back exactly where it was, after "Phone" (§4.3).
3. **Checking.** The user checks "Check passport expiry". It moves to the checked section. The card still
   says "0 of 2 packed" and now "1 to-do left".
4. **Merge per type.** Two templates both have the to-do "Book taxi", and one has the packing item "Book".
   The new list has one "Book taxi" to-do and the "Book" packing item.

## 4. Technical design

### 4.1 Domain (`core:model`)

```kotlin
enum class ItemType { PACK, TODO }   // stored as stable strings, never ordinals

data class ListItem(..., val type: ItemType = ItemType.PACK)
data class TemplateItem(..., val type: ItemType = ItemType.PACK)
data class NewListItem(..., val type: ItemType = ItemType.PACK)
data class NewTemplateItem(..., val type: ItemType = ItemType.PACK)
data class ListSummary(..., val openTodoCount: Int)   // checkedCount/totalCount become packing-only
```

### 4.2 Database: version 2 → 3

```
list_item      + type  TEXT NOT NULL DEFAULT 'PACK'   -- 'PACK' | 'TODO'
template_item  + type  TEXT NOT NULL DEFAULT 'PACK'
```

- `@ColumnInfo(defaultValue = "PACK")` and `@AutoMigration(from = 2, to = 3)`: SQLite adds a NOT NULL
  column with a default in place, so every existing item becomes a packing item and no row is rewritten.
- `MigrationTest` gains **2 → 3** and **1 → 3** cases. The second matters because an install still on
  0.1.x updates straight to this version.
- Unknown type strings read as `PACK`, so a bad row never crashes the app.

### 4.3 Ordering (`ItemOrdering`, technical spec §6.1)

**Invariant: positions stay one dense global order in which every to-do comes before every packing
item.** Checked and unchecked items stay mixed within each type, as today.

Because of this invariant, everything that reads items sorted by `position` (cards, duplicate, save as
template, the editor's sections) gets the right order with no changes. Only the code that writes
positions needs to know about types:

- `insertAfter(…, afterId = null)` appends after the last unchecked item **of the new item's type**.
  `insertBefore` and `insertAfter` with an anchor already stay within the anchor's type.
- `move` clamps the target to the moved item's own section.
- New `changeType(order, itemId, newType, types, checked)` removes the item, then puts it after the last
  to-do (→ to-do) or before the first packing item (→ packing). The repository writes the type and the
  order in one transaction. Undo restores the type with the previous full order through `setOrder`, so
  the item returns to exactly where it was.
- `restore` (undo of delete) keeps working: restored positions came from a valid order.

The existing ordering unit tests stay; new tests check the invariant after every operation, using
random sequences of inserts, moves, checks and type changes.

### 4.4 Creating a list (`mergedItems`, technical spec §6.2)

```kotlin
fun mergedItems(templates: List<Template>, days: Int): List<NewListItem> =
    ItemType.entries.flatMap { type ->            // TODO first, then PACK (TD-9)
        merge(templates, days) { it.type == type } // template order, then item order; key = mergeKey(text)
    }
```

The merge key includes the type, because it is applied per type (TD-D7). The quantity rules (Q-7, Q-8)
apply to packing items only.

### 4.5 Repositories and editor

- `insertItems`/`insertItemsBefore` take the type (default `PACK`). Add `setItemType(itemId, type)`, which
  clears a list item's quantity (TD-D5). Duplicate, restore and save as template copy the type.
- `ChecklistItem`/`EditorItem` get `type`; `EditorUiState` splits into `todoItems`, `uncheckedItems` and
  `checkedItems` (to-dos first).
- New intents: `onAddTodo()`, and `onItemTypeChange(itemId, type)` with a `TYPE` undo step. `splitItem`
  passes the source item's type (TD-5).
- `EditorScreen`: the To do section (heading, rows, "Add to-do") before the packing items. Reordering
  passes only the section's IDs, so a drag can't cross sections. The item menu (⋮) goes on the focused
  row next to delete. Its menu also holds the item-type action. The quantity button is hidden for to-dos.
- The robot's `checklist()` also reports which section each item is in.

### 4.6 Lists and New list sheet

- `ListSummary` counts packing items for progress and adds `openTodoCount` (TD-11).
- The New list summary uses plurals for both counts (TD-10).

## 5. Delivery steps

Each step is one commit, and CI stays green after each.

1. **Schema and domain:** `ItemType`, migration 2→3 with tests (including 1→3), entities and mappers.
2. **Ordering:** `ItemOrdering` changes with the invariant tests; repositories and fakes, including
   `setItemType`.
3. **Creation:** type-first `mergedItems`, the summary counts, and seeds (TD-D8).
4. **Editor:** sections, Add to-do, item menu, type undo, Enter/paste types, per-section dragging,
   TalkBack.
5. **Cards and read-only views:** packing-only progress, "*k* to-dos left", the archive.
6. **Docs and release:** product spec §4.7 and scenarios, technical spec §4.2, §6.1 and §6.2, ADR-0006
   (to-dos are ordered by keeping positions type-sorted), changelog, version 0.3.0.

## 6. Testing

- **Migration:** 2→3 and 1→3 keep every row and position; every item reads as a packing item.
- **Unit:**
  - Ordering invariant tests (§4.3).
  - `mergedItems`: type first, template order, per-type merging, quantities only on packing items.
  - Summary counts.
- **ViewModel:**
  - Adding a to-do and converting an item, then undo and redo (the order restores exactly).
  - Enter in a to-do makes a to-do.
  - Drag can't cross sections.
  - Converting drops the quantity, and undo restores it.
- **End-to-end:** the four scenarios above. Also, in a template: Add to-do, then a list created from the
  template.
- **Screenshots:**
  - A list with both sections, including checked to-dos.
  - A template with to-dos.
  - A card with "to-dos left".
  - The item menu.

## 7. Risks

- **Ordering bugs.** Every write path must keep the invariant. The randomized invariant test is the
  safety net, and there is only one ordering module to change.
- **Two migrations in a row.** Users on 0.1.x jump from version 1 to 3; the 1→3 test covers that path.
- **Editor complexity.** The editor already has three regions (unchecked, add row, checked). Adding a
  section adds focus and scroll cases: Enter on the last to-do, Backspace on the first packing item
  (E-23 should not jump into the to-dos), and auto-scroll offsets. Each gets a test.

## 8. Out of scope

- Due dates or reminders for to-dos (product spec §1.2 still excludes reminders).
- More item types or user-defined sections or categories.
- Showing to-dos on their own screen or across lists.
