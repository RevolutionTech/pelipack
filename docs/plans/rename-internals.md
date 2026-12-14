# Plan: rename the internals to Pelipack

Status: **proposal, not started.** Once the decisions in §2 are settled, the specs and an ADR are
updated as in §5, and this file is deleted.

## 1. Goal

Since 0.4.0 the app has been called Pelipack, but only in what users see. The code still says
"packing list" in places where it means *the app*: the app ID `com.packinglist`, the Kotlin packages,
Gradle plugin IDs, some class names, resource names, environment variables and the database file.
This plan renames all of those to Pelipack, with the package name **`com.revolutiontech.pelipack`**.

**Changing the app ID makes the result a different app to Android.** It installs next to the old
one, with no data. This was ruled out before (D-16; tech spec §8 "App ID MUST NOT change") because
users would lose their lists. Since 0.6.0, users can move their data across instead: export in the
old app, import in the new one (§4). That rule is now reversed, and ADR-0009 records why.

## 2. Decisions to confirm

Each has a recommendation, which the rest of this plan assumes.

| # | Question | Recommendation |
|---|---|---|
| RN-D1 | App ID and package names? | App ID **`com.revolutiontech.pelipack`**; debug builds `com.revolutiontech.pelipack.debug`. Every Kotlin package and Android `namespace` moves from `com.packinglist…` to `com.revolutiontech.pelipack…`, keeping the rest of the path: `com.packinglist.core.data.transfer` becomes `com.revolutiontech.pelipack.core.data.transfer`. |
| RN-D2 | Which names change? | Only names that mean **the app**, not the thing it manages. A *packing list* is still what users make in Pelipack, so domain names stay: `PackingList`, `PackingListRepository`, `PackingListDao`, `PackingListEntity`, the `packing_list` table, `feature:lists` and the "Packing lists" screen title (D-20). Renaming those would make the code read worse ("a Pelipack with items"?) and churn the database schema for no gain. §3 lists every name in both groups. |
| RN-D3 | Database? | Rename the class to `PelipackDatabase` and the file to `pelipack.db`. That is safe because the new app starts empty. **Keep the schema at version 3, with its history and migration tests.** Squashing it to a new version 1 would lose tested migration code and gain nothing. The exported schemas move to the folder Room names after the class: `core/database/schemas/com.revolutiontech.pelipack.core.database.PelipackDatabase/`. |
| RN-D4 | Signing key? | **Keep the same key.** A new app ID doesn't need a new key, and one key is less to look after. Only names change: the gitignored keystore file becomes `pelipack.keystore`, and the environment variables become `PELIPACK_KEYSTORE`, `PELIPACK_KEYSTORE_PASSWORD`, `PELIPACK_KEY_ALIAS` and `PELIPACK_KEY_PASSWORD`. The keys in `keystore.properties` don't change. The alias inside the keystore stays as it is: it's internal and never shown. |
| RN-D5 | Version numbers? | **0.7.0, versionCode 9**, continuing the old app's numbers. The new app could restart at 1, but continuing keeps one CHANGELOG and one history, and never confuses which build is newer. |
| RN-D6 | Does the old app need a last update, such as a "Pelipack has moved" banner? | **No.** 0.6.0 already has Export, and there is no store listing whose users need telling. Moving is a one-time manual step (§4). |
| RN-D7 | Repository and folder names? | The GitHub repository (still to be created) is named **`pelipack`**. The local checkout folder (`packing-list`) can stay as it is: nothing in the build depends on it. |
| RN-D8 | How is the rename applied? | As **one mechanical commit** produced by a script (`git mv` for files and folders so history follows them, then search-and-replace), with no other changes in it. Docs follow in a second commit. Reviewing a rename is easiest when nothing else changes alongside it. |

## 3. What changes

### 3.1 Renamed (the app)

