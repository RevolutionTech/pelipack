# Pelipack — Product Specification

Status: Draft v1 · Last updated: 2026-12-14

This document says **what** the app does and how it behaves. The companion
[technical-spec.md](technical-spec.md) says **how** it is built. Requirement
keywords follow RFC 2119: **MUST** is required for v1, **SHOULD** is expected
unless there's a good reason to skip it, **MAY** is optional.

---

## 1. Summary

Pelipack is an offline-first Android app for writing packing lists and
checking items off while packing. The checklist editor behaves like a Google
Keep checklist. Reusable **templates** (for example "Toiletries", "Beach",
"Ski trip", "Baby") can be combined to start a new list in seconds.

### 1.1 Goals

- Starting a trip's packing list should take a few taps: pick one or more templates and go.
- Checking items off while packing should be fast and one-handed, and should never lose data.
- The checklist should feel familiar to anyone who has used Google Keep.

### 1.2 Non-goals (v1)

- Accounts, cloud sync, sharing or collaboration.
- Reminders or due dates. (Trip dates exist only to work out quantities; see §4.6.)
- Template tags (for example *cold*, *international*). This is a candidate for a future iteration; see §9.
- Categories or sections inside a list.
- Wear OS, widgets, tablets-first layouts. The app MUST still work correctly on large screens (§7.5).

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
| **To-do** | An item that is something to do before leaving, not something to pack (§4.7). Items that are not to-dos are **packing items**. |

---

## 3. Information architecture

Top-level destinations, shown in an adaptive navigation bar (bottom bar on
phones, rail on larger screens):

