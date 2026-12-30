# nesland-island-kit

**English** · [Polski](README.pl.md) · [Changelog](CHANGELOG.md) · [Release guide](RELEASING.md)

Shared Android libraries for Nesland and Tasker Island Integration. Maven `groupId`: `pl.nes0x.islandkit`, version `1.0.0`.

Both hosts use the language catalog and region icons from `island-cards-ui`. Shared editor labels, validation messages and icon counts are available in [41 locales](LOCALIZATION_COVERAGE.md). Edit shared translations in the corresponding module’s `res/values-*/localized.xml` and keep app-specific wording in the consuming app. Builder links use only form keys and stable section names. The host resolves them against the active draft. Both clients mount `TranslationHost` inside their activity theme. The shared store keys private edits by locale and resource name. `HostActionTarget` handles a complete control with a single menu for translation, links and other available actions. A client without a host keeps Android resources. Direct editor targets use the same focus treatment as menu rows. Text selection and slider gestures remain local to the corresponding controls.

Run `python scripts/generate_translation_catalog.py ../TaskerIslandIntegration` for the companion or `python ../Nesland/scripts/generate_translation_catalog.py` for Nesland. Each catalog covers that app and this Kit. The editor validates formatting and exports only local, allowlisted string edits. Wire templates, credentials and app data stay outside the catalog.

| Module | Contents | Android namespace / boundary |
| --- | --- | --- |
| `island-sdk` | Provider SDK contracts and AIDL, unchanged wire format | `com.sameerasw.island.sdk` |
| `island-sdk-compose` | Compose helpers for provider surfaces | `com.sameerasw.island.sdk.compose` |
| `island-cards-core` | Card models (`Pill`, `SurfaceContent`, ...), canonical JSON, validation and merge rules | `pl.nes0x.islandkit.cards.*` |
| `island-cards-ui` | Shared builder state, editor controls, templates, appearance, image import, feedback and preview contracts | `pl.nes0x.islandkit.cards.ui`; clients provide an `IslandPreviewRenderer` |
| `island-tasker-plugin` | Shared Tasker block/field models, image checks and icon adapters | `pl.nes0x.islandkit.tasker`; host-aware Android entry points stay in each consuming app |

The SDK keeps the `com.sameerasw.island` packages and the `com.sameerasw.island.PROVIDER` action so providers and hosts built for Essentials keep working.

`TaskerIslandIntegration` supplies its existing Essentials-backed preview renderer and keeps its manifest component wrappers, host dispatch, saved profiles and Tasker wire names in the app. The shared UI module depends on card contracts, not on application services. Nesland embeds the editor and supplies an in-process preview and runtime adapter.

The plugin module lists Tasker, MacroDroid and Automate. An explicit query targets each package separately. Only the activity name and optional event lookup metadata travel with a request. Validate the returned bundle in the consuming app before resolving the event. Keep raw callbacks and Tasker profile files in the client.

[Provider host compatibility](PROVIDER_HOSTS.md): providers can explicitly opt into signed production Nesland without changing their existing Essentials support.

## Architecture

`CardKind` holds the four stable wire IDs and rolling limits. The string APIs remain available. `EntryLifetime` uses wall-clock deadlines and a bounded recheck interval. Each host supplies its own preferences to `CardEntryStore`. A malformed list blocks updates to that list and to a batch containing it until explicitly cleared.

`TaskerBlockType.record` maps commands and queries to Action, events to Event and states to State. `TaskerXmlRecord` owns the parent definition, exact tag, code prefix and offset. Version 1 bundles can include `ti_dynamic_targets` to distinguish a failed target substitution from an intentionally omitted filter. Only the native editor opts into placement fields, Brief taps without a page and independent expanded/brief image size choices.

