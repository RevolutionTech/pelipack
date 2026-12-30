# Changelog

All notable changes to this project are documented here. The format follows
[Keep a Changelog](https://keepachangelog.com/en/1.1.0/) and the project uses
[Semantic Versioning](https://semver.org/).

## [Unreleased]

## [1.0.0] - 2026-12-29

### Added
- The first public release of Pelipack on Google Play: packing lists from reusable templates, fully offline, with no account, no ads and no tracking.

## [0.8.0] - 2026-12-18

### Added
- Pelipack is coming to Google Play, with a test release first.

### Changed
- Google Play now signs the app. GitHub Releases list changes but no longer carry APKs.
- A test install of 0.7.x must be reinstalled from Google Play: Settings → Export to file, uninstall, install from Google Play, then Settings → Import from file → Replace my data.

## [0.7.1] - 2026-12-15

### Fixed
- On short phones, the New list sheet's **Create** button could be pushed off the screen when there were many templates. The template list now scrolls instead.
- Device tests in CI run on a phone-sized emulator, the same size as the Robolectric runs, and wait longer on slow emulators.

## [0.7.0] - 2026-12-14

### Changed
- **Pelipack is now a separate app** (`com.revolutiontech.pelipack`). Android installs it next to the old one instead of updating it. To bring your data across: in the old app, Settings → Export to file; in the new app, Settings → Import from file → Replace my data; then uninstall the old app.
- Nothing else changes: same features, same look, same export format.

## [0.6.0] - 2026-12-14

### Added
- A Settings tab, with the app version.
- Export to file: saves all lists (including archived ones) and templates as a readable JSON file wherever you choose, such as Downloads or Google Drive.
- Import from file: shows what's in the file, then adds it to your data (with Undo) or replaces your data (after asking twice). Files that aren't Pelipack exports, are damaged or come from a newer version are refused without changing anything.

## [0.5.1] - 2026-12-14

### Changed
- List cards say "3 of 10 done" instead of "3 of 10 packed", since they count to-dos too.

## [0.5.0] - 2026-12-14

### Changed
- List cards count to-dos together with packing items: "3 of 10 packed" and the progress bar cover both, and the preview shows open to-dos first. The separate "to-dos left" line is gone.

## [0.4.0] - 2026-12-14

### Added
- The pelican logo: the launcher icon (with a themed icon on Android 13+), a splash screen, and the full logo on the empty Lists screen.

### Changed
- The app is now called Pelipack. Updating keeps all lists and templates.
- Pelipack brand colors on every phone, in light and dark theme: navy buttons and checkboxes, coral highlights, cream (or deep navy) backgrounds. The app no longer takes its colors from the wallpaper.

## [0.3.0] - 2026-12-14

### Added
- To-do items: things to do before leaving, such as "Check passport expiry". They come first, in a "To do" section of lists and templates, with their own "Add to-do" row; the overflow menu also has "Add to-do".
- The focused item's menu (⋮), and TalkBack, can make an item a to-do or a packing item. Undo puts it back where it was, with its quantity.
- New lists put to-dos first, then follow template order. A to-do and a packing item with the same text are not merged.
- The New list summary counts both: "15 items and 2 to-dos from 2 templates". List cards show "2 to-dos left"; packing progress counts packing items only.
- New installs: the International template starts with two to-dos.

### Changed
- Database version 3. Updating keeps all lists and templates; every existing item is a packing item.

## [0.2.0] - 2026-12-14

### Added
- Item quantities. List items can show "×3". Template items can have a fixed quantity or 1 per day up to a maximum.
- Optional trip dates when creating a list: per-day quantities follow the trip length (Fri to Sun is 2 days; no dates is 1 day). When templates share an item, the largest quantity is kept.
- Trip dates show under the list title and on list cards, and can be changed later without changing any items.
- Quantity and date changes can be undone. TalkBack reads quantities and can increase or decrease them.
- New installs: "Change of clothes" in Essentials is 1 per day, up to 7.

### Changed
- Database version 2. Updating keeps all existing lists and templates; their items start without quantities.

## [0.1.1] - 2026-12-14

### Fixed
- Enter at the start of an item created a line that vanished at once. It now opens an empty item above, with the cursor staying on the item's text.
- "Add item" and Enter at the end of an item did nothing: the new empty item was discarded as soon as it appeared.
- TalkBack read the "New list" and "New template" buttons without a label.
- TalkBack did not announce whether items in an archived list were checked.

### Added
- Release builds are signed from a local, uncommitted key so updates install over the existing app and keep its data.
- End-to-end tests covering the acceptance scenarios, runnable on the JVM and on devices.

## [0.1.0] - 2026-12-14

### Added
- Lists screen: active lists sorted by last modified, progress and "Packed" state, multi-select archive (with Undo) and delete.
- New list sheet: pick any number of templates; items follow template order and duplicates are merged (first one wins).
- Keep-style checklist editor: inline editing, Enter to split, multi-line paste, drag to reorder with accessibility move actions, checked section that keeps original positions, uncheck all, and multi-step Undo/Redo.
- Templates screen with drag-to-reorder, and a template editor that reuses the list editor.
- Archive screen; archived lists open read-only and can be unarchived or duplicated.
- Seeded example templates: Essentials, Work and International.