1. **Lists** (start destination): active lists.
2. **Templates**: the user's templates, in template order.
3. **Archive**: archived lists.
4. **Settings**: export and import of all data as a file, and the app version (§4.8).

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
Settings ──► system file picker (export or import)
```

---

## 4. Features

### 4.1 Lists screen

| ID | Requirement |
|---|---|
| L-1 | MUST show all active lists, ordered by most recently modified first. |
| L-2 | Each list card MUST show the list name (or "Untitled list" if blank) and progress as "*n* of *m* done", with a linear progress indicator. |
| L-3 | A list where every item is checked (and *m* > 0) MUST show a "Packed" state, such as a check icon. |
| L-4 | Cards SHOULD preview up to 3 unchecked items, with their quantities (Q-2), and the list's trip dates if it has them (Q-9). |
| L-5 | Tapping a card MUST open the list editor. |
| L-6 | A FAB labelled "New list" MUST start the new list flow (§4.4). |
| L-7 | Long-pressing a card MUST enter selection mode. Selection mode MUST offer **Archive** and **Delete** for the selected lists. |
| L-8 | Archive MUST show a snackbar with **Undo**. Delete MUST ask for confirmation first. |
| L-9 | Empty state: the Pelipack logo (B-3), "No packing lists yet", and a prompt to tap "New list". |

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
| E-33 | Reordering MUST be available without drag: TalkBack custom actions "Move up", "Move down", "Move to top" and "Move to bottom" (see §7.3). |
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
| T-9 | On first launch the app SHOULD seed three example templates, in this order: **Essentials** (phone, phone charger, wallet, keys, ID, medication, toothbrush, toothpaste, change of clothes), **Work** (laptop, laptop charger, work badge, notebook, pen, headphones, business attire), **International** (passport, visa documents, travel adapter, foreign currency, travel insurance details, copies of documents). The user can edit or delete them. Seeding MUST happen only once. Seeded text comes from string resources so it can be localized. "Change of clothes" is seeded as 1 per day, up to 7 (Q-13). |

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
| N-11 | **Create** MUST stay on screen on short phones: when space runs out, the template list scrolls instead. |

### 4.5 Archive

| ID | Requirement |
|---|---|
| A-1 | The Archive screen MUST list archived lists, most recently archived first, using the same cards as L-2/L-3. |
| A-2 | Opening an archived list MUST show it **read-only**, with a banner "This list is archived" and an **Unarchive** action. Checkboxes, editing and reordering are disabled. |
| A-3 | **Unarchive** (from the card's menu, the banner or selection mode) MUST return the list to the Lists screen and show an Undo snackbar. |
| A-4 | **Delete permanently** MUST ask for confirmation. |
| A-5 | Archived lists MUST offer **Duplicate as new list** (an unchecked copy, made active) so a past trip can be reused. *(SHOULD)* |
| A-6 | Empty state: "Archived lists appear here". |

### 4.6 Quantities and trip dates

Items can carry a quantity ("Socks ×4"). In a template, a quantity is a **rule**: a fixed number, or
**1 per day** up to a maximum. When a list is created, each rule becomes a plain number for that trip.

| ID | Requirement |
|---|---|
| Q-1 | Any list or template item MAY have a quantity. Items without one look exactly as they did before quantities existed: most items, like a passport, need no number, and "no quantity" is not the same as "×1". |
| Q-2 | A **list item's** quantity is a whole number from 1 to 99. It is shown after the text as "×n", struck through with the text when checked. |
| Q-3 | A **template item's** quantity is either **Fixed** (1–99, shown "×n") or **Per day** with a maximum (1–99, shown "1 per day, max n"). The maximum is required and defaults to 7. |
| Q-4 | Tapping an item's quantity, or the **Add quantity** button that the focused item shows when its text is not blank, MUST open a quantity sheet. It has a − / number / + stepper whose number can also be typed, **Done**, and **Remove quantity** when the item has one. In a template the sheet also offers **Fixed** or **Per day** (the number is then labelled "Maximum"). Text editing stays inline (E-20). |
| Q-5 | Each change applied from the sheet (Done or Remove) is one **undoable step** (E-52). Dismissing the sheet changes nothing. |
| Q-6 | The New list sheet MUST have an optional **trip dates** row that opens a date range picker. When set it shows the range and the day count ("12–14 Jun · 2 days") with a clear button. Picking only a start date makes a same-day trip. |
| Q-7 | On creation, each item's quantity is: Fixed n → n; Per day with maximum m → min(days, m); none → none. **days** is the number of days from the start date to the end date, without counting both ends (Fri – Sun is 2 days), and at least 1; without dates it is **1**. |
| Q-8 | Merging (N-7) keeps the first item's text and position and the **largest** quantity among the duplicates; any quantity beats none. |
| Q-9 | A list with dates SHOULD show them under its title and on its list card. |
| Q-9a | In the list editor, the user MUST be able to set, change or clear the trip dates (tap the dates line, or **Add trip dates** / **Change trip dates** in the overflow menu), using the same date range picker. This is an undoable step (E-52) and counts as a change to the list (L-1). It MUST NOT change any item or quantity. |
| Q-10 | Quantities are kept by Duplicate (E-45, A-5, which also keep the dates), Undo/Redo (E-55), deleting and restoring an item (E-50), Enter-split (the original item keeps its quantity; new items have none) and **Save as template** (E-42), where a list quantity n becomes Fixed n. Pasted lines get no quantity. |
| Q-11 | Archived lists show quantities and dates read-only (A-2). |
| Q-12 | TalkBack reads the quantity with the item ("Socks, quantity 4"; "Socks" and "1 per day, maximum 7" in templates). An item with a quantity offers the custom actions **Increase quantity** and **Decrease quantity**; each is an undoable step. |
| Q-13 | Seeded templates (T-9): "Change of clothes" in Essentials is **1 per day, max 7**, so new users see the feature. Existing installs keep their templates as they are. |
| Q-14 | An item is checked as a whole: there is no "2 of 4 packed" state for one item. |

### 4.7 To-do items

An item is either a **packing item** (the default) or a **to-do**: something to do before leaving,
such as "Renew passport" or "Water the plants". To-dos come first, in lists and in templates.

| ID | Requirement |
|---|---|
| TD-1 | Every list and template item has a **type**: packing item (default) or to-do. Existing items, and items added with "Add item", are packing items. |
| TD-2 | In the list and template editors, to-dos MUST appear **before** packing items, in a **"To do"** section with a heading. The section, and the "Pack" heading over packing items, are shown only when there is at least one to-do (D-9). |
| TD-3 | The To do section MUST have an **"Add to-do"** row, and the overflow menu MUST offer **"Add to-do"**, which adds an empty to-do at the end of the unchecked to-dos and focuses it (like E-10). |
| TD-4 | The focused item MUST offer **"Make to-do"** / **"Make packing item"** through an item menu (⋮) and as TalkBack actions. This is an undoable step (E-52). |
| TD-5 | Enter, splitting and multi-line paste (E-11, E-12) create items of the **same type** as the item they start in. |
| TD-6 | Drag and the TalkBack move actions (E-30 – E-33, T-2) reorder only **within** a section. "Move to top" in the packing section means the top of the packing items. |
| TD-7 | Checked to-dos go to the checked section, above checked packing items, and return to their place among the to-dos when unchecked (E-3). **Uncheck all** (E-40) unchecks both types. |
| TD-8 | To-dos have **no quantity** (D-12). |
| TD-9 | **Creating a list** (N-6): items are ordered by **type** (to-dos first), then **template order**, then each template's own order. Duplicates are merged per type (D-14); the first occurrence keeps its text and position within its type. |
| TD-10 | The New list sheet summary (N-4) counts both types: "12 items and 2 to-dos from 2 templates". |
| TD-11 | List cards count to-dos like packing items: "*n* of *m* done", the progress bar and the Packed state cover both. The preview (L-4) lists open to-dos before packing items, in list order; a list without to-dos previews packing items only (D-13). |
| TD-12 | Types are kept by Duplicate (E-45, A-5), Save as template (E-42), Undo/Redo, and restore after delete (E-50). Archived lists show both sections read-only (A-2). |
| TD-13 | TalkBack announces the section headings. Rows read as today: the heading says which section the user is in. |

### 4.8 Settings: export and import

Users can save all their data to a **JSON file** and load such a file back: to move to a new phone
without Auto Backup, to keep their own backup, or to share templates with someone.

| ID | Requirement |
|---|---|
| S-1 | A **Settings** tab, after Archive, shows a **Data** section with **Export to file** and **Import from file**, each with a one-line description, and an **About** section with the app name and version (D-21). |
| S-2 | **Export to file** opens the system "save" picker with the suggested name `pelipack-<date>.json`. After the user picks a place, the app writes **all** lists (active and archived, with checked states, quantities, to-dos, trip dates, dates and whether the checked section is expanded) and templates (with quantity rules and to-dos) and shows "Exported 6 lists and 5 templates". Undo history is not exported. Cancelling the picker does nothing. |
| S-3 | **Import from file** opens the system "open" picker. After the user picks a file, a dialog shows what it contains ("It has 4 lists, 2 archived lists and 5 templates.") and offers **Add to my data**, **Replace my data** and Cancel (D-22). Cancelling either step changes nothing. |
| S-4 | **Add** keeps everything and adds the file's lists and templates. Lists or templates with the same name are kept side by side, not merged; importing the same file twice gives two copies. Added templates go after the existing ones; added lists keep their dates, so they sort among existing lists by last change (L-1). A snackbar offers **Undo**, which removes exactly what was imported (D-23). |
| S-5 | **Replace** asks a second time ("Replace all lists and templates? … This can't be undone."), then replaces all lists and templates with the file's in one step. It can't be undone. |
| S-6 | An import is **all or nothing**. A file that isn't a Pelipack export, is damaged or cut off, or comes from a newer format version changes nothing and says why ("This file isn't a Pelipack export.", "This file is damaged or incomplete.", "This file was made by a newer version of Pelipack. Update the app and try again."). Values the app can't use are fixed rather than refused: text over the limits (§5) is cut, blank items are dropped, an out-of-range quantity or unreadable rule becomes no quantity, to-dos lose any quantity, an unknown item type becomes a packing item, unreadable or reversed trip dates become no dates, and unreadable times become the import time. Unknown fields are ignored (D-24). |
| S-7 | Exporting and then importing with Replace gives back the same lists and templates: names, items, order, checked states, quantities, quantity rules, to-do types, trip dates, archive state and dates. |
| S-8 | Export and import show progress while they run and never block the screen. They work with 100 lists of 500 items (§5); files over 10 MB are refused as damaged. |
| S-9 | The app still has no permissions and makes no network requests (§6): files are read and written only through the system picker. The user may pick a cloud folder there; that is the picker's network, not the app's. |
| S-10 | TalkBack reads every row, heading, dialog and the progress indicator. |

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
- Export (§4.8) writes a plain, readable JSON file where the user chooses. Pelipack never reads or writes a file the user didn't pick.

## 7. Cross-cutting requirements

### 7.1 Look and feel
- Material 3 with the Pelipack brand colors on every Android version; no dynamic (wallpaper) color (§7.2, D-17).
- Light and dark themes that follow the system setting.
- Edge-to-edge layout with correct inset handling (IME, navigation bars, display cutouts).
- Predictive back gesture support.
- Motion: items animate when they are checked, unchecked, added, removed or reordered.

### 7.2 Brand

The logo is a navy pelican with a coral beak beside a suitcase, with a coral paper plane on a
dashed arc, on cream. Brand colors: navy `#142840`, coral `#FC6B5A`, cream `#F8F4EB`.

