# nesland-island-kit

Shared Island libraries for Nesland. Maven `groupId`: `me.nes0x.islandkit`, version `0.1.0-alpha.1` (target stable `1.0.0`).

| Module | Contents | Package |
| --- | --- | --- |
| `island-sdk` | Provider SDK contracts and AIDL, unchanged wire format | `com.sameerasw.island.sdk` |
| `island-sdk-compose` | Compose helpers for provider surfaces | `com.sameerasw.island.sdk.compose` |
| `island-cards-core` | Card models (`Pill`, `SurfaceContent`, ...), canonical JSON, validation and merge rules | `me.nes0x.islandkit.cards.*` |

The SDK keeps the `com.sameerasw.island` packages and the `com.sameerasw.island.PROVIDER` action so providers and hosts built for Essentials keep working.

## Local consumption

Consumers use a composite build, nothing is published:

```kotlin
// settings.gradle.kts
includeBuild("../nesland-island-kit")
// build.gradle.kts
implementation("me.nes0x.islandkit:island-sdk:0.1.0-alpha.1")
```

Publishing is local only: `.\gradlew.bat publishToMavenLocal`. Remote publication needs explicit owner approval.

## Verification

Run once at the end of a phase: `.\gradlew.bat testDebugUnitTest assembleDebug`.

## License

See [`LICENSE`](LICENSE), [`LICENSING.md`](LICENSING.md) and [`THIRD_PARTY_NOTICES.md`](THIRD_PARTY_NOTICES.md).
