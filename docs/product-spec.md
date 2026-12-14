# Packing List — Product Specification

Status: Draft v1 · Last updated: 2026-12-14

This document says **what** the app does and how it behaves. The companion
[technical-spec.md](technical-spec.md) says **how** it is built. Requirement
keywords follow RFC 2119: **MUST** is required for v1, **SHOULD** is expected
unless there's a good reason to skip it, **MAY** is optional.

---

## 1. Summary

Packing List is an offline-first Android app for writing packing lists and
checking items off while packing. The checklist editor behaves like a Google
Keep checklist. Reusable **templates** (for example "Toiletries", "Beach",
"Ski trip", "Baby") can be combined to start a new list in seconds.

### 1.1 Goals

- Starting a trip's packing list should take a few taps: pick one or more templates and go.
- Checking items off while packing should be fast and one-handed, and should never lose data.
- The checklist should feel familiar to anyone who has used Google Keep.

### 1.2 Non-goals (v1)

- Accounts, cloud sync, sharing or collaboration.
- Reminders, due dates or trip dates.
- Template tags (for example *cold*, *international*). This is a candidate for a future iteration; see §9.
- Quantities, categories or sections inside a list.
- Wear OS, widgets, tablets-first layouts. The app MUST still work correctly on large screens (§7.4).

---

## 2. Glossary

| Term | Meaning |
|---|---|
| **List** | A packing list for one trip. Holds ordered **items**, each checked or unchecked. |
| **Item** | One line of a list or template, with text. List items also have a checked state. |
| **Active list** | A list that is not archived. |
| **Archived list** | A list moved out of the main screen. It can be restored or deleted. |
| **Template** | A reusable, ordered set of items with no checked state. Templates have a user-defined order. |
| **Template order** | The user-defined order of templates on the Templates screen. |

---

## 3. Information architecture

Top-level destinations, shown in an adaptive navigation bar (bottom bar on
phones, rail on larger screens):

1. **Lists** (start destination): active lists.
2. **Templates**: the user's templates, in template order.
3. **Archive**: archived lists.

Secondary screens:

- **List editor**: one list's checklist.
- **Template editor**: one template's items.
- **New list sheet**: template picker shown when creating a list.

```
Lists ──► List editor
  └─(FAB)► New list sheet ──► List editor (new list)
Templates ──► Template editor
  └─(FAB)► Template editor (new template)
Archive ──► List editor (read-only)
```

---

## 4. Features

### 4.1 Lists screen

| ID | Requirement |
|---|---|
| L-1 | MUST show all active lists, ordered by most recently modified first. |
| L-2 | Each list card MUST show the list name (or "Untitled list" if blank) and progress as "*n* of *m* packed", with a linear progress indicator. |
| L-3 | A list where every item is checked (and *m* > 0) MUST show a "Packed" state, such as a check icon. |
| L-4 | Cards SHOULD preview up to 3 unchecked items. |
| L-5 | Tapping a card MUST open the list editor. |
| L-6 | A FAB labelled "New list" MUST start the new list flow (§4.4). |
| L-7 | Long-pressing a card MUST enter selection mode. Selection mode MUST offer **Archive** and **Delete** for the selected lists. |
| L-8 | Archive MUST show a snackbar with **Undo**. Delete MUST ask for confirmation first. |
| L-9 | Empty state: an illustration or icon, "No packing lists yet", and a prompt to tap "New list". |

### 4.2 List editor (Keep-style checklist)

The editor is a single scrolling screen: an editable **title**, the
**unchecked items**, an **"+ Add item"** row, and a collapsible
**"*n* checked items"** section.

#### 4.2.1 Layout and checking

| ID | Requirement |
|---|---|
| E-1 | Unchecked items MUST appear first, in the list's order. |
| E-2 | Checked items MUST appear in a separate section below the add row, under a header "*n* checked item(s)" that toggles collapse. They keep their relative order. The collapsed or expanded state MUST persist per list. |
| E-3 | Tapping an item's checkbox MUST toggle it. Checking moves the item to the checked section, with animation. Unchecking returns it to **its original position** among the unchecked items. Ordering is kept in one global order; see technical spec §6.1. |
| E-4 | Checked items MUST be shown with strikethrough text and reduced emphasis. |
| E-5 | Checking an item SHOULD give light haptic feedback. |

