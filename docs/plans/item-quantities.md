# Plan: item quantities

Status: **agreed, not started.** The decisions in §2 are settled. As the work lands, the requirements in §3 go
into `product-spec.md` and the design in §4 into `technical-spec.md`, and this file is deleted.

## 1. Goal

Items can carry a quantity ("Socks ×4").

- In a **template**, an item's quantity is a **rule**: either a fixed number ("×2") or **1 per day, up to
  a maximum** ("1 per day, max 7").
- When a **list** is created, the user can give **trip dates**. Each template rule is turned into a plain
  number for that trip. Without dates the trip counts as **one day**. The dates stay editable on the
  list, but changing them never changes its items.
- In a **list**, a quantity is just a number the user can change. It is a copy (T-6): editing the
  template or the dates later does not change it.

## 2. Decisions

| # | Question | Decision |
|---|---|---|
| QD-1 | How are days counted for a date range? | **The days between the dates, not counting both ends**: Fri 12 – Sun 14 = 2 days. A same-day trip counts as 1 day, the same as no dates, so the count is never 0. |
| QD-2 | When templates are merged (N-7) and both have the item, which quantity is kept? | The **largest** resolved quantity. Text and position still come from the first occurrence. Summing would double-pack ("Socks" in Essentials and Beach), and "first wins" can silently pack too little. A quantity beats no quantity. |
| QD-3 | Is the per-day maximum required? | **Yes**, as you described, defaulting to 7 when the user switches an item to "per day". |
| QD-4 | Is "no quantity" different from "×1"? | **Yes.** Most items (passport, phone) need no number, and showing "×1" everywhere would be noise. Quantity is optional on every item; a per-day rule on a 1-day trip shows "×1". |
| QD-5 | Store the trip dates on the list? | **Yes**, shown under the list title and on its card, and **editable** in the list editor. They only set quantities when the list is created: editing them later never changes the list's items. |
| QD-6 | Can an item be partly packed ("2 of 4 socks")? | **No.** An item is checked or not, as today. |

## 3. Product requirements (draft for product spec §4.6)

| ID | Requirement |
|---|---|
| Q-1 | Any list or template item MAY have a quantity. Items without one look exactly as they do today. |
| Q-2 | A **list item's** quantity is a whole number from 1 to 99. It is shown after the text as "×n", struck through with the text when checked. |
| Q-3 | A **template item's** quantity is either **Fixed** (1–99, shown "×n") or **Per day** with a maximum (1–99, shown "1 per day, max n"). |
| Q-4 | The focused item MUST show a **quantity button** next to its delete button (E-24). It opens a small sheet: for lists, a − / number / + stepper and "Remove quantity"; for templates, a Fixed / Per day choice plus the stepper (labelled "Quantity" or "Maximum"). The number can also be typed. Text editing stays inline (E-20). |
| Q-5 | Changing a quantity is an **undoable step** (E-52). Repeated stepper taps within one second make one step, like typing. |
| Q-6 | The New list sheet MUST have an optional **Trip dates** field that opens a date range picker. When set it shows the range and the day count ("12–14 Jun · 2 days") with a clear button. |
| Q-7 | On creation, each item's quantity is: Fixed n → n; Per day with max m → min(days, m); none → none. **days** is the number of days from the start date to the end date, at least 1 (QD-1), or **1** if no dates are given. |
| Q-8 | Merging (N-7) keeps the first item's text and position and the **largest** quantity among the duplicates (QD-2). |
| Q-9 | A list with dates SHOULD show them under its title and on its list card. |
| Q-9a | In the list editor, the user MUST be able to set, change or clear the trip dates (tap the dates line, or "Add trip dates" in the overflow menu when there are none), using the same date range picker. This is an undoable step (E-52) and counts as a change to the list (L-1). It MUST NOT change any item or quantity. Archived lists show the dates read-only (A-2). |
| Q-10 | Quantities are kept by Duplicate (E-45, A-5), Undo/Redo (E-55), Enter-split (the original item keeps its quantity; the new item has none), and **Save as template** (E-42), where a list quantity n becomes Fixed n. Pasted lines get no quantity. |
| Q-11 | Archived lists show quantities read-only (A-2). |
| Q-12 | TalkBack reads the quantity with the item: "Socks, 4", "Socks, 1 per day, maximum 7". The focused item offers custom actions **Increase quantity** and **Decrease quantity**. |
| Q-13 | Seeded templates (T-9): "Change of clothes" in Essentials becomes **1 per day, max 7**, so new users see the feature. Existing installs are not changed. |

