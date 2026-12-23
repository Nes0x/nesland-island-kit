# nesland-island-kit

Shared Island libraries for Nesland. Maven `groupId`: `pl.nes0x.islandkit`, version `0.1.0-alpha.1` (target stable `1.0.0`).

| Module | Contents | Android namespace / boundary |
| --- | --- | --- |
| `island-sdk` | Provider SDK contracts and AIDL, unchanged wire format | `com.sameerasw.island.sdk` |
| `island-sdk-compose` | Compose helpers for provider surfaces | `com.sameerasw.island.sdk.compose` |
| `island-cards-core` | Card models (`Pill`, `SurfaceContent`, ...), canonical JSON, validation and merge rules | `pl.nes0x.islandkit.cards.*` |
| `island-cards-ui` | Shared builder state, editor controls, templates, appearance, image import, feedback and preview contracts | `pl.nes0x.islandkit.cards.ui`; clients provide an `IslandPreviewRenderer` |
| `island-tasker-plugin` | Shared Tasker block/field models, image checks and icon adapters | `pl.nes0x.islandkit.tasker`; host-aware Android entry points stay in each consuming app |

The SDK keeps the `com.sameerasw.island` packages and the `com.sameerasw.island.PROVIDER` action so providers and hosts built for Essentials keep working.

`TaskerIslandIntegration` supplies its existing Essentials-backed preview renderer and keeps its manifest component wrappers, host dispatch, saved profiles and Tasker wire names in the app. The shared UI module depends on card contracts, not on application services. Nesland may implement its own engine preview when Phase 4 begins; this phase does not add the builder to the Nesland app.

## Local consumption

Consumers use a composite build, nothing is published:

```kotlin
// settings.gradle.kts
includeBuild("../nesland-island-kit")
// build.gradle.kts
implementation("pl.nes0x.islandkit:island-sdk:0.1.0-alpha.1")
implementation("pl.nes0x.islandkit:island-sdk-compose:0.1.0-alpha.1")
implementation("pl.nes0x.islandkit:island-cards-core:0.1.0-alpha.1")
implementation("pl.nes0x.islandkit:island-cards-ui:0.1.0-alpha.1")
implementation("pl.nes0x.islandkit:island-tasker-plugin:0.1.0-alpha.1")
```

Publishing is local only: `.\gradlew.bat publishToMavenLocal`. Remote publication needs explicit owner approval.

## Verification

Run once at the end of a phase: `.\gradlew.bat testDebugUnitTest assembleDebug`.

## License

See [`LICENSE`](LICENSE), [`LICENSING.md`](LICENSING.md) and [`THIRD_PARTY_NOTICES.md`](THIRD_PARTY_NOTICES.md).
