# Plan: import and export as a JSON file

Status: **proposal, not started.** Once the decisions in §2 are settled, the requirements in §3 go
into `product-spec.md`, the design in §4 into `technical-spec.md` (plus ADR-0008), and this file is
deleted.

## 1. Goal

Users can save all their Pelipack data to a **JSON file** and load such a file back: to move to a new
phone without Auto Backup, to keep their own backup, or to share templates with someone. Both actions
live in a new top-level **Settings** tab.

Constraints that shape the design:

- The app has **no permissions and no network access** (product spec §6, AGENTS.md). Files are read
  and written through the system file picker (Storage Access Framework), which needs no permission.
  The user can still pick Google Drive or another cloud folder in the picker; that is the picker's
  network, not ours.
- Lists from templates are copies (ADR-0002), and quantity rules live on templates only (ADR-0005).
  The file stores exactly what the database stores, so neither changes.

## 2. Decisions to confirm

Each has a recommendation, which the rest of this plan assumes.

| # | Question | Recommendation |
|---|---|---|
| IE-D1 | What does the Settings tab hold? | A fourth tab, **Settings** (gear icon), after Archive. It has a **Data** section with **Export to file** and **Import from file**, and an **About** line at the bottom: "Pelipack 0.6.0". Nothing else for now. Future settings (such as dynamic color, ADR-0007) can go there later. |
| IE-D2 | What does an export contain? | **Everything:** active and archived lists (name, items, checked states, quantities, to-do types, order, trip dates, whether the checked section is expanded, created, updated and archived times) and templates (name, order, items with quantity rules and types). Not included: undo history and the scroll or focus state of a screen. |
| IE-D3 | What happens when a file is imported? | After the user picks a file, a dialog shows what's in it ("4 lists, 2 archived lists and 5 templates") and offers two choices: **Add to my data** (the default) and **Replace my data**. **Add** keeps everything and adds the file's lists and templates next to it. **Replace** deletes all current lists and templates first, after a second confirmation ("Replace all lists and templates? This can't be undone."). |
| IE-D4 | When adding, what about lists or templates with the same name as existing ones? | **Keep both.** Names aren't unique today, and guessing which one is "the same" would lose data. Imported templates go after the existing ones, in the file's order. Imported lists keep their updated times, so they sort among the existing lists by when they were last changed (L-1). Importing the same file twice gives two copies. |
| IE-D5 | Can an import be undone? | **Add** shows a snackbar, "Imported 4 lists and 5 templates", with **Undo**, which deletes exactly what was imported. **Replace** can't be undone, which is why it asks twice. |
| IE-D6 | What if the file is broken or from a newer app version? | Nothing changes, and a dialog says why: "This file isn't a Pelipack export", "This file is damaged", or "This file was made by a newer version of Pelipack. Update the app and try again." An import is **all or nothing**: it runs in one database transaction. |
| IE-D7 | How strict is the import about values? | **Strict about structure, lenient about values**, matching how the app already reads its database. A missing required field or a wrong type rejects the file (IE-D6). A value the app can't use is fixed: text longer than the limits (§5) is cut to the limit, an out-of-range quantity or unknown quantity kind becomes no quantity, an unknown item type becomes a packing item, and half-set or reversed trip dates become no dates. To-dos lose any quantity. Unknown fields are ignored, so files from a slightly newer version that only *add* fields still import. |
| IE-D8 | File name and format? | `pelipack-2026-12-14.json` (the export date), MIME type `application/json`. The format is Pelipack's own, versioned (`"formatVersion": 1`) and **independent of the database schema**: no database IDs, positions are array order, dates are ISO 8601 text. See §4.1. |
| IE-D9 | Is the file protected? | **No.** It's plain, readable JSON, which is what makes it useful for backups and sharing. The Export row says "Saves all lists and templates to a file you choose". Nothing in the app's data is sensitive by design. |
| IE-D10 | Export only some lists or templates? | **Not now.** Export is all-or-nothing in v1. Sharing a single template (from the template editor's overflow menu) is a natural follow-up and can reuse the same format with just a `templates` array. |

## 3. Product requirements (draft for product spec §4.8 and §3)

§3 Information architecture gains a fourth top-level destination, **Settings**.

| ID | Requirement |
|---|---|
| S-1 | A **Settings** tab, after Archive, shows a **Data** section with **Export to file** and **Import from file**, and the app name and version at the bottom (IE-D1). |
| S-2 | **Export to file** opens the system "save" picker with the suggested name `pelipack-<date>.json`. After the user picks a place, the app writes all lists (active and archived) and templates (IE-D2) and shows "Exported 6 lists and 5 templates". Cancelling the picker does nothing. |
| S-3 | **Import from file** opens the system "open" picker for JSON files. After the user picks a file, a dialog shows what it contains and offers **Add to my data** and **Replace my data** (IE-D3). Cancelling either step changes nothing. |
| S-4 | **Add** adds the file's lists and templates without changing existing ones. Templates go after the existing templates; lists keep their dates (IE-D4). A snackbar offers **Undo**, which removes exactly the imported lists and templates (IE-D5). |
| S-5 | **Replace** asks for a second confirmation, then replaces all lists and templates with the file's, in one step. It can't be undone. |
| S-6 | An import is **all or nothing**. A file that isn't a Pelipack export, is damaged, or comes from a newer format version changes nothing and says why (IE-D6). Values the app can't use are fixed as in IE-D7. |
| S-7 | Exporting and then importing with Replace gives back the same lists and templates: names, items, order, checked states, quantities, quantity rules, to-do types, trip dates, archive state and dates. |
| S-8 | Export and import show progress if they take more than a moment, and never block the screen from responding. They work with 100 lists of 500 items (§5). |
| S-9 | The app still has no permissions and makes no network requests (§6). |
| S-10 | TalkBack reads every row and dialog. Both rows have a one-line description under the title. |

New acceptance scenarios:

1. **Round trip.** The user has 3 lists (one archived, one with trip dates and quantities) and 4 templates
   with per-day rules and to-dos. They export, delete everything, and import the file with Replace. Every
   list and template is back exactly as it was, including checked items and the archived list.
2. **Add twice.** Importing the same file twice with Add gives two copies of each list and template.
   Undo after the second import removes only the second copies.
3. **Broken file.** The user picks a photo, or a JSON file from another app. A dialog says "This file
   isn't a Pelipack export" and nothing changes.
4. **Newer file.** A file with `"formatVersion": 2` is refused with the "newer version" message.

§6 Data and privacy gains: "Export writes a plain JSON file where the user chooses. Pelipack never
reads or writes any file the user didn't pick."

## 4. Technical design

### 4.1 File format

```json
{
  "format": "pelipack",
  "formatVersion": 1,
  "exportedAt": "2026-12-14T18:03:00Z",
  "appVersion": "0.6.0",
  "templates": [
    {
      "name": "Essentials",
      "items": [
        { "text": "Charge devices", "type": "todo" },
        { "text": "Phone" },
        { "text": "Change of clothes", "quantity": { "perDay": true, "max": 7 } },
        { "text": "Toothbrush", "quantity": { "count": 1 } }
      ]
    }
  ],
  "lists": [
    {
      "name": "Lisbon",
      "archived": false,
      "createdAt": "2026-12-01T09:00:00Z",
      "updatedAt": "2026-12-10T21:15:00Z",
      "archivedAt": null,
      "tripDates": { "start": "2027-06-11", "end": "2027-06-13" },
      "checkedSectionExpanded": true,
      "items": [
        { "text": "Charge devices", "type": "todo", "checked": false },
        { "text": "Socks", "quantity": 2, "checked": true }
      ]
    }
  ]
}
```

- **Order is array order** for templates, template items and list items. List items are written in
  their single global position order (ADR-0001), so to-dos come first and checked items keep their
  places for unchecking (§6.1).
- **Defaults are omitted** on export to keep files small and readable (`type` defaults to `"pack"`,
  `checked` to `false`, `quantity` to none) and are assumed on import.
- `"format": "pelipack"` identifies the file; `formatVersion` is an integer bumped only for changes
  older apps can't safely read. Adding an optional field doesn't bump it (IE-D7).
- A template item's quantity is a rule (`{"count": n}` or `{"perDay": true, "max": n}`); a list item's
  quantity is a plain number (ADR-0005).

### 4.2 Modules

```
core:data      transfer/  TransferFile (@Serializable DTOs), TransferMapper, DataTransferRepository
feature:settings          SettingsRoute/Screen/ViewModel, import dialogs
app                       Settings tab and SettingsDestination
```

- **DTOs are separate from domain models.** `TransferFile` and its classes in `core:data` mirror §4.1
  exactly. The domain models and Room entities can change freely; only `TransferMapper` has to follow.
  This keeps the file format stable (ADR-0008).
- **kotlinx-serialization-json** is already in the version catalog (type-safe navigation uses it), so
  no new runtime library is needed. Json config: `ignoreUnknownKeys = true`, `explicitNulls = false`,
  `encodeDefaults = false`, `prettyPrint = true` (people will open these files).
- `feature:settings` follows the module rules: it depends on `core:data`, `core:designsystem` and
  `core:ui`, never on `core:database` or another feature.

### 4.3 Repository (`core:data`)

```kotlin
interface DataTransferRepository {
    /** Reads every list and template in one transaction, so the snapshot is consistent. */
    suspend fun export(): TransferFile
    /** Validates and fixes values (IE-D7), then writes in one transaction. */
    suspend fun import(file: TransferFile, mode: ImportMode): ImportResult
    /** Undo for ImportMode.Add (S-4): deletes exactly these rows. */
    suspend fun removeImported(result: ImportResult)
}
enum class ImportMode { Add, Replace }
data class ImportResult(val listIds: List<Long>, val templateIds: List<Long>)
```

- Parsing and writing JSON happen in a small `TransferCodec` (`encode(file, OutputStream)`,
  `decode(InputStream): TransferFile`), which throws a typed `TransferError` (`NotPelipack`,
  `Damaged`, `NewerVersion`). Reading a stream is blocking work, so it runs on an injected
  `@IoDispatcher` (AGENTS.md: inject a dispatcher with a qualifier, never hard-code one).
- **Replace** runs `DELETE FROM packing_list`, `DELETE FROM template` and the inserts in **one**
  `TransactionRunner` block; the item tables cascade. If any insert fails, nothing changes.
- **Add** appends templates after the highest existing `template.position`, and inserts lists with
  their own `created_at`/`updated_at`/`archived_at`. Positions are written densely from array order.
- New DAO methods: bulk insert for lists, items and templates (returning IDs), `deleteAll*`, and a
  one-shot read of everything with items. No schema change and **no database version bump**.
- The file size is capped at **10 MB** before parsing (100 lists × 500 items is about 4 MB as JSON),
  so a wrong file can't exhaust memory. Larger files are refused as damaged.

### 4.4 Settings screen (`feature:settings`)

- `SettingsRoute` registers two Activity Result launchers:
  `ActivityResultContracts.CreateDocument("application/json")` for export and
  `ActivityResultContracts.OpenDocument()` with `arrayOf("application/json", "text/plain",
  "application/octet-stream")` for import, because some file managers and cloud providers don't
  label `.json` files correctly. A file of the wrong kind is caught by the parser (S-6).
- `SettingsViewModel` takes a `Uri`, opens the stream through an injected `DocumentStreams` wrapper
  around `ContentResolver` (so tests don't need a real provider), and exposes one `uiState`:
  idle, working, a pending import with its counts (for the IE-D3 dialog), confirm-replace, or an
  error. Results go to the app-level `SnackbarController`, so "Imported …" with Undo survives
  switching tabs.
- The version line reads `BuildConfig.VERSION_NAME` from `app` through a small injected
  `AppInfo` interface, since feature modules don't see the app's `BuildConfig`.
- Strings go in `strings.xml` with plurals for every count.

### 4.5 Navigation (`app`)

- `@Serializable data object SettingsDestination`, a fourth top-level route with its own back stack,
  like the other three. Icon: `Icons.Outlined.Settings` / `Icons.Filled.Settings`.
- Four items still fit a phone's navigation bar; on larger screens the rail shows them as today.
- Update `PackingListRobot` with `openTab("Settings")`.

## 5. Testing

- **Round trip** (`core:data`, Robolectric with an in-memory Room database): build lists and templates
  covering every field (archived, trip dates, both quantity rules, to-dos, checked items in mixed
  positions), export, Replace-import, and compare everything except database IDs (S-7).
- **Golden file:** a checked-in `transfer-v1.json` must keep decoding to the expected data. This catches
  accidental format changes; a new format version adds a new golden file rather than editing it.
- **Lenient values** (IE-D7): one test per fix (long text, bad quantity, unknown type, reversed dates,
  quantity on a to-do), and unknown fields being ignored.
- **Errors** (IE-D6): not JSON, JSON without `"format": "pelipack"`, missing required fields,
  `formatVersion` 2, an over-size stream. Each leaves the database unchanged.
- **Add + Undo:** importing twice and undoing removes only the second import's rows; template order
  of the first stays intact.
- **ViewModel** tests with `MainDispatcherRule` and Turbine for every state, using a fake
  `DocumentStreams`.
- **Compose UI and screenshots:** the Settings screen (light and dark), the IE-D3 dialog, the replace
  confirmation and an error dialog.
- **End-to-end** (`app/src/sharedTest`): export, delete a list, import with Replace, and check it's
  back; plus Add with Undo. The system picker can't be driven in tests, so the picker result is
  stubbed with **Espresso-Intents** (`intending(...).respondWith(...)`) pointing at a file in the
  test's cache directory. This adds `androidx.test.espresso:espresso-intents` as a **test-only**
  dependency (stated in the catalog with its reason). It works under Robolectric and on devices.

## 6. Steps

1. **Settings tab** with the About line and placeholder rows (S-1). Small and independent.
2. **Format and repository:** DTOs, codec, mapper, DAO methods, `DataTransferRepository`, with the
   round-trip, golden, lenient and error tests (S-6, S-7). No UI yet.
3. **Export** in the Settings screen (S-2, S-8).
4. **Import** with the Add/Replace dialog, confirmation, Undo and errors (S-3 – S-6).
5. **Docs and release:** product spec §3, §4.8, §6 and new acceptance scenarios; technical spec
   (§2 module map, §4.3, §5, a new §6.6 for the format); ADR-0008 "A versioned file format separate
   from the database schema"; README and CHANGELOG; version 0.6.0; full check; release APK.

## 7. Out of scope

- Exporting or sharing a single list or template (IE-D10).
- Automatic or scheduled backups to a folder. Android Auto Backup already covers this (§6).
- Importing from other apps' formats (Google Keep, CSV). The lenient importer and the DTO layer would
  make a CSV importer straightforward later.
- Encrypting the file (IE-D9).
