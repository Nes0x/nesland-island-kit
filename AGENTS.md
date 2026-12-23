# nesland-island-kit

Shared libraries for Nesland and TaskerIslandIntegration.

## Invariants

- `groupId = pl.nes0x.islandkit`; one version for all modules, defined only in the root `build.gradle.kts`.
- Never rename `com.sameerasw.island.sdk` packages, AIDL signatures or `com.sameerasw.island.PROVIDER`. Add new API additively.
- `island-cards-core` must not depend on Compose, services, storage or app code. Dependencies point from consumers to the kit only.
- Keep Tasker variable substitution and host authentication out of the core. Keep missing, empty and unresolved-variable values distinct.
- Preserve MIT and GPL notices and author attribution. Never publish artifacts or create remotes without owner approval.

## Verification

- Run builds and tests only after a whole phase is complete, never after single subtasks. Fix failures and rerun only the needed checks.
- Command (PowerShell): `.\gradlew.bat testDebugUnitTest assembleDebug`. Use the Gradle Daemon and caches, avoid clean builds, run release builds only before a release.
- Deviations require explicit owner approval.

## Conventions

English only, Conventional Commits, no em or en dashes. Never commit keys or tokens.