#### 4.2.2 Adding items

| ID | Requirement |
|---|---|
| E-10 | Tapping "+ Add item" MUST append a new empty unchecked item at the end of the unchecked items, focus it and show the keyboard. |
| E-11 | Pressing Enter/Done in an item MUST insert a new empty item **directly below** it and move focus to it. If the cursor is mid-text, the text after the cursor MUST move into the new item, as in Keep. If the cursor is at the start of a non-empty item, the new empty item MUST open **directly above** it instead, and the cursor stays at the start of the item's text. |
| E-12 | Pasting text that contains line breaks into an item MUST create one item per non-blank line. |
| E-13 | Items whose text is blank when the editor is left or the item loses focus MUST be discarded. |
| E-14 | In a new, empty list the title field MUST be focused automatically. |

#### 4.2.3 Renaming items and the list

| ID | Requirement |
|---|---|
| E-20 | Item text MUST be edited inline: tap the text to place the cursor. No dialogs. |
| E-21 | The list title MUST be edited inline at the top of the editor. |
| E-22 | Edits MUST be saved automatically. There is no save button. Edits MUST survive rotation, process death and leaving the app. |
| E-23 | Pressing Backspace at the start of an **empty** item MUST delete it and move focus to the end of the previous item. |
| E-24 | The focused item MUST show a delete (✕) button at its end. |

#### 4.2.4 Reordering

| ID | Requirement |
|---|---|
| E-30 | Each unchecked item MUST show a drag handle. Dragging the handle reorders the item among the unchecked items, with auto-scroll near the edges. |
| E-31 | Long-pressing an item row (outside the text field) SHOULD also start a drag. |
| E-32 | Checked items are not reorderable, as in Keep. |
| E-33 | Reordering MUST be available without drag: TalkBack custom actions "Move up", "Move down", "Move to top" and "Move to bottom" (see §7.2). |
| E-34 | The new order MUST be saved when the drag ends. |

#### 4.2.5 Bulk actions (top app bar overflow menu)

| ID | Requirement |
|---|---|
| E-40 | **Uncheck all items** MUST set every item to unchecked. Each item goes back to its original position. A snackbar with **Undo** MUST restore the previous checked states exactly. Disabled when nothing is checked. |
| E-42 | **Save as template** SHOULD create a new template from the list's items (all of them, in order, unchecked), named after the list. |
| E-43 | **Archive** MUST archive the list, go back to the Lists screen, and show an Undo snackbar there. |
| E-44 | **Delete** MUST delete the list after confirmation. |
| E-45 | **Duplicate** MAY create a copy of the list with all items unchecked. |

#### 4.2.6 Undo

| ID | Requirement |
|---|---|
| E-50 | Deleting a single item MUST show an Undo snackbar that restores the item, its text, checked state and position. |
| E-51 | The editor SHOULD keep an **undo history**: **Undo** and **Redo** buttons in the top app bar step back and forward through every change made in this editor session. Disabled when there is nothing to undo or redo. |
| E-52 | These changes are undoable steps: check/uncheck, uncheck all, add item(s), delete item, edit item text, rename the title, reorder. A continuous burst of typing in one field counts as **one** step; a step ends on a pause of more than 1 s, on focus change, or when another action happens. |
| E-53 | The history holds at least the last 50 steps. Making a new change clears the redo steps. The history is cleared when the user leaves the editor. |
| E-54 | Snackbar Undo (E-40, E-50) uses the same history: tapping it undoes that step, which can then be redone. The snackbar is dismissed as soon as another change is made, so it always refers to the latest step. |
| E-55 | Undo and Redo MUST restore the exact previous state, including positions and checked states, and their results are saved like any other edit. |

### 4.3 Templates

