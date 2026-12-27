# nesland-island-kit

Shared libraries for Nesland and TaskerIslandIntegration, versioned together as Maven artifacts.

## Invariants

- `groupId = pl.nes0x.islandkit`; one version for all modules, defined only in the root `build.gradle.kts`.
- Never rename `com.sameerasw.island.sdk` packages, AIDL signatures or `com.sameerasw.island.PROVIDER`. Add new API additively.
- `island-cards-core` must not depend on Compose, services, storage or app code. Dependencies point from consumers to the kit only.
- Keep module dependencies one-way: `island-sdk-compose` -> `island-sdk`; `island-cards-ui` -> `island-cards-core` and `island-sdk`; `island-tasker-plugin` -> `island-cards-ui`, `island-cards-core` and the Tasker plugin library.
- `island-cards-ui` owns shared builder state, controls, templates, appearance and feedback. Use the optional host translation resolver for strings and typed labels; the default companion continues using ordinary Android resources. Use SharedBuilderOrderEditor for every orderable list, including nested elements and actions. Drag stable original indices, stage the order until Save, and preserve Cancel/Back and host-specific haptics; do not reintroduce up/down fallbacks. Keep the Builder header, step tabs, preview, form and dock layout shared; retain header actions and reserve room for the form in short windows. Keyboard focus must not jump to the first input and scroll away the beginning of the form. Host-specific preview and delivery are provided by clients through `IslandPreviewRenderer` and app adapters; do not import application services into the kit.
- `island-tasker-plugin` owns reusable block and field contracts. Keep host dispatch, exported Android components and their historical component names in each consuming application. Host-specific event picker options are injected through `TaskerHostEventOptions`; the omitted/default option must retain the companion editor behavior and wire filters. Do not define native App blocks in the shared Kit.
- Keep Tasker variable substitution and host authentication out of the core. Keep missing, empty and unresolved-variable values distinct.
- Preserve MIT and GPL notices and author attribution. Never publish artifacts or create remotes without owner approval.
- Publish metadata must describe each artifact's source license accurately. Keep `island-sdk` and `island-sdk-compose` MIT; card UI, card core and Tasker integration artifacts are GPL-3.0-only.

## Verification

- Run builds and tests only after a whole phase is complete, never after single subtasks. Fix failures and rerun only the needed checks.
- Command (PowerShell): `.\gradlew.bat testDebugUnitTest assembleDebug`. Use the Gradle Daemon and caches, avoid clean builds, run release builds only before a release.
- Keep `gradle.properties` and `gradle/gradle-daemon-jvm.properties` aligned with `../Nesland` (Gradle `-Xmx4g`, Kotlin `-Xmx3g` via `kotlin.daemon.jvmargs`, daemon Java 21) so both projects share one compatible daemon. Do not run a standalone kit build while a Nesland build is active.
- Long builds: run in the background and redirect output to a log file, then read the log. After a checkout move or `gradle.properties` change, run `./gradlew --stop` and delete stale `.gradle/configuration-cache` entries; never disable caches.
- Deviations require explicit owner approval.

## Conventions

English only, Conventional Commits, no em or en dashes. Never commit keys or tokens.

## Modules and consumers

- `island-sdk` preserves the Essentials provider SDK and AIDL contracts. `island-sdk-compose` contains Compose provider helpers.
- `island-cards-core` owns shared card contracts, serialization and validation. Keep typed command definitions, event fields, entry merge, ordering and expiry here; retain the explicit `BriefTapPolicy` when host behavior differs. `island-cards-ui` owns reusable editor components and preview contracts. `island-tasker-plugin` contains Tasker-specific reusable contracts and field substitution.
- Both apps embed the shared Builder through `island-cards-ui`. `TaskerIslandIntegration` keeps its original Essentials host adapter, Android component wrappers, saved-profile screens and final plugin dispatch in its app. Nesland keeps its native host adapter, native preview rendering and event destination. Keep host-specific behavior outside the Kit.
- Consumers use the versioned coordinates and the reviewed composite build. CI tests every kit module; local verification remains phase-end only. Do not publish or configure a remote in this phase.