New acceptance scenarios:

1. **Per-day quantity.** Template Essentials has "Socks: 1 per day, max 7" and "Charger ×1". The user creates
   a list for Fri 12 – Sun 14 Jun. The list shows "Socks ×2" and "Charger ×1". The same list without dates,
   or for a same-day trip, shows "Socks ×1". A 10-day trip shows "Socks ×7".
2. **Merge.** Essentials has "Socks: 1 per day, max 7", Beach has "socks ×5". A 3-day trip from both gives
   one "Socks ×5" item in Essentials' position.
3. **Copy.** After creating the list, the user changes the template to "Socks ×5". The list still shows ×2.
4. **Editing dates.** In that list the user changes the dates to Fri 12 – Fri 19 Jun. The header shows the
   new dates and "Socks ×2" is unchanged. Undo restores the old dates.

## 4. Technical design

### 4.1 Domain (`core:model`)

```kotlin
/** How a template item's quantity is worked out for a trip. */
sealed interface QuantityRule {
    data class Fixed(val count: Int) : QuantityRule
    data class PerDay(val max: Int) : QuantityRule   // 1 per day, up to max

    fun resolve(days: Int): Int = when (this) {
        is Fixed -> count
        is PerDay -> minOf(days, max)
    }
}

/** Trip dates. Fri–Sun is 2 days; a same-day trip is 1 (QD-1). */
data class TripDates(val start: LocalDate, val end: LocalDate) {
    init { require(!end.isBefore(start)) }
    val days: Int get() = ChronoUnit.DAYS.between(start, end).toInt().coerceAtLeast(1)
}

data class TemplateItem(..., val quantity: QuantityRule? = null)
data class ListItem(..., val quantity: Int? = null)
data class PackingList(..., val tripDates: TripDates? = null)
```

`QuantityLimits` (1–99) joins `ContentLimits`. Use `java.time.LocalDate`, which is available from
minSdk 26.

### 4.2 Database: version 1 → 2

This is the app's **first migration**, and it runs on your phone, so it gets the most testing (§6).

```
list_item      + quantity       INTEGER NULL
template_item  + quantity_kind  TEXT NULL      -- 'FIXED' | 'PER_DAY'; null = no quantity
               + quantity_value INTEGER NULL   -- the count (FIXED) or the maximum (PER_DAY)
packing_list   + trip_start     INTEGER NULL   -- epoch day
               + trip_end       INTEGER NULL
```

- Only nullable columns are added, so a Room `@AutoMigration(from = 1, to = 2)` is enough. Existing rows
  read as "no quantity, no dates". Export and commit `schemas/2.json`.
- The rule is stored as two columns, not as one encoded string, so it can be read and validated in SQL.
  A future "n per day" only needs one more column. Kind codes are stable strings, never enum ordinals.
- Mappers reject inconsistent rows (a kind without a value, or a value out of range) by treating them as
  "no quantity", so the app never crashes on a bad row.

### 4.3 Data (`core:data`)

- `CreateListFromTemplatesUseCase(selectedIds, name, tripDates: TripDates?)`. `mergedItemTexts` becomes
  `mergedItems(templates, days): List<NewItem>`, with `NewItem(text, quantity: Int?)`. It applies Q-7 and
  then Q-8 in one pass, keyed by `mergeKey`.
- `PackingListRepository.createList(name, items: List<NewItem>, tripDates)`; `setItemQuantity(itemId, Int?)`;
  `setTripDates(listId, TripDates?)`, which writes only the list row (QD-5).
- `TemplateRepository.setItemQuantity(itemId, QuantityRule?)`.
- `duplicate`, `restoreItems` and the save-as-template path copy the new fields. Today they copy only text,
  so this is where quantities would most easily be lost.
- The New list sheet's summary (N-4) still uses `mergedItems` for its count, so counting and creating
  follow the same rule.

### 4.4 Editor (`feature:editor`)

- `EditorItem` gets `quantity: QuantityRule?`. List items are always `Fixed`, so one type serves both
  editors (ADR-0003). `ChecklistStore` gets `setQuantity(itemId, QuantityRule?)`. The list adapter maps
  `Fixed(n)` ↔ `n` and rejects `PerDay`.
- A new undo command, `SetQuantity(itemId, before, after)`, merges steps within one second (Q-5), like the
  text-edit debounce.
