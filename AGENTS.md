# AGENTS.md

Instructions for AI coding agents and human contributors working in this
repository. Read this file fully before making changes.

## Project

**Pelipack**: an offline Android app for writing packing lists and
checking items off, with a Google Keep-style checklist editor and reusable,
combinable templates.

- What to build: [`docs/product-spec.md`](docs/product-spec.md). Requirement IDs such as `E-11` and `N-6` are referenced in code reviews and tests.
- How it's built: [`docs/technical-spec.md`](docs/technical-spec.md).
- Past decisions: [`docs/adr/`](docs/adr/).

If a request conflicts with the specs, stop and say so. Do not silently
deviate. If you change behavior, update the spec in the same change.

## Tech stack (summary)

Kotlin · Jetpack Compose + Material 3 · single Activity · MVVM/UDF · Hilt ·
Room · Coroutines/Flow · Navigation Compose (type-safe routes) · Gradle Kotlin
DSL with version catalog and convention plugins · minSdk 26.

## Commands

Run from the repo root. Use the Gradle wrapper (`./gradlew`), never a system Gradle.

| Task | Command |
|---|---|
| Build debug APK | `./gradlew assembleDebug` |
| Format code (auto-fix) | `./gradlew ktlintFormat` |
| Static analysis | `./gradlew ktlintCheck detekt lint` |
| Unit + Robolectric tests | `./gradlew test` |
| Single module tests | `./gradlew :feature:editor:testDebugUnitTest` |
| End-to-end tests (JVM, Robolectric) | `./gradlew :app:testDebugUnitTest` |
| End-to-end tests (device or emulator) | `./gradlew :app:connectedDebugAndroidTest` (CI runs these on API 26 and 35) |
| Screenshot tests (verify / re-record) | `./gradlew verifyRoborazziDebug` / `./gradlew recordRoborazziDebug` |
| Release build (R8) | `./gradlew assembleRelease` |

**Before you say a change is done**, run:

```
./gradlew ktlintFormat ktlintCheck detekt lint test verifyRoborazziDebug
```

All of it must pass. Never disable a check, add a `@Suppress` or grow a lint
baseline to make a build pass without explaining why in the PR.

## Module map

```
app/                 Application, MainActivity, NavHost, top-level scaffold
core/model           Pure Kotlin domain models (no Android imports)
core/database        Room DB, entities, DAOs, migrations, exported schemas
core/data            Repositories + use cases (the only consumer of core/database)
core/designsystem    Theme, components (reorder wrapper, EmptyState, ConfirmDialog)
core/ui              Shared UI helpers (SnackbarController, preview data)
core/testing         Fakes, test rules, test data builders
feature/lists        Lists screen + New list (template picker) sheet
feature/editor       Checklist editor (incl. ChecklistRow, undo history), shared by lists and templates
feature/templates    Templates screen
feature/archive      Archive screen
feature/settings     Settings screen: export and import as a JSON file, app version
build-logic/         Convention plugins: put shared build config here, not in module build files
```

### Hard rules for dependencies

- `feature:*` modules never depend on another `feature:*` module. Navigation between features is wired in `app/`.
- `feature:*` never depends on `core:database`. Use repositories from `core:data`.
- `core:model` has no Android dependencies.
- Every dependency goes in `gradle/libs.versions.toml`. Do not add new third-party libraries without stating why in the PR description.
- Feature modules use drag and drop only through the `core:designsystem` wrapper.

## Architecture conventions