| Where | From | To |
|---|---|---|
| App ID (`applicationId`) | `com.packinglist` (debug `.debug`) | `com.revolutiontech.pelipack` (debug `.debug`) |
| Kotlin packages, source folders and `namespace` in every module (112 source files) | `com.packinglist.*`, `src/*/kotlin/com/packinglist/` | `com.revolutiontech.pelipack.*`, `src/*/kotlin/com/revolutiontech/pelipack/` |
| Build logic package | `com.packinglist.buildlogic` | `com.revolutiontech.pelipack.buildlogic` |
| Convention plugin IDs (catalog and every module's build file) | `packinglist.android.application`, `.android.library`, `.android.library.compose`, `.android.feature`, `.android.room`, `.hilt`, `.jvm.library` | `pelipack.…` |
| Application class | `PackingListApplication` | `PelipackApplication` |
| Root composable | `PackingListApp` | `PelipackApp` |
| Compose theme | `PackingListTheme` | `PelipackTheme` |
| XML themes | `Theme.PackingList`, `Theme.PackingList.Starting` | `Theme.Pelipack`, `Theme.Pelipack.Starting` |
| Database class and file | `PackingListDatabase`, `packing-list.db` | `PelipackDatabase`, `pelipack.db` |
| Room schema folder | `schemas/com.packinglist.core.database.PackingListDatabase/` | `schemas/com.revolutiontech.pelipack.core.database.PelipackDatabase/` (same JSON files) |
| Test runner | `com.packinglist.HiltTestRunner` | `com.revolutiontech.pelipack.HiltTestRunner` |
| E2E robot | `PackingListRobot` | `PelipackRobot` |
| Signing | `PACKINGLIST_*` variables, `packing-list.keystore` | `PELIPACK_*`, `pelipack.keystore` (RN-D4) |
| Color generator | the package and output path in `design/colors/generate.mjs` | the new package and path, regenerated (output unchanged apart from the package line) |
| Comments and docs | "PackingListApp", "com.packinglist" … | the new names |

### 3.2 Kept (the domain, RN-D2)

`PackingList`, `ListItem`, `ListSummary`, `PackingListRepository` (and `Offline…`, `Fake…`),
`PackingListDao`, `PackingListEntity`, `ListWithItems`, the `packing_list` and `list_item` tables
and their indexes, `feature:lists` and its screens, and UI text such as "Packing lists", "New list"
and "3 of 10 done". The export format (`"format": "pelipack"`) is already Pelipack and doesn't
change, so files from 0.6.0 import into the new app.

## 4. Moving data from the old app

1. In the old Pelipack (0.6.0 or later): **Settings → Export to file**, and save to Downloads or Drive.
2. Install the new APK. It shows up as a second "Pelipack", starting with the example templates.
3. In the new Pelipack: **Settings → Import from file**, pick the file, and choose **Replace my
   data**. That swaps the example templates for yours. Add would keep them next to yours.
4. Check your lists and templates, then uninstall the old app. Its launcher icon looks the same, so
   check in Android's app info, which shows the app ID.

The README and the 0.7.0 CHANGELOG entry carry these steps.

## 5. Docs

- **Product spec:** B-0 drops "the app ID stays `com.packinglist`" and says the app ID is
  `com.revolutiontech.pelipack`, with data moved by export and import (§4.8). D-16 is updated to the
  new decision, keeping a note of the old one.
- **Technical spec:** §8 "App ID" becomes "`com.revolutiontech.pelipack`. It MUST NOT change again:
  a new app ID is a new app (ADR-0009)." Also the module map, plugin IDs, signing variable names, the
  schema path, and package names in code samples.
- **ADR-0009** "Move to the `com.revolutiontech.pelipack` app ID": why the earlier rule is reversed
  now that export and import exist, and what it costs (a one-time manual move, two apps side by side
  until the old one is removed).
- **AGENTS.md, README:** commands are unchanged; the package paths, the convention plugin names, the
  signing variables and the data-moving steps.
- **CHANGELOG 0.7.0:** "Pelipack is now a separate app (`com.revolutiontech.pelipack`). Move your
  data with Export and Import, then uninstall the old app." Earlier entries are left as they were.

## 6. Verification

- The full check passes (`ktlintFormat ktlintCheck detekt lint test verifyRoborazziDebug`) with **no
  screenshot changes**. A rename must not change a pixel.
- `MigrationTest` still migrates 1 → 2 → 3 using the moved schema files.
- A leftover search finds no `packinglist`, `PackingListApp`, `PackingListTheme`,
  `PackingListDatabase`, `PACKINGLIST_` or `packing-list.db` anywhere except the CHANGELOG history
  and ADR-0009. Remaining `PackingList…` matches must all be the domain names in §3.2.
- The release APK reports `package: name='com.revolutiontech.pelipack' versionCode='9'`, the same
  signing certificate, the label "Pelipack" and no permissions.
- The golden export file from 0.6.0 (`transfer-v1.json`) still decodes, so real exports from the old
  app import into the new one.
- On your phone: export from the old app, install the new one next to it, and import with Replace (§4).

## 7. Steps

1. **Script and rename** (RN-D8): move the source folders, rewrite packages and imports, namespaces,
   plugin IDs, identity class names, XML themes, database name, schema folder, signing variables and
   the color generator's paths. Full check. One commit:
   `refactor!: rename internals and app ID to com.revolutiontech.pelipack`.
2. **Docs and release:** specs, ADR-0009, AGENTS.md, README, CHANGELOG, version 0.7.0 (versionCode 9),
   then the full check, the leftover search and the release APK. Rename the local keystore file to
   match.
3. **Push** (once the repository exists): create the GitHub repository as `pelipack` and push `main`.

## 8. Out of scope

- Renaming the domain (RN-D2) or any user-visible text. Nothing on screen changes.
- Changing the database schema or the export format.
- Automatic data transfer between the two apps. Android doesn't allow reading another app's data,
  and export and import already cover it.