- `LineSplit`/`splitItem`: the kept item keeps its quantity, and items created by the split have none
  (Q-10). Restore-after-delete (E-50) carries the quantity.
- UI: a trailing `QuantityChip` on each row and a `QuantityButton` on the focused row. The sheet is a
  stateless `QuantitySheet(mode = List | Template)` with previews and Roborazzi screenshots. Plurals and
  "×" formatting come from string resources (RTL and localization, §7.3).

### 4.5 New list sheet (`feature:lists`)

- "Trip dates" row → Material 3 `DateRangePicker` in a dialog. The picker returns **UTC** millis: convert
  with `ZoneOffset.UTC`, not the device time zone, or dates shift by a day in some zones. This needs a
  dedicated test.
- The selected dates are kept in `SavedStateHandle` (process death, §7.4).
- The summary adds the day count: "24 items from 2 templates · 2 days".
- The picker dialog lives in `core:ui` so the list editor reuses it (Q-9a).

### 4.6 Editing dates in the list editor

- `EditorUiState` gets `tripDates`, shown as a line under the title (lists only, not templates).
- `ChecklistStore` gets `setTripDates`, with a no-op template adapter. A new undo command,
  `SetTripDates(before, after)`, covers Q-9a.
- A test checks that editing dates leaves every item, quantity and position unchanged.

### 4.7 Lists and Archive

`ListSummary` gets `tripDates`. Cards show "12–14 Jun" when set. Preview lines include "×n".

## 5. Delivery steps

Each step is one commit and keeps CI green.

1. **Schema and domain:** model types, migration 1→2 with its test, entities and mappers. No visible change.
2. **Repositories:** quantity setters, `NewItem`, copying in duplicate/restore/save-as-template, fakes in
   `core:testing`.
3. **Creation:** `TripDates`, `mergedItems` with Q-7/Q-8, use case and New list sheet date picker. Lists
   now receive quantities, which aren't displayed yet.
4. **List editor:** chip, quantity sheet (list mode), undo command, TalkBack actions, read-only archive.
5. **Template editor:** rule sheet (Fixed / Per day), template chips.
6. **Dates in the editor, cards and seeds:** Q-9, Q-9a, Q-13, preview lines.
7. **Docs and release:** product spec §4.6 and scenarios, technical spec §4 and §6.2, ADR-0005 (quantity
   rules are resolved at creation, not stored on lists), changelog, version 0.2.0.

## 6. Testing

- **Migration (most important):** add `core:database/src/androidTest` with `MigrationTestHelper`. Create a
  v1 database with lists, checked items and templates; migrate to v2; check that every row and position is
  unchanged and that the new columns are null. Also run it under Robolectric so `./gradlew test` covers it.
  Before release, install 0.2.0 over 0.1.1 on a device that has data, as you will.
- **Unit:**
  - `QuantityRule.resolve` (below, at and above the maximum).
  - `TripDates.days`: Fri–Sun is 2, same day is 1, month and year boundaries, DST change days.
  - `mergedItems` (largest wins, quantity beats none, first text and position kept).
  - UTC conversion of picker dates.
- **ViewModel:** set/change/clear trip dates without touching items, undo of a date change; set/clear quantity, stepper coalescing into one undo step, undo/redo, split keeps quantity,
  delete + undo restores it, save-as-template converts to Fixed.
- **End-to-end** (`app/src/sharedTest`): the four acceptance scenarios above, plus editing a quantity in
  a list and undoing it. The robot gets `setQuantity(item, n)` and `pickTripDates(start, end)`.
- **Screenshots:** rows with and without quantities, checked rows, the quantity sheet in both modes, and
  the New list sheet with dates, in light, dark and large-font variants.

## 7. Risks

- **Data loss on upgrade.** This is the first schema change. It is limited to adding nullable columns with
  an AutoMigration, covered by the migration test, and destructive fallback stays forbidden.
- **Time zones.** Date pickers in UTC versus `LocalDate` is a classic off-by-one bug; see §4.5.
- **Row clutter.** The quantity chip must not squeeze long item text. Text wraps and the chip stays
  aligned to the end; check this at 200% font size.

## 8. Out of scope (future ideas)

- Rates other than 1 per day ("2 per day").
- Recalculating quantities when a list's dates change (ruled out by QD-5, not just deferred).
- Parsing quantities from typed text ("Socks x3").
- Partly packed items (QD-6).
- Per-person quantities for group trips.