- **Unidirectional data flow.** Each screen has a `XxxViewModel` that exposes one `val uiState: StateFlow<XxxUiState>` and public intent functions (`onCheckedChange(id, checked)`). Callback names are present tense (`onDragStop`, not `onDragStopped`). Composables never call repositories.
- **Route/Screen split.** `XxxRoute(viewModel = hiltViewModel())` collects state with `collectAsStateWithLifecycle()` and passes it to a stateless `XxxScreen(uiState, onAction…)`. Previews and tests target `XxxScreen`.
- **Room is the source of truth.** UI state is derived from DAO `Flow`s. Typing is buffered in the ViewModel and persisted debounced (300 ms) and on focus loss or `onStop` (tech spec §3.2).
- **Ordering.** Items keep one dense global `position` over checked and unchecked items. Checking never changes `position`. Moves renumber inside a transaction. Read tech spec §6.1 before touching ordering code, and keep its unit tests passing.
- **Lists from templates are copies.** Never reference template items from a list.
- **Multi-row writes** run inside the injected `TransactionRunner` (Room `withTransaction`).
- **Dispatchers:** Room's suspend DAOs and Flows are main-safe, so repositories need none. If you add blocking work, inject a dispatcher with a qualifier; never hard-code one.
- Use cases go in `core/data/.../domain`, only for logic that is shared or non-trivial. Each has one `operator fun invoke`.
- **Time:** inject a `Clock`. Never call `System.currentTimeMillis()` directly.

## Coding conventions

- Kotlin style per `.editorconfig` (ktlint `android_studio`, 120 columns), enforced by `ktlintCheck`. Detekt with compose rules; config overrides in `config/detekt/detekt.yml` each carry a reason.
- No `!!` in production code. Prefer immutable data and `val`.
- User-facing text goes in `strings.xml` (use `plurals` for counts). No hard-coded strings, colors or dimensions in composables: use theme tokens.
- Every interactive element has a content description and a touch target of at least 48dp. Every drag interaction needs TalkBack custom actions (Move up/down/top/bottom).
- Composables: the `modifier: Modifier = Modifier` parameter comes first among optional params. Hoist state. Use stable `key`s in lazy lists. Mark UI state classes `@Immutable`.
- Public classes and non-obvious functions get KDoc that explains *why*, not *what*.
- Keep files focused: one screen per file, plus its previews.

## Database changes

1. Change the entity or DAO.
2. Bump the DB `version`.
3. Add an `AutoMigration` or a manual `Migration`. **Never** use `fallbackToDestructiveMigration`.
4. Commit the generated schema JSON in `core/database/schemas/`.
5. Add or extend `MigrationTest` in `core/database/src/test`. It runs under Robolectric with `./gradlew test`, builds the old schema with real rows, and checks every row survives.

## Testing requirements

- New logic needs unit tests. Bug fixes need a regression test that fails without the fix.
- Use the **fakes** in `core:testing`. Do not use mocking libraries for repositories.
- ViewModel tests use `MainDispatcherRule` and Turbine.
- UI behavior from the product spec's acceptance scenarios (§8) is covered by Compose UI tests. Name tests after the requirement, for example `` `E40 uncheck all then undo restores checked states`() ``.
- If you intentionally change UI, re-record the screenshots and mention it in the PR.
- **End-to-end tests** live in `app/src/sharedTest` and run both on the JVM and on devices. They drive the real app only through visible text and accessibility labels, via `PelipackRobot`; when UI text changes, update the robot, not each test. Name them `requirementId_description` (no spaces: devices below API 30 reject them).

## Git and PR conventions

- Branch from `main`. Use small, focused PRs, one concern each.
- Commit messages: Conventional Commits (`feat(editor): split item on Enter (E-11)`).
- The PR description lists the requirement IDs it covers, how it was tested, and screenshots for UI changes.
- Do not commit secrets, keystores, `local.properties` or build outputs.
- For user-visible changes, update `CHANGELOG.md` under "Unreleased".
- To release: raise `versionCode` and `versionName`, move "Unreleased" under the new version, commit, then tag `vX.Y.Z` and push the tag. The tag push makes the Release workflow create the GitHub Release (notes only, no APK) and upload the signed bundle to Play's internal testing track. Promotion to closed testing and production is manual in Play Console.

## Do not

- Add network access, the `INTERNET` permission, analytics or crash reporting. The app is local-only (product spec §6).
- Add XML layouts, Fragments, RxJava or LiveData.
- Edit generated code or files under `build/`.
- Change requirement behavior without updating `docs/product-spec.md`.
- Upgrade AGP, Kotlin or the Compose BOM together with unrelated changes.