| ID | Requirement |
|---|---|
| B-0 | The app is called **Pelipack**: the launcher label, the recent-apps entry and the system's app info show that name. Its app ID is `com.revolutiontech.pelipack`. Versions up to 0.6.0 used `com.packinglist`, which Android treats as a different app: users move their lists and templates by exporting in the old app and importing in the new one (§4.8), then uninstall the old app (D-16). |
| B-1 | The launcher icon is the pelican-and-suitcase mark on cream as an adaptive icon, with a themed (monochrome) layer for Android 13+. It stays recognizable in every launcher shape. |
| B-2 | Launching the app shows a splash screen with the mark on cream (light) or deep navy (dark), on every supported Android version. No white flash before the first screen. |
| B-3 | The empty Lists screen (L-9) shows the full logo above "No packing lists yet"; in dark theme its navy is drawn in cream. TalkBack ignores the picture (it is decoration). |
| B-4 | The app uses the brand color scheme in light and dark theme on every Android version: navy is the primary color (main buttons, checkboxes, progress bars); coral is the accent (the Packed mark, the "To do" heading, quantities); surfaces are cream in light theme and deep navy in dark theme (D-17, D-18). |
| B-5 | Every text and icon color pair meets WCAG AA: 4.5:1 for text, 3:1 for icons and large text. Raw coral is never used for text on cream or white; text on coral is navy. |
| B-6 | The system bars blend with the cream or deep-navy background, with icons that stay readable. |