Native hosts can opt into `nesland_expanded_image_size` and `nesland_brief_image_size`. Both accept `standard`, `large` and `extra_large`. Omit a field to retain its value on merge, or send `standard` to reset it. Removing a page leaves the card size intact. Expanded header icons start at 40 dp and body images at a 180 dp height limit. The native renderer decodes body images on a worker scoped to the current page. The three-argument `SurfaceDetails` keeps synchronous provider snapshots.

- Core provides CardCommand, CardEventData, EntryRules and EntryLifetime. Hosts select the Brief tap policy. The native editor keeps a page-less tap and the companion removes page actions. Unchanged entries retain identity across publication. Storage, timers and delivery belong to clients.
- The Tasker module provides field substitution, filter matching and a bounded TaskerEventBuffer. Its Android factory checks elapsed time on every read and schedules one cleanup for the oldest event. Clients own the nonce field, capacity, credentials, component names and variable prefix. Hosts may inject extra, localized event choices into the shared editor through `TaskerHostEventOptions`; without those options the companion form and wire filters stay unchanged.
- The SDK and Compose SDK remain separate from the editor. Compose surface requests, resizes, releases and touches belong to one attached handle. A stale request receives an empty result. The host SDK contract and AIDL names stay unchanged.

Hosts can opt into a categorized editor using `LocalHostChoicePicker` (builder mode, command, event and query) and `LocalTaskerPluginFooter` (event/query/state forms). The shared UI provides the existing choice IDs, labels and callbacks; hosts only supply the presentation. Null/default slots preserve the companion editor and its saved wire values.

Hosts may also provide `LocalHostDialog` to apply their own modal visual system. Dialog requests preserve all title, body, confirm/dismiss callbacks and indicate whether existing content owns its scroll; omitting the slot retains the companion Material AlertDialog.

### Compact content and editor feedback

Both apps call `Pill.resolveCompactCells` with their own image resolver. Try custom cells first, then fall back to standard cells if none render. Skip empty slots before taking two cells. Keep explicit text, including a literal dot. The host adapter owns any structural SDK placeholder and must hide an empty compact view.

The editor groups validation issues by field key and displays localized field names. Unknown fields require a separate confirmation before applying the draft. Shared event and query fields accept each host's available choices. Saved values and identifiers stay independent of translated labels.

## Local consumption

Consumers use a composite build, nothing is published:

```kotlin
// settings.gradle.kts
includeBuild("../nesland-island-kit")
// build.gradle.kts
implementation("pl.nes0x.islandkit:island-sdk:1.0.0")
implementation("pl.nes0x.islandkit:island-sdk-compose:1.0.0")
implementation("pl.nes0x.islandkit:island-cards-core:1.0.0")
implementation("pl.nes0x.islandkit:island-cards-ui:1.0.0")
implementation("pl.nes0x.islandkit:island-tasker-plugin:1.0.0")
```

Publishing is local only: `.\gradlew.bat publishToMavenLocal`. Remote publication needs explicit owner approval.

## Verification

Run once at the end of a phase: `.\gradlew.bat testDebugUnitTest assembleDebug`.

## License

See [`LICENSE`](LICENSE), [`LICENSING.md`](LICENSING.md) and [`THIRD_PARTY_NOTICES.md`](THIRD_PARTY_NOTICES.md).

## English and Polish resources

The core module owns field descriptions and validation messages. The UI module owns reusable controls and templates. Consumers reference the owning R class and supply host-specific resources. Keep values and values-pl in sync, including positional arguments and plural forms.

## Shared builder layout

Both apps use `BuilderLayout` for the header, step tabs, pinned preview, feedback and scrollable form. In short windows the header and preview area can scroll independently so the form and dock remain reachable. Keyboard focus begins on the selected step rather than the first input. Edit `BuilderPreviewSurface` for the preview toggle and `BuilderDock` for the footer. The shared `builderSteps` and `builderBackAction` functions define navigation. Keep the rendering of island content, review, persistence, exit and delivery callbacks in the consuming apps.