| ID | Requirement |
|---|---|
| T-1 | The Templates screen MUST list all templates in **template order**, showing each name and item count. |
| T-2 | Templates MUST be reorderable by drag handle, with the accessibility actions from E-33. The order MUST be saved. |
| T-3 | The "New template" FAB MUST create an empty template and open the template editor with the name field focused. |
| T-4 | The template editor MUST reuse the list editor's interactions (E-10–E-34, E-50–E-55) but **without checkboxes** and without a checked section. |
| T-5 | Template actions: **Rename** (inline title), **Duplicate**, **Delete** (with confirmation). |
| T-6 | A list created from a template is a **copy**. Later edits to, or deletion of, the template MUST NOT change existing lists. |
| T-7 | Blank template names are shown as "Untitled template". |
| T-8 | Empty state: explain what templates are ("Reusable groups of items, like *Toiletries* or *Camping gear*. Combine several when starting a new list."), with a "Create template" button. |
| T-9 | On first launch the app SHOULD seed three example templates, in this order: **Essentials** (phone, phone charger, wallet, keys, ID, medication, toothbrush, toothpaste, change of clothes), **Work** (laptop, laptop charger, work badge, notebook, pen, headphones, business attire), **International** (passport, visa documents, travel adapter, foreign currency, travel insurance details, copies of documents). The user can edit or delete them. Seeding MUST happen only once. Seeded text comes from string resources so it can be localized. |

### 4.4 Creating a new list (template picker)

Tapping "New list" opens the **New list sheet**, a modal bottom sheet that
becomes a full-screen dialog on compact heights.

| ID | Requirement |
|---|---|
| N-1 | The sheet MUST list every template in **template order**, each with a checkbox, name and item count. |
| N-2 | The user MAY select **zero or more** templates. Selecting zero creates a blank list. |
| N-3 | The sheet MUST have an optional **List name** text field. If left blank, the name defaults to the selected template names joined with " + " (for example "Essentials + Beach"), or is left empty for a blank list. |
| N-4 | The sheet MUST show a live summary that counts items after merging (N-7), for example "24 items from 2 templates". |
| N-5 | The **Create** button MUST create the list and open it in the list editor. |
| N-6 | **Item order in the new list:** templates are taken **in template order (not selection order)**, and within each template items keep their template order. For example, with templates A=[a1,a2], B=[b1], C=[c1,c2] in that order, selecting C and A produces [a1, a2, c1, c2]. |
| N-7 | **Duplicates are merged:** items whose text matches are added only once. Text matches if it is the same after trimming, collapsing inner whitespace and ignoring case ("Toothbrush" = " toothbrush "). The **first** occurrence, in the order from N-6, is kept with its original spelling and position; later ones are dropped. This also applies to repeats inside a single template. |
| N-8 | All items in a new list MUST start unchecked. |
| N-9 | If the user has no templates, the sheet MUST show only the name field, a hint linking to the Templates screen, and **Create** (which makes a blank list). |
| N-10 | Creating the list MUST be atomic: either the list and all its items are saved, or nothing is. |

### 4.5 Archive

