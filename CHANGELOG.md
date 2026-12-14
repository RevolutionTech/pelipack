# Changelog

All notable changes to this project are documented here. The format follows
[Keep a Changelog](https://keepachangelog.com/en/1.1.0/) and the project uses
[Semantic Versioning](https://semver.org/).

## [Unreleased]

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