### 7.3 Accessibility
- Every control has a content description. Checkboxes announce the item text and state.
- Touch targets are at least 48dp.
- Text scales up to 200% without clipping. Layouts use sp and avoid fixed heights.
- Every drag interaction has equivalent TalkBack custom actions (E-33, T-2).
- Color is never the only way state is shown (checked items are also struck through).
- The app passes the Accessibility Scanner and Compose a11y checks with no errors.

### 7.4 Localization
- All user-facing strings live in string resources, with plurals where needed. English is the only v1 locale, but nothing may block adding more. RTL layouts MUST work.

### 7.5 Device support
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
9. **Per-day quantity.** Template Essentials has "Socks: 1 per day, max 7" and "Charger ×1". The user creates a list for Fri 11 – Sun 13 Jun. The list shows "Socks ×2" and "Charger ×1". Without dates, or for a same-day trip, it shows "Socks ×1". A 10-day trip shows "Socks ×7".
10. **Merged quantities.** Essentials has "Socks: 1 per day, max 7" and Beach has "socks ×5". A 2-day trip from both gives one "Socks ×5" item, in Essentials' position and spelling.
11. **Quantities are copies.** After creating that list, the user changes the template to "Socks ×9". The list still shows ×5.
12. **Editing dates.** The user changes the list's dates to Fri 11 – Fri 18 Jun. The dates line shows "7 days" and every quantity is unchanged. Undo restores the old dates.
13. **Type first, then template order.** Templates in order: Essentials = [Phone, *to-do* Charge power bank], International = [Passport, *to-do* Check passport expiry]. A list from International and Essentials shows To do: [Charge power bank, Check passport expiry], then Pack: [Phone, Passport].
14. **Converting.** In that list the user makes "Passport" a to-do. It appears last in the To do section. Undo puts it back exactly where it was, after "Phone".
15. **Checking a to-do.** The user checks "Check passport expiry". It moves to the checked section. The card says "1 of 4 done" and previews "Charge power bank" before "Phone" and "Passport".
16. **Merge per type.** Two templates both have the to-do "Book taxi", and one has the packing item "Book taxi". The new list has one "Book taxi" to-do and one "Book taxi" packing item.
17. **Export round trip.** The user has 3 lists (one archived, one with trip dates and quantities) and 4 templates with per-day rules and to-dos. They export, add another list, and import the file with Replace. Exactly the 3 lists and 4 templates are back as they were, including checked items and the archived list.
18. **Add twice.** Importing the same file twice with Add gives two copies of each list and template. Undo after the second import removes only the second copies.
19. **Wrong file.** The user picks a photo, or a JSON file from another app. A dialog says "This file isn't a Pelipack export." and nothing changes.
20. **Newer file.** A file with `"formatVersion": 2` is refused with the "newer version" message.

