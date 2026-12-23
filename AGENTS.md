# nesland-island-kit

Shared libraries for Nesland and TaskerIslandIntegration, versioned together as Maven artifacts.

## Invariants

- `groupId = pl.nes0x.islandkit`; one version for all modules, defined only in the root `build.gradle.kts`.
- Never rename `com.sameerasw.island.sdk` packages, AIDL signatures or `com.sameerasw.island.PROVIDER`. Add new API additively.
- `island-cards-core` must not depend on Compose, services, storage or app code. Dependencies point from consumers to the kit only.
- Keep module dependencies one-way: `island-sdk-compose` -> `island-sdk`; `island-cards-ui` -> `island-cards-core` and `island-sdk`; `island-tasker-plugin` -> `island-cards-ui`, `island-cards-core` and the Tasker plugin library.
- `island-cards-ui` owns shared builder state, controls, templates, appearance and feedback. Host-specific preview and delivery are provided by clients through `IslandPreviewRenderer` and app adapters; do not import application services into the kit.
- `island-tasker-plugin` owns reusable block and field contracts. Keep host dispatch, exported Android components and their historical component names in each consuming application.
- Keep Tasker variable substitution and host authentication out of the core. Keep missing, empty and unresolved-variable values distinct.
- Preserve MIT and GPL notices and author attribution. Never publish artifacts or create remotes without owner approval.
- Publish metadata must describe each artifact's source license accurately. Keep `island-sdk` and `island-sdk-compose` MIT; card UI, card core and Tasker integration artifacts are GPL-3.0-only.

## Verification

- Run builds and tests only after a whole phase is complete, never after single subtasks. Fix failures and rerun only the needed checks.
- Command (PowerShell): `.\gradlew.bat testDebugUnitTest assembleDebug`. Use the Gradle Daemon and caches, avoid clean builds, run release builds only before a release.
- Deviations require explicit owner approval.

## Conventions

English only, Conventional Commits, no em or en dashes. Never commit keys or tokens.

## Modules and consumers

- `island-sdk` preserves the Essentials provider SDK and AIDL contracts. `island-sdk-compose` contains Compose provider helpers.
- `island-cards-core` owns shared card contracts, serialization and validation. `island-cards-ui` owns reusable editor components and preview contracts. `island-tasker-plugin` contains Tasker-specific reusable contracts and field substitution.
- `TaskerIslandIntegration` keeps its Essentials host adapter, Android component wrappers, saved-profile screens and final plugin dispatch in its app. Nesland does not embed the builder until its planned Phase 4.
- Consumers use the versioned coordinates and the reviewed composite build. CI tests every kit module; local verification remains phase-end only. Do not publish or configure a remote in this phase.