| ID | Requirement |
|---|---|
| A-1 | The Archive screen MUST list archived lists, most recently archived first, using the same cards as L-2/L-3. |
| A-2 | Opening an archived list MUST show it **read-only**, with a banner "This list is archived" and an **Unarchive** action. Checkboxes, editing and reordering are disabled. |
| A-3 | **Unarchive** (from the card's menu, the banner or selection mode) MUST return the list to the Lists screen and show an Undo snackbar. |
| A-4 | **Delete permanently** MUST ask for confirmation. |
| A-5 | Archived lists MUST offer **Duplicate as new list** (an unchecked copy, made active) so a past trip can be reused. *(SHOULD)* |
| A-6 | Empty state: "Archived lists appear here". |

---

## 5. Content rules and limits

- Item text: a single line of up to 500 characters. Leading and trailing whitespace is trimmed on save.
- List and template names: up to 100 characters, trimmed.
- The app MUST stay smooth (no dropped frames when scrolling or dragging on a mid-range device) with 500 items in a list and 100 lists or templates.
- Nothing is limited by count except storage.

## 6. Data and privacy

- All data is stored locally on the device. The app needs **no permissions** and makes **no network requests**.
- No analytics or crash-reporting SDKs in v1.
- Data MUST be included in Android Auto Backup / device-to-device transfer.
- Deleting a list, template or item is permanent once its Undo window has passed.

## 7. Cross-cutting requirements

### 7.1 Look and feel
- Material 3 (Material You), with dynamic color on Android 12+ and a branded fallback palette.
- Light and dark themes that follow the system setting.
- Edge-to-edge layout with correct inset handling (IME, navigation bars, display cutouts).
- Predictive back gesture support.
- Motion: items animate when they are checked, unchecked, added, removed or reordered.

### 7.2 Accessibility
- Every control has a content description. Checkboxes announce the item text and state.
- Touch targets are at least 48dp.
- Text scales up to 200% without clipping. Layouts use sp and avoid fixed heights.
- Every drag interaction has equivalent TalkBack custom actions (E-33, T-2).
- Color is never the only way state is shown (checked items are also struck through).
- The app passes the Accessibility Scanner and Compose a11y checks with no errors.

### 7.3 Localization
- All user-facing strings live in string resources, with plurals where needed. English is the only v1 locale, but nothing may block adding more. RTL layouts MUST work.

### 7.4 Device support
- Android 8.0 (API 26) and later.
- Phones in portrait and landscape. Foldables and tablets MUST be usable; a two-pane layout is a v2 candidate.
- State survives configuration changes and process death.

## 8. Acceptance scenarios

1. **Pack from templates.** Templates exist in order [Essentials, Toiletries, Beach]. The user taps New list, selects Beach and then Essentials, leaves the name blank and taps Create. A list "Essentials + Beach" opens, with Essentials' items followed by Beach's items, all unchecked.
2. **Keep-style check/uncheck.** In a list [A, B, C], the user checks B. The editor shows [A, C] plus "1 checked item: B". The user drags C above A, giving [C, A]. Then they uncheck B. The unchecked items are now **[C, A, B]**: B goes back directly after A, the item it followed before it was checked. The exact rule is in technical spec §6.1.
3. **Uncheck all.** The user has checked 10 of 12 items, picks Uncheck all, and sees all 12 unchecked in their original order. Tapping Undo restores the 10 checks.
4. **Multi-step undo.** The user checks A, types "Sunscreen" as a new item, then drags B to the top. Tapping Undo three times reverts the move, then removes the Sunscreen item, then unchecks A. Redo replays them in order.
5. **Process death.** The user types an item, the system kills the app, and the user reopens it. The typed text is still there.
6. **Archive round trip.** The user archives a list, it appears in Archive as read-only, they unarchive it, and it is back in Lists.
7. **Duplicate merge.** Templates in order: Essentials = [Phone charger, Toothbrush], Toiletries = [toothbrush, Toothpaste]. Creating a list from both gives [Phone charger, Toothbrush, Toothpaste], and the picker summary says "3 items from 2 templates".
8. **Template isolation.** The user creates a list from Toiletries, then renames an item in the Toiletries template. The list is unchanged.

## 9. Decisions and future ideas

### 9.1 Resolved decisions

| ID | Question | Decision |
|---|---|---|
| D-1 | Merge items with matching text when templates are combined? | Yes, keep the first occurrence (N-7). |
| D-2 | Should active lists be manually reorderable, like templates? | No: they are sorted by last modified (L-1). |
| D-3 | Should archived lists be editable? | No: they are read-only until unarchived (A-2). |
| D-4 | Should the list editor offer "Delete checked items"? | No: it is out of scope. |

### 9.2 Future ideas

| ID | Idea | Notes |
|---|---|---|
| F-1 | **Template tags** (for example *cold*, *international*, *kids*), with filtering by tag in the Templates screen and New list sheet. | Future iteration. Keep the template schema easy to extend; a `template_tag` join table is the likely shape. |
| F-2 | Import and export (JSON) for backup and sharing. | v2 candidate. |
| F-3 | Home-screen widget showing the current list. | v2 candidate. |