## 9. Decisions and future ideas

### 9.1 Resolved decisions

| ID | Question | Decision |
|---|---|---|
| D-1 | Merge items with matching text when templates are combined? | Yes, keep the first occurrence (N-7). |
| D-2 | Should active lists be manually reorderable, like templates? | No: they are sorted by last modified (L-1). |
| D-3 | Should archived lists be editable? | No: they are read-only until unarchived (A-2). |
| D-4 | Should the list editor offer "Delete checked items"? | No: it is out of scope. |
| D-5 | How are trip days counted? | From the start date to the end date without counting both ends: Fri – Sun is 2 days. A same-day trip, or no dates, is 1 day (Q-7). |
| D-6 | Which quantity wins when duplicates are merged? | The largest; text and position still come from the first occurrence (Q-8). |
| D-7 | Can trip dates change after a list is created? | Yes, but they never change its items: quantities are worked out once, at creation (Q-9a). |
| D-8 | Can an item be partly packed? | No (Q-14). |
| D-9 | How do to-dos look in the editor? | A "To do" section above the packing items, with its own "Add to-do" row; shown only when there are to-dos, with a "Pack" heading over packing items (TD-2, TD-3). |
| D-10 | Can a drag move an item between to-dos and packing items? | No. Changing type is an explicit action (TD-4, TD-6). |
| D-11 | Where do checked to-dos go? | Into the one checked section, above checked packing items (TD-7). |
| D-12 | Do to-dos have quantities? | No. Making an item a to-do drops its quantity; Undo restores it (TD-8). |
| D-13 | How do list cards count to-dos? | Together with packing items: one progress count and bar, with open to-dos previewed first. (Until 0.4.0, cards counted packing items only and showed "*k* to-dos left".) (TD-11) |
| D-14 | Is a to-do a duplicate of a packing item with the same text? | No: duplicates are merged per type (TD-9). |
| D-15 | Seeded templates? | International gets two to-dos, "Check passport expiry" and "Tell your bank you're travelling". Existing installs are not changed (T-9). |
| D-16 | Does the name Pelipack change the app ID? | Yes, from 0.7.0: `com.revolutiontech.pelipack`, with packages to match. Until 0.6.0 the answer was no, because users would have lost their lists; export and import (§4.8) now move them across (B-0, ADR-0009). |
| D-17 | Dynamic (wallpaper) color? | No: brand colors on every phone, so the app matches its logo. A setting can be added later if wanted (B-4). |
| D-18 | Which brand color leads? | Navy is primary and coral is the accent; coral text uses a darker coral tone, and quantities are coral text rather than coral chips so they don't compete with item text (B-4, B-5). |
| D-19 | Launcher icon? | A simplified mark (pelican and suitcase, no dashes or plane), which reads at launcher size; the full logo appears where there is room (B-1, B-3). |
| D-20 | Does the "Packing lists" title become "Pelipack"? Add a wordmark? | No and no: screen titles say what is on the screen, and the app name is under the icon. |
| D-21 | Where do export and import live? | In a fourth tab, **Settings**, with the app version. Future settings go there too (S-1). |
| D-22 | What does an import do with existing data? | The user chooses: **Add** (the default, keeps everything) or **Replace** (deletes everything first, after a second question) (S-3 – S-5). |
| D-23 | Can an import be undone? | Add, yes, from the snackbar. Replace, no; that's why it asks twice (S-4, S-5). |
| D-24 | How strict is the import? | Strict about structure (a missing name or items list refuses the file), lenient about values, which are fixed as the app does when reading its own database (S-6). |
| D-25 | Export only some lists or templates? Encrypt the file? | Not now. Export is everything, as readable JSON. Sharing a single template is a likely follow-up and can reuse the format. |

### 9.2 Future ideas

| ID | Idea | Notes |
|---|---|---|
| F-1 | **Template tags** (for example *cold*, *international*, *kids*), with filtering by tag in the Templates screen and New list sheet. | Future iteration. Keep the template schema easy to extend; a `template_tag` join table is the likely shape. |
| F-2 | Import and export (JSON) for backup and sharing. | v2 candidate. |
| F-3 | Home-screen widget showing the current list. | v2 candidate. |
| F-4 | Quantity rates other than 1 per day ("2 per day"). | `template_item` would need one more column. |
| F-5 | Reading quantities from typed text ("Socks x3"). | Not planned. |
